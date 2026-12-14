package com.unicom.video_server.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.video_server.dto.AlarmDailyStatQueryDTO;
import com.unicom.video_server.mapper.AiAlarmDailyStatMapper;
import com.unicom.video_server.mapper.AiAlarmInfoMapper;
import com.unicom.video_server.service.AiAlarmDailyStatService;
import com.unicom.video_server.vo.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AiAlarmDailyStatServiceImpl implements AiAlarmDailyStatService {

    @Resource
    private AiAlarmDailyStatMapper aiAlarmDailyStatMapper;

    @Resource
    private AiAlarmInfoMapper aiAlarmInfoMapper;

    @Override
    public AlarmTrendVO2 getTrend(String dimension, List<String> regionIds, Integer algorithmId, Long currentUserId) {
        AlarmTrendVO2 vo = new AlarmTrendVO2();
        vo.setDimension(dimension);
        vo.setUnit("count");

        LocalDate now = LocalDate.now();
        DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        if ("day".equals(dimension)) {
            vo.setXAxis(generateHourLabels());
            List<Map<String, Object>> rawList = aiAlarmInfoMapper.getHourlyTrend(regionIds, currentUserId);
            vo.setSeries(buildMultiSeriesFromRaw(rawList, vo.getXAxis(), true, null));
        } else {
            String startDate;
            String endDate = now.minusDays(1).format(df);
            String dateFormat;
            List<String> xAxis = new ArrayList<>();

            switch (dimension) {
                case "week":
                    startDate = now.minusDays(6).format(df);
                    dateFormat = "%m-%d";
                    for (int i = 6; i >= 0; i--) {
                        xAxis.add(now.minusDays(i).format(DateTimeFormatter.ofPattern("MM-dd")));
                    }
                    break;
                case "year":
                    startDate = "2000-01-01";
                    dateFormat = "%Y";
                    // xAxis 从数据中动态提取
                    break;
                case "month":
                default:
                    startDate = now.withMonth(1).withDayOfMonth(1).format(df);
                    dateFormat = "%Y-%m";
                    for (int i = 1; i <= now.getMonthValue(); i++) {
                        xAxis.add(String.format("%4d-%02d", now.getYear(), i));
                    }
                    break;
            }

            List<Map<String, Object>> rawList = aiAlarmDailyStatMapper.selectTrendByDimension(
                    regionIds, startDate, endDate, dateFormat, currentUserId);
            // 今日数据实时从 ai_alarm_info 取，与统计表合并
            List<Map<String, Object>> todayList = aiAlarmInfoMapper.getTodayTrendByAlgorithm(regionIds, dateFormat, currentUserId);
            if (todayList != null) {
                rawList.addAll(todayList);
            }

            // year 维度：从数据中动态提取年份作为 xAxis
            if ("year".equals(dimension)) {
                TreeSet<String> years = new TreeSet<>();
                for (Map<String, Object> row : rawList) {
                    if (row.get("timeLabel") != null) {
                        years.add(String.valueOf(row.get("timeLabel")));
                    }
                }
                years.add(String.valueOf(now.getYear()));
                xAxis.addAll(years);
            }

            vo.setXAxis(xAxis);
            vo.setSeries(buildMultiSeriesFromRaw(rawList, vo.getXAxis(), false, algorithmId));
        }
        return vo;
    }

    @Override
    public List<AlgorithmCountVO> getAlgorithmDistribution(String dimension, List<String> regionIds, Long currentUserId) {
        String[] range = resolveDateRangeExcludingToday(dimension);
        List<AlgorithmCountVO> list = aiAlarmDailyStatMapper.selectAlgorithmDistribution(regionIds, range[0], range[1], currentUserId);
        if (list == null) list = new ArrayList<>();

        // 合并今日实时数据
        List<Map<String, Object>> todayList = aiAlarmInfoMapper.getTodayAlgorithmCount(regionIds, null, currentUserId);
        if (todayList != null && !todayList.isEmpty()) {
            Map<String, AlgorithmCountVO> map = new LinkedHashMap<>();
            for (AlgorithmCountVO vo : list) {
                map.put(vo.getAlgorithmName(), vo);
            }
            for (Map<String, Object> row : todayList) {
                String name = (String) row.get("algorithmName");
                int cnt = row.get("cnt") != null ? ((Number) row.get("cnt")).intValue() : 0;
                AlgorithmCountVO vo = map.get(name);
                if (vo != null) {
                    vo.setAlarmCount(vo.getAlarmCount() + cnt);
                } else {
                    AlgorithmCountVO newVo = new AlgorithmCountVO();
                    newVo.setAlgorithmName(name);
                    newVo.setAlarmCount(cnt);
                    map.put(name, newVo);
                }
            }
            list = new ArrayList<>(map.values());
            list.sort((a, b) -> Integer.compare(
                    b.getAlarmCount() != null ? b.getAlarmCount() : 0,
                    a.getAlarmCount() != null ? a.getAlarmCount() : 0));
        }
        return list;
    }

    @Override
    public List<EquipmentRankingVO> getEquipmentRanking(String dimension, List<String> regionIds, Long currentUserId) {
        String[] range = resolveDateRangeExcludingToday(dimension);
        List<EquipmentRankingVO> list = aiAlarmDailyStatMapper.selectEquipmentRanking(regionIds, range[0], range[1], 100, currentUserId);
        if (list == null) list = new ArrayList<>();

        // 合并今日实时数据
        List<Map<String, Object>> todayList = aiAlarmInfoMapper.getTodayEquipmentRanking(regionIds, currentUserId);
        if (todayList != null && !todayList.isEmpty()) {
            Map<String, EquipmentRankingVO> map = new LinkedHashMap<>();
            for (EquipmentRankingVO vo : list) {
                map.put(vo.getEquipmentId(), vo);
            }
            for (Map<String, Object> row : todayList) {
                String equipmentId = row.get("equipmentId") != null ? String.valueOf(row.get("equipmentId")) : null;
                String equipmentName = (String) row.get("equipmentName");
                int cnt = row.get("cnt") != null ? ((Number) row.get("cnt")).intValue() : 0;
                EquipmentRankingVO vo = map.get(equipmentId);
                if (vo != null) {
                    vo.setAlarmCount(vo.getAlarmCount() + cnt);
                } else if (equipmentId != null) {
                    EquipmentRankingVO newVo = new EquipmentRankingVO();
                    newVo.setEquipmentId(equipmentId);
                    newVo.setEquipmentName(equipmentName);
                    newVo.setAlarmCount(cnt);
                    map.put(equipmentId, newVo);
                }
            }
            list = new ArrayList<>(map.values());
            list.sort((a, b) -> Integer.compare(
                    b.getAlarmCount() != null ? b.getAlarmCount() : 0,
                    a.getAlarmCount() != null ? a.getAlarmCount() : 0));
        }
        // 取 TOP10
        if (list.size() > 10) list = list.subList(0, 10);
        for (int i = 0; i < list.size(); i++) {
            list.get(i).setRank(i + 1);
        }
        return list;
    }

    @Override
    public IPage<AlarmDailyStatVO> getDailyStatPage(AlarmDailyStatQueryDTO dto, List<String> regionIds, Long currentUserId) {
        boolean isCustomRange = dto.getStartDate() != null && dto.getEndDate() != null;
        String dimension = dto.getDimension() != null ? dto.getDimension() : "month";
        DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        LocalDate today = LocalDate.now();
        String todayStr = today.format(df);
        String yesterdayStr = today.minusDays(1).format(df);

        // 确定日期格式 & 日期范围
        String dateFormat;
        String startDate, endDate;
        boolean needTodayMerge = false; // month/year: 合并到当期行; week: 追加今日行

        if (isCustomRange) {
            dateFormat = "%Y-%m-%d";
            startDate = dto.getStartDate();
            endDate = dto.getEndDate();
            // 当日期范围包含当天时，历史表查询排除当天（endDate 改为昨天），
            // 并标记需要合并今日实时数据（仅当 startDate <= today 时；
            // 若 startDate > today 表示纯未来日期，不应返回今日数据）
            if (endDate.compareTo(todayStr) >= 0) {
                endDate = yesterdayStr;
                if (startDate.compareTo(todayStr) <= 0) {
                    needTodayMerge = true;
                }
            }
        } else {
            switch (dimension) {
                case "day":
                    // day: 全部从 ai_alarm_info 按小时查
                    return getHourlyStatPage(dto, regionIds, currentUserId);
                case "week":
                    dateFormat = "%Y-%m-%d";
                    startDate = today.minusDays(6).format(df);
                    endDate = yesterdayStr;
                    needTodayMerge = true;
                    break;
                case "year":
                    dateFormat = "%Y";
                    startDate = "2000-01-01";
                    endDate = yesterdayStr;
                    needTodayMerge = true;
                    break;
                case "month":
                default:
                    dateFormat = "%Y-%m";
                    startDate = today.withMonth(1).withDayOfMonth(1).format(df);
                    endDate = yesterdayStr;
                    needTodayMerge = true;
                    break;
            }
        }

        IPage<AlarmDailyStatVO> page = aiAlarmDailyStatMapper.selectDailyStatPage(
                new Page<>(dto.getPageNum(), dto.getPageSize()), regionIds, startDate, endDate, dateFormat, dto.getAlgorithmId(), currentUserId);

        // 批量预取算法分布 + 环比数据，避免 N+1 查询
        if (!page.getRecords().isEmpty()) {
            // 1. 批量查算法分布（一次查出整个范围内的所有算法分布）
            List<Map<String, Object>> batchAlgo = aiAlarmDailyStatMapper.batchSelectAlgorithmCounts(
                    regionIds, startDate, endDate, dateFormat, dto.getAlgorithmId(), currentUserId);
            Map<String, List<AlgorithmCountVO>> algoMap = new HashMap<>();
            if (batchAlgo != null) {
                for (Map<String, Object> row : batchAlgo) {
                    String label = String.valueOf(row.get("statLabel"));
                    algoMap.computeIfAbsent(label, k -> new ArrayList<>());
                    AlgorithmCountVO ac = new AlgorithmCountVO();
                    ac.setAlgorithmName((String) row.get("algorithmName"));
                    ac.setAlarmCount(row.get("alarmCount") != null ? ((Number) row.get("alarmCount")).intValue() : 0);
                    algoMap.get(label).add(ac);
                }
            }

            // 2. 分发算法分布 + 误报率到每行（环比稍后算）
            for (AlarmDailyStatVO vo : page.getRecords()) {
                vo.setAlgorithmCounts(algoMap.getOrDefault(vo.getStatDate(), new ArrayList<>()));
                calcMisreportRate(vo);
            }
        }

        // 合并今日实时数据（在算环比之前合并，确保环比基于合并后的值）
        if (needTodayMerge && (dto.getPageNum() == null || dto.getPageNum() <= 1)) {
            mergeTodayData(page, regionIds, dimension, dateFormat, isCustomRange, dto.getAlgorithmId(), currentUserId, startDate, endDate);
        }

        // 3. 合并完成后，批量算环比（基于最终值）
        if (!page.getRecords().isEmpty()) {
            // 自定义日期范围按 day 维度计算环比（对比前一天）
            String compareDimension = isCustomRange ? "day" : dimension;
            Map<String, AlarmDailyStatVO> compareBatch = batchCompareData(
                    page.getRecords(), regionIds, compareDimension, dateFormat, startDate, endDate, dto.getAlgorithmId(), currentUserId);
            for (AlarmDailyStatVO vo : page.getRecords()) {
                AlarmDailyStatVO cmpVo = compareBatch.get(vo.getStatDate());
                if (cmpVo != null) vo.setCompare(cmpVo.getCompare());
            }
        }
        return page;
    }

    /**
     * 批量预取环比数据：一次查出当前页所有行的对比期汇总
     */
    private Map<String, AlarmDailyStatVO> batchCompareData(
            List<AlarmDailyStatVO> records, List<String> regionIds,
            String dimension, String dateFormat, String rangeStart, String rangeEnd, Integer algorithmId, Long currentUserId) {

        // 收集所有需要查的对比期标签
        Set<String> compareLabels = new HashSet<>();
        for (AlarmDailyStatVO vo : records) {
            String cmpLabel = getCompareLabel(vo.getStatDate(), dimension);
            if (cmpLabel != null) compareLabels.add(cmpLabel);
        }
        if (compareLabels.isEmpty()) return Collections.emptyMap();

        // 找出对比期最早和最晚的日期范围（用于批量查询）
        // 对比期范围可能超出当前范围，需要单独查
        // 简化方案：查当前范围 + 扩展到对比期
        String cmpStartDate = rangeStart;
        String cmpEndDate = rangeEnd;
        DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        LocalDate today = LocalDate.now();

        // 根据维度扩展范围以包含对比期
        switch (dimension) {
            case "day":
                // 对比期是前一天，扩大 startDate 一天
                LocalDate ds = LocalDate.parse(rangeStart, dayFmt).minusDays(1);
                cmpStartDate = ds.format(dayFmt);
                break;
            case "week":
                // 对比期是上周，扩大 startDate 一周
                LocalDate ws = LocalDate.parse(rangeStart, dayFmt).minusWeeks(1);
                cmpStartDate = ws.format(dayFmt);
                break;
            case "year":
                // 对比期是上一年，扩大 startDate 一年
                cmpStartDate = String.valueOf(Integer.parseInt(rangeStart.substring(0, 4)) - 1) + "-01-01";
                break;
            case "month":
                // 对比期是上个月，扩大 startDate 一个月
                YearMonth rmStart = YearMonth.parse(rangeStart.substring(0, 7));
                cmpStartDate = rmStart.minusMonths(1).format(DateTimeFormatter.ofPattern("yyyy-MM")) + "-01";
                break;
        }

        // 一次查出当前范围+对比期的所有汇总
        List<AlarmDailyStatVO> allStats = aiAlarmDailyStatMapper.batchSelectDailyStatList(
                regionIds, cmpStartDate, cmpEndDate, dateFormat, algorithmId, currentUserId);

        // 构建 statLabel → VO 映射
        Map<String, AlarmDailyStatVO> statMap = new HashMap<>();
        if (allStats != null) {
            for (AlarmDailyStatVO s : allStats) {
                statMap.put(s.getStatDate(), s);
            }
        }

        // 为每行构建 DailyCompareVO
        Map<String, AlarmDailyStatVO> result = new HashMap<>();
        for (AlarmDailyStatVO vo : records) {
            String cmpLabel = getCompareLabel(vo.getStatDate(), dimension);
            if (cmpLabel == null) continue;

            AlarmDailyStatVO prev = statMap.get(cmpLabel);
            if (prev == null) continue;

            DailyCompareVO cmp = new DailyCompareVO();
            int curAlarm = vo.getTotalAlarmCount() != null ? vo.getTotalAlarmCount() : 0;
            int preAlarm = prev.getTotalAlarmCount() != null ? prev.getTotalAlarmCount() : 0;
            cmp.setTotalAlarmChange(curAlarm - preAlarm);
            cmp.setTotalAlarmRate(calcRate(curAlarm, preAlarm));

            int curDev = vo.getDeviceCount() != null ? vo.getDeviceCount() : 0;
            int preDev = prev.getDeviceCount() != null ? prev.getDeviceCount() : 0;
            cmp.setDeviceChange(curDev - preDev);
            cmp.setDeviceRate(calcRate(curDev, preDev));

            int curMis = vo.getMisreportCount() != null ? vo.getMisreportCount() : 0;
            int preMis = prev.getMisreportCount() != null ? prev.getMisreportCount() : 0;
            cmp.setMisreportChange(curMis - preMis);
            cmp.setMisreportRateChange(calcRate(curMis, preMis));

            // 将 compare 数据存入一个临时 VO
            AlarmDailyStatVO cmpVo = new AlarmDailyStatVO();
            cmpVo.setCompare(cmp);
            result.put(vo.getStatDate(), cmpVo);
        }
        return result;
    }

    private String getCompareLabel(String statDate, String dimension) {
        if (statDate == null) return null;
        DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        switch (dimension != null ? dimension : "month") {
            case "day":
                return LocalDate.parse(statDate, dayFmt).minusDays(1).format(dayFmt);
            case "week":
                return LocalDate.parse(statDate, dayFmt).minusDays(1).format(dayFmt);
            case "year":
                return String.valueOf(Integer.parseInt(statDate) - 1);
            case "month":
                return YearMonth.parse(statDate).minusMonths(1).format(DateTimeFormatter.ofPattern("yyyy-MM"));
            default:
                return null;
        }
    }

    /**
     * 将 statDate 标签 + dateFormat 转为合法的 DATE 范围 [startDate, endDate]
     * 如 "2026-06" + "%Y-%m" → ["2026-06-01", "2026-06-30"]
     * 如 "2025" + "%Y" → ["2025-01-01", "2025-12-31"]
     * 如 "2026-06-23" + "%Y-%m-%d" → ["2026-06-23", "2026-06-23"]
     */
    private String[] labelToDateRange(String label, String dateFormat) {
        DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        try {
            switch (dateFormat) {
                case "%Y-%m": {
                    YearMonth ym = YearMonth.parse(label);
                    return new String[]{
                            ym.atDay(1).format(dayFmt),
                            ym.atEndOfMonth().format(dayFmt)
                    };
                }
                case "%Y": {
                    int y = Integer.parseInt(label);
                    return new String[]{
                            y + "-01-01",
                            y + "-12-31"
                    };
                }
                case "%Y-%m-%d":
                default:
                    return new String[]{label, label};
            }
        } catch (Exception e) {
            return new String[]{label, label};
        }
    }

    private IPage<AlarmDailyStatVO> getHourlyStatPage(AlarmDailyStatQueryDTO dto, List<String> regionIds, Long currentUserId) {
        List<AlarmDailyStatVO> hourlyList = aiAlarmInfoMapper.selectHourlyStatList(regionIds, dto.getAlgorithmId(), currentUserId);
        if (hourlyList == null) hourlyList = new ArrayList<>();

        if (!hourlyList.isEmpty()) {
            // 批量查所有小时的算法分布（1次SQL替代N次）
            List<Map<String, Object>> batchAlgo = aiAlarmInfoMapper.batchSelectHourlyAlgorithmCounts(regionIds, dto.getAlgorithmId(), currentUserId);
            Map<String, List<AlgorithmCountVO>> algoMap = new HashMap<>();
            if (batchAlgo != null) {
                for (Map<String, Object> row : batchAlgo) {
                    String label = String.valueOf(row.get("statLabel"));
                    algoMap.computeIfAbsent(label, k -> new ArrayList<>());
                    AlgorithmCountVO ac = new AlgorithmCountVO();
                    ac.setAlgorithmName((String) row.get("algorithmName"));
                    ac.setAlarmCount(row.get("alarmCount") != null ? ((Number) row.get("alarmCount")).intValue() : 0);
                    algoMap.get(label).add(ac);
                }
            }
            for (AlarmDailyStatVO vo : hourlyList) {
                vo.setAlgorithmCounts(algoMap.getOrDefault(vo.getStatDate(), new ArrayList<>()));
                calcMisreportRate(vo);
            }
        }

        // 手动分页
        int pageNum = dto.getPageNum() != null ? dto.getPageNum() : 1;
        int pageSize = dto.getPageSize() != null ? dto.getPageSize() : 20;
        int total = hourlyList.size();
        int fromIndex = Math.min((pageNum - 1) * pageSize, total);
        int toIndex = Math.min(fromIndex + pageSize, total);
        List<AlarmDailyStatVO> pageRecords = hourlyList.subList(fromIndex, toIndex);

        Page<AlarmDailyStatVO> page = new Page<>(pageNum, pageSize);
        page.setRecords(pageRecords);
        page.setTotal(total);
        return page;
    }

    private void mergeTodayData(IPage<AlarmDailyStatVO> page, List<String> regionIds,
                                String dimension, String dateFormat, boolean isCustomRange,
                                Integer algorithmId, Long currentUserId, String startDate, String endDate) {
        Map<String, Object> todaySummary = aiAlarmInfoMapper.getTodaySummary(regionIds, algorithmId, currentUserId);
        if (todaySummary == null) return;

        int todayAlarm = toInt(todaySummary, "totalAlarmCount");
        int todayMisreport = toInt(todaySummary, "misreportCount");
        int todayDevice = toInt(todaySummary, "deviceCount");

        // 今日对应的 statDate 标签
        String todayLabel;
        if (isCustomRange) {
            // 自定义日期范围维度为 day，statDate 格式为 yyyy-MM-dd
            todayLabel = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        } else {
            switch (dimension) {
                case "week":  todayLabel = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")); break;
                case "year":  todayLabel = String.valueOf(LocalDate.now().getYear()); break;
                case "month":
                default:     todayLabel = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM")); break;
            }
        }

        // 在已有记录中找今日标签对应的行
        AlarmDailyStatVO todayVo = null;
        for (AlarmDailyStatVO vo : page.getRecords()) {
            if (todayLabel.equals(vo.getStatDate())) {
                todayVo = vo;
                break;
            }
        }

        if (todayVo != null) {
            // 合并到已有行
            todayVo.setTotalAlarmCount((todayVo.getTotalAlarmCount() != null ? todayVo.getTotalAlarmCount() : 0) + todayAlarm);
            todayVo.setMisreportCount((todayVo.getMisreportCount() != null ? todayVo.getMisreportCount() : 0) + todayMisreport);
            // 设备数去重：历史 + 今日 - 重叠（month/year 维度下今日设备可能已在历史统计表中出现）
            int histDevice = todayVo.getDeviceCount() != null ? todayVo.getDeviceCount() : 0;
            Integer overlap = aiAlarmInfoMapper.getTodayOverlapDeviceCount(regionIds, startDate, endDate, currentUserId);
            int overlapCnt = overlap != null ? overlap : 0;
            todayVo.setDeviceCount(histDevice + todayDevice - overlapCnt);
            // 合并算法分布
            List<Map<String, Object>> todayAlgo = aiAlarmInfoMapper.getTodayAlgorithmCount(regionIds, algorithmId, currentUserId);
            if (todayAlgo != null && !todayAlgo.isEmpty()) {
                Map<String, AlgorithmCountVO> algoMap = new LinkedHashMap<>();
                if (todayVo.getAlgorithmCounts() != null) {
                    for (AlgorithmCountVO ac : todayVo.getAlgorithmCounts()) {
                        algoMap.put(ac.getAlgorithmName(), ac);
                    }
                }
                for (Map<String, Object> row : todayAlgo) {
                    String name = (String) row.get("algorithmName");
                    int cnt = row.get("cnt") != null ? ((Number) row.get("cnt")).intValue() : 0;
                    AlgorithmCountVO ac = algoMap.get(name);
                    if (ac != null) {
                        ac.setAlarmCount(ac.getAlarmCount() + cnt);
                    } else {
                        AlgorithmCountVO newAc = new AlgorithmCountVO();
                        newAc.setAlgorithmName(name);
                        newAc.setAlarmCount(cnt);
                        algoMap.put(name, newAc);
                    }
                }
                todayVo.setAlgorithmCounts(new ArrayList<>(algoMap.values()));
            }
            calcMisreportRate(todayVo);
        } else {
            // 没有今日行（如 week 维度今日无统计表数据），追加新行
            AlarmDailyStatVO newVo = new AlarmDailyStatVO();
            newVo.setStatDate(todayLabel);
            newVo.setTotalAlarmCount(todayAlarm);
            newVo.setDeviceCount(todayDevice);
            newVo.setMisreportCount(todayMisreport);

            List<Map<String, Object>> todayAlgo = aiAlarmInfoMapper.getTodayAlgorithmCount(regionIds, algorithmId, currentUserId);
            List<AlgorithmCountVO> algoCounts = new ArrayList<>();
            if (todayAlgo != null) {
                for (Map<String, Object> row : todayAlgo) {
                    AlgorithmCountVO ac = new AlgorithmCountVO();
                    ac.setAlgorithmName((String) row.get("algorithmName"));
                    ac.setAlarmCount(row.get("cnt") != null ? ((Number) row.get("cnt")).intValue() : 0);
                    algoCounts.add(ac);
                }
            }
            newVo.setAlgorithmCounts(algoCounts);
            calcMisreportRate(newVo);

            List<AlarmDailyStatVO> records = new ArrayList<>();
            records.add(newVo);
            records.addAll(page.getRecords());
            page.setRecords(records);
            page.setTotal(page.getTotal() + 1);
            todayVo = newVo;
        }
        // 环比在 mergeTodayData 之后统一由 batchCompareData 计算，这里不重复
    }

    private void calcMisreportRate(AlarmDailyStatVO vo) {
        if (vo.getTotalAlarmCount() != null && vo.getTotalAlarmCount() > 0) {
            int misreport = vo.getMisreportCount() != null ? vo.getMisreportCount() : 0;
            BigDecimal rate = BigDecimal.valueOf(misreport)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(vo.getTotalAlarmCount()), 1, RoundingMode.HALF_UP);
            vo.setMisreportRate(rate.stripTrailingZeros().toPlainString() + "%");
        } else {
            vo.setMisreportCount(vo.getMisreportCount() != null ? vo.getMisreportCount() : 0);
            vo.setMisreportRate("0%");
        }
    }

    @Override
    public void exportDailyStat(AlarmDailyStatQueryDTO dto, HttpServletResponse response, List<String> regionIds, Long currentUserId) {
        dto.setPageNum(1);
        dto.setPageSize(10000);
        IPage<AlarmDailyStatVO> page = getDailyStatPage(dto, regionIds, currentUserId);
        try {
            List<AlarmDailyStatVO> records = page.getRecords();

            // 展平嵌套字段为 EasyExcel 可写格式
            List<List<String>> head = new ArrayList<>();
            head.add(Collections.singletonList("时间"));
            head.add(Collections.singletonList("预警总量"));
            head.add(Collections.singletonList("设备数"));
            head.add(Collections.singletonList("各算法报警数"));
            head.add(Collections.singletonList("误报数"));
            head.add(Collections.singletonList("误报率"));
            head.add(Collections.singletonList("环比总量增减"));
            head.add(Collections.singletonList("环比总量增减率"));
            head.add(Collections.singletonList("环比设备增减"));
            head.add(Collections.singletonList("环比设备增减率"));
            head.add(Collections.singletonList("环比误报增减"));
            head.add(Collections.singletonList("环比误报增减率"));

            List<List<Object>> data = new ArrayList<>();
            for (AlarmDailyStatVO vo : records) {
                List<Object> row = new ArrayList<>();
                row.add(vo.getStatDate());
                row.add(vo.getTotalAlarmCount());
                row.add(vo.getDeviceCount());
                // 算法报警数展平为字符串
                StringBuilder algoStr = new StringBuilder();
                if (vo.getAlgorithmCounts() != null) {
                    for (AlgorithmCountVO ac : vo.getAlgorithmCounts()) {
                        if (algoStr.length() > 0) algoStr.append("; ");
                        algoStr.append(ac.getAlgorithmName()).append(":").append(ac.getAlarmCount());
                    }
                }
                row.add(algoStr.toString());
                row.add(vo.getMisreportCount());
                row.add(vo.getMisreportRate());
                DailyCompareVO cmp = vo.getCompare();
                row.add(cmp != null ? cmp.getTotalAlarmChange() : "");
                row.add(cmp != null ? cmp.getTotalAlarmRate() : "");
                row.add(cmp != null ? cmp.getDeviceChange() : "");
                row.add(cmp != null ? cmp.getDeviceRate() : "");
                row.add(cmp != null ? cmp.getMisreportChange() : "");
                row.add(cmp != null ? cmp.getMisreportRateChange() : "");
                data.add(row);
            }

            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String encodedFileName = URLEncoder.encode(
                    "AI算法报警日报表_" + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()),
                    StandardCharsets.UTF_8.name()).replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=UTF-8''" + encodedFileName + ".xlsx");

            EasyExcel.write(response.getOutputStream())
                    .head(head)
                    .sheet("每日统计")
                    .doWrite(data);
        } catch (IOException e) {
            log.error("导出Excel失败", e);
        }
    }

    // ---- 内部工具 ----

    private String[] resolveDateRangeExcludingToday(String dimension) {
        LocalDate now = LocalDate.now();
        DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String yesterday = now.minusDays(1).format(df);
        String today = now.format(df);
        String startDate;
        switch (dimension) {
            case "day":    startDate = today; break;                // 空范围，统计表不查，只用今日实时
            case "week":   startDate = now.minusDays(6).format(df); break;
            case "year":   startDate = "2000-01-01"; break;          // 全部年份
            case "month":
            default:       startDate = now.withMonth(1).withDayOfMonth(1).format(df); break; // 当年1月
        }
        return new String[]{startDate, yesterday};
    }

    private List<String> generateHourLabels() {
        List<String> labels = new ArrayList<>(24);
        for (int i = 0; i < 24; i++) {
            labels.add(String.format("%02d:00", i));
        }
        return labels;
    }

    private List<AlarmTrendSeriesVO> buildMultiSeriesFromRaw(List<Map<String, Object>> rawList,
                                                              List<String> xAxis,
                                                              boolean isDayDim,
                                                              Integer filterAlgoId) {
        List<AlarmTrendSeriesVO> result = new ArrayList<>();
        if (rawList == null || rawList.isEmpty()) return result;

        // 预建 series，data 初始化与 xAxis 等长的 0 数组
        Map<String, AlarmTrendSeriesVO> seriesMap = new LinkedHashMap<>();
        for (Map<String, Object> row : rawList) {
            Integer algoId = row.get("algorithmId") != null ? ((Number) row.get("algorithmId")).intValue() : null;
            if (filterAlgoId != null && filterAlgoId != 0 && !filterAlgoId.equals(algoId)) continue;

            String algoName = (String) row.get("algorithmName");
            String key = algoName != null ? algoName : "未知";
            seriesMap.computeIfAbsent(key, k -> {
                AlarmTrendSeriesVO s = new AlarmTrendSeriesVO();
                s.setAlgorithmId(algoId);
                s.setAlgorithmName(algoName);
                List<Integer> data = new ArrayList<>(xAxis.size());
                for (int i = 0; i < xAxis.size(); i++) data.add(0);
                s.setData(data);
                return s;
            });
        }

        // 填充数据到对应 xAxis 位置
        for (Map<String, Object> row : rawList) {
            Integer algoId = row.get("algorithmId") != null ? ((Number) row.get("algorithmId")).intValue() : null;
            if (filterAlgoId != null && filterAlgoId != 0 && !filterAlgoId.equals(algoId)) continue;

            String algoName = (String) row.get("algorithmName");
            String key = algoName != null ? algoName : "未知";
            int cnt = row.get("cnt") != null ? ((Number) row.get("cnt")).intValue() : 0;

            int idx = -1;
            if (isDayDim) {
                // hourLabel 是整数 0~23，直接对应 xAxis 索引
                Object hl = row.get("hourLabel");
                if (hl instanceof Number) {
                    idx = ((Number) hl).intValue();
                }
            } else {
                // timeLabel 与 xAxis 标签格式一致，直接查找
                String label = String.valueOf(row.get("timeLabel"));
                idx = xAxis.indexOf(label);
            }

            if (idx >= 0 && idx < xAxis.size()) {
                AlarmTrendSeriesVO series = seriesMap.get(key);
                if (series != null) {
                    // 累加而非覆盖：month/year 维度下今日数据与历史数据可能同属一个 timeLabel
                    int old = series.getData().get(idx);
                    series.getData().set(idx, old + cnt);
                }
            }
        }

        return new ArrayList<>(seriesMap.values());
    }

    private String calcRate(int current, int previous) {
        if (previous == 0) return current > 0 ? "100%" : "0%";
        BigDecimal rate = BigDecimal.valueOf(current - previous)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(previous), 1, RoundingMode.HALF_UP);
        String prefix = current >= previous ? "+" : "";
        return prefix + rate.stripTrailingZeros().toPlainString() + "%";
    }

    private int toInt(Map<String, Object> data, String key) {
        Object val = data != null ? data.get(key) : null;
        if (val instanceof Number) {
            return ((Number) val).intValue();
        }
        return 0;
    }
}
