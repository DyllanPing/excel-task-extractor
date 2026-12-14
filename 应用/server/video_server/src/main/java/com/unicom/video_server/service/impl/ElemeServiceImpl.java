package com.unicom.video_server.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.unicom.video_server.component.ElemeComponent;
import com.unicom.video_server.dto.ElemeDeviceInfoDTO;
import com.unicom.video_server.dto.ElemePushDetailResp;
import com.unicom.video_server.dto.SetVideoStatusDTO;
import com.unicom.video_server.dto.SyncElemeDeviceDTO;
import com.unicom.video_server.dto.SyncShopVideoDTO;
import com.unicom.video_server.entity.ElemePushRecord;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.enums.PushTypeEnum;
import com.unicom.video_server.mapper.ElemePushRecordMapper;
import com.unicom.video_server.mapper.ResourcePackageMapper;
import com.unicom.video_server.service.DeviceResourceService;
import com.unicom.video_server.service.ElemeService;
import com.unicom.video_server.service.EquipmentCameraService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
public class ElemeServiceImpl implements ElemeService {

    @Resource
    private ElemeComponent elemeComponent;

    @Resource
    private ElemePushRecordMapper elemePushRecordMapper;

    @Resource
    private EquipmentCameraService equipmentCameraService;

    @Resource
    private DeviceResourceService deviceResourceService;

    @Resource
    private ResourcePackageMapper resourcePackageMapper;

    @Override
    public boolean validateShopVideoStatus(String licenseNo) throws Exception {
        log.info("查询门店是否入驻, licenseNo: {}", licenseNo);
        boolean result = elemeComponent.validateShopVideoStatus(licenseNo);
        log.info("查询门店是否入驻结果: {}, licenseNo: {}", result, licenseNo);
        return result;
    }

    @Override
    @Transactional
    public JSONObject syncShopVideoDevices(SyncElemeDeviceDTO dto) throws Exception {
        log.info("同步设备信息, licenseNo: {}, operateType: {}, equipmentCameraId: {}",
                dto.getLicenseNo(), dto.getOperateType(), dto.getEquipmentCameraId());

        EquipmentCameraEntity camera = equipmentCameraService.getById(dto.getEquipmentCameraId());
        if (camera == null) {
            log.warn("淘宝推送-未找到对应设备: equipmentCameraId={}", dto.getEquipmentCameraId());
            return null;
        }

        ElemeDeviceInfoDTO deviceInfo = new ElemeDeviceInfoDTO();
        if(camera.getMacAddress()!=null){
            deviceInfo.setDeviceSn(camera.getMacAddress());
        }else {
            deviceInfo.setDeviceSn(camera.getId().toString());
        }
        deviceInfo.setOutChannel(camera.getChannelId());
        deviceInfo.setDeviceName(camera.getName());
        deviceInfo.setSubType(Integer.valueOf(dto.getSubType()));

        SyncShopVideoDTO syncDTO = new SyncShopVideoDTO();
        syncDTO.setLicenseNo(dto.getLicenseNo());
        syncDTO.setOperateType(dto.getOperateType());
        syncDTO.setShopId(dto.getShopId());
        syncDTO.setSupplyId("119");
        syncDTO.setDeviceList(Collections.singletonList(deviceInfo));

        JSONObject result = elemeComponent.syncShopVideoDevices(syncDTO);
        log.info("同步设备信息结果: {}", result);

        if (result != null && result.getBooleanValue("result")) {
            String operateType = dto.getOperateType();
            Long resourceId = dto.getResourceId();

            if ("1".equals(operateType)) {
                handleBindSuccess(camera, syncDTO, deviceInfo, result, resourceId);
            } else if ("3".equals(operateType)) {
                handleUnbindSuccess(camera, syncDTO, deviceInfo, result, resourceId, dto.getIsExpired());
            } else if ("2".equals(operateType)) {
                savePushRecord(camera, syncDTO, deviceInfo, "2", 1, result.toJSONString(), resourceId);
            }

            setVideoStatusAfterSync(camera, syncDTO);
        }

        return result;
    }

    private void handleBindSuccess(EquipmentCameraEntity camera, SyncShopVideoDTO dto,
                                   ElemeDeviceInfoDTO deviceInfo, JSONObject result, Long resourceId) {

        if (resourceId != null) {
            if (!deviceResourceService.existsByEquipmentIdAndResourceIdPush(camera.getId(), resourceId, PushTypeEnum.TAOBAO_FLASH.getCode())) {
                deviceResourceService.bindPush(resourceId, Collections.singletonList(camera.getId()), PushTypeEnum.TAOBAO_FLASH.getCode());
                resourcePackageMapper.updateUsedCountById(resourceId, 1);
                log.info("淘宝推送新增-绑定推送资源包: equipmentId={}, resourceId={}", camera.getId(), resourceId);
            }
        }

        if (camera.getIsTaobao() == null || !camera.getIsTaobao()) {
            camera.setIsTaobao(true);
            camera.setTaobaoCreditCode(dto.getLicenseNo());
            equipmentCameraService.updateById(camera);
        }

        savePushRecord(camera, dto, deviceInfo, "1", 1, result.toJSONString(), resourceId);
    }

