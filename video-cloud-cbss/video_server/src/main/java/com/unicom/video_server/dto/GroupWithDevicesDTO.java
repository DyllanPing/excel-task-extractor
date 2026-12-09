package com.unicom.video_server.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

// 分组详情DTO（包含设备列表）
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GroupWithDevicesDTO {
    private Long id;
    private String name;
    private Date createTime;
    private String type;
    private Integer permissionLevel;
    private List<DeviceDTO> children = new ArrayList<>();

    // 动态计算设备数量
    public Integer getDeviceCount() {
        return children.size();
    }
}
