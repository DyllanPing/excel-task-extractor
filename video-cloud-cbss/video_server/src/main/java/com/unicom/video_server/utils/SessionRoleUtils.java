package com.unicom.video_server.utils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.video_server.entity.UserInspectionRoleEntity;
import com.unicom.video_server.mapper.UserInspectionRoleMapper;
import org.apache.shiro.SecurityUtils;

/**
 * 身份切换后的角色上下文工具，解决多企业多角色数据隔离问题。
 *
 * 使用方式：
 * 1. switchIdentity 时调用 setRoleContext() 将当前角色的 enterpriseId/role/storeId 写入 session
 * 2. 所有需要按 enterpriseId 隔离数据的查询，统一调用 getCurrentEnterpriseId()
 *    - 若已切换身份：返回角色的 enterpriseId
 *    - 若未切换：返回当前登录用户的 enterpriseId
 */
public class SessionRoleUtils {

    private static final String SESSION_KEY = "INSPECTION_ROLE_CTX";

    private SessionRoleUtils() {}

    public static void setRoleContext(Long enterpriseId, String role, Long storeId) {
        SecurityUtils.getSubject().getSession().setAttribute(SESSION_KEY,
                new RoleContext(enterpriseId, role, storeId));
    }

    /**
     * 获取当前生效的 enterpriseId，用于数据隔离查询。
     */
    public static Long getCurrentEnterpriseId() {
        RoleContext ctx = getRoleContext();
        if (ctx != null) return ctx.enterpriseId;
        // 未切换身份时，从 user_inspection_role 表查当前用户的 enterpriseId
        Long userId = SessionUserUtils.getUser().getId();
        UserInspectionRoleMapper mapper = SpringUtil.getBean(UserInspectionRoleMapper.class);
        UserInspectionRoleEntity role = mapper.selectOne(
                new LambdaQueryWrapper<UserInspectionRoleEntity>()
                        .eq(UserInspectionRoleEntity::getUserId, userId)
                        .last("LIMIT 1"));
        return role != null ? role.getEnterpriseId() : null;
    }

    /**
     * 获取当前生效的角色（inspector/store_manager/admin），用于权限判断。
     */
    public static String getCurrentRole() {
        RoleContext ctx = getRoleContext();
        if (ctx != null) return ctx.role;
        // 未切换身份时，从 user_inspection_role 表查默认角色
        return queryDefaultRole();
    }

    /**
     * 获取当前生效的 storeId（门店员工才有值）。
     */
    public static Long getCurrentStoreId() {
        RoleContext ctx = getRoleContext();
        if (ctx != null) return ctx.storeId;
        // 未切换身份时，从 user_inspection_role 表查默认角色
        UserInspectionRoleMapper mapper = SpringUtil.getBean(UserInspectionRoleMapper.class);
        UserInspectionRoleEntity role = mapper.selectOne(
                new LambdaQueryWrapper<UserInspectionRoleEntity>()
                        .eq(UserInspectionRoleEntity::getUserId, SessionUserUtils.getUser().getId())
                        .last("LIMIT 1"));
        return role != null ? role.getStoreId() : null;
    }

    /**
     * 获取完整角色上下文，可能为 null。
     */
    public static RoleContext getRoleContext() {
        try {
            Object obj = SecurityUtils.getSubject().getSession().getAttribute(SESSION_KEY);
            return obj instanceof RoleContext ? (RoleContext) obj : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String queryDefaultRole() {
        UserInspectionRoleMapper mapper = SpringUtil.getBean(UserInspectionRoleMapper.class);
        UserInspectionRoleEntity role = mapper.selectOne(
                new LambdaQueryWrapper<UserInspectionRoleEntity>()
                        .eq(UserInspectionRoleEntity::getUserId, SessionUserUtils.getUser().getId())
                        .last("LIMIT 1"));
        return role != null ? role.getInspectionRole() : null;
    }

    public static class RoleContext implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public final Long enterpriseId;
        public final String role;
        public final Long storeId;

        RoleContext(Long enterpriseId, String role, Long storeId) {
            this.enterpriseId = enterpriseId;
            this.role = role;
            this.storeId = storeId;
        }
    }
}
