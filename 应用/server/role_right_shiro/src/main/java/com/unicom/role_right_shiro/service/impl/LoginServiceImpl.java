package com.unicom.role_right_shiro.service.impl;

import com.alibaba.fastjson2.JSON;
import com.unicom.common.CacheNames;
import com.unicom.common.IConstants;
import com.unicom.config.RSAConfig;
import com.unicom.enums.OnlineStatusEnums;
import com.unicom.handler.LoginServiceException;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.service.LoginService;
import com.unicom.role_right_shiro.service.LoginAuditContext;
import com.unicom.role_right_shiro.service.LoginAuditLogService;
import com.unicom.role_right_shiro.shiro.token.UserPhoneToken;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.SecretVO;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.RSAEncrypt;
import com.unicom.utils.RedisComponent;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.authc.IncorrectCredentialsException;
import org.apache.shiro.authc.UsernamePasswordToken;
import org.apache.shiro.session.Session;
import org.apache.shiro.subject.Subject;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class LoginServiceImpl implements LoginService {

    /**
     * appKey 密钥缓存key前缀
     */
    private static final String HMAC_SECRET_CACHE_KEY_PREFIX = "hmac_secret:";

    /**
     * appKey 密钥缓存过期时间(秒)
     */
    private static final long HMAC_SECRET_CACHE_EXPIRE_SECONDS = 1800L;

    @Resource
    private RedisComponent redisUtil;

    @Resource
    private UserMapper userMapper;

    @Resource
    private RSAConfig rsaConfig;

    @Resource
    private LoginAuditLogService loginAuditLogService;

    /**
     * 登录
     */
    @Override
    public String loginCaptcha(String username, String password) {
        return loginCaptcha(username, password, null);
    }

    @Override
    public String loginCaptcha(String username, String password, LoginAuditContext auditContext) {
//        String loginErrorTimesMemory = "LOGIN_ERROR_TIMES_" + username;
//        int errorTimes = 0;
//        if (redisUtil.get(loginErrorTimesMemory) != null) {
//            errorTimes = Integer.parseInt(redisUtil.get(loginErrorTimesMemory).toString());
//        }
//        //最多登录失败次数
//        if (errorTimes == 5) {
//            long minutes = ((redisUtil.getExpire(loginErrorTimesMemory) - 1) / 60 + 1);
//            throw new ServiceException("登录错误次数过多，请" + minutes + "分钟后重试");
//        }
        //验证账号密码是否正确，统一处理异常
        UsernamePasswordToken token = new UsernamePasswordToken(AesEncryptUtil.aesEncrypt(username), password);
        try {
            String tokenStr = getToken(token, auditContext);
//            redisUtil.set(loginErrorTimesMemory, 0);
            return tokenStr;
        } catch (IncorrectCredentialsException e) {
            //锁定时间（秒）
//            redisUtil.set(loginErrorTimesMemory, errorTimes + 1, 600);
            throw new ServiceException(IConstants.LOGIN_ERROR_MESSAGE);
        }
    }

    @Override
    public String getToken(UsernamePasswordToken token) {
        return getToken(token, null);
    }

    @Override
    public String getToken(UsernamePasswordToken token, LoginAuditContext auditContext) {
        Subject subject = SecurityUtils.getSubject(); // 获取当前主体
        subject.login(token);
        if (auditContext != null) {
            Object sessionUser = subject.getSession().getAttribute(IConstants.SESSION_USER_INFO);
            Long userId = sessionUser instanceof UserInfo ? ((UserInfo) sessionUser).getId()
                    : sessionUser instanceof UserEntity ? ((UserEntity) sessionUser).getId() : null;
            if (userId != null) {
                loginAuditLogService.record(userId, "login", auditContext.getClientType(), auditContext.getIp());
            }
        }
        Session session = SecurityUtils.getSubject().getSession();
        String id = session.getId().toString();
        return AesEncryptUtil.aesEncrypt(id);
    }

    @Override
    public String loginByPhone(String phoneNumber) {
        return loginByPhone(phoneNumber, null);
    }

    @Override
    public String loginByPhone(String phoneNumber, LoginAuditContext auditContext) {
        UserPhoneToken token = new UserPhoneToken(phoneNumber);
        return getToken(token, auditContext);
    }

    /**
     * 获取权限信息
     */
    @Override
    public UserInfo getInfo() {
        UserInfo user = SessionUserUtils.getUser();
        UserEntity userEntity = userMapper.getById(user.getId());
        BeanUtils.copyProperties(userEntity, user);
        Session session = SecurityUtils.getSubject().getSession();
        session.setAttribute(IConstants.SESSION_USER_INFO, user);
        Map<String, Object> map = new HashMap<>();
        map.put("onlineStatus", OnlineStatusEnums.toLMap());
        user.setUsername(RSAEncrypt.encrypt(AesEncryptUtil.aesDecrypt(user.getUsername())));
        user.setDict(map);
        // 区县管理员：is_city_account=1 且 region_id 后两位不为00，设为2
        if (user.getIsCityAccount() != null && user.getIsCityAccount() == 1
                && user.getRegionId() != null && user.getRegionId().length() >= 2
                && !"00".equals(user.getRegionId().substring(user.getRegionId().length() - 2))) {
            user.setIsCityAccount(2);
        }
        return user;
    }

    @Override
    public void captchaCheck(String key, String captcha) {
        Object validateCode = redisUtil.get(CacheNames.CAPTCHA_KEY + key);
        if (StringUtils.isAllBlank(key) || StringUtils.isAllBlank(captcha) || validateCode == null) {
            throw new ServiceException("验证码已失效");
        }
        if (!captcha.equals(validateCode)) {
            redisUtil.del(CacheNames.CAPTCHA_KEY + key);
            throw new ServiceException(IConstants.ERROR_PHONE_CODE);
        }
        redisUtil.del(CacheNames.CAPTCHA_KEY + key);
    }

    @Override
    public String getAppUrl() {
        return userMapper.getAppUrl();
    }

    @Override
    public List<String> getKeys() {
        return userMapper.getKeys();
    }

    @Override
    public SecretVO getHmacSecret(String appKey) {
        if (StringUtils.isBlank(appKey)) {
            return null;
        }
        String cacheKey = HMAC_SECRET_CACHE_KEY_PREFIX + appKey;
        try {
            Object cached = redisUtil.get(cacheKey);
            if (cached != null) {
                return JSON.parseObject(cached.toString(), SecretVO.class);
            }
        } catch (Exception e) {
            log.warn("读取appKey密钥缓存失败, appKey={}", appKey, e);
        }
        SecretVO secret = userMapper.getHmacSecret(appKey);
        if (secret != null) {
            try {
                redisUtil.set(cacheKey, JSON.toJSONString(secret), HMAC_SECRET_CACHE_EXPIRE_SECONDS);
            } catch (Exception e) {
                log.warn("写入appKey密钥缓存失败, appKey={}", appKey, e);
            }
        }
        return secret;
    }

    @Override
    public Map<String, Object> getNewVersion() {
        return userMapper.getNewVersion();
    }
}
