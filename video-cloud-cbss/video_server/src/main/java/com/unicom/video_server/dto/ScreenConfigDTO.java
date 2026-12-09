package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotNull;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ScreenConfigDTO {

    @Schema(description = "视频个数: 1/4/9/16")
    @NotNull(message = "视频个数不能为空")
    private Integer videoGridCount;

    @Schema(description = "是否轮询: 0-否, 1-是")
    @NotNull(message = "是否轮询不能为空")
    private Integer pollingEnabled;
}
