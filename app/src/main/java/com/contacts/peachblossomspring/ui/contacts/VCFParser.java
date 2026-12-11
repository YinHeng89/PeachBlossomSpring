package com.contacts.peachblossomspring.ui.contacts;

import org.apache.commons.codec.DecoderException;
import org.apache.commons.codec.net.QuotedPrintableCodec;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * VCF 联系人解析器。
 *
 * 支持标准 FN: / TEL: 字段以及带参数的写法（CHARSET、ENCODING、TYPE 等），
 * 支持 Quoted-Printable 软换行，并在单次导入内按规范化号码去重。
 */
public class VCFParser {

    /**
     * 解析 VCF 文件并提取联系人信息。
     *
     * @param stream 包含 VCF 数据的输入流（由调用方负责关闭）
     * @return 联系人列表
     * @throws IOException 读取输入流失败
     */
    public List<Contact> parseContacts(InputStream stream) throws IOException {
        List<Contact> contacts = new ArrayList<>();
        Set<String> usedPhones = new HashSet<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            String name = null;
            String phone = null;

            while ((line = reader.readLine()) != null) {
                // Quoted-Printable 软换行：行尾单个 '=' 表示与下一行拼接
                while (line.endsWith("=")) {
                    String next = reader.readLine();
                    if (next == null) {
                        break;
                    }
                    line = line.substring(0, line.length() - 1) + next;
                }

                if (line.startsWith("BEGIN:VCARD")) {
                    name = null;
                    phone = null;
                    continue;
                }
                if (line.startsWith("END:VCARD")) {
                    if (name != null && !name.isEmpty() && phone != null) {
                        contacts.add(new Contact(name, phone));
                    }
                    name = null;
                    phone = null;
                    continue;
                }

                int colon = line.indexOf(':');
                if (colon <= 0) {
                    continue;
                }
                String key = line.substring(0, colon).toUpperCase(Locale.US);
                String value = line.substring(colon + 1);

                if ("FN".equals(key) || key.startsWith("FN;")) {
                    name = decodeName(key, value);
                } else if ("TEL".equals(key) || key.startsWith("TEL;")) {
                    // 一张名片可能有多个号码，取第一个未重复的号码
                    if (phone == null) {
                        String normalized = normalizePhone(value);
                        if (!normalized.isEmpty() && usedPhones.add(normalized)) {
                            phone = normalized;
                        }
                    }
                }
            }
        }
        return contacts;
    }

    private String decodeName(String key, String value) {
        if (key.contains("ENCODING=QUOTED-PRINTABLE")) {
            return decodeQuotedPrintable(value);
        }
        return value.trim();
    }

    /** 解码 Quoted-Printable，按 UTF-8 输出中文姓名 */
    private String decodeQuotedPrintable(String encoded) {
        try {
            QuotedPrintableCodec codec = new QuotedPrintableCodec();
            byte[] bytes = codec.decode(encoded.getBytes(StandardCharsets.US_ASCII));
            return new String(bytes, StandardCharsets.UTF_8).trim();
        } catch (DecoderException e) {
            // 编解码失败时退回原始内容，保证单条记录损坏不影响整次导入
            System.err.println("VCF Quoted-Printable 解码失败: " + e.getMessage());
            return encoded.trim();
        }
    }

    /** 归一化号码：只保留数字与 '+'，便于与来电号码匹配 */
    private String normalizePhone(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if ((c >= '0' && c <= '9') || c == '+') {
                builder.append(c);
            }
        }
        return builder.toString();
    }
}
