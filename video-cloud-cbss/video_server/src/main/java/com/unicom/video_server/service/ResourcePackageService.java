package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.BindDeviceDTO;
import com.unicom.video_server.dto.ResourcePackageDTO;
import com.unicom.video_server.dto.ResourcePackageTypeDTO;
import com.unicom.video_server.dto.UnbindDeviceDTO;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.vo.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * @auth yangmao
 * @date 2024/8/19 15:37
 * @description
 */
public interface ResourcePackageService extends IService<ResourcePackageEntity> {

    /**
     * 根据资源包的type_id获取到资源包类型信息，包括运存天数以及算法场景id等
     *
     * @param resourceTypeId 资源包类型ID
     * @return 资源包类型信息
     */
    ResourcePackageTypeDTO getResourcePackageType(Integer resourceTypeId);

    /**
     * 根据资源包ID获取宽带接入号和下单来源
     *
     * @param resourceId 资源包ID
     * @return 仅包含宽带接入号和下单来源的详情
     */
    ResourcePackageDTO getCbssInfoByResourceId(Long resourceId);

    /**
     * 统计某用户可配置的资源包数量
     *
     * @param userId
     * @return
     */
    Integer countUserFreeResource(Long userId);

    /**
     * 统计某用户未过期的资源包数量
     *
     * @param userId
     * @return
     */
    Integer countUserEffectiveResource(Long userId);

    /**
     * 获取某用户可配置的资源包列表
     *
     * @param userId
     * @return
     */
    List<ResourcePackageVO> listUserFreeResource(Long userId);

    /**
     * 修改资源包使用量
     * @param resourcePackageId
     */
    void updateUsedCount(Long resourcePackageId,Integer count);


    /**
     * 获取用户设备服务列表
     *
     * @param userId
     * @return
     */
    List<UserDeviceServiceListVO> listUserDeviceService(Long userId);

    /**
     * 获取某用户下的所有算法-包括算法场景名称
     *
     * @param userId
     * @return
     */
    List<AiAlgorithmVO> listUserAlgorithm(Long userId);

    /**
     * 分页查询某用户的资源包
     *
     * @param userId
     * @param pageNum
     * @param pageSize
     * @param resourceInfo
     * @param startTime
     * @param endTime
     * @param resourceType 资源包类型：1-云存储，2-AI算法，3-平台推送
     * @param serialNumber 宽带账号
     * @param orderSource 下单来源：1普通CBSS，2云网小微
     * @return
     */
    IPage<PageUserResourceVO> pageUserResource(Long userId, Integer pageNum, Integer pageSize, String resourceInfo, LocalDate startTime, LocalDate endTime, Integer resourceType, String serialNumber, String orderSource);

    List<PageUserResourceVO> listUserResource(String  resourceId,Long userId, Integer pageNum, Integer pageSize, String resourceInfo, LocalDate startTime, LocalDate endTime);

    /**
     * 获取某设备下的所有算法配置情况
     *
     * @param equipmentId
     * @return
     */
    List<AlgorithmConfigurationVO> listEquipmentAlgorithmConfiguration(Long equipmentId);

    /**
     * 获取某设备下的所有算法-包括算法场景信息
     *
     * @param equipmentId
     * @return
     */
    List<AiAlgorithmVO> listEquipmentAlgorithm(Long equipmentId);

    /**
     * 获取某设备下的所有算法-包括场景信息及是否配置
     *
     * @param equipmentId
     * @return
     */
    List<AlgorithmSceneConfigurationVO> listEquipmentAlgorithmSceneConfiguration(Long equipmentId);

    /**
     * 获取某资源包在某设备下可用的算法列表（带是否已配置标记）
     *
     * @param resourceId  资源包ID（AI算法包）
     * @param equipmentId 设备ID
     * @return 仅包含当前资源包允许的算法，并标记该设备是否已配置
     */
    List<AlgorithmSceneConfigurationVO> listResourceEquipmentAlgorithm(Long resourceId, Long equipmentId);

    /**
     * 获取某资源包下的所有算法
     *
     * @param resourceId
     * @return
     */
    List<AiAlgorithmEntity> listResourceAlgorithm(Long resourceId);

    /**
     * 获取某设备已配置的资源包
     *
     * @param equipmentId
     * @return
     */
    EquipmentResourceVO getEquipmentConfiguredResource(Long equipmentId);

    /**
     * 算法资源分页查询
     *
     * @param resource 资源包信息
     * @param resourceType 资源包类型：1-云存储，2-AI算法，3-平台推送
     */
    IPage<PageResourceVO> pageAlgorithm(Integer pageNum, Integer pageSize, String resource, String orderStart, String orderEnd,
                                        String username, String serialNumber, String resourceId, Integer resourceType, String orderSource);

    /**
     * 算法资源统计信息
     *
     * @return 统计信息
     */
    ResourceDataVO getAlgorithmData(String resource, String orderStart, String orderEnd, String username, String serialNumber, String resourceId);

    /**
     * 获取所有算法
     * @return 算法列表
     */
    List<AiAlgorithmVO> listAlgorithm();

    /**
     * 获取用户所有未到期的资源包
     * @return List<ResourcePackageEntity>
     */
    List<ResourcePackageEntity> getUnExpireResource(Long userId);

    /**
     * 获取今天到期资源包
     * @return
     */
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
     * 删除设备
     * @param cameraEntities
     */
    void removeEquipmentCamera(List<EquipmentCameraEntity> cameraEntities);

    /**
     * 删除算法
     */
    void removeAi(List<EquipmentCameraEntity> cameraEntities);

