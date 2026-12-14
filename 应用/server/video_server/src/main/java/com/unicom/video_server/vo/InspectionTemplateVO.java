package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class InspectionTemplateVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "模板ID")
    private Long id;

    @Schema(description = "模板名称")
    private String name;

    @Schema(description = "适用行业")
    private String industry;

    @Schema(description = "是否当前使用")
    private Integer isCurrent;

    private Integer isDefault;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "归属企业ID")
    private Long enterpriseId;

    @Schema(description = "分类列表")
    private List<InspectionCategoryVO> categories;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
