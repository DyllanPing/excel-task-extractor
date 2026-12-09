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
 * @description
 */

@Data
@TableName("cbss_service_info")
public class CbssServiceInfoPO {

	@Schema(description = "主键，自增")
	@TableId(type = IdType.AUTO)
	private Integer id;

//	@Schema(description = "资源编号，proj_resource.id")
//	private Integer resourceId;

	@Schema(description = "cbss用户编码")
	private String userIdCbss;

	@Schema(description = "订单编号")
	private String orderId;

	@Schema(description = "服务编号")
	private String serviceId;

	@Schema(description = "操作类型")
	private String modifyTag;

	@Schema(description = "服务生效时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date startDate;

	@Schema(description = "服务失效时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date endDate;

	@Schema(description = "创建时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date createTime;

	@Schema(description = "更新时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date updateTime;

	@Schema(description = "手机号")
	private String mobileNumber;

	@Schema(description = "服务类型：cloud-云存包，algorithm-算法包，cascade-推送包，bundle-套包")
	private String type;

}
