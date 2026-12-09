package com.unicom.video_server.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;


/**
 * @author yangmao
 * @date 2025-01-10 04:40
 * @description CBSS服务和系统资源包类型映射
 */

@Data
@TableName("cbss_service_resource_mappping")
public class CbssServiceResourceMapppingPO {

	@Schema(description = "主键，自增")
	@TableId(type = IdType.AUTO)
	private Integer id;

	@Schema(description = "服务编号")
	private String serviceId;

	@Schema(description = "资源类型")
	private String resourceType;

	@Schema(description = "创建时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date createTime;

	@Schema(description = "更新时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date updateTime;
}
