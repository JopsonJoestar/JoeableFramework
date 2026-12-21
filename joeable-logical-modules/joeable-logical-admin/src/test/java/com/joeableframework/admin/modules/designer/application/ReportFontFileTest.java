package com.joeableframework.admin.modules.designer.application;

import org.junit.jupiter.api.Test;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import static org.assertj.core.api.Assertions.*;

class ReportFontFileTest {
    @Test void selectsCollectionFaceRemovesBitmapAndRebuildsChecksum() {
        byte[] input = new byte[112]; var data = ByteBuffer.wrap(input);
        data.putInt(0, 0x74746366); data.putInt(8, 1); data.putInt(12, 20);
        data.putInt(20, 0x00010000); data.putShort(24, (short) 3);
        table(data,32,"EBLC",92,4); table(data,48,"head",96,12); table(data,64,"name",108,4);
        byte[] result = ReportFontFile.outline(input); var normalized = ByteBuffer.wrap(result);
        assertThat(normalized.getInt(0)).isEqualTo(0x00010000);
        assertThat(normalized.getShort(4)).isEqualTo((short)2);
        assertThat(new String(result,12,4,StandardCharsets.US_ASCII)).isEqualTo("head");
        assertThat(new String(result,28,4,StandardCharsets.US_ASCII)).isEqualTo("name");
        long sum=0; for(int offset=0;offset<result.length;offset+=4)sum+=Integer.toUnsignedLong(normalized.getInt(offset));
        assertThat(sum & 0xffffffffL).isEqualTo(0xB1B0AFBAL);
        assertThat(ByteBuffer.wrap(input).getInt(104)).isZero();
    }
    @Test void rejectsTruncatedAndOutOfRangeTables() {
        assertThatThrownBy(()->ReportFontFile.outline(new byte[4])).isInstanceOf(RuntimeException.class);
        byte[] input=new byte[40];var data=ByteBuffer.wrap(input);data.putShort(4,(short)1);table(data,12,"head",24,100);
        assertThatThrownBy(()->ReportFontFile.outline(input)).hasMessageContaining("范围");
    }
    private void table(ByteBuffer buffer,int position,String tag,int offset,int length){buffer.position(position);buffer.put(tag.getBytes(StandardCharsets.US_ASCII));buffer.putInt(0);buffer.putInt(offset);buffer.putInt(length);}
}
