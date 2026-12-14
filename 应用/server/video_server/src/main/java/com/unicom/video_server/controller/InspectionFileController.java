package com.unicom.video_server.controller;

import com.unicom.config.OssConfig;
import com.unicom.utils.OssUtil;
import com.unicom.utils.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@RestController
@RequestMapping("/inspection/file")
public class InspectionFileController {

    @Resource
    private OssConfig ossConfig;

    private final Set<String> allowedPicExtensions = new HashSet<>(Arrays.asList("bmp", "jpeg", "jpg", "gif", "psd", "tif", "png"));
    private final Set<String> allowedPicMimeType = new HashSet<>(Arrays.asList("image/bmp", "image/gif", "image/tiff", "image/jpeg", "image/png"));

    @PostMapping("/upload")
    @Operation(summary = "上传文件")
    public ResponseResult<String> upload(@RequestPart MultipartFile file) {
        if (file.getSize() > 10 * 1024 * 1024) {
            return ResponseResult.error("上传文件大小超过10M，请重新上传");
        }

        String type = getFileExtension(file).toLowerCase();
        String contentType = file.getContentType();
        // 校验文件后缀与 MIME 类型
        if (!allowedPicExtensions.contains(type) || !allowedPicMimeType.contains(contentType)) {
            return ResponseResult.error("上传文件格式错误，请重新上传");
        }
        // 校验文件头（魔数），防止伪造后缀与 MIME 类型上传非图片文件
        if (!isValidImageContent(file, type)) {
            return ResponseResult.error("上传文件内容校验失败，请重新上传");
        }

        String fileExtension = getFileExtension(file).toLowerCase();
        String fileName = StringUtils.join(getFileRealName(file), "-", System.currentTimeMillis(), ".", fileExtension);
        try {
            OssUtil.uploadPicture(fileName, file, ossConfig.getBucketName());
        } catch (IOException e) {
            return ResponseResult.error("上传失败");
        }
        String picUrl = ossConfig.getEndPoint().replace("-internal", "") + "/" + ossConfig.getBucketName() + "/" + fileName;
        return ResponseResult.success(picUrl);
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(MultipartFile file) {
        String originalName = file.getOriginalFilename();
        if (originalName != null && originalName.contains(".")) {
            return originalName.substring(originalName.lastIndexOf(".") + 1);
        }
        return "";
    }

    /**
     * 获取文件原始名（不含扩展名）
     */
    private String getFileRealName(MultipartFile file) {
        String originalName = file.getOriginalFilename();
        if (originalName != null && originalName.contains(".")) {
            return originalName.substring(0, originalName.lastIndexOf("."));
        }
        return originalName != null ? originalName : "file";
    }

    /**
     * 校验文件头（魔数）是否与后缀声明的图片类型一致
     */
    private boolean isValidImageContent(MultipartFile file, String extension) {
        byte[] header = new byte[8];
        int read;
        try (InputStream in = file.getInputStream()) {
            read = in.read(header);
        } catch (IOException e) {
            return false;
        }
        if (read < 8) {
            return false;
        }
        switch (extension) {
            case "jpg":
            case "jpeg":
                return (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
            case "png":
                return (header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G'
                        && (header[4] & 0xFF) == 0x0D && (header[5] & 0xFF) == 0x0A
                        && (header[6] & 0xFF) == 0x1A && (header[7] & 0xFF) == 0x0A;
            case "gif":
                return header[0] == 'G' && header[1] == 'I' && header[2] == 'F' && header[3] == '8';
            case "bmp":
                return header[0] == 'B' && header[1] == 'M';
            case "psd":
                return header[0] == '8' && header[1] == 'B' && header[2] == 'P' && header[3] == 'S';
            case "tif":
                return ((header[0] & 0xFF) == 0x49 && (header[1] & 0xFF) == 0x49 && (header[2] & 0xFF) == 0x2A && (header[3] & 0xFF) == 0x00)
                        || ((header[0] & 0xFF) == 0x4D && (header[1] & 0xFF) == 0x4D && (header[2] & 0xFF) == 0x00 && (header[3] & 0xFF) == 0x2A);
            default:
                return false;
        }
    }
}
