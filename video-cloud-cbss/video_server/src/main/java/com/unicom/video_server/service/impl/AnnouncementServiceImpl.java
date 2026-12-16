package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.video_server.dto.AnnouncementSaveDTO;
import com.unicom.video_server.entity.AnnouncementEntity;
import com.unicom.video_server.mapper.AnnouncementMapper;
import com.unicom.video_server.service.AnnouncementService;
import com.unicom.video_server.vo.AnnouncementPreviewVO;
import com.unicom.video_server.vo.AnnouncementVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.Resource;
import java.util.Date;

@Service
@Slf4j
public class AnnouncementServiceImpl extends ServiceImpl<AnnouncementMapper, AnnouncementEntity> implements AnnouncementService {
    @Resource
    private UserMapper userMapper;

    private UserEntity checkUser(boolean requireAdmin) {
        Long id = SessionUserUtils.getUser().getId();
        UserEntity account = id == null ? null : userMapper.getById(id);
        if (account == null || account.isDeleteStatus()) {
            throw new ServiceException("当前账号不可用");
        }
        // Platform super-admin is the real encrypted admin account, not a client/session role flag.
        if (requireAdmin && !isAdmin(account)) {
            throw new ServiceException("仅超级管理员可维护公告");
        }
        return account;
    }

    private boolean isAdmin(UserEntity account) {
        return AesEncryptUtil.aesEncrypt("admin").equals(account.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveAnnouncement(AnnouncementSaveDTO dto) {
        Long userId = checkUser(true).getId();
        AnnouncementEntity entity;
        if (dto.getId() == null) {
            entity = new AnnouncementEntity();
            entity.setCreateUser(userId);
            entity.setCreateTime(new Date());
            entity.setPublishStatus("draft");
        } else {
            entity = requireLocked(dto.getId());
            if (!"draft".equals(entity.getPublishStatus())) {
                throw new ServiceException("已发布公告不可修改，请创建新版本");
            }
        }
        entity.setVersion(dto.getVersion().trim());
        entity.setReleaseDate(dto.getReleaseDate());
        entity.setSummary(dto.getSummary());
        entity.setContent(dto.getContent());
        entity.setPublicPreviewEnabled(dto.getPublicPreviewEnabled());
        entity.setPreviewStartTime(dto.getPreviewStartTime());
        entity.setUpdateUser(userId);
        entity.setUpdateTime(new Date());
        try {
            int rows = dto.getId() == null ? baseMapper.insert(entity) : baseMapper.updateById(entity);
            if (rows != 1) throw new ServiceException("公告保存失败");
        } catch (DuplicateKeyException ex) {
            throw new ServiceException("公告版本已存在");
        }
        log.info("公告保存，operatorId={}，announcementId={}", userId, entity.getId());
        return entity.getId();
    }

    private AnnouncementEntity requireLocked(Long id) {
        AnnouncementEntity entity = baseMapper.lockById(id);
        if (entity == null) throw new ServiceException("公告不存在");
        return entity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(Long id) {
        Long userId = checkUser(true).getId();
        AnnouncementEntity entity = requireLocked(id);
        if ("published".equals(entity.getPublishStatus())) return;
        if (!"draft".equals(entity.getPublishStatus())) throw new ServiceException("公告状态无效");
        entity.setPublishStatus("published");
        entity.setUpdateUser(userId);
        entity.setUpdateTime(new Date());
        if (baseMapper.updateById(entity) != 1) throw new ServiceException("公告发布失败");
        log.info("公告发布，operatorId={}，announcementId={}", userId, id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setCarousel(Boolean enabled) {
        Long userId = checkUser(true).getId();
        if (enabled == null) throw new ServiceException("轮播开关不能为空");
        if (baseMapper.setCarousel(enabled, userId) != 1) throw new ServiceException("公告轮播配置缺失");
        log.info("公告轮播设置，operatorId={}，enabled={}", userId, enabled);
    }

    private LambdaQueryWrapper<AnnouncementEntity> latestPublished() {
        return new LambdaQueryWrapper<AnnouncementEntity>()
                .eq(AnnouncementEntity::getPublishStatus, "published")
                .orderByDesc(AnnouncementEntity::getReleaseDate, AnnouncementEntity::getId)
                .last("LIMIT 1");
    }

    @Override
    public AnnouncementPreviewVO publicPreview() {
        AnnouncementEntity entity = baseMapper.selectOne(latestPublished()
                .eq(AnnouncementEntity::getPublicPreviewEnabled, true)
                .le(AnnouncementEntity::getPreviewStartTime, new Date())
                .select(AnnouncementEntity::getVersion, AnnouncementEntity::getReleaseDate,
                        AnnouncementEntity::getSummary, AnnouncementEntity::getPreviewStartTime));
        if (entity == null) return null;
        AnnouncementPreviewVO vo = new AnnouncementPreviewVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }

    @Override
    public AnnouncementVO current() {
        Long userId = checkUser(false).getId();
        AnnouncementEntity entity = baseMapper.selectOne(latestPublished());
        if (entity == null) return null;
        AnnouncementVO vo = toVO(entity);
        vo.setConfirmed(baseMapper.countConfirmation(userId, entity.getVersion()) > 0);
        Boolean carousel = baseMapper.getCarousel();
        if (carousel == null) throw new ServiceException("公告轮播配置缺失");
        vo.setCarouselEnabled(carousel);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(String version) {
        Long userId = checkUser(false).getId();
        if (version == null || version.trim().isEmpty() || version.length() > 50) {
            throw new ServiceException("公告版本无效");
        }
        String key = version.trim();
        AnnouncementEntity entity = baseMapper.selectOne(new LambdaQueryWrapper<AnnouncementEntity>()
                .eq(AnnouncementEntity::getVersion, key).eq(AnnouncementEntity::getPublishStatus, "published"));
        if (entity == null) throw new ServiceException("已发布公告不存在");
        baseMapper.confirm(userId, key);
        log.info("公告确认，operatorId={}，announcementId={}", userId, entity.getId());
    }

    @Override
    public IPage<AnnouncementVO> pageAnnouncements(int pageNum, int pageSize) {
        boolean admin = isAdmin(checkUser(false));
        if (pageNum < 1 || pageSize < 1 || pageSize > 100) throw new ServiceException("分页参数无效，每页最多100条");
        IPage<AnnouncementEntity> page = baseMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<AnnouncementEntity>()
                        // 登录用户可查看历史公告，草稿仅供超管维护。
                        .eq(!admin, AnnouncementEntity::getPublishStatus, "published")
                        .select(AnnouncementEntity::getId, AnnouncementEntity::getVersion,
                                AnnouncementEntity::getReleaseDate, AnnouncementEntity::getSummary,
                                AnnouncementEntity::getPublishStatus, AnnouncementEntity::getPublicPreviewEnabled,
                                AnnouncementEntity::getPreviewStartTime)
                        .orderByDesc(AnnouncementEntity::getReleaseDate, AnnouncementEntity::getId));
        return page.convert(this::toVO);
    }

    @Override
    public AnnouncementVO getAnnouncement(Long id) {
        boolean admin = isAdmin(checkUser(false));
        AnnouncementEntity entity = baseMapper.selectById(id);
        if (entity == null || (!admin && !"published".equals(entity.getPublishStatus()))) {
            throw new ServiceException("公告不存在");
        }
        return toVO(entity);
    }

    private AnnouncementVO toVO(AnnouncementEntity entity) {
        AnnouncementVO vo = new AnnouncementVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
