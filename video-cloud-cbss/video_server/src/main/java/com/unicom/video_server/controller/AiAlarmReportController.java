package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.AlarmDailyStatQueryDTO;
import com.unicom.video_server.service.AiAlarmDailyStatService;
import com.unicom.video_server.service.AiAlarmReportService;
import com.unicom.video_server.task.AlarmDailyStatTask;
import com.unicom.video_server.vo.*;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/aiReport")
@Api(tags = "AI算法报表")
@Slf4j
public class AiAlarmReportController {

    @Resource
    private AiAlarmReportService aiAlarmReportService;

    @Resource
    private AiAlarmDailyStatService aiAlarmDailyStatService;

    @Resource
    private RegionService regionService;

    @Resource
    private AlarmDailyStatTask alarmDailyStatTask;

    // ==================== ① 报警统计卡片（不变） ====================

    @GetMapping("/statistics")
    @Operation(summary = "报警统计卡片")
    public ResponseResult<AlarmStatisticsVO> statistics() {
        UserInfo currentUser = SessionUserUtils.getUser();
        return ResponseResult.success(aiAlarmReportService.getStatistics(currentUser));
    }

    // ==================== ② 报警趋势图（改造：多系列折线） ====================

    @GetMapping("/trend")
    @Operation(summary = "报警趋势图（多系列折线）")
    public ResponseResult<AlarmTrendVO2> trend(
            @Parameter(description = "统计维度: day/week/month/year") @RequestParam(defaultValue = "month") String dimension,
            @Parameter(description = "区域ID筛选") @RequestParam(required = false) String regionId,
            @Parameter(description = "算法类型筛选") @RequestParam(required = false) Integer algorithmId) {
        UserInfo currentUser = SessionUserUtils.getUser();
        Long currentUserId = getCurrentUserIdForQuery(currentUser);
        List<String> regionIds = currentUserId == null ? resolveRegionIds(currentUser, regionId) : null;
        return ResponseResult.success(aiAlarmDailyStatService.getTrend(dimension, regionIds, algorithmId, currentUserId));
    }

    // ==================== ③ 算法类型分布 ====================

    @GetMapping("/algorithmDistribution")
    @Operation(summary = "算法类型分布（环形饼图）")
    public ResponseResult<List<AlgorithmCountVO>> algorithmDistribution(
            @Parameter(description = "统计维度: day/week/month/year") @RequestParam(defaultValue = "month") String dimension,
            @Parameter(description = "区域ID筛选") @RequestParam(required = false) String regionId) {
        UserInfo currentUser = SessionUserUtils.getUser();
        Long currentUserId = getCurrentUserIdForQuery(currentUser);
        List<String> regionIds = currentUserId == null ? resolveRegionIds(currentUser, regionId) : null;
        return ResponseResult.success(aiAlarmDailyStatService.getAlgorithmDistribution(dimension, regionIds, currentUserId));
    }

    // ==================== ④ 设备告警排行 TOP10 ====================

    @GetMapping("/equipmentRanking")
    @Operation(summary = "设备告警排行TOP10")
    public ResponseResult<List<EquipmentRankingVO>> equipmentRanking(
            @Parameter(description = "统计维度: day/week/month/year") @RequestParam(defaultValue = "month") String dimension,
            @Parameter(description = "区域ID筛选") @RequestParam(required = false) String regionId) {
        UserInfo currentUser = SessionUserUtils.getUser();
        Long currentUserId = getCurrentUserIdForQuery(currentUser);
        List<String> regionIds = currentUserId == null ? resolveRegionIds(currentUser, regionId) : null;
        return ResponseResult.success(aiAlarmDailyStatService.getEquipmentRanking(dimension, regionIds, currentUserId));
    }

    // ==================== ⑤ 每日统计列表 ====================

