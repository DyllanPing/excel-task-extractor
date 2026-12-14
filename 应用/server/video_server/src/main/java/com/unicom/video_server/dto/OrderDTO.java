package com.unicom.video_server.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * @auth yangmao
 * @date 2024/8/19 9:11
 * @description
 */

@Getter
@Setter
@Schema(description = "cbss工单")
public class OrderDTO {

    private CbssHeader header;

    @Getter
    @Setter
    public class CbssHeader {

        private String appKey;

        private String timestamp;

        private String signature;
    }
    @Valid
    private Body body;

    @Getter
    @Setter
    @JsonNaming(PropertyNamingStrategy.SnakeCaseStrategy.class)
    public class Body {

        @Schema(description = "省份编码")
        @NotNull(message = "province_code参数为空")
        private String provinceCode;

        @Schema(description = "地市编码")
        @NotNull(message = "eparchy_code参数为空")
        private String eparchyCode;

        @Schema(description = "区县编码")
        @NotNull(message = "county_code参数为空")
        private String countyCode;

        @Schema(description = "手机号码")
        @NotNull(message = "serial_number参数为空")
        private String serialNumber;

        @Schema(description = "资源id")
        @NotNull(message = "resource_id参数为空")
        private Integer resourceId;

        @Schema(description = "操作类型 0 新增 1退订 10回复 11停机 12注销")
        @NotNull(message = "modify_tag参数为空")
        private Integer modifyTag;

        @Schema(description = "cbss订单id")
        @NotNull(message = "order_id参数为空")
        private String orderId;

        @NotNull(message = "start_date参数为空")
        @Schema(description = "资源包开始时间")
        private String startDate;

        @NotNull(message = "end_date参数为空")
        @Schema(description = "资源包结束时间")
        private String endDate;

        @Schema(description = "订单总价")
        @NotNull(message = "price_sum参数为空")
        private Float priceSum;

        @Schema(description = "套餐定价")
        @NotNull(message = "price_order参数为空")
        private Float priceOrder;

        @Schema(description = "下单时间")
        @NotNull(message = "order_time参数为空")
        private String orderTime;

        @Schema(description = "发展人信息")
        private DevelopInfo developInfo;

        @Schema(description = "状态变化")
        private Integer userStatus;

        // 在此场景下，服务id等同于订单id，可以根据其唯一性实现变更流程
        @Schema(description = "服务id")
        @NotNull(message = "service_item_id参数为空")
        private String serviceItemId;

        @Getter
        @Setter
        public class DevelopInfo {
            @Schema(description = "发展人所在部门编码")
            private String developDepartId;

            @Schema(description = "发展人名称")
            private String developStaffName;

            @Schema(description = "发展人地市")
            private String developEparchyCode;

            @Schema(description = "发展人联系方式")
            private String developNumber;
        }
    }

}
