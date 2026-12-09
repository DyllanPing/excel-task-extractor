package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * @author yangmao
 * @date 2025/1/2 14:48
 * @description
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CbssUserMobileDTO {

    @Schema(description = "cbss用户id")
    private String userId;

    @Schema(description = "办理业务的手机号")
    private String mobileNumber;

}
