package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.GroupCameraDTO;
import com.unicom.video_server.entity.GroupCameraRelationEntity;
import com.unicom.video_server.entity.UserGroupRelationEntity;
import com.unicom.video_server.mapper.UserGroupRelationMapper;
import com.unicom.video_server.service.GroupCameraRelationService;
import com.unicom.video_server.vo.EquipmentCameraVO;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/groupCameraRelation")
public class GroupCameraRelationController {

    @Resource
    private GroupCameraRelationService groupCameraRelationService;

    @Resource
    private UserGroupRelationMapper userGroupRelationMapper;

    @GetMapping("/add")
    public ResponseResult<String> addRelation(@RequestParam Integer groupId, @RequestParam List<String> channelIds) {
        checkGroupAccess(groupId);
        List<GroupCameraRelationEntity> list = new ArrayList<>();
        if (channelIds != null && channelIds.size() > 0) {
            for (String channelId : channelIds) {
                GroupCameraRelationEntity groupCameraRelation = new GroupCameraRelationEntity();
                groupCameraRelation.setGroupId(groupId);
                groupCameraRelation.setCameraId(channelId);
                list.add(groupCameraRelation);
            }
        }
        groupCameraRelationService.saveBatch(list);
        return ResponseResult.success("添加成功");
    }

    @GetMapping("/group")
    public ResponseResult<List<GroupCameraDTO>> getByGroupId(@RequestParam Integer groupId,
                                                             @RequestParam(required = false) Long videoId) {
        checkGroupAccess(groupId);
        return ResponseResult.success(groupCameraRelationService.getListByGroupId(groupId, videoId));
    }

    @GetMapping("/list-add")
    public ResponseResult<List<EquipmentCameraVO>> getListAdd(@RequestParam Integer groupId, @RequestParam(required = false) String name) {
        checkGroupAccess(groupId);
        return ResponseResult.success(groupCameraRelationService.getListAddByGroupId(groupId, name));
    }

    @PostMapping("/update")
    public boolean updateRelation(@RequestBody GroupCameraRelationEntity relation) {
        if (relation.getGroupId() != null) {
            checkGroupAccess(relation.getGroupId());
        }
        return groupCameraRelationService.updateById(relation);
    }

    @GetMapping("/delete")
    public ResponseResult<String> deleteRelation(@RequestParam List<Integer> ids) {
        List<GroupCameraRelationEntity> relations = groupCameraRelationService.listByIds(ids);
        for (GroupCameraRelationEntity relation : relations) {
            checkGroupAccess(relation.getGroupId());
        }
        groupCameraRelationService.deleteRelationsById(ids);
        return ResponseResult.success("删除成功");
    }

    @GetMapping("/camera/{cameraId}")
    public List<GroupCameraRelationEntity> getByCameraId(@PathVariable Integer cameraId) {
        return groupCameraRelationService.getByCameraId(cameraId);
    }

    private void checkGroupAccess(Integer groupId) {
        UserInfo user = SessionUserUtils.getUser();
        Integer count = userGroupRelationMapper.selectCount(
                new QueryWrapper<UserGroupRelationEntity>()
                        .eq("user_id", user.getId())
                        .eq("group_id", groupId));
        if (count == null || count == 0) {
            throw new ServiceException("无权限访问该分组");
        }
    }
}