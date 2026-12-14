package com.unicom.role_right_shiro.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * @auth yangmao
 * @date 2024/8/22 15:25
 * @description
 */

@Getter
@Setter
public class UserUpdateDTO {

    @Schema(description = "用户id")
    private Long id;

    @Schema(description = "头像文件")
    private String profilePic;
}
