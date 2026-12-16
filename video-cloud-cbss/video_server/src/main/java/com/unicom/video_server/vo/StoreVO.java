package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class StoreVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "门店ID")
    private Long id;

    @Schema(description = "门店名称")
    private String name;

    @Schema(description = "省份")
    private String province;

    @Schema(description = "城市")
    private String city;

    @Schema(description = "区县")
    private String district;

    @Schema(description = "详细地址")
    private String address;

    @Schema(description = "完整地址")
    private String fullAddress;

    @Schema(description = "所属区域")
    private String region;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "区域ID")
    private Long regionId;

    @Schema(description = "纬度")
    private Double latitude;

    @Schema(description = "经度")
    private Double longitude;

    @Schema(description = "距离(km)")
    private Double distance;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "归属企业ID")
    private Long enterpriseId;

    @Schema(description = "门店名称首字母")
    private String letter;

    @Schema(description = "关联设备列表")
    private List<StoreDeviceVO> devices;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
