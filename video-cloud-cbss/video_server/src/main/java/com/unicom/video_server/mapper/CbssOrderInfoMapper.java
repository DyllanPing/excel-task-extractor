package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.dto.CbssUserMobileDTO;
import com.unicom.video_server.po.CbssOrderInfoPO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yangmao
 * @date 2025-01-10 04:39
 * @description
 */
public interface CbssOrderInfoMapper extends BaseMapper<CbssOrderInfoPO> {

    List<CbssUserMobileDTO> getUserMobileList(@Param("userId") String userId, @Param("mobileNumber") String mobileNumber);

}
