package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.role_right_shiro.mapper.RegionMapper;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.video_server.mapper.AiAlarmInfoMapper;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.mapper.HomePageMapper;
import com.unicom.video_server.service.HomePageService;
import com.unicom.video_server.service.ResourcePackageService;
import com.unicom.video_server.vo.*;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;


@Service
public class HomePageServiceImpl implements HomePageService {
    @Resource
    private HomePageMapper homePageMapper;

    @Resource
    private AiAlarmInfoMapper aiAlarmInfoMapper;

    @Resource
    private RegionMapper regionMapper;

    @Resource
    private EquipmentCameraMapper equipmentCameraMapper;

    @Resource
    private RegionService regionService;

    @Resource
    private UserService userService;

    @Resource
    private ResourcePackageService resourcePackageService;


    @Override
    public DeviceCountVO queryVideoEquipmentCount() {
        UserInfo currentUser = SessionUserUtils.getUser();
        Integer isCityAccount = currentUser.getIsCityAccount();
        String regionId = currentUser.getRegionId();
        DeviceCountVO vo;
        // 与 /admin/pageDevice 保持同一辖区口径：地市/区县账号均按辖区统计，区县以归一化后 6 位编码精确匹配
        if (isCityAccount != null && (isCityAccount == 1 || isCityAccount == 2)
                && regionId != null && !regionId.isEmpty()) {
            String normalizedRegionId = regionService.normalizeRegionIdForTreeLookup(regionId);
            boolean isCountyAccount = normalizedRegionId.length() == 6;
            vo = equipmentCameraMapper.queryVideoEquipmentCountByRegion(normalizedRegionId, isCountyAccount);
        } else {
            vo = equipmentCameraMapper.queryVideoEquipmentCount();
        }
        vo.setOfflineCount(vo.getCount() - vo.getOnlineCount());
        if(vo.getCount() == 0){
            vo.setOnRate(BigDecimal.valueOf(0));
        }else {
            vo.setOnRate(BigDecimal.valueOf((float) vo.getOnlineCount() / vo.getCount()).setScale(2, RoundingMode.HALF_UP));
        }
        return vo;
    }


    @Override
    public List<AlarmCountVO> getAlarmCount() {
        UserInfo currentUser = SessionUserUtils.getUser();
        List<String> regionIds = resolveRegionIdsForQuery(currentUser);

        Integer totalCount = aiAlarmInfoMapper.getTotalCountV2(regionIds);
        List<AlarmCountVO> list = aiAlarmInfoMapper.getAlarmCountV2(regionIds);
        for (AlarmCountVO vo : list) {
            vo.setAlarmTotal(totalCount);
            if(totalCount == 0){
                vo.setAlarmRate(BigDecimal.valueOf(0));
            }else {
                BigDecimal rate = BigDecimal.valueOf((float) vo.getAlarmCount() / totalCount);
                vo.setAlarmRate(rate.setScale(2, RoundingMode.HALF_UP));
            }
        }
        return list;
    }

    private List<String> resolveRegionIdsForQuery(UserInfo currentUser) {
        Integer isCityAccount = currentUser.getIsCityAccount();
        if (isCityAccount != null && isCityAccount == 1 && currentUser.getRegionId() != null) {
            String currentRegionId = currentUser.getRegionId();
            List<String> variants = regionService.getRegionIdVariantsForMatch(currentRegionId);
            List<String> allIds = new ArrayList<>(variants);
            List<RegionEntity> children = regionService.list(
                    new LambdaQueryWrapper<RegionEntity>()
                            .in(RegionEntity::getPid, variants));
            allIds.addAll(children.stream().map(RegionEntity::getId).collect(Collectors.toList()));
            List<String> padded = allIds.stream()
                    .filter(id -> id != null && id.length() == 4)
                    .map(id -> id + "00")
                    .collect(Collectors.toList());
            allIds.addAll(padded);
            return allIds;
        }
        return null;
    }

    @Override
    public UserResourceVO getUserResourceCount() {
        Integer isCityAccount = SessionUserUtils.getUser().getIsCityAccount();
        String regionId = SessionUserUtils.getUser().getRegionId();
        boolean isCountyAccount = isCityAccount != null && isCityAccount == 1
                && regionId != null && regionId.length() >= 2
                && !"00".equals(regionId.substring(regionId.length() - 2));

        if (isCountyAccount) {
            return homePageMapper.getUserResourceCountByCounty(regionId);
        }
        if (isCityAccount != null && isCityAccount == 1 && regionId != null && !regionId.isEmpty()) {
            return homePageMapper.getUserResourceCountByRegion(regionId);
        }
        return homePageMapper.getUserResourceCount();
    }

