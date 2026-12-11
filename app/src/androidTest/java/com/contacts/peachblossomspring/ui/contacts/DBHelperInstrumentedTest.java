package com.contacts.peachblossomspring.ui.contacts;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** DBHelper 的仪器化测试：需要真机或模拟器 */
@RunWith(AndroidJUnit4.class)
public class DBHelperInstrumentedTest {

    private DBHelper dbHelper;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        dbHelper = new DBHelper(context);
        dbHelper.deleteContact("测试联系人", "13800138000");
    }

    @After
    public void tearDown() {
        dbHelper.deleteContact("测试联系人", "13800138000");
        dbHelper.close();
    }

    @Test
    public void addQueryAndDeleteContact() {
        assertTrue(dbHelper.addContact("测试联系人", "13800138000") > 0);
        assertTrue(dbHelper.isContactExists("测试联系人", "13800138000"));
        assertEquals("测试联系人", dbHelper.getContactNameByPhone("13800138000"));

        // 带 +86 的来电号码应通过末 11 位兜底匹配到同一联系人
        assertEquals("测试联系人", dbHelper.getContactNameByPhone("+8613800138000"));

        assertTrue(dbHelper.deleteContact("测试联系人", "13800138000") > 0);
        assertFalse(dbHelper.isContactExists("测试联系人", "13800138000"));
        assertNull(dbHelper.getContactNameByPhone("13800138000"));
    }
}
