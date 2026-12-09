package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "用户资源包设备分页结果（含资源包汇总信息）")
public class PageUserResourceDeviceResultVO {

    @Schema(description = "设备列表记录")
    private List<PageUserResourceDeviceVo> records;

    @Schema(description = "总记录数")
    private long total;

    @Schema(description = "每页大小")
    private long size;

    @Schema(description = "当前页码")
    private long current;

    @Schema(description = "总页数")
    private long pages;

    @Schema(description = "资源包总数（resource_package.total_count）")
    private Integer totalCount;

    @Schema(description = "资源包已使用量（resource_package.used_count）")
    private Integer usedCount;

    @Schema(description = "资源包余量")
    private Integer resourceRemain;
}

