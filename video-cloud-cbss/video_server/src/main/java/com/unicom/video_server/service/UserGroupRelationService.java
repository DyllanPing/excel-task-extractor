package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.DictDTO;
import com.unicom.video_server.dto.GroupUserDTO;
import com.unicom.video_server.entity.UserGroupRelationEntity;

import java.util.List;

public interface UserGroupRelationService extends IService<UserGroupRelationEntity> {
    List<UserGroupRelationEntity> getByUserId(Integer userId);
    List<UserGroupRelationEntity> getByGroupId(Integer groupId);
    IPage<GroupUserDTO> getUsersByUserId(Long userId, String name, Integer pageNum, Integer pageSize);
    ResponseResult<String> updateRelation(GroupUserDTO groupUserDTO);
    void deleteRelation(Integer groupId);

    List<DictDTO> getPermissionLevel(String typeCode);
    void deleteRelationsById(List<Integer> groupIds);
}
