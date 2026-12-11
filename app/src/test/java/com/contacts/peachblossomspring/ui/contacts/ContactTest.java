package com.contacts.peachblossomspring.ui.contacts;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** Contact 值对象测试 */
public class ContactTest {

    @Test
    public void equalsAndHashCodeUseNameAndPhone() {
        Contact a = new Contact("张三", "13800138000");
        Contact b = new Contact("张三", "13800138000");
        Contact c = new Contact("张三", "13900139000");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
        assertTrue(a.equals(a));
    }
}
