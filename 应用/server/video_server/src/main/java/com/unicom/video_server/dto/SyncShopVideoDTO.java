package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class SyncShopVideoDTO {
    private String licenseNo;
    private String supplyId;
    @Schema(description = "操作类型(1-新增,2-修改,3-删除)")
    private String operateType;
    private List<ElemeDeviceInfoDTO> deviceList;
    private String shopId;
}
