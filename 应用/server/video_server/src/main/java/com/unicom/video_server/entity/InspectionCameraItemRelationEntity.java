package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;

@Data
@TableName("inspection_camera_item_relation")
public class InspectionCameraItemRelationEntity {
    @TableId(type = IdType.ASSIGN_ID)
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long enterpriseId;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long equipmentId;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long itemId;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long creatorId;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
