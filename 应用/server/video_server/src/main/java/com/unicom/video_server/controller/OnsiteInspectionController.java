package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.InspectionRecordSubmitDTO;
import com.unicom.video_server.service.InspectionSubmissionService;
import org.springframework.validation.annotation.Validated;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.vo.InspectionRecordVO;
import com.unicom.video_server.vo.InspectionTemplateVO;
import com.unicom.video_server.vo.StoreVO;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Api(tags = "现场巡店")
@RestController
@RequestMapping("/inspection/onsite")
public class OnsiteInspectionController {

    @Resource
    private StoreMapper storeMapper;

    @Resource
    private InspectionSubmissionService submissionService;

    @Resource
    private com.unicom.video_server.service.InspectionAccessService accessService;

    @GetMapping("/nearbyStores")
    @Operation(summary = "按GPS匹配门店")
    public ResponseResult<List<StoreVO>> nearbyStores(@RequestParam Double lat, @RequestParam Double lng) {
        Long enterpriseId = accessService.requireRole(true, false);
        List<StoreEntity> stores = storeMapper.selectList(
                new LambdaQueryWrapper<StoreEntity>()
                        .eq(StoreEntity::getEnterpriseId, enterpriseId));

        // 过滤无经纬度的门店，使用Haversine公式计算球面距离并排序
        // 坐标体系：统一使用WGS84，前后端均以WGS84存储和传输，不做GCJ-02/BD-09转换
        List<StoreVO> vos = stores.stream()
                .filter(s -> s.getLatitude() != null && s.getLongitude() != null)
                .map(s -> {
                    StoreVO vo = new StoreVO();
                    vo.setId(s.getId());
                    vo.setName(s.getName());
                    vo.setFullAddress(s.getFullAddress());
                    vo.setCity(s.getCity());
                    vo.setLatitude(s.getLatitude());
                    vo.setLongitude(s.getLongitude());
                    double distance = haversine(lat, lng, s.getLatitude(), s.getLongitude());
                    vo.setDistance(Math.round(distance * 100.0) / 100.0);
                    return vo;
                })
                .sorted(Comparator.comparingDouble(StoreVO::getDistance))
                .collect(Collectors.toList());
        return ResponseResult.success(vos);
    }

    private static double haversine(double lat1, double lng1, double lat2, double lng2) {
        double R = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    @GetMapping("/template")
    @Operation(summary = "获取门店完整点检模板")
    public ResponseResult<InspectionTemplateVO> template(@RequestParam Long storeId) {
        return ResponseResult.success(submissionService.template(storeId, null, "onsite"));
    }

    @PostMapping("/submit")
    @Operation(summary = "提交巡店记录")
    public ResponseResult<InspectionRecordVO> submit(@Validated @RequestBody InspectionRecordSubmitDTO dto) {
        return ResponseResult.success(submissionService.submit(dto, "onsite"));
    }
}
