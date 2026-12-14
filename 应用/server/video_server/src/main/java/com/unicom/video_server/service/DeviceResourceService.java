package com.unicom.video_server.service;

import com.unicom.video_server.entity.DeviceResourceEntity;

import java.util.List;

/**
 * 设备与资源包绑定（AI算法/平台推送）
 */
public interface DeviceResourceService {

    /**
     * 平台推送：批量绑定设备到资源包（resource_type_id 为 NULL）
     */
    void bindPush(Long resourceId, List<Long> equipmentIds, Integer pushType);

    /**
     * 平台推送：解绑设备（软删除）
     */
    void unbindPush(Long resourceId, List<Long> equipmentIds, Integer pushType);

    /**
     * 平台推送：解绑设备（软删除）
     * @param deleteMethod 删除方式：0-正常删除，1-过期删除
     */
    void unbindPush(Long resourceId, List<Long> equipmentIds, Integer deleteMethod, Integer pushType);

    /**
     * 平台推送：解绑单设备
     */
    void unbindPush(Long resourceId, Long equipmentId, Integer pushType);

    /**
     * 平台推送：统计该资源包下已绑定设备数
     */
    int countByResourceIdPush(Long resourceId, Integer pushType);

    /**
     * 平台推送：设备是否已绑定该资源包
     */
    boolean existsByEquipmentIdAndResourceIdPush(Long equipmentId, Long resourceId, Integer pushType);

    /**
     * 平台推送：查询该资源包下已绑定的设备 ID 列表
     */
    List<Long> listEquipmentIdsByResourceIdPush(Long resourceId, Integer pushType);

    /**
     * 平台推送：查询该资源包下已绑定的所有设备 ID 列表（不限定 pushType）
     */
    List<Long> listEquipmentIdsByResourceIdPushAll(Long resourceId);

    /**
     * AI 算法：批量绑定设备到资源包
     */
    void bindAi(Long resourceId, Integer resourceTypeId, List<Long> equipmentIds);

    /**
     * AI 算法：解绑设备（软删除）
     */
    void unbindAi(Long resourceId, Integer resourceTypeId, List<Long> equipmentIds);

    /**
     * AI 算法：解绑设备（软删除）
     * @param deleteMethod 删除方式：0-正常删除，1-过期删除
     */
    void unbindAi(Long resourceId, Integer resourceTypeId, List<Long> equipmentIds, Integer deleteMethod);

    /**
     * AI 算法：解绑单设备
     */
    void unbindAi(Long resourceId, Long equipmentId, Integer resourceTypeId);

    /**
     * AI 算法：统计该资源包下已绑定设备数
     */
    int countByResourceIdAi(Long resourceId, Integer resourceTypeId);

    /**
     * AI 算法：设备是否已绑定该资源包
     */
    boolean existsByEquipmentIdAndResourceIdAi(Long equipmentId, Long resourceId, Integer resourceTypeId);

    /**
     * AI 算法：查询该资源包下已绑定的设备 ID 列表
     */
    List<Long> listEquipmentIdsByResourceIdAi(Long resourceId, Integer resourceTypeId);

    /**
     * 平台推送：获取设备绑定的推送资源包 ID（无则 null）
     */
    Long getResourceIdByEquipmentIdForPush(Long equipmentId, Integer pushType);

    /**
     * 获取设备绑定的 AI 资源包 ID（无则 null）
     */
    Long getResourceIdByEquipmentIdForAi(Long equipmentId);

    /**
     * 根据设备ID和算法ID查询设备绑定的、且包含该算法的 AI 资源包 ID（无则 null）
     */
    Long getResourceIdByEquipmentIdAndAlgorithmId(Long equipmentId, Long algorithmId);

}
