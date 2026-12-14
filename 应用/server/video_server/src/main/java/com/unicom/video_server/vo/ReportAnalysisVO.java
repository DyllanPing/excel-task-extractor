package com.unicom.video_server.vo;

import lombok.Data;

/**
 * 标准分析语句。
 *
 * 后端按 code + params 渲染为 text / basis，前端只做展示；level 取值 good/ok/warn/bad/info。
 */
@Data
public class ReportAnalysisVO {

    private String code;

    private String module;

    private String level;

    private String levelName;

    private String text;

    private String basis;

    private String rule;
}
