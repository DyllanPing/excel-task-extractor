package com.unicom.utils;


import org.apache.commons.lang3.StringUtils;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云标准平台v1.0]
 */

public class EscapeUtil {
    /**
     * mysql的模糊查询时特殊字符转义(条件查询%或者_查询所有问题)
     */

    private EscapeUtil() {
        throw new IllegalStateException("Utility class");
    }
    public static String escapeChar(String string){
        if(StringUtils.isNotBlank(string)){
            string = string.replace("_", "\\_");
            string = string.replace("%", "\\%");
        }
        return string.trim() ;
    }


    /**
     * 填充数字到指定的位数
     * @param number 需要填充的数字
     * @param width 需要填充的位数
     * @return 填充后的字符串
     */
    public static String padNumberWithZeros(int number, int width) {
        return String.format("%0" + width + "d", number);
    }

}
