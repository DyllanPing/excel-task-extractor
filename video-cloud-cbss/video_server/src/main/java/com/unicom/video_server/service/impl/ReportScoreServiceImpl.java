package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.handler.ServiceException;
import com.unicom.video_server.config.ReportDataProperties;
import com.unicom.video_server.entity.ReportStoreAlarmDailyEntity;
import com.unicom.video_server.entity.ReportStoreScoreDailyEntity;
import com.unicom.video_server.entity.ReportStoreTrafficDailyEntity;
import com.unicom.video_server.mapper.ReportStoreAlarmDailyMapper;
import com.unicom.video_server.mapper.ReportStoreScoreDailyMapper;
import com.unicom.video_server.mapper.ReportStoreTrafficDailyMapper;
import com.unicom.video_server.mapper.StoreDeviceRelationMapper;
import com.unicom.video_server.service.ReportScoreCalculator;
import com.unicom.video_server.service.ReportScoreService;
import com.unicom.video_server.vo.ReportStoreScoreDailyVO;
import com.unicom.video_server.vo.ReportTrafficDailyVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
public class ReportScoreServiceImpl
        extends ServiceImpl<ReportStoreScoreDailyMapper, ReportStoreScoreDailyEntity>
        implements ReportScoreService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final LocalDate MIN_QUERY_DATE = LocalDate.of(2025, 1, 1);
    private static final int BATCH_SIZE = 500;
    private static final String FORMULA_VERSION = "V1";

    @Resource
    private ReportStoreTrafficDailyMapper trafficDailyMapper;

    @Resource
    private ReportStoreAlarmDailyMapper alarmDailyMapper;

    @Resource
    private StoreDeviceRelationMapper storeDeviceRelationMapper;

    @Resource
    private ReportDataProperties reportDataProperties;

    @Resource
    private ReportScoreCalculator scoreCalculator;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int aggregateByDate(LocalDate statDate) {
        if (statDate == null) {
            throw new ServiceException("统计日期不能为空");
        }
        LocalDate today = LocalDate.now(ZONE);
        if (!statDate.isBefore(today)) {
            log.info("门店评分日快照跳过：仅处理今天之前的日期，statDate={}", statDate);
            return 0;
        }
        if (statDate.isBefore(reportDataProperties.getStartDate())) {
            log.info("门店评分日快照跳过：日期早于上线日，statDate={}", statDate);
            return 0;
        }

        Map<Long, List<ReportTrafficDailyVO>> seriesByStore = loadTrafficSeries(statDate);
        Map<Long, ReportStoreTrafficDailyEntity> trafficByStore = loadStatDateTraffic(statDate);
        Map<Long, ReportStoreAlarmDailyEntity> alarmByStore = loadStatDateAlarm(statDate);

        List<Long> storeIdsWithDevices = storeDeviceRelationMapper.selectStoreIdsWithDevices();
        if (storeIdsWithDevices.isEmpty() && trafficByStore.isEmpty() && alarmByStore.isEmpty()) {
            log.info("门店评分日快照跳过：{} 无可处理门店", statDate);
            return 0;
        }
        // P1/P2 正常完成后会为所有有绑定设备的门店写入当日行（含 has_data=0）；
        // 任一来源整体缺失说明上游任务未完成，跳过以免写入半成品快照。
        if (!storeIdsWithDevices.isEmpty() && (trafficByStore.isEmpty() || alarmByStore.isEmpty())) {
            log.warn("门店评分日快照跳过：{} 客流或告警日汇总缺失，避免写入半成品", statDate);
            return 0;
        }

        Set<Long> storeIds = new LinkedHashSet<>(storeIdsWithDevices);
        storeIds.addAll(seriesByStore.keySet());
        storeIds.addAll(trafficByStore.keySet());
        storeIds.addAll(alarmByStore.keySet());

        List<ReportStoreScoreDailyEntity> rows = new ArrayList<>(storeIds.size());
        for (Long storeId : storeIds) {
            rows.add(buildSnapshot(storeId, statDate,
                    seriesByStore.getOrDefault(storeId, Collections.emptyList()),
                    trafficByStore.get(storeId), alarmByStore.get(storeId)));
        }
        // 同一事务内批量写入；任一批次失败即抛出并整体回滚，不落半成品。
        for (int i = 0; i < rows.size(); i += BATCH_SIZE) {
            baseMapper.upsertBatch(rows.subList(i, Math.min(i + BATCH_SIZE, rows.size())));
        }
        log.info("门店评分日快照完成，statDate={}，门店数={}", statDate, rows.size());
        return rows.size();
    }

    @Override
    public List<ReportStoreScoreDailyVO> listStoreScoreDaily(Long storeId, LocalDate startDate, LocalDate endDate) {
        if (storeId == null) {
            throw new ServiceException("门店ID不能为空");
        }
        if (startDate == null || endDate == null) {
            throw new ServiceException("查询日期不能为空");
        }
        if (startDate.isAfter(endDate)) {
            throw new ServiceException("开始日期不能晚于结束日期");
        }
        LocalDate today = LocalDate.now(ZONE);
        LocalDate effectiveStart = startDate.isBefore(MIN_QUERY_DATE) ? MIN_QUERY_DATE : startDate;
        LocalDate effectiveEnd = endDate.isAfter(today.minusDays(1)) ? today.minusDays(1) : endDate;
        if (effectiveStart.isAfter(effectiveEnd)) {
            return Collections.emptyList();
        }
        List<ReportStoreScoreDailyEntity> rows = baseMapper.selectList(
                new LambdaQueryWrapper<ReportStoreScoreDailyEntity>()
                        .eq(ReportStoreScoreDailyEntity::getStoreId, storeId)
                        .between(ReportStoreScoreDailyEntity::getStatDate, effectiveStart, effectiveEnd)
                        .orderByAsc(ReportStoreScoreDailyEntity::getStatDate));
        List<ReportStoreScoreDailyVO> result = new ArrayList<>(rows.size());
        for (ReportStoreScoreDailyEntity row : rows) {
            result.add(toVO(row));
        }
        return result;
    }

    /**
     * 加载 [statDate-90, statDate-1] 的跨门店客流日汇总，按门店分组为参考值计算序列。
     * 只保留 has_data=1 的行；参考值窗口与样本天数由 ReportScoreCalculator 统一处理。
     */
    private Map<Long, List<ReportTrafficDailyVO>> loadTrafficSeries(LocalDate statDate) {
        List<ReportStoreTrafficDailyEntity> rows = trafficDailyMapper.selectList(
                new LambdaQueryWrapper<ReportStoreTrafficDailyEntity>()
                        .select(ReportStoreTrafficDailyEntity::getStoreId,
                                ReportStoreTrafficDailyEntity::getStatDate,
                                ReportStoreTrafficDailyEntity::getInflowTotal,
                                ReportStoreTrafficDailyEntity::getPeakVal,
                                ReportStoreTrafficDailyEntity::getHasData)
                        .between(ReportStoreTrafficDailyEntity::getStatDate,
                                statDate.minusDays(ReportScoreCalculator.HIST_PEAK_DAYS),
                                statDate.minusDays(1)));
        Map<Long, List<ReportTrafficDailyVO>> result = new HashMap<>();
        for (ReportStoreTrafficDailyEntity row : rows) {
            if (row.getStoreId() == null || !Integer.valueOf(1).equals(row.getHasData())) {
                continue;
            }
            ReportTrafficDailyVO vo = new ReportTrafficDailyVO();
            vo.setStoreId(row.getStoreId());
            vo.setStatDate(row.getStatDate());
            vo.setInflowTotal(row.getInflowTotal());
            vo.setPeakVal(row.getPeakVal());
            vo.setHasData(true);
            result.computeIfAbsent(row.getStoreId(), key -> new ArrayList<>()).add(vo);
        }
        return result;
    }

    private Map<Long, ReportStoreTrafficDailyEntity> loadStatDateTraffic(LocalDate statDate) {
        List<ReportStoreTrafficDailyEntity> rows = trafficDailyMapper.selectList(
                new LambdaQueryWrapper<ReportStoreTrafficDailyEntity>()
                        .select(ReportStoreTrafficDailyEntity::getStoreId,
                                ReportStoreTrafficDailyEntity::getStatDate,
                                ReportStoreTrafficDailyEntity::getInflowTotal,
                                ReportStoreTrafficDailyEntity::getHasData)
                        .eq(ReportStoreTrafficDailyEntity::getStatDate, statDate));
        Map<Long, ReportStoreTrafficDailyEntity> result = new HashMap<>();
        for (ReportStoreTrafficDailyEntity row : rows) {
            if (row.getStoreId() != null) {
                result.put(row.getStoreId(), row);
            }
        }
        return result;
    }

    private Map<Long, ReportStoreAlarmDailyEntity> loadStatDateAlarm(LocalDate statDate) {
        List<ReportStoreAlarmDailyEntity> rows = alarmDailyMapper.selectList(
                new LambdaQueryWrapper<ReportStoreAlarmDailyEntity>()
                        .select(ReportStoreAlarmDailyEntity::getStoreId,
                                ReportStoreAlarmDailyEntity::getStatDate,
                                ReportStoreAlarmDailyEntity::getAlarmTotal,
                                ReportStoreAlarmDailyEntity::getHasData)
                        .eq(ReportStoreAlarmDailyEntity::getStatDate, statDate));
        Map<Long, ReportStoreAlarmDailyEntity> result = new HashMap<>();
        for (ReportStoreAlarmDailyEntity row : rows) {
            if (row.getStoreId() != null) {
                result.put(row.getStoreId(), row);
            }
        }
        return result;
    }

    private ReportStoreScoreDailyEntity buildSnapshot(Long storeId, LocalDate statDate,
                                                      List<ReportTrafficDailyVO> series,
                                                      ReportStoreTrafficDailyEntity traffic,
                                                      ReportStoreAlarmDailyEntity alarm) {
        boolean trafficHasData = traffic != null && Integer.valueOf(1).equals(traffic.getHasData());
        boolean alarmHasData = alarm != null && Integer.valueOf(1).equals(alarm.getHasData());

        Integer inflow = trafficHasData ? traffic.getInflowTotal() : null;
        Integer alarmTotal = alarmHasData ? alarm.getAlarmTotal() : null;

        ReportScoreCalculator.Reference reference = scoreCalculator.reference(series, statDate);
        Integer flowScore = scoreCalculator.flowScore(inflow, reference.getRef30());
        Integer alarmHealthScore = scoreCalculator.alarmHealthScore(alarmTotal);
        Integer totalScore = scoreCalculator.totalScore(flowScore, alarmHealthScore);
        ReportScoreCalculator.Grade scoreGrade = scoreCalculator.scoreGrade(totalScore);
        ReportScoreCalculator.Grade alarmGrade = scoreCalculator.alarmGrade(alarmTotal);

        LocalDate monthFirst = statDate.withDayOfMonth(1);
        ReportScoreCalculator.Reference monthFirstReference = scoreCalculator.reference(series, monthFirst);
        Integer monthTarget = scoreCalculator.monthTarget(monthFirstReference.getRef30(),
                statDate.lengthOfMonth());
        Integer monthInflow = monthInflow(series, monthFirst, statDate, inflow);

        ReportStoreScoreDailyEntity entity = new ReportStoreScoreDailyEntity();
        entity.setStoreId(storeId);
        entity.setStatDate(statDate);
        entity.setRef30(reference.getRef30());
        entity.setSampleDays30(reference.getSampleDays30());
        entity.setHistPeak(reference.getHistPeak());
        entity.setSampleDays90(reference.getSampleDays90());
        entity.setFlowScore(flowScore);
        entity.setAlarmHealthScore(alarmHealthScore);
        entity.setTotalScore(totalScore);
        entity.setScoreGrade(scoreGrade == null ? null : scoreGrade.getLevel());
        entity.setScoreGradeName(scoreGrade == null ? null : scoreGrade.getName());
        entity.setAlarmGrade(alarmGrade == null ? null : alarmGrade.getLevel());
        entity.setAlarmGradeName(alarmGrade == null ? null : alarmGrade.getName());
        entity.setMonthTarget(monthTarget);
        entity.setMonthAchieveRate(scoreCalculator.monthAchieveRate(monthInflow, monthTarget));
        entity.setFormulaVersion(FORMULA_VERSION);
        entity.setHasData(trafficHasData || alarmHasData ? 1 : 0);
        return entity;
    }

    /**
     * 当月累计进入：[monthFirst, statDate-1] 的历史序列 + 当日进入；全无数据返回 null。
     */
    private Integer monthInflow(List<ReportTrafficDailyVO> series, LocalDate monthFirst,
                                LocalDate statDate, Integer statDateInflow) {
        Integer total = null;
        if (series != null) {
            for (ReportTrafficDailyVO row : series) {
                if (row == null || row.getStatDate() == null || row.getInflowTotal() == null
                        || !Boolean.TRUE.equals(row.getHasData())) {
                    continue;
                }
                if (row.getStatDate().isBefore(monthFirst) || row.getStatDate().isAfter(statDate)) {
                    continue;
                }
                total = add(total, row.getInflowTotal());
            }
        }
        if (statDateInflow != null) {
            total = add(total, statDateInflow);
        }
        return total;
    }

    private Integer add(Integer left, Integer right) {
        if (right == null) {
            return left;
        }
        return left == null ? right : left + right;
    }

    private ReportStoreScoreDailyVO toVO(ReportStoreScoreDailyEntity entity) {
        ReportStoreScoreDailyVO vo = new ReportStoreScoreDailyVO();
        vo.setStoreId(entity.getStoreId());
        vo.setStatDate(entity.getStatDate());
        vo.setRef30(entity.getRef30());
        vo.setSampleDays30(entity.getSampleDays30());
        vo.setHistPeak(entity.getHistPeak());
        vo.setSampleDays90(entity.getSampleDays90());
        vo.setFlowScore(entity.getFlowScore());
        vo.setAlarmHealthScore(entity.getAlarmHealthScore());
        vo.setTotalScore(entity.getTotalScore());
        vo.setScoreGrade(entity.getScoreGrade());
        vo.setScoreGradeName(entity.getScoreGradeName());
        vo.setAlarmGrade(entity.getAlarmGrade());
        vo.setAlarmGradeName(entity.getAlarmGradeName());
        vo.setMonthTarget(entity.getMonthTarget());
        vo.setMonthAchieveRate(entity.getMonthAchieveRate());
        vo.setFormulaVersion(entity.getFormulaVersion());
        vo.setHasData(Integer.valueOf(1).equals(entity.getHasData()));
        return vo;
    }
}
