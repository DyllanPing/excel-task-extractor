package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.InspectionRecordEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.video_server.vo.StoreMonthlyVO;
import java.time.LocalDateTime;

@Mapper
public interface InspectionRecordMapper extends BaseMapper<InspectionRecordEntity> {
    IPage<StoreMonthlyVO> pageStoreMonthly(@Param("page") Page<StoreMonthlyVO> page,
            @Param("enterpriseId") Long enterpriseId, @Param("role") String role,
            @Param("userId") Long userId, @Param("currentStoreId") Long currentStoreId,
            @Param("storeId") Long storeId, @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);
}
