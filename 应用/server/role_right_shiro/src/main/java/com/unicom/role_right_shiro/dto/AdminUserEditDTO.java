package com.unicom.role_right_shiro.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AdminUserEditDTO {

    @Schema(description = "主键")
    @NotNull(message = "主键不能为空")
    private Long id;

    @Schema(description = "姓名")
    @Size(max = 20, message = "姓名不超过20个字符")
    private String realName;

    @Schema(description = "所属区域ID")
    private String regionId;

    @Schema(description = "手机号（账号，选填，不填则不修改，仅云网小微用户支持修改）")
    @Size(max = 20, message = "手机号不超过20个字符")
    private String username;

    @Schema(description = "密码（选填，不填则不修改）")
    private String password;
}
