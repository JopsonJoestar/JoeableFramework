package com.joeableframework.admin.modules.designer;

import tools.jackson.databind.node.ObjectNode;
import com.joeableframework.admin.modules.designer.application.*;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition.*;
import com.joeableframework.admin.modules.designer.engine.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.HexFormat;
import java.util.zip.*;
import javax.imageio.ImageIO;
import static com.joeableframework.admin.modules.designer.ReportEngineTest.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportTemplatePackagesTest {
    final ReportFiles files=mock(ReportFiles.class);
    final ReportTemplatePackages packages=new ReportTemplatePackages(files,new ReportFonts(""),new ReportDefinitionValidator(new ReportExpressions()));
    ReportTemplatePackagesTest(){when(files.ids(any())).thenCallRealMethod();}
    MockMultipartFile file(byte[] bytes){return new MockMultipartFile("file","template.zip","application/zip",bytes);}
    @Test void designAndNormalizedAssetsRoundTripWithoutQueriesOrUploads() throws Exception {
        var d=template();var s=d.getSheets().get(0);var layer=new Layer();layer.setId(id());layer.setType("IMAGE");layer.setFileId(id());layer.setImageFit("COVER");s.getLayers().add(layer);
        s.getPrint().setBackgroundFileId(layer.getFileId());cell(s,0,0,"保留数据和中文");
        ByteArrayOutputStream image=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(2,3,BufferedImage.TYPE_INT_RGB),"PNG",image);
        when(files.read(d,layer.getFileId())).thenReturn(image.toByteArray());
        byte[] zip=packages.export(d,Map.of());var contents=packages.read(file(zip));
        assertThat(contents.assets()).hasSize(1);assertThat(contents.definition().getSheets().get(0).getLayers().get(0).getImageFit()).isEqualTo("COVER");
        assertThat(contents.definition().getSheets().get(0).getCells().get(0).getValue()).isEqualTo("保留数据和中文");
        assertThat(packages.inspect(contents,Set.of(),Set.of()).missingDependencies()).isEmpty();verify(files,never()).upload(any());
    }
    @Test void dependenciesAreInspectedWithoutExecutingBusinessQueries() {
        var d=template();dataset(d,"data","name");var contents=packages.read(file(packages.export(d,Map.of())));
        assertThat(packages.inspect(contents,Set.of(),Set.of()).missingDependencies()).containsExactly("业务提供器：test.provider");
        assertThat(packages.inspect(contents,Set.of("test.provider"),Set.of()).missingDependencies()).isEmpty();
    }

    @Test void externalApiReferencesRoundTripAndUnsupportedRemoteProvidersAreReported() {
        var definition = template();
        var source = dataset(definition, "remote", "number");
        source.setProviderCode("designer.api");
        source.setConfig(Map.of("url", "https://external.example/reports/orders", "method", "POST",
                "parameterMode", "JSON", "authRef", "partner"));
        var contents = packages.read(file(packages.export(definition, Map.of())));
        assertThat(contents.definition().getDatasets().getFirst().getConfig()).isEqualTo(source.getConfig());
        assertThat(packages.inspect(contents, Set.of(), Set.of()).missingDependencies()).isEmpty();
        source.setProviderCode("designer.feign");
        assertThatThrownBy(() -> packages.read(packages.export(definition, Map.of()))).hasMessageContaining("Feign");
    }

    @Test void traversalUnknownEntriesBrokenHashesAndVersionsAreRejected() throws Exception {
        for(String path:List.of("../secret","/absolute","assets/../../secret","unknown.json","assets\\bad.png")){
            assertThatThrownBy(()->packages.read(file(zip(Map.of(path,new byte[]{1}))))).hasMessageContaining("非法路径");
        }
        byte[] good=packages.export(template(),Map.of());Map<String,byte[]> entries=entries(good);
        entries.put("definition.json","{}".getBytes(StandardCharsets.UTF_8));
        byte[] broken=zip(entries);assertThatThrownBy(()->packages.read(file(broken))).hasMessageContaining("校验失败");
        entries=entries(good);entries.put("manifest.json",new String(entries.get("manifest.json"),StandardCharsets.UTF_8).replace("\"version\":1","\"version\":2").getBytes(StandardCharsets.UTF_8));
        byte[] unsupported=zip(entries);assertThatThrownBy(()->packages.read(file(unsupported))).hasMessageContaining("版本");
    }
    @Test void missingAssetsAndUnexpectedThumbnailAreRejected() throws Exception {
        var d=template();d.setThumbnailFileId(id());byte[] exported=packages.export(d,Map.of());assertThat(packages.read(file(exported)).definition().getThumbnailFileId()).isNull();
        Map<String,byte[]> entries=entries(exported);entries.remove("definition.json");
        assertThatThrownBy(()->packages.read(file(zip(entries)))).hasMessageContaining("缺少");
    }

    @Test void integerTemplatesRoundTripButLegacyCodesFailEvenWithAValidPackageHash() throws Exception {
        var definition = template(); var dataset = dataset(definition, "numbers", "quantity");
        dataset.getFields().get(0).setDataType("INTEGER");
        dataset.getParams().add(new ReportRuntimeTest().param("amounts", "DECIMAL_ARRAY", List.of("1.25")));
        byte[] canonical = packages.export(definition, Map.of());
        assertThat(packages.read(file(canonical)).definition().getDatasets().get(0).getFields().get(0).getDataType()).isEqualTo("INTEGER");
        var json = ReportJson.createMapper();
        for (String oldType : List.of("NUMBER", "NUMBER_ARRAY")) {
            var entries = entries(canonical);
            var design = json.readTree(entries.get("definition.json"));
            var target = design.get("datasets").get(0).get(oldType.equals("NUMBER") ? "fields" : "params").get(0);
            ((ObjectNode) target).put("dataType", oldType);
            byte[] changed = json.writeValueAsBytes(design); entries.put("definition.json", changed);
            var manifest = (ObjectNode) json.readTree(entries.get("manifest.json"));
            manifest.put("definitionHash", HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(changed)));
            entries.put("manifest.json", json.writeValueAsBytes(manifest));
            byte[] legacy = zip(entries);
            assertThatThrownBy(() -> packages.read(file(legacy))).hasMessageContaining("数据类型无效");
        }
    }
    private static Map<String,byte[]> entries(byte[] bytes)throws IOException {
        Map<String,byte[]> entries=new LinkedHashMap<>();try(var zip=new ZipInputStream(new ByteArrayInputStream(bytes))){ZipEntry entry;while((entry=zip.getNextEntry())!=null)entries.put(entry.getName(),zip.readAllBytes());}return entries;
    }
    private static byte[] zip(Map<String,byte[]> entries)throws IOException {
        ByteArrayOutputStream output=new ByteArrayOutputStream();try(var zip=new ZipOutputStream(output)){for(var entry:entries.entrySet()){zip.putNextEntry(new ZipEntry(entry.getKey()));zip.write(entry.getValue());zip.closeEntry();}}return output.toByteArray();
    }
}
