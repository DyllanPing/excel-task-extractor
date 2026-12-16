package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;


@Data
public class AiAlgorithmVO {
    @Schema(description = "算法主键")
    private Long id;

    @Schema(description = "算法名称")
    private String algorithmName;

    @Schema(description = "算法编码")
    private String algorithmCode;

    @Schema(description = "算法场景资源包名称")
    private String resourceAlgorithmSceneName;
}
