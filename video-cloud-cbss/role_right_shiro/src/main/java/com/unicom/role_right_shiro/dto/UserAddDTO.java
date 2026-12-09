package com.unicom.role_right_shiro.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * @auth yangmao
 * @date 2024/8/15 9:36
 * @description
 */
@Getter
@Setter
@AllArgsConstructor
public class UserAddDTO {
    @Schema(description = "用户名即手机号码")
    private String username;

    @Schema(description = "地区code")
    private String regionCode;

}
