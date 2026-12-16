package com.unicom.video_server.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class AnnouncementConfirmDTO {
    @NotBlank(message = "版本号不能为空")
    @Size(max = 50, message = "版本号不能超过50字符")
    private String version;
}
