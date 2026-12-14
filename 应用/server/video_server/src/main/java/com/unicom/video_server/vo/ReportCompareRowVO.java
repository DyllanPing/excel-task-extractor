package com.unicom.video_server.vo;

import lombok.Data;

/**
 * 店铺对比指标行；better=high 表示越大越好，low 表示越小越好。
 */
@Data
public class ReportCompareRowVO {

    private String name;

    private String unit;

    private Integer aValue;

    private Integer bValue;

    /** high / low */
    private String better;
}
