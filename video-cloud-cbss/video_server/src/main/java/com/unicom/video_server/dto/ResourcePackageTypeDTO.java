package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云（商企版）v1.0]
 * @date 2024/8/26
 */


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ResourcePackageTypeDTO {
    @Schema(description = "主键ID")
    private Integer id;

    @Schema(description = "云存天数")
    private Integer cloudRecordDays;

    @Schema(description = "场景id")
    private Integer sceneId;

    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "修改时间")
    private LocalDateTime updateTime;

    @Schema(description = "删除状态0 正常 1删除")
    private Boolean deleteStatus;
}
