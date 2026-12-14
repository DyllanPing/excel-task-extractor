package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.GroupCameraRelationEntity;
import com.unicom.video_server.entity.GroupInfoEntity;
import com.unicom.video_server.entity.UserGroupRelationEntity;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.mapper.GroupInfoMapper;
import com.unicom.video_server.mapper.UserGroupRelationMapper;
import com.unicom.video_server.service.GroupCameraRelationService;
import com.unicom.video_server.service.GroupInfoService;
import com.unicom.video_server.service.UserGroupRelationService;
import com.unicom.video_server.vo.EquipmentCameraVO;
import com.unicom.video_server.vo.PageDeviceVO;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class GroupInfoServiceImpl extends ServiceImpl<GroupInfoMapper, GroupInfoEntity> implements GroupInfoService {

    @Resource
    private GroupInfoMapper groupInfoMapper;
    @Resource
    private UserGroupRelationMapper groupRelationMapper;
    @Resource
    private UserGroupRelationService groupRelationService;
    @Resource
    private EquipmentCameraMapper equipmentCameraMapper;
    @Resource
    private GroupCameraRelationService groupCameraRelationService;

    @Override
    public Boolean validateDuplicateGroupName(String groupName,UserInfo user) {
        LambdaQueryWrapper<GroupInfoEntity> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(GroupInfoEntity::getGroupName,groupName).eq(GroupInfoEntity::getCreator,user.getId());
        List<GroupInfoEntity> groupInfoEntities= groupInfoMapper.selectList(lambdaQueryWrapper);
        if(groupInfoEntities.size()>0){
            return true;
        }else {
            return false;
        }
    }

    @Override
    public Boolean validateGroupCountLimit(UserInfo user) {
        LambdaQueryWrapper<GroupInfoEntity> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(GroupInfoEntity::getCreator,user.getId());
        Integer count = groupInfoMapper.selectCount(lambdaQueryWrapper);
        if(count>19){
            return true;
        }else {
            return false;
        }
    }

    @Override
    public Page<GroupInfoListDTO> listUser(UserInfo user, String name, Integer pageNum, Integer pageSize) {
        synchronizeDefaultGroup();
        // 创建分页对象
        Page<GroupInfoListDTO> page = new Page<>(pageNum, pageSize);
        Page<GroupInfoListDTO>  groupList= groupInfoMapper.findGroupList(user.getId(),page,name);
        return groupList;
    }

    @Override
    public List<GroupInfoListDTO> listUserApp(UserInfo user, String name) {
        synchronizeDefaultGroup();
        // 创建分页对象
        List<GroupInfoListDTO>  groupList= groupInfoMapper.findGroupListApp(user.getId(),name);
        return groupList;
    }

    @Override
    public List<GroupWithDevicesDTO> getGroupsWithDevices(Long userId) {
        synchronizeDefaultGroup();
        // 执行Mapper查询，获取基础数据
        List<GroupDeviceDTO> groupDeviceDTOs = groupInfoMapper.findGroupDetailsByUserId(userId);
        // 使用LinkedHashMap保持插入顺序
        Map<Long, GroupWithDevicesDTO> groupMap = new LinkedHashMap<>();
        // 遍历处理每条记录
        groupDeviceDTOs.forEach(dto -> {
            Long groupId = dto.getId();

            // 初始化分组对象（如果不存在）
            GroupWithDevicesDTO group = groupMap.computeIfAbsent(groupId, k ->
                    new GroupWithDevicesDTO(
                            groupId,
                            dto.getName(),
                            dto.getCreateTime(), // 确保时间类型转换正确
                            "group",
                            dto.getPermissionLevel(),
                            new ArrayList<>()    // 初始化空设备列表
                    )
            );
            // 添加有效设备ID到分组
            String deviceId = dto.getDeviceId();
            if (deviceId != null && !deviceId.isEmpty() && dto.getOnline()!=null && (dto.getOnline()==0 || dto.getOnline()==1) && !dto.getDeleteStatus()) {
                DeviceDTO device = new DeviceDTO(
                        dto.getId(),
                        dto.getEcId(),
                        dto.getEcDeviceId(),
                        dto.getChannelId(),
                        dto.getResourceId(),
                        dto.getDeviceName(),
                        dto.getOnline(),
                        dto.getKeepAliveTime(),
                        "device",
                        dto.getIsMeituan(),
                        dto.getCreditCode(),
                        dto.getDeviceDesc(),
                        dto.getAudioEnabled()
                );
                group.getChildren().add(device);
            }
        });

        return new ArrayList<>(groupMap.values());
    }

    @Override
    public List<PageDeviceVO> listUserDevices(Long userId) {
        List<String> deviceIds = getGroupsWithDevices(userId).stream()
                .flatMap(group -> group.getChildren().stream())
                .map(DeviceDTO::getId)
                .collect(Collectors.toList());
        if (deviceIds.isEmpty()) {
            return Collections.emptyList();
        }
        // 仅补全分组授权范围内的设备，保留原分组顺序及跨组重复项。
        Map<String, PageDeviceVO> devices = equipmentCameraMapper.listDeviceByIds(deviceIds).stream()
                .collect(Collectors.toMap(PageDeviceVO::getId, device -> device));
        return deviceIds.stream()
                .map(devices::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteGroup(Integer id) {
        groupInfoMapper.deleteById(id);
        LambdaQueryWrapper<UserGroupRelationEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserGroupRelationEntity::getGroupId,id.toString());
        groupRelationMapper.delete(queryWrapper);
    }



    @Override
    public GroupInfoListDTO getGroupInfoApp(Integer id, Long userId) {
        GroupInfoListDTO groupInfoApp= groupInfoMapper.getGroupInfoApp(id, userId);
        groupInfoApp.setUserInfoList(groupRelationMapper.getUserInfo(id, AesEncryptUtil.KEY));
        return groupInfoApp;
    }

    private void synchronizeDefaultGroup() {
        UserInfo user = SessionUserUtils.getUser();
        List<EquipmentCameraVO> videoList = equipmentCameraMapper.videoList(user.getId(),null);
        LambdaQueryWrapper<GroupInfoEntity> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(GroupInfoEntity::getCreator, user.getId()).eq(GroupInfoEntity::getIsDefault, 1);
        //先查一下是否有默认分组
        List<GroupInfoEntity> list = groupInfoMapper.selectList(lambdaQueryWrapper);
        if (videoList.size() >= 0 && list.size() == 0) {
            //没分组，有设备
            GroupInfoEntity groupInfoEntity = new GroupInfoEntity();
            groupInfoEntity.setGroupName("我的分组");
            groupInfoEntity.setIsDefault(1);
            groupInfoEntity.setCreator(user.getId());
            groupInfoMapper.insert(groupInfoEntity);
            Integer groupId = groupInfoEntity.getId();
            List<GroupCameraRelationEntity> relationEntityList = new ArrayList<>();
            for (EquipmentCameraVO camera : videoList) {
                GroupCameraRelationEntity groupCameraRelation = new GroupCameraRelationEntity();
                groupCameraRelation.setCameraId(camera.getChannelId());
                groupCameraRelation.setGroupId(groupId);
                relationEntityList.add(groupCameraRelation);
            }
            groupCameraRelationService.saveBatch(relationEntityList);
            //添加管理员身份
            UserGroupRelationEntity groupRelation= new UserGroupRelationEntity();
            groupRelation.setGroupId(groupId);
            groupRelation.setUserId(user.getId());
            groupRelation.setPermissionLevel(0);
            groupRelationService.save(groupRelation);
        } else {
            Integer groupId = list.get(0).getId();
            //有分组有设备比较差异
            List<GroupCameraRelationEntity> byGroupId = groupCameraRelationService.getByGroupId(groupId);
            // 提取两个列表的channelId集合
            Set<String> existingIds = byGroupId.stream()
                    .map(GroupCameraRelationEntity::getCameraId)
                    .collect(Collectors.toSet());
            Set<String> videoIds = videoList.stream()
                    .map(EquipmentCameraVO::getChannelId)
                    .collect(Collectors.toSet());

// 确定需要添加和删除的channelId
            Set<String> toAdd = new HashSet<>(videoIds);
            toAdd.removeAll(existingIds); // 差集：video有而group没有
            Set<String> toRemove = new HashSet<>(existingIds);
            toRemove.removeAll(videoIds); // 差集：group有而video没有

            if (!toAdd.isEmpty()) {
                List<GroupCameraRelationEntity> addEntities = toAdd.stream()
                        .map(channelId -> new GroupCameraRelationEntity()
                                        .setCameraId(channelId)
                                        .setGroupId(groupId)
                        ).collect(Collectors.toList());
                groupCameraRelationService.saveBatch(addEntities);  // 批量插入
            }
            if (!toRemove.isEmpty()) {
                QueryWrapper<GroupCameraRelationEntity> wrapper = new QueryWrapper<>();
                wrapper.eq("group_id", groupId)
                        .in("camera_id", toRemove);
                groupCameraRelationService.remove(wrapper);  // 批量删除
            }

        }
    }
}
