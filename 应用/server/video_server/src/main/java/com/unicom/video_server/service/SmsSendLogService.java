package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.utils.SmsSendEvent;
import com.unicom.video_server.entity.SmsSendLogEntity;

public interface SmsSendLogService extends IService<SmsSendLogEntity> {
    void record(SmsSendEvent event);
}
