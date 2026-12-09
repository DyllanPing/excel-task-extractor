package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.DeviceResourceEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 设备与资源包绑定（AI算法/平台推送）
 */
@Mapper
public interface DeviceResourceMapper extends BaseMapper<DeviceResourceEntity> {

    /**
     * 批量插入（仅插入未删除的绑定）
     */
    int insertBatch(@Param("list") List<DeviceResourceEntity> list);

    /**
     * 平台推送：统计某资源包下已绑定设备数（resource_type_id 为 NULL）
     */
    int countByResourceIdAndPush(@Param("resourceId") Long resourceId, @Param("pushType") Integer pushType);

    /**
     * AI 算法：统计某资源包下已绑定设备数（resource_type_id 匹配）
     */
    int countByResourceIdAndResourceTypeId(@Param("resourceId") Long resourceId, @Param("resourceTypeId") Integer resourceTypeId);

    /**
     * 查询某资源包下已绑定的设备 ID 列表（平台推送：resource_type_id 为 NULL）
     */
    List<Long> listEquipmentIdsByResourceIdAndPush(@Param("resourceId") Long resourceId, @Param("pushType") Integer pushType);

    /**
     * 查询某资源包下已绑定的所有设备 ID 列表（平台推送：resource_type_id 为 NULL，不限定 pushType）
     */
    List<Long> listEquipmentIdsByResourceIdPushAll(@Param("resourceId") Long resourceId);

    /**
     * 查询某资源包下已绑定的设备 ID 列表（AI 算法：resource_type_id 匹配）
     */
    List<Long> listEquipmentIdsByResourceIdAndAi(@Param("resourceId") Long resourceId, @Param("resourceTypeId") Integer resourceTypeId);

    /**
     * 设备是否已绑定该资源包（平台推送）
     */
    boolean existsByEquipmentIdAndResourceIdPush(@Param("equipmentId") Long equipmentId, @Param("resourceId") Long resourceId, @Param("pushType") Integer pushType);

    /**
     * 设备是否已绑定该资源包（AI 算法）
     */
    boolean existsByEquipmentIdAndResourceIdAi(@Param("equipmentId") Long equipmentId, @Param("resourceId") Long resourceId, @Param("resourceTypeId") Integer resourceTypeId);

    /**
     * 获取设备绑定的 AI 资源包 ID（取一条，resource_type_id 非空）
     */
    Long getResourceIdByEquipmentIdForAi(@Param("equipmentId") Long equipmentId);

    /**
     * 根据设备ID和算法ID查询设备绑定的、且包含该算法的 AI 资源包 ID（无则 null）
     */
    Long getResourceIdByEquipmentIdAndAlgorithmId(@Param("equipmentId") Long equipmentId, @Param("algorithmId") Long algorithmId);

    /**
     * 获取设备绑定的 AI 资源包 ID（取多条，resource_type_id 非空）
     */
    List<Long> getResourceIdsByEquipmentIdForAi(@Param("equipmentId") Long equipmentId);

    /**
     * 获取设备绑定的平台推送资源包 ID（取一条，resource_type_id 为空）
     */
    Long getResourceIdByEquipmentIdForPush(@Param("equipmentId") Long equipmentId,@Param("pushType") Integer pushType);

    /**
     * 软删除绑定：平台推送
     */
    int deleteByEquipmentIdsAndResourceIdPush(@Param("equipmentIds") List<Long> equipmentIds, @Param("resourceId") Long resourceId, @Param("pushType") Integer pushType);

    /**
     * 软删除绑定：平台推送
     */
    int deleteByEquipmentIdsAndResourceIdPushWithMethod(@Param("equipmentIds") List<Long> equipmentIds, @Param("resourceId") Long resourceId, @Param("deleteMethod") Integer deleteMethod, @Param("pushType") Integer pushType);

    /**
     * 软删除绑定：AI 算法
     */
    int deleteByEquipmentIdsAndResourceIdAi(@Param("equipmentIds") List<Long> equipmentIds, @Param("resourceId") Long resourceId, @Param("resourceTypeId") Integer resourceTypeId);

    /**
     * 软删除绑定：AI 算法
     */
    int deleteByEquipmentIdsAndResourceIdAiWithMethod(@Param("equipmentIds") List<Long> equipmentIds, @Param("resourceId") Long resourceId, @Param("resourceTypeId") Integer resourceTypeId, @Param("deleteMethod") Integer deleteMethod);

    /**
     * 软删除单条：平台推送
     */
    int deleteByEquipmentIdAndResourceIdPush(@Param("equipmentId") Long equipmentId, @Param("resourceId") Long resourceId, @Param("pushType") Integer pushType);

    /**
     * 软删除单条：AI 算法
     */
    int deleteByEquipmentIdAndResourceIdAi(@Param("equipmentId") Long equipmentId, @Param("resourceId") Long resourceId, @Param("resourceTypeId") Integer resourceTypeId);

    /**
     * 恢复AI算法绑定
     */
    int restoreAi(@Param("resourceId") Long resourceId, @Param("resourceTypeId") Integer resourceTypeId, @Param("equipmentId") Long equipmentId);

    /**
     * 恢复平台推送绑定
     */
    int restorePush(@Param("id") Long id,@Param("resourceId") Long resourceId, @Param("equipmentId") Long equipmentId, @Param("pushType") Integer pushType);

    /**
     * 按主键将绑定改到新的资源包（AI 需同步 resource_type_id，推送传 null）
     */
    int updateResourceIdById(@Param("id") Long id, @Param("resourceId") Long resourceId, @Param("resourceTypeId") Integer resourceTypeId);

    /**
     * 查询设备过期删除的AI绑定记录
     */
    List<DeviceResourceEntity> listExpiredAiByEquipmentId(@Param("equipmentId") Long equipmentId);

    /**
     * 查询设备过期删除的推送绑定记录
     */
    List<DeviceResourceEntity> listExpiredPushByEquipmentId(@Param("equipmentId") Long equipmentId, @Param("pushType") Integer pushType);
}
