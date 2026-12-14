package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.dto.CbssAttrInfoDTO;
import com.unicom.video_server.mapper.CbssAttrInfoMapper;
import com.unicom.video_server.po.CbssAttrInfoPO;
import com.unicom.video_server.service.CbssAttrInfoService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

/**
 * @author yangmao
 * @date 2025-01-10 04:37
 * @description
 */
@Service
public class CbssAttrInfoServiceImpl extends ServiceImpl<CbssAttrInfoMapper, CbssAttrInfoPO> implements CbssAttrInfoService {

    @Override
    public CbssAttrInfoPO cbssAttrInfoDtoTrans(CbssAttrInfoDTO cbssAttrInfoDTO) {
        CbssAttrInfoPO cbssAttrInfoPO = new CbssAttrInfoPO();
        BeanUtils.copyProperties(cbssAttrInfoDTO, cbssAttrInfoPO);
//        cbssAttrInfoPO.setServiceItemId(serviceItemId);
        return cbssAttrInfoPO;
    }
}
