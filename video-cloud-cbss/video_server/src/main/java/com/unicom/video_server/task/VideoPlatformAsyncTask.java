package com.unicom.video_server.task;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.unicom.common.IConstants;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.GroupDeviceDTO;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.mapper.GroupInfoMapper;
import com.unicom.video_server.service.AiDeviceConfigService;
import com.unicom.video_server.service.CbssOrderInfoService;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.service.ResourcePackageService;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Response;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;


@Slf4j
@Component
public class VideoPlatformAsyncTask {

    @Resource
    private EquipmentCameraService equipmentCameraService;

    @Resource
    private VideoPlatformComponent videoPlatformComponent;

    @Resource
    private AiDeviceConfigService aiDeviceConfigService;

    @Resource
    private ResourcePackageService resourcePackageService;

    @Resource
    private UserService userService;

    @Resource
    private CbssOrderInfoService cbssOrderInfoService;

    @Resource
    private GroupInfoMapper groupInfoMapper;

    //同步设备状态
    @Scheduled(cron = "${videoPlatform.statusSync}")
    public void statusAsync() {
        log.info("开始同步");
        try {
            Response response = videoPlatformComponent.getDeviceStatus();
            if (response.isSuccessful()) {
                assert response.body() != null;
                Map map = JSON.parseObject(response.body().string(), Map.class);
                List<Map<String, Object>> deviceChannels = new ArrayList<>();
                if (map.containsKey("data"))
                    deviceChannels = JSONArray.parseObject(map.get("data").toString(), List.class);
                response.close();
                equipmentCameraService.updateStatus(deviceChannels);
                log.info("设备状态同步成功");
            }
        } catch (IOException e) {
            log.info("同步设备状态失败IOException：" + e.getMessage());
        }
        LambdaUpdateWrapper<EquipmentCameraEntity> lambdaUpdateWrapper = new LambdaUpdateWrapper<EquipmentCameraEntity>()
                .eq(EquipmentCameraEntity::getDeleteStatus,false)
                        .eq(EquipmentCameraEntity::getIsSyncCloud,false).isNotNull(EquipmentCameraEntity::getResourceId);;
        //这里定时任务设置间隔时间不长，list体积很小，可以顺序执行，不用设置多线程
        List<EquipmentCameraEntity> list = equipmentCameraService.list(lambdaUpdateWrapper);
        if(list!=null&&!list.isEmpty()){
            list.forEach(temp->{
                if(temp.getOnline()!=2){
                    //开启云存
                    if(equipmentCameraService.setCloudRecord(temp)){
                        //设置成功
                        temp.setIsSyncCloud(true);
                    }
                }
            });
            equipmentCameraService.updateBatchById(list);
            log.info("云存状态同步成功");
        }
    }

    //每天同步到期资源包
    @Scheduled(cron = "0 2 0 * * ?")
//    @PostConstruct
    public void resourceSync() {
        // 1.先结束到期资源包
        List<ResourcePackageEntity> resourcePackageEntityList = resourcePackageService.getTodayEnd();
        for (ResourcePackageEntity resourcePackage : resourcePackageEntityList) {
            // 资源包未绑定，则继续循环
            if (resourcePackageService.getUnExpireResource(resourcePackage.getUserId()).isEmpty()) {
                continue;
            }
            //没有过期资源包才删除用户（好像不要删除用户）
//            if(resourcePackageService.countUserEffectiveResource(resourcePackage.getUserId())== 0){
//                List<GroupDeviceDTO> list= groupInfoMapper.findGroupDetailsByUserId(resourcePackage.getUserId());
//                if (list==null || list.size() == 0){
//                    LambdaUpdateWrapper<UserEntity> wrapper = new LambdaUpdateWrapper<>();
//                    wrapper.set(UserEntity::isDeleteStatus, 1).eq(UserEntity::getId, resourcePackage.getUserId());
//                    userService.update(wrapper);
//                }
//            }

        }
        List<EquipmentCameraEntity> cameraEntities = equipmentCameraService.getTodayEnd();
        if (cameraEntities.isEmpty()) {
            return;
        }
        cbssOrderInfoService.unbindEquipment(cameraEntities,true);
//        for (EquipmentCameraEntity camera : cameraEntities) {
//            //删除定时任务
//            aiDeviceConfigService.delete(camera);
//            //对应用户如果所有资源包到期，则用户停机
//        }
//        //删除云存
//        equipmentCameraService.deleteCloudRecord(cameraEntities);
//        //删除摄像头,删除状态变1,resourceId变空
//        equipmentCameraService.removeLogic(cameraEntities.stream().map(EquipmentCameraEntity::getId).collect(Collectors.toList()));
    }

    //每天晚上23:30同步云存
    @Scheduled(cron = "0 30 23 * * ?")
    public void cloudSyncAsync() {
        log.info("开始云存同步检查");
        try {
            equipmentCameraService.cloudSyncCheck();
        } catch (Exception e) {
            log.error("云存同步检查失败：{}", e.getMessage());
        }
        log.info("云存同步检查结束");
    }
}
