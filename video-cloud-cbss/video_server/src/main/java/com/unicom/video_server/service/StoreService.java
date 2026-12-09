package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.video_server.dto.StoreSaveDTO;
import com.unicom.video_server.entity.StoreEntity;
import com.unicom.video_server.vo.StoreDeviceVO;
import com.unicom.video_server.vo.StoreVO;

import java.util.List;

public interface StoreService extends IService<StoreEntity> {

    List<StoreVO> listByOwner(Long enterpriseId, String keyword, String city, String region);

    Page<StoreVO> pageByOwner(Long enterpriseId, Integer pageNum, Integer pageSize, String keyword, String city, String region);

    StoreVO detail(Long storeId);

    StoreVO saveStore(StoreSaveDTO dto);

    StoreVO updateStore(Long id, StoreSaveDTO dto);

    StoreVO updateStoreDevices(Long id, List<Long> deviceIds);

    void deleteStore(Long id);

    List<StoreDeviceVO> availableDevices(Long storeId, Long userId, Long enterpriseId);

    List<StoreVO> listByCity(Long enterpriseId, String city);

    void unbindDevice(Long storeId, Long deviceId);
}
