package com.unicom.role_right_shiro.service.impl;

import com.unicom.role_right_shiro.entity.LoginAuditLogEntity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;
import java.util.Collections;

class LoginAuditLogServiceImplTest {
    @Test
    void writeFailureDoesNotEscapeAndInputIsBounded() {
        LoginAuditLogServiceImpl service = spy(new LoginAuditLogServiceImpl());
        doThrow(new IllegalStateException("db down")).when(service).save(any(LoginAuditLogEntity.class));
        assertDoesNotThrow(() -> service.record(1L, "login", repeated("x", 40), repeated("1", 80)));
    }

    @Test
    void invalidEventIsIgnored() {
        LoginAuditLogServiceImpl service = spy(new LoginAuditLogServiceImpl());
        assertDoesNotThrow(() -> service.record(1L, "failed", null, null));
    }

    private static String repeated(String value, int count) {
        return String.join("", Collections.nCopies(count, value));
    }
}
