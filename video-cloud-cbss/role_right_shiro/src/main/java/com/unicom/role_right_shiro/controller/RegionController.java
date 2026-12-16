package com.unicom.role_right_shiro.controller;

import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.RegionVO;
import com.unicom.utils.ResponseResult;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author LongYingzuo
 */

@RestController
@RequestMapping("/region")
@Api(tags = "区域管理")
public class RegionController {

    @Resource
    private RegionService regionService;

    @GetMapping(value = "/regionTree")
    @Operation(summary = "地区树", description = "湖南地区，树结构；地市账号仅返回当前地市及其下级的子树")
    public ResponseResult<List<RegionVO>> getRegions() {
        String rootRegionId = null;
        try {
            // 地市账号（isCityAccount=1）只返回以当前 regionId 为根的子树，其它账号或未登录返回完整树
            if (SessionUserUtils.getUser().getIsCityAccount() != null
                    && SessionUserUtils.getUser().getIsCityAccount() == 1
                    && SessionUserUtils.getUser().getRegionId() != null) {
                rootRegionId = SessionUserUtils.getUser().getRegionId();
            }
        } catch (Exception ignored) {
            // 未登录或无会话时不传 rootRegionId，返回完整树
        }
        return ResponseResult.success(regionService.getRegionTree(rootRegionId));
    }
}
