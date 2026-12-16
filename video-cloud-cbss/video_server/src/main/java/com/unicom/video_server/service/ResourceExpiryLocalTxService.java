package com.unicom.video_server.service;

import com.unicom.handler.ServiceException;
import com.unicom.video_server.entity.ResourceExpiryBindingEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.mapper.ResourceExpiryMapper;
import com.unicom.video_server.mapper.ResourcePackageMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.Objects;

/** 只做本地短事务；回收任务在设备维度互斥，旧业务入口不参与任务锁。 */
@Service
@Slf4j
public class ResourceExpiryLocalTxService {
    @Resource
    private ResourceExpiryMapper resourceExpiryMapper;
    @Resource
    private ResourcePackageMapper resourcePackageMapper;

    @Transactional(rollbackFor = Exception.class)
    public ResourceExpiryBindingEntity release(ResourceExpiryBindingEntity candidate, LocalDateTime today) {
        ResourcePackageEntity resource = resourcePackageMapper.lockForBinding(candidate.getResourceId());
        ResourceExpiryBindingEntity binding = resourceExpiryMapper.lockBinding(candidate.getId());
        if (resource == null || binding == null || !Objects.equals(binding.getResourceId(), candidate.getResourceId())
                || !Objects.equals(binding.getEquipmentId(), candidate.getEquipmentId())) {
            return null;
        }
        if (!resourceExpiryMapper.isExpired(resource.getId(), today)) {
            return null;
        }
        if (Integer.valueOf(0).equals(binding.getDeleteStatus())) {
            if (!Integer.valueOf(0).equals(resource.getDeleteStatus())) {
                return null;
            }
            if (resourceExpiryMapper.releaseBinding(binding.getId()) == 1) {
                if (resource.getUsedCount() == null || resource.getUsedCount() <= 0) {
                    log.warn("到期关联额度异常, resourceId={}, bindingId={}", resource.getId(), binding.getId());
                }
                // 行锁下已读取额度；零额度脏数据允许回收，但不再向负数扣减。
                if (resource.getUsedCount() != null && resource.getUsedCount() > 0
                        && resourceExpiryMapper.releaseQuota(resource.getId()) != 1) {
                    throw new ServiceException("到期释放额度失败");
                }
                binding.setDeleteStatus(1);
                binding.setDeleteMethod(1);
                binding.setExpireSyncStatus(0);
            }
        }
        if (!Integer.valueOf(1).equals(binding.getDeleteStatus()) || !Integer.valueOf(1).equals(binding.getDeleteMethod())
                || binding.getExpireSyncStatus() == null || binding.getExpireSyncStatus() == 1
                || (binding.getExpireNextRetryTime() != null
                    && binding.getExpireNextRetryTime().isAfter(LocalDateTime.now(ResourceExpiryService.BUSINESS_ZONE)))) {
            return null;
        }
        return binding;
    }

    @Transactional(rollbackFor = Exception.class)
    public void complete(Long bindingId, Runnable localChanges) {
        if (resourceExpiryMapper.complete(bindingId) == 1) {
            localChanges.run();
        }
    }

    public void fail(Long bindingId, String safeError) {
        resourceExpiryMapper.fail(bindingId, LocalDateTime.now(ResourceExpiryService.BUSINESS_ZONE).plusMinutes(5), safeError);
    }
}
