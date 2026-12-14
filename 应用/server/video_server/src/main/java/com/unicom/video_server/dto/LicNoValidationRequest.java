package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 许可证号验证请求DTO
 * @author caiguangzhou
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("许可证号验证请求DTO")
public class LicNoValidationRequest {

	@ApiModelProperty("许可证号集合")
    private List<String> data;
}
