package com.unicom.utils;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/** 真实短信调用的脱敏结果；ACCEPTED 仅表示网关受理，不代表手机送达。 */
@Getter
@AllArgsConstructor
public class SmsSendEvent {
    private final String receiver;
    private final String templateId;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private final Date sendTime;
    private final String sendStatus;
    private final String resultCode;
}
