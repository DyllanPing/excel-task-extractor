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
@TableName("sys_region")
public class RegionEntity {

    private String id;
    private String pid;
    private String deep;
    private String name;
    private String pinyinPrefix;
    private String pinyin;
    private String extId;
    private String extName;
    private Integer sort;
    @JsonFormat(pattern = DateUtil.FORMAT_YYYY_MM_DD_HH_MM_SS)
    private Date createTime;
    @JsonFormat(pattern = DateUtil.FORMAT_YYYY_MM_DD_HH_MM_SS)
    private Date updateTime;
    private boolean deleteStatus;
}
