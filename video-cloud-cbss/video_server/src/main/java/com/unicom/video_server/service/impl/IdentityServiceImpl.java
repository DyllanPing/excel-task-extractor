package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.entity.EnterpriseEntity;
import com.unicom.video_server.entity.StoreEntity;
import com.unicom.video_server.entity.UserInspectionRoleEntity;
import com.unicom.video_server.entity.WorkOrderEntity;
import com.unicom.video_server.mapper.EnterpriseMapper;
import com.unicom.video_server.mapper.StoreMapper;
import com.unicom.video_server.mapper.UserInspectionRoleMapper;
import com.unicom.video_server.mapper.WorkOrderMapper;
import com.unicom.video_server.service.IdentityService;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.vo.UserInspectionRoleVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
public class IdentityServiceImpl implements IdentityService {

    @Resource
    private UserInspectionRoleMapper userInspectionRoleMapper;

    @Resource
    private EnterpriseMapper enterpriseMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private StoreMapper storeMapper;

    @Resource
    private WorkOrderMapper workOrderMapper;

    @Override
    public List<UserInspectionRoleVO> listIdentities() {
        UserInfo user = SessionUserUtils.getUser();
        List<UserInspectionRoleVO> voList = new ArrayList<>();
        boolean hasAdmin = false;

        // 以 user_inspection_role 为主数据源，统一身份记录
        List<UserInspectionRoleEntity> roles = userInspectionRoleMapper.selectList(
                new LambdaQueryWrapper<UserInspectionRoleEntity>()
                        .eq(UserInspectionRoleEntity::getUserId, user.getId()));
        for (UserInspectionRoleEntity role : roles) {
            if ("admin".equals(role.getInspectionRole())) {
                hasAdmin = true;
            }
            UserInspectionRoleVO vo = new UserInspectionRoleVO();
            vo.setId(role.getId());
            vo.setUserId(role.getUserId());
            vo.setEnterpriseId(role.getEnterpriseId());
            vo.setInspectionRole(role.getInspectionRole());
            vo.setStoreId(role.getStoreId());

            // 查询企业名称
            EnterpriseEntity ent = enterpriseMapper.selectById(role.getEnterpriseId());
            if (ent != null) {
                vo.setEnterpriseName(ent.getName());
            }

            // 查询门店名称
            if (role.getStoreId() != null) {
                StoreEntity store = storeMapper.selectById(role.getStoreId());
                if (store != null) {
                    vo.setStoreName(store.getName());
                }
            }

            // 角色名称映射
            switch (role.getInspectionRole()) {
                case "admin":
                    vo.setRoleName("巡店管理员");
                    break;
                case "inspector":
                    vo.setRoleName("巡检员");
                    break;
                case "store_manager":
                    vo.setRoleName("门店员工");
                    break;
                default:
                    vo.setRoleName(role.getInspectionRole());
            }
            voList.add(vo);
        }

        // 兜底：user_inspection_role 中没有 admin 记录，从 enterprise 表补充
        if (!hasAdmin) {
            List<EnterpriseEntity> enterprises = enterpriseMapper.selectList(
                    new LambdaQueryWrapper<EnterpriseEntity>()
                            .eq(EnterpriseEntity::getAdminUserId, user.getId()));
            for (EnterpriseEntity ent : enterprises) {
                UserInspectionRoleVO vo = new UserInspectionRoleVO();
                vo.setId(ent.getId());
                vo.setUserId(user.getId());
                vo.setEnterpriseId(ent.getId());
                vo.setEnterpriseName(ent.getName());
                vo.setInspectionRole("admin");
                vo.setRoleName("巡店管理员");
                voList.add(vo);
            }
        }

        return voList;
    }

    @Override
    public List<UserInspectionRoleVO> listAdminIdentities() {
        return listIdentities().stream()
                .filter(vo -> "admin".equals(vo.getInspectionRole()))
                .collect(java.util.stream.Collectors.toList());
    }

    @Override
    public UserInspectionRoleVO switchIdentity(Long roleRecordId) {
        UserInspectionRoleEntity role = userInspectionRoleMapper.selectById(roleRecordId);
        if (role == null) {
            throw new com.unicom.handler.ServiceException("身份记录不存在");
        }
        UserInfo user = SessionUserUtils.getUser();
        if (!role.getUserId().equals(user.getId())) {
            throw new com.unicom.handler.ServiceException("无权切换该身份");
        }
        // 将角色上下文写入 session
        SessionRoleUtils.setRoleContext(role.getEnterpriseId(), role.getInspectionRole(), role.getStoreId());
        return buildRoleVO(role);
    }

    @Override
    public boolean checkStoreSwitch(Long userId, Long storeId) {
        Integer count = workOrderMapper.selectCount(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getAssigneeId, userId)
                        .eq(WorkOrderEntity::getStoreId, storeId)
                        .in(WorkOrderEntity::getStatus, Arrays.asList("pending_assign", "assigned", "rejected", "processing", "audit")));
        return count == 0;
    }

    private UserInspectionRoleVO buildRoleVO(UserInspectionRoleEntity role) {
        UserInspectionRoleVO vo = new UserInspectionRoleVO();
        vo.setId(role.getId());
        vo.setUserId(role.getUserId());
        vo.setEnterpriseId(role.getEnterpriseId());
        vo.setInspectionRole(role.getInspectionRole());
        vo.setStoreId(role.getStoreId());

        if (role.getStoreId() != null) {
            StoreEntity store = storeMapper.selectById(role.getStoreId());
            if (store != null) {
                vo.setStoreName(store.getName());
            }
        }
        EnterpriseEntity ent = enterpriseMapper.selectById(role.getEnterpriseId());
        if (ent != null) {
            vo.setEnterpriseName(ent.getName());
        }
        switch (role.getInspectionRole()) {
            case "admin": vo.setRoleName("巡店管理员"); break;
            case "inspector": vo.setRoleName("巡检员"); break;
            case "store_manager": vo.setRoleName("门店员工"); break;
        }
        return vo;
    }
}
