package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.CbssAttrInfoDTO;
import com.unicom.video_server.po.CbssAttrInfoPO;

/**
 * @author yangmao
 * @date 2025-01-10 04:37
 * @description
 */
public interface CbssAttrInfoService extends IService<CbssAttrInfoPO> {

    CbssAttrInfoPO cbssAttrInfoDtoTrans(CbssAttrInfoDTO cbssAttrInfoDTO);
}
