package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.handler.ServiceException;
import com.unicom.video_server.config.ReportDataProperties;
import com.unicom.video_server.entity.ReportStoreAlarmDailyEntity;
import com.unicom.video_server.mapper.ReportStoreAlarmDailyMapper;
import com.unicom.video_server.mapper.StoreDeviceRelationMapper;
import com.unicom.video_server.service.ReportAlarmService;
import com.unicom.video_server.vo.ReportStoreAlarmDailyVO;
import com.unicom.video_server.vo.StoreAlarmCountVO;
import com.unicom.video_server.vo.StoreAlarmHistoryVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ReportAlarmServiceImpl
        extends ServiceImpl<ReportStoreAlarmDailyMapper, ReportStoreAlarmDailyEntity>
        implements ReportAlarmService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final LocalDate MIN_QUERY_DATE = LocalDate.of(2025, 1, 1);
    private static final int HISTORY_QUERY_DAYS = 180;
    private static final int BATCH_SIZE = 500;

    @Resource
    private StoreDeviceRelationMapper storeDeviceRelationMapper;

    @Resource
    private ReportDataProperties reportDataProperties;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int aggregateByDate(LocalDate statDate) {
        if (statDate == null) {
            throw new ServiceException("统计日期不能为空");
        }
        LocalDate today = LocalDate.now(ZONE);
        if (!statDate.isBefore(today)) {
            log.info("门店告警日汇总跳过：仅处理今天之前的日期，statDate={}", statDate);
            return 0;
        }
        if (statDate.isBefore(reportDataProperties.getStartDate())) {
            log.info("门店告警日汇总跳过：日期早于上线日，statDate={}", statDate);
            return 0;
        }

        List<StoreAlarmCountVO> counts = baseMapper.selectStoreAlarmDaily(
                statDate.atStartOfDay(), statDate.plusDays(1).atStartOfDay());
        Map<Long, ReportStoreAlarmDailyEntity> stats = new LinkedHashMap<>();
        for (StoreAlarmCountVO count : counts) {
            stats.put(count.getStoreId(), buildStat(count.getStoreId(), statDate, count));
        }
        // 有绑定设备但当天无告警的门店，写 has_data=0 行，计数保持 null
        for (Long storeId : storeDeviceRelationMapper.selectStoreIdsWithDevices()) {
            if (!stats.containsKey(storeId)) {
                stats.put(storeId, buildEmptyStat(storeId, statDate));
            }
        }

        List<ReportStoreAlarmDailyEntity> rows = new ArrayList<>(stats.values());
        for (int i = 0; i < rows.size(); i += BATCH_SIZE) {
            List<ReportStoreAlarmDailyEntity> batch = rows.subList(i, Math.min(i + BATCH_SIZE, rows.size()));
            try {
                baseMapper.upsertBatch(batch);
            } catch (Exception e) {
                List<Long> storeIds = batch.stream()
                        .map(ReportStoreAlarmDailyEntity::getStoreId)
                        .collect(Collectors.toList());
                log.error("门店告警日汇总写入失败，statDate={}，storeIds={}", statDate, storeIds, e);
                throw e;
            }
        }
        log.info("门店告警日汇总完成，statDate={}，门店数={}", statDate, rows.size());
        return rows.size();
    }

    @Override
    public List<ReportStoreAlarmDailyVO> listStoreAlarmDaily(Long storeId, LocalDate startDate, LocalDate endDate) {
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
        LocalDate dataStartDate = reportDataProperties.getStartDate();

        Map<LocalDate, ReportStoreAlarmDailyEntity> summaryMap = loadSummary(storeId, effectiveStart,
                effectiveEnd, dataStartDate);
        LocalDate historyQueryStart = today.minusDays(HISTORY_QUERY_DAYS);
        if (historyQueryStart.isBefore(effectiveStart)) {
            historyQueryStart = effectiveStart;
        }
        LocalDate historyQueryEnd = effectiveEnd.isBefore(dataStartDate) ? effectiveEnd : dataStartDate.minusDays(1);
        Map<LocalDate, StoreAlarmHistoryVO> historyMap = Collections.emptyMap();
        if (!historyQueryStart.isAfter(historyQueryEnd)) {
            historyMap = baseMapper.selectHistoryStoreAlarmDaily(storeId, historyQueryStart, historyQueryEnd)
                    .stream()
                    .collect(Collectors.toMap(StoreAlarmHistoryVO::getStatDate, row -> row, (left, right) -> left));
        }

        List<ReportStoreAlarmDailyVO> result = new ArrayList<>();
        for (LocalDate date = effectiveStart; !date.isAfter(effectiveEnd); date = date.plusDays(1)) {
            if (!date.isBefore(dataStartDate)) {
                ReportStoreAlarmDailyEntity summary = summaryMap.get(date);
                result.add(toVO(storeId, date,
                        summary == null ? null : summary.getQueueAlarmCount(),
                        summary == null ? null : summary.getAreaAlarmCount(),
                        summary == null ? null : summary.getMisreportCount()));
            } else {
                StoreAlarmHistoryVO history = date.isBefore(historyQueryStart) ? null : historyMap.get(date);
                result.add(toVO(storeId, date,
                        history == null ? null : history.getQueueAlarmCount(),
                        history == null ? null : history.getAreaAlarmCount(),
                        history == null ? null : history.getMisreportCount()));
            }
        }
        return result;
    }

    @Override
    public ReportStoreAlarmDailyVO getStoreAlarmDaily(Long storeId, LocalDate statDate) {
        if (storeId == null) {
            throw new ServiceException("门店ID不能为空");
        }
        if (statDate == null) {
            throw new ServiceException("查询日期不能为空");
        }
        LocalDate today = LocalDate.now(ZONE);
        if (statDate.isAfter(today)) {
            throw new ServiceException("查询日期晚于今天");
        }
        if (statDate.equals(today)) {
            StoreAlarmCountVO count = baseMapper.selectStoreAlarmDailyByStore(storeId,
                    statDate.atStartOfDay(), statDate.plusDays(1).atStartOfDay());
            if (count == null) {
                return toVO(storeId, statDate, null, null, null);
            }
            return toVO(storeId, statDate, count.getQueueAlarmCount(),
                    count.getAreaAlarmCount(), count.getMisreportCount());
        }
        List<ReportStoreAlarmDailyVO> rows = listStoreAlarmDaily(storeId, statDate, statDate);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Map<LocalDate, ReportStoreAlarmDailyEntity> loadSummary(Long storeId, LocalDate startDate,
                                                                    LocalDate endDate, LocalDate dataStartDate) {
        LocalDate summaryStart = startDate.isBefore(dataStartDate) ? dataStartDate : startDate;
        if (summaryStart.isAfter(endDate)) {
            return Collections.emptyMap();
        }
        List<ReportStoreAlarmDailyEntity> rows = baseMapper.selectList(
                new LambdaQueryWrapper<ReportStoreAlarmDailyEntity>()
                        .select(ReportStoreAlarmDailyEntity::getStoreId,
                                ReportStoreAlarmDailyEntity::getStatDate,
                                ReportStoreAlarmDailyEntity::getQueueAlarmCount,
                                ReportStoreAlarmDailyEntity::getAreaAlarmCount,
                                ReportStoreAlarmDailyEntity::getAlarmTotal,
                                ReportStoreAlarmDailyEntity::getMisreportCount,
                                ReportStoreAlarmDailyEntity::getHasData)
                        .eq(ReportStoreAlarmDailyEntity::getStoreId, storeId)
                        .between(ReportStoreAlarmDailyEntity::getStatDate, summaryStart, endDate));
        Map<LocalDate, ReportStoreAlarmDailyEntity> map = new HashMap<>();
        for (ReportStoreAlarmDailyEntity row : rows) {
            map.put(row.getStatDate(), row);
        }
        return map;
    }

    private ReportStoreAlarmDailyEntity buildStat(Long storeId, LocalDate statDate, StoreAlarmCountVO count) {
        ReportStoreAlarmDailyEntity entity = new ReportStoreAlarmDailyEntity();
        entity.setStoreId(storeId);
        entity.setStatDate(statDate);
        entity.setQueueAlarmCount(count.getQueueAlarmCount());
        entity.setAreaAlarmCount(count.getAreaAlarmCount());
        entity.setMisreportCount(count.getMisreportCount());
        Integer alarmTotal = total(count.getQueueAlarmCount(), count.getAreaAlarmCount());
        entity.setAlarmTotal(alarmTotal);
        entity.setHasData(alarmTotal != null ? 1 : 0);
        return entity;
    }

    private ReportStoreAlarmDailyEntity buildEmptyStat(Long storeId, LocalDate statDate) {
        ReportStoreAlarmDailyEntity entity = new ReportStoreAlarmDailyEntity();
        entity.setStoreId(storeId);
        entity.setStatDate(statDate);
        entity.setHasData(0);
        return entity;
    }

    private ReportStoreAlarmDailyVO toVO(Long storeId, LocalDate statDate, Integer queueAlarmCount,
                                         Integer areaAlarmCount, Integer misreportCount) {
        ReportStoreAlarmDailyVO vo = new ReportStoreAlarmDailyVO();
        vo.setStoreId(storeId);
        vo.setStatDate(statDate);
        vo.setQueueAlarmCount(queueAlarmCount);
        vo.setAreaAlarmCount(areaAlarmCount);
        vo.setMisreportCount(misreportCount);
        Integer alarmTotal = total(queueAlarmCount, areaAlarmCount);
        vo.setAlarmTotal(alarmTotal);
        vo.setHasData(alarmTotal != null);
        return vo;
    }

    /**
     * 两类可见告警合计：任一类型有值即参与合计；都无数据返回 null。
     */
    private Integer total(Integer queueAlarmCount, Integer areaAlarmCount) {
        if (queueAlarmCount == null && areaAlarmCount == null) {
            return null;
        }
        return (queueAlarmCount == null ? 0 : queueAlarmCount)
                + (areaAlarmCount == null ? 0 : areaAlarmCount);
    }
}
