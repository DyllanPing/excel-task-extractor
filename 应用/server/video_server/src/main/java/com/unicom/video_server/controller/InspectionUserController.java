package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.uuid.Generators;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.InspectionUserSaveDTO;
import com.unicom.video_server.dto.InspectionUserUpdateDTO;
import com.unicom.video_server.entity.EnterpriseEntity;
import com.unicom.video_server.entity.StoreEntity;
import com.unicom.video_server.entity.UserInspectionRoleEntity;
import com.unicom.video_server.entity.WorkOrderEntity;
import com.unicom.video_server.mapper.EnterpriseMapper;
import com.unicom.video_server.mapper.StoreMapper;
import com.unicom.video_server.mapper.UserInspectionRoleMapper;
import com.unicom.video_server.mapper.WorkOrderMapper;
import com.unicom.video_server.utils.EnhancedPasswordGenerator;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.vo.UserInspectionRoleVO;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.apache.shiro.crypto.hash.SimpleHash;
import org.apache.shiro.util.ByteSource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@Api(tags = "巡店用户管理")
@RestController
@RequestMapping("/inspectionUser")
public class InspectionUserController {

    @Resource
    private UserInspectionRoleMapper userInspectionRoleMapper;

    @Resource
    private EnterpriseMapper enterpriseMapper;

    @Resource
    private StoreMapper storeMapper;

    @Resource
    private com.unicom.role_right_shiro.service.UserService userService;

    @Resource
    private com.unicom.role_right_shiro.mapper.UserMapper userMapper;

    @Resource
    private WorkOrderMapper workOrderMapper;

    @GetMapping("/dict")
    @Operation(summary = "获取字典列表（默认巡店角色，可传其他typeCode）")
    public ResponseResult<List<Map<String, String>>> roleDict(@RequestParam(defaultValue = "inspectionRole") String typeCode) {
        List<Map<String, String>> dict = userMapper.getDictByTypeCode(typeCode);
        return ResponseResult.success(dict);
    }

