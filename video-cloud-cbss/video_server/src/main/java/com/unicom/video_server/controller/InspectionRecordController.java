package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.InspectionRecordSubmitDTO;
import com.unicom.video_server.dto.StoreMonthlyPageDTO;
import com.unicom.video_server.service.InspectionMonthlyService;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.vo.*;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.BeanUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Api(tags = "巡店记录")
@RestController
@RequestMapping("/inspectionRecord")
public class InspectionRecordController {

    @Resource
    private InspectionRecordMapper recordMapper;

    @Resource
    private InspectionRecordItemMapper recordItemMapper;

    @Resource
    private StoreMapper storeMapper;

    @Resource
    private InspectionItemMapper itemMapper;

    @Resource
    private InspectionCategoryMapper categoryMapper;

    @Resource
    private com.unicom.role_right_shiro.mapper.UserMapper userMapper;

    @Resource
    private WorkOrderMapper workOrderMapper;

    @Resource
    private com.unicom.video_server.service.InspectionAccessService inspectionAccessService;

    @Resource
    private InspectionMonthlyService monthlyService;

    @GetMapping("/pageStoreMonthly")
    @Operation(summary = "门店月评分")
    public ResponseResult<IPage<StoreMonthlyVO>> pageStoreMonthly(
            @Valid StoreMonthlyPageDTO dto, BindingResult validation) {
        if (validation.hasErrors()) throw new ServiceException(validation.getAllErrors().get(0).getDefaultMessage());
        return ResponseResult.success(monthlyService.page(dto));
    }

