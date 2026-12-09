package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.service.LoginService;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.FalseAlarmDTO;
import com.unicom.video_server.entity.AiAlarmInfoEntity;
import com.unicom.video_server.service.AiAlarmInfoService;
import com.unicom.video_server.service.ResourcePackageService;
import com.unicom.video_server.vo.AiAlgorithmVO;
import com.unicom.video_server.vo.PageFalseAlarmVO;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;


/**
 * PC端 误报信息
 */
@RestController
@RequestMapping("/misreport")
@Api(tags = "错误告警")
public class MisreportController {

    @Resource
    private AiAlarmInfoService aiAlarmInfoService;

    @Resource
    private LoginService loginService;

    @Resource
    private ResourcePackageService resourcePackageService;

    @PostMapping(value = "/page")
    @Operation(summary = "误报信息分页查询")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<IPage<PageFalseAlarmVO>> pageFalseAlarm(@Parameter(description = "鉴权秘钥", required = true) @RequestParam("secretKey") String secretKey,
                                                                  @RequestBody FalseAlarmDTO falseAlarmDTO) {
        List<String> keyList = loginService.getKeys();
        if (!keyList.contains(secretKey)) {
            return ResponseResult.error(IConstants.NO_PERMISSION);
        }
        IPage<PageFalseAlarmVO> pageCloud = aiAlarmInfoService.pageFalseAlarm(falseAlarmDTO);
        return ResponseResult.success(pageCloud);
    }

    /**
     * 误报信息修改
     */
    @GetMapping(value = "/update")
    @Operation(summary = "误报信息修改")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<String> updateIsMisreport(@Parameter(description = "鉴权秘钥", required = true) @RequestParam("secretKey") String secretKey,
                                                    @Parameter(description = "误报信息ID", required = true) @RequestParam Long id,
                                                    @Parameter(description = "误报状态 1是误报  0否误报", required = true) @RequestParam boolean setConfirmMisreport) {


        List<String> keyList = loginService.getKeys();
        if (!keyList.contains(secretKey)) {
            return ResponseResult.error(IConstants.NO_PERMISSION);
        }
        AiAlarmInfoEntity aiAlarmInfoEntity = aiAlarmInfoService.getById(id);
        aiAlarmInfoEntity.setConfirmMisreport(setConfirmMisreport);
        return aiAlarmInfoService.updateById(aiAlarmInfoEntity) ? ResponseResult.success("修改成功") : ResponseResult.error("修改失败");
    }

    /**
     * 告警信息list
     */
    @GetMapping(value = "/listAlgorithm")
    @Operation(summary = "admin算法包配置list", description = "返回Map(id,name)")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "success", content = @Content(
                    schema = @Schema(implementation = Map.class)))})
    public ResponseResult<List<AiAlgorithmVO>> listAlgorithm(@Parameter(description = "鉴权秘钥", required = true) @RequestParam("secretKey") String secretKey) {
        List<String> keyList = loginService.getKeys();
        if (!keyList.contains(secretKey)) {
            return ResponseResult.error(IConstants.NO_PERMISSION);
        }
        List<AiAlgorithmVO> listAlgorithm = resourcePackageService.listAlgorithm();
        return ResponseResult.success(listAlgorithm);
    }

}
