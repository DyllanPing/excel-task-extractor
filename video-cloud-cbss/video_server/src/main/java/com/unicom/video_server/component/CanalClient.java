package com.unicom.video_server.component;

import com.alibaba.otter.canal.client.CanalConnector;
import com.alibaba.otter.canal.client.CanalConnectors;
import com.alibaba.otter.canal.protocol.Message;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.google.protobuf.InvalidProtocolBufferException;
import com.unicom.utils.DateUtil;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.service.EquipmentCameraService;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.exceptions.TooManyResultsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;

import static com.alibaba.otter.canal.protocol.CanalEntry.*;
import static com.alibaba.otter.canal.protocol.CanalEntry.EntryType.TRANSACTIONBEGIN;
import static com.alibaba.otter.canal.protocol.CanalEntry.EntryType.TRANSACTIONEND;

@Slf4j
@Component
public class CanalClient {

    @Value("${canal.enabled}")
    private boolean canalEnable;

    @Value("${canal.ip}")
    private String canalIp;

    @Value("${canal.table}")
    private String canalTable;

    @Resource
    private EquipmentCameraService equipmentCameraService;

    @Resource
    private VideoPlatformComponent videoPlatformComponent;

    @Async
    public void run() {
        if (!canalEnable) {
            log.info("未开启canal同步");
            return;
        }
        log.info("开启canal同步");
        CanalConnector connector = CanalConnectors.newSingleConnector(new InetSocketAddress(canalIp, 11111), "example", "", "");
        while (true) {
            try {
                connector.connect();
                // 监听的表，格式为数据库.表名,数据库.表名
                connector.subscribe(canalTable);
                //回滚到未进行ack的地方，下次fetch的时候，可以从最后一个没有ack的地方开始拿
                connector.rollback();
                while (true) {
                    Message message = connector.getWithoutAck(5); // 获取指定数量的数据
                    //获取批量ID
                    long batchId = message.getId();
                    //获取批量的数量
                    int size = message.getEntries().size();

                    //如果没有数据
                    if (batchId == -1 || size == 0) {
                        Thread.sleep(200);
                    } else {
                        //如果有数据,处理数据
                        printEntry(message.getEntries());
                    }
                    //进行 batch id 的确认。确认之后，小于等于此 batchId 的 Message 都会被确认。
                    connector.ack(batchId);
                }
            } catch (InterruptedException e) {
                log.info(e.getMessage());
                Thread.currentThread().interrupt();
            } finally {
                connector.disconnect();
            }
        }
    }


    /**
     * 打印canal server解析binlog获得的实体类信息
     */
    private void printEntry(List<Entry> entryList) {
        for (Entry entry : entryList) {
            if (entry.getEntryType() == TRANSACTIONBEGIN || entry.getEntryType() == TRANSACTIONEND) {
                //开启/关闭事务的实体类型，跳过
                continue;
            }
            //RowChange对象，包含了一行数据变化的所有特征
            //比如isDdl 是否是ddl变更操作 sql 具体的ddl sql beforeColumns afterColumns 变更前后的数据字段等等
            RowChange rowChange = null;
            try {
                rowChange = RowChange.parseFrom(entry.getStoreValue());
            } catch (InvalidProtocolBufferException e) {
                log.info(e.getMessage());
            }
            assert rowChange != null;
            if (rowChange.getEventType().equals(EventType.INSERT) && "wvp_device_channel".equals(entry.getHeader().getTableName())) {
                for (RowData rowData : rowChange.getRowDatasList()) {
                    register(rowData.getAfterColumnsList());
                }
            } else if ("wvp_device_channel".equals(entry.getHeader().getTableName())) {
                //获取RowChange对象里的每一行数据，打印出来
                for (RowData rowData : rowChange.getRowDatasList()) {
                    syncStatus(rowData.getAfterColumnsList());
                }
            } else if ("wvp_device".equals(entry.getHeader().getTableName())) {
                for (RowData rowData : rowChange.getRowDatasList()) {
                    syncKeepaliveTime(rowData.getAfterColumnsList());
                }
            }
        }
    }


    //同步设备状态
    private void syncStatus(List<Column> columns) {
        String deviceId = null;
        String channelId = null;
        String status = "0";
        boolean isUpdate = false;
        for (Column column : columns) {
            if ("device_id".equals(column.getName())) {
                deviceId = column.getValue();
            }
            if ("channel_id".equals(column.getName())) {
                channelId = column.getValue();
            }
            if ("status".equals(column.getName())) {
                isUpdate = column.getUpdated();
                status = column.getValue();
            }
        }
        if (isUpdate) {
            LambdaUpdateWrapper<EquipmentCameraEntity> wrapper = new LambdaUpdateWrapper<>();
            wrapper.set(EquipmentCameraEntity::getOnline, status)
                    .set(EquipmentCameraEntity::getKeepaliveTime, DateUtil.getCurrentTimeStr(null))
                    .eq(EquipmentCameraEntity::getDeviceId, deviceId)
                    .eq(EquipmentCameraEntity::getChannelId, channelId);
            equipmentCameraService.update(wrapper);
        }
    }

    //同步保活时间
    private void syncKeepaliveTime(List<Column> columns) {
        String deviceId = null;
        String keepaliveTime = null;
        boolean isUpdate = false;
        for (Column column : columns) {
            if ("device_id".equals(column.getName())) {
                deviceId = column.getValue();
            }
            if ("keepalive_time".equals(column.getName())) {
                isUpdate = column.getUpdated();
                keepaliveTime = column.getValue();
            }
        }
        if (isUpdate) {
            LambdaUpdateWrapper<EquipmentCameraEntity> wrapper = new LambdaUpdateWrapper<>();
            wrapper.set(EquipmentCameraEntity::getKeepaliveTime, keepaliveTime)
                    .eq(EquipmentCameraEntity::getOnline, 1)
                    .eq(EquipmentCameraEntity::getDeviceId, deviceId);
            equipmentCameraService.update(wrapper);
        }
    }

    private void register(List<Column> columns) {
        String deviceId = null;
        String channelId = null;
        for (Column column : columns) {
            if ("device_id".equals(column.getName())) {
                deviceId = column.getValue();
            }
            if ("channel_id".equals(column.getName())) {
                channelId = column.getValue();
            }
        }

        LambdaQueryWrapper<EquipmentCameraEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(EquipmentCameraEntity::getDeviceId, deviceId).eq(EquipmentCameraEntity::getChannelId, channelId)
                .eq(EquipmentCameraEntity::getDeleteStatus,0);
        try {
            EquipmentCameraEntity entity = equipmentCameraService.getOne(queryWrapper);
            if (entity != null) {
                //开启云存
                if(equipmentCameraService.setCloudRecord(entity)){
                    entity.setIsSyncCloud(true);
                }
                try {
                    videoPlatformComponent.updateAudio(deviceId, channelId, true);
                } catch (IOException e) {
                    log.error("音频开启失败：" + e.getMessage());
                }
                entity.setOnline(1);
                equipmentCameraService.updateById(entity);
            }
        }catch (RuntimeException e){
            log.error("有设备和通道编号相同的多条设备:{}",channelId);
        }


    }
}
