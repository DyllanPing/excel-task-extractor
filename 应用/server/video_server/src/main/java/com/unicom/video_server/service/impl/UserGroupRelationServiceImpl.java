package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.DictDTO;
import com.unicom.video_server.dto.GroupUserDTO;
import com.unicom.video_server.entity.GroupCameraRelationEntity;
import com.unicom.video_server.entity.UserGroupRelationEntity;
import com.unicom.video_server.mapper.UserGroupRelationMapper;
import com.unicom.video_server.service.UserGroupRelationService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service
public class UserGroupRelationServiceImpl extends ServiceImpl<UserGroupRelationMapper, UserGroupRelationEntity> implements UserGroupRelationService {

    @Resource
    private UserGroupRelationMapper userGroupRelationMapper;
    @Override
    public List<UserGroupRelationEntity> getByUserId(Integer userId) {
        QueryWrapper<UserGroupRelationEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        return list(queryWrapper);
    }

    @Override
    public List<UserGroupRelationEntity> getByGroupId(Integer groupId) {
        QueryWrapper<UserGroupRelationEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("group_id", groupId);
        return list(queryWrapper);
    }

    @Override
    public IPage<GroupUserDTO> getUsersByUserId(Long userId, String name, Integer pageNum, Integer pageSize) {
        IPage<GroupUserDTO> groupUserDTOS = userGroupRelationMapper.getList(userId,name, AesEncryptUtil.KEY,new Page<>(pageNum,pageSize));
        return groupUserDTOS;
    }

    @Override
    public ResponseResult<String> updateRelation(GroupUserDTO groupUserDTO) {
            UserGroupRelationEntity groupRelation = userGroupRelationMapper.selectById(groupUserDTO.getUserGroupId());
            Integer count = userGroupRelationMapper.getCount(Integer.valueOf(groupUserDTO.getUserGroupId()),Integer.valueOf(groupUserDTO.getGroupId()));

            if(count ==null || count == 0 || groupRelation.getGroupId().equals(groupUserDTO.getGroupId())){
                UserGroupRelationEntity userGroupRelation= new UserGroupRelationEntity();
                userGroupRelation.setId(Integer.valueOf(groupUserDTO.getUserGroupId()));
                userGroupRelation.setGroupId(Integer.valueOf(groupUserDTO.getGroupId()));
                userGroupRelation.setPermissionLevel(Integer.valueOf(groupUserDTO.getPermissionLevel()));
                userGroupRelationMapper.updateById(userGroupRelation);
                return ResponseResult.success("修改成功");
            }
            return ResponseResult.error("分组已存在该用户");
    }

    @Override
    public void deleteRelation(Integer groupId) {
        QueryWrapper<UserGroupRelationEntity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("group_id", groupId);
        userGroupRelationMapper.delete(queryWrapper);
    }

    @Override
    public List<DictDTO> getPermissionLevel(String typeCode) {
        return userGroupRelationMapper.getPermissionLevel(typeCode);
    }

    @Override
    public void deleteRelationsById(List<Integer> ids) {
        if(ids!=null && ids.size()>0){
            QueryWrapper<UserGroupRelationEntity> queryWrapper = new QueryWrapper<>();
            queryWrapper.in("id", ids);
            userGroupRelationMapper.delete(queryWrapper);
        }
    }

}
