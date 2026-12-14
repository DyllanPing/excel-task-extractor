package com.unicom.role_right_shiro.service;

public interface LoginAuditLogService {
    void record(Long userId, String eventType, String clientType, String ip);
}
