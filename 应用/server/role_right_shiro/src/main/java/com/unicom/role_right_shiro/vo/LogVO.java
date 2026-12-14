package com.unicom.role_right_shiro.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class LogVO {
    private String name;
    private String username;
    private String methodType;
    private String requestUri;
    private String requestFunction;
    private String ip;
    private boolean status;
    private String params;
    private String startTime;
    private String endTime;
    private String description;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
