package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicom.handler.ServiceException;
import com.unicom.video_server.config.ReportDataProperties;
import com.unicom.video_server.dto.ReportTrafficDailyQueryDTO;
import com.unicom.video_server.entity.ReportStoreTrafficDailyEntity;
import com.unicom.video_server.mapper.ReportStoreTrafficDailyMapper;
import com.unicom.video_server.mapper.StoreDeviceRelationMapper;
import com.unicom.video_server.service.ReportStoreAccessChecker;
import com.unicom.video_server.service.ReportTrafficService;
import com.unicom.video_server.vo.ReportTrafficDailyVO;
import com.unicom.video_server.vo.StoreHourlyTrafficVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ReportTrafficServiceImpl
        extends ServiceImpl<ReportStoreTrafficDailyMapper, ReportStoreTrafficDailyEntity>
        implements ReportTrafficService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final LocalDate MIN_QUERY_DATE = LocalDate.of(2025, 1, 1);
    private static final int HOURS_PER_DAY = 24;
    private static final int BATCH_SIZE = 500;

    @Resource
    private StoreDeviceRelationMapper storeDeviceRelationMapper;

    @Resource
    private ReportStoreAccessChecker storeAccessChecker;

    @Resource
    private ReportDataProperties reportDataProperties;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public ReportTrafficDailyVO getStoreTrafficDaily(ReportTrafficDailyQueryDTO dto) {
        if (dto.getStartDate().isAfter(dto.getEndDate())) {
            throw new ServiceException("开始日期不能晚于结束日期");
        }
        storeAccessChecker.check(dto.getStoreId());

        LocalDate today = LocalDate.now(ZONE);
        LocalDate startDate = dto.getStartDate().isBefore(MIN_QUERY_DATE) ? MIN_QUERY_DATE : dto.getStartDate();
        LocalDate endDate = dto.getEndDate().isAfter(today) ? today : dto.getEndDate();
        if (startDate.isAfter(endDate)) {
            String reason = dto.getStartDate().isBefore(MIN_QUERY_DATE) ? "超出可查询范围" : "查询日期晚于今天";
            return emptyResult(dto.getStoreId(), reason);
        }

        List<ReportTrafficDailyVO> days = listStoreTrafficDaily(dto.getStoreId(), startDate, endDate);
        LocalDate dataStartDate = reportDataProperties.getStartDate();
        List<ReportTrafficDailyVO> dayStats = new ArrayList<>();
        boolean hasQueryableDay = false;
        for (ReportTrafficDailyVO day : days) {
            if (!day.getStatDate().isBefore(dataStartDate)) {
                hasQueryableDay = true;
            }
            if (Boolean.TRUE.equals(day.getHasData())) {
                dayStats.add(day);
            }
        }
        return mergeDayStats(dto.getStoreId(), dayStats, hasQueryableDay ? "无数据" : "历史数据未接入");
    }

    @Override
    public List<ReportTrafficDailyVO> listStoreTrafficDaily(Long storeId, LocalDate startDate, LocalDate endDate) {
        if (storeId == null) {
            throw new ServiceException("门店ID不能为空");
        }
        if (startDate == null || endDate == null) {
            throw new ServiceException("查询日期不能为空");
        }
        if (startDate.isAfter(endDate)) {
            throw new ServiceException("开始日期不能晚于结束日期");
        }
        storeAccessChecker.check(storeId);

        LocalDate today = LocalDate.now(ZONE);
        LocalDate effectiveStart = startDate.isBefore(MIN_QUERY_DATE) ? MIN_QUERY_DATE : startDate;
        LocalDate effectiveEnd = endDate.isAfter(today) ? today : endDate;
        if (effectiveStart.isAfter(effectiveEnd)) {
            return Collections.emptyList();
        }

        LocalDate dataStartDate = reportDataProperties.getStartDate();
        Map<LocalDate, ReportStoreTrafficDailyEntity> history =
                loadHistory(storeId, effectiveStart, effectiveEnd, today);
        List<ReportTrafficDailyVO> result = new ArrayList<>();
        for (LocalDate date = effectiveStart; !date.isAfter(effectiveEnd); date = date.plusDays(1)) {
            if (date.isBefore(dataStartDate)) {
                result.add(emptyDay(storeId, date, "历史数据未接入"));
                continue;
            }
            if (date.equals(today)) {
                ReportStoreTrafficDailyEntity todayStat = buildStatFromHourly(storeId, date,
                        baseMapper.selectStoreHourlyTraffic(storeId,
                                date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
                result.add(toDayVO(storeId, date, isHasData(todayStat) ? todayStat : null));
            } else {
                result.add(toDayVO(storeId, date, history.get(date)));
            }
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int aggregateByDate(LocalDate statDate) {
        if (statDate == null) {
            throw new ServiceException("统计日期不能为空");
        }
        LocalDate today = LocalDate.now(ZONE);
        if (!statDate.isBefore(today)) {
            log.info("门店客流日汇总跳过：仅处理今天之前的日期，statDate={}", statDate);
            return 0;
        }
        if (statDate.isBefore(reportDataProperties.getStartDate())) {
            log.info("门店客流日汇总跳过：日期早于上线日，statDate={}", statDate);
            return 0;
        }

        List<StoreHourlyTrafficVO> hourlyRows = baseMapper.selectStoreHourlyTraffic(null,
                statDate.atStartOfDay(), statDate.plusDays(1).atStartOfDay());
        Map<Long, List<StoreHourlyTrafficVO>> grouped = hourlyRows.stream()
                .collect(Collectors.groupingBy(StoreHourlyTrafficVO::getStoreId));

        Map<Long, ReportStoreTrafficDailyEntity> stats = new LinkedHashMap<>();
        for (Map.Entry<Long, List<StoreHourlyTrafficVO>> entry : grouped.entrySet()) {
            ReportStoreTrafficDailyEntity stat = buildStatFromHourly(entry.getKey(), statDate, entry.getValue());
            if (isHasData(stat)) {
                stats.put(entry.getKey(), stat);
            }
        }
        // 有绑定设备但当天无任何客流数据的门店，写 has_data=0 行，数值保持 null
        for (Long storeId : storeDeviceRelationMapper.selectStoreIdsWithDevices()) {
            if (!stats.containsKey(storeId)) {
                stats.put(storeId, buildEmptyStat(storeId, statDate));
            }
        }

        List<ReportStoreTrafficDailyEntity> rows = new ArrayList<>(stats.values());
        for (int i = 0; i < rows.size(); i += BATCH_SIZE) {
            baseMapper.upsertBatch(rows.subList(i, Math.min(i + BATCH_SIZE, rows.size())));
        }
        log.info("门店客流日汇总完成，statDate={}，门店数={}", statDate, rows.size());
        return rows.size();
    }

    private Map<LocalDate, ReportStoreTrafficDailyEntity> loadHistory(Long storeId, LocalDate startDate,
                                                                      LocalDate endDate, LocalDate today) {
        LocalDate historyEnd = endDate.isBefore(today) ? endDate : today.minusDays(1);
        if (startDate.isAfter(historyEnd)) {
            return Collections.emptyMap();
        }
        List<ReportStoreTrafficDailyEntity> rows = baseMapper.selectList(
                new LambdaQueryWrapper<ReportStoreTrafficDailyEntity>()
                        .select(ReportStoreTrafficDailyEntity::getStoreId,
                                ReportStoreTrafficDailyEntity::getStatDate,
                                ReportStoreTrafficDailyEntity::getInflowTotal,
                                ReportStoreTrafficDailyEntity::getOutflowTotal,
                                ReportStoreTrafficDailyEntity::getNetFlow,
                                ReportStoreTrafficDailyEntity::getPeakVal,
                                ReportStoreTrafficDailyEntity::getPeakHour,
                                ReportStoreTrafficDailyEntity::getHourlyInflow,
                                ReportStoreTrafficDailyEntity::getHourlyOutflow,
                                ReportStoreTrafficDailyEntity::getHasData)
                        .eq(ReportStoreTrafficDailyEntity::getStoreId, storeId)
                        .between(ReportStoreTrafficDailyEntity::getStatDate, startDate, historyEnd));
        return rows.stream().collect(Collectors.toMap(
                ReportStoreTrafficDailyEntity::getStatDate, row -> row, (left, right) -> left));
    }

    /**
     * 由门店 × 小时聚合结果生成单日汇总；无有效数值时 hasData=0。
     */
    private ReportStoreTrafficDailyEntity buildStatFromHourly(Long storeId, LocalDate statDate,
                                                              List<StoreHourlyTrafficVO> hourlyRows) {
        Integer[] hourlyInflow = new Integer[HOURS_PER_DAY];
        Integer[] hourlyOutflow = new Integer[HOURS_PER_DAY];
        Integer inflowTotal = null;
        Integer outflowTotal = null;
        Integer peakVal = null;
        Integer peakHour = null;

        for (StoreHourlyTrafficVO row : hourlyRows) {
            int hour = row.getStatHour();
            hourlyInflow[hour] = row.getInflow();
            hourlyOutflow[hour] = row.getOutflow();
            if (row.getInflow() != null) {
                inflowTotal = add(inflowTotal, row.getInflow());
                if (peakVal == null || row.getInflow() > peakVal) {
                    peakVal = row.getInflow();
                    peakHour = hour;
                }
            }
            if (row.getOutflow() != null) {
                outflowTotal = add(outflowTotal, row.getOutflow());
            }
        }

        ReportStoreTrafficDailyEntity entity = new ReportStoreTrafficDailyEntity();
        entity.setStoreId(storeId);
        entity.setStatDate(statDate);
        entity.setInflowTotal(inflowTotal);
        entity.setOutflowTotal(outflowTotal);
        entity.setNetFlow(netFlow(inflowTotal, outflowTotal));
        entity.setPeakVal(peakVal);
        entity.setPeakHour(peakHour == null ? null : formatHour(peakHour));
        boolean hasData = inflowTotal != null || outflowTotal != null;
        entity.setHasData(hasData ? 1 : 0);
        if (hasData) {
            entity.setHourlyInflow(writeHourly(hourlyInflow));
            entity.setHourlyOutflow(writeHourly(hourlyOutflow));
        }
        return entity;
    }

    private ReportStoreTrafficDailyEntity buildEmptyStat(Long storeId, LocalDate statDate) {
        ReportStoreTrafficDailyEntity entity = new ReportStoreTrafficDailyEntity();
        entity.setStoreId(storeId);
        entity.setStatDate(statDate);
        entity.setHasData(0);
        return entity;
    }

    private ReportTrafficDailyVO toDayVO(Long storeId, LocalDate date, ReportStoreTrafficDailyEntity entity) {
        if (!isHasData(entity)) {
            return emptyDay(storeId, date, "无数据");
        }
        ReportTrafficDailyVO vo = new ReportTrafficDailyVO();
        vo.setStoreId(storeId);
        vo.setStatDate(date);
        vo.setInflowTotal(entity.getInflowTotal());
        vo.setOutflowTotal(entity.getOutflowTotal());
        vo.setNetFlow(netFlow(entity.getInflowTotal(), entity.getOutflowTotal()));
        vo.setPeakVal(entity.getPeakVal());
        vo.setPeakHour(entity.getPeakHour());
        vo.setHourlyInflow(normalizeHourly(readHourly(entity.getHourlyInflow())));
        vo.setHourlyOutflow(normalizeHourly(readHourly(entity.getHourlyOutflow())));
        vo.setHasData(true);
        return vo;
    }

    private ReportTrafficDailyVO emptyDay(Long storeId, LocalDate date, String reason) {
        ReportTrafficDailyVO vo = new ReportTrafficDailyVO();
        vo.setStoreId(storeId);
        vo.setStatDate(date);
        vo.setHourlyInflow(Collections.nCopies(HOURS_PER_DAY, (Integer) null));
        vo.setHourlyOutflow(Collections.nCopies(HOURS_PER_DAY, (Integer) null));
        vo.setHasData(false);
        vo.setEmptyReason(reason);
        return vo;
    }

    private List<Integer> normalizeHourly(List<Integer> hourly) {
        if (hourly == null) {
            return Collections.nCopies(HOURS_PER_DAY, (Integer) null);
        }
        List<Integer> result = new ArrayList<>(hourly);
        while (result.size() < HOURS_PER_DAY) {
            result.add(null);
        }
        if (result.size() > HOURS_PER_DAY) {
            return new ArrayList<>(result.subList(0, HOURS_PER_DAY));
        }
        return result;
    }

    private ReportTrafficDailyVO mergeDayStats(Long storeId, List<ReportTrafficDailyVO> dayStats,
                                               String emptyReason) {
        Integer inflowTotal = null;
        Integer outflowTotal = null;
        Integer peakVal = null;
        String peakHour = null;
        Integer[] hourlyInflow = new Integer[HOURS_PER_DAY];
        Integer[] hourlyOutflow = new Integer[HOURS_PER_DAY];

        for (ReportTrafficDailyVO day : dayStats) {
            inflowTotal = add(inflowTotal, day.getInflowTotal());
            outflowTotal = add(outflowTotal, day.getOutflowTotal());
            if (day.getPeakVal() != null && (peakVal == null || day.getPeakVal() > peakVal)) {
                peakVal = day.getPeakVal();
                peakHour = day.getPeakHour();
            }
            mergeHourly(hourlyInflow, day.getHourlyInflow());
            mergeHourly(hourlyOutflow, day.getHourlyOutflow());
        }

        ReportTrafficDailyVO vo = new ReportTrafficDailyVO();
        vo.setStoreId(storeId);
        vo.setInflowTotal(inflowTotal);
        vo.setOutflowTotal(outflowTotal);
        vo.setNetFlow(netFlow(inflowTotal, outflowTotal));
        vo.setPeakVal(peakVal);
        vo.setPeakHour(peakHour);
        vo.setHourlyInflow(Arrays.asList(hourlyInflow));
        vo.setHourlyOutflow(Arrays.asList(hourlyOutflow));
        boolean hasData = !dayStats.isEmpty();
        vo.setHasData(hasData);
        vo.setEmptyReason(hasData ? null : emptyReason);
        return vo;
    }

    private ReportTrafficDailyVO emptyResult(Long storeId, String reason) {
        ReportTrafficDailyVO vo = new ReportTrafficDailyVO();
        vo.setStoreId(storeId);
        vo.setHourlyInflow(Collections.nCopies(HOURS_PER_DAY, null));
        vo.setHourlyOutflow(Collections.nCopies(HOURS_PER_DAY, null));
        vo.setHasData(false);
        vo.setEmptyReason(reason);
        return vo;
    }

    private boolean isHasData(ReportStoreTrafficDailyEntity entity) {
        return entity != null && Integer.valueOf(1).equals(entity.getHasData());
    }

    private Integer add(Integer left, Integer right) {
        if (right == null) {
            return left;
        }
        return left == null ? right : left + right;
    }

    private Integer netFlow(Integer inflowTotal, Integer outflowTotal) {
        if (inflowTotal == null || outflowTotal == null) {
            return null;
        }
        return inflowTotal - outflowTotal;
    }

    private String formatHour(int hour) {
        return String.format(Locale.ROOT, "%02d:00", hour);
    }

    private void mergeHourly(Integer[] target, List<Integer> source) {
        if (source == null) {
            return;
        }
        for (int hour = 0; hour < Math.min(target.length, source.size()); hour++) {
            Integer value = source.get(hour);
            if (value != null) {
                target[hour] = add(target[hour], value);
            }
        }
    }

    private String writeHourly(Integer[] hourly) {
        try {
            return objectMapper.writeValueAsString(hourly);
        } catch (Exception e) {
            throw new ServiceException("客流逐小时分布序列化失败");
        }
    }

    private List<Integer> readHourly(String hourlyJson) {
        if (hourlyJson == null || hourlyJson.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.readValue(hourlyJson, new TypeReference<List<Integer>>() {
            });
        } catch (Exception e) {
            log.warn("客流逐小时分布解析失败，按无数据处理，value={}", hourlyJson);
            return null;
        }
    }
}
