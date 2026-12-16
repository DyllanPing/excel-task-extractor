package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.entity.UserScreenConfigEntity;

public interface UserScreenConfigService extends IService<UserScreenConfigEntity> {

    UserScreenConfigEntity getByUserId(Long userId);

    void saveOrUpdate(Long userId, Integer videoGridCount, Integer pollingEnabled);
}
