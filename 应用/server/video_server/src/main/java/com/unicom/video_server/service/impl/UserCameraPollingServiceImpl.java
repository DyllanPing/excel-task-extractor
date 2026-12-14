package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.entity.UserCameraPollingEntity;
import com.unicom.video_server.mapper.UserCameraPollingMapper;
import com.unicom.video_server.service.UserCameraPollingService;
import org.springframework.stereotype.Service;

@Service
public class UserCameraPollingServiceImpl extends ServiceImpl<UserCameraPollingMapper, UserCameraPollingEntity> implements UserCameraPollingService {

    // 直接继承 ServiceImpl 即获得完整 CRUD 能力
    // 扩展示例：
    // @Override
    // public List<UserCameraPollingEntity> listByUserId(Long userId) {
    //     return baseMapper.selectByUserId(userId);
    // }
}