package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 监控环节 级联选择 DTO类
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@ApiModel("监控环节 级联选择 DTO类")
public class LabelValueDTO {

	/**
	 * label
	 */
	private String label;

    /**
     * value
     */
    private String value;

	/**
	 * children
	 * <p>TODO 这里序列化后还是空数组,影响前端显示</p>
	 */
	@JsonInclude(value = JsonInclude.Include.ALWAYS, content = JsonInclude.Include.ALWAYS)
	private List<LabelValueDTO> children;
}
