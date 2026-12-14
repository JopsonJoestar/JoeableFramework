import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.keygen.Base64StringKeyGenerator;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Base64;

// 仅由本地脚本使用。明文直接写入脚本预先限制访问权限的空文件。
class LocalAdminPassword {

    public static void main(String[] args) throws Exception {
        String password = new Base64StringKeyGenerator(Base64.getUrlEncoder().withoutPadding(), 24).generateKey();
        String hash = PasswordEncoderFactories.createDelegatingPasswordEncoder().encode(password);
        Files.writeString(Path.of(args[0]), password, StandardOpenOption.WRITE);
        System.out.println(hash);
    }
}
