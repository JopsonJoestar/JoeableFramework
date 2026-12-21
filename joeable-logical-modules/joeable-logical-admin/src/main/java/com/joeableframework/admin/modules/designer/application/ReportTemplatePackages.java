package com.joeableframework.admin.modules.designer.application;

import com.joeableframework.admin.modules.designer.engine.ReportException;

import tools.jackson.databind.ObjectMapper;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.admin.modules.designer.dto.record.Contents;
import com.joeableframework.admin.modules.designer.dto.record.Inspection;
import com.joeableframework.admin.modules.designer.dto.record.Manifest;
import com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator;
import com.joeableframework.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import java.io.*;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.zip.*;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

/** 模板包只搬运设计和受控图片，不执行数据查询，也不持久化模板。 */
@Component
@RequiredArgsConstructor
public class ReportTemplatePackages {
    private static final int MAX_PACKAGE = 30 * 1024 * 1024;
    private static final int MAX_CONTENT = 100 * 1024 * 1024;
    private final ReportFiles files;
    private final ReportFonts fonts;
    private final ReportDefinitionValidator validator;
    private final ObjectMapper json = ReportJson.createMapper();

    public byte[] export(ReportDefinition source, Map<String,String> drillTargets) {return export(source,drillTargets,Map.of());}
    public byte[] export(ReportDefinition source, Map<String,String> drillTargets,Map<String,String> drillSheets) {
        try {
            ReportDefinition definition=json.convertValue(source,ReportDefinition.class); definition.setThumbnailFileId(null);
            validator.validate(definition);
            Map<String,byte[]> entries=new LinkedHashMap<>(); Map<String,String> hashes=new LinkedHashMap<>();
            byte[] design=json.writeValueAsBytes(definition); entries.put("definition.json",design);
            for(String id:files.ids(definition)) { byte[] image=files.read(source,id);entries.put("assets/"+id+".png",image);hashes.put(id,hash(image)); }
            entries.put("manifest.json",json.writeValueAsBytes(new Manifest(1,hash(design),hashes,drillTargets,drillSheets)));
            require(entries.values().stream().mapToLong(v->v.length).sum()<=MAX_CONTENT,"模板包内容超过 100MB");
            ByteArrayOutputStream output=new ByteArrayOutputStream();
            try(ZipOutputStream zip=new ZipOutputStream(output)) {for(var entry:entries.entrySet()){zip.putNextEntry(new ZipEntry(entry.getKey()));zip.write(entry.getValue());zip.closeEntry();}}
            require(output.size()<=MAX_PACKAGE,"模板包超过 30MB"); return output.toByteArray();
        } catch(IOException ex){throw new ReportException("模板包导出失败", ex);}
    }

    public Contents read(MultipartFile file) {
        require(file!=null&&!file.isEmpty()&&file.getSize()<=MAX_PACKAGE,"请选择不超过 30MB 的模板 ZIP");
        try { return read(file.getInputStream()); }
        catch (IOException exception) { throw new ReportException("模板包无法读取或格式无效", exception); }
    }

    public Contents read(byte[] bytes) {
        require(bytes != null && bytes.length > 0 && bytes.length <= MAX_PACKAGE, "请选择不超过 30MB 的模板 ZIP");
        return read(new ByteArrayInputStream(bytes));
    }

