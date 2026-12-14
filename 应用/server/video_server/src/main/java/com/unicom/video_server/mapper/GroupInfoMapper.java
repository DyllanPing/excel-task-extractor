package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.video_server.dto.GroupDeviceDTO;
import com.unicom.video_server.dto.GroupInfoListDTO;
import com.unicom.video_server.dto.GroupUserDTO;
import com.unicom.video_server.entity.GroupInfoEntity;
import com.unicom.video_server.vo.EquipmentCameraVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface GroupInfoMapper extends BaseMapper<GroupInfoEntity> {

    List<GroupDeviceDTO> findGroupDetailsByUserId(Long userId);

    Page<GroupInfoListDTO> findGroupList(@Param("userId") Long userId,@Param("page") Page<GroupInfoListDTO> page,@Param("name") String name);

    List<GroupInfoListDTO> findGroupListApp(@Param("userId") Long userId,@Param("name") String name);
    GroupInfoListDTO getGroupInfoApp(@Param("id") Integer id, @Param("userId") Long userId);
}
