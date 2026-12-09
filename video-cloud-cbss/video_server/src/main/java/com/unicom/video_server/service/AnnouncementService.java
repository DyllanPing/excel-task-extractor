package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.AnnouncementSaveDTO;
import com.unicom.video_server.entity.AnnouncementEntity;
import com.unicom.video_server.vo.AnnouncementPreviewVO;
import com.unicom.video_server.vo.AnnouncementVO;

public interface AnnouncementService extends IService<AnnouncementEntity> {
    Long saveAnnouncement(AnnouncementSaveDTO dto);
    void publish(Long id);
    void setCarousel(Boolean enabled);
    AnnouncementPreviewVO publicPreview();
    AnnouncementVO current();
    void confirm(String version);
    IPage<AnnouncementVO> pageAnnouncements(int pageNum, int pageSize);
    AnnouncementVO getAnnouncement(Long id);
}
