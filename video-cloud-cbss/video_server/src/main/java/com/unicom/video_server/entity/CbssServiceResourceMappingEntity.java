package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * @author yangmao
 * @date 2026-03-23
 * @description CBSS服务资源包映射关系表
 */
@Data
@TableName("cbss_service_resource_mapping")
public class CbssServiceResourceMappingEntity {

    @Schema(description = "主键，自增")
    @TableId(type = IdType.AUTO)
    private Long id;


    @Schema(description = "服务ID")
    private String serviceId;


    @Schema(description = "资源包类型：cloud-云存包，algorithm-算法包，cascade-推送包")
    private String resourceType;

    @Schema(description = "创建时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @Schema(description = "更新时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
}
