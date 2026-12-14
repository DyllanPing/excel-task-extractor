package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * @auth yangmao
 * @date 2024/8/19 15:25
 * @description
 */

@Getter
@Setter
@Schema(description = "资源包实体")
@TableName("resource_package")
public class ResourcePackageEntity {

    @Schema(description = "id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "订单id")
    private String orderId;

    @Schema(description = "用户id")
    private Long userId;

    @Schema(description = "资源包类型id")
    private Integer resourceTypeId;

    @Schema(description = "资源包类型：1-云存储，2-AI算法，3-平台推送")
    private Integer resourceType;

    @Schema(description = "开始时间")
    private Date startDate;

    @Schema(description = "结束时间")
    private Date endDate;

    @Schema(description = "创建时间")
    private Date createTime;

    @Schema(description = "修改时间")
    private Date updateTime;

    @Schema(description = "逻辑删除")
    private Integer deleteStatus;

    // 在此场景下，服务id等同于订单id，可以根据其唯一性实现变更流程
    @Schema(description = "服务id")
    private String serviceId;

    @Schema(description = "cbss系统中userId")
    private String userIdCbss;

    @Schema(description = "总数")
    private Integer totalCount;

    @Schema(description = "使用量")
    private Integer usedCount;

    @Schema(description = "是否为美团资源包，默认0 非")
    private Integer meiTuan;

    @Schema(description = "资源分配类型")
    private String distributeType;

    @Schema(description = "云网小微合并订单号")
    private String yunWangOrderId;

}
