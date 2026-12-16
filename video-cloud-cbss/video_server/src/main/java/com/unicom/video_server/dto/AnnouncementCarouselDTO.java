package com.unicom.video_server.dto;

import lombok.Data;
import javax.validation.constraints.NotNull;

@Data
public class AnnouncementCarouselDTO {
    @NotNull(message = "轮播开关不能为空")
    private Boolean enabled;
}
