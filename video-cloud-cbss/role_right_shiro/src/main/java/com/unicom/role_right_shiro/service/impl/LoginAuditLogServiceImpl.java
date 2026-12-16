package com.unicom.role_right_shiro.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.role_right_shiro.entity.LoginAuditLogEntity;
import com.unicom.role_right_shiro.mapper.LoginAuditLogMapper;
import com.unicom.role_right_shiro.service.LoginAuditLogService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class LoginAuditLogServiceImpl extends ServiceImpl<LoginAuditLogMapper, LoginAuditLogEntity>
        implements LoginAuditLogService {
    private static final String UNKNOWN = "unknown";

    @Override
    public void record(Long userId, String eventType, String clientType, String ip) {
        if (userId == null || !("login".equals(eventType) || "logout".equals(eventType))) {
            return;
        }
        LoginAuditLogEntity entity = new LoginAuditLogEntity();
        entity.setUserId(userId);
        entity.setEventType(eventType);
        entity.setClientType(limit(StringUtils.defaultIfBlank(clientType, UNKNOWN), 32));
        entity.setIp(limit(StringUtils.defaultIfBlank(ip, UNKNOWN), 64));
        try {
            if (!save(entity)) {
                log.warn("登录审计写入失败, userId={}, eventType={}, clientType={}, ip={}",
                        userId, eventType, entity.getClientType(), entity.getIp());
            }
        } catch (Exception e) {
            log.warn("登录审计写入失败, userId={}, eventType={}, clientType={}, ip={}",
                    userId, eventType, entity.getClientType(), entity.getIp(), e);
        }
    }

    private String limit(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
