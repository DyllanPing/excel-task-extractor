package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.utils.SessionRoleUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/** 巡店上下文必须仍对应有效角色，不能仅信任会话中的身份快照。 */
@Service
public class InspectionAccessService {
    @Resource private UserInspectionRoleMapper roleMapper;
    @Resource private EnterpriseMapper enterpriseMapper;
    @Resource private StoreMapper storeMapper;
    @Resource private StoreDeviceRelationMapper relationMapper;
    @Resource private EquipmentCameraMapper cameraMapper;
    @Resource private EquipmentCameraService cameraService;

    public Long requireRole(boolean submit, boolean admin) {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        String role = SessionRoleUtils.getCurrentRole();
        if (enterpriseId == null || role == null
                || (admin && !"admin".equals(role))
                || (submit && !"admin".equals(role) && !"inspector".equals(role))) {
            throw new ServiceException("无有效巡店权限");
        }
        LambdaQueryWrapper<UserInspectionRoleEntity> query = new LambdaQueryWrapper<UserInspectionRoleEntity>()
                .eq(UserInspectionRoleEntity::getUserId, SessionUserUtils.getUser().getId())
                .eq(UserInspectionRoleEntity::getEnterpriseId, enterpriseId)
                .eq(UserInspectionRoleEntity::getInspectionRole, role);
        if ("store_manager".equals(role)) {
            if (SessionRoleUtils.getCurrentStoreId() == null) throw new ServiceException("无有效门店身份");
            query.eq(UserInspectionRoleEntity::getStoreId, SessionRoleUtils.getCurrentStoreId());
        } else if (!"admin".equals(role) && !"inspector".equals(role)) {
            throw new ServiceException("无有效巡店权限");
        }
        EnterpriseEntity enterprise = enterpriseMapper.selectById(enterpriseId);
        if (roleMapper.selectCount(query) == 0 || enterprise == null || !Integer.valueOf(1).equals(enterprise.getStatus())) {
            throw new ServiceException("巡店身份已失效");
        }
        return enterpriseId;
    }

    public StoreEntity requireStore(Long storeId) {
        Long enterpriseId = requireRole(false, false);
        StoreEntity store = storeId == null ? null : storeMapper.selectById(storeId);
        if (store == null || !Objects.equals(store.getEnterpriseId(), enterpriseId)
                || ("store_manager".equals(SessionRoleUtils.getCurrentRole())
                && !Objects.equals(storeId, SessionRoleUtils.getCurrentStoreId()))) {
            throw new ServiceException("无权访问该门店");
        }
        return store;
    }

    public void lockEnterprise(Long enterpriseId) {
        // ponytail: 同企业模板写入与巡店提交串行；吞吐成为瓶颈时改为模板版本乐观校验。
        if (enterpriseMapper.lockEnterprise(enterpriseId) == null) throw new ServiceException("企业已失效");
    }

    public EquipmentCameraEntity requireCamera(Long storeId, Long equipmentId) {
        requireStore(storeId);
        EquipmentCameraEntity camera = equipmentId == null ? null : cameraMapper.selectById(equipmentId);
        if (camera == null || !Boolean.FALSE.equals(camera.getDeleteStatus())
                || java.util.Arrays.asList(com.unicom.enums.OnlineStatusEnums.UNREGISTER.getCode(),
                com.unicom.enums.OnlineStatusEnums.DEACTIVATE.getCode(),
                com.unicom.enums.OnlineStatusEnums.REGISTERING.getCode()).contains(camera.getOnline())
                || relationMapper.selectCount(new LambdaQueryWrapper<StoreDeviceRelationEntity>()
                .eq(StoreDeviceRelationEntity::getStoreId, storeId)
                .eq(StoreDeviceRelationEntity::getEquipmentId, equipmentId)) == 0) {
            throw new ServiceException("摄像头不存在或未绑定当前门店");
        }
        return cameraService.checkCameraPermission(equipmentId);
    }
}
