package com.unicom.role_right_shiro.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * @auth yangmao
 * @date 2024/8/15 9:27
 * @description
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class LoginPhoneDTO {
    @Schema(description = "短信验证码")
    private String code;
    @Schema(description = "用户名即手机号码")
    private String username;
}
