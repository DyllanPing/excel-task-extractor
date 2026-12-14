package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.PropertyNamingStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;
import java.util.List;


/**
 * @author yangmao
 * @date 2025-01-10 04:39
 * @description CBSS资源包
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@JsonNaming(PropertyNamingStrategy.SnakeCaseStrategy.class)
public class CbssOrderInfoBodyDTO {

	@Schema(description = "用户省份信息")
	private String provinceCode;

	@Schema(description = "用户地市信息")
	private String eparchyCode;

	@Schema(description = "用户区县信息")
	private String countyCode;

	@Schema(description = "CBSS用户id，与宽带号码一对一")
	private String userId;

	@Schema(description = "宽带号码")
	private String serialNumber;

	@Schema(description = "用户状态变更，0：开户；1：业务变更；10：停机；11：开机")
	private String userStatus;

	@Schema(description = "订单编号")
	private String orderId;

	@Schema(description = "订单来源：1普通CBSS，2云网小微")
	private String orderSource;

	@Schema(description = "下单时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private String orderTime;

	@Schema(description = "服务list")
	private List<CbssServiceInfoDTO> servList;

}
