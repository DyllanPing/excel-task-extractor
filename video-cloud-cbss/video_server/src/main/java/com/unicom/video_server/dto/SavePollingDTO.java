package com.unicom.video_server.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.Date;
import java.util.List;

@Data
public class SavePollingDTO {
    private Long pollingTime;
    private List<String> list;
}
