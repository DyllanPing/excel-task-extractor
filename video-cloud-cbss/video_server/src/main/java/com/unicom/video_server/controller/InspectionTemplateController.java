package com.unicom.video_server.controller;

import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.InspectionCategorySaveDTO;
import com.unicom.video_server.dto.InspectionItemSaveDTO;
import com.unicom.video_server.dto.InspectionTemplateSaveDTO;
import com.unicom.video_server.service.InspectionTemplateService;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.vo.InspectionCategoryVO;
import com.unicom.video_server.vo.InspectionItemVO;
import com.unicom.video_server.vo.InspectionTemplateVO;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

@Api(tags = "点检模板")
@RestController
@RequestMapping("/inspectionTemplate")
public class InspectionTemplateController {

    @Resource
    private InspectionTemplateService templateService;

    @Resource
    private com.unicom.video_server.service.InspectionCameraService cameraService;

    @GetMapping("/getCameraItems")
    public ResponseResult<List<String>> getCameraItems(@RequestParam Long storeId, @RequestParam Long equipmentId) {
        return ResponseResult.success(cameraService.getItemIds(storeId, equipmentId));
    }

    @PostMapping("/saveCameraItems")
    public ResponseResult<String> saveCameraItems(@Validated @RequestBody com.unicom.video_server.dto.InspectionCameraItemsDTO dto) {
        cameraService.saveItems(dto);
        return ResponseResult.success("保存成功");
    }

    @GetMapping("/list")
    @Operation(summary = "模板列表")
    public ResponseResult<List<InspectionTemplateVO>> list() {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        return ResponseResult.success(templateService.listByOwner(enterpriseId));
    }

    @GetMapping("/detail")
    @Operation(summary = "模板详情")
    public ResponseResult<InspectionTemplateVO> detail(@RequestParam Long id) {
        return ResponseResult.success(templateService.detail(id));
    }

    @PostMapping("/save")
    @Operation(summary = "新建模板")
    public ResponseResult<InspectionTemplateVO> save(@Validated @RequestBody InspectionTemplateSaveDTO dto) {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        return ResponseResult.success(templateService.saveTemplate(dto, enterpriseId));
    }

    @PostMapping("/update")
    @Operation(summary = "编辑模板")
    public ResponseResult<String> update(@RequestParam Long id, @Validated @RequestBody InspectionTemplateSaveDTO dto) {
        templateService.updateTemplate(id, dto);
        return ResponseResult.success("修改成功");
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除模板")
    public ResponseResult<String> delete(@RequestParam Long id) {
        templateService.deleteTemplate(id);
        return ResponseResult.success("删除成功");
    }

    @PostMapping("/setCurrent")
    @Operation(summary = "设为当前模板")
    public ResponseResult<String> setCurrent(@RequestParam Long id) {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        templateService.setCurrent(id, enterpriseId);
        return ResponseResult.success("设置成功");
    }

    @GetMapping("/currentCategories")
    @Operation(summary = "当前模板的问题分类列表（供工单创建时选择分类）")
    public ResponseResult<List<InspectionCategoryVO>> currentCategories() {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        return ResponseResult.success(templateService.getCurrentCategories(enterpriseId));
    }

    @PostMapping("/category/save")
    @Operation(summary = "新建分类")
    public ResponseResult<InspectionCategoryVO> saveCategory(@Validated @RequestBody InspectionCategorySaveDTO dto) {
        return ResponseResult.success(templateService.saveCategory(dto));
    }

    @PostMapping("/category/update")
    @Operation(summary = "编辑分类")
    public ResponseResult<String> updateCategory(@RequestParam Long id, @Validated @RequestBody InspectionCategorySaveDTO dto) {
        templateService.updateCategory(id, dto);
        return ResponseResult.success("修改成功");
    }

    @DeleteMapping("/category/delete")
    @Operation(summary = "删除分类")
    public ResponseResult<String> deleteCategory(@RequestParam Long id) {
        templateService.deleteCategory(id);
        return ResponseResult.success("删除成功");
    }

    @PostMapping("/item/save")
    @Operation(summary = "新建点检项")
    public ResponseResult<InspectionItemVO> saveItem(@Validated @RequestBody InspectionItemSaveDTO dto) {
        return ResponseResult.success(templateService.saveItem(dto));
    }

    @PostMapping("/item/update")
    @Operation(summary = "编辑点检项")
    public ResponseResult<String> updateItem(@RequestParam Long id, @Validated @RequestBody InspectionItemSaveDTO dto) {
        templateService.updateItem(id, dto);
        return ResponseResult.success("修改成功");
    }

    @DeleteMapping("/item/delete")
    @Operation(summary = "删除点检项")
    public ResponseResult<String> deleteItem(@RequestParam Long id) {
        templateService.deleteItem(id);
        return ResponseResult.success("删除成功");
    }
}
