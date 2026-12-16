package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.role_right_shiro.mapper.RegionMapper;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.vo.RegionVO;
import com.unicom.utils.OssUtil;
import com.unicom.video_server.dto.FalseAlarmDTO;
import com.unicom.video_server.entity.AiAlarmInfoEntity;
import com.unicom.video_server.mapper.AiAlarmInfoMapper;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.service.AiAlarmInfoService;
import com.unicom.video_server.vo.AiAlarmInfoVO;
import com.unicom.video_server.vo.AlarmTimelineVO;
import com.unicom.video_server.vo.PageFalseAlarmVO;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author marhoosh
 * @description 针对表【ai_alarm_info(智能预警信息表)】的数据库操作Service实现
 * @createDate 2024-08-09 14:23:50
 */
@Service
public class AiAlarmInfoServiceImpl extends ServiceImpl<AiAlarmInfoMapper, AiAlarmInfoEntity>
        implements AiAlarmInfoService {

    @Resource
    private AiAlarmInfoMapper aiAlarmInfoMapper;
    @Resource
    private EquipmentCameraMapper equipmentCameraMapper;
    @Resource
    private RegionMapper regionMapper;
    @Resource
    private RegionService regionService;

    @Override
    public IPage<AiAlarmInfoVO> pageEquipmentAiAlarm(String equipmentId, Integer pageNum, Integer pageSize, Integer algorithmId, String startTime, String endTime) {
        IPage<AiAlarmInfoVO> page = new Page<>(pageNum, pageSize);
        IPage<AiAlarmInfoVO> aiAlarmInfoVOIPage = aiAlarmInfoMapper.pageEquipmentAiAlarm(page, equipmentId, algorithmId, startTime, endTime);
        aiAlarmInfoVOIPage.getRecords().forEach(alarm -> alarm.setImageUrl(OssUtil.getObjectUrl(alarm.getImageUrl(), alarm.getBucketName())));
        return aiAlarmInfoVOIPage;
    }

    @Override
    public IPage<PageFalseAlarmVO> pageFalseAlarm(FalseAlarmDTO falseAlarmDTO) {
        List<String> regionIds = new ArrayList<>();
        if (falseAlarmDTO.getRegionId() != null && !falseAlarmDTO.getRegionId().isEmpty()) {
            String regionId = falseAlarmDTO.getRegionId();
            // 区域 id 规范化：前端/树可能传 430100，getChildren 按 sys_region.id 查询需 4301
            String normalizedId = regionService.normalizeRegionIdForTreeLookup(regionId);
            regionIds = regionMapper.getChildren(normalizedId).stream().map(RegionVO::getId).collect(Collectors.toList());
            // 规范化后补回原始 id，避免市本级（region_id=430100）数据被漏掉
            if (!regionId.equals(normalizedId)) {
                regionIds.add(regionId);
            }
        }
        IPage<PageFalseAlarmVO> page = aiAlarmInfoMapper.pageFalseAlarm(new Page<>(falseAlarmDTO.getPageNum(), falseAlarmDTO.getPageSize()),
                falseAlarmDTO.getAlgorithmId(), regionIds, falseAlarmDTO.getConfirmMisreport(),
                falseAlarmDTO.getStartTime(), falseAlarmDTO.getEndTime());
        page.getRecords().forEach(alarm -> alarm.setImageUrl(OssUtil.getObjectUrl(alarm.getImageName(), alarm.getBucketName())));
        return page;
    }

    @Override
    public IPage<AiAlarmInfoVO> pageUserAlarm(Long userId, Integer pageNum, Integer pageSize, Integer algorithmId, LocalDateTime startTime, LocalDateTime endTime, String equipmentName) {
        // 预查用户组关联的设备ID列表，避免在主查询里嵌套 4 层 LEFT JOIN 子查询（结果集不变，仅执行方式优化）
        List<Long> equipmentIds = equipmentCameraMapper.listEquipmentIdsByUserId(userId);

        IPage<AiAlarmInfoVO> page = new Page<>(pageNum, pageSize);
        IPage<AiAlarmInfoVO> aiAlarmInfoVOIPage = aiAlarmInfoMapper.pageUserAlarm(
                page, userId, equipmentIds, algorithmId, startTime, endTime, equipmentName);
        aiAlarmInfoVOIPage.getRecords().forEach(alarm -> alarm.setImageUrl(OssUtil.getObjectUrl(alarm.getImageUrl(), alarm.getBucketName())));
        return aiAlarmInfoVOIPage;
    }

    @Override
    public void removeDay(Integer day) {
        aiAlarmInfoMapper.removeDay(day);
    }

    @Override
    public List<AlarmTimelineVO> getAlarmTimeline(Long equipmentId, LocalDateTime startTime, LocalDateTime endTime, Integer algorithmId) {
        List<AlarmTimelineVO> list = aiAlarmInfoMapper.getAlarmTimeline(equipmentId, startTime, endTime, algorithmId);
        list.forEach(alarm -> alarm.setImageUrl(OssUtil.getObjectUrl(alarm.getImageUrl(), alarm.getBucketName())));
        return list;
    }
}




