package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotBlank;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class InspectionTemplateSaveDTO {

    @Schema(description = "模板名称", required = true)
    @NotBlank(message = "模板名称不能为空")
    private String name;

    @Schema(description = "适用行业")
    private String industry;
}
