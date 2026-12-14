package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.dto.AdminUserAddDTO;
import com.unicom.role_right_shiro.dto.AdminUserEditDTO;
import com.unicom.role_right_shiro.dto.AdminUserQueryDTO;
import com.unicom.role_right_shiro.dto.AdminUserResetPasswordDTO;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.AdminUserVO;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.ResponseResult;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin/account")
@Api(tags = "管理员账号管理")
@Slf4j
public class AdminAccountController {

    @Resource
    private UserService userService;

    @Resource
    private RegionService regionService;

    @GetMapping("/page")
    @Operation(summary = "管理员账号分页列表")
    public ResponseResult<IPage<AdminUserVO>> page(AdminUserQueryDTO dto) {
        UserInfo currentUser = SessionUserUtils.getUser();
        List<String> regionIds = resolveRegionIds(currentUser, dto.getRegionId());
        IPage<AdminUserVO> page = userService.pageAdminUser(dto.getPageNum(), dto.getPageSize(),
                regionIds, dto.getUsername(), dto.getRealName(), AesEncryptUtil.KEY, dto.getUserType());
        return ResponseResult.success(page);
    }

    @PostMapping("/add")
    @Operation(summary = "新增管理员账号")
    public ResponseResult<String> add(@Valid @RequestBody AdminUserAddDTO dto) {
        UserInfo currentUser = SessionUserUtils.getUser();
        String regionId = dto.getRegionId();
        if (regionId != null && regionId.length() == 4) {
            regionId = regionId + "00";
            dto.setRegionId(regionId);
        }
        checkRegionPermission(currentUser, dto.getRegionId());
        userService.addAdminUser(dto);
        return ResponseResult.success("新增成功");
    }

    @PostMapping("/update")
    @Operation(summary = "编辑管理员账号")
    public ResponseResult<String> update(@Valid @RequestBody AdminUserEditDTO dto) {
        UserInfo currentUser = SessionUserUtils.getUser();
        if (dto.getRegionId() != null) {
            checkRegionPermission(currentUser, dto.getRegionId());
        }
        if (dto.getRegionId() != null && dto.getRegionId().length() == 4) {
            dto.setRegionId(dto.getRegionId() + "00");
        }
        userService.updateAdminUser(dto);
        return ResponseResult.success("编辑成功");
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除管理员账号")
    public ResponseResult<String> delete(@RequestParam Long id) {
        userService.deleteAdminUser(id);
        return ResponseResult.success("删除成功");
    }

    @PostMapping("/resetPassword")
    @Operation(summary = "重置密码")
    public ResponseResult<String> resetPassword(@Valid @RequestBody AdminUserResetPasswordDTO dto) {
        userService.resetPassword(dto.getId());
        return ResponseResult.success("重置密码成功");
    }



    private List<String> resolveRegionIds(UserInfo currentUser, String queryRegionId) {
        if (queryRegionId != null && !queryRegionId.isEmpty()) {
            List<String> variants = regionService.getRegionIdVariantsForMatch(queryRegionId);
            List<String> allIds = new ArrayList<>(variants);
            // 查子区域时同时匹配 4 位和 6 位
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RegionEntity> childQuery =
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RegionEntity>()
                            .in(RegionEntity::getPid, variants);
            List<RegionEntity> children = regionService.list(childQuery);
            allIds.addAll(children.stream().map(RegionEntity::getId).collect(Collectors.toList()));
            // 长度为 4 的补 00 成 6 位，兼容两种格式
            List<String> padded = allIds.stream()
                    .filter(id -> id != null && id.length() == 4)
                    .map(id -> id + "00")
                    .collect(Collectors.toList());
            allIds.addAll(padded);
            return allIds;
        }
        Integer isCityAccount = currentUser.getIsCityAccount();
        if (isCityAccount != null && isCityAccount == 1 && currentUser.getRegionId() != null) {
            List<String> variants = regionService.getRegionIdVariantsForMatch(currentUser.getRegionId());
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RegionEntity> childQuery =
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RegionEntity>()
                            .in(RegionEntity::getPid, variants);
            List<RegionEntity> children = regionService.list(childQuery);
            List<String> result = children.stream().map(RegionEntity::getId).collect(Collectors.toList());
            if (result.isEmpty()) {
                // 县级无子区域，返回不可能匹配的值，避免空列表导致 SQL 跳过过滤查出全部
                result.add("-1");
            }
            return result;
        }
        return null;
    }

    private void checkRegionPermission(UserInfo currentUser, String targetRegionId) {
        Integer isCityAccount = currentUser.getIsCityAccount();
        if (isCityAccount != null && isCityAccount == 1 && currentUser.getRegionId() != null) {
            String currentRegionId = currentUser.getRegionId();
            // 后两位为 00 就截掉
            if (currentRegionId.length() == 6 && currentRegionId.endsWith("00")) {
                currentUser.setRegionId(currentRegionId.substring(0, currentRegionId.length() - 2));
            }
            String normalizedCurrent = regionService.normalizeRegionIdForTreeLookup(currentUser.getRegionId());
            String normalizedTarget = regionService.normalizeRegionIdForTreeLookup(targetRegionId);
            if (!normalizedCurrent.equals(normalizedTarget)) {
                List<RegionEntity> children = regionService.list(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RegionEntity>()
                                .eq(RegionEntity::getPid, currentUser.getRegionId()));
                boolean inSubRegion = children.stream()
                        .anyMatch(c -> c.getId().equals(normalizedTarget));
                if (!inSubRegion) {
                    throw new ServiceException("权限不足");
                }
            }
        }
    }
}
