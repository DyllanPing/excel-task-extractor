package com.unicom.video_server.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class HumanCountConfigRequest {
    private AlgParams algParams;
    private GuardAreaList guardAreaList;
    // 请求体对象定义
    @Data
    public static
    class AlgParams {
        private Integer enable;
        private Integer osdEnable;
        private Integer clearAtZero;
        private Pos osdLocation;
        private Integer sensitivity;
        private Integer minHeadSize;
        private Integer autoClearAlarmTime;
        private Integer alarmTargetNum;
        private RefLine refLine;
        private Integer timingReportEnable;
        private Integer reportTime;

        // 省略getter/setter
    }
    @Data
    public static class RefLine {
        private Pos startPoint;
        private Pos endPoint;

        // 省略getter/setter
    }
    @Data
    public static class Pos {
        private Integer posX;
        private Integer posY;

        // 省略getter/setter
    }
    @Data
    static class GuardAreaList {
        private Integer areaNum;
        private Area[] area;

        // 省略getter/setter
    }
    @Data
    static class Area {
        private Integer index;
        private Integer enable;
        private Integer pointNum;
        private Point[] point;
        private Location location;
        private String areaName;

        // 省略getter/setter
    }
    @Data
    static class Point {
        private Integer x;
        private Integer y;

        // 省略getter/setter
    }
    @Data
    static class Location {
        private Float xDegree;
        private Float yDegree;
        private Float dZoomRatio;
        private Integer pos;
        private Integer videoRotation;

        // 省略getter/setter
    }
}





