package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.InspectionCategorySaveDTO;
import com.unicom.video_server.dto.InspectionItemSaveDTO;
import com.unicom.video_server.dto.InspectionTemplateSaveDTO;
import com.unicom.video_server.entity.InspectionTemplateEntity;
import com.unicom.video_server.vo.InspectionCategoryVO;
import com.unicom.video_server.vo.InspectionItemVO;
import com.unicom.video_server.vo.InspectionTemplateVO;

import java.util.List;

public interface InspectionTemplateService extends IService<InspectionTemplateEntity> {

    List<InspectionTemplateVO> listByOwner(Long enterpriseId);

    InspectionTemplateVO detail(Long templateId);

    InspectionTemplateVO saveTemplate(InspectionTemplateSaveDTO dto, Long enterpriseId);

    void updateTemplate(Long id, InspectionTemplateSaveDTO dto);

    void deleteTemplate(Long id);

    void setCurrent(Long id, Long enterpriseId);

    InspectionCategoryVO saveCategory(InspectionCategorySaveDTO dto);

    void updateCategory(Long id, InspectionCategorySaveDTO dto);

    void deleteCategory(Long id);

    InspectionItemVO saveItem(InspectionItemSaveDTO dto);

    void updateItem(Long id, InspectionItemSaveDTO dto);

    void deleteItem(Long id);

    InspectionTemplateVO getCurrentTemplate(Long enterpriseId);

    /**
     * 获取当前企业巡店模板的问题分类列表（供工单创建时选择分类用）
     */
    List<InspectionCategoryVO> getCurrentCategories(Long enterpriseId);
}
