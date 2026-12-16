package com.unicom.role_right_shiro.shiro.realm;

import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.service.LoginService;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.shiro.token.UserPhoneToken;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.authc.AuthenticationException;
import org.apache.shiro.authc.AuthenticationInfo;
import org.apache.shiro.authc.AuthenticationToken;
import org.apache.shiro.authc.SimpleAuthenticationInfo;
import org.apache.shiro.authc.credential.CredentialsMatcher;
import org.apache.shiro.authz.AuthorizationInfo;
import org.apache.shiro.realm.AuthorizingRealm;
import org.apache.shiro.subject.PrincipalCollection;

import javax.annotation.Resource;
import java.util.Date;

public class PhoneRealm extends AuthorizingRealm {

    @Resource
    private UserService userService;

    @Resource
    private LoginService loginService;

    @Override
    protected AuthorizationInfo doGetAuthorizationInfo(PrincipalCollection principals) {
        return null;
    }

    @Override
    protected AuthenticationInfo doGetAuthenticationInfo(AuthenticationToken authenticationToken) throws AuthenticationException {
        if (authenticationToken instanceof UserPhoneToken) {
            UserPhoneToken token = (UserPhoneToken) authenticationToken;
            String phone = token.getPrincipal();
            UserEntity user = userService.getByUsername(phone);
            if (user == null)
                return null;
            SimpleAuthenticationInfo authenticationInfo = new SimpleAuthenticationInfo(user, phone, this.getName());
            SecurityUtils.getSubject().getSession().setAttribute(IConstants.SESSION_USER_INFO, user);
            loginService.getInfo();
            userService.updateLogin(user.getId(),new Date(),"phone");
            return authenticationInfo;
        }
        return null;
    }

    @Override
    public boolean supports(AuthenticationToken token) {
        return true;
    }

    @Override
    public void setCredentialsMatcher(CredentialsMatcher credentialsMatcher) {
        CredentialsMatcher thisCredentialsMatcher = (token, info) -> true;
        super.setCredentialsMatcher(thisCredentialsMatcher);
    }
}
