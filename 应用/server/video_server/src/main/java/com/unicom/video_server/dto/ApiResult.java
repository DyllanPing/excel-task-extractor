package com.unicom.video_server.dto;

import com.unicom.video_server.enums.ApiResponseEnum;
import lombok.Data;

/**
 * 统一响应结果DTO类
 * @param <T> 数据类型
 */
@Data
public class ApiResult<T> {

    /**
     * 响应码 {@link ApiResponseEnum}
     */
    private String code;

    /**
     * 响应消息
     */
    private String message;

	/**
	 * 数据是否加密
	 * "true" : 加密 , null : 未加密
	 */
	private String dataEncrypt;

    /**
     * 响应数据
     */
    private T data;

    /**
     * 创建成功的响应结果
     * @param data 响应数据
     * @param <T> 数据类型
     * @return 成功的响应结果
     */
    public static <T> ApiResult<T> success(T data) {
        ApiResult<T> apiResult = new ApiResult<>();
        apiResult.setCode(ApiResponseEnum.SUCCESS.getCode());
        apiResult.setData(data);
        return apiResult;
    }

    /**
     * 创建成功的响应结果
     * @param data 响应数据
     * @param msg 描述消息
     * @param <T> 数据类型
     * @return 成功的响应结果
     */
    public static <T> ApiResult<T> success(T data, String msg) {
        ApiResult<T> apiResult = new ApiResult<>();
        apiResult.setCode(ApiResponseEnum.SUCCESS.getCode());
        apiResult.setMessage(msg);
        apiResult.setData(data);
        return apiResult;
    }

    /**
     * 创建失败的响应结果
     * @param apiResponseEnum 错误码枚举
     * @param <T> 数据类型
     * @return 失败的响应结果
     */
    public static <T> ApiResult<T> failure(ApiResponseEnum apiResponseEnum) {
        ApiResult<T> apiResult = new ApiResult<>();
        apiResult.setCode(apiResponseEnum.getCode());
        apiResult.setMessage(apiResponseEnum.getMessage());
        return apiResult;
    }

    /**
     * 创建失败的响应结果
     * @param code 错误码
     * @param msg 错误消息
     * @param <T> 数据类型
     * @return 失败的响应结果
     */
    public static <T> ApiResult<T> failure(String code, String msg) {
        ApiResult<T> apiResult = new ApiResult<>();
        apiResult.setCode(code);
        apiResult.setMessage(msg);
        return apiResult;
    }

    /**
     * 创建失败的响应结果
     * @param code 错误码
     * @param msg 错误消息
     * @param data 错误数据
     * @param <T> 数据类型
     * @return 失败的响应结果
     */
    public static <T> ApiResult<T> failure(String code, String msg, T data) {
        ApiResult<T> apiResult = new ApiResult<>();
        apiResult.setCode(code);
        apiResult.setMessage(msg);
        apiResult.setData(data);
        return apiResult;
    }

    /**
     * 判断响应是否成功
     * @return true表示成功，false表示失败
     */
    public boolean isSuccess() {
        return ApiResponseEnum.SUCCESS.getCode().equals(this.code);
    }

    /**
     * 判断响应是否失败
     * @return true表示失败，false表示成功
     */
    public boolean isFailure() {
        return !isSuccess();
    }
}
