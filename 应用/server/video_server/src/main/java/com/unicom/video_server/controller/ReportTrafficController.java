package com.unicom.video_server.controller;

import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.ReportTrafficDailyQueryDTO;
import com.unicom.video_server.service.ReportTrafficService;
import com.unicom.video_server.vo.ReportTrafficDailyVO;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@Api(tags = "经营报表-客流")
@RestController
@RequestMapping("/report/traffic")
public class ReportTrafficController {

    @Resource
    private ReportTrafficService reportTrafficService;

    @GetMapping("/daily")
    @Operation(summary = "门店客流日汇总查询")
    public ResponseResult<ReportTrafficDailyVO> daily(@Validated ReportTrafficDailyQueryDTO dto) {
        return ResponseResult.success(reportTrafficService.getStoreTrafficDaily(dto));
    }
}
