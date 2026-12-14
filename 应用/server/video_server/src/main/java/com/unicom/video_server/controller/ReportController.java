package com.unicom.video_server.controller;

import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.ReportAreaCompareQueryDTO;
import com.unicom.video_server.dto.ReportHolidayQueryDTO;
import com.unicom.video_server.dto.ReportOverviewQueryDTO;
import com.unicom.video_server.dto.ReportPeriodQueryDTO;
import com.unicom.video_server.dto.ReportStoreCompareQueryDTO;
import com.unicom.video_server.service.ReportQueryService;
import com.unicom.video_server.vo.ReportAreaCompareVO;
import com.unicom.video_server.vo.ReportHolidayVO;
import com.unicom.video_server.vo.ReportOverviewVO;
import com.unicom.video_server.vo.ReportPeriodVO;
import com.unicom.video_server.vo.ReportStoreCompareVO;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 经营报表查询（V2.3.0 P3）。
 *
 * 权限、空值语义（无数据为 null）、日期下限与上线日均由 Service 层统一处理。
 */
@Api(tags = "经营报表")
@RestController
@RequestMapping("/report")
public class ReportController {

    @Resource
    private ReportQueryService reportQueryService;

    @GetMapping("/overview")
    @Operation(summary = "报表总览")
    public ResponseResult<ReportOverviewVO> overview(@Validated ReportOverviewQueryDTO dto) {
        return ResponseResult.success(reportQueryService.getOverview(dto));
    }

    @GetMapping("/period")
    @Operation(summary = "周期报表（日/周/月/年）")
    public ResponseResult<ReportPeriodVO> period(@Validated ReportPeriodQueryDTO dto) {
        return ResponseResult.success(reportQueryService.getPeriod(dto));
    }

    @GetMapping("/holiday")
    @Operation(summary = "节假日报表")
    public ResponseResult<ReportHolidayVO> holiday(@Validated ReportHolidayQueryDTO dto) {
        return ResponseResult.success(reportQueryService.getHoliday(dto));
    }

    @GetMapping("/store-compare")
    @Operation(summary = "店铺对比")
    public ResponseResult<ReportStoreCompareVO> storeCompare(@Validated ReportStoreCompareQueryDTO dto) {
        return ResponseResult.success(reportQueryService.getStoreCompare(dto));
    }

    @GetMapping("/area-compare")
    @Operation(summary = "区域对比（占位）")
    public ResponseResult<ReportAreaCompareVO> areaCompare(@Validated ReportAreaCompareQueryDTO dto) {
        return ResponseResult.success(reportQueryService.getAreaCompare(dto));
    }
}
