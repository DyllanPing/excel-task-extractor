package com.unicom.video_server.dto;

import lombok.Data;
import javax.validation.constraints.NotNull;

@Data
public class AnnouncementPublishDTO {
    @NotNull(message = "公告ID不能为空")
    private Long id;
}
