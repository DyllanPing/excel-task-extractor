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
public class CloudRecordDTO {

    @Schema(description = "设备id")
    private Long id;

    @Schema(description = "日期")
    private String dateDay;

    @Schema(description = "页数", defaultValue = "1")
    private Integer pageNum;

    @Schema(description = "每页大小", defaultValue = "10")
    private Integer pageSize;
}
