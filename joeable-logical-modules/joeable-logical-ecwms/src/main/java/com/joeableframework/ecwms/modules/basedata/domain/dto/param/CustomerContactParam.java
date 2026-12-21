package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.ecwms.common.enums.GenderEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "联系人明细")
public class CustomerContactParam {

    @Size(max = 32)
    @Schema(description = "联系人主键")
    private String customerContactId;

    @PositiveOrZero
    @Schema(description = "版本号")
    private Long version;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "姓名")
    private String contactName;

    @Size(max = 100)
    @Schema(description = "英文姓名")
    private String contactNameEn;

    @Schema(description = "性别")
    private GenderEnum gender;

    @Size(max = 100)
    @Schema(description = "职务")
    private String duty;

    @Size(max = 50)
    @Schema(description = "电话")
    private String phone;

    @Size(max = 50)
    @Schema(description = "手机")
    private String mobile;

    @Size(max = 50)
    @Schema(description = "传真")
    private String fax;

    @Email
    @Size(max = 255)
    @Schema(description = "电子邮箱")
    private String email;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
