package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class InspectionCategorySaveDTO {

    @NotNull(message = "模板ID不能为空")
    @Schema(description = "所属模板ID", required = true)
    private Long templateId;

    @NotBlank(message = "分类名称不能为空")
    @Schema(description = "分类名称", required = true)
    private String name;

    @Schema(description = "分类图标", defaultValue = "📋")
    private String icon;

    @Schema(description = "排序")
    private Integer sortOrder;
}
