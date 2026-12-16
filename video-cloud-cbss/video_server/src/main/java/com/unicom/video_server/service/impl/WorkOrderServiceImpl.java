package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.dto.WorkOrderAuditDTO;
import com.unicom.video_server.dto.WorkOrderSaveDTO;
import com.unicom.video_server.dto.WorkOrderSubmitDTO;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.service.WorkOrderService;
import com.unicom.video_server.service.InspectionAccessService;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.vo.WorkOrderDetailVO;
import com.unicom.video_server.vo.WorkOrderOperationLogVO;
import com.unicom.video_server.vo.WorkOrderVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
public class WorkOrderServiceImpl extends ServiceImpl<WorkOrderMapper, WorkOrderEntity> implements WorkOrderService {

    @Resource
    private WorkOrderMapper workOrderMapper;

    @Resource
    private WorkOrderOperationLogMapper operationLogMapper;

    @Resource
    private StoreMapper storeMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private UserInspectionRoleMapper userInspectionRoleMapper;

    @Resource
    private InspectionRecordMapper inspectionRecordMapper;

    @Resource
    private InspectionRecordItemMapper inspectionRecordItemMapper;

    @Resource
    private InspectionPhotoMapper inspectionPhotoMapper;

    @Resource
    private InspectionAccessService accessService;

    @Override
    public Page<WorkOrderVO> page(Integer pageNum, Integer pageSize, String status, Long enterpriseId, Long assigneeId, Long creatorId) {
        Page<WorkOrderEntity> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<WorkOrderEntity> wrapper = visibleOrders();
        wrapper.select(WorkOrderEntity::getId, WorkOrderEntity::getOrderNo, WorkOrderEntity::getStoreId,
                WorkOrderEntity::getCategory, WorkOrderEntity::getSeverity, WorkOrderEntity::getDescription,
                WorkOrderEntity::getRequirement, WorkOrderEntity::getDeadline, WorkOrderEntity::getAssigneeId,
                WorkOrderEntity::getCreatorId, WorkOrderEntity::getStatus, WorkOrderEntity::getIsOvertime,
                WorkOrderEntity::getCreateTime);
        if (enterpriseId != null) {
            wrapper.eq(WorkOrderEntity::getEnterpriseId, enterpriseId);
        }
        if (assigneeId != null) {
            wrapper.eq(WorkOrderEntity::getAssigneeId, assigneeId);
        }
        if (creatorId != null) {
            wrapper.eq(WorkOrderEntity::getCreatorId, creatorId);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(WorkOrderEntity::getStatus, status);
        }
        wrapper.orderByDesc(WorkOrderEntity::getCreateTime, WorkOrderEntity::getId);
        Page<WorkOrderEntity> result = workOrderMapper.selectPage(page, wrapper);

        Page<WorkOrderVO> voPage = new Page<>();
        voPage.setCurrent(result.getCurrent());
        voPage.setSize(result.getSize());
        voPage.setTotal(result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(this::toVO).collect(Collectors.toList()));
        return voPage;
    }

    @Override
    public Integer pendingCount() {
        LambdaQueryWrapper<WorkOrderEntity> query = visibleOrders();
        // “未流转”按当前身份下一步待办统计，不把处理中或已关闭工单算作新待办。
        query.select(WorkOrderEntity::getId).in(WorkOrderEntity::getStatus, "store_manager".equals(SessionRoleUtils.getCurrentRole())
                ? Arrays.asList("assigned", "rejected") : Arrays.asList("pending_assign", "audit"));
        return workOrderMapper.selectCount(query);
    }

    private LambdaQueryWrapper<WorkOrderEntity> visibleOrders() {
        Long enterpriseId = accessService.requireRole(false, false);
        LambdaQueryWrapper<WorkOrderEntity> query = new LambdaQueryWrapper<WorkOrderEntity>()
                .eq(WorkOrderEntity::getEnterpriseId, enterpriseId);
        String role = SessionRoleUtils.getCurrentRole();
        Long userId = SessionUserUtils.getUser().getId();
        if ("store_manager".equals(role)) {
            query.eq(WorkOrderEntity::getStoreId, SessionRoleUtils.getCurrentStoreId())
                    .eq(WorkOrderEntity::getAssigneeId, userId);
        } else if ("inspector".equals(role)) {
            query.eq(WorkOrderEntity::getCreatorId, userId);
        }
        return query;
    }

