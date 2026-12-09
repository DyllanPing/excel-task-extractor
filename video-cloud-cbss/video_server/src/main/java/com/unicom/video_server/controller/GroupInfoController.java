package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.ResponseResult;
import com.unicom.handler.ServiceException;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.GroupCameraRelationEntity;
import com.unicom.video_server.entity.GroupInfoEntity;
import com.unicom.video_server.entity.UserCameraPollingEntity;
import com.unicom.video_server.entity.UserGroupRelationEntity;
import com.unicom.video_server.mapper.GroupInfoMapper;
import com.unicom.video_server.service.GroupCameraRelationService;
import com.unicom.video_server.service.GroupInfoService;
import com.unicom.video_server.service.UserCameraPollingService;
import com.unicom.video_server.service.UserGroupRelationService;
import com.unicom.video_server.vo.PageDeviceVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/groupInfo")
public class GroupInfoController {

    @Resource
    private GroupInfoService groupInfoService;

    @Resource
    private GroupInfoMapper groupInfoMapper;

    @Resource
    private GroupCameraRelationService groupCameraRelationService;
    @Resource
    private UserGroupRelationService groupRelationService;
    @Resource
    private UserCameraPollingService userCameraPollingService;
    @Resource
    private UserService userService;

    @PostMapping("/add")
    public ResponseResult<String> addGroupInfo(@RequestBody AddGroupInfoDTO groupInfoDTO) {
        UserInfo user = SessionUserUtils.getUser();
        groupInfoDTO.setCreator(user.getId());
        //校验是否有重名的分组
        if (groupInfoService.validateDuplicateGroupName(groupInfoDTO.getGroupName(),user)) {
            return ResponseResult.error("分组名称已存在");
        }
        // 校验是否超过20个分组
        if (groupInfoService.validateGroupCountLimit(user)) {
            return ResponseResult.error("分组数量已达上限");
        }
        GroupInfoEntity groupInfoEntity = new GroupInfoEntity();
        BeanUtils.copyProperties(groupInfoDTO,groupInfoEntity);
        groupInfoMapper.insert(groupInfoEntity);
        Integer groupId =groupInfoEntity.getId();
        List<GroupCameraRelationEntity> list = new ArrayList<>();
        if(groupInfoDTO.getCameraList()!=null && groupInfoDTO.getCameraList().size()>0){
            for (String camera : groupInfoDTO.getCameraList()){
                GroupCameraRelationEntity groupCameraRelation = new GroupCameraRelationEntity();
                groupCameraRelation.setCameraId(camera);
                groupCameraRelation.setGroupId(groupId);
                list.add(groupCameraRelation);
            }
            groupCameraRelationService.saveBatch(list);
        }
        //添加管理员身份
        UserGroupRelationEntity groupRelation= new UserGroupRelationEntity();
        groupRelation.setGroupId(groupId);
        groupRelation.setUserId(user.getId());
        groupRelation.setPermissionLevel(0);
        groupRelationService.save(groupRelation);
        return ResponseResult.success("添加完成");
    }
    @GetMapping("/list")
    public ResponseResult<Page<GroupInfoListDTO>> listGroupInfo(@RequestParam(defaultValue = "1", required = false) Integer pageNum,
                                                                @RequestParam(defaultValue = "10", required = false) Integer pageSize,
                                                                @RequestParam(value = "name", required = false)String name) {
        UserInfo user = SessionUserUtils.getUser();
        return ResponseResult.success(groupInfoService.listUser(user,name,pageNum,pageSize));
    }

    @GetMapping("/list-app")
    public ResponseResult<List<GroupInfoListDTO>> listGroupInfo(@RequestParam(value = "name", required = false)String name) {
        UserInfo user = SessionUserUtils.getUser();
        return ResponseResult.success(groupInfoService.listUserApp(user,name));
    }

