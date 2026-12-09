package com.unicom.video_server.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TaskStatusEnum {
	PENDING(0, "待处理"),
	PROCESSING(1, "处理中"),
	SUCCESS(2, "成功"),
	FAILED(3, "失败");

	private final Integer code;
	private final String description;
}
