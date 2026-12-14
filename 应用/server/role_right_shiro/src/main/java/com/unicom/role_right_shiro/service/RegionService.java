package com.unicom.role_right_shiro.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.vo.RegionVO;

import java.util.List;

public interface RegionService extends IService<RegionEntity> {

    List<RegionVO> getRegionTree();

    /**
     * 获取区域树，可指定根节点（用于地市账号只查看本地下级区域）
     *
     * @param rootRegionId 根区域 id，为 null 时返回完整树
     * @return 区域树
     */
    List<RegionVO> getRegionTree(String rootRegionId);

    /**
     * 区域 id 规范为 sys_region 表所用格式。
     * 约定：区域树/ sys_region 表主键 id 多为 4 位（如 4301 长沙市），而 sys_user.region_id 多为 6 位（如 430100）。
     * 按 id 查 sys_region 前需先规范化，例如 430100 -> 4301，否则查不到节点。
     *
     * @param regionId 原始区域 id（可能为 4 位或 6 位）
     * @return 去掉末尾 "00" 后的 id，用于 sys_region 查询；未变化则返回原值
     */
    String normalizeRegionIdForTreeLookup(String regionId);

    /**
     * 返回用于匹配 sys_user.region_id 的 id 列表。
     * 因存在 4301 / 430100 两种存储方式，查询用户时需同时匹配两种格式，避免漏掉地市账号（region_id=430100）或树选中的 4301。
     *
     * @param regionId 前端或树传入的区域 id
     * @return 可能为 [regionId] 或 [regionId, normalized]，供 SQL in (...) 使用
     */
    List<String> getRegionIdVariantsForMatch(String regionId);

    String getIdByCode(String code);

    List<RegionVO> getUserByRegion(String regionId);
}
