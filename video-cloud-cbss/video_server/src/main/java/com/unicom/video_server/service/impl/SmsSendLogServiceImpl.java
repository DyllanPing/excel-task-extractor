package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.utils.SmsSendEvent;
import com.unicom.video_server.entity.SmsSendLogEntity;
import com.unicom.video_server.mapper.SmsSendLogMapper;
import com.unicom.video_server.service.SmsSendLogService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SmsSendLogServiceImpl extends ServiceImpl<SmsSendLogMapper, SmsSendLogEntity>
        implements SmsSendLogService {

    @Override
    @EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void record(SmsSendEvent event) {
        // 短信已调用网关，记录独立提交，不随调用方事务回滚；异常交给发送端隔离。
        SmsSendLogEntity entity = new SmsSendLogEntity();
        entity.setReceiver(event.getReceiver());
        entity.setTemplateId(event.getTemplateId());
        entity.setSendTime(event.getSendTime());
        entity.setSendStatus(event.getSendStatus());
        entity.setResultCode(event.getResultCode());
        if (!save(entity)) {
            throw new IllegalStateException("短信发送记录写入失败");
        }
    }
}
