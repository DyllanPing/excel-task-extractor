package com.unicom.video_server.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * @author yangmao
 * @date 2025/1/2 14:48
 * @description
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@JsonNaming(PropertyNamingStrategy.SnakeCaseStrategy.class)
public class CbssUserVerifyBodyDTO {

    @Schema(description = "cbss用户id")
    @NotNull(message = "user_id参数为空")
    private String userId;

    @Schema(description = "办理业务的手机号")
    @NotNull(message = "mobile_number参数为空")
    private String mobileNumber;
}
