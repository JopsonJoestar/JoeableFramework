package com.joeableframework.admin.modules.designer.application;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;

/** 选取 TTC 第一个字形并去除小字号位图，浏览器和 PDF 都使用同一份矢量字体。 */
final class ReportFontFile {
    private static final Set<String> OMIT = Set.of("EBDT", "EBLC", "EBSC", "CBDT", "CBLC", "bdat", "bloc", "sbix", "DSIG");
    private record Table(String tag, byte[] data) { }

    private ReportFontFile() { }

    static byte[] outline(byte[] source) {
        ByteBuffer input = ByteBuffer.wrap(source).order(ByteOrder.BIG_ENDIAN);
        int start = input.getInt(0) == 0x74746366 ? input.getInt(12) : 0;
        int count = Short.toUnsignedInt(input.getShort(start + 4));
        if (count < 1 || count > 256) throw new IllegalArgumentException("字体数据表数量无效");
        var tables = new ArrayList<Table>();
        int length = 12;
        for (int index = 0; index < count; index++) {
            int entry = start + 12 + index * 16;
            String tag = new String(source, entry, 4, StandardCharsets.US_ASCII);
            int offset = input.getInt(entry + 8), size = input.getInt(entry + 12);
            if (offset < 0 || size < 0 || (long) offset + size > source.length) throw new IllegalArgumentException("字体数据表范围无效");
            if (OMIT.contains(tag)) continue;
            if ((long) length + 16 + (((long) size + 3) & ~3L) > 50L * 1024 * 1024) throw new IllegalArgumentException("字体数据超过 50MB");
            byte[] data = Arrays.copyOfRange(source, offset, offset + size);
            if ("head".equals(tag)) {
                if (data.length < 12) throw new IllegalArgumentException("字体 head 表不完整");
                Arrays.fill(data, 8, 12, (byte) 0);
            }
            tables.add(new Table(tag, data));
            length = Math.addExact(length, 16 + ((size + 3) & ~3));
        }
        ByteBuffer output = ByteBuffer.allocate(length).order(ByteOrder.BIG_ENDIAN);
        output.putInt(input.getInt(start)); output.putShort((short) tables.size());
        int power = Integer.highestOneBit(tables.size());
        output.putShort((short) (power * 16)); output.putShort((short) Integer.numberOfTrailingZeros(power));
        output.putShort((short) (tables.size() * 16 - power * 16));
        int offset = 12 + tables.size() * 16, head = -1;
        for (var table : tables) {
            output.put(table.tag().getBytes(StandardCharsets.US_ASCII));
            output.putInt(checksum(table.data())); output.putInt(offset); output.putInt(table.data().length);
            System.arraycopy(table.data(), 0, output.array(), offset, table.data().length);
            if ("head".equals(table.tag())) head = offset;
            offset += (table.data().length + 3) & ~3;
        }
        if (head < 0) throw new IllegalArgumentException("字体缺少 head 表");
        output.putInt(head + 8, 0xB1B0AFBA - checksum(output.array()));
        return output.array();
    }

    private static int checksum(byte[] bytes) {
        int sum = 0;
        for (int index = 0; index < bytes.length; index += 4) {
            int value = 0;
            for (int part = 0; part < 4; part++) value = (value << 8) | (index + part < bytes.length ? bytes[index + part] & 255 : 0);
            sum += value;
        }
        return sum;
    }
}
