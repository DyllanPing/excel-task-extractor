package com.unicom.video_server.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

/**
 * @author yangmao
 * @date 2025/1/2 14:48
 * @description
 */

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@JsonNaming(PropertyNamingStrategy.SnakeCaseStrategy.class)
public class CbssUserVerificationVO {

    @Schema(description = "校验结果")
    private boolean verification;

    @Schema(description = "手机号被占用的用户id")
    private Set<String> userId;

}
