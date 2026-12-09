package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class SceneResourceRemainVO {

    @Schema(description = "场景ID")
    private Integer sceneId;

    @Schema(description = "场景名称")
    private String sceneName;

    @Schema(description = "该场景下资源包总额度之和")
    private Integer totalCount;

    @Schema(description = "该场景下已使用额度之和")
    private Integer usedCount;

    @Schema(description = "该场景下剩余额度（totalCount - usedCount，最低为0）")
    private Integer remainCount;
}

