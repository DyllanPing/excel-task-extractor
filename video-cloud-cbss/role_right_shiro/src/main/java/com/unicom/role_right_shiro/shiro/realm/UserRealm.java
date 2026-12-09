package com.unicom.role_right_shiro.shiro.realm;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.unicom.common.IConstants;
import com.unicom.handler.LoginServiceException;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.service.LoginService;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.shiro.token.UserPhoneToken;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.utils.AesEncryptUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.authc.*;
import org.apache.shiro.authc.credential.CredentialsMatcher;
import org.apache.shiro.authz.AuthorizationInfo;
import org.apache.shiro.crypto.hash.SimpleHash;
import org.apache.shiro.realm.AuthorizingRealm;
import org.apache.shiro.subject.PrincipalCollection;
import org.apache.shiro.util.ByteSource;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * @author yangpeng
 * @version 创建时间：2020年7月30日 下午12:22:18
 * 类说明:
 */
@Slf4j
public class UserRealm extends AuthorizingRealm {

    @Resource
    private UserService userService;

    @Resource
    private LoginService loginService;

    /**
     * 授权
     *
     * @param principalCollection
     * @return
     */
    @Override
    protected AuthorizationInfo doGetAuthorizationInfo(PrincipalCollection principalCollection) {
        return null;
    }


    /**
     * 认证
     *
     * @param authenticationToken 主体传过来的认证信息
     * @return
     * @throws AuthenticationException
     */
    @Override
    protected AuthenticationInfo doGetAuthenticationInfo(AuthenticationToken authenticationToken) throws AuthenticationException {
        if (authenticationToken instanceof UserPhoneToken) {
            return null;
        }
        // 1.从主体传过来的认证信息中，获得用户名
        String username = (String) authenticationToken.getPrincipal();
        LambdaQueryWrapper<UserEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserEntity::getUsername, username).eq(UserEntity::isDeleteStatus,0);
        UserEntity user = userService.getOne(wrapper);
        if (user == null) {
            return null;
        }
        String password = user.getPassword();
        if (StringUtils.isBlank(password)) {
            return null;
        }
        if (user.isDeleteStatus()) {
            throw new ServiceException("当前用户无法登录");
        }
        String uuid = user.getSalt();
        if (StringUtils.isBlank(uuid)) {
            return null;
        }
        // 加密盐值
        ByteSource salt = ByteSource.Util.bytes(uuid);
        SimpleAuthenticationInfo authenticationInfo = new SimpleAuthenticationInfo(username, password, salt, this.getName());
        //将user放入session
        SecurityUtils.getSubject().getSession().setAttribute(IConstants.SESSION_USER_INFO, user);
        loginService.getInfo();
        /*
        if (user.getLastTime() == null) {
            if (!SessionUserUtils.isAdmin() && !(user.getIsCityAccount() != null && user.getIsCityAccount() == 1)) {
                throw new LoginServiceException("您的账号已超过30天未登录，请使用手机验证码登录");
            }
        } else {
            LocalDateTime lastLogin = user.getLastTime().toInstant()
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();
            LocalDateTime now = LocalDateTime.now();
            long daysBetween = ChronoUnit.DAYS.between(lastLogin, now);
            if (daysBetween > 30 && !SessionUserUtils.isAdmin() && !(user.getIsCityAccount() != null && user.getIsCityAccount() == 1)) {
                throw new LoginServiceException("您的账号已超过30天未登录，请使用手机验证码登录");
            }
        }
        */
        userService.updateLogin(user.getId(),new Date(),"user");
        return authenticationInfo;
    }


    @Override
    public void setCredentialsMatcher(CredentialsMatcher credentialsMatcher) {
        CredentialsMatcher thisCredentialsMatcher = (token, info) -> {
            UsernamePasswordToken usernamePasswordToken = (UsernamePasswordToken) token;
            // 验证时传递的加密盐
            ByteSource salt = ((SimpleAuthenticationInfo) info).getCredentialsSalt();
            // 登录录入的密码
            String password = new String(usernamePasswordToken.getPassword());
            String hashAlgorithmName = "SHA-1";
            int count = 500;
            Object s = new SimpleHash(hashAlgorithmName, password, salt, count);
            return s.toString().equalsIgnoreCase(info.getCredentials().toString());
        };
        super.setCredentialsMatcher(thisCredentialsMatcher);
    }


}