    @GetMapping("/page")
    @Operation(summary = "巡店记录列表")
    public ResponseResult<Page<InspectionRecordVO>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                                          @RequestParam(defaultValue = "10") Integer pageSize,
                                                          @RequestParam(required = false) String type,
                                                          @RequestParam(required = false) Long storeId,
                                                          @RequestParam(required = false) Long equipmentId,
                                                          @RequestParam(required = false) String dateRange) {
        if (pageNum == null || pageNum < 1 || pageSize == null || pageSize < 1 || pageSize > 100) {
            throw new ServiceException("页码必须大于0，每页条数须为1至100");
        }
        Long enterpriseId = inspectionAccessService.requireRole(false, false);
        String role = SessionRoleUtils.getCurrentRole();
        Long currentUserId = SessionUserUtils.getUser().getId();
        Page<InspectionRecordEntity> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<InspectionRecordEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(InspectionRecordEntity::getEnterpriseId, enterpriseId);
        // 角色权限过滤：巡检员和门店员工只能看与自身关联工单的巡店记录
        if ("inspector".equals(role)) {
            wrapper.eq(InspectionRecordEntity::getInspectorId, currentUserId);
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
                wrapper.in(InspectionRecordEntity::getId, Collections.singletonList(-1L));
            } else {
                wrapper.in(InspectionRecordEntity::getId, workOrderRecordIds);
            }
        }
        // admin 看所有，不做额外过滤
        if (type != null) wrapper.eq(InspectionRecordEntity::getType, type);
        if (storeId != null) wrapper.eq(InspectionRecordEntity::getStoreId, storeId);
        if (equipmentId != null) {
            if (type != null && !"remote".equals(type)) throw new ServiceException("摄像头历史仅支持远程巡店");
            wrapper.eq(InspectionRecordEntity::getEquipmentId, equipmentId).eq(InspectionRecordEntity::getType, "remote");
        }
        if (dateRange != null) {
            LocalDateTime start = resolveDateStart(dateRange);
            if (start != null) {
                wrapper.ge(InspectionRecordEntity::getCreateTime, start);
            }
        }
        wrapper.orderByDesc(InspectionRecordEntity::getCreateTime);
        Page<InspectionRecordEntity> result = recordMapper.selectPage(page, wrapper);
        // ... existing voPage code
        Page<InspectionRecordVO> voPage = new Page<>();
        voPage.setCurrent(result.getCurrent());
        voPage.setSize(result.getSize());
        voPage.setTotal(result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(this::toVO).collect(Collectors.toList()));
        return ResponseResult.success(voPage);
    }

    /**
     * 日期范围参数解析：today / week / month
     */
    private LocalDateTime resolveDateStart(String dateRange) {
        LocalDate now = LocalDate.now();
        switch (dateRange) {
            case "today":
                return now.atStartOfDay();
            case "week":
                // 本周一 00:00:00
                return now.with(DayOfWeek.MONDAY).atStartOfDay();
            case "month":
                // 本月1日 00:00:00
                return now.withDayOfMonth(1).atStartOfDay();
            default:
                return null;
        }
    }

    @GetMapping("/detail")
    @Operation(summary = "巡店记录详情")
    public ResponseResult<InspectionRecordDetailVO> detail(@RequestParam Long id) {
        InspectionRecordEntity record = recordMapper.selectById(id);
        if (record == null) throw new ServiceException("巡店记录不存在");
        // 权限校验：巡检员和门店员工只能看与自身关联工单的巡店记录
        checkRecordPermission(record);
        InspectionRecordDetailVO vo = new InspectionRecordDetailVO();
        BeanUtils.copyProperties(record, vo);
        StoreEntity store = storeMapper.selectById(record.getStoreId());
        if (store != null) {
            vo.setStoreName(store.getName());
            vo.setStoreFullAddress(store.getFullAddress());
        }
        com.unicom.role_right_shiro.entity.UserEntity inspector = userMapper.selectById(record.getInspectorId());
        if (inspector != null) vo.setInspectorName(inspector.getRealName());

        List<InspectionRecordItemEntity> items = recordItemMapper.selectList(
                new LambdaQueryWrapper<InspectionRecordItemEntity>()
                        .eq(InspectionRecordItemEntity::getRecordId, id));

        vo.setItems(items.stream().map(item -> {
            InspectionRecordItemVO itemVO = new InspectionRecordItemVO();
            BeanUtils.copyProperties(item, itemVO);
            // photoUrls 数据库存逗号分隔字符串，需转为 List
            if (item.getPhotoUrls() != null && !item.getPhotoUrls().isEmpty()) {
                itemVO.setPhotoUrls(java.util.Arrays.asList(item.getPhotoUrls().split(",")));
            }
            InspectionItemEntity inspItem = itemMapper.selectById(item.getItemId());
            if (inspItem != null) {
                InspectionCategoryEntity cat = categoryMapper.selectById(inspItem.getCategoryId());
                if (cat != null) itemVO.setCategoryName(cat.getName());
            }
            WorkOrderEntity wo = null;
            if (item.getWorkOrderId() != null) {
                wo = workOrderMapper.selectById(item.getWorkOrderId());
            }
            if (wo != null) {
                itemVO.setWorkOrderStatus(wo.getStatus());
                itemVO.setWorkOrderNo(wo.getOrderNo());
            }
            return itemVO;
        }).collect(Collectors.toList()));

        // 按分类汇总得分
        Map<Long, InspectionCategoryScoreVO> scoreMap = new LinkedHashMap<>();
        for (InspectionRecordItemEntity item : items) {
            InspectionItemEntity inspItem = itemMapper.selectById(item.getItemId());
            if (inspItem == null || inspItem.getCategoryId() == null) continue;
            InspectionCategoryEntity cat = categoryMapper.selectById(inspItem.getCategoryId());
            if (cat == null) continue;
            InspectionCategoryScoreVO scoreVO = scoreMap.computeIfAbsent(cat.getId(), k -> {
                InspectionCategoryScoreVO s = new InspectionCategoryScoreVO();
                s.setCategoryId(cat.getId());
                s.setCategoryName(cat.getName());
                s.setScore(0);
                s.setTotalScore(0);
                s.setItemCount(0);
                return s;
            });
            scoreVO.setScore(scoreVO.getScore() + (item.getActualScore() != null ? item.getActualScore() : 0));
            scoreVO.setTotalScore(scoreVO.getTotalScore() + ("not_applicable".equals(item.getStatus()) ? 0
                    : item.getItemScore() != null ? item.getItemScore() : 0));
            scoreVO.setItemCount(scoreVO.getItemCount() + 1);
        }
        vo.setCategoryScores(new ArrayList<>(scoreMap.values()));

        return ResponseResult.success(vo);
    }

    @GetMapping("/homeStats")
    @Operation(summary = "巡店首页统计")
    public ResponseResult<InspectionHomeStatsVO> homeStats() {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        String role = SessionRoleUtils.getCurrentRole();
        Long currentUserId = SessionUserUtils.getUser().getId();
        String today = LocalDateTime.now().toLocalDate().toString();

        LambdaQueryWrapper<InspectionRecordEntity> todayWrapper = new LambdaQueryWrapper<>();
        todayWrapper.eq(InspectionRecordEntity::getEnterpriseId, enterpriseId)
                .ge(InspectionRecordEntity::getCreateTime, today);
        applyRoleFilter(todayWrapper, role, currentUserId);

        List<InspectionRecordEntity> todayRecords = recordMapper.selectList(todayWrapper);
        InspectionHomeStatsVO vo = new InspectionHomeStatsVO();
        vo.setTodayCount((int) todayRecords.stream()
                .map(r -> r.getSessionId() == null ? r.getId() : r.getSessionId()).distinct().count());
        vo.setTodayAvgScore(todayRecords.isEmpty() ? 0 :
                todayRecords.stream().mapToInt(InspectionRecordEntity::getScore).sum() / todayRecords.size());
        vo.setTodayProblemCount(todayRecords.stream().mapToInt(InspectionRecordEntity::getUnqualifiedCount).sum());

        LambdaQueryWrapper<InspectionRecordEntity> recentWrapper = new LambdaQueryWrapper<>();
        recentWrapper.eq(InspectionRecordEntity::getEnterpriseId, enterpriseId)
                .orderByDesc(InspectionRecordEntity::getCreateTime)
                .last("LIMIT 5");
        applyRoleFilter(recentWrapper, role, currentUserId);

        List<InspectionRecordEntity> recent = recordMapper.selectList(recentWrapper);
        vo.setRecentRecords(recent.stream().map(this::toVO).collect(Collectors.toList()));
        return ResponseResult.success(vo);
    }

    private InspectionRecordVO toVO(InspectionRecordEntity entity) {
        InspectionRecordVO vo = new InspectionRecordVO();
        BeanUtils.copyProperties(entity, vo);
        StoreEntity store = storeMapper.selectById(entity.getStoreId());
        if (store != null) vo.setStoreName(store.getName());
        com.unicom.role_right_shiro.entity.UserEntity inspector = userMapper.selectById(entity.getInspectorId());
        if (inspector != null) vo.setInspectorName(inspector.getRealName());
        return vo;
    }

    /**
     * 对巡店记录查询添加角色权限过滤
     */
    private void applyRoleFilter(LambdaQueryWrapper<InspectionRecordEntity> wrapper, String role, Long currentUserId) {
        if ("inspector".equals(role)) {
            wrapper.eq(InspectionRecordEntity::getInspectorId, currentUserId);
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
                wrapper.in(InspectionRecordEntity::getId, Collections.singletonList(-1L));
            } else {
                wrapper.in(InspectionRecordEntity::getId, workOrderRecordIds);
            }
        }
        // admin 不做额外过滤
    }

    /**
     * 校验当前用户是否有权限查看该巡店记录
     */
    private void checkRecordPermission(InspectionRecordEntity record) {
        Long enterpriseId = inspectionAccessService.requireRole(false, false);
        if (!Objects.equals(enterpriseId, record.getEnterpriseId())) throw new ServiceException("无权查看该巡店记录");
        String role = SessionRoleUtils.getCurrentRole();
        if ("admin".equals(role)) return;
        Long currentUserId = SessionUserUtils.getUser().getId();
        if ("inspector".equals(role)) {
            if (!currentUserId.equals(record.getInspectorId())) {
                throw new ServiceException("无权查看该巡店记录");
            }
        } else if ("store_manager".equals(role)) {
            Integer count = workOrderMapper.selectCount(
                    new LambdaQueryWrapper<WorkOrderEntity>()
                            .eq(WorkOrderEntity::getInspectionRecordId, record.getId())
                            .eq(WorkOrderEntity::getAssigneeId, currentUserId));
            if (count == null || count == 0) {
                throw new ServiceException("无权查看该巡店记录");
            }
        }
    }
}
