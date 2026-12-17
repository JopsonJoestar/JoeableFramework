package com.joeableframework.admin.system;

import com.joeableframework.admin.modules.system.avatar.AvatarImageProcessor;
import com.joeableframework.core.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AvatarImageProcessorTest {

    @Test
    void acceptsExactlyOneMiBAndReencodesOnlyThePixels() throws IOException {
        var original = png(256, 256);
        var padded = Arrays.copyOf(original, 1024 * 1024);
        Arrays.fill(padded, original.length, padded.length, (byte) 0x5a);

        byte[] encoded = AvatarImageProcessor.toPng(new MockMultipartFile("file", "avatar", "IMAGE/PNG", padded));

        assertThat(encoded).isEqualTo(AvatarImageProcessor.toPng(
                new MockMultipartFile("file", "avatar.png", "image/png", original)));
        assertThat(encoded.length).isLessThan(padded.length);
        var decoded = ImageIO.read(new ByteArrayInputStream(encoded));
        assertThat(decoded.getWidth()).isEqualTo(256);
        assertThat(decoded.getHeight()).isEqualTo(256);
        assertThat(decoded.getRGB(10, 20)).isEqualTo(0x80123456);
    }

    @Test
    void rejectsEmptyAndOversizedFilesBeforeCheckingTheMediaType() {
        assertRejected(new byte[0], null, 4120);
        assertRejected(new byte[1024 * 1024 + 1], "image/jpeg", 4013);
    }

    @Test
    void requiresBothThePngMediaTypeAndDecodablePngData() throws IOException {
        var image = png(256, 256);
        assertRejected(image, null, 4121);
        assertRejected(image, "image/jpeg", 4121);
        assertRejected(new byte[]{1, 2, 3}, "image/png", 4121);
        assertRejected(Arrays.copyOf(image, 33), "image/png", 4121);
    }

    @Test
    void checksBothDimensionsBeforeDecodingThePixels() throws IOException {
        // 仅保留 PNG 签名和 IHDR，尺寸错误应先于像素数据缺失报出。
        assertRejected(Arrays.copyOf(png(255, 256), 33), "image/png", 4000);
        assertRejected(Arrays.copyOf(png(256, 257), 33), "image/png", 4000);
    }

    private static void assertRejected(byte[] bytes, String contentType, int code) {
        var file = new MockMultipartFile("file", "avatar.png", contentType, bytes);
        assertThatThrownBy(() -> AvatarImageProcessor.toPng(file))
                .isInstanceOfSatisfying(BusinessException.class, error -> assertThat(error.getCode()).isEqualTo(code));
    }

    private static byte[] png(int width, int height) throws IOException {
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(10, 20, 0x80123456);
        var output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}