    @GetMapping("/dailyStatPage")
    @Operation(summary = "每日统计列表")
    public ResponseResult<IPage<AlarmDailyStatVO>> dailyStatPage(AlarmDailyStatQueryDTO dto) {
        UserInfo currentUser = SessionUserUtils.getUser();
        Long currentUserId = getCurrentUserIdForQuery(currentUser);
        List<String> regionIds = currentUserId == null ? resolveRegionIds(currentUser, dto.getRegionId()) : null;
        return ResponseResult.success(aiAlarmDailyStatService.getDailyStatPage(dto, regionIds, currentUserId));
    }

    @GetMapping("/exportDailyStat")
    @Operation(summary = "导出每日统计报表")
    public void exportDailyStat(AlarmDailyStatQueryDTO dto, HttpServletResponse response) {
        UserInfo currentUser = SessionUserUtils.getUser();
        Long currentUserId = getCurrentUserIdForQuery(currentUser);
        List<String> regionIds = currentUserId == null ? resolveRegionIds(currentUser, dto.getRegionId()) : null;
        aiAlarmDailyStatService.exportDailyStat(dto, response, regionIds, currentUserId);
    }

    // ==================== ⑨ 历史数据回填（手动触发） ====================

    @GetMapping("/backfillDailyStat")
    @Operation(summary = "回填历史日统计数据（处理所有 alarm_time < 今天 的数据）")
    public ResponseResult<String> backfillDailyStat() {
        log.info("手动触发 AI 报警日统计历史回填");
        try {
            alarmDailyStatTask.executeHistoryBackfill();
            return ResponseResult.success("历史回填完成");
        } catch (Exception e) {
            log.error("历史回填失败", e);
            return ResponseResult.error("历史回填失败：" + e.getMessage());
        }
    }

    // ---- 内部 ----

    /**
     * 判断是否需要按当前用户过滤
     * @return admin/地市账号返回 null（走区域查询）；普通用户返回 currentUser.id
     */
    private Long getCurrentUserIdForQuery(UserInfo currentUser) {
        if (SessionUserUtils.isAdmin()) {
            return null;
        }
        Integer isCityAccount = currentUser.getIsCityAccount();
        if (isCityAccount != null && isCityAccount == 1) {
            return null;
        }
        return currentUser.getId();
    }

    private List<String> resolveRegionIds(UserInfo currentUser, String queryRegionId) {
        if (queryRegionId != null && !queryRegionId.isEmpty()) {
            List<String> variants = regionService.getRegionIdVariantsForMatch(queryRegionId);
            List<String> allIds = new ArrayList<>(variants);
            // 查子区域时同时匹配 4 位和 6 位，避免 sys_region.pid 存 4 位时漏匹配
            List<RegionEntity> children = regionService.list(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RegionEntity>()
                            .in(RegionEntity::getPid, variants));
            allIds.addAll(children.stream().map(RegionEntity::getId).collect(Collectors.toList()));
            // 长度为 4 的补 00 成 6 位，兼容 ec.area_code 6 位格式
            List<String> padded = allIds.stream()
                    .filter(id -> id != null && id.length() == 4)
                    .map(id -> id + "00")
                    .collect(Collectors.toList());
            allIds.addAll(padded);
            return allIds;
        }
        Integer isCityAccount = currentUser.getIsCityAccount();
        if (isCityAccount != null && isCityAccount == 1 && currentUser.getRegionId() != null) {
            String currentRegionId = currentUser.getRegionId();
            List<String> variants = regionService.getRegionIdVariantsForMatch(currentRegionId);
            List<String> allIds = new ArrayList<>(variants);
            List<RegionEntity> children = regionService.list(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RegionEntity>()
                            .in(RegionEntity::getPid, variants));
            allIds.addAll(children.stream().map(RegionEntity::getId).collect(Collectors.toList()));
            // 长度为 4 的补 00 成 6 位
            List<String> padded = allIds.stream()
                    .filter(id -> id != null && id.length() == 4)
                    .map(id -> id + "00")
                    .collect(Collectors.toList());
            allIds.addAll(padded);
            return allIds;
        }
        return null;
    }
}
