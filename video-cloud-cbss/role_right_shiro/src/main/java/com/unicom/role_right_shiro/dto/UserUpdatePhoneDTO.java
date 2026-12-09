package com.unicom.role_right_shiro.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 修改手机号请求参数
 */
@Getter
@Setter
public class UserUpdatePhoneDTO {

    @Schema(description = "新手机号")
    private String newPhone;

    @Schema(description = "手机验证码")
    private String code;
}
