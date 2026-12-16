package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.handler.ServiceException;
import com.unicom.video_server.dto.InspectionCategorySaveDTO;
import com.unicom.video_server.dto.InspectionItemSaveDTO;
import com.unicom.video_server.dto.InspectionTemplateSaveDTO;
import com.unicom.video_server.entity.InspectionCategoryEntity;
import com.unicom.video_server.entity.InspectionItemEntity;
import com.unicom.video_server.entity.InspectionTemplateEntity;
import com.unicom.video_server.mapper.InspectionCategoryMapper;
import com.unicom.video_server.mapper.InspectionItemMapper;
import com.unicom.video_server.mapper.InspectionTemplateMapper;
import com.unicom.video_server.service.InspectionTemplateService;
import com.unicom.video_server.service.InspectionAccessService;
import com.unicom.video_server.vo.InspectionCategoryVO;
import com.unicom.video_server.vo.InspectionItemVO;
import com.unicom.video_server.vo.InspectionTemplateVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class InspectionTemplateServiceImpl extends ServiceImpl<InspectionTemplateMapper, InspectionTemplateEntity>
        implements InspectionTemplateService {

    @Resource
    private InspectionTemplateMapper templateMapper;

    @Resource
    private InspectionCategoryMapper categoryMapper;

    @Resource
    private InspectionItemMapper itemMapper;

    @Resource
    private InspectionAccessService accessService;

    @Override
    public List<InspectionTemplateVO> listByOwner(Long enterpriseId) {
        requireEnterprise(enterpriseId, false);
        List<InspectionTemplateEntity> templates = templateMapper.selectList(
                new LambdaQueryWrapper<InspectionTemplateEntity>()
                        .eq(InspectionTemplateEntity::getEnterpriseId, enterpriseId)
                        .orderByDesc(InspectionTemplateEntity::getCreateTime));
        return templates.stream().map(this::toTemplateVO).collect(Collectors.toList());
    }

    @Override
    public InspectionTemplateVO detail(Long templateId) {
        InspectionTemplateEntity template = requireTemplate(templateId, false);
        return toTemplateVO(template);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public InspectionTemplateVO saveTemplate(InspectionTemplateSaveDTO dto, Long enterpriseId) {
        requireEnterprise(enterpriseId, true);
        InspectionTemplateEntity entity = new InspectionTemplateEntity();
        entity.setName(dto.getName());
        entity.setIndustry(dto.getIndustry());
        entity.setEnterpriseId(enterpriseId);
        entity.setIsCurrent(0);
        entity.setIsDefault(0);
        entity.setScoreVersion(1);
        templateMapper.insert(entity);
        return toTemplateVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void updateTemplate(Long id, InspectionTemplateSaveDTO dto) {
        InspectionTemplateEntity entity = requireTemplate(id, true);
        entity.setName(dto.getName());
        entity.setIndustry(dto.getIndustry());
        templateMapper.updateById(entity);
        recalculate(entity, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void deleteTemplate(Long id) {
        InspectionTemplateEntity entity = requireTemplate(id, true);
        if (entity.getIsCurrent() != null && entity.getIsCurrent() == 1) {
            throw new ServiceException("当前使用的模板不能删除");
        }
        // 级联删除分类和点检项
        List<InspectionCategoryEntity> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<InspectionCategoryEntity>()
                        .eq(InspectionCategoryEntity::getTemplateId, id));
        for (InspectionCategoryEntity cat : categories) {
            itemMapper.delete(new LambdaQueryWrapper<InspectionItemEntity>()
                    .eq(InspectionItemEntity::getCategoryId, cat.getId()));
        }
        categoryMapper.delete(new LambdaQueryWrapper<InspectionCategoryEntity>()
                .eq(InspectionCategoryEntity::getTemplateId, id));
        templateMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void setCurrent(Long id, Long enterpriseId) {
        InspectionTemplateEntity entity = requireTemplate(id, true);
        requireEnterprise(enterpriseId, true);
        // 取消当前企业下所有模板的 is_current
        InspectionTemplateEntity current = new InspectionTemplateEntity();
        current.setIsCurrent(0);
        templateMapper.update(current,
                new LambdaQueryWrapper<InspectionTemplateEntity>()
                        .eq(InspectionTemplateEntity::getEnterpriseId, enterpriseId)
                        .eq(InspectionTemplateEntity::getIsCurrent, 1));
        // 设置新模板
        entity.setIsCurrent(1);
        templateMapper.updateById(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public InspectionCategoryVO saveCategory(InspectionCategorySaveDTO dto) {
        InspectionTemplateEntity template = requireTemplate(dto.getTemplateId(), true);
        InspectionCategoryEntity entity = new InspectionCategoryEntity();
        BeanUtils.copyProperties(dto, entity);
        categoryMapper.insert(entity);
        recalculate(template, null);
        entity = categoryMapper.selectById(entity.getId());
        return toCategoryVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void updateCategory(Long id, InspectionCategorySaveDTO dto) {
        InspectionCategoryEntity entity = categoryMapper.selectById(id);
        if (entity == null) throw new ServiceException("分类不存在");
        InspectionTemplateEntity template = requireTemplate(entity.getTemplateId(), true);
        entity = categoryMapper.selectById(id);
        if (entity == null) throw new ServiceException("分类不存在");
        BeanUtils.copyProperties(dto, entity, "id", "templateId");
        entity.setId(id);
        categoryMapper.updateById(entity);
        recalculate(template, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void deleteCategory(Long id) {
        InspectionCategoryEntity category = categoryMapper.selectById(id);
        if (category == null) throw new ServiceException("分类不存在");
        InspectionTemplateEntity template = requireTemplate(category.getTemplateId(), true);
        itemMapper.delete(new LambdaQueryWrapper<InspectionItemEntity>()
                .eq(InspectionItemEntity::getCategoryId, id));
        categoryMapper.deleteById(id);
        recalculate(template, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public InspectionItemVO saveItem(InspectionItemSaveDTO dto) {
        InspectionCategoryEntity category = categoryMapper.selectById(dto.getCategoryId());
        if (category == null) throw new ServiceException("分类不存在");
        InspectionTemplateEntity template = requireTemplate(category.getTemplateId(), true);
        category = categoryMapper.selectById(dto.getCategoryId());
        if (category == null) throw new ServiceException("分类不存在");
        InspectionItemEntity entity = new InspectionItemEntity();
        BeanUtils.copyProperties(dto, entity);
        entity.setScore(0);
        itemMapper.insert(entity);
        recalculate(template, category.getId());
        entity = itemMapper.selectById(entity.getId());
        return toItemVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void updateItem(Long id, InspectionItemSaveDTO dto) {
        InspectionItemEntity entity = itemMapper.selectById(id);
        if (entity == null) throw new ServiceException("点检项不存在");
        InspectionCategoryEntity category = categoryMapper.selectById(entity.getCategoryId());
        if (category == null) throw new ServiceException("分类不存在");
        InspectionTemplateEntity template = requireTemplate(category.getTemplateId(), true);
        entity = itemMapper.selectById(id);
        category = categoryMapper.selectById(category.getId());
        if (entity == null || category == null) throw new ServiceException("点检项或分类不存在");
        BeanUtils.copyProperties(dto, entity, "id", "categoryId", "score");
        entity.setId(id);
        itemMapper.updateById(entity);
        recalculate(template, category.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void deleteItem(Long id) {
        InspectionItemEntity item = itemMapper.selectById(id);
        if (item == null) throw new ServiceException("点检项不存在");
        InspectionCategoryEntity category = categoryMapper.selectById(item.getCategoryId());
        if (category == null) throw new ServiceException("分类不存在");
        InspectionTemplateEntity template = requireTemplate(category.getTemplateId(), true);
        itemMapper.deleteById(id);
        recalculate(template, category.getId());
    }

    @Override
    public InspectionTemplateVO getCurrentTemplate(Long enterpriseId) {
        requireEnterprise(enterpriseId, false);
        InspectionTemplateEntity template = templateMapper.selectOne(
                new LambdaQueryWrapper<InspectionTemplateEntity>()
                        .eq(InspectionTemplateEntity::getEnterpriseId, enterpriseId)
                        .eq(InspectionTemplateEntity::getIsCurrent, 1));
        if (template == null) return null;
        return toTemplateVO(template);
    }

    @Override
    public List<InspectionCategoryVO> getCurrentCategories(Long enterpriseId) {
        requireEnterprise(enterpriseId, false);
        InspectionTemplateEntity template = templateMapper.selectOne(
                new LambdaQueryWrapper<InspectionTemplateEntity>()
                        .eq(InspectionTemplateEntity::getEnterpriseId, enterpriseId)
                        .eq(InspectionTemplateEntity::getIsCurrent, 1));
        if (template == null) return java.util.Collections.emptyList();
        List<InspectionCategoryEntity> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<InspectionCategoryEntity>()
                        .eq(InspectionCategoryEntity::getTemplateId, template.getId())
                        .orderByAsc(InspectionCategoryEntity::getSortOrder, InspectionCategoryEntity::getId));
        return categories.stream().map(cat -> {
            InspectionCategoryVO vo = new InspectionCategoryVO();
            BeanUtils.copyProperties(cat, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    private InspectionTemplateVO toTemplateVO(InspectionTemplateEntity entity) {
        InspectionTemplateVO vo = new InspectionTemplateVO();
        BeanUtils.copyProperties(entity, vo);
        // 加载分类和点检项
        List<InspectionCategoryEntity> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<InspectionCategoryEntity>()
                        .eq(InspectionCategoryEntity::getTemplateId, entity.getId())
                        .orderByAsc(InspectionCategoryEntity::getSortOrder, InspectionCategoryEntity::getId));
        vo.setCategories(categories.stream().map(cat -> {
            InspectionCategoryVO catVO = new InspectionCategoryVO();
            BeanUtils.copyProperties(cat, catVO);
            List<InspectionItemEntity> items = itemMapper.selectList(
                    new LambdaQueryWrapper<InspectionItemEntity>()
                            .eq(InspectionItemEntity::getCategoryId, cat.getId())
                            .orderByAsc(InspectionItemEntity::getSortOrder, InspectionItemEntity::getId));
            catVO.setItems(items.stream().map(this::toItemVO).collect(Collectors.toList()));
            catVO.setItemCount(items.size());
            return catVO;
        }).collect(Collectors.toList()));
        return vo;
    }

    private InspectionCategoryVO toCategoryVO(InspectionCategoryEntity entity) {
        InspectionCategoryVO vo = new InspectionCategoryVO();
        BeanUtils.copyProperties(entity, vo);
        List<InspectionItemEntity> items = itemMapper.selectList(
                new LambdaQueryWrapper<InspectionItemEntity>()
                        .eq(InspectionItemEntity::getCategoryId, entity.getId())
                        .orderByAsc(InspectionItemEntity::getSortOrder, InspectionItemEntity::getId));
        vo.setItems(items.stream().map(this::toItemVO).collect(Collectors.toList()));
        vo.setItemCount(items.size());
        return vo;
    }

    private InspectionItemVO toItemVO(InspectionItemEntity entity) {
        InspectionItemVO vo = new InspectionItemVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }

    private void requireEnterprise(Long enterpriseId, boolean admin) {
        if (!java.util.Objects.equals(enterpriseId, accessService.requireRole(false, admin))) {
            throw new ServiceException("无权访问该企业模板");
        }
    }

    private InspectionTemplateEntity requireTemplate(Long id, boolean admin) {
        InspectionTemplateEntity template = templateMapper.selectById(id);
        if (template == null) throw new ServiceException("模板不存在");
        requireEnterprise(template.getEnterpriseId(), admin);
        if (admin) {
            accessService.lockEnterprise(template.getEnterpriseId());
            template = templateMapper.lockById(id);
        }
        if (template == null) throw new ServiceException("模板不存在");
        return template;
    }

    private void recalculate(InspectionTemplateEntity template, Long categoryId) {
        // D01：旧模板首次编辑整体转换；后续点检项编辑只重算所属分类。
        boolean all = categoryId == null || !Integer.valueOf(1).equals(template.getScoreVersion());
        List<InspectionCategoryEntity> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<InspectionCategoryEntity>()
                        .eq(InspectionCategoryEntity::getTemplateId, template.getId())
                        .orderByAsc(InspectionCategoryEntity::getSortOrder, InspectionCategoryEntity::getId));
        for (int i = 0; i < categories.size(); i++) {
            InspectionCategoryEntity category = categories.get(i);
            if (!all && !category.getId().equals(categoryId)) continue;
            int total = com.unicom.video_server.utils.InspectionScoreUtils.share(100, categories.size(), i);
            category.setTotalScore(total);
            categoryMapper.updateById(category);
            List<InspectionItemEntity> items = itemMapper.selectList(new LambdaQueryWrapper<InspectionItemEntity>()
                    .eq(InspectionItemEntity::getCategoryId, category.getId())
                    .orderByAsc(InspectionItemEntity::getSortOrder, InspectionItemEntity::getId));
            for (int j = 0; j < items.size(); j++) {
                InspectionItemEntity item = items.get(j);
                item.setScore(com.unicom.video_server.utils.InspectionScoreUtils.share(total, items.size(), j));
                itemMapper.updateById(item);
            }
        }
        template.setScoreVersion(1);
        templateMapper.updateById(template);
    }
}
