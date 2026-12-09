package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.dto.CbssServiceInfoDTO;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.mapper.CbssServiceInfoMapper;
import com.unicom.video_server.po.CbssAttrInfoPO;
import com.unicom.video_server.po.CbssServiceInfoPO;
import com.unicom.video_server.service.CbssServiceInfoService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author yangmao
 * @date 2025-01-10 04:40
 * @description
 */
@Service
public class CbssServiceInfoServiceImpl extends ServiceImpl<CbssServiceInfoMapper, CbssServiceInfoPO> implements CbssServiceInfoService {

    @Resource
    private CbssServiceInfoMapper cbssServiceInfoMapper;

    @Override
    public CbssServiceInfoPO cbssServInfoDtoTrans(CbssServiceInfoDTO cbssServiceInfoDTO, String packageId) {
        CbssServiceInfoPO cbssServiceInfoPO = new CbssServiceInfoPO();
        BeanUtils.copyProperties(cbssServiceInfoDTO, cbssServiceInfoPO);
        cbssServiceInfoPO.setType(cbssServiceInfoDTO.getType());
        return cbssServiceInfoPO;
    }

    @Override
    public List<EquipmentCameraEntity> getEquipmentsByUserIdCbss(String userIdCbss, String serviceId) {
        return cbssServiceInfoMapper.getEquipmentsByUserIdCbss(userIdCbss, serviceId);
    }

    @Override
    public List<CbssAttrInfoPO> getAttrsByServiceInfo(String userIdCbss, String serviceId) {
        return cbssServiceInfoMapper.getAttrsByServiceInfo(userIdCbss, serviceId);
    }

    @Override
    public List<CbssAttrInfoPO> getAttrsByOrderId(String orderId, String serviceId) {
        return cbssServiceInfoMapper.getAttrsByOrderId(orderId, serviceId);
    }
}
