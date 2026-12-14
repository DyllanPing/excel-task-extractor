package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.po.CbssAttrInfoPO;
import com.unicom.video_server.po.CbssServiceInfoPO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yangmao
 * @date 2025-01-10 04:40
 * @description
 */
public interface CbssServiceInfoMapper extends BaseMapper<CbssServiceInfoPO> {

    List<EquipmentCameraEntity> getEquipmentsByUserIdCbss(@Param("userIdCbss") String userIdCbss, @Param("serviceId") String serviceId);

    List<CbssAttrInfoPO> getAttrsByServiceInfo(@Param("userIdCbss") String userIdCbss, @Param("serviceId") String serviceId);

    List<CbssAttrInfoPO> getAttrsByOrderId(@Param("orderId") String orderId, @Param("serviceId") String serviceId);

}
