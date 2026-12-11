package com.contacts.peachblossomspring;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.contacts.peachblossomspring.ui.contacts.DBHelper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddContactActivity extends AppCompatActivity {

    private static final String TAG = "AddContactActivity";

    private EditText nameEditText;
    private EditText phoneEditText;
    private DBHelper dbHelper;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** 用 Application Context 弹 Toast，避免后台回调期间 Activity 已被销毁 */
    private void showToast(int resId) {
        Toast.makeText(getApplicationContext(), resId, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_contact);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.add_contact_title);
        }

        nameEditText = findViewById(R.id.nameEditText);
        phoneEditText = findViewById(R.id.phoneEditText);
        Button submitButton = findViewById(R.id.submitButton);
        dbHelper = new DBHelper(this);

        submitButton.setOnClickListener(v -> {
            String name = nameEditText.getText().toString().trim();
            String phone = phoneEditText.getText().toString().trim();
            if (name.isEmpty() || phone.isEmpty()) {
                showToast(R.string.input_required);
                return;
            }

            // 数据库操作放到后台线程，结果切回主线程
            executor.execute(() -> {
                try {
                    if (dbHelper.isContactExists(name, phone)) {
                        mainHandler.post(() -> showToast(R.string.contact_exists));
                        return;
                    }
                    long rowId = dbHelper.addContact(name, phone);
                    if (rowId == -1) {
                        mainHandler.post(() -> showToast(R.string.contact_save_failed));
                        return;
                    }
                    mainHandler.post(() -> {
                        showToast(R.string.contact_saved);
                        setResult(RESULT_OK);
                        finish();
                    });
                } catch (Exception e) {
                    Log.e(TAG, "保存联系人失败", e);
                    mainHandler.post(() -> showToast(R.string.contact_save_failed));
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
    }
}
