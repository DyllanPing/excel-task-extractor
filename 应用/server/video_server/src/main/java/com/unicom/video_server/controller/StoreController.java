package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.dto.StorePageDTO;
import com.unicom.video_server.dto.StoreDeviceUpdateDTO;
import com.unicom.video_server.dto.StoreSaveDTO;
import com.unicom.video_server.service.StoreService;
import com.unicom.video_server.vo.StoreDeviceVO;
import com.unicom.video_server.vo.StoreVO;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

@Api(tags = "门店管理")
@RestController
@RequestMapping("/store")
public class StoreController {

    @Resource
    private StoreService storeService;

    @Resource
    private com.unicom.video_server.service.InspectionCameraService inspectionCameraService;

    @GetMapping("/pageInspectionCameras")
    public ResponseResult<com.baomidou.mybatisplus.core.metadata.IPage<com.unicom.video_server.vo.InspectionCameraVO>> pageInspectionCameras(
            @Validated com.unicom.video_server.dto.InspectionCameraPageDTO dto) {
        return ResponseResult.success(inspectionCameraService.page(dto));
    }

    @GetMapping("/list")
    @Operation(summary = "门店列表")
    public ResponseResult<List<StoreVO>> list(@RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) String city,
                                               @RequestParam(required = false) String region) {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        List<StoreVO> list = storeService.listByOwner(enterpriseId, keyword, city, region);
        return ResponseResult.success(list);
    }

    @GetMapping("/page")
    @Operation(summary = "门店列表（分页）")
    public ResponseResult<Page<StoreVO>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                               @RequestParam(defaultValue = "10") Integer pageSize,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) String city,
                                               @RequestParam(required = false) String region) {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        Page<StoreVO> page = storeService.pageByOwner(enterpriseId, pageNum, pageSize, keyword, city, region);
        return ResponseResult.success(page);
    }

    @GetMapping("/search")
    @Operation(summary = "搜索门店")
    public ResponseResult<List<StoreVO>> search(@RequestParam String keyword) {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        List<StoreVO> list = storeService.listByOwner(enterpriseId, keyword, null, null);
        return ResponseResult.success(list);
    }

    @GetMapping("/detail")
    @Operation(summary = "门店详情")
    public ResponseResult<StoreVO> detail(@RequestParam Long id) {
        StoreVO vo = storeService.detail(id);
        return ResponseResult.success(vo);
    }

    @PostMapping("/save")
    @Operation(summary = "新建门店")
    public ResponseResult<StoreVO> save(@Validated @RequestBody StoreSaveDTO dto) {
        StoreVO vo = storeService.saveStore(dto);
        return ResponseResult.success(vo);
    }

    @PostMapping("/update")
    @Operation(summary = "编辑门店基本信息")
    public ResponseResult<StoreVO> update(@RequestParam Long id, @Validated @RequestBody StoreSaveDTO dto) {
        StoreVO vo = storeService.updateStore(id, dto);
        return ResponseResult.success(vo);
    }

    @PostMapping("/updateDevices")
    @Operation(summary = "编辑门店关联摄像头")
    public ResponseResult<StoreVO> updateDevices(@RequestParam Long id, @Validated @RequestBody StoreDeviceUpdateDTO dto) {
        StoreVO vo = storeService.updateStoreDevices(id, dto.getDeviceIds());
        return ResponseResult.success(vo);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除门店")
    public ResponseResult<String> delete(@RequestParam Long id) {
        storeService.deleteStore(id);
        return ResponseResult.success("删除成功");
    }

    @GetMapping("/availableDevices")
    @Operation(summary = "可选摄像头列表")
    public ResponseResult<List<StoreDeviceVO>> availableDevices(@RequestParam(required = false) Long storeId) {
        Long userId = SessionUserUtils.getUser().getId();
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        List<StoreDeviceVO> list = storeService.availableDevices(storeId, userId, enterpriseId);
        return ResponseResult.success(list);
    }

    @GetMapping("/listByCity")
    @Operation(summary = "按城市查门店")
    public ResponseResult<List<StoreVO>> listByCity(@RequestParam String city) {
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        List<StoreVO> list = storeService.listByCity(enterpriseId, city);
        return ResponseResult.success(list);
    }

    @DeleteMapping("/unbindDevice")
    @Operation(summary = "解绑门店摄像头")
    public ResponseResult<String> unbindDevice(@RequestParam Long storeId, @RequestParam Long deviceId) {
        storeService.unbindDevice(storeId, deviceId);
        return ResponseResult.success("解绑成功");
    }
}