    private void handleUnbindSuccess(EquipmentCameraEntity camera, SyncShopVideoDTO dto,
                                     ElemeDeviceInfoDTO deviceInfo, JSONObject result, Long resourceId,
                                     Boolean isExpired) {
        boolean expired = isExpired != null && isExpired;
        int deleteMethod = expired ? 1 : 0;

        if (resourceId != null) {
            if (deviceResourceService.existsByEquipmentIdAndResourceIdPush(camera.getId(), resourceId, PushTypeEnum.TAOBAO_FLASH.getCode())) {
                deviceResourceService.unbindPush(resourceId, Collections.singletonList(camera.getId()), deleteMethod, PushTypeEnum.TAOBAO_FLASH.getCode());
                resourcePackageMapper.updateUsedCountById(resourceId, -1);
                log.info("淘宝推送删除-解绑推送资源包: equipmentId={}, resourceId={}, isExpired={}", camera.getId(), resourceId, expired);
            } else {
                log.warn("淘宝推送删除-设备已解绑，跳过资源包额度还原: equipmentId={}, resourceId={}", camera.getId(), resourceId);
            }
        }

        if (camera.getIsTaobao() != null && camera.getIsTaobao()) {
            camera.setIsTaobao(false);
            equipmentCameraService.updateById(camera);
        }

        elemePushRecordMapper.logicDeleteByEquipmentId(camera.getId(), deleteMethod);

        savePushRecord(camera, dto, deviceInfo, "3", 1, result.toJSONString(), resourceId);
    }

    private void setVideoStatusAfterSync(EquipmentCameraEntity camera, SyncShopVideoDTO syncDTO) {
        try {
            SetVideoStatusDTO setVideoStatusDTO = new SetVideoStatusDTO();
            setVideoStatusDTO.setDeviceSn(camera.getMacAddress());
            setVideoStatusDTO.setOutChannel(camera.getChannelId());
            setVideoStatusDTO.setSupplyId("119");
            
            Integer onlineStatus = camera.getOnline();
            String deviceStatus;
            if (onlineStatus == null || onlineStatus == 0) {
                deviceStatus = "OFFLINE";
            } else if (onlineStatus == 1) {
                deviceStatus = "ONLINE";
            } else {
                deviceStatus = "OFFLINE";
            }
            setVideoStatusDTO.setDeviceStatus(deviceStatus);
            setVideoStatusDTO.setDeviceStatusChangeReason("设备状态同步变更");
            setVideoStatusDTO.setStatusChangeTime(System.currentTimeMillis());

            JSONObject statusResult = elemeComponent.setVideoStatus(setVideoStatusDTO);
            log.info("同步设备状态结果: deviceSn={}, deviceStatus={}, result={}", 
                    camera.getMacAddress(), deviceStatus, statusResult);
        } catch (Exception e) {
            log.error("同步设备状态失败, deviceSn={}, error: {}", camera.getMacAddress(), e.getMessage(), e);
        }
    }

    private void savePushRecord(EquipmentCameraEntity camera, SyncShopVideoDTO dto,
                                ElemeDeviceInfoDTO deviceInfo, String operateType,
                                Integer pushStatus, String responseResult, Long resourceId) {
        ElemePushRecord record = new ElemePushRecord();
        record.setEquipmentId(camera.getId());
        record.setLicenseNo(dto.getLicenseNo());
        record.setShopId(dto.getShopId());
        record.setSupplyId(dto.getSupplyId());
        record.setDeviceSn(deviceInfo.getDeviceSn());
        record.setDeviceName(deviceInfo.getDeviceName());
        record.setSubType(deviceInfo.getSubType());
        record.setOperateType(operateType);
        record.setPushStatus(pushStatus);
        record.setPushTime(new Date());
        record.setResponseResult(responseResult);
        record.setDeleteStatus(0);
        record.setDeleteMethod(0);
        record.setCreateTime(new Date());
        record.setUpdateTime(new Date());

        record.setResourceId(resourceId);

        elemePushRecordMapper.insert(record);
        log.info("淘宝推送记录已保存: equipmentId={}, operateType={}", camera.getId(), operateType);
    }

    @Override
    public JSONObject setVideoStatus(SetVideoStatusDTO setVideoStatusDTO) throws Exception {
        log.info("变更设备状态, deviceSn: {}, status: {}", setVideoStatusDTO.getDeviceSn(), setVideoStatusDTO.getDeviceStatus());
        JSONObject result = elemeComponent.setVideoStatus(setVideoStatusDTO);
        log.info("变更设备状态结果: {}", result);
        return result;
    }

    @Override
    public ElemePushDetailResp getElemePushDetail(Long equipmentId) {
        EquipmentCameraEntity camera = equipmentCameraService.getById(equipmentId);
        if (camera == null) {
            return null;
        }

        LambdaQueryWrapper<ElemePushRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ElemePushRecord::getEquipmentId, equipmentId)
                .eq(ElemePushRecord::getDeleteStatus, 0)
                .eq(ElemePushRecord::getOperateType, "1")
                .orderByDesc(ElemePushRecord::getId)
                .last("LIMIT 1");
        ElemePushRecord record = elemePushRecordMapper.selectOne(wrapper);

        ElemePushDetailResp resp = new ElemePushDetailResp();
        resp.setEquipmentId(String.valueOf(camera.getId()));
        resp.setDeviceName(camera.getName());
        resp.setDeviceSn(camera.getMacAddress());
        resp.setTaobaoCreditCode(camera.getTaobaoCreditCode());

        if (record != null) {
            resp.setResourceId(String.valueOf(record.getResourceId()));
            resp.setLicenseNo(record.getLicenseNo());
            resp.setShopId(record.getShopId());
            resp.setSupplyId(record.getSupplyId());
            resp.setSubType(record.getSubType());
            resp.setPushStatus(record.getPushStatus());
            resp.setPushTime(record.getPushTime());
            resp.setDeleteStatus(record.getDeleteStatus());
            resp.setDeleteMethod(record.getDeleteMethod());
        }

        return resp;
    }
}