    @Override
    public WorkOrderDetailVO detail(Long id) {
        if (id == null) throw new ServiceException("工单ID不能为空");
        Long enterpriseId = accessService.requireRole(false, false);
        WorkOrderEntity order = workOrderMapper.selectById(id);
        if (order == null) throw new ServiceException("工单不存在");
        String role = SessionRoleUtils.getCurrentRole();
        Long userId = SessionUserUtils.getUser().getId();
        if (!Objects.equals(order.getEnterpriseId(), enterpriseId)
                || ("inspector".equals(role) && !Objects.equals(order.getCreatorId(), userId))
                || ("store_manager".equals(role) && (!Objects.equals(order.getAssigneeId(), userId)
                || !Objects.equals(order.getStoreId(), SessionRoleUtils.getCurrentStoreId())))) {
            throw new ServiceException("无权访问该工单");
        }
        WorkOrderDetailVO vo = new WorkOrderDetailVO();
        copyProperties(order, vo);
        // 加载关联名称
        StoreEntity store = storeMapper.selectById(order.getStoreId());
        if (store != null) vo.setStoreName(store.getName());
        UserEntity assignee = userMapper.selectById(order.getAssigneeId());
        if (assignee != null) vo.setAssigneeName(assignee.getRealName());
        UserEntity creator = userMapper.selectById(order.getCreatorId());
        if (creator != null) vo.setCreatorName(creator.getRealName());
        // 加载操作日志
        List<WorkOrderOperationLogEntity> logs = operationLogMapper.selectList(
                new LambdaQueryWrapper<WorkOrderOperationLogEntity>()
                        .select(WorkOrderOperationLogEntity::getAction, WorkOrderOperationLogEntity::getOperatorId,
                                WorkOrderOperationLogEntity::getOldAssigneeId, WorkOrderOperationLogEntity::getNewAssigneeId,
                                WorkOrderOperationLogEntity::getRemark, WorkOrderOperationLogEntity::getCreateTime)
                        .eq(WorkOrderOperationLogEntity::getWorkOrderId, id)
                        .orderByDesc(WorkOrderOperationLogEntity::getCreateTime, WorkOrderOperationLogEntity::getId));
        vo.setBannerMessage(detailBanner(order, role, logs));
        vo.setOperationLogs(logs.stream().map(log -> {
            WorkOrderOperationLogVO logVO = new WorkOrderOperationLogVO();
            logVO.setAction(log.getAction());
            logVO.setOperatorId(log.getOperatorId());
            logVO.setOldAssigneeId(log.getOldAssigneeId());
            logVO.setNewAssigneeId(log.getNewAssigneeId());
            logVO.setRemark(log.getRemark());
            logVO.setCreateTime(log.getCreateTime());
            UserEntity op = userMapper.selectById(log.getOperatorId());
            if (op != null) logVO.setOperatorName(op.getRealName());
            return logVO;
        }).collect(Collectors.toList()));
        return vo;
    }

