package com.unicom.role_right_shiro.service;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class LoginAuditContext {
    private final String clientType;
    private final String ip;
}
