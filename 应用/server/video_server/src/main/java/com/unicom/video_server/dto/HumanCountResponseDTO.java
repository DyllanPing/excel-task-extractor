package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;


@Data
public class HumanCountResponseDTO {
    @JsonProperty("UUID")
    private String UUID;
    private int tableType;
    private int enterDirection;
    private List<QueryTableItem> queryTable;
    private long total;
    public static class QueryTableItem {
        private long startTime;
        private long endTime;
        private int humanNum;


        public long getStartTime() {
            return startTime;
        }

        public void setStartTime(long startTime) {
            this.startTime = startTime;
        }

        public long getEndTime() {
            return endTime;
        }

        public void setEndTime(long endTime) {
            this.endTime = endTime;
        }

        public int getHumanNum() {
            return humanNum;
        }

        public void setHumanNum(int humanNum) {
            this.humanNum = humanNum;
        }
    }
    public int calculateTotalHumanNum() {
        return queryTable == null ? 0 :
                queryTable.stream().mapToInt(QueryTableItem::getHumanNum).sum();
    }
}
