package com.unicom.video_server.utils.meituan;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class MeiTuanApiResponse {
    private int code;      // 状态码
    private String msg;    // 消息
    private String data;   // 数据（此处为字符串）

    // Getter/Setter必须存在
    public int getCode() { return code; }
    public void setCode(int code) { this.code = code; }
    
    public String getMsg() { return msg; }
    public void setMsg(String msg) { this.msg = msg; }
    
    public String getData() { return data; }
    public void setData(String data) { this.data = data; }
}