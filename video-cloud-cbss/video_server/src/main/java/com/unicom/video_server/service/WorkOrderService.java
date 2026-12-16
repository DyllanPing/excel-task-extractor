package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.dto.WorkOrderAuditDTO;
import com.unicom.video_server.dto.WorkOrderSaveDTO;
import com.unicom.video_server.dto.WorkOrderSubmitDTO;
import com.unicom.video_server.entity.WorkOrderEntity;
import com.unicom.video_server.vo.WorkOrderDetailVO;
import com.unicom.video_server.vo.WorkOrderVO;

import java.util.List;

public interface WorkOrderService extends IService<WorkOrderEntity> {

    Page<WorkOrderVO> page(Integer pageNum, Integer pageSize, String status, Long enterpriseId, Long assigneeId, Long creatorId);

    WorkOrderDetailVO detail(Long id);

    Integer pendingCount();

    WorkOrderVO save(WorkOrderSaveDTO dto, UserInfo user);

    List<WorkOrderVO> batchSave(List<WorkOrderSaveDTO> dtos, UserInfo user);

    void assign(Long id, Long assigneeId, UserInfo user);

    void reassign(Long id, Long assigneeId, UserInfo user);

    void start(Long id, UserInfo user);

    void submit(WorkOrderSubmitDTO dto, UserInfo user);

    void approve(Long id, UserInfo user);

    void reject(WorkOrderAuditDTO dto, UserInfo user);
}
