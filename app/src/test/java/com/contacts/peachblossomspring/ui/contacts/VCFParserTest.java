package com.contacts.peachblossomspring.ui.contacts;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** VCFParser 的本地 JVM 单元测试（不依赖 Android 运行时） */
public class VCFParserTest {

    private List<Contact> parse(String vcf) throws Exception {
        InputStream stream = new ByteArrayInputStream(vcf.getBytes(StandardCharsets.UTF_8));
        return new VCFParser().parseContacts(stream);
    }

    @Test
    public void parsesPlainVcard() throws Exception {
        String vcf = "BEGIN:VCARD\n"
                + "VERSION:3.0\n"
                + "FN:张三\n"
                + "TEL;CELL:13800138000\n"
                + "END:VCARD\n";

        List<Contact> contacts = parse(vcf);
        assertEquals(1, contacts.size());
        assertEquals("张三", contacts.get(0).getName());
        assertEquals("13800138000", contacts.get(0).getPhone());
    }

    @Test
    public void parsesQuotedPrintableName() throws Exception {
        String vcf = "BEGIN:VCARD\n"
                + "FN;CHARSET=UTF-8;ENCODING=QUOTED-PRINTABLE:=E5=BC=A0=E4=B8=89\n"
                + "TEL;CELL;PREF:+86 138-0013-8000\n"
                + "END:VCARD\n";

        List<Contact> contacts = parse(vcf);
        assertEquals(1, contacts.size());
        assertEquals("张三", contacts.get(0).getName());
        assertEquals("+8613800138000", contacts.get(0).getPhone());
    }

    @Test
    public void handlesQuotedPrintableSoftBreak() throws Exception {
        String vcf = "BEGIN:VCARD\n"
                + "FN;CHARSET=UTF-8;ENCODING=QUOTED-PRINTABLE:=E5=BC=A0=\r\n=E4=B8=89\n"
                + "TEL;TYPE=CELL:13900139000\n"
                + "END:VCARD\n";

        List<Contact> contacts = parse(vcf);
        assertEquals(1, contacts.size());
        assertEquals("张三", contacts.get(0).getName());
    }

    @Test
    public void deduplicatesPhoneNumbersWithinImport() throws Exception {
        String vcf = "BEGIN:VCARD\nFN:张三\nTEL;CELL:13800138000\nEND:VCARD\n"
                + "BEGIN:VCARD\nFN:李四\nTEL;HOME:138-0013-8000\nEND:VCARD\n"
                + "BEGIN:VCARD\nFN:王五\nTEL;WORK:13900139000\nEND:VCARD\n";

        List<Contact> contacts = parse(vcf);
        assertEquals(2, contacts.size());
        assertEquals("张三", contacts.get(0).getName());
        assertEquals("王五", contacts.get(1).getName());
    }

    @Test
    public void skipsIncompleteVcard() throws Exception {
        String vcf = "BEGIN:VCARD\nFN:无号码\nEND:VCARD\n"
                + "BEGIN:VCARD\nTEL;CELL:13700137000\nEND:VCARD\n"
                + "BEGIN:VCARD\nFN:完整\nTEL;CELL:13600136000\nEND:VCARD\n";

        List<Contact> contacts = parse(vcf);
        assertEquals(1, contacts.size());
        assertEquals("完整", contacts.get(0).getName());
        assertTrue(contacts.get(0).getPhone().equals("13600136000"));
    }
}
