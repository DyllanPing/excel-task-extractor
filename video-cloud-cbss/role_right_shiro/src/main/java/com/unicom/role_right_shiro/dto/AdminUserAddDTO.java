package com.unicom.role_right_shiro.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AdminUserAddDTO {

    @Schema(description = "账号（手机号）")
    @NotBlank(message = "账号不能为空")
    @Size(max = 50, message = "账号不超过50个字符")
    private String username;

    @Schema(description = "姓名")
    @NotBlank(message = "姓名不能为空")
    @Size(max = 20, message = "姓名不超过20个字符")
    private String realName;

    @Schema(description = "所属区域ID")
    @NotBlank(message = "所属区域不能为空")
    private String regionId;

    @Schema(description = "密码")
    @NotBlank(message = "密码不能为空")
    private String password;
}
