package com.unicom.enums;

import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 功能描述:网络标识编码枚举
 *
 * @author Lil_Seven
 * @version [音视频中台v2.0] （可选）
 */

@Getter
public enum InterCode {

    /**
     *
     */

    MONITOR_ALARM_PRIVATE_NETWORK("0", "监控报警专网"),
    PUBLIC_SECURITY_INFORMATION_NETWORK("5", "公安信息网"),
    GOVERNMENT_NETWORK("6", "政务网"),
    INTERNET_NETWORK("7", "Internet网"),
    SOCIETY_RESOURCE_ACCESS_NETWORK("8", "社会资源接入网"),
    OTHER_NET("9", "其他");

    String code;
    String name;

    InterCode(String code, String name) {
        this.code = code;
        this.name = name;
    }


    public static String getNameByCode(String code) {
        for (InterCode interCode : InterCode.values()) {
            if (interCode.getCode() .equals( code)) {
                return interCode.name;
            }
        }
        return null;
    }

    public static String getCodeByName(String name) {
        for (InterCode interCode : InterCode.values()) {
            if (interCode.getName() .equals( name)) {
                return interCode.code;
            }
        }
        return null;
    }

    public static List<Map<String,Object>> getList() {
        List<Map<String,Object>> list = new ArrayList<>();
        for(InterCode interCode : InterCode.values()) {
            Map<String,Object> map=new HashMap<>();
            map.put("code",interCode.getCode());
            map.put("name",interCode.getName());
            list.add(map);
        }
        return list;
    }

}
