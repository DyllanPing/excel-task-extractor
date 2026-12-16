package com.unicom.video_server.service;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.utils.meituan.BodyStr;
import com.unicom.video_server.vo.EquipmentCameraInfoVO;
import com.unicom.video_server.vo.EquipmentCameraVO;
import com.unicom.video_server.vo.PageDeviceVO;
import okhttp3.Response;

import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;


/**
 * @author Lil_Seven
 */
public interface EquipmentCameraService extends IService<EquipmentCameraEntity> {

    /**
     * 设备列表
     *
     * @return 设备列表
     */
    List<EquipmentCameraVO> videoList(Long userId);

    IPage<EquipmentCameraVO> videoPage(Integer pageNum, Integer pageSize, Long userId,String name);

    /**
     * 根据设备ID获取该区域的设备数量
     *
     * @param areaCode 设备ID
     * @return 设备数量
     */
    Integer getDeviceCountByAreaCode(String areaCode);


    Integer getLastChannelNum(String deviceId);


    /**
     * @param deviceId 国标ID
     * @return 设备类
     */
    EquipmentCameraEntity findByDeviceIdChannlId(String deviceId,String channelId);


    EquipmentCameraEntity findByMacChannlId(String mac,String channelId);

    /**
     * @param deviceId 国标ID
     * @return 设备类
     */
    EquipmentCameraEntity findByDeviceId(String deviceId);

    /**
     * @param channlId 国标ID
     * @return 设备类
     */
    EquipmentCameraEntity findByChannlId(String channlId);


    /**
     * 更新状态
     *
     * @param deviceChannels 设备通道MAP
     */
    void updateStatus(List<Map<String, Object>> deviceChannels);

    /**
     * 批量更新设备音频开关状态
     *
     * @param list 设备音频状态
     */
    void batchUpdateAudioEnabled(List<EquipmentCameraEntity> list);

    /**
     * 同步单个设备状态
     *
     * @param equipmentId 设备主键ID
     * @return 同步成功返回设备信息，失败返回null
     */
    GroupCameraDTO syncDeviceStatus(Long equipmentId);

    /**
     * 根据用户ID获取设备列表
     *
     * @param userId 用户ID
     * @return 设备列表
     */
    List<EquipmentCameraEntity> getDeviceListByUserId(Long userId);

    /**
     * 判断通道ID是否已经存在
     *
     * @param channelId 通道ID
     * @return true 存在 false 不存在
     */
    Boolean isChannelIdExisted(String channelId);


    /**
     * 根据设备MAC地址获取设备信息
     *
     * @param macAddress 设备MAC地址
     * @return 设备信息
     */
    EquipmentCameraInfoVO getDeviceInfoByMacAddress(String macAddress);

    /**
     * 根据地区编码获取地区名称
     *
     * @param areaCode 地区编码
     * @return 区域名称
     */
    String getAreaByCode(String areaCode);


    /**
     * 设备分页列表
     *
     * @param pageDeviceDTO 搜索条件
     * @return 设备列表
     */
    IPage<PageDeviceVO> pageDevice(PageDeviceDTO pageDeviceDTO);

    List<PageDeviceVO> listDeviceForExport(PageDeviceDTO pageDeviceDTO);

    /**
     * 获取设备信息
     *
     * @param videoId 设备主键ID
     * @return 设备信息
     */
    EquipmentCameraInfoVO getDeviceInfo(Long videoId);

    /**
     * 获取设备信息
     *
     * @return 设备信息
     */
    EquipmentCameraEntity findByResourceIdEquipmentId(Long resourceId,Long equipmentId);


    /**
     * 生成国标设备ID
     *
     * @param equipmentChannelDTO 设备信息
     * @return 设备ID
     */
    String generateGbDeviceId(EquipmentChannelDTO equipmentChannelDTO);

    /***
     * 检测用户权限并根据id获取设备
     * @param id 设备主键id
     * @return 设备信息
     */
    EquipmentCameraEntity checkCameraPermission(Long id);

    /** 系统 admin 可播放所有用户设备，其他用户沿用设备权限校验。 */
    EquipmentCameraEntity checkCameraPlayPermission(Long id);

    //删除云存
    void deleteCloudRecord(List<EquipmentCameraEntity> equipmentCamera);

    /**
     * 逻辑删除
     *
     * @param ids 设备id列表
     */
    void removeLogic(List<Long> ids);

    /**
     * 判断该设备是否为当前用户下的唯一ID
     *
     * @param name    设备名称
     * @param userId  用户ID
     * @param videoId 设备ID
     * @return true 存在 false 不存在
     */
    Boolean isDeviceNameExisted(String name, Long userId, Long videoId);


    /**
     * 根据mac地址获取设备
     *
     * @param macAddress mac地址
     * @return 设备信息
     */
    EquipmentCameraEntity getByMacAddress(String macAddress);

