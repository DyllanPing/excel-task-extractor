package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel(value = "SyncElemeDeviceDTO", description = "淘宝设备同步请求DTO")
public class SyncElemeDeviceDTO {

    @ApiModelProperty(value = "许可证号", required = true)
    private String licenseNo;

    @ApiModelProperty(value = "操作类型(1-新增,2-修改,3-删除)", required = true)
    private String operateType;

    @ApiModelProperty(value = "资源包ID", required = true)
    private Long resourceId;

    @ApiModelProperty(value = "设备主键ID", required = true)
    private Long equipmentCameraId;

    @ApiModelProperty(value = "门店ID")
    private String shopId;

    @ApiModelProperty(value = "门店ID")
    private String subType;

    @ApiModelProperty(value = "是否过期删除")
    private Boolean isExpired;
}
