package com.unicom.video_server.utils;

import com.alibaba.excel.EasyExcel;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class ExcelUtil {



    /**
     * 简单Excel导出方法（基于注解自动构建表头）
     * 适用于简单的Excel导出场景，基于EasyExcel注解（@ExcelProperty）自动映射表头
     *
     * @param response HttpServletResponse
     * @param dataList 要导出的数据列表
     * @param clazz    Excel实体类的Class类型
     * @param fileName 文件名（不包含扩展名）
     * @param sheetName 工作表名
     * @param <T>      泛型类型，表示Excel实体类型
     */
    public static  <T> void exportSimpleExcel(HttpServletResponse response, List<T> dataList, Class<T> clazz,
                                      String fileName, String sheetName) throws IOException {
        if (dataList == null || dataList.isEmpty()) {
            dataList = new ArrayList<>(); // 提供空列表而不是null，避免EasyExcel报错
        }

        // 设置响应头
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");

        // 防止中文乱码
        String encodedFileName = URLEncoder.encode(fileName + "_" +
                        new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()), StandardCharsets.UTF_8.name())
                .replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=UTF-8''" + encodedFileName + ".xlsx");

        // 使用EasyExcel导出
        EasyExcel.write(response.getOutputStream(), clazz)
                .sheet(sheetName)
                .doWrite(dataList);
    }
}
