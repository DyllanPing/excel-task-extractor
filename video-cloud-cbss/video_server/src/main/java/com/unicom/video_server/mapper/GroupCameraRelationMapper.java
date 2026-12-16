package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.dto.GroupCameraDTO;
import com.unicom.video_server.entity.GroupCameraRelationEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface GroupCameraRelationMapper extends BaseMapper<GroupCameraRelationEntity> {
    /**
     * 查询分组下已绑定的摄像机列表（历史查询）。
     *
     * @param groupId 分组ID
     * @return 摄像机列表
     */
    List<GroupCameraDTO> getListByGroupId(Integer groupId);

    /**
     * 按分组查询摄像机列表，并支持按设备主键过滤。
     *
     * <p>注意：这里的 {@code videoId} 对应 {@code equipment_camera.id}（返回 DTO 中的 {@code ecId}）。</p>
     * <p>当 {@code videoId} 为 {@code null} 时等价于不加过滤条件。</p>
     *
     * @param groupId 分组ID
     * @param videoId 可选过滤条件（设备表主键ID）
     * @return 摄像机列表
     */
    List<GroupCameraDTO> getListByGroupIdFiltered(@Param("groupId") Integer groupId, @Param("videoId") Long videoId);

    List<String> pollingList(Integer groupId, Integer polling);
    
    GroupCameraDTO getByChannelId(String channelId);
}