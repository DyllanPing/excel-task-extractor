package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.dto.DictDTO;
import com.unicom.video_server.dto.GroupUserDTO;
import com.unicom.video_server.entity.UserGroupRelationEntity;
import com.unicom.video_server.vo.EquipmentCameraVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserGroupRelationMapper extends BaseMapper<UserGroupRelationEntity> {
    IPage<GroupUserDTO> getList(@Param("userId")Long userId, @Param("name")String name, @Param("aesKey") String aesKey, @Param("page") Page<GroupUserDTO> page);
    List<DictDTO> getPermissionLevel(String typeCode);
    List<UserInfo> getUserInfo(@Param("id")Integer id,@Param("aesKey") String aesKey);
    Integer getCount(@Param("id")Integer id,@Param("groupId")Integer groupId);
}
