package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云（商企版）v1.0]
 * @date 2024/8/29
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResourceInfoDTO {
    @Schema(description = "资源包主键ID")
    private Long id;

    @Schema(description = "云存天数")
    private String cloudRecordSaveDays;

    @Schema(description = "算法场景名称")
    private String algorithmSceneName;
}
