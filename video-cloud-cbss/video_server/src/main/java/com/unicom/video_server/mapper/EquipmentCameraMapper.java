package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.video_server.dto.NvrDeviceInfoDTO;
import com.unicom.video_server.dto.ResourceInfoDTO;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.vo.DeviceCountVO;
import com.unicom.video_server.vo.EquipmentCameraInfoVO;
import com.unicom.video_server.vo.EquipmentCameraVO;
import com.unicom.video_server.vo.PageDeviceVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface EquipmentCameraMapper extends BaseMapper<EquipmentCameraEntity> {
    @Select("SELECT id,user_id,device_id,channel_id,delete_status,is_meituan FROM equipment_camera WHERE id=#{id} FOR UPDATE")
    EquipmentCameraEntity lockMeituanDevice(@Param("id") Long id);

    @Select("SELECT id,name,user_id,device_id,channel_id,online,delete_status,area_code,share_status,share_token "
            + "FROM equipment_camera WHERE id=#{equipmentId} FOR UPDATE")
    EquipmentCameraEntity lockShareDevice(@Param("equipmentId") Long equipmentId);

    @Select("SELECT id,name,user_id,device_id,channel_id,online,delete_status,area_code,share_status,share_token "
            + "FROM equipment_camera WHERE id=#{equipmentId}")
    EquipmentCameraEntity findShareDevice(@Param("equipmentId") Long equipmentId);

    @org.apache.ibatis.annotations.Update("UPDATE equipment_camera SET share_status=#{status},share_token=#{token},update_time=NOW() "
            + "WHERE id=#{equipmentId} AND delete_status=0")
    int updateShare(@Param("equipmentId") Long equipmentId, @Param("status") Integer status, @Param("token") String token);


    /**
     * 设备首页列表显示   筛选
     * //* @param page 页数
     * //* @param name 名称
     *
     * @return list
     */
    List<EquipmentCameraVO> videoList(@Param("userId") Long userId,@Param("name") String name);
    IPage<EquipmentCameraVO> videoPage(@Param("page") Page<EquipmentCameraVO> page,@Param("userId") Long userId,@Param("name") String name);

    void updateStatus(@Param("list") List<Map<String, Object>> list);

    void batchUpdateAudioEnabled(@Param("list") List<EquipmentCameraEntity> list);

    Integer getDeviceCountByAreaCode(String areaCode);
    EquipmentCameraEntity getEquipmentByDeviceId(@Param("deviceId") String deviceId);
    EquipmentCameraEntity getEquipmentByDeviceIdChannlId(@Param("deviceId") String deviceId,@Param("channelId") String channelId);
    EquipmentCameraEntity getEquipmentByMacChannlId(@Param("mac") String mac,@Param("channelId") String channelId);
    EquipmentCameraEntity getEquipmentByChannlId(@Param("channelId") String channelId);

    Integer getLastChannelNum(String deviceId);


    /**
     * 查询摄像头在线、离线、离线率（全量）
     *
     * @return count
     */
    DeviceCountVO queryVideoEquipmentCount();

    /**
     * 查询摄像头在线、离线、离线率（按地市）
     *
     * @param regionId 当前城市id（sys_user.region_id）
     * @return count
     */
    DeviceCountVO queryVideoEquipmentCountByRegion(@Param("regionId") String regionId,
                                                    @Param("isCountyAccount") boolean isCountyAccount);

    /**
     * 设备首页列表显示   筛选
     * //* @param page 页数
     * //* @param name 名称
     *
     * @return list
     */
    IPage<PageDeviceVO> pageDevice(@Param("page") Page<PageDeviceVO> page,
                                   @Param("deviceId") String  deviceId,
                                   @Param("channelId") String channelId,
                                   @Param("macAddress") String macAddress,
                                   @Param("serialNumber") String serialNumber,
                                   @Param("username") String username,
                                   @Param("online") Integer online,
                                   @Param("resource") String resource,
                                   @Param("resourceTypeIds") List<Integer> resourceTypeIds,
                                   @Param("regionIds") List<String> regionIds,
                                   @Param("userId") Long userId,
                                   @Param("regionId") String regionId,
                                   @Param("isCountyAccount") boolean isCountyAccount
    );

    List<PageDeviceVO> listDeviceByIds(@Param("deviceIds") List<String> deviceIds);

    List<PageDeviceVO> listDeviceForExport(@Param("deviceId") String deviceId,
                                           @Param("channelId") String channelId,
                                           @Param("macAddress") String macAddress,
                                           @Param("serialNumber") String serialNumber,
                                           @Param("username") String username,
                                           @Param("online") Integer online,
                                           @Param("resource") String resource,
                                           @Param("resourceTypeIds") List<Integer> resourceTypeIds,
                                           @Param("regionIds") List<String> regionIds,
                                           @Param("userId") Long userId,
                                           @Param("regionId") String regionId,
                                           @Param("isCountyAccount") boolean isCountyAccount,
                                           @Param("aesKey") String aesKey
    );

    String getFullPath(@Param("regionId") String regionId);

    /**
     * 根据用户ID获取设备列表
     * @param userId 用户ID
     * @return 设备列表
     */
    List<EquipmentCameraEntity> getDeviceListByUserId(Long userId);

    /**
     * 获取当前用户已经接入的设备总数，没有对delete_status进行筛选
     * @param userId 用户ID
     * @return 当前用户已经接入的设备总数
     */
    Integer getExistDeviceCountInCurUser(Integer userId);

    /**
     * 判断通道ID是否已经存在
     * @param channelId 通道ID
     * @return true 存在 false 不存在
     */
    Boolean isChannelIdExisted(String channelId);

    /**
     * 判断设备ID是否已经存在
     * @param deviceId 设备ID
     * @return true 存在 false 不存在
     */
    Boolean isDeviceIdExisted(String deviceId);

    /**
     * 根据设备MAC地址获取设备信息
     * @param macAddress 设备MAC地址
     * @return 设备信息
     */
    EquipmentCameraInfoVO getDeviceInfoByMacAddress(String macAddress);

    /**
     * 根据设备ID和通道ID获取设备
     * @param deviceId 设备ID
     * @param channelId 通道ID
     * @return 设备信息
     */
    EquipmentCameraEntity getDevice(String deviceId, String channelId);

    /**
     * 获取设备信息
     * @param videoId 设备主键ID
     * @return 设备信息
     */
    EquipmentCameraInfoVO getDeviceInfo(Long videoId);

    /**
     * 判断该设备是否为当前用户下的唯一ID
     * @param name 设备名称
     * @param userId 用户ID
     * @param videoId 设备ID
     * @return true 存在 false 不存在
     */
    Boolean isDeviceNameExisted(String name, Long userId, Long videoId);

    /**
     * 根据资源ID获取算法Code列表
     * @param resourceId 资源ID
     * @return 算法Code列表
     */
    List<String> getAlgorithmCodesByResourceId(Long resourceId);

    /**
     * 根据mac地址获取设备
     * @param macAddress mac地址
     * @return 设备信息
     */
    EquipmentCameraEntity getByMacAddress(String macAddress);

    /**
     * 按MAC地址获取国标信息所需的设备精简字段（高频接口，避免 SELECT *）
     * @param macAddress mac地址
     * @return 设备信息
     */
    EquipmentCameraEntity getGB28181Device(String macAddress);

    /**
     * 按MAC地址获取设备取激活密码所需的精简字段（高频接口，避免 SELECT *）
     * @param macAddress mac地址
     * @return 设备信息
     */
    EquipmentCameraEntity getActivationDevice(String macAddress);

    /**
     * 根据mac地址获取设备
     * @param macAddress mac地址
     * @return 设备信息
     */
    EquipmentCameraEntity getByMac(String macAddress);

    /**
     * 获取资源信息
     * @param resourceId 资源包ID
     * @return 资源包信息
     */
    ResourceInfoDTO getResourceInfo(Long resourceId);

    /**
     * 获取今天到期的设备 endTime = curDate - 1
     * @return 设备列表
     */
    List<EquipmentCameraEntity> getTodayEnd();

    /**
     * 批量更新删除状态
     * @param list
     */
    void updateDeleteStatusByIds(@Param("list") List<EquipmentCameraEntity> list, @Param("deleteStatus") int deleteStatus);

    /**
     * 忽略逻辑删除
     * @param macAddress mac地址
     * @return
     */
    EquipmentCameraEntity getByMacAndPlatform(@Param("macAddress") String macAddress);

    List<EquipmentCameraEntity> listByMacHistory(@Param("macAddress") String macAddress);

    /**
     * 更新在线状态和编码信息
     * @param existEntity
     * @return
     */
    boolean updateInfoById(@Param("existEntity") EquipmentCameraEntity existEntity);

    /**
     * 检查设备ID是否存在
     *
     * @param deviceId 设备ID
     * @return 存在返回1，不存在返回null
     */
    @Select("SELECT 1 FROM equipment_camera WHERE device_id = #{deviceId} LIMIT 1")
    Integer existDeviceId(@Param("deviceId") String deviceId);

    @Select("SELECT 1 FROM equipment_camera WHERE channel_id = #{channelId} LIMIT 1")
    Integer existChannelIdOnly(@Param("channelId") String channelId);

    /**
     * 根据用户ID获取NVR设备编号列表（去重）
     * @param userId 用户ID
     * @return NVR设备信息列表（包含设备编号、区域编码、行业编码）
     */
    List<NvrDeviceInfoDTO> getNvrDeviceIdsByUserId(@Param("userId") Long userId);

    /**
     * 批量更新：将 resource_id 赋值给 history_resource_id，并将 resource_id 置空
     * @param ids 待更新的设备摄像头 ID 列表
     */
    void batchUpdateHistoryAndClearResourceId(@Param("ids") List<Long> ids); // 关键：@Param 注解指定参数名，供 XML 中引用


    String getPlatformChannelIdByChannelId(@Param("channelId") String channelId);

    List<EquipmentCameraEntity> unbindEquipments(@Param("userId") Long userId);
    List<EquipmentCameraEntity> historyEquipments(@Param("userId") Long userId);

    /**
     * 根据resource_id查询设备推送状态统计
     * @param resourceId 资源包ID
     * @return 推送状态统计结果
     */
    List<Map<String, Object>> getDevicePushStatusByResourceId(@Param("resourceId") Long resourceId);

    /**
     * 根据资源包 ID 查询设备推送状态统计（平台推送：设备来自 device_resource）
     */
    List<Map<String, Object>> getDevicePushStatusByResourceIdFromDeviceResource(@Param("resourceId") Long resourceId);

    /**
     * 获取指定用户下已使用的最大本地端口号
     * @param userId 用户ID
     * @return 最大端口号，如果没有设备则返回null
     */
    Integer getMaxLocalPortByUserId(@Param("userId") Long userId);

    List<com.unicom.video_server.vo.DeviceStatusVO> queryDeviceStatus(
            @Param("aiEnabled") Boolean aiEnabled,
            @Param("pushTimeStart") String pushTimeStart,
            @Param("pushTimeEnd") String pushTimeEnd,
            @Param("deviceOrChannelId") String deviceOrChannelId,
            @Param("licNo") String licNo,
            @Param("areaCode") String areaCode,
            @Param("areaName") String areaName,
            @Param("aesKey") String aesKey
    );

    /**
     * 查询用户所在用户组关联的设备ID列表（用于预警权限范围判定）
     * 链路：user_group_relation -> group_info -> group_camera_relation -> equipment_camera
     * @param userId 用户ID
     * @return 设备ID列表（已去重）
     */
    List<Long> listEquipmentIdsByUserId(@Param("userId") Long userId);

    /**
     * 查询需要参与云存同步对比的本地设备
     * @return 设备列表（含 equipment_id, device_id, channel_id, is_sync_cloud, cloud_record_days）
     */
    List<Map<String, Object>> selectCloudSyncCandidates();

    /**
     * 批量将设备的 is_sync_cloud 置为 0
     * @param ids 设备ID列表
     */
    void batchUpdateIsSyncCloudFalse(@Param("ids") List<Long> ids);

    /**
     * 查询未绑定云存资源包的设备（platform_id=1，含已删除设备），用于清理中台残留云存
     * @return 设备列表（含 id, device_id, channel_id）
     */
    List<EquipmentCameraEntity> selectUnboundCloudDevices();
}
