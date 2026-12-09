package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.GroupCameraDTO;
import com.unicom.video_server.entity.GroupCameraRelationEntity;
import com.unicom.video_server.vo.EquipmentCameraVO;

import java.util.List;

public interface GroupCameraRelationService extends IService<GroupCameraRelationEntity> {
    List<GroupCameraRelationEntity> getByGroupId(Integer groupId);

    /**
     * 查询分组下所有已绑定的摄像机（历史接口，保持原有行为）。
     *
     * @param groupId 分组ID
     * @return 摄像机列表
     */
    List<GroupCameraDTO> getListByGroupId(Integer groupId);

    /**
     * 查询分组下已绑定的摄像机，并支持按 {@code videoId} 过滤。
     *
     * <p>{@code videoId} 语义：对应 {@code equipment_camera.id}（返回 DTO 中的 {@code ecId}）。</p>
     * <p>当 {@code videoId} 为 {@code null} 时，返回该分组下全部摄像机（与 {@link #getListByGroupId(Integer)} 一致）。</p>
     *
     * @param groupId 分组ID
     * @param videoId 可选过滤条件（设备表主键ID）
     * @return 摄像机列表
     */
    List<GroupCameraDTO> getListByGroupId(Integer groupId, Long videoId);
    List<GroupCameraRelationEntity> getByCameraId(Integer cameraId);
    void deleteRelation(Integer groupId);
    void deleteRelationsById(List<Integer> groupId);
    List<EquipmentCameraVO> getListAddByGroupId(Integer groupId, String name);
    void deleteRelationsByCameraId(String cameraId);

    List<String> pollingList(Integer groupId, Boolean open);
    
    GroupCameraDTO getByChannelId(String channelId);
}
