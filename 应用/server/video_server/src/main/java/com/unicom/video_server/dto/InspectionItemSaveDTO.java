package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class InspectionItemSaveDTO {

    @NotNull(message = "分类ID不能为空")
    @Schema(description = "所属分类ID", required = true)
    private Long categoryId;

    @NotBlank(message = "点检项名称不能为空")
    @Schema(description = "点检项名称", required = true)
    private String name;

    @Schema(description = "检查标准")
    private String standard;

    @Schema(description = "兼容旧请求，分值由服务端自动分配，此字段不参与计算")
    private Integer score;

    @Schema(description = "罚款金额")
    private BigDecimal fineAmount;

    @Schema(description = "排序")
    private Integer sortOrder;
}
