package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.utils.InspectionScoreUtils;
import com.unicom.video_server.vo.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class InspectionSubmissionService {
    @Resource private InspectionAccessService access;
    @Resource private InspectionCameraService cameraService;
    @Resource private InspectionTemplateService templateService;
    @Resource private InspectionCameraItemRelationMapper cameraRelationMapper;
    @Resource private InspectionTemplateMapper templateMapper;
    @Resource private InspectionRecordMapper recordMapper;
    @Resource private InspectionRecordItemMapper itemMapper;
    @Resource private InspectionPhotoMapper photoMapper;

    @Transactional(rollbackFor = Exception.class, isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public InspectionRecordVO submit(InspectionRecordSubmitDTO dto, String type) {
        Long enterpriseId = access.requireRole(true, false);
        if (!"remote".equals(type) && !"onsite".equals(type)) throw new ServiceException("巡店类型无效");
        if (dto.getType() != null && !type.equals(dto.getType())) throw new ServiceException("巡店类型与提交入口不一致");
        if (dto.getSessionId() == null || dto.getSessionId() <= 0) throw new ServiceException("sessionId必须为正整数");
        if (dto.getStoreId() == null) throw new ServiceException("门店不能为空");
        EquipmentCameraEntity camera = null;
        if ("remote".equals(type)) {
            if (dto.getEquipmentId() == null) throw new ServiceException("摄像头不能为空");
            camera = access.requireCamera(dto.getStoreId(), dto.getEquipmentId());
            if (cameraRelationMapper.lockCamera(camera.getId()) == null) throw new ServiceException("摄像头不存在");
            camera = access.requireCamera(dto.getStoreId(), dto.getEquipmentId());
        } else {
            if (dto.getEquipmentId() != null) throw new ServiceException("现场巡店无需摄像头");
            if (blank(dto.getSummary()) || blank(dto.getSignInPhotoUrl()) || blank(dto.getSignOutPhotoUrl())
                    || blank(dto.getStoreManagerSignUrl()) || blank(dto.getInspectorSignUrl())) {
                throw new ServiceException("请完成签到、巡店总结、店长签名、巡店人签名和拍照签退");
            }
        }
        if (dto.getDuration() != null && dto.getDuration() < 0) throw new ServiceException("巡店时长不能为负数");
        StoreEntity store = access.requireStore(dto.getStoreId());
        access.lockEnterprise(enterpriseId);
        // 复用已有企业锁，防止同企业并发提交将同一摄像头重复计分。
        InspectionRecordEntity first = recordMapper.selectOne(new LambdaQueryWrapper<InspectionRecordEntity>()
                .select(InspectionRecordEntity::getStoreId, InspectionRecordEntity::getInspectorId,
                        InspectionRecordEntity::getType)
                .eq(InspectionRecordEntity::getEnterpriseId, enterpriseId)
                .eq(InspectionRecordEntity::getSessionId, dto.getSessionId()).last("LIMIT 1"));
        if (first != null && (!Objects.equals(first.getStoreId(), dto.getStoreId())
                || !Objects.equals(first.getInspectorId(), SessionUserUtils.getUser().getId())
                || !type.equals(first.getType()) || "onsite".equals(type))) {
            throw new ServiceException("sessionId已用于其他巡店，请使用新的sessionId");
        }
        if (camera != null && recordMapper.selectCount(new LambdaQueryWrapper<InspectionRecordEntity>()
                .eq(InspectionRecordEntity::getEnterpriseId, enterpriseId)
                .eq(InspectionRecordEntity::getSessionId, dto.getSessionId())
                .eq(InspectionRecordEntity::getEquipmentId, camera.getId())) > 0) {
            throw new ServiceException("该摄像头已提交，请勿重复提交");
        }
        InspectionTemplateVO template = "onsite".equals(type) ? templateService.getCurrentTemplate(enterpriseId)
                : cameraService.getTemplate(dto.getStoreId(), dto.getEquipmentId());
        if (template == null || templateMapper.lockById(template.getId()) == null) throw new ServiceException("无有效巡店模板");
        template = "onsite".equals(type) ? templateService.getCurrentTemplate(enterpriseId)
                : cameraService.getTemplate(dto.getStoreId(), dto.getEquipmentId());
        if (dto.getItems() == null) throw new ServiceException("点检项结果不能为空");
        List<InspectionItemVO> configured = InspectionCameraService.allItems(template);
        if (configured.isEmpty()) throw new ServiceException("无有效点检项，请配置模板");
        Set<Long> validIds = configured.stream().map(InspectionItemVO::getId).collect(Collectors.toSet());
        Map<Long, InspectionRecordItemDTO> supplied = new HashMap<>();
        for (InspectionRecordItemDTO result : dto.getItems()) {
            if (result == null || result.getItemId() == null || !validIds.contains(result.getItemId())) {
                throw new ServiceException("点检项不属于本次巡店模板");
            }
            if (supplied.put(result.getItemId(), result) != null) throw new ServiceException("点检项不能重复提交");
            InspectionScoreUtils.actual(0, result.getStatus());
            if (result.getPhotoUrls() != null && result.getPhotoUrls().stream().anyMatch(url -> url == null || url.trim().isEmpty())) {
                throw new ServiceException("照片地址不能为空");
            }
        }
        Map<Long, String> lastStatuses = lastItemStatuses(enterpriseId, dto.getStoreId(), dto.getEquipmentId(), type);
        InspectionRecordEntity record = new InspectionRecordEntity();
        record.setSessionId(dto.getSessionId());
        // 仅复制可编辑描述/签名，计分、身份和快照全部由服务端生成。
        record.setDuration(dto.getDuration());
        record.setSummary(dto.getSummary());
        record.setSignInPhotoUrl(dto.getSignInPhotoUrl());
        record.setSignOutPhotoUrl(dto.getSignOutPhotoUrl());
        record.setStoreManagerSignUrl(dto.getStoreManagerSignUrl());
        record.setInspectorSignUrl(dto.getInspectorSignUrl());
        record.setEnterpriseId(enterpriseId);
        record.setStoreId(store.getId());
        record.setEquipmentId(camera == null ? null : camera.getId());
        record.setEquipmentName(camera == null ? null : camera.getName());
        record.setInspectorId(SessionUserUtils.getUser().getId());
        record.setType(type);
        record.setStatus("completed");
        record.setScore(0);
        record.setTotalScore(0);
        record.setQualifiedCount(0);
        record.setUnqualifiedCount(0);
        record.setDeductedCount(0);
        record.setNotApplicableCount(0);
        record.setCheckedCount(supplied.size());
        record.setTotalCount(configured.size());
        List<InspectionRecordItemEntity> details = new ArrayList<>();
        for (InspectionItemVO configuredItem : configured) {
            InspectionRecordItemDTO result = supplied.get(configuredItem.getId());
            // 不适用按巡店地点记忆；显式选择优先，继承项不增加本次已检查数。
            String status = result != null ? result.getStatus()
                    : "not_applicable".equals(lastStatuses.get(configuredItem.getId())) ? "not_applicable" : "qualified";
            int score = configuredItem.getScore() == null ? 0 : configuredItem.getScore();
            if (score < 0) throw new ServiceException("模板分值无效，请管理员编辑模板后重试");
            InspectionRecordItemEntity detail = new InspectionRecordItemEntity();
            detail.setItemId(configuredItem.getId());
            detail.setItemName(configuredItem.getName());
            detail.setItemStandard(configuredItem.getStandard());
            detail.setItemScore(score);
            detail.setStatus(status);
            detail.setActualScore(InspectionScoreUtils.actual(score, status));
            if (result != null) {
                detail.setRemark(result.getRemark());
                if (result.getPhotoUrls() != null) detail.setPhotoUrls(String.join(",", result.getPhotoUrls()));
            }
            record.setScore(record.getScore() + detail.getActualScore());
            if (!"not_applicable".equals(status)) record.setTotalScore(record.getTotalScore() + score);
            // 普通遗漏项按合格计分，但 checkedCount 只包含显式检查项。
            if ("qualified".equals(status)) record.setQualifiedCount(record.getQualifiedCount() + 1);
            if ("unqualified".equals(status)) record.setUnqualifiedCount(record.getUnqualifiedCount() + 1);
            if ("deducted".equals(status)) record.setDeductedCount(record.getDeductedCount() + 1);
            if ("not_applicable".equals(status)) record.setNotApplicableCount(record.getNotApplicableCount() + 1);
            details.add(detail);
        }
        int applicableTotalScore = record.getTotalScore();
        // 远程与现场统一按明细汇总换算百分制；不适用项已从得分和适用满分同时排除。
        record.setScore(applicableTotalScore == 0 ? 0 : (int) Math.round(
                record.getScore() * 100.0 / applicableTotalScore));
        record.setTotalScore(applicableTotalScore == 0 ? 0 : 100);
        recordMapper.insert(record);
        for (InspectionRecordItemEntity detail : details) {
            detail.setRecordId(record.getId());
            itemMapper.insert(detail);
            InspectionRecordItemDTO result = supplied.get(detail.getItemId());
            if (result != null && result.getPhotoUrls() != null) {
                for (String url : result.getPhotoUrls()) savePhoto(record, detail.getId(), url, "problem");
            }
        }
        savePhoto(record, null, dto.getSignInPhotoUrl(), "sign_in");
        savePhoto(record, null, dto.getSignOutPhotoUrl(), "sign_out");
        InspectionRecordVO vo = new InspectionRecordVO();
        BeanUtils.copyProperties(record, vo);
        vo.setStoreName(store.getName());
        log.info("巡店明细保存成功, operatorId={}, sessionId={}, recordId={}", record.getInspectorId(), dto.getSessionId(), record.getId());
        return vo;
    }

    private boolean blank(String value) { return value == null || value.trim().isEmpty(); }

    private void savePhoto(InspectionRecordEntity record, Long itemId, String url, String type) {
        if (url == null || url.trim().isEmpty()) return;
        InspectionPhotoEntity photo = new InspectionPhotoEntity();
        photo.setRecordId(record.getId());
        photo.setRecordItemId(itemId);
        photo.setEquipmentId(record.getEquipmentId());
        photo.setEquipmentName(record.getEquipmentName());
        photo.setPhotoUrl(url);
        photo.setPhotoType(type);
        photoMapper.insert(photo);
    }

    public InspectionTemplateVO template(Long storeId, Long equipmentId) {
        return template(storeId, equipmentId, "remote");
    }

    public InspectionTemplateVO template(Long storeId, Long equipmentId, String type) {
        if ("onsite".equals(type)) access.requireRole(true, false);
        access.requireStore(storeId);
        InspectionTemplateVO template = "onsite".equals(type)
                ? templateService.getCurrentTemplate(access.requireRole(false, false))
                : cameraService.getTemplate(storeId, equipmentId);
        if ("onsite".equals(type) && InspectionCameraService.allItems(template).isEmpty()) {
            throw new ServiceException("无有效点检项，请配置企业当前模板");
        }
        if (template == null) return null;
        Map<Long, String> statuses = lastItemStatuses(access.requireRole(false, false), storeId, equipmentId, type);
        template.getCategories().forEach(category -> {
            category.getItems().forEach(item -> {
                item.setLastStatus(statuses.get(item.getId()));
                item.setLastQualified(!"unqualified".equals(item.getLastStatus()));
            });
            // 仅在所属类型内将不适用项后移，保留两组各自的模板顺序及原始分值。
            category.getItems().sort(Comparator.comparing(item -> "not_applicable".equals(item.getLastStatus())));
        });
        return template;
    }

    private Map<Long, String> lastItemStatuses(Long enterpriseId, Long storeId, Long equipmentId, String type) {
        LambdaQueryWrapper<InspectionRecordEntity> query = new LambdaQueryWrapper<InspectionRecordEntity>()
                .select(InspectionRecordEntity::getId)
                .eq(InspectionRecordEntity::getEnterpriseId, enterpriseId)
                .eq(InspectionRecordEntity::getStoreId, storeId)
                .eq(InspectionRecordEntity::getType, type)
                .eq(InspectionRecordEntity::getStatus, "completed")
                .orderByDesc(InspectionRecordEntity::getCreateTime, InspectionRecordEntity::getId)
                .last("LIMIT 1");
        if ("remote".equals(type)) query.eq(InspectionRecordEntity::getEquipmentId, equipmentId);
        InspectionRecordEntity last = recordMapper.selectOne(query);
        Map<Long, String> statuses = new HashMap<>();
        if (last != null) {
            itemMapper.selectList(new LambdaQueryWrapper<InspectionRecordItemEntity>()
                    .select(InspectionRecordItemEntity::getItemId, InspectionRecordItemEntity::getStatus)
                    .eq(InspectionRecordItemEntity::getRecordId, last.getId()))
                    .forEach(item -> statuses.put(item.getItemId(), item.getStatus()));
        }
        return statuses;
    }
}
