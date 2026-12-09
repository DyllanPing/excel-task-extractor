package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 设备与资源包绑定表（AI算法/平台推送）
 * 云存包绑定使用 equipment_camera.resource_id；本表仅用于 AI 算法、平台推送与资源包的绑定
 * resource_type_id 为 NULL 表示平台推送；有值表示 AI 算法
 */
@Getter
@Setter
@Schema(description = "设备与资源包绑定（AI算法/平台推送）")
@TableName("device_resource")
public class DeviceResourceEntity {

    @Schema(description = "主键ID")
    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "设备ID，关联 equipment_camera.id")
    private Long equipmentId;

    @Schema(description = "资源包ID，关联 resource_package.id")
    private Long resourceId;

    @Schema(description = "资源类型ID：NULL-平台推送；有值-AI算法（可关联 resource_package_type.id）")
    private Integer resourceTypeId;

    @Schema(description = "逻辑删除：0-未删除，1-已删除")
    private Integer deleteStatus;

    @Schema(description = "删除方式：0-正常删除，1-过期删除")
    private Integer deleteMethod;

    @Schema(description = "推送类型：0-非推送包，1-市监局，2-美团，3-淘宝闪购，4-京东")
    private Integer pushType;

    @Schema(description = "创建时间")
    private Date createTime;

    @Schema(description = "更新时间")
    private Date updateTime;
}
