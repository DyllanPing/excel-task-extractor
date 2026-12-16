package com.unicom.enums;

import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 功能描述:行业编码枚举类
 * @author Lil_Seven
 * @version [音视频中台v2.0]
 */

@Getter
public enum HYCode {

    /**
     *
     */

    FOOD_PRODUCTION("90", "食品生产企业"),
    SOCIAL_CATERING("91", "社会餐饮"),
    SCHOOL_CAFETERIA("92", "学校食堂"),
    COMPANY_CAFETERIA("93", "单位食堂"),
    OUT_SCHOOL("94", "校外供餐单位"),
    SPECIAL_FOOD("95", "特殊食品"),
    ELEVATOR("96", "电梯"),
    GAS_STATION("97", "气站"),
    DRUGSTORE("98", "药店"),
    OTHERS("99", "其他");

    String code;
    String name;

    HYCode(String code, String name) {
        this.code = code;
        this.name = name;
    }


    public static String getNameByCode(String code) {
        for (HYCode hyCode : HYCode.values()) {
            if (hyCode.getCode() .equals( code)) {
                return hyCode.name;
            }
        }
        return null;
    }

    public static String getCodeByName(String name) {
        for (HYCode hyCode : HYCode.values()) {
            if (hyCode.getName() .equals( name)) {
                return hyCode.code;
            }
        }
        return null;
    }

    public static List<Map<String,Object>> getList() {
        List<Map<String,Object>> list = new ArrayList<>();
        for(HYCode hyCode : HYCode.values()) {
            Map<String,Object> map=new HashMap<>();
            map.put("code",hyCode.getCode());
            map.put("name",hyCode.getName());
            list.add(map);
        }
        return list;
    }
}
