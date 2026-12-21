package com.joeableframework.admin.modules.designer;

import com.joeableframework.admin.modules.designer.application.ReportJson;
import com.joeableframework.admin.modules.designer.application.ReportPrintPackages;
import com.joeableframework.admin.modules.designer.domain.dto.*;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintPackage;
import com.joeableframework.admin.modules.designer.domain.dto.record.ReportPrintRequest;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.core.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class ReportPrintPackageTest {
    @TempDir Path temporary;
    private static final String ORIGIN = "https://reports.example.test";

    @Test void createsVerifiablePackageAndWritesCrossLanguageFixture() throws Exception {
        var key = keys();
        var fixture = new ReportOutputTest(); var snapshot = fixture.snapshot(); var layout = fixture.layout(snapshot);
        byte[] pdf = fixture.exporter.export(snapshot, layout);
        String clientId = UUID.randomUUID().toString().replace("-", "");
        String profileId = UUID.randomUUID().toString().replace("-", "");
        var profile = new LinkedHashMap<String, Object>();
        String sheetId = snapshot.report().sheets().get(0).getSysReportSheetId();
        profile.put("profileId", profileId); profile.put("name", "fixture");
        profile.put("printerName", "fixture-printer"); profile.put("driverName", ""); profile.put("driverVersion", "");
        profile.put("paperKind", 0); profile.put("paperName", ""); profile.put("width", 210); profile.put("height", 297); profile.put("landscape", false);
        profile.put("paperSourceKind", 0); profile.put("paperSourceName", ""); profile.put("offsetX", 0); profile.put("offsetY", 0);
        profile.put("duplex", "simplex"); profile.put("color", false);
        var json = ReportJson.createMapper();
        String profileHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(json.writeValueAsBytes(profile)));
        var binding = new ReportPrintRequest.Binding(sheetId, profileId, profileHash, 1);
        var request = new ReportPrintRequest(layout, UUID.randomUUID().toString().replace("-", ""), clientId, List.of(binding), null);
        var pack = new ReportPrintPackages(temporary.resolve("private.pem").toString(), ORIGIN).prepare(request, snapshot.report(), pdf, ORIGIN, "fixture-user");
        var verifier = Signature.getInstance("SHA256withRSA"); verifier.initVerify(key.getPublic()); verifier.update(Base64.getDecoder().decode(pack.payload()));
        assertThat(verifier.verify(Base64.getDecoder().decode(pack.signature()))).isTrue();
        assertThat(Base64.getDecoder().decode(pack.pdfBase64())).containsExactly(pdf);
        var manifest = json.readValue(Base64.getDecoder().decode(pack.payload()), ReportPrintPackage.Manifest.class);
        assertThat(manifest.expiresAt() - manifest.issuedAt()).isEqualTo(120);
        assertThat(manifest.clientId()).isEqualTo(clientId); assertThat(manifest.pages()).hasSize(layout.getPages().size());
        assertThat(manifest.pdfSha256()).isEqualTo(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(pdf)));
        var output = Path.of("target/designer-verification/print-package"); Files.createDirectories(output);
        Files.writeString(output.resolve("package.json"), json.writeValueAsString(pack));
        Files.writeString(output.resolve("settings.json"), json.writeValueAsString(Map.of("clientId", clientId,
                "sites", List.of(Map.of("origin", ORIGIN, "publicKeyPem", publicPem(key))), "profiles", List.of(profile))));
        Files.writeString(output.resolve("public-key.pem"), publicPem(key));
        Files.write(output.resolve("output.pdf"), pdf);
    }
    @Test void rejectsMissingConfigurationUntrustedOriginBadBindingsAndOversizedCopies() throws Exception {
        keys(); var f = new ReportOutputTest(); var snapshot = f.snapshot(); var layout = f.layout(snapshot);
        var binding = new ReportPrintRequest.Binding(snapshot.report().sheets().get(0).getSysReportSheetId(), "c".repeat(32), "d".repeat(64), 1);
        var request = new ReportPrintRequest(layout, "a".repeat(32), "b".repeat(32), List.of(binding), null);
        assertThatThrownBy(() -> new ReportPrintPackages("", ORIGIN).prepare(request, snapshot.report(), new byte[]{1}, ORIGIN, "user")).isInstanceOf(BusinessException.class).hasMessageContaining("尚未配置");
        var signer = new ReportPrintPackages(temporary.resolve("private.pem").toString(), ORIGIN);
        assertThatThrownBy(() -> signer.prepare(request, snapshot.report(), new byte[]{1}, "https://other.example.test", "user")).isInstanceOf(BusinessException.class).hasMessageContaining("未获授权");
        assertThatThrownBy(() -> signer.prepare(new ReportPrintRequest(layout, request.requestId(), request.clientId(), List.of(), null), snapshot.report(), new byte[]{1}, ORIGIN, "user")).isInstanceOf(BusinessException.class).hasMessageContaining("每个 Sheet");
        var bad = new ReportPrintRequest(layout, request.requestId(), request.clientId(), List.of(new ReportPrintRequest.Binding(binding.sheetId(), binding.profileId(), binding.profileHash(), 100)), null);
        assertThatThrownBy(() -> signer.prepare(bad, snapshot.report(), new byte[]{1}, ORIGIN, "user")).isInstanceOf(BusinessException.class).hasMessageContaining("份数");
    }
    @Test void legacyBackgroundDefaultAndSuppressionArePreserved() throws Exception {
        assertThat(ReportJson.createMapper().readValue("{}", ReportDefinition.PrintSettings.class).isPrintBackgroundImage()).isTrue();
        var f = new ReportOutputTest(); var snapshot = f.snapshot(); var sheet = snapshot.report().sheets().get(0);
        sheet.getPrint().setBackgroundFileId("e".repeat(32)); sheet.getPrint().setPrintBackgroundImage(false);
        assertThatCode(() -> f.exporter.export(snapshot, f.layout(snapshot))).doesNotThrowAnyException();
    }
    private KeyPair keys() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA"); generator.initialize(2048); var keys = generator.generateKeyPair();
        Files.writeString(temporary.resolve("private.pem"), "-----BEGIN PRIVATE KEY-----\n" + Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(keys.getPrivate().getEncoded()) + "\n-----END PRIVATE KEY-----\n");
        return keys;
    }
    private static String publicPem(KeyPair keys) { return "-----BEGIN PUBLIC KEY-----\n" + Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(keys.getPublic().getEncoded()) + "\n-----END PUBLIC KEY-----\n"; }
}
