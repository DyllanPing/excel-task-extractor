package com.unicom.video_server.vo;

import lombok.Data;
import com.fasterxml.jackson.annotation.JsonFormat;

@Data
public class InspectionCameraVO {
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;
    private String storeName;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @io.swagger.v3.oas.annotations.media.Schema(description = "摄像头ID；门店无可见摄像头时为null，该行仅用于展示门店")
    private Long equipmentId;
    private String equipmentName;
    private Integer online;
    @io.swagger.v3.oas.annotations.media.Schema(description = "当前模板中已关联的有效点检项数量")
    private Integer itemCount;
}
