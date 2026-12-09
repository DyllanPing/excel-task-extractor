package com.unicom.video_server.dto;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.util.List;

@Data
public class PeopleCountingResponseDTO {
    private int total;
    private int inflow;
    @JsonProperty("xAxisList")
    private List<String> xAxisList;
    private List<Integer> totalList;
    private List<Integer> inflowList;
}
