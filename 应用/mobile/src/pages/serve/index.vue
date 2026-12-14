<template>
  <!-- 服务配置 -->
  <view class="serve">
    <view class="title">
      <text>服务</text>
    </view>
    <view
      v-if="serveList.length > 0"
      class="content"
    >
      <view
        v-for="(item, index) in serveList"
        :key="index"
        class="item"
        @click="onToConfigPage(item.equipmentId)"
      >
        <view class="left">
          <text class="subtitle">{{ item.equipmentName }}</text>
          <view class="text">
            {{ computeResourceTitle(item) }}
          </view>
        </view>
        <u-icon
          color="#b5b5b5"
          name="arrow-right"
        />
      </view>
    </view>
    <view
      v-else
      class="empty"
    >
      <image
        class="image"
        src="~@/static/images/serve/serve_empty.png"
      />
      <view class="text">暂无服务</view>
    </view>
  </view>
</template>

<script>
import { getServeList } from "@/api/serve";

export default {
  name: "Serve",
  data() {
    return {
      // 服务列表
      serveList: [],
    };
  },
  onShow() {
    this.getServeList();
  },
  methods: {
    /**
     * 跳转到服务配置页面
     */
    onToConfigPage(id) {
      this.$tab.navigateTo(`/pages/serve/detail/index?equipmentId=${id}`);
    },
    /**
     * 获取服务列表
     */
    getServeList() {
      getServeList()
        .then((res) => {
          this.serveList = res.data["userDeviceServiceList"];
        })
        .finally(() => {
          // 停止下拉刷新
          uni.stopPullDownRefresh();
        });
    },
    /**
     * 处理资源包标题
     * @param item 信息
     */
    computeResourceTitle(item) {
      if (Number(item.cloudRecordDays) === 0 && !item.algorithmSceneName) return "视频纳管包";
      return (
        "云存储" +
        item.cloudRecordDays +
        "天" +
        (item.algorithmSceneName ? " | " + item.algorithmSceneName + "场景" : "")
      );
    },
  },
  /**
   * 刷新事件
   */
  onPullDownRefresh() {
    // 重新拉取数据
    this.getServeList();
  },
};
</script>

<style scoped lang="scss">
.serve {
  padding: calc(32rpx + var(--status-bar-height)) 48rpx calc(var(--window-bottom) + 20rpx) 48rpx;
  width: 100vw;
  min-height: 100%;
  background: transparent url("~@/static/images/serve/background.png") center/100% 100%;
  display: flex;
  flex-direction: column;
  .title {
    font-weight: 700;
    font-size: 48rpx;
    color: #1e2128;
    padding-bottom: 4rpx;
  }
  .content {
    .item {
      margin-top: 20rpx;
      padding: 32rpx;
      background: #ffffff;
      border: 2rpx solid #ffffff;
      border-radius: 16rpx;
      display: flex;
      align-items: center;
      justify-content: space-between;
      .left {
        flex: 1;
        min-width: 0;
        margin-right: 16rpx;
        display: flex;
        flex-direction: column;
        .subtitle {
          font-weight: 700;
          font-size: 32rpx;
          color: #222222;
          overflow: hidden;
          text-overflow: ellipsis;
          display: -webkit-box;
          -webkit-box-orient: vertical;
          -webkit-line-clamp: 2;
          word-break: break-all;
        }
        .text {
          margin-top: 16rpx;
          opacity: 0.6;
          font-size: 28rpx;
        }
      }
    }
  }
  .empty {
    height: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
    flex: 1;
    justify-content: center;
    .image {
      width: 504rpx;
      height: 348rpx;
    }
    .text {
      font-size: 28rpx;
      color: #a6b0ba;
    }
  }
}
</style>
