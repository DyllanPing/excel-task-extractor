package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class WorkOrderSubmitDTO {

    @Schema(description = "工单ID")
    private Long id;

    @Schema(description = "整改照片URL列表")
    private String rectificationPhotoUrls;

    @Schema(description = "整改说明")
    private String rectificationRemark;
}