    @GetMapping("/tree")
    public ResponseResult<List<GroupWithDevicesDTO>> getUserGroups() {
        UserInfo user = SessionUserUtils.getUser();
        return ResponseResult.success(groupInfoService.getGroupsWithDevices(user.getId()));
    }

    @GetMapping("/deviceList")
    public ResponseResult<List<PageDeviceVO>> listUserDevices() {
        UserInfo user = SessionUserUtils.getUser();
        return ResponseResult.success(groupInfoService.listUserDevices(user.getId()));
    }



    @GetMapping("/detail")
    public ResponseResult<GroupInfoEntity> getGroupInfo(@RequestParam Integer id) {
        UserInfo user = SessionUserUtils.getUser();
        checkGroupAccess(id, user.getId());
        return ResponseResult.success(groupInfoService.getById(id));
    }

    @GetMapping("/detail-app")
    public ResponseResult<GroupInfoListDTO> getGroupInfoApp(@RequestParam Integer id) {
        UserInfo user = SessionUserUtils.getUser();
        return ResponseResult.success(groupInfoService.getGroupInfoApp(id, user.getId()));
    }


    @PostMapping("/update")
    public ResponseResult<String> updateGroupInfo(@RequestBody AddGroupInfoDTO groupInfoDTO) {
        UserInfo user = SessionUserUtils.getUser();
        checkGroupAccess(groupInfoDTO.getId(), user.getId());
        GroupInfoEntity groupInfoEntity = groupInfoService.getById(groupInfoDTO.getId());
        if(!groupInfoEntity.getGroupName().equals(groupInfoDTO.getGroupName()) && groupInfoService.validateDuplicateGroupName(groupInfoDTO.getGroupName(),user)){
            return ResponseResult.error("分组名称已存在");
        }
        GroupInfoEntity groupInfo = new GroupInfoEntity();
        groupInfo.setGroupName(groupInfoDTO.getGroupName());
        groupInfo.setId(groupInfoDTO.getId());
        groupInfoService.updateById(groupInfo);
        Integer groupId = groupInfoDTO.getId();
        if(groupInfoDTO.getCameraList()!=null){
        List<String> newCameraList = groupInfoDTO.getCameraList(); // 新摄像头ID列表
// 1. 查询数据库中该分组现有的摄像头关联关系
        Map<String, Object> queryMap = new HashMap<>();
        queryMap.put("group_id", groupId);
        List<GroupCameraRelationEntity> existingRelations = groupCameraRelationService.listByMap(queryMap);
// 2. 提取现有摄像头ID集合
        Set<String> existingCameraIds = existingRelations.stream()
                .map(GroupCameraRelationEntity::getCameraId)
                .collect(Collectors.toSet());
// 3. 计算需要删除和新增的摄像头
        Set<String> newCameraSet = new HashSet<>(newCameraList);
// 需要删除的：数据库中存在但新列表中不存在
        List<Integer> idsToDelete = existingRelations.stream()
                .filter(entity -> !newCameraSet.contains(entity.getCameraId()))
                .map(GroupCameraRelationEntity::getId)
                .collect(Collectors.toList());
// 需要新增的：新列表中存在但数据库中不存在
        List<GroupCameraRelationEntity> entitiesToAdd = newCameraList.stream()
                .filter(cameraId -> !existingCameraIds.contains(cameraId))
                .map(cameraId -> {
                    GroupCameraRelationEntity entity = new GroupCameraRelationEntity();
                    entity.setCameraId(cameraId);
                    entity.setGroupId(groupId);
                    return entity;
                })
                .collect(Collectors.toList());
// 4. 执行批量删除和新增
            if (!idsToDelete.isEmpty()) {
                groupCameraRelationService.removeByIds(idsToDelete);
            }
            if (!entitiesToAdd.isEmpty()) {
                groupCameraRelationService.saveBatch(entitiesToAdd);
            }

        }
        return ResponseResult.success("修改成功");
    }

