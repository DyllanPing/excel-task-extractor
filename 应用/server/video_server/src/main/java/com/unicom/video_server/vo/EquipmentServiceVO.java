package com.unicom.video_server.vo;

import lombok.Data;

import java.util.List;

@Data
public class EquipmentServiceVO {
    List<ResourcePackageVO> freeResourceList;

    ResourcePackageVO configuredResource;
}