    /**
     * 重新开启算法
     * @param cameraEntities
     */
    void openAi(List<EquipmentCameraEntity> cameraEntities);

    /**
     * 根据云存天数和场景id，获取资源包类型
     * @param cloudDays
     * @param sceneId
     * @return
     */
    ResourcePackageTypeDTO getTypeByCloudAndScene(Integer cloudDays, Integer sceneId);

    /**
     * 根据云存天数和场景名称，获取资源包类型
     * @param cloudDays
     * @param sceneName
     * @return
     */
    ResourcePackageTypeDTO getTypeByCloudAndSceneName(Integer cloudDays, String sceneName);

    /**
     * 获取未绑定资源包设备
     * @param userIdCbss
     * @param serviceId
     * @return
     */
    List<ResourcePackageEntity> getFreeResourceByCbssInfo(String userIdCbss, String serviceId);

    /**
     * 获取已绑定设备资源包
     * @param userIdCbss
     * @param serviceId
     * @return
     */
    List<EquipmentCameraEntity> getNotFreeResourceByCbssInfo(String userIdCbss, String serviceId);

    /**
     * 获取某资源包下的所有设备（带分页信息和资源包汇总信息）
     */
    PageUserResourceDeviceResultVO pageUserResourceDevice(Integer pageNum, Integer pageSize, String resourceId, String deviceName, String channelId);

    /**
     * 删除AI资源包下某设备的全部AI配置并释放资源包额度
     * @param resourceId 资源包ID（字符串形式Long）
     * @param equipmentId 设备主键ID
     * @param userId 当前登录用户ID，用于权限校验
     * @param isExpired 是否为过期删除
     */
    void removeDeviceAiConfigAndRelease(String resourceId, Long equipmentId, Long userId, boolean isExpired);

    /**
     * 取消平台推送资源包下某设备的推送并释放资源包额度
     * @param resourceId 资源包ID（字符串形式Long）
     * @param equipmentId 设备主键ID
     * @param userId 当前登录用户ID，用于权限校验
     * @param isExpired 是否为过期删除
     */
    void cancelDevicePushAndRelease(String resourceId, Long equipmentId, Long userId, boolean isExpired, boolean isAdminOrCityAccount);

    /**
     * 恢复AI资源包下某设备的AI配置并占用资源包额度
     * @param equipmentId 设备主键ID
     */
    void restoreDeviceAiConfigAndOccupy(Long equipmentId);

    /**
     * 恢复平台推送资源包下某设备的推送并占用资源包额度
     * @param equipmentId 设备主键ID
     */
    void restoreDevicePushAndOccupy(Long equipmentId);

    void restoreDeviceMeituanPushAndOccupy(Long equipmentId);

    void restoreDeviceElemePushAndOccupy(Long equipmentId);

    /**
     * 平台推送成功后，将设备绑定到平台推送资源包并占用额度
     * @param resourceId 平台推送资源包ID（字符串形式Long）
     * @param equipmentIds 设备主键ID集合
     */
    void bindDevicesToPushResource(String resourceId, List<Long> equipmentIds);
    /**
     * 获取场景字典
     * @return
     */
    List<Map<String,String>> getResourceScenes();

    List<String> getCloudDays();

    List<Map<String, Object>> getProductTypeOptions();

    /**
     * 按场景统计当前用户的资源包余量
     * 仅返回存在资源包且有剩余额度的场景
     * @param userId 用户ID
     * @return 场景维度资源包余量列表
     */
    List<SceneResourceRemainVO> listSceneResourceRemainByUser(Long userId);

    /**
     * 获取某设备在当前账号下可选择的算法列表
     * 可选算法由当前账号下存在剩余额度的场景共同决定
     * 返回结构与 /video/getAlgorithmList 相同
     *
     * @param equipmentId 设备ID
     * @param userId      当前登录用户ID
     * @return 可选择算法列表
     */
    List<AlgorithmSceneConfigurationVO> listSelectableAlgorithms(Long equipmentId, Long userId);

    /**
     * admin手动下发资源包
     * @param addResourceVO
     */
    void adminAddResourcePackage(AddResourceVO addResourceVO);

    void fixUnbind();
    void fixHistory();
    void fixOther();
    void fixHistoryPushData();

    /**
     * 获取可绑定设备列表（排除当前资源包下的设备）
     * @param userId 用户ID
     * @param excludeResourceId 排除的资源包ID
     * @return 可绑定设备列表
     */
    List<BindableDeviceVO> listBindableDevices(Long userId, Long excludeResourceId);

    void checkDeviceBindingPermission(Long resourceId, Long equipmentId, Long operatorId);

    /**
     * 绑定设备到资源包
     * @param bindDeviceDTO 绑定设备请求DTO
     */
    void bindDevicesToResource(BindDeviceDTO bindDeviceDTO);

    /** 撤单时尝试将同一服务的绑定迁到其他订单；成功时一并回收原包，异常由撤单入口降级处理。 */
    boolean migrateRevokedOrderResources(List<Long> resourceIds);

    /**
     * 解绑设备从资源包
     * @param unbindDeviceDTO 解绑设备请求DTO
     */
    void unbindDevicesFromResource(UnbindDeviceDTO unbindDeviceDTO);

    /**
     * 获取 AI 算法资源包剩余额度（总数 - 已启用算法配置条数，仅统计 is_started=1）
     * @param resourceId 资源包ID（须为 AI 算法包 resourceType=2）
     * @return 剩余额度；若资源包不存在、非 AI 类型或未设置总数则返回 null（视为不限制）
     */
    Integer getAiResourceRemainCount(Long resourceId);

    List<Integer> getSceneByResourceTypeId();
}
