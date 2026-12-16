package com.unicom.enums;

import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 功能描述:国标设备类型编码枚举
 * @author Lil_Seven
 * @version [音视频中台v2.0]
 */

@Getter
public enum TypeCode {

    /**
     *
     */

    DVR("111", "DVR编码"),
    VIDEO_SERVER("112", "视频服务器编码"),
    ENCODER("113", "编码器编码"),
    DECODER("114", "解码器编码"),
    VIDEO_SWITCH_MATRIX_CODE("115", "视频切换矩阵编码"),
    AUDIO_SWITCH_MATRIX_CODE("116", "音频切换矩阵编码"),
    ALARM_CONTROLLER_CODE("117", "报警控制器编码"),
    NVR("118", "网络视频录像机（NVR）编码"),
//    HVR("130", "混合硬盘录像机（HVR）编码"),
    EXPANDED_FRONTEND_MAIN_DEVICE("129", "扩展的前端主设备类型"),
    CAMERA_CODEC("131", "摄像机编码"),
    IPC("132", "网络摄像机（IPC）编码"),
    DISPLAY_CODEC("133", "显示器编码"),
    ALARM_INPUT_DEVICE_CODEC("134", "报警输入设备编码"),
    ALARM_OUTPUT_DEVICE_CODEC("135", "报警输出设备编码"),
    SPEECH_INPUT_DEVICE_CODEC("136", "语言输入设备编码"),
    SPEECH_OUTPUT_DEVICE_CODEC("137", "语言输出设备编码"),
    MOBILE_TRANSMISSION_DEVICE_CODEC("138", "移动传输设备编码"),
    OTHER_PERIPHERAL_DEVICE("139", "其他外围设备编码"),
    EXTENDED_FRONTEND_PERIPHERAL_DEVICE_TYPE("199", "扩展的前端外围设备类型"),
    CENTRAL_SIGNAL_CONTROL_SERVER_ENCODING("200", "中心信令控制服务器编码"),
    WEB_SERVER_ENCODING("201", "Web应用服务器编码"),
    MEDIA_DISTRIBUTION_SERVER_ENCODING("202", "媒体分发服务器编码"),
    PROXY_SERVER_ENCODING("203", "代理服务器编码"),
    SECURE_SERVER_ENCODING("204", "安全服务器编码"),
    ALARM_SERVER_ENCODING("205", "报警服务器编码"),
    DATABASE_SERVER_ENCODING("206", "数据库服务器编码"),
    GIS_SERVER_ENCODING("207", "GIS服务器编码"),
    MANAGEMENT_SERVER_ENCODING("208", "管理服务器编码"),
    ACCESS_GATEWAY_CODE("209", "接入网关编码"),
    MEDIA_STORAGE_SERVER_ENCODING("210", "媒体存储服务器编码"),
    SIGNALLING_SECURE_ROUTER_GATEWAY_ENCODING("211", "信令安全路由网关编码"),
    BUSINESS_GROUP_ENCODING("215", "业务分组编码"),
    VIRTUAL_ORGANIZATION_ENCODING("216", "虚拟组织编码"),
    EXTENDED_PLATFORM_DEVICE_TYPE("299", "扩展的平台设备类型"),
    CENTER_USER("300", "中心用户"),
    INDUSTRY_ROLE_USER("343", "行业角色用户"),
    EXTENDED_CENTER_USER_TYPE("399", "扩展的中心用户类型"),
    TERMINAL_USER("400", "终端用户"),
    TERMINAL_INDUSTRY_ROLE_USER("443", "终端行业角色用户"),
    EXTENDED_INDUSTRY_USER_TYPE("499", "扩展的终端用户类型"),
    VIDEO_IMAGE_APPLICATION_PLATFORM_SIGNAL_SERVER("500", "视频图像信息综合应用平台信令服务器"),
    VIDEO_IMAGE_OPERATION_MANAGEMENT_PLATFORM_SIGNAL_SERVER("501", "视频图像信息运维管理平台信令服务器"),
    EXTENDED_PLATFORM_EXTERNAL_SERVER_TYPE("599", "扩展的平台外接服务器类型"),
    EXTENDED_TYPE("999", "扩展类型");


    String code;
    String name;

    TypeCode(String code, String name) {
        this.code = code;
        this.name = name;
    }


    public static String getNameByCode(String code) {
        for (TypeCode typeCode : TypeCode.values()) {
            if (typeCode.getCode() .equals( code)) {
                return typeCode.name;
            }
        }
        return null;
    }

    public static String getCodeByName(String name) {
        for (TypeCode typeCode : TypeCode.values()) {
            if (typeCode.getName() .equals( name)) {
                return typeCode.code;
            }
        }
        return null;
    }

    public static List<Map<String,Object>> getList() {
        List<Map<String,Object>> list = new ArrayList<>();
        for(TypeCode typeCode : TypeCode.values()) {
            Map<String,Object> map=new HashMap<>();
            map.put("code",typeCode.getCode());
            map.put("name",typeCode.getName());
            list.add(map);
        }
        return list;
    }
}
