package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @TableName store
 */
@TableName(value = "store")
@Data
public class StoreEntity implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @TableField(value = "name")
    private String name;

    @TableField(value = "province")
    private String province;

    @TableField(value = "city")
    private String city;

    @TableField(value = "district")
    private String district;

    @TableField(value = "address")
    private String address;

    @TableField(value = "full_address")
    private String fullAddress;

    @TableField(value = "region")
    private String region;

    @TableField(value = "region_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long regionId;

    @TableField(value = "latitude")
    private Double latitude; // WGS84

    @TableField(value = "longitude")
    private Double longitude; // WGS84

    @TableField(value = "enterprise_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long enterpriseId;

    @TableField(value = "delete_status")
    @TableLogic
    private Integer deleteStatus;

    @TableField(value = "create_time")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @TableField(value = "update_time")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
}
