package com.unicom.video_server.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;


/**
 * 订单信息
 * @author yangmao
 * @date 2025-01-10 04:39
 * @description CBSS资源包
 */

@Data
@TableName("cbss_order_info")
public class CbssOrderInfoPO {

	@Schema(description = "主键，自增")
	@TableId(type = IdType.AUTO)
	private Integer id;

	@Schema(description = "订单编号")
	private String orderId;

	@Schema(description = "下单时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date orderTime;

	@Schema(description = "CBSS用户id，与宽带号码一对一")
	private String userIdCbss;

	@Schema(description = "宽带号码")
	private String serialNumber;

	@Schema(description = "用户省份")
	private String provinceCode;

	@Schema(description = "用户地市")
	private String eparchyCode;

	@Schema(description = "用户状态变更")
	private String userStatus;

	@Schema(description = "订单来源：1普通CBSS，2云网小微")
	private String orderSource;

	@Schema(description = "创建时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date createTime;

	@Schema(description = "更新时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date updateTime;

	@Schema(description = "是否撤单，0：否；1：是")
	private String isRevoke;
}
