package com.unicom.role_right_shiro.shiro;

import com.unicom.common.IConstants;
import com.unicom.config.RSAConfig;
import com.unicom.role_right_shiro.shiro.realm.PhoneRealm;
import com.unicom.role_right_shiro.shiro.realm.UserRealm;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.authc.AbstractAuthenticator;
import org.apache.shiro.authc.pam.AtLeastOneSuccessfulStrategy;
import org.apache.shiro.authc.pam.ModularRealmAuthenticator;
import org.apache.shiro.mgt.SessionsSecurityManager;
import org.apache.shiro.realm.Realm;
import org.apache.shiro.session.mgt.SessionManager;
import org.apache.shiro.session.mgt.eis.EnterpriseCacheSessionDAO;
import org.apache.shiro.spring.web.ShiroFilterFactoryBean;
import org.apache.shiro.spring.web.config.DefaultShiroFilterChainDefinition;
import org.apache.shiro.spring.web.config.ShiroFilterChainDefinition;
import org.apache.shiro.subject.Subject;
import org.apache.shiro.web.mgt.DefaultWebSecurityManager;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.aop.framework.autoproxy.DefaultAdvisorAutoProxyCreator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.ModelAttribute;

import javax.annotation.Resource;
import javax.servlet.Filter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author yangpeng
 * @version 创建时间：2020年8月10日 下午12:22:18
 * 类说明:
 */
@MapperScan("com.unicom.role_right_shiro.mapper")
@Configuration
@Slf4j
public class ShiroConfig {

    @Getter
    @Value("${unicom.session.cacheType:local}")
    private String cacheType;

    @Value("${unicom.session.timeOut:30}")
    private long timeOut;

    @Value("${unicom.session.replayTimeOut:120}")
    private long replayTimeOut;

    @Value("${unicom.session.useCookie:true}")
    private Boolean useCookie;

    @Value("${unicom.session.validate:true}")
    private boolean validate;

    @Autowired
    private RedisTemplate redisTemplate;

    @Resource
    private RSAConfig rsaConfig;

    @Bean
    public ShiroFilterChainDefinition shiroFilterChainDefinition() {
        DefaultShiroFilterChainDefinition chainDefinition = new DefaultShiroFilterChainDefinition();
        chainDefinition.addPathDefinition("/logout", "logout");
        chainDefinition.addPathDefinition("/login/logout", "logout");
        chainDefinition.addPathDefinition("/**", "authc"); // all paths are managed via annotations

        // or allow basic authentication, but NOT require it.
        // chainDefinition.addPathDefinition("/**", "authcBasic[permissive]");
        return chainDefinition;
    }

    @Bean("shiroFilterFactoryBean")
    public ShiroFilterFactoryBean factory(SessionsSecurityManager securityManager) {
        ShiroFilterFactoryBean factoryBean = new ShiroFilterFactoryBean();
        factoryBean.setSecurityManager(securityManager);
        // 添加自己的过滤器
        Map<String, Filter> filterMap = new HashMap<>();
        filterMap.put("token", new CustomerTokenFilter(cacheType, replayTimeOut, redisTemplate, validate, rsaConfig.getPrivateKey()));
        factoryBean.setFilters(filterMap);


        factoryBean.setUnauthorizedUrl("/401");

        /*
         * 自定义url规则
         * http://shiro.apache.org/web.html#urls-
         */
        Map<String, String> filterRuleMap = new LinkedHashMap<>();
        // 所有请求通过我们自己的Filter
        filterRuleMap.put("/login/**", "anon");
        filterRuleMap.put("/video/api/play", "anon");
        filterRuleMap.put("/misreport/**", "anon");
        filterRuleMap.put("/openApi/**", "anon");
        filterRuleMap.put("/region/regionTree", "anon");
        filterRuleMap.put("/announcement/publicPreview", "anon");
        filterRuleMap.put("/video/previewQRCode", "anon");
        // === 以下过滤规则暂关闭，下个版本上线后启用 ===
        // Swagger/Knife4j 放行（注释原因：正式环境不开放 Swagger 文档访问，避免接口暴露）
        filterRuleMap.put("/swagger-ui/**", "anon");
        filterRuleMap.put("/swagger-resources/**", "anon");
        filterRuleMap.put("/v3/api-docs/**", "anon");
        filterRuleMap.put("/doc.html", "anon");
        filterRuleMap.put("/webjars/**", "anon");
        filterRuleMap.put("/favicon.ico", "anon");
        // AI 预警市监局推送接口（注释原因：1.8.1 延后子迭代，下个版本上线）
        // filterRuleMap.put("/supervisor/warning/**", "token");
        // filterRuleMap.put("/admin/push-config/**", "token");
        // ==================================================
        //对外放开请求全部
        filterRuleMap.put("/401", "anon");
        filterRuleMap.put("/**", "token");
        factoryBean.setFilterChainDefinitionMap(filterRuleMap);
        return factoryBean;
    }


