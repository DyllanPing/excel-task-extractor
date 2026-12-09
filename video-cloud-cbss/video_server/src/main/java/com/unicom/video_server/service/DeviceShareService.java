package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.entity.EnterpriseDeviceShareEntity;
import com.unicom.video_server.vo.DeviceSharePreviewVO;
import com.unicom.video_server.vo.DeviceShareVO;

public interface DeviceShareService extends IService<EnterpriseDeviceShareEntity> {
    DeviceShareVO generateQRCode(Long equipmentId);
    DeviceSharePreviewVO previewQRCode(Long equipmentId, String token);
    void cancelQRCode(Long equipmentId);
    DeviceShareVO deviceQRCode(Long equipmentId);
}
