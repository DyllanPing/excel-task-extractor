package com.unicom.role_right_shiro.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * @author LongYingzuo
 * @date 2024/1/26 17:09
 */
@Getter
@Setter
public class UserUpdatePasswordDTO {

    @Schema(description = "用户名即手机号码")
    private String username;

    @Schema(description = "密码")
    private String password;

    @Schema(description = "手机验证码")
    private String code;
}
