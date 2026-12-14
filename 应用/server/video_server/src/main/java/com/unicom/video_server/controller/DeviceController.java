package com.unicom.video_server.controller;


import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.HumanCountResponseDTO;
import com.unicom.video_server.dto.OverlineStatQueryRequestDTO;
import com.unicom.video_server.dto.PeopleCountingResponseDTO;
import com.unicom.video_server.dto.HumanCountConfigRequest;
import com.unicom.video_server.component.PlatformServer;
import com.unicom.video_server.service.TrafficDeviceHourlyService;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/device")
@Api(tags = "设备")
@Slf4j
public class DeviceController {
    @Resource
    PlatformServer platformServer;
    @Resource
    TrafficDeviceHourlyService trafficDeviceHourlyService;



    @PostMapping("/configureOverlineStat")
    @Operation(summary = "过线统计参数配置", description = "过线统计参数配置")
    public ResponseResult configureOverlineStat(@RequestParam("channelId") String channelId,@RequestBody HumanCountConfigRequest request) {
        try {
            return platformServer.configureOverlineStat(channelId,request);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @GetMapping("/queryOverlineStat")
    @Operation(summary = "查询过线统计信息", description = "查询过线统计信息")
    public ResponseResult queryOverlineStat(@RequestParam String channelId,                 // 通道号（必选）
                                            @RequestParam(required = false, defaultValue = "1") int timeFlag, // UTC标记位（默认1=UTC）
                                            @RequestParam String startTime, // 新增：开始时
                                            @RequestParam String endTime    // 新增：结束时间
    ) {

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        // 将字符串转换为LocalDateTime对象
        LocalDateTime start = LocalDateTime.parse(startTime, formatter);
        LocalDateTime end = LocalDateTime.parse(endTime, formatter);
        // 计算时间间隔（天数）
        long days = java.time.Duration.between(start, end).toDays();
        Integer tableType;
        Long beginTime;
        // 根据时间间隔调整tableType和beginTime
        if (days <= 1) {
            tableType = 0;
        } else if (days <= 7) {
            tableType = 1;
        } else if (days <= 30) {
            tableType = 2;
        } else {
            tableType = 3;
        }
        // 将开始时间设置为当天0点
        start = start.withHour(0).withMinute(0).withSecond(0);
        beginTime = start.atZone(ZoneId.of("Asia/Shanghai")).toEpochSecond();
        OverlineStatQueryRequestDTO requestDTO = new OverlineStatQueryRequestDTO();
        Integer enterDirection = 0;        // 进入方向（0-顺时针，1-逆时针）
        //通过equipment_camera表channelId对应device的deviceid，获取uuid
        requestDTO.setChannelId(channelId);
        // 填充查询核心参数
        requestDTO.setTableType(tableType);
        requestDTO.setEnterDirection(enterDirection);
        requestDTO.setBeginTime(beginTime);
        requestDTO.setTimeFlag(timeFlag);
        HumanCountResponseDTO inflowList;
        HumanCountResponseDTO outflowList;
        try {
            inflowList = platformServer.queryOverlineStat(requestDTO);
            inflowList.setTotal(inflowList.calculateTotalHumanNum());
            requestDTO.setEnterDirection(1);
            requestDTO.setChannelId(channelId);
            outflowList = platformServer.queryOverlineStat(requestDTO);
            outflowList.setTotal(inflowList.calculateTotalHumanNum());
        } catch (Exception e) {
            log.error("实时人流查询失败：" + e.getMessage());
            requestDTO.setChannelId(channelId);
            inflowList = trafficDeviceHourlyService.queryOverlineStat(requestDTO);
            requestDTO.setEnterDirection(1);
            outflowList = trafficDeviceHourlyService.queryOverlineStat(requestDTO);
            return ResponseResult.success(processData(inflowList,outflowList,tableType));
        }
        return ResponseResult.success(processData(inflowList,outflowList,tableType));
    }



    public static PeopleCountingResponseDTO processData(HumanCountResponseDTO inflowList, HumanCountResponseDTO outflowList, Integer tableType) {
        PeopleCountingResponseDTO finalResponse = new PeopleCountingResponseDTO();

        // 计算总人数和流入人数
        int totalInflow = inflowList.calculateTotalHumanNum();
        int totalOutflow = outflowList.calculateTotalHumanNum();
        int total = totalInflow + totalOutflow;

        finalResponse.setTotal(total);
        finalResponse.setInflow(totalInflow);

        // 提取时间区间和每个时间段的人数
        List<String> xAxisList = new ArrayList<>();
        List<Integer> totalList = new ArrayList<>();
        List<Integer> inflowListData = new ArrayList<>();

        // 根据tableType决定时间格式
        SimpleDateFormat sdf;
        if (tableType != null && tableType == 0) {
            sdf = new SimpleDateFormat("HH:mm"); // 只显示时间部分
        } else {
            sdf = new SimpleDateFormat("yyyy-MM-dd"); // 只显示日期部分
        }

        List<HumanCountResponseDTO.QueryTableItem> inflowQueryTable = inflowList.getQueryTable();
        List<HumanCountResponseDTO.QueryTableItem> outflowQueryTable = outflowList.getQueryTable();

        if (inflowQueryTable != null && outflowQueryTable != null) {
            for (int i = 0; i < Math.max(inflowQueryTable.size(), outflowQueryTable.size()); i++) {
                HumanCountResponseDTO.QueryTableItem inflowItem = i < inflowQueryTable.size() ? inflowQueryTable.get(i) : null;
                HumanCountResponseDTO.QueryTableItem outflowItem = i < outflowQueryTable.size() ? outflowQueryTable.get(i) : null;

                // 提取时间
                long startTime = inflowItem != null ? inflowItem.getStartTime() : outflowItem.getStartTime();
                String time = sdf.format(new Date(startTime * 1000));
                xAxisList.add(time);

                // 计算每个时间段的总人数和流入人数
                int inflow = inflowItem != null ? inflowItem.getHumanNum() : 0;
                int outflow = outflowItem != null ? outflowItem.getHumanNum() : 0;
                int totalPerPeriod = inflow + outflow;

                totalList.add(totalPerPeriod);
                inflowListData.add(inflow);
            }
        }

        finalResponse.setXAxisList(xAxisList);
        finalResponse.setTotalList(totalList);
        finalResponse.setInflowList(inflowListData);

        return finalResponse;
    }

}
