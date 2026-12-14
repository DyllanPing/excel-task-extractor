package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.video_server.dto.ResourcePackageDTO;
import com.unicom.video_server.dto.ResourcePackageTypeDTO;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.vo.*;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * @auth yangmao
 * @date 2024/8/19 15:39
 * @description
 */
public interface ResourcePackageMapper extends BaseMapper<ResourcePackageEntity> {
    EquipmentResourceVO getEquipmentConfiguredResource(@Param("equipmentId") Long equipmentId);

    /**
     * 根据资源包ID获取宽带接入号和下单来源
     * @param resourceId 资源包ID
     * @return 仅包含宽带接入号和下单来源的详情
     */
    ResourcePackageDTO getCbssInfoByResourceId(@Param("resourceId") Long resourceId);

    /**
     * 根据资源包的type_id获取到资源包类型信息，包括运存天数以及算法场景id等
     * @param resourceTypeId 资源包类型ID
     * @return 资源包类型信息
     */
    ResourcePackageTypeDTO getResourcePackageType(Integer resourceTypeId);

    /**
     * 获取用户未使用的云存资源列表
     * @param userId 用户ID
     * @return 未使用的资源包列表
     */
    List<ResourcePackageVO> listUserFreeResource(@Param("userId") Long userId);

    Integer countUserFreeResource(Long userId);
    Integer countUserEffectiveResource(Long userId);

    IPage<PageUserResourceVO> pageUserResource(@Param("page") Page<PageUserResourceVO> page, @Param("userId") Long userId, @Param("resourceInfo") String resourceInfo, @Param("startTime") LocalDate startTime, @Param("endTime") LocalDate endTime, @Param("resourceType") Integer resourceType, @Param("serialNumber") String serialNumber, @Param("orderSource") String orderSource);

    List<PageUserResourceVO> listUserResource(@Param("userId") Long userId, @Param("resourceInfo") String resourceInfo, @Param("startTime") LocalDate startTime, @Param("endTime") LocalDate endTime);
    List<AiAlgorithmVO> listUserAlgorithm(@Param("userId") Long userId);

    List<AiAlgorithmVO> listEquipmentAlgorithm();

    List<AlgorithmSceneConfigurationVO> listEquipmentAlgorithmSceneConfiguration(@Param("equipmentId") Long equipmentId);

    List<AiAlgorithmEntity> listResourceAlgorithm(@Param("resourceId") Long resourceId);

    List<UserDeviceServiceListVO> listUserDeviceService(@Param("userId") Long userId);

    List<AlgorithmConfigurationVO> listEquipmentAlgorithmConfiguration(@Param("equipmentId") Long equipmentId);

    /**
     * 云存资源分页查询   筛选
     * //* @param page 页数
     * //* @param name 名称
     *
     * @return list
     */
    IPage<PageResourceVO> pageAlgorithm(@Param("page") Page<PageDeviceVO> page,
                                        @Param("resource") String resource,
                                        @Param("orderStart") String orderStart,
                                        @Param("orderEnd") String orderEnd,
                                        @Param("username") String username,
                                        @Param("aesKey") String aesKey,
                                        @Param("serialNumber") String serialNumber,
                                        @Param("resourceId") String resourceId,
                                        @Param("resourceType") Integer resourceType,
                                        @Param("orderSource") String orderSource,
                                        @Param("authorizedRegionId") String authorizedRegionId
    );
    /**
     * 云存资源统计信息
     */
    ResourceDataVO getAlgorithmData(@Param("resource") String resource,
                                    @Param("orderStart") String orderStart,
                                    @Param("orderEnd") String orderEnd,
                                    @Param("username") String username,
                                    @Param("serialNumber") String serialNumber,
                                    @Param("resourceId") String resourceId,
                                    @Param("aesKey") String aesKey,
                                    @Param("authorizedRegionId") String authorizedRegionId);

    List<AiAlgorithmVO> listAlgorithm();

