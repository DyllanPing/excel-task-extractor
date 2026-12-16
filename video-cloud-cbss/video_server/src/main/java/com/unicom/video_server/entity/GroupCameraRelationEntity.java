package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@TableName("group_camera_relation")
@Accessors(chain = true)
public class GroupCameraRelationEntity {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer groupId;
    private String cameraId;
    private Date bindTime;
    @TableLogic
    private Integer deleteStatus;
}