    @Bean
    public SessionsSecurityManager securityManager(UserRealm userRealm, PhoneRealm phoneRealm, AbstractAuthenticator abstractAuthenticator) {
        DefaultWebSecurityManager securityManager = new DefaultWebSecurityManager();
        List<Realm> realms = new ArrayList<>();
        realms.add(userRealm);
        realms.add(phoneRealm);
        securityManager.setRealms(realms);
        //自定义的shiro session 缓存管理器
        securityManager.setSessionManager(sessionManager());
        //认证器
        securityManager.setAuthenticator(abstractAuthenticator);
        return securityManager;
    }

    @Bean
    public DefaultAdvisorAutoProxyCreator defaultAdvisorAutoProxyCreator() {
        DefaultAdvisorAutoProxyCreator defaultAdvisorAutoProxyCreator = new DefaultAdvisorAutoProxyCreator();
        defaultAdvisorAutoProxyCreator.setUsePrefix(true);
        return defaultAdvisorAutoProxyCreator;
    }

    /*
     * @Bean public AuthorizationAttributeSourceAdvisor
     * authorizationAttributeSourceAdvisor(SecurityManager manager){
     * AuthorizationAttributeSourceAdvisor advisor = new
     * AuthorizationAttributeSourceAdvisor();
     * advisor.setSecurityManager((org.apache.shiro.mgt.SecurityManager) manager);
     * return advisor; }
     */


    @Bean
    public UserRealm userRealm() {
        return new UserRealm();
    }

    @Bean
    public PhoneRealm phoneRealm() {
        return new PhoneRealm();

    }


    @ModelAttribute(name = "subject")
    public Subject subject() {
        return SecurityUtils.getSubject();
    }


    /**
     * 自定义的 shiro session 缓存管理器，用于跨域等情况下使用 token 进行验证，不依赖于sessionId
     *
     * @return
     */
    @Bean
    public SessionManager sessionManager() {
        //将我们继承后重写的shiro session 注册
        ShiroSession shiroSession = new ShiroSession(rsaConfig.getPrivateKey());
        // shiroSession.setGlobalSessionTimeout(MILLIS_PER_MINUTE * 2);
        //session存储
        shiroSession.setGlobalSessionTimeout(1000 * timeOut);

        //是否使用cookie

        shiroSession.setSessionIdCookieEnabled(useCookie);
        if (IConstants.CACHE_REDIS.equals(cacheType)) {
            log.info("使用redis 作为session 存储");
            RedisSessionDao redisSessionDao = new RedisSessionDao();
            redisSessionDao.setExpireTime(timeOut);
            redisSessionDao.setRedisTemplate(redisTemplate);
            redisSessionDao.setSessionIdGenerator(new CustomerSessionUUID());
            shiroSession.setSessionDAO(redisSessionDao);
        } else {
            log.info("使用内存 作为session 存储");
            shiroSession.setSessionDAO(new EnterpriseCacheSessionDAO());
        }
        return shiroSession;
    }


    /**
     * 认证器
     */
    @Bean
    public AbstractAuthenticator abstractAuthenticator(UserRealm userRealm, PhoneRealm phoneRealm) {
        // 自定义模块化认证器，用于解决多realm抛出异常问题
        ModularRealmAuthenticator authenticator = new CustomModularRealmAuthenticator();
        // 认证策略：AtLeastOneSuccessfulStrategy(默认)，AllSuccessfulStrategy，FirstSuccessfulStrategy
        authenticator.setAuthenticationStrategy(new AtLeastOneSuccessfulStrategy());
        // 加入realms
        List<Realm> realms = new ArrayList<>();
        realms.add(userRealm);
        realms.add(phoneRealm);
        authenticator.setRealms(realms);
        return authenticator;
    }
}
