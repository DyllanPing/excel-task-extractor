package com.unicom.video_server.service;

import com.unicom.video_server.vo.UserInspectionRoleVO;

import java.util.List;

public interface IdentityService {

    /**
     * 获取当前用户的所有身份列表
     */
    List<UserInspectionRoleVO> listIdentities();

    /**
     * 切换当前身份
     */
    UserInspectionRoleVO switchIdentity(Long roleRecordId);

    /**
     * 获取当前用户的巡店管理员身份列表（仅 admin）
     */
    List<UserInspectionRoleVO> listAdminIdentities();

    /**
     * 校验门店员工切换门店是否有未处理工单
     */
    boolean checkStoreSwitch(Long userId, Long storeId);
}
