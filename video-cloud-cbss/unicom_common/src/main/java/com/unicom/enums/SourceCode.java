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
public enum SourceCode {

    /**
     *
     */

    TIANJI("01", "天玑"),
    DIANXIN("02", "电信"),
    YIDONG("03", "移动"),
    JINHE("04", "金和"),
    UNICOM("05", "联通"),
    CHANGSHA("06", "长沙"),
    OTHERS("99", "其他");

    String code;
    String name;

    SourceCode(String code, String name) {
        this.code = code;
        this.name = name;
    }


    public static String getNameByCode(String code) {
        for (SourceCode sourceCode : SourceCode.values()) {
            if (sourceCode.getCode().equals(code)) {
                return sourceCode.name;
            }
        }
        return null;
    }

    public static String getCodeByName(String name) {
        for (SourceCode sourceCode : SourceCode.values()) {
            if (sourceCode.getName().equals(name)) {
                return sourceCode.code;
            }
        }
        return null;
    }

    public static List<Map<String,Object>> getList() {
        List<Map<String,Object>> list = new ArrayList<>();
        for(SourceCode sourceCode : SourceCode.values()) {
            Map<String,Object> map=new HashMap<>();
            map.put("code",sourceCode.getCode());
            map.put("name",sourceCode.getName());
            list.add(map);
        }
        return list;
    }
}
