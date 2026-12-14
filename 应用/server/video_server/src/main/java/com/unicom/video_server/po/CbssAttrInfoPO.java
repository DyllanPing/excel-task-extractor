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
 * @date 2025-01-10 04:37
 * @description CBSS服务属性
 */

@Data
@TableName("cbss_attr_info")
public class CbssAttrInfoPO {

	@TableId(type = IdType.AUTO)
	@Schema(description = "主键，自增")
	private Integer id;

	@Schema(description = "service_id")
	private String serviceId;

	@Schema(description = "属性名称")
	private String attrCode;

	@Schema(description = "属性值")
	private String attrValue;

	@Schema(description = "属性生效时间")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date startDate;

	@Schema(description = "属性失效时间")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date endDate;

	@Schema(description = "创建时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date createTime;

	@Schema(description = "更新时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date updateTime;

	@Schema(description = "有效，1：是；0：否")
	private Integer valid;

	@Schema(description = "cbss的userid")
	private String userIdCbss;

	@Schema(description = "订单id")
	private String orderId;
}
