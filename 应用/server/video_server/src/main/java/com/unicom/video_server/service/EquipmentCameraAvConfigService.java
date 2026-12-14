package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.CameraAvConfigSaveDTO;
import com.unicom.video_server.entity.EquipmentCameraAvConfigEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.vo.CameraAvConfigDictVO;
import com.unicom.video_server.vo.CameraAvConfigVO;

public interface EquipmentCameraAvConfigService extends IService<EquipmentCameraAvConfigEntity> {

    /**
     * 获取音视频配置字典（下拉选项与数值范围）
     */
    CameraAvConfigDictVO getAvConfigDict();

    /**
     * 查询摄像头音视频配置回显（无配置记录时用默认值）
     */
    CameraAvConfigVO getAvConfigVO(EquipmentCameraEntity camera);

    /**
     * 全量保存音视频配置
     * <p>字段留空=保持原值；校验非法抛 {@code ServiceException}；
     * 配置无变化返回 false，有变化落库并返回 true（重启由调用方负责）</p>
     */
    boolean saveAvConfig(EquipmentCameraEntity camera, CameraAvConfigSaveDTO dto);
}
