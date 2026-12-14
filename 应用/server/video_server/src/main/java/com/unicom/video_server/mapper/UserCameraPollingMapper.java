package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.UserCameraPollingEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserCameraPollingMapper extends BaseMapper<UserCameraPollingEntity> {
    // 无需手动编写基础方法，BaseMapper 已提供 CRUD 操作
    // 例如：selectById(), insert(), updateById(), deleteById()
}