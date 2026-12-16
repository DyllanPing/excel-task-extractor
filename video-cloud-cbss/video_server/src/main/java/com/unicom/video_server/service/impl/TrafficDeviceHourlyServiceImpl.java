package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.dto.HumanCountResponseDTO;
import com.unicom.video_server.dto.OverlineStatQueryRequestDTO;
import com.unicom.video_server.entity.DeviceEntity;
import com.unicom.video_server.entity.TrafficDeviceHourlyEntity;
import com.unicom.video_server.mapper.DeviceMapper;
import com.unicom.video_server.mapper.TrafficDeviceHourlyMapper;
import com.unicom.video_server.service.DeviceService;
import com.unicom.video_server.service.TrafficDeviceHourlyService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@Service
public class TrafficDeviceHourlyServiceImpl extends ServiceImpl<TrafficDeviceHourlyMapper, TrafficDeviceHourlyEntity> implements TrafficDeviceHourlyService {


    @Resource
    TrafficDeviceHourlyMapper trafficDeviceHourlyMapper;


    @Override
    public HumanCountResponseDTO queryOverlineStat(OverlineStatQueryRequestDTO request) {
        List<HumanCountResponseDTO.QueryTableItem> result = new ArrayList<>();
        // 转换请求的beginTime为LocalDateTime，并使用Asia/Shanghai时区
        LocalDateTime beginDateTime = LocalDateTime.ofEpochSecond(
                        request.getBeginTime(), 0, ZoneOffset.UTC)
                .atZone(ZoneOffset.UTC)
                .withZoneSameInstant(ZoneId.of("Asia/Shanghai"))
                .toLocalDateTime();
        // 根据报表类型确定时间间隔和结束时间
        LocalDateTime endDateTime = null;
        ChronoUnit timeUnit = null;
        int step = 0;
        switch (request.getTableType()) {
            case 0: // 日报表
                endDateTime = beginDateTime.plusDays(1);
                timeUnit = ChronoUnit.HOURS;
                step = 1;
                break;
            case 1: // 周报表
                endDateTime = beginDateTime.plusWeeks(1);
                timeUnit = ChronoUnit.DAYS;
                step = 1;
                break;
            case 2: // 月报表
                endDateTime = beginDateTime.plusMonths(1);
                timeUnit = ChronoUnit.DAYS;
                step = 1;
                break;
            case 3: // 年报表
                endDateTime = beginDateTime.plusYears(1);
                timeUnit = ChronoUnit.MONTHS;
                step = 1;
                break;
            default:
                throw new IllegalArgumentException("不支持的报表类型: " + request.getTableType());
        }
        List<TrafficDeviceHourlyEntity> trafficDataList = trafficDeviceHourlyMapper.selectByCondition(request.getChannelId(),beginDateTime,endDateTime);
// 按时间段分组数据
        Map<String, List<TrafficDeviceHourlyEntity>> groupedData = trafficDataList.stream()
                .collect(Collectors.groupingBy(data -> getTimeGroupKey(data, request.getTableType())));

        // 遍历每个时间段，生成结果项
        LocalDateTime currentTime = beginDateTime;
        while (currentTime.isBefore(endDateTime)) {
            LocalDateTime nextTime = currentTime.plus(step, timeUnit);
            String groupKey = getGroupKey(currentTime, nextTime, request.getTableType());
            List<TrafficDeviceHourlyEntity> dataInPeriod = groupedData.getOrDefault(groupKey, new ArrayList<>());
            // 计算该时间段的总人数
            int totalHumanNum = calculateTotalHumanNum(dataInPeriod, request.getEnterDirection());
            HumanCountResponseDTO.QueryTableItem item = new HumanCountResponseDTO.QueryTableItem();
            item.setStartTime(currentTime.atZone(ZoneId.of("Asia/Shanghai")).toEpochSecond());
            item.setEndTime(nextTime.atZone(ZoneId.of("Asia/Shanghai")).toEpochSecond());
            item.setHumanNum(totalHumanNum);
            result.add(item);
            currentTime = nextTime;
        }
        HumanCountResponseDTO humanCountResponseDTO = new HumanCountResponseDTO();
        humanCountResponseDTO.setQueryTable(result);
        return humanCountResponseDTO;
    }

    private String getTimeGroupKey(TrafficDeviceHourlyEntity data, int tableType) {
        // 将Date类型转换为LocalDateTime
        LocalDateTime startTime = data.getStartTime().toInstant()
                .atZone(ZoneId.of("Asia/Shanghai"))
                .toLocalDateTime();

        switch (tableType) {
            case 0: // 日报表 - 按小时分组
                return startTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH"));
            case 1: // 周报表 - 按天分组
                return startTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            case 2: // 月报表 - 按天分组
                return startTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            case 3: // 年报表 - 按月分组
                return startTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM"));
            default:
                return "";
        }
    }

    private String getGroupKey(LocalDateTime startTime, LocalDateTime endTime, int tableType) {
        switch (tableType) {
            case 0: // 日报表 - 按小时
                return startTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH"));
            case 1: // 周报表 - 按天
                return startTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            case 2: // 月报表 - 按天
                return startTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            case 3: // 年报表 - 按月
                return startTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM"));
            default:
                return "";
        }
    }

    private int calculateTotalHumanNum(List<TrafficDeviceHourlyEntity> dataList, int enterDirection) {
        return dataList.stream()
                .mapToInt(data -> enterDirection == 0 ? data.getInflow() : data.getOutflow())
                .sum();
    }

}
