package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.video_server.dto.CbssOrderInfoBodyDTO;
import com.unicom.video_server.dto.CbssUserMobileDTO;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.po.CbssOrderInfoPO;
import com.unicom.video_server.vo.CbssUserVerificationVO;

import java.util.List;

/**
 * @author yangmao
 * @date 2025-01-10 04:39
 * @description
 */
public interface CbssOrderInfoService extends IService<CbssOrderInfoPO> {

    /**
     * 获取绑定当前用户和手机号的信息
     * @param userId
     * @param mobileNumber
     * @return
     */
    List<CbssUserMobileDTO> getUserMobileList(String userId, String mobileNumber);

    /**
     * 校验手机号是否被占用，并返回被占用的用户编号
     * @param userId
     * @param mobileNumber
     * @return
     */
    CbssUserVerificationVO userMobileVerify(String userId, String mobileNumber);

    /**
     * cbss过来的订单，生成资源包
     * @param cbssOrderInfoBodyDTO
     * @return
     */
    void orderInfoAdd(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO);

    /**
     * cbss过来的订单，暂停资源包
     * @param cbssOrderInfoBodyDTO
     */
    void orderInfoStop(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO);

//    /**
//     * cbss过来的订单，取消资源包
//     * @param cbssOrderInfoBodyDTO
//     */
//    void orderInfoCanncel(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO);

    /**
     * cbss过来的订单，重启资源包
     * @param cbssOrderInfoBodyDTO
     */
    void orderInfoRestart(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO);

    /**
     * cbss过来的订单，修改资源包
     * @param cbssOrderInfoBodyDTO
     */
    void orderInfoChange(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO);

    /**
     * cbss过来的订单，撤销订单
     * @param cbssOrderInfoBodyDTO
     */
    void orderInfoRevoke(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO);

    void orderInfoRent(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO);

    /**
     * 批量解绑设备
     * @param list
     */
    void unbindEquipment(List<EquipmentCameraEntity> list,boolean isExpired);

    /**
     * 用户添加/修改
     * @param cbssOrderInfoBodyDTO
     * @return
     */
    UserEntity userSaveOrUpdate(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO);


    /**
     * 解绑单个设备
     * @param equipmentCameraEntity
     */
    void unbind(EquipmentCameraEntity equipmentCameraEntity);

}