    @GetMapping("/delete")
    public ResponseResult<String> deleteGroup(@RequestParam Integer id){
        UserInfo user = SessionUserUtils.getUser();
        checkGroupAccess(id, user.getId());
        groupInfoService.deleteGroup(id);
        groupRelationService.deleteRelation(id);
        groupCameraRelationService.deleteRelation(id);
        return ResponseResult.success("删除成功");
    }


    @GetMapping("/pollingList")
    public ResponseResult<PollingDTO> pollingList(){
        PollingDTO pollingDTO = new PollingDTO();
        UserInfo user = SessionUserUtils.getUser();
        // 构建查询条件时指定字段
        LambdaQueryWrapper<UserCameraPollingEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(UserCameraPollingEntity::getCameraId); // 关键：仅查询 cameraId
        List<String> cameraIdStrs = userCameraPollingService.list(wrapper)   // 查询仅含 cameraId 的实体列表
                .stream()
                .map(UserCameraPollingEntity::getCameraId)  // 提取 Integer 类型的 cameraId
                .map(String::valueOf)                       // 转换为 String 类型
                .collect(Collectors.toList());              // 收集为 List<String>
        pollingDTO.setPollingTime(userService.getById(user.getId()).getPollingTime());
        pollingDTO.setCameraId(cameraIdStrs);
        return ResponseResult.success(pollingDTO);
    }

    @PostMapping("/savePollingList")
    public ResponseResult<String> savePollingList(@RequestBody SavePollingDTO savePollingDTO){
        UserInfo user = SessionUserUtils.getUser();
        List<UserCameraPollingEntity> list = new ArrayList<>();
        List<String> stringList = savePollingDTO.getList();
        if(stringList==null || stringList.size()==0){
            return ResponseResult.error("轮询列表不能为空");
        }
        //轮询时间放到用户表
        UserEntity userEntity = new UserEntity();
        userEntity.setPollingTime(savePollingDTO.getPollingTime());
        userEntity.setId(user.getId());
        userService.updateById(userEntity);
        //删除之前的
        LambdaUpdateWrapper<UserCameraPollingEntity> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        lambdaUpdateWrapper.set(UserCameraPollingEntity::getDeleteStatus,1).eq(UserCameraPollingEntity::getUserId,user.getId());
        userCameraPollingService.update(lambdaUpdateWrapper);
        for (String id : stringList){
            UserCameraPollingEntity userCameraPolling = new UserCameraPollingEntity();
            userCameraPolling.setUserId(user.getId());
            userCameraPolling.setCameraId(id);
            list.add(userCameraPolling);
        }
        userCameraPollingService.saveBatch(list);
        return ResponseResult.success("保存成功");
    }

    @GetMapping("/maxMemberConfig")
    public ResponseResult<Integer> maxMemberConfig() {
        UserInfo user = SessionUserUtils.getUser();
        UserEntity userEntity = userService.getById(user.getId());
        Integer maxGroupMember = userEntity != null && userEntity.getMaxGroupMember() != null
                ? userEntity.getMaxGroupMember() : 6;
        return ResponseResult.success(maxGroupMember);
    }

    @PostMapping("/updateMaxMember")
    public ResponseResult<String> updateMaxMember(@RequestParam Integer maxMember) {
        UserInfo user = SessionUserUtils.getUser();
        UserEntity userEntity = new UserEntity();
        userEntity.setId(user.getId());
        userEntity.setMaxGroupMember(maxMember);
        userService.updateById(userEntity);
        return ResponseResult.success("更新成功");
    }

    /**
     * 校验当前用户是否有权限访问指定分组
     */
    private void checkGroupAccess(Integer groupId, Long userId) {
        LambdaQueryWrapper<UserGroupRelationEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserGroupRelationEntity::getGroupId, groupId)
                .eq(UserGroupRelationEntity::getUserId, userId);
        if (groupRelationService.count(wrapper) == 0) {
            throw new ServiceException("无权访问该分组");
        }
    }

}
