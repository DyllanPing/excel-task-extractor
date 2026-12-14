package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

@Setter
@Getter
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
public class VideoPageDTO {
    /**
     * 设备主键ID
     */
    @Schema(description = "设备主键ID")
    private Long id;

    /**
     * 设备对应的用户ID
     */
    @Schema(description = "设备对应的用户ID", required = false)
    private Long userId;


    @Schema(description = "当前页数", defaultValue = "1", required = true)
    private Integer pageNum;

    /**
     * 每页有多少条数据
     */
    @Schema(description = "页面尺寸", defaultValue = "10", required = true)
    private Integer pageSize;
}
