package com.joeableframework.admin.modules.designer.application;

import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintPackage;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintRequest;
import com.joeableframework.admin.modules.designer.domain.dto.record.ExpandedReport;
import com.joeableframework.core.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.Signature;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

@Component
public class ReportPrintPackages {
    private final String keyPath;
    private final Set<String> origins;

    public ReportPrintPackages(@Value("${joeable.designer.print.private-key-path:}") String keyPath,
                               @Value("${joeable.designer.print.allowed-origins:}") String origins) {
        this.keyPath = keyPath;
        this.origins = Arrays.stream(origins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toUnmodifiableSet());
    }

    public boolean available(String origin) {
        return origin != null && origins.contains(origin) && secureOrigin(origin) && !keyPath.isBlank()
                && Files.isRegularFile(Path.of(keyPath)) && Files.isReadable(Path.of(keyPath));
    }

    public ReportPrintPackage prepare(ReportPrintRequest request, ExpandedReport report, byte[] pdf, String origin, String userId) {
        require(!keyPath.isBlank() && !origins.isEmpty(), "静默打印尚未配置签名私钥及可信业务站点");
        require(origin != null && origins.contains(origin) && secureOrigin(origin), "静默打印业务站点未获授权");
        require(request != null && request.layout() != null, "打印请求及分页布局不能为空");
        require(id(request.requestId()) && id(request.clientId()), "打印任务或客户端编号无效");
        require(request.reprintOf() == null || id(request.reprintOf()) && !request.reprintOf().equals(request.requestId()), "补打关联编号无效");
        require(pdf.length > 0 && pdf.length <= 64 * 1024 * 1024, "打印 PDF 超过 64MiB 上限");
        Set<String> sheetIds = request.layout().getPages().stream().map(p -> p.getSheetId()).collect(Collectors.toSet());
        require(request.bindings() != null && request.bindings().size() == sheetIds.size(), "请为每个 Sheet 选择打印配置");
        Set<String> seen = new HashSet<>();
        for (var binding : request.bindings()) {
            require(binding != null && sheetIds.contains(binding.sheetId()) && seen.add(binding.sheetId()), "打印配置的 Sheet 重复或无效");
            require(id(binding.profileId()) && binding.profileHash() != null && binding.profileHash().matches("[a-f0-9]{64}"), "本机打印配置编号或摘要无效");
            require(binding.copies() >= 1 && binding.copies() <= 99, "打印份数必须为 1–99");
        }
        try {
            String pem = Files.readString(Path.of(keyPath));
            require(pem.startsWith("-----BEGIN PRIVATE KEY-----") && pem.stripTrailing().endsWith("-----END PRIVATE KEY-----"), "打印签名私钥必须为 PKCS#8 PEM 格式");
            byte[] encoded = Base64.getDecoder().decode(pem.replace("-----BEGIN PRIVATE KEY-----", "").replace("-----END PRIVATE KEY-----", "").replaceAll("\\s", ""));
            var factory = KeyFactory.getInstance("RSA");
            var key = (RSAPrivateCrtKey) factory.generatePrivate(new PKCS8EncodedKeySpec(encoded));
            require(key.getModulus().bitLength() >= 2048, "打印签名 RSA 私钥至少需要 2048 位");
            var publicKey = factory.generatePublic(new RSAPublicKeySpec(key.getModulus(), key.getPublicExponent()));
            long now = Instant.now().getEpochSecond();
            var manifest = new ReportPrintPackage.Manifest(1, request.requestId(), request.clientId(), origin, userId,
                    report.sysReportId(), report.runId(), sha256(pdf), pdf.length,
                    request.layout().getPages().stream().map(p -> new ReportPrintPackage.Page(p.getSheetId(), p.getWidth(), p.getHeight())).toList(),
                    List.copyOf(request.bindings()), now, now + 120, sha256(publicKey.getEncoded()), request.reprintOf());
            byte[] payload = ReportJson.createMapper().writeValueAsBytes(manifest);
            var signer = Signature.getInstance("SHA256withRSA");
            signer.initSign(key);
            signer.update(payload);
            return new ReportPrintPackage(Base64.getEncoder().encodeToString(payload), Base64.getEncoder().encodeToString(signer.sign()), Base64.getEncoder().encodeToString(pdf));
        } catch (BusinessException ex) { throw ex; }
        catch (Exception ex) { throw new IllegalStateException("生成静默打印签名包失败，请检查签名配置", ex); }
    }

    private static boolean id(String value) { return value != null && value.matches("[a-f0-9]{32}"); }
    private static boolean secureOrigin(String value) {
        try {
            URI uri = URI.create(value);
            return "https".equals(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null
                    && (uri.getRawPath() == null || uri.getRawPath().isEmpty()) && uri.getQuery() == null && uri.getFragment() == null;
        } catch (IllegalArgumentException ex) { return false; }
    }
    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