    @GetMapping("/page")
    @Operation(summary = "子账号列表（按用户聚合，门店员工返回关联门店列表）")
    public ResponseResult<Page<UserInspectionRoleVO>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                                            @RequestParam(defaultValue = "10") Integer pageSize,
                                                            @RequestParam(required = false) String inspectionRole,
                                                            @RequestParam(required = false) String keyword) {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        // 1. 查出当前企业下所有非admin角色记录
        LambdaQueryWrapper<UserInspectionRoleEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserInspectionRoleEntity::getEnterpriseId, enterpriseId);
        wrapper.ne(UserInspectionRoleEntity::getInspectionRole, "admin");
        if (inspectionRole != null) {
            wrapper.eq(UserInspectionRoleEntity::getInspectionRole, resolveRoleName(inspectionRole));
        }
        List<UserInspectionRoleEntity> all = userInspectionRoleMapper.selectList(wrapper);

        // 2. 关键字筛选：按手机号或姓名过滤
        if (keyword != null && !keyword.trim().isEmpty()) {
            List<Long> allUserIds = all.stream().map(UserInspectionRoleEntity::getUserId).distinct().collect(Collectors.toList());
            if (!allUserIds.isEmpty()) {
                List<UserEntity> matchedUsers = userMapper.selectBatchIds(allUserIds).stream()
                        .filter(u -> {
                            String phone = "";
                            try { phone = AesEncryptUtil.aesDecrypt(u.getUsername()); } catch (Exception ignored) {}
                            return u.getRealName() != null && u.getRealName().contains(keyword)
                                    || phone.contains(keyword)
                                    || u.getUsername().contains(keyword);
                        })
                        .collect(Collectors.toList());
                Set<Long> matchedUserIds = matchedUsers.stream().map(UserEntity::getId).collect(Collectors.toSet());
                all = all.stream().filter(r -> matchedUserIds.contains(r.getUserId())).collect(Collectors.toList());
            }
        }

        // 3. 按 userId 去重，得到去重后的 userId 列表
        List<Long> distinctUserIds = all.stream()
                .map(UserInspectionRoleEntity::getUserId)
                .distinct()
                .collect(Collectors.toList());

        // 4. 人工分页
        long total = distinctUserIds.size();
        int fromIndex = Math.min((int) ((pageNum - 1) * pageSize), distinctUserIds.size());
        int toIndex = Math.min(fromIndex + pageSize, distinctUserIds.size());
        List<Long> pageUserIds = distinctUserIds.subList(fromIndex, toIndex);

        // 4. 按 userId 批量查出这些用户的所有角色记录
        Map<Long, List<UserInspectionRoleEntity>> grouped = all.stream()
                .filter(r -> pageUserIds.contains(r.getUserId()))
                .collect(Collectors.groupingBy(UserInspectionRoleEntity::getUserId, LinkedHashMap::new, Collectors.toList()));
        List<UserInspectionRoleVO> voRecords = new ArrayList<>();
        for (Long userId : pageUserIds) {
            List<UserInspectionRoleEntity> roles = grouped.get(userId);
            if (roles != null) {
                voRecords.add(toAggregatedVO(roles));
            }
        }

        Page<UserInspectionRoleVO> voPage = new Page<>();
        voPage.setCurrent(pageNum);
        voPage.setSize(pageSize);
        voPage.setTotal(total);
        voPage.setRecords(voRecords);
        return ResponseResult.success(voPage);
    }

    @GetMapping("/listByStore")
    @Operation(summary = "某门店员工列表")
    public ResponseResult<List<UserInspectionRoleVO>> listByStore(@RequestParam Long storeId) {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        List<UserInspectionRoleEntity> roles = userInspectionRoleMapper.selectList(
                new LambdaQueryWrapper<UserInspectionRoleEntity>()
                        .eq(UserInspectionRoleEntity::getEnterpriseId, enterpriseId)
                        .eq(UserInspectionRoleEntity::getStoreId, storeId)
                        .eq(UserInspectionRoleEntity::getInspectionRole, "store_manager"));
        return ResponseResult.success(roles.stream().map(this::toVO).collect(Collectors.toList()));
    }

    @PostMapping("/saveInspector")
    @Operation(summary = "创建巡检员")
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult<UserInspectionRoleVO> saveInspector(@Validated @RequestBody InspectionUserSaveDTO dto) {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        UserEntity userEntity = getOrCreateUser(dto);
        // 同一企业内不能既是巡检员又是门店员工
        UserInspectionRoleEntity existStoreManager = userInspectionRoleMapper.selectOne(
                new LambdaQueryWrapper<UserInspectionRoleEntity>()
                        .eq(UserInspectionRoleEntity::getUserId, userEntity.getId())
                        .eq(UserInspectionRoleEntity::getEnterpriseId, enterpriseId)
                        .eq(UserInspectionRoleEntity::getInspectionRole, "store_manager"));
        if (existStoreManager != null) throw new ServiceException("该用户已是该企业的门店员工，不能同时设为巡检员");

        UserInspectionRoleEntity existRole = userInspectionRoleMapper.selectOne(
                new LambdaQueryWrapper<UserInspectionRoleEntity>()
                        .eq(UserInspectionRoleEntity::getUserId, userEntity.getId())
                        .eq(UserInspectionRoleEntity::getEnterpriseId, enterpriseId)
                        .eq(UserInspectionRoleEntity::getInspectionRole, "inspector"));
        if (existRole != null) throw new ServiceException("该巡检员已存在");

        UserInspectionRoleEntity role = new UserInspectionRoleEntity();
        role.setUserId(userEntity.getId());
        role.setEnterpriseId(enterpriseId);
        role.setInspectionRole("inspector");
        userInspectionRoleMapper.insert(role);
        return ResponseResult.success(toVO(role));
    }

    @PostMapping("/saveStoreManager")
    @Operation(summary = "创建门店员工（支持多门店）")
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult<String> saveStoreManager(@Validated @RequestBody InspectionUserSaveDTO dto) {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        UserEntity userEntity = getOrCreateUser(dto);

        // 同一企业内不能既是巡检员又是门店员工
        UserInspectionRoleEntity existInspector = userInspectionRoleMapper.selectOne(
                new LambdaQueryWrapper<UserInspectionRoleEntity>()
                        .eq(UserInspectionRoleEntity::getUserId, userEntity.getId())
                        .eq(UserInspectionRoleEntity::getEnterpriseId, enterpriseId)
                        .eq(UserInspectionRoleEntity::getInspectionRole, "inspector"));
        if (existInspector != null) throw new ServiceException("该用户已是该企业的巡检员，不能同时设为门店员工");

        // 当前企业内已有门店员工身份，不管哪个门店都提示
        Integer existStoreManagerCount = userInspectionRoleMapper.selectCount(
                new LambdaQueryWrapper<UserInspectionRoleEntity>()
                        .eq(UserInspectionRoleEntity::getUserId, userEntity.getId())
                        .eq(UserInspectionRoleEntity::getEnterpriseId, enterpriseId)
                        .eq(UserInspectionRoleEntity::getInspectionRole, "store_manager"));
        if (existStoreManagerCount > 0) throw new ServiceException("该用户已是该企业的门店员工，请勿重复添加");

        if (dto.getStoreIds() == null || dto.getStoreIds().isEmpty()) {
            throw new ServiceException("请选择至少一个门店");
        }

        for (Long storeId : dto.getStoreIds()) {
            UserInspectionRoleEntity existRole = userInspectionRoleMapper.selectOne(
                    new LambdaQueryWrapper<UserInspectionRoleEntity>()
                            .eq(UserInspectionRoleEntity::getUserId, userEntity.getId())
                            .eq(UserInspectionRoleEntity::getEnterpriseId, enterpriseId)
                            .eq(UserInspectionRoleEntity::getInspectionRole, "store_manager")
                            .eq(UserInspectionRoleEntity::getStoreId, storeId));
            if (existRole != null) {
                throw new ServiceException("该员工已是该门店的员工，请勿重复添加");
            }

            UserInspectionRoleEntity role = new UserInspectionRoleEntity();
            role.setUserId(userEntity.getId());
            role.setEnterpriseId(enterpriseId);
            role.setInspectionRole("store_manager");
            role.setStoreId(storeId);
            userInspectionRoleMapper.insert(role);
        }
        return ResponseResult.success("创建成功");
    }

    @GetMapping("/checkEditable")
    @Operation(summary = "编辑前校验：检查用户是否为管理员")
    public ResponseResult<Map<String, Object>> checkEditable(@RequestParam Long userId) {
        Map<String, Object> result = new HashMap<>();
        // 检查 user_inspection_role 是否有 admin 记录
        Integer adminCount = userInspectionRoleMapper.selectCount(
                new LambdaQueryWrapper<UserInspectionRoleEntity>()
                        .eq(UserInspectionRoleEntity::getUserId, userId)
                        .eq(UserInspectionRoleEntity::getInspectionRole, "admin"));
        if (adminCount > 0) {
            result.put("editable", false);
            result.put("reason", "该用户存在管理员身份，不可编辑");
            return ResponseResult.success(result);
        }
        // 检查是否为某企业的 admin_user
        Integer entCount = enterpriseMapper.selectCount(
                new LambdaQueryWrapper<EnterpriseEntity>()
                        .eq(EnterpriseEntity::getAdminUserId, userId));
        if (entCount > 0) {
            result.put("editable", false);
            result.put("reason", "该用户存在管理员身份，不可编辑");
            return ResponseResult.success(result);
        }
        result.put("editable", true);
        return ResponseResult.success(result);
    }

    @PostMapping("/update")
    @Operation(summary = "编辑子账号（手机号+姓名+角色+门店）")
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult<String> update(@Validated @RequestBody InspectionUserUpdateDTO dto) {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        UserEntity targetUser = userMapper.selectById(dto.getUserId());
        if (targetUser == null) {
            throw new ServiceException("用户不存在");
        }

        // 1. 更新手机号
        if (dto.getPhone() != null && !dto.getPhone().trim().isEmpty()) {
            String newEncrypted = AesEncryptUtil.aesEncrypt(dto.getPhone().trim());
            String oldEncrypted = targetUser.getUsername();
            if (!newEncrypted.equals(oldEncrypted)) {
                // 校验新手机号不能属于任何管理员
                UserEntity exist = userMapper.getByUsername(newEncrypted);
                if (exist != null) {
                    Integer adminCount = userInspectionRoleMapper.selectCount(
                            new LambdaQueryWrapper<UserInspectionRoleEntity>()
                                    .eq(UserInspectionRoleEntity::getUserId, exist.getId())
                                    .eq(UserInspectionRoleEntity::getInspectionRole, "admin"));
                    Integer entCount = enterpriseMapper.selectCount(
                            new LambdaQueryWrapper<EnterpriseEntity>()
                                    .eq(EnterpriseEntity::getAdminUserId, exist.getId()));
                    if (adminCount > 0 || entCount > 0) {
                        throw new ServiceException("该手机号属于管理员，不可使用");
                    }
                    throw new ServiceException("该手机号已被其他用户使用");
                }
                targetUser.setUsername(newEncrypted);
            }
        }

        // 2. 更新姓名
        targetUser.setRealName(dto.getRealName());
        userMapper.updateById(targetUser);

        // 3. 处理角色和门店
        String newRole = dto.getInspectionRole();
        List<UserInspectionRoleEntity> existingRoles = userInspectionRoleMapper.selectList(
                new LambdaQueryWrapper<UserInspectionRoleEntity>()
                        .eq(UserInspectionRoleEntity::getUserId, dto.getUserId())
                        .eq(UserInspectionRoleEntity::getEnterpriseId, enterpriseId)
                        .ne(UserInspectionRoleEntity::getInspectionRole, "admin"));

        // 检查角色是否变更，变更时校验用户是否有未完成的工单
        String currentRole = existingRoles.stream()
                .map(UserInspectionRoleEntity::getInspectionRole)
                .findFirst().orElse(null);
        if (!newRole.equals(currentRole)) {
            List<String> unfinishedStatuses = Arrays.asList("pending_assign", "assigned", "processing", "audit");
            Integer unfinishedCount = workOrderMapper.selectCount(
                    new LambdaQueryWrapper<WorkOrderEntity>()
                            .eq(WorkOrderEntity::getAssigneeId, dto.getUserId())
                            .in(WorkOrderEntity::getStatus, unfinishedStatuses));
            if (unfinishedCount != null && unfinishedCount > 0) {
                throw new ServiceException("该用户有未完成的工单，不允许修改角色");
            }
        }

        boolean hasInspector = existingRoles.stream().anyMatch(r -> "inspector".equals(r.getInspectionRole()));
        boolean hasStoreManager = existingRoles.stream().anyMatch(r -> "store_manager".equals(r.getInspectionRole()));

        if ("inspector".equals(newRole)) {
            if (hasStoreManager) {
                // 从门店员工切换到巡检员，删除所有 store_manager 记录
                existingRoles.stream()
                        .filter(r -> "store_manager".equals(r.getInspectionRole()))
                        .forEach(r -> userInspectionRoleMapper.deleteById(r.getId()));
            }
            if (!hasInspector) {
                UserInspectionRoleEntity role = new UserInspectionRoleEntity();
                role.setUserId(dto.getUserId());
                role.setEnterpriseId(enterpriseId);
                role.setInspectionRole("inspector");
                userInspectionRoleMapper.insert(role);
            }
        } else if ("store_manager".equals(newRole)) {
            List<Long> newStoreIds = dto.getStoreIds();
            if (newStoreIds == null || newStoreIds.isEmpty()) {
                throw new ServiceException("门店员工请至少选择一个门店");
            }
            if (hasInspector) {
                // 从巡检员切换到门店员工，删除 inspector 记录
                existingRoles.stream()
                        .filter(r -> "inspector".equals(r.getInspectionRole()))
                        .forEach(r -> userInspectionRoleMapper.deleteById(r.getId()));
            }
            // 门店增减
            Set<Long> newStoreIdSet = new HashSet<>(newStoreIds);
            Set<Long> existingStoreIds = new HashSet<>();
            for (UserInspectionRoleEntity r : existingRoles) {
                if ("store_manager".equals(r.getInspectionRole())) {
                    if (r.getStoreId() != null) {
                        existingStoreIds.add(r.getStoreId());
                    }
                    if (!newStoreIdSet.contains(r.getStoreId())) {
                        // 取消勾选门店时，校验该员工在该门店是否有未完成工单
                        Integer unfinishedCount = workOrderMapper.selectCount(
                                new LambdaQueryWrapper<com.unicom.video_server.entity.WorkOrderEntity>()
                                        .eq(com.unicom.video_server.entity.WorkOrderEntity::getAssigneeId, dto.getUserId())
                                        .eq(com.unicom.video_server.entity.WorkOrderEntity::getStoreId, r.getStoreId())
                                        .in(com.unicom.video_server.entity.WorkOrderEntity::getStatus,
                                                Arrays.asList("assigned", "processing", "audit")));
                        if (unfinishedCount > 0) {
                            StoreEntity s = storeMapper.selectById(r.getStoreId());
                            String storeName = s != null ? s.getName() : String.valueOf(r.getStoreId());
                            throw new ServiceException("该门店有" + unfinishedCount + "个未完成工单，无法取消绑定：" + storeName);
                        }
                        userInspectionRoleMapper.deleteById(r.getId());
                    }
                }
            }
            for (Long storeId : newStoreIds) {
                if (!existingStoreIds.contains(storeId)) {
                    UserInspectionRoleEntity role = new UserInspectionRoleEntity();
                    role.setUserId(dto.getUserId());
                    role.setEnterpriseId(enterpriseId);
                    role.setInspectionRole("store_manager");
                    role.setStoreId(storeId);
                    userInspectionRoleMapper.insert(role);
                }
            }
        } else {
            throw new ServiceException("无效的角色类型");
        }

        return ResponseResult.success("编辑成功");
    }

    @PostMapping("/resetPassword")
    @Operation(summary = "重置密码")
    public ResponseResult<String> resetPassword(@RequestBody Map<String, Object> body) {
        Long userId = Long.valueOf(String.valueOf(body.get("userId")));
        UserEntity targetUser = userMapper.selectById(userId);
        if (targetUser == null) {
            throw new ServiceException("用户不存在");
        }
        // 按固定结构生成密码：大写字母 + 小写字母 + 特殊符号 + 手机号，如 Aa!13800138000
        String phone = AesEncryptUtil.aesDecrypt(targetUser.getUsername());
        String rawPassword = EnhancedPasswordGenerator.generatePasswordWithPhone(phone);
        String hashAlgorithmName = "SHA-1";
        UUID uuid = Generators.randomBasedGenerator().generate();
        ByteSource salt = ByteSource.Util.bytes(uuid.toString());
        targetUser.setPassword(new SimpleHash(hashAlgorithmName, rawPassword, salt, 500).toString());
        targetUser.setSalt(uuid.toString());
        userMapper.updateById(targetUser);
        // 返回明文密码给前端
        return ResponseResult.success(rawPassword);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除子账号角色")
    public ResponseResult<String> delete(@RequestParam Long id) {
        UserInspectionRoleEntity role = userInspectionRoleMapper.selectById(id);
        if (role == null) {
            throw new ServiceException("记录不存在");
        }
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        if (!role.getEnterpriseId().equals(enterpriseId)) {
            throw new ServiceException("无权操作");
        }
        if ("admin".equals(role.getInspectionRole())) {
            throw new ServiceException("不能删除管理员");
        }
        userInspectionRoleMapper.deleteById(id);
        return ResponseResult.success("删除成功");
    }

    private UserEntity getOrCreateUser(InspectionUserSaveDTO dto) {
        String encryptedUsername = AesEncryptUtil.aesEncrypt(dto.getPhone());
        UserEntity exist = userMapper.getByUsername(encryptedUsername);
        if (exist != null) return exist;

        UserEntity userEntity = new UserEntity();
        userEntity.setUsername(encryptedUsername);
        userEntity.setRealName(dto.getRealName());
        int count = 500;
        String hashAlgorithmName = "SHA-1";
        UUID uuid = Generators.randomBasedGenerator().generate();
        ByteSource salt = ByteSource.Util.bytes(uuid.toString());
        userEntity.setPassword(new SimpleHash(hashAlgorithmName, dto.getPassword(), salt, count).toString());
        userEntity.setSalt(uuid.toString());
        userMapper.insert(userEntity);
        return userEntity;
    }

    /**
     * 按 userId 聚合：一条 VO 代表一个用户，store_manager 时 stores 字段包含所有关联门店
     */
    private UserInspectionRoleVO toAggregatedVO(List<UserInspectionRoleEntity> roles) {
        UserInspectionRoleEntity first = roles.get(0);
        UserInspectionRoleVO vo = new UserInspectionRoleVO();
        vo.setId(first.getId());
        vo.setUserId(first.getUserId());
        vo.setEnterpriseId(first.getEnterpriseId());
        vo.setInspectionRole(first.getInspectionRole());
        vo.setStoreId(first.getStoreId());

        UserEntity u = userMapper.selectById(first.getUserId());
        if (u != null) {
            try {
                vo.setPhone(AesEncryptUtil.aesDecrypt(u.getUsername()));
            } catch (Exception ignored) {
                vo.setPhone(u.getUsername());
            }
            vo.setRealName(u.getRealName());
        }
        EnterpriseEntity ent = enterpriseMapper.selectById(first.getEnterpriseId());
        if (ent != null) {
            vo.setEnterpriseName(ent.getName());
        }
        vo.setRoleName(getRoleName(first.getInspectionRole()));

        // 门店员工：聚合所有关联门店
        if ("store_manager".equals(first.getInspectionRole())) {
            List<UserInspectionRoleVO.StoreInfo> stores = roles.stream()
                    .filter(r -> r.getStoreId() != null)
                    .map(r -> {
                        UserInspectionRoleVO.StoreInfo info = new UserInspectionRoleVO.StoreInfo();
                        info.setStoreId(r.getStoreId());
                        StoreEntity store = storeMapper.selectById(r.getStoreId());
                        if (store != null) {
                            info.setStoreName(store.getName());
                        }
                        return info;
                    })
                    .collect(Collectors.toList());
            vo.setStores(stores);
            if (!stores.isEmpty()) {
                vo.setStoreId(stores.get(0).getStoreId());
                vo.setStoreName(stores.get(0).getStoreName());
            }
        }
        return vo;
    }

    private UserInspectionRoleVO toVO(UserInspectionRoleEntity role) {
        UserInspectionRoleVO vo = new UserInspectionRoleVO();
        vo.setId(role.getId());
        vo.setUserId(role.getUserId());
        vo.setEnterpriseId(role.getEnterpriseId());
        vo.setInspectionRole(role.getInspectionRole());
        vo.setStoreId(role.getStoreId());
        UserEntity u = userMapper.selectById(role.getUserId());
        if (u != null) {
            try {
                vo.setPhone(AesEncryptUtil.aesDecrypt(u.getUsername()));
            } catch (Exception ignored) {
                vo.setPhone(u.getUsername());
            }
            vo.setRealName(u.getRealName());
        }
        EnterpriseEntity ent = enterpriseMapper.selectById(role.getEnterpriseId());
        if (ent != null) {
            vo.setEnterpriseName(ent.getName());
        }
        vo.setRoleName(getRoleName(role.getInspectionRole()));
        return vo;
    }

    /**
     * 根据 inspectionRole 获取中文角色名
     */
    private String getRoleName(String inspectionRole) {
        switch (inspectionRole) {
            case "inspector": return "巡检员";
            case "store_manager": return "门店员工";
            default: return inspectionRole;
        }
    }

    /**
     * 中文角色名 → 英文值，兼容前端传入中文
     */
    private String resolveRoleName(String role) {
        if (role == null) return null;
        switch (role.trim()) {
            case "巡检员": return "inspector";
            case "门店员工": return "store_manager";
            default: return role.trim();
        }
    }
}
