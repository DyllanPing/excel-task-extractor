package com.unicom.role_right_shiro.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.unicom.utils.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * @author LongYingzuo
 */
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@TableName("sys_region_mapping")
public class RegionMappingEntity {

    private String regionCbss;
    private String regionSys;

}