    @Override
    public List<RegionUserResourceVO> getCityCount() {
        Integer isCityAccount = SessionUserUtils.getUser().getIsCityAccount();
        String regionId = SessionUserUtils.getUser().getRegionId();
        // 区县管理员：isCityAccount=1 且 region_id 后两位不为00
        boolean isCountyAccount = isCityAccount != null && isCityAccount == 1
                && regionId != null && regionId.length() >= 2
                && !"00".equals(regionId.substring(regionId.length() - 2));

        if (isCountyAccount) {
            // 区县管理员：查该市下区县级（deep=2）数据
            UserResourceVO userResourceVO = homePageMapper.getCountryUserResourceCount(regionId);
            Integer userCount = userResourceVO.getUserCount();
            Integer resourceCount = userResourceVO.getResourceCount();
            List<RegionUserResourceVO> list = homePageMapper.getCountryRegionUserResourceCount(regionId);
            for (RegionUserResourceVO vo : list) {
                if (userCount == 0) {
                    vo.setUserRate(BigDecimal.valueOf(0));
                } else {
                    vo.setUserRate(BigDecimal.valueOf((float) vo.getUserCount() / userCount).setScale(2, RoundingMode.HALF_UP));
                }
                if (resourceCount == 0) {
                    vo.setResourceRate(BigDecimal.valueOf(0));
                } else {
                    vo.setResourceRate(BigDecimal.valueOf((float) vo.getResourceCount() / resourceCount).setScale(2, RoundingMode.HALF_UP));
                }
            }
            return list;
        }

        // 默认：获取市州的id（deep=1）
        LambdaQueryWrapper<RegionEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RegionEntity::getDeep, 1);
        List<String> regionIds = regionService.list(wrapper).stream().map(RegionEntity::getId).collect(Collectors.toList());
        UserResourceVO userResourceVO = homePageMapper.getUserResourceCount();
        Integer userCount = userResourceVO.getUserCount();
        Integer resourceCount = userResourceVO.getResourceCount();
        List<RegionUserResourceVO> list = homePageMapper.getRegionUserResourceCount(regionIds);
        for (RegionUserResourceVO vo : list) {
            if (userCount == 0) {
                vo.setUserRate(BigDecimal.valueOf(0));
            } else {
                vo.setUserRate(BigDecimal.valueOf((float) vo.getUserCount() / userCount).setScale(2, RoundingMode.HALF_UP));
            }
            if (resourceCount == 0) {
                vo.setResourceRate(BigDecimal.valueOf(0));
            } else {
                vo.setResourceRate(BigDecimal.valueOf((float) vo.getResourceCount() / resourceCount).setScale(2, RoundingMode.HALF_UP));
            }
        }
        return list;
    }

    @Override
    public List<WeekUserResourceVO> showWeekResourceCount() {
        Integer isCityAccount = SessionUserUtils.getUser().getIsCityAccount();
        String regionId = SessionUserUtils.getUser().getRegionId();
        boolean isCountyAccount = isCityAccount != null && isCityAccount == 1
                && regionId != null && regionId.length() >= 2
                && !"00".equals(regionId.substring(regionId.length() - 2));

        if (isCountyAccount) {
            return homePageMapper.showWeekUserResourceCountByCounty(regionId);
        }
        if (isCityAccount != null && isCityAccount == 1 && regionId != null && !regionId.isEmpty()) {
            return homePageMapper.showWeekUserResourceCountByRegion(regionId);
        }
        return homePageMapper.showWeekUserResourceCount();
    }

    @Override
    public List<RegionUserResourceVO> getRegionCount(String regionCode) {
        String regionId = regionMapper.getIdByCode(regionCode);
        UserResourceVO userResourceVO = homePageMapper.getCountryUserResourceCount(regionId);
        Integer userCount = userResourceVO.getUserCount();
        Integer resourceCount = userResourceVO.getResourceCount();
        List<RegionUserResourceVO> list= homePageMapper.getCountryRegionUserResourceCount(regionId);

        for(RegionUserResourceVO vo : list){
            if(userCount==0){
                vo.setUserRate(BigDecimal.valueOf(0));
            }else {
                vo.setUserRate(BigDecimal.valueOf((float) vo.getUserCount() / userCount).setScale(2, RoundingMode.HALF_UP));
            }
            if(resourceCount==0){
                vo.setResourceRate(BigDecimal.valueOf(0));
            }else {
                vo.setResourceRate(BigDecimal.valueOf((float) vo.getResourceCount() / resourceCount).setScale(2, RoundingMode.HALF_UP));
            }
        }
        return list;
    }
}