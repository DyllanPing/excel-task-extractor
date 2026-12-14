package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AnnouncementVO extends AnnouncementPreviewVO {
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;
    private String content;
    private String publishStatus;
    private Boolean publicPreviewEnabled;
    private Boolean confirmed;
    private Boolean carouselEnabled;
}
