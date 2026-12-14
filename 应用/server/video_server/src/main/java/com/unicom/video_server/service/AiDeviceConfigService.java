package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.AiDeviceConfigDTO;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import com.unicom.video_server.entity.AiDeviceConfigEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.vo.AiConfigureDeviceVO;

/**
* @author marhoosh
* @description 针对表【ai_device_config】的数据库操作Service
* @createDate 2024-08-09 14:24:47
*/
public interface AiDeviceConfigService extends IService<AiDeviceConfigEntity> {

    void insertOrUpdate(AiDeviceConfigDTO aiDeviceConfigDTO);

    //删除ai配置，同时删除ai算法
    boolean delete(EquipmentCameraEntity entity);

     /**
      * 按算法集合删除指定设备的部分 AI 配置（只删除传入算法对应的配置）
      */
     boolean deleteByAlgorithms(EquipmentCameraEntity entity, java.util.List<AiAlgorithmEntity> algorithms);

    /**
     * 查询某设备、某算法在“任意资源包”下的配置详情（历史行为保持兼容）
     */
    AiConfigureDeviceVO getDetail(Long equipmentId,Long algorithmId);

    /**
     * 查询某设备、某算法在“指定 AI 资源包”下的配置详情：
     * 仅当设备已通过 device_resource 绑定到该资源包，且算法属于该资源包场景时才返回数据。
     */
    AiConfigureDeviceVO getDetailByResource(Long resourceId, Long equipmentId, Long algorithmId);

    void updateIsStarted(Long equipmentId,Long algorithmId,Boolean isStarted);

    void disableAllByEquipmentId(Long equipmentId);

    void enableAllByEquipmentId(Long equipmentId);
}
