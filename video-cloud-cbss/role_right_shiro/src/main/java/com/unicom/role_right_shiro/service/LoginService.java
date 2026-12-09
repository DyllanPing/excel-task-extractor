package com.unicom.role_right_shiro.service;

import com.unicom.role_right_shiro.vo.SecretVO;
import com.unicom.role_right_shiro.vo.UserInfo;
import org.apache.shiro.authc.UsernamePasswordToken;

import java.util.List;
import java.util.Map;

/**
 * @author yangpeng
 * @version 创建时间：2020年7月30日 下午12:22:18
 * 类说明:
 */
public interface LoginService {
    String loginCaptcha(String username,String password);

    String loginCaptcha(String username, String password, LoginAuditContext auditContext);

    String getToken(UsernamePasswordToken token);

    String getToken(UsernamePasswordToken token, LoginAuditContext auditContext);

    String loginByPhone(String phoneNumber);

    String loginByPhone(String phoneNumber, LoginAuditContext auditContext);

    UserInfo getInfo();

    void captchaCheck(String key, String captcha);

    String getAppUrl();

    List<String> getKeys();

    SecretVO getHmacSecret(String appKey);

    Map<String,Object> getNewVersion();
}
