package com.unicom.video_server.service.impl;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.VideoResultDTO;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.service.DeviceShareService;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.vo.DeviceSharePreviewVO;
import com.unicom.video_server.vo.DeviceShareVO;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Response;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.Resource;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Objects;

@Service
@Slf4j
public class DeviceShareServiceImpl extends ServiceImpl<EnterpriseDeviceShareMapper, EnterpriseDeviceShareEntity>
        implements DeviceShareService {
    private static final String INVALID = "分享已取消或无效";
    private static final SecureRandom RANDOM = new SecureRandom();
    @Resource private EquipmentCameraMapper cameraMapper;
    @Resource private UserMapper userMapper;
    @Resource private EnterpriseMapper enterpriseMapper;
    @Resource private UserInspectionRoleMapper roleMapper;
    @Resource private ResourcePackageServiceImpl resourcePackageService;
    @Resource private VideoPlatformComponent videoPlatformComponent;
    @Resource private TransactionTemplate transactionTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DeviceShareVO generateQRCode(Long equipmentId) {
        EquipmentCameraEntity camera = lockCamera(equipmentId);
        UserEntity operator = requireManager(camera);
        EnterpriseDeviceShareEntity share = baseMapper.findActive(equipmentId);
        if (!Integer.valueOf(1).equals(camera.getShareStatus()) || camera.getShareToken() == null
                || !camera.getShareToken().matches("[A-Za-z0-9_-]{43}") || share == null) {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            camera.setShareToken(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
            cameraMapper.updateShare(equipmentId, 1, camera.getShareToken());
            baseMapper.openShare(equipmentId, operator.getId());
            log.info("开启设备分享, operatorId={}, equipmentId={}", operator.getId(), equipmentId);
        }
        DeviceShareVO vo = new DeviceShareVO();
        vo.setEquipmentId(equipmentId);
        vo.setToken(camera.getShareToken());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelQRCode(Long equipmentId) {
        EquipmentCameraEntity camera = lockCamera(equipmentId);
        UserEntity operator = requireManager(camera);
        cameraMapper.updateShare(equipmentId, 0, null);
        baseMapper.closeShare(equipmentId);
        log.info("撤销设备分享, operatorId={}, equipmentId={}", operator.getId(), equipmentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DeviceShareVO deviceQRCode(Long equipmentId) {
        EquipmentCameraEntity camera = lockCamera(equipmentId);
        requireManager(camera);
        requireShared(camera, camera.getShareToken());
        DeviceShareVO vo = new DeviceShareVO();
        vo.setEquipmentId(equipmentId);
        vo.setToken(camera.getShareToken());
        return vo;
    }

    @Override
    public DeviceSharePreviewVO previewQRCode(Long equipmentId, String token) {
        if (equipmentId == null || equipmentId <= 0 || token == null || !token.matches("[A-Za-z0-9_-]{43}")) {
            throw new ServiceException(INVALID);
        }
        EquipmentCameraEntity camera = cameraMapper.findShareDevice(equipmentId);
        requireShared(camera, token);
        String url;
        // 外部取流在事务外，完成后短事务重验，撤销与计数使用相同的设备锁顺序。
        try (Response response = videoPlatformComponent.play(camera.getDeviceId(), camera.getChannelId())) {
            if (!response.isSuccessful() || response.body() == null) throw new ServiceException("视频暂时无法播放");
            VideoResultDTO result = JSON.parseObject(response.body().string(), VideoResultDTO.class);
            if (result == null || !Integer.valueOf(0).equals(result.getCode()) || result.getData() == null
                    || result.getData().getHttpsHls() == null || result.getData().getHttpsHls().trim().isEmpty()) {
                throw new ServiceException("视频暂时无法播放");
            }
            url = result.getData().getHttpsHls();
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            // 不记录第三方响应或异常消息，避免其中的流凭证进入日志。
            log.warn("分享取流失败, equipmentId={}, exceptionType={}", equipmentId, e.getClass().getSimpleName());
            throw new ServiceException("视频暂时无法播放");
        }
        return transactionTemplate.execute(status -> {
            EquipmentCameraEntity current = lockCamera(equipmentId);
            requireShared(current, token);
            if (!Objects.equals(camera.getUserId(), current.getUserId())
                    || !Objects.equals(camera.getDeviceId(), current.getDeviceId())
                    || !Objects.equals(camera.getChannelId(), current.getChannelId())) throw new ServiceException(INVALID);
            if (baseMapper.incrementViews(equipmentId, token) != 1) throw new ServiceException(INVALID);
            EnterpriseDeviceShareEntity share = baseMapper.findActive(equipmentId);
            DeviceSharePreviewVO vo = new DeviceSharePreviewVO();
            vo.setId(equipmentId);
            vo.setName(current.getName());
            vo.setOnline(current.getOnline());
            EnterpriseEntity enterprise = enterpriseMapper.selectById(current.getUserId());
            vo.setEnterpriseName(enterprise == null ? null : enterprise.getName());
            vo.setPreviewUrl(url);
            vo.setViewNumber(share.getViewNumber());
            return vo;
        });
    }

    private EquipmentCameraEntity lockCamera(Long equipmentId) {
        if (equipmentId == null || equipmentId <= 0) throw new ServiceException(INVALID);
        EquipmentCameraEntity camera = cameraMapper.lockShareDevice(equipmentId);
        if (camera == null || !Boolean.FALSE.equals(camera.getDeleteStatus())) throw new ServiceException(INVALID);
        return camera;
    }

    private void requireShared(EquipmentCameraEntity camera, String token) {
        if (camera == null || !Boolean.FALSE.equals(camera.getDeleteStatus())
                || !Integer.valueOf(1).equals(camera.getShareStatus()) || token == null || camera.getShareToken() == null
                || !MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8), camera.getShareToken().getBytes(StandardCharsets.UTF_8))
                || baseMapper.findActive(camera.getId()) == null) throw new ServiceException(INVALID);
        requireOwner(camera);
    }

    private UserEntity requireOwner(EquipmentCameraEntity camera) {
        UserEntity owner = camera.getUserId() == null ? null : userMapper.getById(camera.getUserId());
        if (owner == null || owner.isDeleteStatus()) throw new ServiceException(INVALID);
        EnterpriseEntity enterprise = baseMapper.findOwnerEnterprise(camera.getUserId());
        if (enterprise != null && (!Integer.valueOf(0).equals(enterprise.getDeleteStatus())
                || !Integer.valueOf(1).equals(enterprise.getStatus()))) throw new ServiceException(INVALID);
        return owner;
    }

    private UserEntity requireManager(EquipmentCameraEntity camera) {
        UserEntity owner = requireOwner(camera);
        Long userId = SessionUserUtils.getUser().getId();
        UserEntity account = userId == null ? null : userMapper.getById(userId);
        if (account == null || account.isDeleteStatus()) throw new ServiceException("无设备分享管理权限");
        if (AesEncryptUtil.aesEncrypt("admin").equals(account.getUsername())) return account;
        if (Integer.valueOf(1).equals(account.getIsCityAccount()) || Integer.valueOf(2).equals(account.getIsCityAccount())) {
            String region = resourcePackageService.currentResourceRegion();
            if (region != null && inRegion(camera.getAreaCode(), region) && inRegion(owner.getRegionId(), region)) return account;
            throw new ServiceException("无设备分享管理权限");
        }
        if (Objects.equals(userId, camera.getUserId())) return account;
        // 无已选身份时只接受唯一的有效角色，避免随机选择多企业；分组/巡检员仅可读不授予分享权。
        SessionRoleUtils.RoleContext context = SessionRoleUtils.getRoleContext();
        LambdaQueryWrapper<UserInspectionRoleEntity> query = new LambdaQueryWrapper<UserInspectionRoleEntity>()
                .eq(UserInspectionRoleEntity::getUserId, userId);
        if (context != null) query.eq(UserInspectionRoleEntity::getEnterpriseId, context.enterpriseId)
                .eq(UserInspectionRoleEntity::getInspectionRole, context.role);
        List<UserInspectionRoleEntity> roles = roleMapper.selectList(query.last("LIMIT 2"));
        if (roles.size() == 1 && "admin".equals(roles.get(0).getInspectionRole())) {
            Long enterpriseId = roles.get(0).getEnterpriseId();
            EnterpriseEntity enterprise = enterpriseMapper.selectById(enterpriseId);
            if (enterprise != null && Integer.valueOf(1).equals(enterprise.getStatus())) {
                if (Objects.equals(enterpriseId, camera.getUserId())) return account;
                if (baseMapper.countEnterpriseDevice(enterpriseId, camera.getId()) > 0) return account;
            }
        }
        throw new ServiceException("无设备分享管理权限");
    }

    private boolean inRegion(String value, String region) {
        return value != null && (region.length() == 4 ? value.startsWith(region) : value.equals(region));
    }

}
