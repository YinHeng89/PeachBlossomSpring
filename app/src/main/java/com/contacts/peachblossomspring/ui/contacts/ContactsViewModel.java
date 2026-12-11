package com.contacts.peachblossomspring.ui.contacts;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.contacts.peachblossomspring.R;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 联系人列表的共享 ViewModel。
 *
 * 作用域为 MainActivity，HomeFragment 与导入流程共用同一实例：
 * 导入 / 删除后只需刷新 LiveData，不再依赖 recreate() 重建整个 Activity。
 * 所有数据库操作都在单线程线程池执行，结果切回主线程派发。
 */
public class ContactsViewModel extends AndroidViewModel {
    private static final String TAG = "ContactsViewModel";

    private final DBHelper dbHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final MutableLiveData<List<Contact>> contacts =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<ImportResult> importResult = new MutableLiveData<>();
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public ContactsViewModel(@NonNull Application application) {
        super(application);
        dbHelper = new DBHelper(application);
        reload();
    }

    public LiveData<List<Contact>> getContacts() {
        return contacts;
    }

    public LiveData<ImportResult> getImportResult() {
        return importResult;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    /** 从数据库重新加载联系人列表 */
    public void reload() {
        executor.execute(() -> {
            try {
                List<Contact> list = dbHelper.getAllContacts();
                mainHandler.post(() -> contacts.setValue(list));
            } catch (Exception e) {
                Log.e(TAG, "加载联系人列表失败", e);
                mainHandler.post(() -> {
                    contacts.setValue(Collections.emptyList());
                    errorMessage.setValue(getApplication().getString(R.string.load_failed));
                });
            }
        });
    }

    /** 批量导入联系人：内部完成去重与入库，并派发导入结果 */
    public void importContacts(List<Contact> imported) {
        executor.execute(() -> {
            int count = 0;
            int duplicateCount = 0;
            try {
                for (Contact contact : imported) {
                    if (dbHelper.isContactExists(contact.getName(), contact.getPhone())) {
                        duplicateCount++;
                    } else {
                        dbHelper.addContact(contact.getName(), contact.getPhone());
                        count++;
                    }
                }
                final int importedCount = count;
                final int duplicatedCount = duplicateCount;
                mainHandler.post(() -> {
                    importResult.setValue(new ImportResult(importedCount, duplicatedCount, false));
                    reload();
                });
            } catch (Exception e) {
                Log.e(TAG, "导入联系人失败", e);
                mainHandler.post(() -> importResult.setValue(new ImportResult(0, 0, true)));
            }
        });
    }

    /** 删除单个联系人，成功后刷新列表 */
    public void deleteContact(Contact contact) {
        executor.execute(() -> {
            try {
                int rows = dbHelper.deleteContact(contact.getName(), contact.getPhone());
                if (rows > 0) {
                    mainHandler.post(this::reload);
                } else {
                    mainHandler.post(() -> errorMessage.setValue(
                            getApplication().getString(R.string.delete_failed)));
                }
            } catch (Exception e) {
                Log.e(TAG, "删除联系人失败", e);
                mainHandler.post(() -> errorMessage.setValue(
                        getApplication().getString(R.string.delete_failed)));
            }
        });
    }

    @Override
    protected void onCleared() {
        executor.shutdownNow();
        dbHelper.close();
        super.onCleared();
    }

    /** VCF 导入结果 */
    public static final class ImportResult {
        public final int importedCount;
        public final int duplicateCount;
        public final boolean failed;

        public ImportResult(int importedCount, int duplicateCount, boolean failed) {
            this.importedCount = importedCount;
            this.duplicateCount = duplicateCount;
            this.failed = failed;
        }
    }
}
