package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class UserDeviceServiceVO {
    @Schema(description = "用户设备服务列表")
    private List<UserDeviceServiceListVO> userDeviceServiceList = new ArrayList<>();

    @Schema(description = "可配置资源包数量")
    private Integer freeResourceCount = 0;
}
