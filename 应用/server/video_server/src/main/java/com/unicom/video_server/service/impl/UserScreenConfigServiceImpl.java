package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.entity.UserScreenConfigEntity;
import com.unicom.video_server.mapper.UserScreenConfigMapper;
import com.unicom.video_server.service.UserScreenConfigService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserScreenConfigServiceImpl extends ServiceImpl<UserScreenConfigMapper, UserScreenConfigEntity> implements UserScreenConfigService {

    @Override
    public UserScreenConfigEntity getByUserId(Long userId) {
        LambdaQueryWrapper<UserScreenConfigEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserScreenConfigEntity::getUserId, userId);
        return baseMapper.selectOne(wrapper);
    }

    @Override
    public void saveOrUpdate(Long userId, Integer videoGridCount, Integer pollingEnabled) {
        UserScreenConfigEntity existing = getByUserId(userId);
        if (existing != null) {
            existing.setVideoGridCount(videoGridCount);
            existing.setPollingEnabled(pollingEnabled);
            baseMapper.updateById(existing);
        } else {
            UserScreenConfigEntity entity = new UserScreenConfigEntity();
            entity.setUserId(userId);
            entity.setVideoGridCount(videoGridCount);
            entity.setPollingEnabled(pollingEnabled);
            baseMapper.insert(entity);
        }
    }
}
