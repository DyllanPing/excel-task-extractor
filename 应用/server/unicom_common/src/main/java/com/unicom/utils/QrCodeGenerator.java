package com.unicom.utils;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

public class QrCodeGenerator {

    /**
     * 根据字符串生成二维码的Base64 Data URI
     *
     * @param content 要编码的字符串内容
     * @param width   图片宽度（像素）
     * @param height  图片高度（像素）
     * @return 格式为 "data:image/png;base64,..." 的字符串
     */
    public static String generateQRCodeBase64(String content, int width, int height) throws WriterException, IOException, IOException {
        // 1. 设置二维码参数
        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8"); // 字符编码，确保支持中文和emoji表情
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.L); // 容错级别设置为Level L (7%)，提高识别率和识别速度
        hints.put(EncodeHintType.MARGIN, 1); // 二维码图片边距

        // 2. 创建QRCodeWriter并生成BitMatrix
        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        BitMatrix bitMatrix = qrCodeWriter.encode(content, BarcodeFormat.QR_CODE, width, height, hints);

        // 3. 将BitMatrix转换为字节数组
        ByteArrayOutputStream pngOutputStream = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(bitMatrix, "PNG", pngOutputStream);
        byte[] pngData = pngOutputStream.toByteArray();

        // 4. 将字节数组进行Base64编码，并拼接成Data URI格式
        String base64String = Base64.getEncoder().encodeToString(pngData);
        
        // 返回前端可直接使用的Data URI。注意这里使用"image/png"，因为生成的通常是PNG格式。
        return "data:image/png;base64," + base64String;
    }
}