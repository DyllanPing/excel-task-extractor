package com.unicom.video_server.component;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.unicom.utils.RedisComponent;
import com.unicom.video_server.config.KafkaConfig;
import com.unicom.video_server.dto.AiAlgorithmDTO;
import com.unicom.video_server.entity.AiAlarmInfoEntity;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import com.unicom.video_server.entity.AlarmPushConfigEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.service.AiAlarmInfoService;
import com.unicom.video_server.service.AlarmSmsService;
import com.unicom.video_server.service.AiAlgorithmService;
import com.unicom.video_server.service.AlarmPushConfigService;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.task.AlarmPushAsyncTask;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;


@Slf4j
@Component
public class KafkaClient {

    @Resource
    private KafkaConfig kafkaConfig;

    @Resource
    private EquipmentCameraService equipmentCameraService;

    @Resource
    private AiAlarmInfoService aiAlarmInfoService;

    @Resource
    private AiAlgorithmService aiAlgorithmService;

    @Resource
    private RedisComponent redisComponent;

    @Resource
    private AlarmSmsService alarmSmsService;

    // === AI 预警推送市监局相关字段（v1.8.1 延后子迭代），下个版本上线，暂关闭 ===
    // 注释原因：triggerAlarmPush() 方法已注释，字段暂未使用，恢复时取消注释即可
    // @Resource
    // private AlarmPushConfigService alarmPushConfigService;
    //
    // @Resource
    // private AlarmPushAsyncTask alarmPushAsyncTask;
    // ==================================================================

