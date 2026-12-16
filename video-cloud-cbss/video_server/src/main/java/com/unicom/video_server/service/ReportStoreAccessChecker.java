package com.unicom.video_server.service;

import com.unicom.common.IConstants;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.entity.StoreEntity;
import com.unicom.video_server.utils.SessionRoleUtils;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 经营报表门店数据权限校验。
 *
 * 规则（与 P1 客流查询一致）：
 * 1. 平台管理员放行；
 * 2. 地市/区县账号按区域前缀匹配门店 region_id；
 * 3. 企业用户按 store.enterprise_id；门店员工仅限本门店。
 *
 * 越权一律拒绝，不回退为全部门店。
 */
@Component
public class ReportStoreAccessChecker {

    @Resource
    private StoreService storeService;

    @Resource
    private RegionService regionService;

    public void check(Long storeId) {
        StoreEntity store = storeService.getById(storeId);
        if (store == null) {
            throw new ServiceException("门店不存在");
        }
        if (SessionUserUtils.isAdmin()) {
            return;
        }
        UserInfo user = SessionUserUtils.getUser();
        Integer isCityAccount = user.getIsCityAccount();
        if (isCityAccount != null && (isCityAccount == 1 || isCityAccount == 2)
                && user.getRegionId() != null) {
            if (store.getRegionId() == null) {
                throw new ServiceException(IConstants.NO_PERMISSION);
            }
            String storeRegion = String.valueOf(store.getRegionId());
            boolean matched = regionService.getRegionIdVariantsForMatch(user.getRegionId()).stream()
                    .anyMatch(regionId -> storeRegion.equals(regionId) || storeRegion.startsWith(regionId));
            if (!matched) {
                throw new ServiceException(IConstants.NO_PERMISSION);
            }
            return;
        }
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        if (enterpriseId != null && enterpriseId.equals(store.getEnterpriseId())) {
            if ("store_manager".equals(SessionRoleUtils.getCurrentRole())
                    && !Objects.equals(storeId, SessionRoleUtils.getCurrentStoreId())) {
                throw new ServiceException(IConstants.NO_PERMISSION);
            }
            return;
        }
        if (Objects.equals(user.getId(), store.getEnterpriseId())) {
            return;
        }
        throw new ServiceException(IConstants.NO_PERMISSION);
    }

    /**
     * 不抛异常的可访问性判断，供店铺对比等需要“返回空集 + forbidden”的场景使用。
     */
    public boolean canAccess(Long storeId) {
        try {
            check(storeId);
            return true;
        } catch (ServiceException e) {
            return false;
        }
    }
}