    private Contents read(InputStream input) {
        try {
            Map<String,byte[]> entries=new LinkedHashMap<>(); long total=0;
            try(ZipInputStream zip=new ZipInputStream(input)) {
                ZipEntry entry;byte[] buffer=new byte[8192];
                while((entry=zip.getNextEntry())!=null) {
                    String name=entry.getName();
                    require(!entry.isDirectory()&&(name.equals("definition.json")||name.equals("manifest.json")||name.matches("assets/[a-f0-9]{32}\\.png")),"模板包包含非法路径或未支持的条目");
                    require(!entries.containsKey(name)&&entries.size()<4022,"模板包条目重复或过多");
                    ByteArrayOutputStream bytes=new ByteArrayOutputStream();int count;
                    while((count=zip.read(buffer))!=-1){total+=count;require(total<=MAX_CONTENT,"模板包累计解压内容超过 100MB");bytes.write(buffer,0,count);}
                    entries.put(name,bytes.toByteArray());zip.closeEntry();
                }
            }
            require(entries.containsKey("manifest.json")&&entries.containsKey("definition.json"),"模板包缺少清单或设计");
            Manifest manifest=json.readValue(entries.get("manifest.json"),Manifest.class);
            require(manifest.version()==1&&manifest.assets()!=null&&manifest.drillTargets()!=null&&manifest.drillSheets()!=null,"不支持的模板包版本或清单");
            for(var target:manifest.drillTargets().entrySet())require(target.getKey().matches("[a-f0-9]{32}")&&target.getValue()!=null&&!target.getValue().isBlank()&&target.getValue().length()<=50,"钻取模板依赖无效");
            for(var target:manifest.drillSheets().entrySet())require(target.getKey().matches("[a-f0-9]{32}")&&target.getValue()!=null&&!target.getValue().isBlank()&&target.getValue().length()<=31,"钻取工作表依赖无效");
            require(hash(entries.get("definition.json")).equals(manifest.definitionHash()),"模板设计校验失败");
            ReportDefinition definition=json.readValue(entries.get("definition.json"),ReportDefinition.class);validator.validate(definition);
            require(definition.getThumbnailFileId()==null,"模板包不能携带缩略图");
            Set<String> internal=new HashSet<>();
            definition.getSheets().forEach(sheet->{internal.add(sheet.getSysReportSheetId());sheet.getCells().forEach(cell->internal.add(cell.getId()));sheet.getRegions().forEach(region->internal.add(region.getId()));sheet.getLayers().forEach(layer->internal.add(layer.getId()));});
            definition.getDatasets().forEach(dataset->{internal.add(dataset.getSysReportDatasetId());dataset.getFields().forEach(field->internal.add(field.getSysReportDatasetFieldId()));dataset.getParams().forEach(param->internal.add(param.getSysReportDatasetParamId()));});definition.getLinks().forEach(link->internal.add(link.getSysReportLinkId()));
            require(Collections.disjoint(internal,manifest.drillTargets().keySet())&&Collections.disjoint(internal,manifest.drillSheets().keySet()),"外部依赖标识不能覆盖模板内部标识");
            require(files.ids(definition).equals(manifest.assets().keySet()),"模板图片清单与设计不一致");
            require(entries.size()==manifest.assets().size()+2,"模板包包含未声明的条目");
            Map<String,byte[]> assets=new LinkedHashMap<>();
            for(var asset:manifest.assets().entrySet()) {
                require(asset.getKey().matches("[a-f0-9]{32}"),"模板图片标识无效");byte[] image=entries.get("assets/"+asset.getKey()+".png");
                require(image!=null&&hash(image).equals(asset.getValue()),"模板图片缺失或校验失败");
                assets.put(asset.getKey(),ReportFiles.normalize(image));
            }
            Set<String> targetIds=new HashSet<>();definition.getLinks().stream().filter(l->"REPORT_DRILL".equals(l.getLinkType())).forEach(l->targetIds.add(Objects.toString(l.getConfig().get("targetReportId"),"")));
            targetIds.remove(definition.getSysReportId());require(targetIds.equals(manifest.drillTargets().keySet()),"钻取目标依赖清单不一致");
            Set<String> sheetIds=new HashSet<>();
            for(var link:definition.getLinks())if("REPORT_DRILL".equals(link.getLinkType())&&!Objects.equals(definition.getSysReportId(),link.getConfig().get("targetReportId"))&&link.getConfig().get("targetSheetId")!=null)sheetIds.add(link.getConfig().get("targetSheetId").toString());
            require(sheetIds.equals(manifest.drillSheets().keySet()),"钻取工作表依赖清单不一致");
            require(assets.values().stream().mapToLong(v->v.length).sum()+entries.get("definition.json").length<=MAX_CONTENT,"规范化后的模板内容超过 100MB");
            return new Contents(definition,assets,manifest.drillTargets(),manifest.drillSheets());
        } catch(BusinessException ex){throw ex;}catch(IOException | RuntimeException ex){throw new ReportException("模板包无法读取或格式无效", ex);}
    }

    public Inspection inspect(Contents contents, Set<String> providers, Set<String> targetCodes) {
        ReportDefinition definition=contents.definition();List<String> missing=new ArrayList<>();
        definition.getDatasets().stream().map(ReportDefinition.Dataset::getProviderCode).distinct()
            .filter(code->!Set.of("designer.api","designer.feign","designer.static-json").contains(code)&&!providers.contains(code)).forEach(code->missing.add("业务提供器："+code));
        contents.drillTargets().values().stream().distinct().filter(code->!targetCodes.contains(code)).forEach(code->missing.add("钻取模板："+code));
        Set<String> checked=new HashSet<>();
        for(var sheet:definition.getSheets()) for(var cell:sheet.getCells()) {
            List<ReportDefinition.Style> styles=new ArrayList<>();styles.add(cell.getStyle());cell.getConditions().forEach(c->styles.add(c.getStyle()));
            for(var style:styles) if(checked.add(style.getFontFamily()+":"+style.isBold()+":"+style.isItalic())) {
                try{fonts.face(style.getFontFamily(),style.isBold(),style.isItalic());}catch(BusinessException ex){missing.add("字体："+style.getFontFamily());}
            }
        }
        return new Inspection(definition.getReportName(),definition.getReportCode(),definition.getSheets().size(),definition.getDatasets().size(),contents.assets().size(),missing.stream().distinct().toList());
    }
    public Map<String,String> upload(Contents contents) {
        Map<String,String> ids=new HashMap<>();contents.assets().forEach((id,bytes)->ids.put(id,files.upload(new ImagePart(bytes)).getSysFileId()));return ids;
    }
    private static String hash(byte[] bytes) {
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));}catch(NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}
    }
    record ImagePart(byte[] bytes) implements MultipartFile {
        @Override public String getName(){return "file";}
        @Override public String getOriginalFilename(){return "report.png";}
        @Override public String getContentType(){return "image/png";}
        @Override public boolean isEmpty(){return bytes.length==0;}
        @Override public long getSize(){return bytes.length;}
        @Override public byte[] getBytes(){return bytes;}
        @Override public InputStream getInputStream(){return new ByteArrayInputStream(bytes);}
        @Override public void transferTo(File destination)throws IOException{Files.write(destination.toPath(),bytes);}
    }
}
