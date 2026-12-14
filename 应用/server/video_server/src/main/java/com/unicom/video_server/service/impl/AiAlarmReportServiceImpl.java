package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.dto.AlarmDetailQueryDTO;
import com.unicom.video_server.mapper.AiAlarmDailyStatMapper;
import com.unicom.video_server.mapper.AiAlarmInfoMapper;
import com.unicom.video_server.service.AiAlarmReportService;
import com.unicom.video_server.utils.ExcelUtil;
import com.unicom.video_server.vo.AlarmDetailVO;
import com.unicom.video_server.vo.AlarmStatisticsVO;
import com.unicom.video_server.vo.AlarmTrendVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AiAlarmReportServiceImpl implements AiAlarmReportService {

    @Resource
    private AiAlarmInfoMapper aiAlarmInfoMapper;

    @Resource
    private AiAlarmDailyStatMapper aiAlarmDailyStatMapper;

    @Resource
    private RegionService regionService;

    @Override
    public AlarmStatisticsVO getStatistics(UserInfo currentUser) {
        Long currentUserId = getCurrentUserIdForQuery(currentUser);
        List<String> regionIds = currentUserId == null ? resolveRegionIdsForQuery(currentUser, null) : null;

        // ① 今日 + 昨日：查 ai_alarm_info 实时表
        Map<String, Object> todayData = aiAlarmInfoMapper.getTodayStatistics(regionIds, currentUserId);
        int todayCount = toInt(todayData, "todayCount");
        int yesterdayCount = toInt(todayData, "yesterdayCount");

        // ② 本周/本月/本年：查 ai_alarm_daily_stat 统计表
        Map<String, Object> periodData = aiAlarmDailyStatMapper.getPeriodStatistics(regionIds, currentUserId);
        int weekCount = toInt(periodData, "weekCount");
        int lastWeekCount = toInt(periodData, "lastWeekCount");
        int monthCount = toInt(periodData, "monthCount");
        int lastMonthCount = toInt(periodData, "lastMonthCount");
        int yearCount = toInt(periodData, "yearCount");
        int lastYearCount = toInt(periodData, "lastYearCount");

        AlarmStatisticsVO vo = new AlarmStatisticsVO();
        vo.setTodayCount(todayCount);
        vo.setTodayYoY(calcYoY(todayCount, yesterdayCount));
        // 统计表不含今天数据，需要把今日实时数加上
        vo.setWeekCount(weekCount + todayCount);
        vo.setWeekYoY(calcYoY(weekCount + todayCount, lastWeekCount));
        vo.setMonthCount(monthCount + todayCount);
        vo.setMonthYoY(calcYoY(monthCount + todayCount, lastMonthCount));
        vo.setYearCount(yearCount + todayCount);
        vo.setYearYoY(calcYoY(yearCount + todayCount, lastYearCount));
        return vo;
    }

    @Override
    @Deprecated
    public List<AlarmTrendVO> getTrend(String dimension, Integer algorithmId, UserInfo currentUser) {
        List<String> regionIds = resolveRegionIdsForQuery(currentUser, null);
        String dateFormat;
        String startTime;
        String endTime;
        LocalDate now = LocalDate.now();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        switch (dimension) {
            case "day":
                dateFormat = "%H";
                startTime = now.atStartOfDay().format(dtf);
                endTime = now.atTime(23, 59, 59).format(dtf);
                break;
            case "week":
                dateFormat = "%Y-%m-%d";
                LocalDate weekStart = now.with(java.time.DayOfWeek.MONDAY);
                startTime = weekStart.atStartOfDay().format(dtf);
                endTime = now.atTime(23, 59, 59).format(dtf);
                break;
            case "month":
                dateFormat = "%Y-%m-%d";
                startTime = now.withDayOfMonth(1).atStartOfDay().format(dtf);
                endTime = now.atTime(23, 59, 59).format(dtf);
                break;
            case "quarter":
                dateFormat = "%Y-%u";
                int month = now.getMonthValue();
                int quarterStartMonth = ((month - 1) / 3) * 3 + 1;
                startTime = now.withMonth(quarterStartMonth).withDayOfMonth(1).atStartOfDay().format(dtf);
                endTime = now.atTime(23, 59, 59).format(dtf);
                break;
            case "year":
                dateFormat = "%Y-%m";
                startTime = now.withDayOfYear(1).atStartOfDay().format(dtf);
                endTime = now.atTime(23, 59, 59).format(dtf);
                break;
            default:
                dateFormat = "%Y-%m-%d";
                startTime = now.atStartOfDay().minusDays(30).format(dtf);
                endTime = now.atTime(23, 59, 59).format(dtf);
                break;
        }

        return aiAlarmInfoMapper.getAlarmTrend(regionIds, algorithmId, dateFormat, startTime, endTime);
    }

    @Override
    @Deprecated
    public IPage<AlarmDetailVO> getDetailPage(AlarmDetailQueryDTO dto, UserInfo currentUser) {
        List<String> regionIds = resolveRegionIdsForQuery(currentUser, dto.getRegionId());
        return aiAlarmInfoMapper.pageAlarmDetail(
                new Page<>(dto.getPageNum(), dto.getPageSize()),
                regionIds, dto.getAlgorithmId(), dto.getStartTime(), dto.getEndTime());
    }

    @Override
    @Deprecated
    public void exportReport(AlarmDetailQueryDTO dto, HttpServletResponse response, UserInfo currentUser) {
        List<String> regionIds = resolveRegionIdsForQuery(currentUser, dto.getRegionId());
        List<AlarmDetailVO> list = aiAlarmInfoMapper.pageAlarmDetail(
                new Page<>(1, 10000),
                regionIds, dto.getAlgorithmId(), dto.getStartTime(), dto.getEndTime()).getRecords();
        try {
            ExcelUtil.exportSimpleExcel(response, list, AlarmDetailVO.class, "AI算法报警报表", "报警明细");
        } catch (IOException e) {
            log.error("导出Excel失败", e);
        }
    }

    // ---- 内部工具 ----

    private int toInt(Map<String, Object> data, String key) {
        Object val = data != null ? data.get(key) : null;
        if (val instanceof Number) {
            return ((Number) val).intValue();
        }
        return 0;
    }

    private String calcYoY(int current, int previous) {
        if (previous == 0) return current > 0 ? "100%" : "0%";
        BigDecimal rate = BigDecimal.valueOf(current - previous)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(previous), 1, RoundingMode.HALF_UP);
        return rate.stripTrailingZeros().toPlainString() + "%";
    }

    /**
     * 判断是否需要按当前用户过滤
     * @return admin/地市账号返回 null（走区域查询）；普通用户返回 currentUser.id
     */
    private Long getCurrentUserIdForQuery(UserInfo currentUser) {
        if (com.unicom.role_right_shiro.utils.SessionUserUtils.isAdmin()) {
            return null;
        }
        Integer isCityAccount = currentUser.getIsCityAccount();
        if (isCityAccount != null && isCityAccount == 1) {
            return null;
        }
        return currentUser.getId();
    }

    private List<String> resolveRegionIdsForQuery(UserInfo currentUser, String queryRegionId) {
        if (queryRegionId != null && !queryRegionId.isEmpty()) {
            List<String> variants = regionService.getRegionIdVariantsForMatch(queryRegionId);
            List<String> allIds = new ArrayList<>(variants);
            // 查子区域时同时匹配 4 位和 6 位，避免 sys_region.pid 存 4 位时漏匹配
            List<RegionEntity> children = regionService.list(
                    new LambdaQueryWrapper<RegionEntity>()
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
                    new LambdaQueryWrapper<RegionEntity>()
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