    List<ResourcePackageEntity> getUnExpireResource(Long userId);

    List<ResourcePackageEntity> getTodayEnd();

    /**
     * 根据serviceItemId查设备
     * @param serviceItemId
     * @return
     */
    EquipmentCameraInfoVO getDeviceByServiceItemId(String serviceItemId);

    /**
     * 根据serviceItemId获取资源包信息
     * @param serviceItemId
     * @return
     */
    ResourcePackageEntity getResourcePackageByServiceItemId(String serviceItemId);

    /**
     * 批量更新设备是否删除状态
     * @param list
     */
    void updateDeleteStatusByIds(List<EquipmentCameraEntity> list);

    /**
     * 根据云存天数和场景id，获取资源包类型
     * @param cloudDays
     * @param sceneId
     * @return
     */
    ResourcePackageTypeDTO getTypeByCloudAndScene(@Param("cloudDays") Integer cloudDays, @Param("sceneId") Integer sceneId);

    /**
     * 根据云存天数和场景名称，获取资源包类型
     * @param cloudDays
     * @param sceneName
     * @return
     */
    ResourcePackageTypeDTO getTypeByCloudAndSceneName(@Param("cloudDays") Integer cloudDays, @Param("sceneName") String sceneName);

    /**
     * 获取未绑定资源包设备
     * @param userIdCbss
     * @param serviceId
     * @return
     */
    List<ResourcePackageEntity> getFreeResourceByCbssInfo(@Param("userIdCbss") String userIdCbss, @Param("serviceId") String serviceId);

    /**
     * 获取已绑定设备资源包
     * @param userIdCbss
     * @param serviceId
     * @return
     */
    List<EquipmentCameraEntity> getNotFreeResourceByCbssInfo(@Param("userIdCbss") String userIdCbss, @Param("serviceId") String serviceId);

    IPage<PageUserResourceDeviceVo> pageUserResourceDevice(@Param("page") Page<PageUserResourceDeviceVo> page,
                                                           @Param("resourceId")  String resourceId,
                                                           @Param("deviceName")  String deviceName,
                                                           @Param("channelId")  String channelId,
                                                           @Param("authorizedRegionId") String authorizedRegionId);

    /**
     * 分页查询某个用户下的所有设备（不限制资源包），用于 AI 算法资源包详情页
     */
    IPage<PageUserResourceDeviceVo> pageUserAllDevice(@Param("page") Page<PageUserResourceDeviceVo> page,
                                                      @Param("userId") Long userId,
                                                      @Param("deviceName") String deviceName,
                                                      @Param("channelId") String channelId,
                                                      @Param("authorizedRegionId") String authorizedRegionId);

    /**
     * 按设备 ID 列表分页查询（用于 AI/平台推送资源包详情，设备来自 device_resource）
     */
    IPage<PageUserResourceDeviceVo> pageUserResourceDeviceByEquipmentIds(@Param("page") Page<PageUserResourceDeviceVo> page,
                                                                         @Param("equipmentIds") List<Long> equipmentIds,
                                                                         @Param("deviceName") String deviceName,
                                                                         @Param("channelId") String channelId);

    /**
     * 按资源包ID分页查询所有推送设备及其 pushType（不限定 pushType）
     * 返回 (设备+pushType) 组合，每条记录对应一个唯一的 (equipmentId, pushType)
     */
    IPage<PageUserResourceDeviceVo> pageUserResourceDeviceByResourceIdPushAll(@Param("page") Page<PageUserResourceDeviceVo> page,
                                                                             @Param("resourceId") Long resourceId,
                                                                             @Param("deviceName") String deviceName,
                                                                             @Param("channelId") String channelId,
                                                                             @Param("authorizedRegionId") String authorizedRegionId);

