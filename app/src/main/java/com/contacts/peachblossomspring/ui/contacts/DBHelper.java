package com.contacts.peachblossomspring.ui.contacts;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * 联系人数据库帮助类。
 *
 * 注意：SQLiteOpenHelper 自身会缓存并复用数据库连接，所有 CRUD 方法都不应
 * 主动调用 db.close()，否则其它持有同一 Helper 的组件会拿到已关闭的连接。
 * 关闭操作统一交给持有者的生命周期结束时机（例如 ViewModel.onCleared）。
 */
public class DBHelper extends SQLiteOpenHelper {
    private static final String TAG = "DBHelper";
    private static final String DATABASE_NAME = "ContactsDB";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_CONTACTS = "contacts";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_NAME = "name";
    public static final String COLUMN_PHONE = "phone";
    public static final String COLUMN_HEAD = "head";

    private static final String CREATE_CONTACTS_TABLE = "CREATE TABLE " +
            TABLE_CONTACTS + "(" +
            COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
            COLUMN_NAME + " TEXT, " +
            COLUMN_PHONE + " TEXT," +
            COLUMN_HEAD + " TEXT)";

    public DBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_CONTACTS_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CONTACTS);
        onCreate(db);
    }

    /**
     * 新增联系人。
     *
     * @return 新记录的行号，-1 表示插入失败
     */
    public long addContact(String name, String phone) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_NAME, name);
        values.put(COLUMN_PHONE, phone);
        // 不关闭 db：连接由 SQLiteOpenHelper 统一管理
        return db.insert(TABLE_CONTACTS, null, values);
    }

    /** 判断姓名 + 号码组合是否已存在 */
    public boolean isContactExists(String name, String phone) {
        SQLiteDatabase db = getReadableDatabase();
        // try-with-resources 保证异常路径下 Cursor 也能关闭
        try (Cursor cursor = db.query(
                TABLE_CONTACTS,
                new String[]{COLUMN_NAME, COLUMN_PHONE},
                COLUMN_NAME + "=? AND " + COLUMN_PHONE + "=?",
                new String[]{name, phone},
                null, null, null)) {
            return cursor.getCount() > 0;
        }
    }

    /**
     * 根据号码查询联系人姓名。
     *
     * 先做精确匹配；若未命中且号码长度足够，再用末 11 位做模糊匹配，
     * 兼容 VCF 中带 +86 / 分隔符而来电号码为纯 11 位的情况。
     *
     * @return 联系人姓名，未找到返回 null
     */
    public String getContactNameByPhone(String phone) {
        if (phone == null || phone.isEmpty()) {
            return null;
        }
        SQLiteDatabase db = getReadableDatabase();
        String name = queryName(db, COLUMN_PHONE + "=?", new String[]{phone});
        if (name == null && phone.length() >= 11) {
            String lastEleven = phone.substring(phone.length() - 11);
            name = queryName(db, COLUMN_PHONE + " LIKE ?", new String[]{"%" + lastEleven});
        }
        return name;
    }

    private String queryName(SQLiteDatabase db, String selection, String[] args) {
        try (Cursor cursor = db.query(
                TABLE_CONTACTS, new String[]{COLUMN_NAME}, selection, args, null, null, null)) {
            if (cursor.moveToFirst()) {
                // 用 getColumnIndexOrThrow：列名写错时立刻暴露问题，而不是返回 -1 再崩溃
                return cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME));
            }
        } catch (IllegalArgumentException e) {
            Log.e(TAG, "查询联系人姓名失败，列名不匹配", e);
        }
        return null;
    }

    /** 读取全部联系人，按姓名排序由 UI 层负责 */
    public List<Contact> getAllContacts() {
        List<Contact> contacts = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_CONTACTS, null, null, null, null, null, null)) {
            int nameIndex = cursor.getColumnIndexOrThrow(COLUMN_NAME);
            int phoneIndex = cursor.getColumnIndexOrThrow(COLUMN_PHONE);
            while (cursor.moveToNext()) {
                contacts.add(new Contact(
                        cursor.getString(nameIndex),
                        cursor.getString(phoneIndex)));
            }
        } catch (IllegalArgumentException e) {
            Log.e(TAG, "读取联系人列表失败，列名不匹配", e);
        }
        return contacts;
    }

    /** 按姓名 + 号码删除联系人 */
    public int deleteContact(String name, String phone) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(
                TABLE_CONTACTS,
                COLUMN_NAME + "=? AND " + COLUMN_PHONE + "=?",
                new String[]{name, phone});
    }
}
