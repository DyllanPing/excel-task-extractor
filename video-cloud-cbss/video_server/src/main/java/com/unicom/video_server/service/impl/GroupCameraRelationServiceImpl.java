package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.dto.GroupCameraDTO;
import com.unicom.video_server.entity.GroupCameraRelationEntity;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.mapper.GroupCameraRelationMapper;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.service.GroupCameraRelationService;
import com.unicom.video_server.vo.EquipmentCameraVO;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class GroupCameraRelationServiceImpl extends ServiceImpl<GroupCameraRelationMapper, GroupCameraRelationEntity> implements GroupCameraRelationService {


    @Resource
    private GroupCameraRelationMapper groupCameraRelationMapper;
    @Resource
    private EquipmentCameraMapper equipmentCameraMapper;

    @Resource
    private EquipmentCameraService equipmentCameraService;

    @Override
    public List<GroupCameraRelationEntity> getByGroupId(Integer groupId) {
        QueryWrapper<GroupCameraRelationEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("group_id", groupId);
        return list(queryWrapper);
    }

    @Override
    public List<GroupCameraDTO> getListByGroupId(Integer groupId) {
        // 兼容历史接口：不传过滤条件时返回全量
        return getListByGroupId(groupId, null);
    }

    @Override
    public List<GroupCameraDTO> getListByGroupId(Integer groupId, Long videoId) {
        // 过滤下沉到 SQL：避免先全量查询后在内存中过滤，减少数据传输与对象构建开销
        List<GroupCameraDTO> groupCameraDTOS = groupCameraRelationMapper.getListByGroupIdFiltered(groupId, videoId);
        List<EquipmentCameraVO> videoVOIPage = groupCameraDTOS.stream()
                .map(dto -> {
                    EquipmentCameraVO vo = new EquipmentCameraVO();
                    // 这里仅组装 getSnap 所需的最小字段集，避免不必要的字段填充
                    vo.setOnline(dto.getOnline());
                    vo.setChannelId(dto.getChannelId());
                    vo.setSnapshot(dto.getSnapshot());
                    vo.setSnapshotTime(dto.getSnapshotTime());
                    vo.setDeviceId(dto.getDeviceId());
                    vo.setId(dto.getEcId());
                    return vo;
                })
                .collect(Collectors.toList());
        // 统一补齐/刷新抓拍相关信息（内部按 channelId 等字段处理）
        equipmentCameraService.getSnap(videoVOIPage);
        return groupCameraDTOS;
    }

    @Override
    public List<GroupCameraRelationEntity> getByCameraId(Integer cameraId) {
        QueryWrapper<GroupCameraRelationEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("camera_id", cameraId);
        return list(queryWrapper);
    }

    @Override
    public void deleteRelation(Integer groupId) {
        QueryWrapper<GroupCameraRelationEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.in("group_id", groupId);
        groupCameraRelationMapper.delete(queryWrapper);
    }

    @Override
    public void deleteRelationsById(List<Integer> ids) {
        if(ids!=null && ids.size()>0){
            QueryWrapper<GroupCameraRelationEntity> queryWrapper = new QueryWrapper<>();
            queryWrapper.in("id", ids);
            groupCameraRelationMapper.delete(queryWrapper);
        }
    }

    @Override
    public List<EquipmentCameraVO> getListAddByGroupId(Integer groupId,String name) {
        UserInfo user = SessionUserUtils.getUser();
        // 已经存在关联的摄像机（用于做差集过滤）
        List<GroupCameraDTO> existingRelations = groupCameraRelationMapper.getListByGroupId(groupId);
        // 提取已存在关联的摄像机ID集合
        Set<String> existingCameraIds = existingRelations.stream()
                .map(GroupCameraDTO::getCameraId)
                .collect(Collectors.toSet());
        // 获取用户有权限访问的所有摄像机列表
        List<EquipmentCameraVO> allCameras = equipmentCameraMapper.videoList(user.getId(), name);

        // 过滤获取可添加的摄像机列表（差集：用户可见 - 已关联）
        List<EquipmentCameraVO> addableCameras = allCameras.stream()
                .filter(camera -> !existingCameraIds.contains(camera.getChannelId()))
                .collect(Collectors.toList());

        return addableCameras;
    }

    @Override
    public void deleteRelationsByCameraId(String cameraId) {
        QueryWrapper<GroupCameraRelationEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.in("camera_id", cameraId);
        groupCameraRelationMapper.delete(queryWrapper);
    }

    @Override
    public List<String> pollingList(Integer groupId,Boolean open) {
        List<String> pollingDTO;
        if(open){
            pollingDTO = groupCameraRelationMapper.pollingList(groupId,0);
        }else {
            pollingDTO = groupCameraRelationMapper.pollingList(groupId,null);
        }
        return pollingDTO;
    }

    @Override
    public GroupCameraDTO getByChannelId(String channelId) {
        return groupCameraRelationMapper.getByChannelId(channelId);
    }
}
