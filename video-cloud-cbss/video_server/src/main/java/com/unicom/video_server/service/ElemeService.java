package com.unicom.video_server.service;

import com.alibaba.fastjson.JSONObject;
import com.unicom.video_server.dto.ElemePushDetailResp;
import com.unicom.video_server.dto.SetVideoStatusDTO;
import com.unicom.video_server.dto.SyncElemeDeviceDTO;
import com.unicom.video_server.dto.SyncShopVideoDTO;

public interface ElemeService {

    boolean validateShopVideoStatus(String licenseNo) throws Exception;

    JSONObject syncShopVideoDevices(SyncElemeDeviceDTO dto) throws Exception;

    JSONObject setVideoStatus(SetVideoStatusDTO setVideoStatusDTO) throws Exception;

    ElemePushDetailResp getElemePushDetail(Long equipmentId);
}
