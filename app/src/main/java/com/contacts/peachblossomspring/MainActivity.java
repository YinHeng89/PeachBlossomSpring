package com.contacts.peachblossomspring;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.contacts.peachblossomspring.databinding.ActivityMainBinding;
import com.contacts.peachblossomspring.ui.contacts.Contact;
import com.contacts.peachblossomspring.ui.contacts.ContactsViewModel;
import com.contacts.peachblossomspring.ui.contacts.VCFParser;
import com.google.android.material.navigation.NavigationView;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";

    private static final String[] RUNTIME_PERMISSIONS = new String[]{
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.POST_NOTIFICATIONS
    };

    private AppBarConfiguration mAppBarConfiguration;
    private ContactsViewModel contactsViewModel;

    private ActivityResultLauncher<String[]> permissionLauncher;
    private ActivityResultLauncher<Intent> openFilePickerLauncher;
    private ActivityResultLauncher<Intent> overlaySettingsLauncher;
    private ActivityResultLauncher<Intent> addContactLauncher;

    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private boolean servicesStarted;
    private boolean overlayPromptShown;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 设置应用栏
        setSupportActionBar(binding.appBarMain.toolbar);

        // 共享 ViewModel：导入结果、列表刷新都通过它，不再调用 recreate()
        contactsViewModel = new ViewModelProvider(this).get(ContactsViewModel.class);
        contactsViewModel.getImportResult().observe(this, result -> {
            if (result == null) {
                return;
            }
            if (result.failed) {
                showToast(getString(R.string.import_failed));
            } else if (result.importedCount > 0) {
                String message = result.duplicateCount > 0
                        ? getString(R.string.import_success_with_duplicate,
                                result.importedCount, result.duplicateCount)
                        : getString(R.string.import_success, result.importedCount);
                showToast(message);
            } else {
                showToast(getString(R.string.import_all_duplicate));
            }
        });
        contactsViewModel.getErrorMessage().observe(this, message -> {
            if (message != null) {
                showToast(message);
            }
        });

        // 设置添加联系人按钮的点击事件
        binding.appBarMain.addContactButton.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, AddContactActivity.class);
            addContactLauncher.launch(intent);
        });

        // 设置抽屉导航
        DrawerLayout drawer = binding.drawerLayout;
        NavigationView navigationView = binding.navView;
        mAppBarConfiguration = new AppBarConfiguration.Builder(
                R.id.nav_home, R.id.nav_gallery, R.id.nav_slideshow)
                .setOpenableLayout(drawer)
                .build();
        NavController navController = Navigation.findNavController(
                this, R.id.nav_host_fragment_content_main);
        NavigationUI.setupActionBarWithNavController(this, navController, mAppBarConfiguration);
        NavigationUI.setupWithNavController(navigationView, navController);

        // 注册 Activity Result 启动器（必须在 STARTED 之前完成）
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> startServicesIfReady());
        openFilePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                this::handleFilePickerResult);
        overlaySettingsLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> startServicesIfReady());
        addContactLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        contactsViewModel.reload();
                    }
                });

        // 运行时申请电话 / 通知权限
        permissionLauncher.launch(RUNTIME_PERMISSIONS);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 用户从系统设置页授予悬浮窗权限返回后继续启动服务
        if (!servicesStarted && overlayPromptShown && Settings.canDrawOverlays(this)) {
            startServicesIfReady();
        }
    }

    /**
     * 权限齐备后启动来电监听与悬浮窗服务。
     * 悬浮窗权限需用户在系统设置中手动授予，这里做一次引导。
     */
    private void startServicesIfReady() {
        if (servicesStarted) {
            return;
        }
        if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE)
                != PackageManager.PERMISSION_GRANTED) {
            showToast(getString(R.string.phone_permission_required));
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            if (!overlayPromptShown) {
                overlayPromptShown = true;
                new AlertDialog.Builder(this)
                        .setMessage(R.string.overlay_permission_required)
                        .setPositiveButton(R.string.go_settings, (dialog, which) -> {
                            Intent intent = new Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:" + getPackageName()));
                            overlaySettingsLauncher.launch(intent);
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }
            return;
        }

        startService(new Intent(this, CallService.class));
        startService(new Intent(this, FloatingWindowService.class));
        servicesStarted = true;
    }

    // 打开文件选择器
    private void openFilePickerIntent() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/*");
        openFilePickerLauncher.launch(intent);
    }

    // 处理文件选择器结果，解析 VCF 放到后台线程
    private void handleFilePickerResult(ActivityResult result) {
        if (result.getResultCode() != RESULT_OK) {
            return;
        }
        Intent data = result.getData();
        if (data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        ContentResolver resolver = getContentResolver();
        ioExecutor.execute(() -> {
            try (InputStream stream = resolver.openInputStream(uri)) {
                if (stream == null) {
                    throw new IOException("无法打开所选文件");
                }
                List<Contact> contacts = new VCFParser().parseContacts(stream);
                mainHandler.post(() -> {
                    if (contacts.isEmpty()) {
                        showToast(getString(R.string.import_empty));
                    } else {
                        contactsViewModel.importContacts(contacts);
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "读取或解析 VCF 文件失败", e);
                mainHandler.post(() -> showToast(getString(R.string.import_failed)));
            }
        });
    }

    private void showToast(String message) {
        // 用 Application Context，避免后台解析回调期间 Activity 已销毁导致的问题
        Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main, menu);
        return true;
    }

    // 打开文件选择器导入本地联系人
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.importcontactsstorage) {
            openFilePickerIntent();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onSupportNavigateUp() {
        NavController navController = Navigation.findNavController(
                this, R.id.nav_host_fragment_content_main);
        return NavigationUI.navigateUp(navController, mAppBarConfiguration)
                || super.onSupportNavigateUp();
    }

    @Override
    protected void onDestroy() {
        ioExecutor.shutdownNow();
        super.onDestroy();
    }
}
