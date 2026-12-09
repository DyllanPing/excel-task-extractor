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
 * @date 2025-01-10 04:40
 * @description
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@JsonNaming(PropertyNamingStrategy.SnakeCaseStrategy.class)
public class CbssServiceInfoDTO {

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

	@Schema(description = "服务属性list")
	private List<CbssAttrInfoDTO> attrList;

	@Schema(description = "服务类型：cloud-云存包，algorithm-算法包，cascade-推送包，bundle-套包")
	private String type;

}
