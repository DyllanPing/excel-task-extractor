package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.service.AnnouncementService;
import com.unicom.video_server.vo.AnnouncementPreviewVO;
import com.unicom.video_server.vo.AnnouncementVO;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import javax.validation.Valid;

@RestController
@RequestMapping("/announcement")
public class AnnouncementController {
    @Resource
    private AnnouncementService announcementService;

    @PostMapping("/save")
    public ResponseResult<String> save(@Valid @RequestBody AnnouncementSaveDTO dto) {
        return ResponseResult.success(String.valueOf(announcementService.saveAnnouncement(dto)));
    }

    @PostMapping("/publish")
    public ResponseResult<Void> publish(@Valid @RequestBody AnnouncementPublishDTO dto) {
        announcementService.publish(dto.getId());
        return ResponseResult.successWithoutData();
    }

    @PostMapping("/setCarousel")
    public ResponseResult<Void> setCarousel(@Valid @RequestBody AnnouncementCarouselDTO dto) {
        announcementService.setCarousel(dto.getEnabled());
        return ResponseResult.successWithoutData();
    }

    @GetMapping("/publicPreview")
    public ResponseResult<AnnouncementPreviewVO> publicPreview() {
        return ResponseResult.success(announcementService.publicPreview());
    }

    @GetMapping("/current")
    public ResponseResult<AnnouncementVO> current() {
        return ResponseResult.success(announcementService.current());
    }

    @PostMapping("/confirm")
    public ResponseResult<Void> confirm(@Valid @RequestBody AnnouncementConfirmDTO dto) {
        announcementService.confirm(dto.getVersion());
        return ResponseResult.successWithoutData();
    }

    @GetMapping("/page")
    public ResponseResult<IPage<AnnouncementVO>> page(@RequestParam(defaultValue = "1") int pageNum,
                                                     @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseResult.success(announcementService.pageAnnouncements(pageNum, pageSize));
    }

    @GetMapping("/getById")
    public ResponseResult<AnnouncementVO> getById(@RequestParam Long id) {
        return ResponseResult.success(announcementService.getAnnouncement(id));
    }
}
