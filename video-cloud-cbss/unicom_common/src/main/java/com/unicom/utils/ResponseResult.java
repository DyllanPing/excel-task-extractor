package com.unicom.utils;

import com.unicom.common.IConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ResponseResult<T> {
    @Schema(description = "状态码")
    private Integer code;

    @Schema(description = "信息")
    private String message;

    @Schema(description = "时间戳")
    private long timestamp;

    @Schema(description = "数据")
    private T data;

    public ResponseResult(int code, String message, T data, long timestamp) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = timestamp;
    }

    public ResponseResult(int code, String message) {
        this(code, message, null, System.currentTimeMillis());
    }


    public static <T> ResponseResult<T> success(T data) {
        return new ResponseResult<>(IConstants.RESULT_INT_SUCCESS, "success", data, System.currentTimeMillis());
    }

    public static <T> ResponseResult<T> successMeiTuan(T data) {
        return new ResponseResult<>(0, "success", data, System.currentTimeMillis());
    }

    public static <T> ResponseResult<T> successWithoutData() {
        return new ResponseResult<>(IConstants.RESULT_INT_SUCCESS, "success", null, System.currentTimeMillis());
    }


    // 错误响应的快速创建方法
    public static <T> ResponseResult<T> error(String message) {
        return new ResponseResult<>(IConstants.RESULT_INT_ERROR, message, null, System.currentTimeMillis());
    }

    public static <T> ResponseResult<T> errorNoAlert(String message) {
        return new ResponseResult<>(IConstants.RESULT_INT_NO_ALERT, message, null, System.currentTimeMillis());
    }

    public static <T> ResponseResult<T> responseResult(Integer code, String msg) {
        return new ResponseResult<>(code, msg, null, System.currentTimeMillis());
    }

    public static <T> ResponseResult<T> responseResult(Integer code, String msg,T data) {
        return new ResponseResult<>(code, msg, data, System.currentTimeMillis());
    }
    public boolean isSuccess() {
        if (this.code == null) {
            return false; // 或根据业务逻辑返回默认值
        }
        return IConstants.RESULT_INT_SUCCESS == this.code;
    }
}