    public KafkaConsumer<String, String> getKafkaConsumer() {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaConfig.getConsumerServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, kafkaConfig.getConsumerGroup());   // 设置消费者组
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "true");    // 设置offset的自动提交
        props.put(ConsumerConfig.AUTO_COMMIT_INTERVAL_MS_CONFIG, "1000");    // 设置offset自动化提交的间隔时间
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);  // 消费者则为反序列化
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");  // earliest:从头开始消费  latest:从尾开始消费

        //ssl加密和认证
        props.put("security.protocol", "SASL_PLAINTEXT");
        props.put("sasl.mechanism", "PLAIN");
        props.put("sasl.jaas.config", "org.apache.kafka.common.security.plain.PlainLoginModule " + "required username=\"" + kafkaConfig.getConsumerUsername() + "\" password=\"" + kafkaConfig.getConsumerPassword() + "\";");
        KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props);
        consumer.subscribe(Collections.singletonList(kafkaConfig.getTopic()));    // 这里需要订阅具体的topic
        return consumer;
    }

    @Async
    public void run() {
        if (!kafkaConfig.isEnabled()) {
            log.info("未开启kafka同步");
            return;
        }
        log.info("开启kafka同步");
        KafkaConsumer<String, String> consumer = this.getKafkaConsumer();
        ConsumerRecords<String, String> consumerRecords;
        while (true) {
            try {
                consumerRecords = consumer.poll(Duration.ofMillis(2000));
                for (ConsumerRecord<String, String> consumerRecord : consumerRecords) {
                    log.info("kafka消息" + consumerRecord.key());
                    if ("aiAlarm".equals(consumerRecord.key())) {
                        Map<String, Object> data = JSON.parseObject(consumerRecord.value(), Map.class);
                        String deviceId = data.get("deviceId").toString();
                        String channelId = data.get("channelId").toString();
                        LambdaQueryWrapper<EquipmentCameraEntity> wrapper = new LambdaQueryWrapper<>();
                        wrapper.eq(EquipmentCameraEntity::getDeviceId, deviceId).eq(EquipmentCameraEntity::getChannelId, channelId)
                                .eq(EquipmentCameraEntity::getDeleteStatus, 0);
                        EquipmentCameraEntity camera = equipmentCameraService.getOne(wrapper);
                        AiAlgorithmDTO aiAlgorithmDTO = aiAlgorithmService.getAiAlgorithmDTO(camera.getId(),data.get("algorithmCode").toString());
                        createAlarm(data, camera, aiAlgorithmDTO);
                    }
                }
            } catch (Exception e) {
                log.info(e.getMessage());
            }
        }
    }

    private void createAlarm(Map<String, Object> data, EquipmentCameraEntity camera, AiAlgorithmDTO algorithmEntity) {
        AiAlarmInfoEntity aiAlarmInfoEntity = new AiAlarmInfoEntity();
        aiAlarmInfoEntity.setEquipmentId(camera.getId());
        aiAlarmInfoEntity.setImageName(data.get("filename").toString());
        aiAlarmInfoEntity.setBucketName(data.get("bucketName").toString());
        aiAlarmInfoEntity.setAlarmTime(LocalDateTime.now());
        aiAlarmInfoEntity.setDeleteStatus(false);
        aiAlarmInfoEntity.setAlgorithmId(algorithmEntity.getId());
        aiAlarmInfoEntity.setUserId(camera.getUserId());

        //如果配置了间隔频率
        if(algorithmEntity.getIsNeedIntervalTime() && algorithmEntity.getFrequency()!=null){
            String key = "alarm_data:"+camera.getId()+"_"+algorithmEntity.getAlgorithmCode();
            if(redisComponent.hasKey(key)){
                Map<String,Object> alarmData = (Map<String, Object>) redisComponent.get("alarm_data:"+camera.getId()+"_"+algorithmEntity.getAlgorithmCode());
                Integer count = Integer.valueOf(alarmData.get("count").toString())+1;
                // 计算时间差
                Duration firstDuration = Duration.between((LocalDateTime)alarmData.get("firstAlarmTime"), aiAlarmInfoEntity.getAlarmTime());
                Duration lastDuration = Duration.between((LocalDateTime)alarmData.get("currentAlarmTime"), aiAlarmInfoEntity.getAlarmTime());
                //这里的判断逻辑目前是：
                //1.计数要大于间隔频次（因为频率固定是1分钟一次，后续可能会调为动态的）并且和第一次告警时间差大于等于间隔时间或者误差范围在5s内
                //2.当前告警时间和上一次告警时间差小于等于 二倍频率（目前固定1分钟）-5s（10s是误差范围）
                if((count.intValue()>algorithmEntity.getFrequency() &&
                        (firstDuration.getSeconds()>=algorithmEntity.getFrequency()*60 || algorithmEntity.getFrequency()*60-firstDuration.getSeconds()<=5))
                    && lastDuration.getSeconds()<=115){
                    //真正存的告警数据
                    //并重置缓存
                    count = 1;
                    alarmData.put("count",count);
                    alarmData.put("firstAlarmTime",aiAlarmInfoEntity.getAlarmTime());
                } else {
                    //和上一次间隔时间>115s了，也要重置
                    if(lastDuration.getSeconds()>115){
                        count = 1;
                        alarmData.put("firstAlarmTime",aiAlarmInfoEntity.getAlarmTime());
                    }
                    alarmData.put("count",count);

                    aiAlarmInfoEntity.setDeleteStatus(true);
                    redisComponent.set(key,alarmData, redisComponent.getExpire(key),TimeUnit.SECONDS);
                }
                alarmData.put("currentAlarmTime",aiAlarmInfoEntity.getAlarmTime());
                redisComponent.set(key,alarmData,algorithmEntity.getFrequency()*60+30,
                        TimeUnit.SECONDS);
            } else {
                Map<String,Object> dataMap = new HashMap<>();
                dataMap.put("count",1);
                dataMap.put("firstAlarmTime",aiAlarmInfoEntity.getAlarmTime());
                dataMap.put("currentAlarmTime",aiAlarmInfoEntity.getAlarmTime());
                aiAlarmInfoEntity.setDeleteStatus(true);
                redisComponent.set(key,dataMap,algorithmEntity.getFrequency()*60+30,
                        TimeUnit.SECONDS);
            }

        }
        boolean saved = aiAlarmInfoService.save(aiAlarmInfoEntity);
        log.info("新增告警");

        if (saved && !aiAlarmInfoEntity.isDeleteStatus()) {
            try {
                alarmSmsService.send(aiAlarmInfoEntity, camera, algorithmEntity);
            } catch (Exception exception) {
                // 异常消息可能含账号或号码，只记录类型，避免泄露接收人。
                log.warn("告警短信任务提交失败，不影响告警 alarmId={}, errorType={}",
                        aiAlarmInfoEntity.getId(), exception.getClass().getSimpleName());
            }
        }

        // === AI 预警推送市监局功能（v1.8.1 延后子迭代），下个版本上线，暂关闭 ===
        // 注释原因：AI 预警推送市监局功能延后至下个版本上线，避免每次告警多一次 DB 查询及触发自动推送
        // if (!aiAlarmInfoEntity.isDeleteStatus()) {
        //     triggerAlarmPush(aiAlarmInfoEntity, algorithmEntity);
        // }
        // ==================================================================

        // === 以下为 AI 预警推送市监局功能（v1.8.1 延后子迭代），下个版本上线，暂关闭 ===
        // 注释原因：功能延后上线，避免影响线上告警链路稳定性
        // private void triggerAlarmPush(AiAlarmInfoEntity alarm, AiAlgorithmDTO algorithmEntity) {
        //     try {
        //         // 设置告警内容
        //         String alarmContent = (algorithmEntity.getAlgorithmName() != null ? algorithmEntity.getAlgorithmName() : "")
        //                 + "告警";
        //         alarm.setAlarmContent(alarmContent);
        //
        //         // 查询设备+算法推送方式配置
        //         AlarmPushConfigEntity config = alarmPushConfigService.getByEquipmentAndAlgorithm(
        //                 alarm.getEquipmentId(), alarm.getAlgorithmId());
        //         int pushMethod = (config != null && config.getPushMethod() != null) ? config.getPushMethod() : 0;
        //         alarm.setPushMethod(pushMethod);
        //
        //         if (pushMethod == 1) {
        //             alarm.setPushStatus(1);
        //             aiAlarmInfoService.updateById(alarm);
        //             alarmPushAsyncTask.pushToSupervisor(alarm.getId());
        //             log.info("AI预警立刻推送触发: alarmId={}, equipmentId={}, algorithmId={}",
        //                     alarm.getId(), alarm.getEquipmentId(), alarm.getAlgorithmId());
        //         } else {
        //             alarm.setPushStatus(0);
        //             aiAlarmInfoService.updateById(alarm);
        //         }
        //     } catch (Exception e) {
        //         log.error("AI预警推送触发异常: alarmId={}", alarm.getId(), e);
        //     }
        // }
        // ==================================================================
    }
}