    private String detailBanner(WorkOrderEntity order, String role, List<WorkOrderOperationLogEntity> logs) {
        String status = order.getStatus();
        if (status == null) return null;
        if ("store_manager".equals(role)) {
            // 状态优先于旧日志，仅最新操作仍为改派且接收人为当前责任人时展示改派提示。
            boolean reassigned = !logs.isEmpty() && "reassign".equals(logs.get(0).getAction())
                    && Objects.equals(logs.get(0).getNewAssigneeId(), order.getAssigneeId());
            switch (status) {
                case "assigned": return reassigned ? "该工单已改派给你，请及时开始处理" : "你有新指派的工单，请及时开始处理";
                case "processing": return reassigned ? "该工单已改派给你，请继续整改并提交验收" : "请完成整改并提交验收";
                case "audit": return "整改已提交，等待验收";
                case "rejected": return "整改未通过验收，请查看退回原因并重新处理";
                case "closed": return "工单已验收通过，流程已结束";
                default: return null;
            }
        }
        switch (status) {
            case "pending_assign": return "该工单尚未指派，请选择责任人";
            case "assigned": return "工单已指派，等待责任人开始处理";
            case "processing": return "责任人正在整改，请关注处理进度";
            case "audit": return "整改已提交，请及时验收";
            case "rejected": return "工单已退回，等待责任人重新整改";
            case "closed": return "工单已验收通过，流程已结束";
            default: return null;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO save(WorkOrderSaveDTO dto, UserInfo user) {
        StoreEntity store = storeMapper.selectById(dto.getStoreId());
        if (store == null) throw new ServiceException("门店不存在");

        InspectionRecordEntity sourceRecord = validatePhotoRecord(dto.getInspectionRecordId(), dto.getInspectionRecordItemId(), store);

        WorkOrderEntity entity = new WorkOrderEntity();
        entity.setOrderNo(generateOrderNo());
        entity.setStoreId(dto.getStoreId());
        entity.setEnterpriseId(store.getEnterpriseId());
        entity.setCategory(dto.getCategory());
        entity.setSeverity(dto.getSeverity());
        entity.setDescription(dto.getDescription());
        entity.setRequirement(dto.getRequirement());
        entity.setAssigneeId(dto.getAssigneeId());
        entity.setCreatorId(user.getId());
        // 有责任人直接 assigned，无责任人则 pending_assign 待指派
        boolean hasAssignee = dto.getAssigneeId() != null;
        entity.setStatus(hasAssignee ? "assigned" : "pending_assign");
        entity.setInspectionRecordId(dto.getInspectionRecordId());
        entity.setInspectionRecordItemId(dto.getInspectionRecordItemId());
        if (dto.getPhotoUrls() != null && !dto.getPhotoUrls().isEmpty()) {
            entity.setPhotoUrls(String.join(",", dto.getPhotoUrls()));
        }
        if (dto.getDeadline() != null) {
            entity.setDeadline(LocalDateTime.parse(dto.getDeadline(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        workOrderMapper.insert(entity);

        // 写入图片中心（问题照片）
        if (dto.getPhotoUrls() != null && !dto.getPhotoUrls().isEmpty()) {
            for (String url : dto.getPhotoUrls()) {
                InspectionPhotoEntity photo = new InspectionPhotoEntity();
                photo.setRecordId(dto.getInspectionRecordId());
                photo.setRecordItemId(dto.getInspectionRecordItemId());
                photo.setWorkOrderId(entity.getId());
                photo.setPhotoUrl(url);
                photo.setPhotoType("problem");
                copyCameraSource(photo, sourceRecord);
                inspectionPhotoMapper.insert(photo);
            }
        }

        // 记录操作日志
        addLog(entity.getId(), "create", user.getId(), "创建工单");
        if (hasAssignee) {
            addLog(entity.getId(), "assign", user.getId(), "指派责任人");
        }

        // 更新巡店点检项结果关联
        if (dto.getInspectionRecordItemId() != null) {
            InspectionRecordItemEntity recordItem = new InspectionRecordItemEntity();
            recordItem.setId(dto.getInspectionRecordItemId());
            recordItem.setWorkOrderId(entity.getId());
            inspectionRecordItemMapper.updateById(recordItem);
        }

        return toVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<WorkOrderVO> batchSave(List<WorkOrderSaveDTO> dtos, UserInfo user) {
        return dtos.stream()
                .map(dto -> save(dto, user))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assign(Long id, Long assigneeId, UserInfo user) {
        WorkOrderEntity order = getAndValidate(id, "pending_assign");
        validateManager(order, user);
        validateAssignee(order, assigneeId);
        order.setStatus("assigned");
        order.setAssigneeId(assigneeId);
        workOrderMapper.updateById(order);
        addLog(id, "assign", user.getId(), "指派责任人");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reassign(Long id, Long assigneeId, UserInfo user) {
        WorkOrderEntity order = getAndValidate(id, "assigned", "processing");
        validateManager(order, user);
        validateAssignee(order, assigneeId);
        if (Objects.equals(order.getAssigneeId(), assigneeId)) return;
        // C05: 锁内验权与修改，和开始/提交共用工单行锁，避免旧责任人竞争写入。
        Long previous = order.getAssigneeId();
        order.setAssigneeId(assigneeId);
        if (workOrderMapper.updateById(order) != 1) throw new ServiceException("工单改派失败，请重试");
        WorkOrderOperationLogEntity log = new WorkOrderOperationLogEntity();
        log.setWorkOrderId(id);
        log.setAction("reassign");
        log.setOperatorId(user.getId());
        log.setOldAssigneeId(previous);
        log.setNewAssigneeId(assigneeId);
        log.setRemark("改派责任人");
        log.setCreateTime(LocalDateTime.now());
        if (operationLogMapper.insert(log) != 1) throw new ServiceException("工单日志保存失败");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void start(Long id, UserInfo user) {
        WorkOrderEntity order = getAndValidate(id, "assigned", "rejected");
        validateEmployee(order, user);
        order.setStatus("processing");
        workOrderMapper.updateById(order);
        addLog(id, "start", user.getId(), "开始处理");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(WorkOrderSubmitDTO dto, UserInfo user) {
        WorkOrderEntity order = getAndValidate(dto.getId(), "processing");
        validateEmployee(order, user);
        InspectionRecordEntity sourceRecord = order.getInspectionRecordId() == null ? null
                : inspectionRecordMapper.selectById(order.getInspectionRecordId());
        if (sourceRecord != null && (!java.util.Objects.equals(sourceRecord.getEnterpriseId(), order.getEnterpriseId())
                || !java.util.Objects.equals(sourceRecord.getStoreId(), order.getStoreId()))) {
            throw new ServiceException("工单关联巡店记录不匹配");
        }
        order.setStatus("audit");
        order.setRectificationPhotoUrls(dto.getRectificationPhotoUrls());
        order.setRectificationRemark(dto.getRectificationRemark());
        workOrderMapper.updateById(order);

        // 写入图片中心（整改照片）
        if (dto.getRectificationPhotoUrls() != null && !dto.getRectificationPhotoUrls().isEmpty()) {
            for (String url : dto.getRectificationPhotoUrls().split(",")) {
                InspectionPhotoEntity photo = new InspectionPhotoEntity();
                photo.setWorkOrderId(dto.getId());
                photo.setRecordId(order.getInspectionRecordId());
                photo.setRecordItemId(order.getInspectionRecordItemId());
                photo.setPhotoUrl(url);
                photo.setPhotoType("rectification");
                copyCameraSource(photo, sourceRecord);
                inspectionPhotoMapper.insert(photo);
            }
        }

        addLog(dto.getId(), "submit", user.getId(), "提交整改");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long id, UserInfo user) {
        WorkOrderEntity order = getAndValidate(id, "audit");
        order.setStatus("closed");
        workOrderMapper.updateById(order);
        addLog(id, "approve", user.getId(), "验收通过");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(WorkOrderAuditDTO dto, UserInfo user) {
        WorkOrderEntity order = getAndValidate(dto.getId(), "audit");
        order.setStatus("rejected");
        order.setRejectReason(dto.getRejectReason());
        workOrderMapper.updateById(order);
        addLog(dto.getId(), "reject", user.getId(), "验收退回: " + dto.getRejectReason());
    }

    private WorkOrderEntity getAndValidate(Long id, String... expectedStatuses) {
        if (id == null) throw new ServiceException("工单ID不能为空");
        WorkOrderEntity order = workOrderMapper.selectForUpdate(id);
        if (order == null) throw new ServiceException("工单不存在");
        for (String expected : expectedStatuses) {
            if (expected.equals(order.getStatus())) return order;
        }
        throw new ServiceException("工单状态不正确，当前状态: " + order.getStatus());
    }

    private void addLog(Long workOrderId, String action, Long operatorId, String remark) {
        WorkOrderOperationLogEntity log = new WorkOrderOperationLogEntity();
        log.setWorkOrderId(workOrderId);
        log.setAction(action);
        log.setOperatorId(operatorId);
        log.setRemark(remark);
        operationLogMapper.insert(log);
    }

    private void validateManager(WorkOrderEntity order, UserInfo user) {
        String role = SessionRoleUtils.getCurrentRole();
        if (!Objects.equals(order.getEnterpriseId(), SessionRoleUtils.getCurrentEnterpriseId())
                || !("admin".equals(role) || ("inspector".equals(role) && Objects.equals(order.getCreatorId(), user.getId())))
                || !hasRole(user.getId(), order.getEnterpriseId(), role, null)) {
            throw new ServiceException("无权指派该工单");
        }
        validateStore(order);
    }

    private void validateAssignee(WorkOrderEntity order, Long assigneeId) {
        UserEntity target = assigneeId == null ? null : userMapper.selectById(assigneeId);
        if (target == null || target.isDeleteStatus()
                || !hasRole(assigneeId, order.getEnterpriseId(), "store_manager", order.getStoreId())) {
            throw new ServiceException("请选择本店有效员工");
        }
    }

    private void validateEmployee(WorkOrderEntity order, UserInfo user) {
        if (!"store_manager".equals(SessionRoleUtils.getCurrentRole())
                || !Objects.equals(order.getEnterpriseId(), SessionRoleUtils.getCurrentEnterpriseId())
                || !Objects.equals(order.getStoreId(), SessionRoleUtils.getCurrentStoreId())
                || !Objects.equals(order.getAssigneeId(), user.getId())) {
            throw new ServiceException("仅当前责任人可处理本店工单");
        }
        validateStore(order);
        validateAssignee(order, user.getId());
    }

    private void validateStore(WorkOrderEntity order) {
        StoreEntity store = storeMapper.selectById(order.getStoreId());
        if (store == null || !Objects.equals(store.getEnterpriseId(), order.getEnterpriseId())) {
            throw new ServiceException("工单门店已失效");
        }
    }

    private boolean hasRole(Long userId, Long enterpriseId, String role, Long storeId) {
        LambdaQueryWrapper<UserInspectionRoleEntity> query = new LambdaQueryWrapper<UserInspectionRoleEntity>()
                .eq(UserInspectionRoleEntity::getUserId, userId)
                .eq(UserInspectionRoleEntity::getEnterpriseId, enterpriseId)
                .eq(UserInspectionRoleEntity::getInspectionRole, role);
        if (storeId != null) query.eq(UserInspectionRoleEntity::getStoreId, storeId);
        return userInspectionRoleMapper.selectCount(query) > 0;
    }

    private String generateOrderNo() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        return "WO" + LocalDateTime.now().format(fmt) + String.format("%04d", (int) (Math.random() * 10000));
    }

    private WorkOrderVO toVO(WorkOrderEntity entity) {
        WorkOrderVO vo = new WorkOrderVO();
        copyProperties(entity, vo);
        StoreEntity store = storeMapper.selectById(entity.getStoreId());
        if (store != null) vo.setStoreName(store.getName());
        UserEntity assignee = userMapper.selectById(entity.getAssigneeId());
        if (assignee != null) vo.setAssigneeName(assignee.getRealName());
        UserEntity creator = userMapper.selectById(entity.getCreatorId());
        if (creator != null) vo.setCreatorName(creator.getRealName());
        return vo;
    }

    private InspectionRecordEntity validatePhotoRecord(Long recordId, Long itemId, StoreEntity store) {
        if (recordId == null) {
            if (itemId != null) throw new ServiceException("点检明细必须关联巡店记录");
            return null;
        }
        InspectionRecordEntity record = inspectionRecordMapper.selectById(recordId);
        if (record == null || !java.util.Objects.equals(record.getStoreId(), store.getId())
                || !java.util.Objects.equals(record.getEnterpriseId(), store.getEnterpriseId())
                || !java.util.Objects.equals(record.getEnterpriseId(), com.unicom.video_server.utils.SessionRoleUtils.getCurrentEnterpriseId())
                || ("inspector".equals(com.unicom.video_server.utils.SessionRoleUtils.getCurrentRole())
                && !java.util.Objects.equals(record.getInspectorId(), com.unicom.role_right_shiro.utils.SessionUserUtils.getUser().getId()))) {
            throw new ServiceException("无权关联该巡店记录");
        }
        if (itemId != null) {
            InspectionRecordItemEntity item = inspectionRecordItemMapper.selectById(itemId);
            if (item == null || !java.util.Objects.equals(item.getRecordId(), recordId)) {
                throw new ServiceException("点检明细不属于该巡店记录");
            }
        }
        return record;
    }

    private void copyCameraSource(InspectionPhotoEntity photo, InspectionRecordEntity record) {
        if (record != null) {
            photo.setEquipmentId(record.getEquipmentId());
            photo.setEquipmentName(record.getEquipmentName());
        }
    }

    private void copyProperties(WorkOrderEntity src, WorkOrderVO dest) {
        dest.setId(src.getId());
        dest.setOrderNo(src.getOrderNo());
        dest.setStoreId(src.getStoreId());
        dest.setCategory(src.getCategory());
        dest.setSeverity(src.getSeverity());
        dest.setDescription(src.getDescription());
        dest.setRequirement(src.getRequirement());
        // 已关闭/已退回的工单不返回时限，避免倒计时继续走
        dest.setDeadline(("closed".equals(src.getStatus()) || "rejected".equals(src.getStatus())) ? null : src.getDeadline());
        dest.setAssigneeId(src.getAssigneeId());
        dest.setCreatorId(src.getCreatorId());
        dest.setStatus(src.getStatus());
        dest.setIsOvertime(src.getIsOvertime());
        dest.setCreateTime(src.getCreateTime());
    }

    private void copyProperties(WorkOrderEntity src, WorkOrderDetailVO dest) {
        dest.setId(src.getId());
        dest.setOrderNo(src.getOrderNo());
        dest.setStoreId(src.getStoreId());
        dest.setCategory(src.getCategory());
        dest.setSeverity(src.getSeverity());
        dest.setDescription(src.getDescription());
        dest.setRequirement(src.getRequirement());
        // 已关闭/已退回的工单不返回时限，避免倒计时继续走
        dest.setDeadline(("closed".equals(src.getStatus()) || "rejected".equals(src.getStatus())) ? null : src.getDeadline());
        dest.setAssigneeId(src.getAssigneeId());
        dest.setCreatorId(src.getCreatorId());
        dest.setStatus(src.getStatus());
        dest.setInspectionRecordId(src.getInspectionRecordId());
        // 问题图片：数据库按逗号拼接存储，拆分为 List 返回前端
        String photoUrls = src.getPhotoUrls();
        dest.setPhotoUrls((photoUrls == null || photoUrls.isEmpty())
                ? Collections.emptyList()
                : Arrays.asList(photoUrls.split(",")));
        // 整改图片：同上
        String rectificationPhotoUrls = src.getRectificationPhotoUrls();
        dest.setRectificationPhotoUrls((rectificationPhotoUrls == null || rectificationPhotoUrls.isEmpty())
                ? Collections.emptyList()
                : Arrays.asList(rectificationPhotoUrls.split(",")));
        dest.setRectificationRemark(src.getRectificationRemark());
        dest.setRejectReason(src.getRejectReason());
        dest.setIsOvertime(src.getIsOvertime());
        dest.setCreateTime(src.getCreateTime());
    }
}
