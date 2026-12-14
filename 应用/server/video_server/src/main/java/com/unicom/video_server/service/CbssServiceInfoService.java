package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.CbssServiceInfoDTO;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.po.CbssAttrInfoPO;
import com.unicom.video_server.po.CbssServiceInfoPO;

import java.util.List;

/**
 * @author yangmao
 * @date 2025-01-10 04:40
 * @description
 */
public interface CbssServiceInfoService extends IService<CbssServiceInfoPO> {

    CbssServiceInfoPO cbssServInfoDtoTrans(CbssServiceInfoDTO serviceInfoDTO, String orderId);

    List<EquipmentCameraEntity> getEquipmentsByUserIdCbss(String userIdCbss, String serviceId);

    List<CbssAttrInfoPO> getAttrsByServiceInfo(String userIdCbss, String serviceId);

    /**
     * 根据订单号和服务ID查询属性（每个属性类型取最新一条）
     */
    List<CbssAttrInfoPO> getAttrsByOrderId(String orderId, String serviceId);
}
