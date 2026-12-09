package com.unicom.role_right_shiro.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class CaptchaVO {
    @Schema(description = "图片唯一Key值")
    private String key;

    @Schema(description = "图片base64")
    private String image;
}
