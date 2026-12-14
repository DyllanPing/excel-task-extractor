package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.video_server.entity.AlarmPushConfigEntity;
import com.unicom.video_server.vo.PushConfigVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * AI预警推送方式配置Mapper
 */
@Mapper
public interface AlarmPushConfigMapper extends BaseMapper<AlarmPushConfigEntity> {

    /**
     * 分页查询推送方式配置（仅返回已推送市监局且已配置算法的设备×算法组合）
     */
    IPage<PushConfigVO> pagePushConfig(
            @Param("page") Page<PushConfigVO> page,
            @Param("regionIds") List<String> regionIds,
            @Param("equipmentName") String equipmentName,
            @Param("algorithmId") Integer algorithmId,
            @Param("pushMethod") Integer pushMethod);
}