    /**
     * 按MAC地址获取国标信息所需的设备精简字段（高频接口，避免 SELECT *）
     *
     * @param macAddress mac地址
     * @return 设备信息
     */
    EquipmentCameraEntity getGB28181Device(String macAddress);

    /**
     * 按MAC地址获取设备取激活密码所需的精简字段（高频接口，避免 SELECT *）
     *
     * @param macAddress mac地址
     * @return 设备信息
     */
    EquipmentCameraEntity getActivationDevice(String macAddress);

    /** 按MAC读取之前保存的激活密码，包含已删除设备。 */
    String getPreviousActivationPassword(String macAddress);

    /**
     * 根据mac地址获取设备
     *
     * @param macAddress mac地址
     * @return 设备信息
     */
    EquipmentCameraEntity getByMac(String macAddress);

    /**
     * 获取今天资源包到期的设备
     *
     * @return 设备信息
     */
    List<EquipmentCameraEntity> getTodayEnd();

    Boolean setCloudRecord(EquipmentCameraEntity camera);

    /**
     * 批量更新删除状态
     * @param list
     */
    void updateDeleteStatusByIds(List<EquipmentCameraEntity> list, int deleteStatus);

    /**
     * 更新注册状态
     *
     * @param
     */
    void updateRegStatus(EquipmentCameraEntity equipmentCamera,Integer regStatus);

    /**
     * 更新激活码状态
     *
     * @param
     */
    void updateActivation(EquipmentCameraEntity equipmentCamera,Integer regStatus);

    /**
     * 设备激活：置本地激活状态，并在首次激活时通知明厨亮灶平台。
     * <p>
     * 设备通过 {@code /openApi/getPassword} 取激活密码时调用。激活是一次性变更（{@code 0→1} 后不再回退），
     * 因此仅在设备由未激活变为已激活时向明厨亮灶平台发送一次通知；重复取密码不会重复通知。
     * </p>
     *
     * @param equipmentCamera 设备（须已持久化，含 deviceId/channelId/macAddress）
     */
    void activateDevice(EquipmentCameraEntity equipmentCamera);


    void getSnap(List<EquipmentCameraVO> ids);

    Response syncBind(BodyStr bodyStr) throws Exception;

    Response syncUnbind(BodyStr bodyStr) throws Exception;

    ResponseResult<String> unbindMeituanDevice(BodyStr bodyStr, String resourceId, Boolean isExpired) throws Exception;

    /**
     * 按照设备编码和通道编码覆盖更新设备状态
     * @param addDeviceDTO 新增请求DTO
     * @return
     */
    ResponseResult<String> saveDevice(AddDeviceDTO addDeviceDTO);

    /**
     * 按照设备编码和通道编码覆盖更新设备状态
     * @param addDeviceDTO 新增请求DTO
     * @return
     */
    ResponseResult<String> updateDevice(AddDeviceDTO addDeviceDTO);

    /**
     * 按照Mac地址删除设备
     * @param macAddress mac地址
     * @return
     */
    ResponseResult<String> deleteByMac(DeleteDeviceDTO macAddress);

    /**
     * 批量更新设备的推送状态
     * @param ids 设备id集合
     * @param code 推送状态code {@link PushStatusEnum}
     * @return 更新的数量
     */
    int updatePushStatusByIds(@NotNull List<Long> ids, Integer code);

    /**
     * nrv设备通道处理
     * @param deviceId 设备ID
     * @param channelIds 通道ID列表(逗号分隔的字符串)
     * @param userId 用户ID
     * @param resourcePackageId 资源包ID
     * @param baseName 设备基础名称
     * @param areaCode 区域编码
     * @param areaName 区域名称
     * @param cameraType 设备类型
     * @param hyCode 行业编码
     * @param creditCode 统一社会信用代码
     * @param resourcePackage 资源包实体
     * @return 新增的通道数量
     */
    int addChannelsToNrvDevice(String deviceId, String channelIds, Long userId, Long resourcePackageId,
                                String baseName, String areaCode, String areaName, String cameraType,
                                String hyCode, String creditCode, ResourcePackageEntity resourcePackage);

    /**
     * 根据用户ID获取NVR设备信息列表（去重）
     * @param userId 用户ID
     * @return NVR设备信息列表（包含设备编号、区域编码、行业编码）
     */
    List<NvrDeviceInfoDTO> getNvrDeviceIdsByUserId(Long userId);

    /**
     * 获取下一个可用的本地端口号（从5060开始递增）
     * 同一账号下新增摄像头设备时，设备本地端口默认递增设置（5060、5061……）
     * @param userId 用户ID
     * @return 下一个可用的端口号
     */
    String getNextLocalPort(Long userId);

    List<com.unicom.video_server.vo.DeviceStatusVO> queryDeviceStatus(com.unicom.video_server.dto.DeviceStatusQueryDTO queryDTO);

    /**
     * 云存同步检查
     * 对比本地云存状态与视频中台wvp_device_channel表，将不一致的设备is_sync_cloud置为0
     */
    void cloudSyncCheck();
}
