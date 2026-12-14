package com.unicom.video_server.utils.meituan;

public class EncryptedDataRequest {
    private String data; // 字段名必须与 JSON 中的 "data" 一致

    // Getter 和 Setter
    public String getData() {
        return data;
    }
    public void setData(String data) {
        this.data = data;
    }
}