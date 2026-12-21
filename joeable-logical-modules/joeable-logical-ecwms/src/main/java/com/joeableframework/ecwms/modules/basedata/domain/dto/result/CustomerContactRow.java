package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.ecwms.common.enums.GenderEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "联系人信息")
public class CustomerContactRow {

    @Schema(description = "联系人主键")
    private String customerContactId;

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "姓名")
    private String contactName;

    @Schema(description = "英文姓名")
    private String contactNameEn;

    @Schema(description = "性别")
    private GenderEnum gender;

    @Schema(description = "职务")
    private String duty;

    @Schema(description = "电话")
    private String phone;

    @Schema(description = "手机")
    private String mobile;

    @Schema(description = "传真")
    private String fax;

    @Schema(description = "电子邮箱")
    private String email;

    @Schema(description = "备注")
    private String remark;
}
