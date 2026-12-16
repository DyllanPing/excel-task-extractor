package com.unicom.role_right_shiro.shiro.token;

import lombok.Getter;
import lombok.Setter;
import org.apache.shiro.authc.UsernamePasswordToken;

import java.io.Serializable;


@Getter
@Setter
public class UserPhoneToken extends UsernamePasswordToken implements Serializable {
    private static final long UID = 58468871132784L;

    private String phoneNumber;

    public UserPhoneToken(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    @Override
    public String getPrincipal() {
        return this.phoneNumber;
    }

    @Override
    public Object getCredentials() {
        return phoneNumber;
    }


}
