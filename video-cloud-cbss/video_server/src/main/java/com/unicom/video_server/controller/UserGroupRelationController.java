package com.unicom.video_server.controller;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.DictDTO;
import com.unicom.video_server.dto.GroupUserDTO;
import com.unicom.video_server.dto.UserGroupDTO;
import com.unicom.video_server.entity.UserGroupRelationEntity;
import com.unicom.video_server.service.UserGroupRelationService;
import com.unicom.video_server.utils.PhoneNumberValidator;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/userGroupRelation")
public class UserGroupRelationController {

    @Resource
    private UserGroupRelationService userGroupRelationService;

    @Resource
    private UserService userService;

    @PostMapping("/add")
    public ResponseResult<String> addRelation(@RequestBody UserGroupDTO userGroupDTO) {
        //判断是否有100个
        List<String> userNames = userGroupDTO.getUserNames();
        userNames = PhoneNumberValidator.validateAndFilterPhoneNumbers(userNames);
        if(userNames.size()==0){
            return ResponseResult.error("请输入相应用户名");
        }
        Set<String> set = new HashSet<>(userNames);
        if (set.size() < userNames.size()) {
            return ResponseResult.error("存在重复账号");
        }
        Set<String> userIds =  userService.createUser(userNames);
        if(userIds.contains("-1")){
            return ResponseResult.error("可创建用户数量达到上限，仅能添加已注册用户");
        }
        List<UserGroupRelationEntity> list = new ArrayList<>();
        //判断该组的用户列表
        List<UserGroupRelationEntity> userGroupRelationEntities= userGroupRelationService.getByGroupId(userGroupDTO.getGroupId());
        Set<Long> existingUserIds = userGroupRelationEntities.stream()
                .map(UserGroupRelationEntity::getUserId)
                .collect(Collectors.toSet());
        for (String userId : userIds){
            if(!existingUserIds.contains(Long.parseLong(userId))){
                UserGroupRelationEntity userGroupEntity = new UserGroupRelationEntity();
                userGroupEntity.setGroupId(userGroupDTO.getGroupId());
                userGroupEntity.setPermissionLevel(Integer.valueOf(userGroupDTO.getPermissionLevel()));
                userGroupEntity.setUserId(Long.valueOf(userId));
                list.add(userGroupEntity);
            }
        }
        userGroupRelationService.saveBatch(list);
//        // 创建String类型的临时集合
//        Set<String> existingAsStr = existingUserIds.stream()
//                .map(String::valueOf)
//                .collect(Collectors.toSet());
//// 直接使用Set的交集操作（retainAll）
//        Set<String> result = new HashSet<>(userIds);
//        result.retainAll(existingAsStr);  // 直接修改原集合，效率更高
//        //返回已存在用户
        return ResponseResult.success("添加成功");
    }

    @GetMapping("/users")
    public ResponseResult<IPage<GroupUserDTO>> getUsersByUserId(@RequestParam(defaultValue = "1", required = false) Integer pageNum,
                                                               @RequestParam(defaultValue = "10", required = false) Integer pageSize,
                                                               @RequestParam(value = "name", required = false)String name) {
        UserInfo user = SessionUserUtils.getUser();
        IPage<GroupUserDTO> users= userGroupRelationService.getUsersByUserId(user.getId(),name,pageNum,pageSize);
        return ResponseResult.success(users);
    }

    @PostMapping("/update")
    public ResponseResult<String> updateRelation(@RequestBody GroupUserDTO groupUserDTO) {
        return userGroupRelationService.updateRelation(groupUserDTO);
    }


    @GetMapping("/user/{userId}")
    public List<UserGroupRelationEntity> getByUserId(@PathVariable Integer userId) {
        return userGroupRelationService.getByUserId(userId);
    }

    @GetMapping("/group/{groupId}")
    public List<UserGroupRelationEntity> getByGroupId(@PathVariable Integer groupId) {
        return userGroupRelationService.getByGroupId(groupId);
    }



    @GetMapping("/delete")
    public ResponseResult<String> deleteRelation(@RequestParam Integer id) {
        userGroupRelationService.removeById(id);
        return ResponseResult.success("删除成功");
    }

    @GetMapping("/delete-batch")
    public ResponseResult<String> deleteRelation(@RequestParam List<Integer> ids) {
        userGroupRelationService.deleteRelationsById(ids);
        return ResponseResult.success("删除成功");
    }
    @GetMapping("/permissionLevel")
    public ResponseResult<List<DictDTO>> getPermissionLevel(@RequestParam String typeCode){
        return ResponseResult.success(userGroupRelationService.getPermissionLevel(typeCode));
    }

}
