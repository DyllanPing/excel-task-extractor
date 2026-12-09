package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InspectionPhotoVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "照片ID")
    private Long id;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "巡店记录ID")
    private Long recordId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long equipmentId;

    private String equipmentName;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "门店ID")
    private Long storeId;

    @Schema(description = "门店名称")
    private String storeName;

    @Schema(description = "照片URL")
    private String photoUrl;

    @Schema(description = "照片类型")
    private String photoType;

    @Schema(description = "来源：record=巡店记录 / item=点检项")
    private String source;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
