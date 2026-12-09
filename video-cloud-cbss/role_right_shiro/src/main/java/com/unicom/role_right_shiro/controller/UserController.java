package com.unicom.role_right_shiro.controller;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.unicom.common.IConstants;
import com.unicom.config.OssConfig;
import com.unicom.role_right_shiro.dto.UserUpdateDTO;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.DataUtil;
import com.unicom.utils.OssUtil;
import com.unicom.utils.ResponseResult;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.*;

/**
 * @auth yangmao
 * @date 2024/8/22 15:08
 * @description
 */
@RestController
@RequestMapping("/user")
@Api(tags = "用户管理")
public class UserController {

    @Resource
    private UserService userService;

    @Resource
    private RegionService regionService;

    @Resource
    private OssConfig ossConfig;

    private final Set<String> allowedPicExtensions = new HashSet<>(Arrays.asList("bmp", "jpeg", "jpg", "gif","psd","tif","png"));

    private final Set<String> allowedPicMimeType = new HashSet<>(Arrays.asList("image/bmp", "image/gif", "image/tiff", "image/jpeg", "image/png"));


    @PostMapping("/update")
    @Operation(summary = "修改用户")
    public ResponseResult<String> update(@RequestBody UserUpdateDTO userUpdateDTO) {
        UserInfo user = SessionUserUtils.getUser();
        if (!Objects.equals(user.getId(), userUpdateDTO.getId())) {
            return ResponseResult.error(IConstants.NO_PERMISSION);
        }
        LambdaUpdateWrapper<UserEntity> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(UserEntity::getProfilePic, userUpdateDTO.getProfilePic()).eq(UserEntity::getId, userUpdateDTO.getId());
        userService.update(wrapper);
        return ResponseResult.success("修改成功");
    }
    @GetMapping("/getRegionId")
    @Operation(summary = "获取当前用户区域信息")
    public ResponseResult<Map<String, String>> getRegionId() {
        UserInfo currentUser = SessionUserUtils.getUser();
        String regionId = currentUser.getRegionId();
        Map<String, String> result = new HashMap<>();
        result.put("areaCode", regionId);
        if (regionId != null) {
            String normalizedId = regionService.normalizeRegionIdForTreeLookup(regionId);
            List<String> nameParts = new ArrayList<>();
            String currentId = normalizedId;
            while (currentId != null && !"0".equals(currentId)) {
                RegionEntity region = regionService.getById(currentId);
                if (region == null) break;
                nameParts.add(0, region.getExtName());
                currentId = region.getPid();
            }
            if (!nameParts.isEmpty()) {
                result.put("areaName", String.join("", nameParts));
            }
        }
        return ResponseResult.success(result);
    }

    @PostMapping("/uploadProfilePic")
    @Operation(summary = "上传头像文件")
    public ResponseResult<String> uploadProfilePic(@Parameter(name = "file", description = "图片文件", required = true) @RequestPart MultipartFile file) {
        if (file.getSize() > 10 * 1024 * 1024) {
            return ResponseResult.error("上传图像大小超过10M，请重新上传");
        }
        String type = DataUtil.getFileExtension(file).toLowerCase();
        //文件MIME类型
        String contentType = file.getContentType();
        //判断是否在允许上传的范围内
        if (!allowedPicExtensions.contains(type) || !allowedPicMimeType.contains(contentType)){
            return ResponseResult.error("上传图像格式错误，请重新上传");
        }

        UserInfo user = SessionUserUtils.getUser();
        String fileExtension = DataUtil.getFileExtension(file).toLowerCase(Locale.CHINA);
        String fileName = StringUtils.join(DataUtil.getFileRealName(file), "-", System.currentTimeMillis(), ".", fileExtension);
        try {
            OssUtil.uploadPicture(fileName, file, ossConfig.getBucketName());
        } catch (IOException e) {
            return ResponseResult.error("修改失败");
        }
        String picUrl = ossConfig.getEndPoint().replace("-internal", "") + "/" + ossConfig.getBucketName() + "/" + fileName;
        LambdaUpdateWrapper<UserEntity> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(UserEntity::getProfilePic, picUrl).eq(UserEntity::getId, user.getId());
        userService.update(wrapper);
        return ResponseResult.success("修改成功");
    }
}
