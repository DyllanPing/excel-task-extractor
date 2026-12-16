package com.unicom.handler;

import org.apache.shiro.authc.AuthenticationException;

public class LoginServiceException extends AuthenticationException {
    public LoginServiceException(String msg) {
        super(msg);
    }
}