    /**
     * 可绑定设备列表（AI/平台推送：排除已在 device_resource 中绑定该资源包的设备）
     * @param resourceTypeId NULL 表示平台推送，非 NULL 表示 AI 算法
     */
    List<BindableDeviceVO> listBindableDevicesForAiPush(@Param("userId") Long userId, @Param("excludeResourceId") Long excludeResourceId, @Param("resourceTypeId") Integer resourceTypeId, @Param("authorizedRegionId") String authorizedRegionId);
//    IPage<PageUserResourceDeviceVo> pageUserResourceDevice(@Param("page") Page<PageDeviceVO> page, @Param("resourceId")  Long resourceId, @Param("deviceName")  String deviceName, @Param("channelId")  Long channelId);

    int updateUsedCountById(@Param("resourcePackageId") Long resourcePackageId,@Param("count") Integer count);

    @org.apache.ibatis.annotations.Select("SELECT * FROM resource_package WHERE id = #{id} AND delete_status = 0 FOR UPDATE")
    ResourcePackageEntity lockForBinding(@Param("id") Long id);

    ResourcePackageEntity findRevokeReplacement(@Param("source") ResourcePackageEntity source,
                                                @Param("targetOrderId") String targetOrderId);

    List<Map<String, String>> getResourceScenes();

    List<String> getCloudDays();

    List<Map<String, Object>> getProductTypeOptions();

    List<ResourcePackageEntity> fixUnbind();
    List<ResourcePackageEntity> fixHistory();

    Integer getRecordDaysById(@Param("id")Long id);

    List<Integer> getTypeByScene();

    /**
     * 统计单个 AI 资源包当前被“算法配置”实际占用的额度：
     * 以 ai_device_config 为基础，限定在：
     * - 当前资源包对应场景下的算法集合内
     * - 已绑定到该资源包的设备（device_resource）
     * - delete_status=0 且 is_started=1
     */
    Integer countAiUsedByAlgorithms(@Param("resourceId") Long resourceId);

    /**
     * 按设备统计某 AI 资源包的实际使用量：
     * 仅统计当前资源包下、已绑定到该资源包的设备上，已启用的算法配置条数。
     */
    List<java.util.Map<String, Object>> listAiUsedByAlgorithmsPerDevice(@Param("resourceId") Long resourceId,
                                                                        @Param("equipmentIds") List<Long> equipmentIds);

    /**
     * 按场景统计当前用户的资源包额度（仅包含存在资源包的场景）
     * @param userId 用户ID
     * @return 场景维度资源包余量列表
     */
    List<SceneResourceRemainVO> listSceneResourceRemainByUser(@Param("userId") Long userId);

    /**
     * 根据场景ID列表获取算法列表（附带场景名称）
     * 仅返回未删除的场景/算法/关联关系
     */
    List<AlgorithmSceneConfigurationVO> listAlgorithmsBySceneIds(@Param("sceneIds") List<Integer> sceneIds);

    /**
     * 按用户+算法取一个可用且有剩余额度的资源包ID（用于设备未绑定时的 fallback）
     */
    Long getOneResourceIdByUserAndAlgorithm(@Param("userId") Long userId, @Param("algorithmId") Long algorithmId);

    /**
     * 获取可绑定设备列表（排除当前资源包下的设备）
     * @param userId 用户ID
     * @param excludeResourceId 排除的资源包ID
     * @return 可绑定设备列表
     */
    List<BindableDeviceVO> listBindableDevices(@Param("userId") Long userId, @Param("excludeResourceId") Long excludeResourceId, @Param("authorizedRegionId") String authorizedRegionId);

    /**
     * 批量更新设备的resource_id
     * @param equipmentIds 设备ID列表
     * @param resourceId 资源包ID
     * @param historyResourceId 历史资源包ID（可选）
     */
    void batchUpdateDeviceResourceId(@Param("equipmentIds") List<Long> equipmentIds, @Param("resourceId") Long resourceId, @Param("historyResourceId") Long historyResourceId);

    /**
     * 批量解绑设备
     * @param equipmentIds 设备ID列表
     */
    void batchUnbindDevices(@Param("equipmentIds") List<Long> equipmentIds);
}
