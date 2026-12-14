package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import javax.validation.constraints.*;
import java.util.Date;

@Data
public class AnnouncementSaveDTO {
    private Long id;
    @NotBlank(message = "版本号不能为空")
    @Size(max = 50, message = "版本号不能超过50字符")
    private String version;
    @NotNull(message = "发布日期不能为空")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date releaseDate;
    @NotBlank(message = "公告概要不能为空")
    @Size(max = 500, message = "公告概要不能超过500字符")
    private String summary;
    @NotBlank(message = "公告内容不能为空")
    @Size(max = 20000, message = "公告内容不能超过20000字符")
    private String content;
    @NotNull(message = "公开预告开关不能为空")
    private Boolean publicPreviewEnabled;
    @NotNull(message = "预告上线时间不能为空")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date previewStartTime;
}
