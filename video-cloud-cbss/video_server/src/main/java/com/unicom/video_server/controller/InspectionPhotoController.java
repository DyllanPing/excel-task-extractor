package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.entity.InspectionPhotoEntity;
import com.unicom.video_server.entity.InspectionRecordEntity;
import com.unicom.video_server.entity.StoreEntity;
import com.unicom.video_server.entity.WorkOrderEntity;
import com.unicom.video_server.mapper.InspectionPhotoMapper;
import com.unicom.video_server.mapper.InspectionRecordMapper;
import com.unicom.video_server.mapper.StoreMapper;
import com.unicom.video_server.mapper.WorkOrderMapper;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.vo.InspectionPhotoVO;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@Api(tags = "巡店照片")
@RestController
@RequestMapping("/inspectionPhoto")
public class InspectionPhotoController {

    @Resource
    private InspectionPhotoMapper photoMapper;

    @Resource
    private InspectionRecordMapper recordMapper;

    @Resource
    private WorkOrderMapper workOrderMapper;

    @Resource
    private StoreMapper storeMapper;

    @Resource
    private com.unicom.video_server.service.InspectionAccessService inspectionAccessService;

    @GetMapping("/page")
    @Operation(summary = "图片列表")
    public ResponseResult<Page<InspectionPhotoVO>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                                         @RequestParam(defaultValue = "20") Integer pageSize,
                                                         @RequestParam(required = false) String photoType,
                                                         @RequestParam(required = false) Long recordId) {
        Long enterpriseId = inspectionAccessService.requireRole(false, false);
        String role = SessionRoleUtils.getCurrentRole();
        Long currentUserId = SessionUserUtils.getUser().getId();
        // 先查当前企业下的巡店记录ID，再按角色过滤
        LambdaQueryWrapper<InspectionRecordEntity> recordWrapper = new LambdaQueryWrapper<>();
        recordWrapper.select(InspectionRecordEntity::getId)
                .eq(InspectionRecordEntity::getEnterpriseId, enterpriseId);
        // 角色权限过滤
        if ("inspector".equals(role)) {
            recordWrapper.eq(InspectionRecordEntity::getInspectorId, currentUserId);
        } else if ("store_manager".equals(role)) {
            List<Long> workOrderRecordIds = workOrderMapper.selectList(
                    new LambdaQueryWrapper<WorkOrderEntity>()
                            .select(WorkOrderEntity::getInspectionRecordId)
                            .eq(WorkOrderEntity::getAssigneeId, currentUserId))
                    .stream().filter(Objects::nonNull)
                    .map(WorkOrderEntity::getInspectionRecordId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            if (workOrderRecordIds.isEmpty()) {
                recordWrapper.in(InspectionRecordEntity::getId, Collections.singletonList(-1L));
            } else {
                recordWrapper.in(InspectionRecordEntity::getId, workOrderRecordIds);
            }
        }
        List<Long> recordIds = recordMapper.selectList(recordWrapper)
                .stream().filter(Objects::nonNull).map(InspectionRecordEntity::getId).collect(Collectors.toList());

        // 查询手动创建工单（无巡店记录）的问题照片：按 work_order_id 查询
        LambdaQueryWrapper<WorkOrderEntity> workOrderWrapper = new LambdaQueryWrapper<>();
        workOrderWrapper.select(WorkOrderEntity::getId)
                .eq(WorkOrderEntity::getEnterpriseId, enterpriseId);
        if ("inspector".equals(role)) {
            workOrderWrapper.eq(WorkOrderEntity::getCreatorId, currentUserId);
        } else if ("store_manager".equals(role)) {
            workOrderWrapper.eq(WorkOrderEntity::getAssigneeId, currentUserId);
        }
        List<Long> workOrderIds = workOrderMapper.selectList(workOrderWrapper)
                .stream().filter(Objects::nonNull).map(WorkOrderEntity::getId).collect(Collectors.toList());

        Page<InspectionPhotoEntity> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<InspectionPhotoEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> {
            // 条件1：有巡店记录关联的照片
            w.in(InspectionPhotoEntity::getRecordId, recordIds.isEmpty() ? Collections.singletonList(-1L) : recordIds);
            if (!workOrderIds.isEmpty()) {
                // 条件2：手动创建工单的照片（record_id 为 null）
                w.or().in(InspectionPhotoEntity::getWorkOrderId, workOrderIds)
                        .isNull(InspectionPhotoEntity::getRecordId);
            }
        });
        if (photoType != null) wrapper.eq(InspectionPhotoEntity::getPhotoType, photoType);
        if (recordId != null) wrapper.eq(InspectionPhotoEntity::getRecordId, recordId);
        wrapper.orderByDesc(InspectionPhotoEntity::getCreateTime);
        Page<InspectionPhotoEntity> result = photoMapper.selectPage(page, wrapper);

        // 批量加载门店信息
        List<Long> photoRecordIds = result.getRecords().stream()
                .map(InspectionPhotoEntity::getRecordId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, Long> recordStoreMap = new HashMap<>();
        Map<Long, String> storeNameMap = new HashMap<>();
        if (!photoRecordIds.isEmpty()) {
            List<InspectionRecordEntity> records = recordMapper.selectBatchIds(photoRecordIds);
            for (InspectionRecordEntity rec : records) {
                recordStoreMap.put(rec.getId(), rec.getStoreId());
            }
            List<Long> storeIds = records.stream().map(InspectionRecordEntity::getStoreId)
                    .filter(Objects::nonNull).distinct().collect(Collectors.toList());
            if (!storeIds.isEmpty()) {
                List<StoreEntity> stores = storeMapper.selectBatchIds(storeIds);
                for (StoreEntity store : stores) {
                    storeNameMap.put(store.getId(), store.getName());
                }
            }
        }
        // 手动创建工单的照片（无 recordId），通过 work_order_id 加载门店信息
        Map<Long, Long> workOrderStoreMap = new HashMap<>();
        Set<Long> nullRecordPhotoWoIds = result.getRecords().stream()
                .filter(e -> e.getRecordId() == null && e.getWorkOrderId() != null)
                .map(InspectionPhotoEntity::getWorkOrderId)
                .collect(Collectors.toSet());
        if (!nullRecordPhotoWoIds.isEmpty()) {
            List<WorkOrderEntity> workOrders = workOrderMapper.selectBatchIds(nullRecordPhotoWoIds);
            for (WorkOrderEntity wo : workOrders) {
                workOrderStoreMap.put(wo.getId(), wo.getStoreId());
                if (wo.getStoreId() != null && !storeNameMap.containsKey(wo.getStoreId())) {
                    StoreEntity store = storeMapper.selectById(wo.getStoreId());
                    if (store != null) storeNameMap.put(store.getId(), store.getName());
                }
            }
        }

        Page<InspectionPhotoVO> voPage = new Page<>();
        voPage.setCurrent(result.getCurrent());
        voPage.setSize(result.getSize());
        voPage.setTotal(result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(e -> {
            InspectionPhotoVO vo = new InspectionPhotoVO();
            BeanUtils.copyProperties(e, vo);
            Long sid = recordStoreMap.get(e.getRecordId());
            if (sid == null && e.getWorkOrderId() != null) {
                sid = workOrderStoreMap.get(e.getWorkOrderId());
            }
            vo.setStoreId(sid);
            vo.setStoreName(sid != null ? storeNameMap.get(sid) : null);
            vo.setSource(e.getRecordItemId() != null ? "item" : "record");
            return vo;
        }).collect(Collectors.toList()));
        return ResponseResult.success(voPage);
    }

    @GetMapping("/detail")
    @Operation(summary = "图片详情")
    public ResponseResult<InspectionPhotoVO> detail(@RequestParam Long id) {
        InspectionPhotoEntity entity = photoMapper.selectById(id);
        if (entity == null) throw new ServiceException("图片不存在");
        InspectionPhotoVO vo = new InspectionPhotoVO();
        BeanUtils.copyProperties(entity, vo);
        Long enterpriseId = inspectionAccessService.requireRole(false, false);
        String role = SessionRoleUtils.getCurrentRole();
        Long currentUserId = SessionUserUtils.getUser().getId();
        // 校验所属企业并加载门店信息
        if (entity.getRecordId() != null) {
            InspectionRecordEntity record = recordMapper.selectById(entity.getRecordId());
            if (record == null || !record.getEnterpriseId().equals(enterpriseId)) {
                throw new ServiceException("无权访问该图片");
            }
            checkPhotoPermission(record);
            vo.setStoreId(record.getStoreId());
            if (record.getStoreId() != null) {
                StoreEntity store = storeMapper.selectById(record.getStoreId());
                if (store != null) vo.setStoreName(store.getName());
            }
        } else if (entity.getWorkOrderId() != null) {
            // 手动创建工单的照片（无巡店记录关联）
            WorkOrderEntity workOrder = workOrderMapper.selectById(entity.getWorkOrderId());
            if (workOrder == null || !workOrder.getEnterpriseId().equals(enterpriseId)) {
                throw new ServiceException("无权访问该图片");
            }
            // 权限校验：巡检员只能看自己创建的工单，门店员工只能看指派给自己的工单
            if ("inspector".equals(role) && !currentUserId.equals(workOrder.getCreatorId())) {
                throw new ServiceException("无权访问该图片");
            }
            if ("store_manager".equals(role) && !currentUserId.equals(workOrder.getAssigneeId())) {
                throw new ServiceException("无权访问该图片");
            }
            vo.setStoreId(workOrder.getStoreId());
            if (workOrder.getStoreId() != null) {
                StoreEntity store = storeMapper.selectById(workOrder.getStoreId());
                if (store != null) vo.setStoreName(store.getName());
            }
        } else {
            throw new ServiceException("无权访问该图片");
        }
        vo.setSource(entity.getRecordItemId() != null ? "item" : "record");
        return ResponseResult.success(vo);
    }

    /**
     * 校验当前用户是否有权限查看该图片所属的巡店记录
     */
    private void checkPhotoPermission(InspectionRecordEntity record) {
        String role = SessionRoleUtils.getCurrentRole();
        if ("admin".equals(role)) return;
        Long currentUserId = SessionUserUtils.getUser().getId();
        if ("inspector".equals(role)) {
            if (!currentUserId.equals(record.getInspectorId())) {
                throw new ServiceException("无权访问该图片");
            }
        } else if ("store_manager".equals(role)) {
            Integer count = workOrderMapper.selectCount(
                    new LambdaQueryWrapper<WorkOrderEntity>()
                            .eq(WorkOrderEntity::getInspectionRecordId, record.getId())
                            .eq(WorkOrderEntity::getAssigneeId, currentUserId));
            if (count == null || count == 0) {
                throw new ServiceException("无权访问该图片");
            }
        }
    }
}
