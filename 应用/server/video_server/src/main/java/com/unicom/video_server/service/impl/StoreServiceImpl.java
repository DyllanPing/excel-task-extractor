package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.enums.OnlineStatusEnums;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.video_server.dto.StoreSaveDTO;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.StoreDeviceRelationEntity;
import com.unicom.video_server.entity.StoreEntity;
import com.unicom.video_server.entity.UserInspectionRoleEntity;
import com.unicom.video_server.entity.WorkOrderEntity;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.mapper.StoreDeviceRelationMapper;
import com.unicom.video_server.mapper.StoreMapper;
import com.unicom.video_server.mapper.UserInspectionRoleMapper;
import com.unicom.video_server.mapper.WorkOrderMapper;
import com.unicom.video_server.service.StoreService;
import com.unicom.video_server.vo.StoreDeviceVO;
import com.unicom.video_server.vo.StoreVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class StoreServiceImpl extends ServiceImpl<StoreMapper, StoreEntity> implements StoreService {

    @Resource
    private StoreMapper storeMapper;

    @Resource
    private StoreDeviceRelationMapper storeDeviceRelationMapper;

    @Resource
    private EquipmentCameraMapper equipmentCameraMapper;

    @Resource
    private UserInspectionRoleMapper userInspectionRoleMapper;

    @Resource
    private WorkOrderMapper workOrderMapper;

    @Resource
    private com.unicom.video_server.service.InspectionAccessService inspectionAccessService;

    @Override
    public List<StoreVO> listByOwner(Long enterpriseId, String keyword, String city, String region) {
        LambdaQueryWrapper<StoreEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StoreEntity::getEnterpriseId, enterpriseId);
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(StoreEntity::getName, keyword);
        }
        if (city != null && !city.isEmpty()) {
            wrapper.eq(StoreEntity::getCity, city);
        }
        if (region != null && !region.isEmpty()) {
            wrapper.eq(StoreEntity::getRegion, region);
        }
        wrapper.orderByDesc(StoreEntity::getCreateTime);
        List<StoreEntity> entities = storeMapper.selectList(wrapper);
        return entities.stream().map(this::toVO).peek(vo -> vo.setDevices(getStoreDevices(vo.getId()))).collect(Collectors.toList());
    }

    @Override
    public Page<StoreVO> pageByOwner(Long enterpriseId, Integer pageNum, Integer pageSize, String keyword, String city, String region) {
        if (!java.util.Objects.equals(enterpriseId, inspectionAccessService.requireRole(false, false))) {
            throw new ServiceException("无权访问该企业门店");
        }
        if (pageNum == null || pageNum < 1 || pageSize == null || pageSize < 1) throw new ServiceException("分页参数必须大于0");
        pageSize = Math.min(pageSize, 100);
        LambdaQueryWrapper<StoreEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StoreEntity::getEnterpriseId, enterpriseId);
        if ("store_manager".equals(com.unicom.video_server.utils.SessionRoleUtils.getCurrentRole())) {
            wrapper.eq(StoreEntity::getId, com.unicom.video_server.utils.SessionRoleUtils.getCurrentStoreId());
        }
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(StoreEntity::getName, keyword);
        }
        if (city != null && !city.isEmpty()) {
            wrapper.eq(StoreEntity::getCity, city);
        }
        if (region != null && !region.isEmpty()) {
            wrapper.eq(StoreEntity::getRegion, region);
        }
        wrapper.orderByDesc(StoreEntity::getCreateTime);
        wrapper.orderByDesc(StoreEntity::getId);
        Page<StoreEntity> page = new Page<>(pageNum, pageSize);
        Page<StoreEntity> result = storeMapper.selectPage(page, wrapper);

        Page<StoreVO> voPage = new Page<>();
        voPage.setCurrent(result.getCurrent());
        voPage.setSize(result.getSize());
        voPage.setTotal(result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(this::toVO).peek(vo -> vo.setDevices(getStoreDevices(vo.getId()))).collect(Collectors.toList()));
        return voPage;
    }

    @Override
    public StoreVO detail(Long storeId) {
        StoreEntity store = storeMapper.selectById(storeId);
        if (store == null) {
            throw new ServiceException("门店不存在");
        }
        StoreVO vo = toVO(store);
        vo.setDevices(getStoreDevices(storeId));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StoreVO saveStore(StoreSaveDTO dto) {
        StoreEntity store = new StoreEntity();
        BeanUtils.copyProperties(dto, store);
        store.setEnterpriseId(SessionUserUtils.getUser().getId());
        store.setFullAddress(buildFullAddress(dto));
        storeMapper.insert(store);

        // 关联摄像头
        if (dto.getDeviceIds() != null && !dto.getDeviceIds().isEmpty()) {
            bindDevices(store.getId(), dto.getDeviceIds());
        }
        return toVO(store);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StoreVO updateStore(Long id, StoreSaveDTO dto) {
        StoreEntity store = storeMapper.selectById(id);
        if (store == null) {
            throw new ServiceException("门店不存在");
        }
        BeanUtils.copyProperties(dto, store, "id", "enterpriseId", "deviceIds");
        store.setId(id);
        store.setFullAddress(buildFullAddress(dto));
        storeMapper.updateById(store);
        return toVO(store);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StoreVO updateStoreDevices(Long id, List<Long> deviceIds) {
        StoreEntity store = storeMapper.selectById(id);
        if (store == null) {
            throw new ServiceException("门店不存在");
        }
        storeDeviceRelationMapper.delete(
                new LambdaQueryWrapper<StoreDeviceRelationEntity>()
                        .eq(StoreDeviceRelationEntity::getStoreId, id));
        if (deviceIds != null && !deviceIds.isEmpty()) {
            bindDevices(id, deviceIds);
        }
        return toVO(store);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteStore(Long id) {
        StoreEntity store = storeMapper.selectById(id);
        if (store == null) {
            throw new ServiceException("门店不存在");
        }
        // 校验是否有未完成工单
        Integer unfinishedCount = workOrderMapper.selectCount(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getStoreId, id)
                        .in(WorkOrderEntity::getStatus, Arrays.asList("assigned", "processing", "audit")));
        if (unfinishedCount > 0) {
            throw new ServiceException("该门店有" + unfinishedCount + "个未完成工单，无法删除");
        }
        // 解除摄像头关联
        storeDeviceRelationMapper.delete(
                new LambdaQueryWrapper<StoreDeviceRelationEntity>()
                        .eq(StoreDeviceRelationEntity::getStoreId, id));
        // 逻辑删除门店员工绑定
        userInspectionRoleMapper.delete(
                new LambdaQueryWrapper<UserInspectionRoleEntity>()
                        .eq(UserInspectionRoleEntity::getStoreId, id));
        // 逻辑删除门店
        storeMapper.deleteById(id);
    }

    @Override
    public List<StoreDeviceVO> availableDevices(Long storeId, Long userId, Long enterpriseId) {
        // 1. 查当前用户的所有门店ID
        List<Long> userStoreIds = storeMapper.selectList(
                new LambdaQueryWrapper<StoreEntity>()
                        .select(StoreEntity::getId)
                        .eq(enterpriseId != null, StoreEntity::getEnterpriseId, enterpriseId))
                .stream().map(StoreEntity::getId).collect(Collectors.toList());
        // 2. 获取关联关系（仅当前用户门店的，排除当前门店自身）
        Map<Long, Long> deviceStoreMap = new HashMap<>();
        if (!userStoreIds.isEmpty()) {
            List<StoreDeviceRelationEntity> relations = storeDeviceRelationMapper.selectList(
                    new LambdaQueryWrapper<StoreDeviceRelationEntity>()
                            .in(StoreDeviceRelationEntity::getStoreId, userStoreIds)
                            .ne(storeId != null, StoreDeviceRelationEntity::getStoreId, storeId));
            deviceStoreMap = relations.stream()
                    .collect(Collectors.toMap(
                            StoreDeviceRelationEntity::getEquipmentId,
                            StoreDeviceRelationEntity::getStoreId,
                            (a, b) -> a));
        }

        // 查询占用店铺名称
        Set<Long> storeIds = new HashSet<>(deviceStoreMap.values());
        Map<Long, String> storeNameMap = new HashMap<>();
        if (!storeIds.isEmpty()) {
            List<StoreEntity> stores = storeMapper.selectBatchIds(storeIds);
            storeNameMap = stores.stream()
                    .collect(Collectors.toMap(StoreEntity::getId, StoreEntity::getName));
        }

        // 3. 查当前用户的设备（排除已删除、未注册、停用、注册中设备）
        List<EquipmentCameraEntity> allDevices = equipmentCameraMapper.selectList(
                new LambdaQueryWrapper<EquipmentCameraEntity>()
                        .eq(EquipmentCameraEntity::getDeleteStatus, false)
                        .notIn(EquipmentCameraEntity::getOnline, Arrays.asList(
                                OnlineStatusEnums.UNREGISTER.getCode(),
                                OnlineStatusEnums.DEACTIVATE.getCode(),
                                OnlineStatusEnums.REGISTERING.getCode()))
                        .eq(EquipmentCameraEntity::getUserId, userId));

        List<StoreDeviceVO> vos = new ArrayList<>();
        for (EquipmentCameraEntity device : allDevices) {
            StoreDeviceVO vo = new StoreDeviceVO();
            vo.setEquipmentId(device.getId());
            vo.setEquipmentName(device.getName());
            vo.setOnline(device.getOnline());
            vo.setDeviceId(device.getDeviceId());
            boolean occupied = deviceStoreMap.containsKey(device.getId());
            vo.setOccupied(occupied);
            if (occupied) {
                Long occupyingStoreId = deviceStoreMap.get(device.getId());
                vo.setOccupiedStoreName(storeNameMap.getOrDefault(occupyingStoreId, ""));
            }
            vos.add(vo);
        }
        return vos;
    }

    @Override
    public List<StoreVO> listByCity(Long enterpriseId, String city) {
        LambdaQueryWrapper<StoreEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StoreEntity::getEnterpriseId, enterpriseId);
        if (city != null && !city.isEmpty()) {
            wrapper.eq(StoreEntity::getCity, city);
        }
        return storeMapper.selectList(wrapper).stream().map(this::toVO).collect(Collectors.toList());
    }

    private StoreVO toVO(StoreEntity entity) {
        StoreVO vo = new StoreVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }

    private List<StoreDeviceVO> getStoreDevices(Long storeId) {
        List<StoreDeviceRelationEntity> relations = storeDeviceRelationMapper.selectList(
                new LambdaQueryWrapper<StoreDeviceRelationEntity>()
                        .eq(StoreDeviceRelationEntity::getStoreId, storeId));
        List<Long> deviceIds = relations.stream().map(StoreDeviceRelationEntity::getEquipmentId).collect(Collectors.toList());
        if (deviceIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<EquipmentCameraEntity> devices = equipmentCameraMapper.selectBatchIds(deviceIds);
        return devices.stream().map(d -> {
            StoreDeviceVO vo = new StoreDeviceVO();
            vo.setEquipmentId(d.getId());
            vo.setEquipmentName(d.getName());
            vo.setOnline(d.getOnline());
            vo.setDeviceId(d.getDeviceId());
            vo.setOccupied(false);
            return vo;
        }).collect(Collectors.toList());
    }

    private void bindDevices(Long storeId, List<Long> deviceIds) {
        for (Long deviceId : deviceIds) {
            // 检查设备是否已被其他门店占用
            Integer count = storeDeviceRelationMapper.selectCount(
new LambdaQueryWrapper<StoreDeviceRelationEntity>().select(StoreDeviceRelationEntity::getId)
                            .eq(StoreDeviceRelationEntity::getEquipmentId, deviceId));
            if (count > 0) {
                continue; // 已占用则跳过
            }
            StoreDeviceRelationEntity relation = new StoreDeviceRelationEntity();
            relation.setStoreId(storeId);
            relation.setEquipmentId(deviceId);
            storeDeviceRelationMapper.insert(relation);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindDevice(Long storeId, Long deviceId) {
        storeDeviceRelationMapper.delete(
                new LambdaQueryWrapper<StoreDeviceRelationEntity>()
                        .eq(StoreDeviceRelationEntity::getStoreId, storeId)
                        .eq(StoreDeviceRelationEntity::getEquipmentId, deviceId));
    }

    private String buildFullAddress(StoreSaveDTO dto) {
        StringBuilder sb = new StringBuilder();
        if (dto.getProvince() != null) sb.append(dto.getProvince());
        if (dto.getCity() != null) sb.append(dto.getCity());
        if (dto.getDistrict() != null) sb.append(dto.getDistrict());
        if (dto.getAddress() != null) sb.append(dto.getAddress());
        return sb.toString();
    }
}
