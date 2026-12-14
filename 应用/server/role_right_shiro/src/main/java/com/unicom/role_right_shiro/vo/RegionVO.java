package com.unicom.role_right_shiro.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class RegionVO {
    @Schema(description = "id")
    private String id;

    @Schema(description = "上级id")
    private String pid;

    @Schema(description = "层级")
    private Integer level;

    @Schema(description = "全id")
    private String extId;

    @Schema(description = "地区全称")
    private String name;


    @Schema(description = "排序")
    private Long sort;

    @Schema(description = "子地区")
    private List<RegionVO> children;

    @Schema(description = "用户子节点标识")
    private Boolean leaf ;
}
