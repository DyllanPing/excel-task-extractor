package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.handler.ServiceException;
import com.unicom.video_server.dto.CameraAvConfigSaveDTO;
import com.unicom.video_server.entity.EquipmentCameraAvConfigEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.enums.CameraAvConfigDictEnum;
import com.unicom.video_server.mapper.EquipmentCameraAvConfigMapper;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.service.EquipmentCameraAvConfigService;
import com.unicom.video_server.utils.StringUtils;
import com.unicom.video_server.vo.CameraAvConfigDictVO;
import com.unicom.video_server.vo.CameraAvConfigVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class EquipmentCameraAvConfigServiceImpl extends ServiceImpl<EquipmentCameraAvConfigMapper, EquipmentCameraAvConfigEntity> implements EquipmentCameraAvConfigService {

    @Resource
    private EquipmentCameraMapper equipmentCameraMapper;

    @Override
    public CameraAvConfigDictVO getAvConfigDict() {
        CameraAvConfigDictVO vo = new CameraAvConfigDictVO();
        vo.setDarkMode(toOptions(Arrays.stream(CameraAvConfigDictEnum.DarkModeEnum.values())
                .filter(mode -> mode != CameraAvConfigDictEnum.DarkModeEnum.BLACK_WHITE)
                .toArray(CameraAvConfigDictEnum.DarkModeEnum[]::new)));
        vo.setLightMode(toOptions(CameraAvConfigDictEnum.LightModeEnum.values()));
        vo.setVideoFormat(toOptions(CameraAvConfigDictEnum.VideoFormatEnum.values()));
        vo.setVideoControl(toOptions(CameraAvConfigDictEnum.VideoControlEnum.values()));
        vo.setVideoResolution(toOptions(CameraAvConfigDictEnum.VideoResolutionEnum.values()));
        vo.setAudioFormat(toOptions(CameraAvConfigDictEnum.AudioFormatEnum.values()));
        vo.setAudioSamplingRat(toOptions(CameraAvConfigDictEnum.AudioSamplingRatEnum.values()));
        vo.setVideoAngle(toOptions(CameraAvConfigDictEnum.VideoAngleEnum.values()));
        vo.setVideoBitRate(new CameraAvConfigDictVO.NumberRange(CameraAvConfigDictEnum.BIT_RATE_MIN, CameraAvConfigDictEnum.BIT_RATE_MAX, CameraAvConfigDictEnum.BIT_RATE_DEFAULT));
        vo.setVideoFPS(new CameraAvConfigDictVO.NumberRange(CameraAvConfigDictEnum.FPS_MIN, CameraAvConfigDictEnum.FPS_MAX, CameraAvConfigDictEnum.FPS_DEFAULT));
        vo.setVideoIFG(new CameraAvConfigDictVO.NumberRange(CameraAvConfigDictEnum.IFG_MIN, CameraAvConfigDictEnum.IFG_MAX, CameraAvConfigDictEnum.IFG_DEFAULT));
        return vo;
    }

    @Override
    public CameraAvConfigVO getAvConfigVO(EquipmentCameraEntity camera) {
        CameraAvConfigVO vo = new CameraAvConfigVO();
        EquipmentCameraAvConfigEntity config = this.getById(camera.getId());
        vo.setVideoFormat(StringUtils.isNotEmpty(camera.getVideoFormat()) ? camera.getVideoFormat() : CameraAvConfigDictEnum.VIDEO_FORMAT_DEFAULT);
        vo.setDarkMode(config != null && StringUtils.isNotEmpty(config.getDarkMode()) ? config.getDarkMode() : CameraAvConfigDictEnum.DARK_MODE_DEFAULT);
        vo.setLightMode(config != null && StringUtils.isNotEmpty(config.getLightMode()) ? config.getLightMode() : CameraAvConfigDictEnum.LIGHT_MODE_DEFAULT);
        vo.setVideoControl(config != null && StringUtils.isNotEmpty(config.getVideoControl()) ? config.getVideoControl() : CameraAvConfigDictEnum.VIDEO_CONTROL_DEFAULT);
        vo.setVideoBitRateOpt(config != null && StringUtils.isNotEmpty(config.getVideoBitRateOpt()) ? config.getVideoBitRateOpt() : CameraAvConfigDictEnum.BIT_RATE_DEFAULT);
        vo.setVideoResolution(config != null && StringUtils.isNotEmpty(config.getVideoResolution()) ? config.getVideoResolution() : CameraAvConfigDictEnum.VIDEO_RESOLUTION_DEFAULT);
        vo.setVideoFPS(config != null && StringUtils.isNotEmpty(config.getVideoFPS()) ? config.getVideoFPS() : CameraAvConfigDictEnum.FPS_DEFAULT);
        vo.setVideoIFG(config != null && StringUtils.isNotEmpty(config.getVideoIFG()) ? config.getVideoIFG() : CameraAvConfigDictEnum.IFG_DEFAULT);
        vo.setAudioFormat(config != null && StringUtils.isNotEmpty(config.getAudioFormat()) ? config.getAudioFormat() : CameraAvConfigDictEnum.AUDIO_FORMAT_DEFAULT);
        vo.setAudioSamplingRat(config != null && StringUtils.isNotEmpty(config.getAudioSamplingRat()) ? config.getAudioSamplingRat() : CameraAvConfigDictEnum.AUDIO_SAMPLING_DEFAULT);
        vo.setVideoAngle(camera.getVideoAngle() != null ? camera.getVideoAngle().toString() : CameraAvConfigDictEnum.VIDEO_ANGLE_DEFAULT);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveAvConfig(EquipmentCameraEntity camera, CameraAvConfigSaveDTO dto) {
        validate(dto);
        // 数字字段去除首尾空白，保证落库值规范
        dto.setVideoBitRateOpt(trimQuietly(dto.getVideoBitRateOpt()));
        dto.setVideoFPS(trimQuietly(dto.getVideoFPS()));
        dto.setVideoIFG(trimQuietly(dto.getVideoIFG()));

        // 现值加载：无配置记录时用与下发链路一致的兜底默认值，并标记为待插入
        EquipmentCameraAvConfigEntity config = this.getById(camera.getId());
        boolean created = config == null;
        if (created) {
            config = new EquipmentCameraAvConfigEntity();
            config.setEquipmentId(camera.getId());
            config.setDarkMode(CameraAvConfigDictEnum.DARK_MODE_DEFAULT);
            config.setLightMode(CameraAvConfigDictEnum.LIGHT_MODE_DEFAULT);
            config.setVideoControl(CameraAvConfigDictEnum.VIDEO_CONTROL_DEFAULT);
            config.setVideoBitRateOpt(CameraAvConfigDictEnum.BIT_RATE_DEFAULT);
            config.setVideoResolution(CameraAvConfigDictEnum.VIDEO_RESOLUTION_DEFAULT);
            config.setVideoFPS(CameraAvConfigDictEnum.FPS_DEFAULT);
            config.setVideoIFG(CameraAvConfigDictEnum.IFG_DEFAULT);
            config.setAudioFormat(CameraAvConfigDictEnum.AUDIO_FORMAT_DEFAULT);
            config.setAudioSamplingRat(CameraAvConfigDictEnum.AUDIO_SAMPLING_DEFAULT);
        }

        // 与现值对比，留空=保持原值
        boolean avChanged = false;
        avChanged |= applyIfChanged(config::setDarkMode, config.getDarkMode(), dto.getDarkMode());
        avChanged |= applyIfChanged(config::setLightMode, config.getLightMode(), dto.getLightMode());
        avChanged |= applyIfChanged(config::setVideoControl, config.getVideoControl(), dto.getVideoControl());
        avChanged |= applyIfChanged(config::setVideoBitRateOpt, config.getVideoBitRateOpt(), dto.getVideoBitRateOpt());
        avChanged |= applyIfChanged(config::setVideoResolution, config.getVideoResolution(), dto.getVideoResolution());
        avChanged |= applyIfChanged(config::setVideoFPS, config.getVideoFPS(), dto.getVideoFPS());
        avChanged |= applyIfChanged(config::setVideoIFG, config.getVideoIFG(), dto.getVideoIFG());
        avChanged |= applyIfChanged(config::setAudioFormat, config.getAudioFormat(), dto.getAudioFormat());
        avChanged |= applyIfChanged(config::setAudioSamplingRat, config.getAudioSamplingRat(), dto.getAudioSamplingRat());
        // 无配置记录时无论是否有字段变化都补插一行，保证「不存在则插入」；返回值仍只反映真实变化
        if (avChanged || created) {
            this.saveOrUpdate(config);
        }

        // 视频编码格式保存在设备表，与下发链路（equipment_camera.video_format）保持一致
        boolean formatChanged = false;
        if (StringUtils.isNotEmpty(dto.getVideoFormat())) {
            String currentFormat = StringUtils.isNotEmpty(camera.getVideoFormat()) ? camera.getVideoFormat() : CameraAvConfigDictEnum.VIDEO_FORMAT_DEFAULT;
            if (!dto.getVideoFormat().equals(currentFormat)) {
                EquipmentCameraEntity update = new EquipmentCameraEntity();
                update.setId(camera.getId());
                update.setVideoFormat(dto.getVideoFormat());
                equipmentCameraMapper.updateById(update);
                formatChanged = true;
            }
        }

        // 图像上下翻转与翻转接口共用 equipment_camera.video_angle，此处按绝对取值更新
        boolean angleChanged = false;
        if (StringUtils.isNotEmpty(dto.getVideoAngle())) {
            String currentAngle = camera.getVideoAngle() != null ? camera.getVideoAngle().toString() : CameraAvConfigDictEnum.VIDEO_ANGLE_DEFAULT;
            if (!dto.getVideoAngle().equals(currentAngle)) {
                EquipmentCameraEntity update = new EquipmentCameraEntity();
                update.setId(camera.getId());
                update.setVideoAngle(Integer.valueOf(dto.getVideoAngle()));
                equipmentCameraMapper.updateById(update);
                angleChanged = true;
            }
        }

        return avChanged || formatChanged || angleChanged;
    }

    /**
     * 保存前合法性校验，留空表示保持原值不做校验，非法取值抛业务异常
     */
    private void validate(CameraAvConfigSaveDTO dto) {
        requireDict(CameraAvConfigDictEnum.DarkModeEnum.values(), dto.getDarkMode(), "夜间模式");
        requireDict(CameraAvConfigDictEnum.LightModeEnum.values(), dto.getLightMode(), "补光灯模式");
        requireDict(CameraAvConfigDictEnum.VideoFormatEnum.values(), dto.getVideoFormat(), "视频编码格式");
        requireDict(CameraAvConfigDictEnum.VideoControlEnum.values(), dto.getVideoControl(), "码流控制");
        requireDict(CameraAvConfigDictEnum.VideoResolutionEnum.values(), dto.getVideoResolution(), "视频分辨率");
        requireDict(CameraAvConfigDictEnum.AudioFormatEnum.values(), dto.getAudioFormat(), "音频编码格式");
        requireDict(CameraAvConfigDictEnum.AudioSamplingRatEnum.values(), dto.getAudioSamplingRat(), "音频采样率");
        requireDict(CameraAvConfigDictEnum.VideoAngleEnum.values(), dto.getVideoAngle(), "图像上下翻转");
        requireNumber(dto.getVideoBitRateOpt(), CameraAvConfigDictEnum.BIT_RATE_MIN, CameraAvConfigDictEnum.BIT_RATE_MAX, "视频码率");
        requireNumber(dto.getVideoFPS(), CameraAvConfigDictEnum.FPS_MIN, CameraAvConfigDictEnum.FPS_MAX, "视频帧率");
        requireNumber(dto.getVideoIFG(), CameraAvConfigDictEnum.IFG_MIN, CameraAvConfigDictEnum.IFG_MAX, "I帧间隔");
    }

    private void requireDict(CameraAvConfigDictEnum.DictEnum[] values, String value, String fieldName) {
        if (StringUtils.isEmpty(value)) {
            return;
        }
        if (!CameraAvConfigDictEnum.contains(values, value)) {
            throw new ServiceException(fieldName + "取值非法");
        }
    }

    private void requireNumber(String value, int min, int max, String fieldName) {
        if (StringUtils.isEmpty(value)) {
            return;
        }
        int num;
        try {
            num = Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new ServiceException(fieldName + "必须为整数");
        }
        if (num < min || num > max) {
            throw new ServiceException(fieldName + "取值范围：" + min + "-" + max);
        }
    }

    private List<CameraAvConfigDictVO.Option> toOptions(CameraAvConfigDictEnum.DictEnum[] values) {
        return Arrays.stream(values)
                .map(e -> new CameraAvConfigDictVO.Option(e.getValue(), e.getLabel()))
                .collect(Collectors.toList());
    }

    /**
     * 新值非空且与现值不同时应用变更
     *
     * @return 是否发生变更
     */
    private boolean applyIfChanged(java.util.function.Consumer<String> setter, String current, String newValue) {
        if (StringUtils.isEmpty(newValue) || newValue.equals(current)) {
            return false;
        }
        setter.accept(newValue);
        return true;
    }

    private String trimQuietly(String value) {
        return StringUtils.isNotEmpty(value) ? value.trim() : value;
    }
}
