package com.unicom.role_right_shiro.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.mapper.RegionMapper;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.vo.RegionVO;
import com.unicom.utils.AesEncryptUtil;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author LongYingzuo
 * @date 2024/1/11 8:58
 */
@Service
public class RegionServiceImpl extends ServiceImpl<RegionMapper, RegionEntity> implements RegionService {
    @Resource
    private RegionMapper regionMapper;

    @Override
    public List<RegionVO> getRegionTree() {
        return getRegionTree(null);
    }

    @Override
    public List<RegionVO> getRegionTree(String rootRegionId) {
        List<RegionVO> list = regionMapper.selectAll();
        if (rootRegionId != null && !rootRegionId.isEmpty()) {
            // 地市账号的 regionId 多为 6 位（430100），树节点 id 为 4 位（4301），需规范化后再在树中查找根节点
            String normalizedId = normalizeRegionIdForTreeLookup(rootRegionId);
            final String matchId = normalizedId;
            RegionVO root = list.stream()
                    .filter(s -> rootRegionId.equals(s.getId()) || matchId.equals(s.getId()))
                    .findFirst()
                    .orElse(null);
            if (root == null) {
                // 未找到对应节点时退回完整树，避免前端报错
                return list.stream()
                        .filter(s -> s.getPid().equals("0"))
                        .peek(m -> {
                            List<RegionVO> children = getChildList(m.getId(), list);
                            m.setChildren(children.isEmpty() ? null : children);
                        })
                        .sorted(Comparator.comparing(RegionVO::getSort))
                        .collect(Collectors.toList());
            }
            // 以当前根节点为根，递归挂载子节点，返回单节点列表（即该地市及其下级子树）
            List<RegionVO> children = getChildList(root.getId(), list);
            root.setChildren(children.isEmpty() ? null : children);
            return Collections.singletonList(root);
        }
        return list.stream()
                .filter(s -> s.getPid().equals("0"))
                .peek(m -> {
                    List<RegionVO> children = getChildList(m.getId(), list);
                    m.setChildren(children.isEmpty() ? null : children);
                })
                .sorted(Comparator.comparing(RegionVO::getSort))
                .collect(Collectors.toList());
    }

    @Override
    public String normalizeRegionIdForTreeLookup(String regionId) {
        if (regionId == null || regionId.isEmpty()) {
            return regionId;
        }
        // 仅当以 "00" 结尾且长度≥2 时去掉末尾两位（如 430100 -> 4301），用于 sys_region 按 id 查询
        return (regionId.endsWith("00") && regionId.length() >= 2)
                ? regionId.substring(0, regionId.length() - 2)
                : regionId;
    }

    @Override
    public List<String> getRegionIdVariantsForMatch(String regionId) {
        if (regionId == null || regionId.isEmpty()) {
            return Collections.emptyList();
        }
        String normalized = normalizeRegionIdForTreeLookup(regionId);
        if (normalized.equals(regionId)) {
            return Collections.singletonList(regionId);
        }
        // 同时包含 6 位与 4 位两种形式，供 su.region_id in (...) 使用，避免漏匹配
        return Arrays.asList(regionId, normalized);
    }

    private List<RegionVO> getChildList(String parentId, List<RegionVO> all) {
        return all.stream()
                .filter(s -> parentId.equals(s.getPid()))
                .peek(m -> {
                    List<RegionVO> children = getChildList(m.getId(), all);
                    m.setChildren(children.isEmpty() ? null : children);
                })
                //排序
                .sorted(Comparator.comparing(RegionVO::getSort))
                .collect(Collectors.toList());
    }

    @Override
    public String getIdByCode(String code){
        return regionMapper.getIdByCode(code);
    }
    @Override
    public List<RegionVO> getUserByRegion(String regionId) {
        // 支持 4301 / 430100 两种格式：树选中的是 4301，用户表存的是 430100，需同时匹配
        List<String> regionIds = getRegionIdVariantsForMatch(regionId);
        if (regionIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<RegionVO> list = regionMapper.selectUserByRegionIds(regionIds);
        for (RegionVO regionVO : list) {
            regionVO.setName(AesEncryptUtil.aesDecrypt(regionVO.getName()));
        }
        return list;
    }
}
