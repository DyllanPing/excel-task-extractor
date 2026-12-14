package com.unicom.video_server.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.component.PlatformServer;
import com.unicom.video_server.dto.DevicePointsDTO;
import com.unicom.video_server.dto.HumanCountConfigRequest;
import com.unicom.video_server.dto.HumanCountResponseDTO;
import com.unicom.video_server.dto.OverlineStatQueryRequestDTO;
import com.unicom.video_server.entity.DeviceEntity;
import com.unicom.video_server.entity.TrafficDeviceHourlyEntity;
import com.unicom.video_server.mapper.DeviceMapper;
import com.unicom.video_server.mapper.TrafficDeviceHourlyMapper;
import com.unicom.video_server.service.DeviceService;
import com.unicom.video_server.service.TrafficDeviceHourlyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

import java.net.Socket;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.unicom.video_server.component.PlatformServer.deviceConnections;

@Component
@Slf4j
public class PeopleCountingTask {

    @Resource
    private PlatformServer platformServer;
    @Resource
    private DeviceMapper deviceMapper;
    @Resource
    private TrafficDeviceHourlyService trafficDeviceHourlyService;


    //每天00点02分执行一次,移除180天前的告警信息
    @Scheduled(cron = "0 0 * * * ?")
    public void save() {
        log.info("向摄像头请求人流数据");
        List<DeviceEntity> deviceEntities=deviceMapper.selectList(new LambdaQueryWrapper<>());
        OverlineStatQueryRequestDTO requestDTO = new OverlineStatQueryRequestDTO();
        long currentTime = System.currentTimeMillis() / 1000;
        long beginTime = currentTime - 3600;
        Map<String, String> serialNumberToDeviceIdMap = deviceEntities.stream()
                .collect(Collectors.toMap(
                        DeviceEntity::getSerialNumber,  // 键：serialNumber
                        DeviceEntity::getDeviceId,     // 值：deviceId
                        (existing, replacement) -> existing  // 处理键冲突的策略（保留现有值）
                ));
        //存储添加到数据库的list
        List<TrafficDeviceHourlyEntity> list = new ArrayList<>();
        String channelId;
        //同步配置
        HumanCountConfigRequest humanCountConfigRequest = new HumanCountConfigRequest();
        HumanCountConfigRequest.AlgParams algParams = new HumanCountConfigRequest.AlgParams();
        algParams.setEnable(1);
        HumanCountConfigRequest.RefLine refLine = new HumanCountConfigRequest.RefLine();
        HumanCountConfigRequest.Pos startPoint = new HumanCountConfigRequest.Pos();
        HumanCountConfigRequest.Pos endPoint = new HumanCountConfigRequest.Pos();
        // 使用 Jackson 解析字符串
        ObjectMapper objectMapper = new ObjectMapper();
        List<List<Integer>> pointList;
        List<DevicePointsDTO> devicePoints= deviceMapper.getPoints();
        Map<String, String> devicePointsMap= devicePoints.stream()
                .collect(Collectors.toMap(
                        DevicePointsDTO::getDeviceId,  // 使用 deviceId 作为键
                        DevicePointsDTO::getPoints,    // 使用 points 作为值
                        (existing, replacement) -> replacement  // 处理键冲突的策略（保留后出现的值）
                ));
        for (Map.Entry<String, Socket> entry : deviceConnections.entrySet()) {
            String key = entry.getKey();
            Socket socket = entry.getValue();
            if (socket.isClosed() != true) {
                Integer enterDirection = 0;
                channelId = serialNumberToDeviceIdMap.get(key);// 进入方向（0-顺时针，1-逆时针）
                requestDTO.setChannelId(channelId);
                // 填充查询核心参数
                requestDTO.setTableType(0);
                requestDTO.setEnterDirection(enterDirection);
                requestDTO.setBeginTime(beginTime);
                requestDTO.setTimeFlag(1);
                HumanCountResponseDTO inflowList;
                HumanCountResponseDTO outflowList;
                try {
                    inflowList = platformServer.queryOverlineStat(requestDTO);
                    requestDTO.setEnterDirection(1);
                    requestDTO.setChannelId(channelId);
                    outflowList = platformServer.queryOverlineStat(requestDTO);
                    if(inflowList!=null&&outflowList!=null){
                        if(inflowList.getQueryTable().size()>0 && outflowList.getQueryTable().size()>0){
                           TrafficDeviceHourlyEntity entity = new TrafficDeviceHourlyEntity();
                           entity.setDeviceId(channelId);
                           entity.setStartTime(new Date(inflowList.getQueryTable().get(0).getStartTime()*1000));
                           entity.setEndTime(new Date(inflowList.getQueryTable().get(0).getEndTime()*1000));
                           entity.setInflow(inflowList.getQueryTable().get(0).getHumanNum());
                           entity.setOutflow(outflowList.getQueryTable().get(0).getHumanNum());
                           list.add(entity);
                        }
                    }
                } catch (Exception e) {
                    log.error(e.getMessage(), e);
                    continue;
                }
                if(!devicePointsMap.get(channelId).isEmpty()){
                    log.info("开始同步设置" + channelId);
                    //并同步配置
                    try {
                        pointList = objectMapper.readValue(devicePointsMap.get(channelId), List.class);
                    } catch (JsonProcessingException e) {
                        throw new RuntimeException(e);
                    }
// 提取第一个点作为起点，并进行坐标转换
                    List<Integer> start = pointList.get(0);
                    startPoint.setPosX(convertX(start.get(0)));
                    startPoint.setPosY(convertY(start.get(1)));
// 提取第二个点作为终点，并进行坐标转换
                    List<Integer> end = pointList.get(1);
                    endPoint.setPosX(convertX(end.get(0)));
                    endPoint.setPosY(convertY(end.get(1)));
                    // 设置到 refLine 中
                    refLine.setStartPoint(startPoint);
                    refLine.setEndPoint(endPoint);
                    // 设置到 algParams 中
                    algParams.setRefLine(refLine);
                    // 设置到 humanCountConfigRequest 中
                    humanCountConfigRequest.setAlgParams(algParams);
                    try {
                        platformServer.configureOverlineStat(channelId,humanCountConfigRequest);
                        log.info("同步设置完成" + channelId);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }
            }
        }
        if(list.size()>0){
            trafficDeviceHourlyService.saveBatch(list);
        }
        log.info("成功摄像头请求人流数据");
    }

    private int convertX(int x) {
        return (int) Math.round((x / 1920.0) * 352);
    }
    private int convertY(int y) {
        return (int) Math.round((y / 1080.0) * 288);
    }
}
