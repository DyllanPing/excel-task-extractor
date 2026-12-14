package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @TableName store_device_relation
 */
@TableName(value = "store_device_relation")
@Data
public class StoreDeviceRelationEntity implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField(value = "store_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    @TableField(value = "equipment_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long equipmentId;

    @TableField(value = "delete_status")
    @TableLogic
    private Integer deleteStatus;

    @TableField(value = "create_time")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
