package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.utils.InspectionScoreUtils;
import com.unicom.video_server.vo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class InspectionCameraService {
    @Resource private InspectionAccessService access;
    @Resource private InspectionTemplateService templateService;
    @Resource private InspectionTemplateMapper templateMapper;
    @Resource private InspectionCameraItemRelationMapper relationMapper;
    @Resource private GroupInfoMapper groupMapper;

    public IPage<InspectionCameraVO> page(InspectionCameraPageDTO dto) {
        Long enterpriseId = access.requireRole(false, false);
        if (dto.getPageNum() == null || dto.getPageNum() < 1 || dto.getPageSize() == null || dto.getPageSize() < 1) {
            throw new ServiceException("分页参数必须大于0");
        }
        Long storeId = dto.getStoreId();
        if (storeId != null) access.requireStore(storeId);
        Long userId = null;
        List<String> sharedIds = Collections.emptyList();
        if ("store_manager".equals(SessionRoleUtils.getCurrentRole())) {
            storeId = SessionRoleUtils.getCurrentStoreId();
            access.requireStore(storeId);
            userId = SessionUserUtils.getUser().getId();
            sharedIds = groupMapper.findGroupDetailsByUserId(userId).stream()
                    .map(GroupDeviceDTO::getEcId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        }
        IPage<InspectionCameraVO> page = relationMapper.pageCameras(new Page<>(dto.getPageNum(), Math.min(100, dto.getPageSize())),
                enterpriseId, storeId, userId, sharedIds);
        if (page.getRecords().isEmpty()) return page;
        List<Long> equipmentIds = page.getRecords().stream().map(InspectionCameraVO::getEquipmentId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        // 无摄像头门店也返回一行，不能将占位行参与摄像头点检项统计。
        if (equipmentIds.isEmpty()) {
            page.getRecords().forEach(store -> store.setItemCount(0));
            return page;
        }
        Set<Long> validItemIds = allItems(templateService.getCurrentTemplate(enterpriseId)).stream()
                .map(InspectionItemVO::getId).collect(Collectors.toSet());
        Map<Long, Integer> itemCounts = new HashMap<>();
        if (!validItemIds.isEmpty()) {
            List<InspectionCameraItemRelationEntity> relations = relationMapper.selectList(
                    new LambdaQueryWrapper<InspectionCameraItemRelationEntity>()
                            .select(InspectionCameraItemRelationEntity::getEquipmentId, InspectionCameraItemRelationEntity::getItemId)
                            .eq(InspectionCameraItemRelationEntity::getEnterpriseId, enterpriseId)
                            .in(InspectionCameraItemRelationEntity::getEquipmentId, equipmentIds));
            for (InspectionCameraItemRelationEntity relation : relations) {
                if (validItemIds.contains(relation.getItemId())) {
                    itemCounts.merge(relation.getEquipmentId(), 1, Integer::sum);
                }
            }
        }
        page.getRecords().forEach(camera -> camera.setItemCount(itemCounts.getOrDefault(camera.getEquipmentId(), 0)));
        return page;
    }

    public List<String> getItemIds(Long storeId, Long equipmentId) {
        InspectionTemplateVO template = getTemplate(storeId, equipmentId, false);
        return allItems(template).stream().map(item -> item.getId().toString()).collect(Collectors.toList());
    }

    public InspectionTemplateVO getTemplate(Long storeId, Long equipmentId) {
        return getTemplate(storeId, equipmentId, true);
    }

    private InspectionTemplateVO getTemplate(Long storeId, Long equipmentId, boolean useAllWhenUnlinked) {
        access.requireCamera(storeId, equipmentId);
        Long enterpriseId = access.requireRole(false, false);
        InspectionTemplateVO template = templateService.getCurrentTemplate(enterpriseId);
        Set<Long> itemIds = relationMapper.selectList(new LambdaQueryWrapper<InspectionCameraItemRelationEntity>()
                .select(InspectionCameraItemRelationEntity::getItemId)
                .eq(InspectionCameraItemRelationEntity::getEnterpriseId, enterpriseId)
                .eq(InspectionCameraItemRelationEntity::getEquipmentId, equipmentId)).stream()
                .map(InspectionCameraItemRelationEntity::getItemId).collect(Collectors.toSet());
        if (template != null) {
            template.getCategories().forEach(category -> {
                // 未配置关联时巡店使用完整模板，关联配置回显仍只展示实际关联项。
                category.setItems(category.getItems().stream()
                        .filter(item -> (useAllWhenUnlinked && itemIds.isEmpty()) || itemIds.contains(item.getId()))
                        .collect(Collectors.toList()));
                category.setItemCount(category.getItems().size());
            });
            // 摄像头关联项独立分配100分，跨分类等权，不改变企业模板中的分值。
            List<InspectionItemVO> configured = allItems(template);
            for (int i = 0; i < configured.size(); i++) {
                configured.get(i).setScore(InspectionScoreUtils.share(100, configured.size(), i));
            }
            template.getCategories().forEach(category -> category.setTotalScore(
                    category.getItems().stream().mapToInt(InspectionItemVO::getScore).sum()));
        }
        return template;
    }

    @Transactional(rollbackFor = Exception.class, isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void saveItems(InspectionCameraItemsDTO dto) {
        if (dto.getItemIds() == null) throw new ServiceException("点检项集合不能为空，清空请传空数组");
        access.requireCamera(dto.getStoreId(), dto.getEquipmentId());
        if (relationMapper.lockCamera(dto.getEquipmentId()) == null) throw new ServiceException("摄像头不存在");
        access.requireCamera(dto.getStoreId(), dto.getEquipmentId());
        Long enterpriseId = access.requireRole(false, false);
        access.lockEnterprise(enterpriseId);
        InspectionTemplateVO template = templateService.getCurrentTemplate(enterpriseId);
        if (template != null) {
            if (templateMapper.lockById(template.getId()) == null) throw new ServiceException("模板不存在");
            template = templateService.getCurrentTemplate(enterpriseId);
        }
        Set<Long> valid = allItems(template).stream().map(InspectionItemVO::getId).collect(Collectors.toSet());
        Set<Long> requested = new TreeSet<>();
        for (Long id : dto.getItemIds()) {
            if (id == null || !valid.contains(id)) throw new ServiceException("点检项不属于当前企业的当前模板");
            requested.add(id);
        }
        // 摄像头行锁串行化替换；每批删除不超过500，失败由同一事务回滚。
        while (relationMapper.deleteCameraBatch(dto.getEquipmentId()) == 500) { }
        for (Long id : requested) {
            InspectionCameraItemRelationEntity entity = new InspectionCameraItemRelationEntity();
            entity.setEnterpriseId(enterpriseId);
            entity.setEquipmentId(dto.getEquipmentId());
            entity.setItemId(id);
            entity.setCreatorId(SessionUserUtils.getUser().getId());
            relationMapper.insert(entity);
        }
    }

    public static List<InspectionItemVO> allItems(InspectionTemplateVO template) {
        if (template == null || template.getCategories() == null) return Collections.emptyList();
        return template.getCategories().stream().flatMap(category -> category.getItems().stream()).collect(Collectors.toList());
    }
}
