<template>
  <!-- 配置 -->
  <view class="serve-config">
    <vba-navbar text="详情" />
    <view class="content">
      <view class="title">{{ configuredResource.equipmentName }}</view>
      <view class="subtitle">当前服务</view>
      <view
        class="card"
        @click="onToSetting"
      >
        <view class="left">
          <text class="item__subtitle">{{ computeResourceTitle(configuredResource) }}</text>
          <text
            v-for="(row, index) in infoList"
            :key="index"
            class="item__text"
            :class="{ 'item__text--first': index === 0 }"
          >
            {{ row.label }}：{{ row.value }}
          </text>
        </view>
        <view class="right">
          <vba-tag :text="configuredResource.usingStatus" />
          <image
            src="@/static/images/mine/icon_arrow_right.png"
            class="right-icon"
          />
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import { getEquipmentConfigured } from "@/api/serve/detail";

export default {
  name: "ServeConfig",
  data() {
    return {
      // 设备id
      equipmentId: -1,
      // 当前服务
      configuredResource: [],
    };
  },
  computed: {
    // 获取算法场景名称
    algorithmSceneName() {
      return this.configuredResource.algorithmSceneName ? " | " + this.configuredResource.algorithmSceneName : "";
    },
    // 详情字段列表
    infoList() {
      const item = this.configuredResource || {};
      const validPeriod = item.startDate || item.endDate
        ? `${item.startDate || "-"} — ${item.endDate || "-"}`
        : "-";
      return [
      { label: "资源包ID", value: item.resourceId || "-" },
        { label: "有效期", value: validPeriod },
        { label: "宽带账号/接入号", value: item.serialNumber || "—" },
        { label: "下单来源", value: this.formatOrderSource(item.orderSource) },
      ];
    },
  },
  onLoad(params) {
    this.equipmentId = params.equipmentId;
  },
  onShow() {
    this.getEquipmentConfigured();
  },
  methods: {
    /**
     * 获取设备配置信息
     */
    getEquipmentConfigured() {
      getEquipmentConfigured(this.equipmentId).then((res) => {
        this.configuredResource = res.data;
      });
    },
    /**
     * 跳转至设备配置页
     */
    onToSetting() {
      uni.navigateTo({
        url: `/pages/device/setting/index?operateType=edit&equipmentId=${this.equipmentId}&resourceId=${this.configuredResource.resourceId}`,
      });
    },
    /**
     * 处理资源包标题
     * @param item 信息
     */
    computeResourceTitle(item) {
      if (Number(item.cloudRecordDays) === 0 && !item.algorithmSceneName) return "视频纳管包";
      return "云存储" + item.cloudRecordDays + "天" + (item.algorithmSceneName ? " | " + item.algorithmSceneName : "");
    },
        /**
     * 下单来源：1=普通CBSS，2=云网小微
     */
     formatOrderSource(orderSource) {
      const orderSourceMap = {
        1: "普通CBSS",
        2: "云网小微",
      };
      if (!orderSource) return "—";
      return orderSourceMap[orderSource] || orderSource;
    },
  },
};
</script>

<style scoped lang="scss">
.serve-config {
  .content {
    padding: 46rpx 40rpx 0 40rpx;
    .title {
      font-size: 36rpx;
      color: #222222;
    }
    .subtitle {
      opacity: 0.6;
      font-size: 24rpx;
      color: #222222;
      margin: 16rpx 0;
    }
    .card {
      padding: 32rpx;
      background: #ffffff;
      border-radius: 8rpx;
      display: flex;
      justify-content: space-between;
      .left {
        flex: 1;
        min-width: 0;
        display: flex;
        flex-direction: column;
        .item__subtitle {
          font-size: 32rpx;
          color: #222222;
        }
        .item__text {
          opacity: 0.5;
          font-size: 28rpx;
          color: #222222;
          margin-top: 8rpx;
          word-break: break-all;
        }
        .item__text--first {
          margin-top: 16rpx;
        }
      }
      .right {
        flex-shrink: 0;
        margin-left: 16rpx;
        display: flex;
        flex-direction: column;
        align-items: flex-end;
        justify-content: space-between;
        &-icon {
          width: 20rpx;
          height: 28rpx;
        }
      }
    }
  }
}
</style>
