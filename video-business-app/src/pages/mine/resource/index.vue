<template>
  <!-- 资源包信息 -->
  <view
    class="mine-resource"
    :style="{ '--navBarHeight': `${navBarHeight}px` }"
  >
    <vba-navbar text="资源包信息"  background="rgba(0,0,0,0)" />
    <view class="tabs">
      <view
        v-for="(item, index) in tabs"
        :key="index"
        class="tab-item"
        :class="{ active: currentTab === item.value }"
        @click="handleTabChange(item)"
      >
        <text>{{ item.name }}</text>
        <view class="active-line" v-if="currentTab === item.value"></view>
      </view>
    </view>
    <scroll-view
      v-if="resourceList.length > 0"
      class="content"
      scroll-y
      :lower-threshold="80"
      @scrolltolower="onReachBottom"
    >
      <view
        v-for="(item, index) in resourceList"
        :key="index"
        class="item"
        :class="{ 'is-expired': isExpired(item) }"
      >
        <view class="item-header">
          <view class="title">
            <text>{{ computeResourceTitle(item) }}</text>
          </view>
          <view class="usage">
            <text class="usage-label">可用余量</text>
            <text class="usage-value">{{ computeUsingStatus(item.usingStatus) }}</text>
          </view>
        </view>
        
        <view class="item-body">
          <view class="info-row">
            <text class="label">资源包ID：</text>
            <text class="value">{{ item.id }}</text>
          </view>
          <view class="info-row">
            <text class="label">有效期：</text>
            <text class="value">{{ item.startDate }} - {{ item.endDate }}</text>
          </view>
          <view class="info-row">
            <text class="label">宽带账号/接入号：</text>
            <text class="value">{{ item.serialNumber || "—" }}</text>
          </view>
          <view class="info-row">
            <text class="label">下单来源：</text>
            <text class="value">{{ formatOrderSource(item.orderSource) }}</text>
          </view>
        </view>
      </view>
    </scroll-view>

    <view
      v-else
      class="mine-resource--empty"
    >
      <image
        class="empty__icon"
        src="~@/static/images/mine/resource_empty.png"
      />
      <text class="empty__text">暂无资源包</text>
    </view>
  </view>
</template>

<script>
import { getResourceList } from "@/api/mine";

export default {
  name: "MineResource",
  data() {
    return {
      // 资源包列表
      resourceList: [],
      // 分页信息
      page: {
        pageNum: 1,
        pageSize: 10,
        total: 0,
      },
      // Tab 列表
      tabs: [
        { name: "云存储", value: 1 },
        { name: "AI算法", value: 2 },
        { name: "平台推送", value: 3 },
      ],
      // 当前选中的 Tab
      currentTab: 1,
    };
  },
  computed: {
    // 导航栏高度
    navBarHeight() {
      return this.$store.state.system.navBarHeight;
    },
  },
  created() {
    this.getResourceList();
  },
  methods: {
    /** 下单来源：1=普通CBSS，2=云网小微 */
    formatOrderSource(orderSource) {
      const orderSourceMap = {
        1: "普通CBSS",
        2: "云网小微",
      };
      if (!orderSource) return "—";
      return orderSourceMap[orderSource] || orderSource;
    },
    computeUsingStatus(usingStatus) {
      if(!usingStatus || !usingStatus.includes('/')){
        return usingStatus || '0/0';
      }
      const [used, total] = usingStatus.split('/').map(Number);
      return `${total-used}/${total}`;
    },
    /**
     * 获取资源包列表
     */
    getResourceList() {
      // 传递 type 参数，值取 currentTab
      getResourceList({ ...this.page, resourceType: this.currentTab })
        .then((res) => {
          this.resourceList = [...this.resourceList, ...res.data["records"]];
          this.page.total = res.data["total"];
        })
        .finally(() => {
          // 停止下拉刷新
          uni.stopPullDownRefresh();
        });
    },
    /**
     * 切换 Tab
     */
    handleTabChange(item) {
      if (this.currentTab === item.value) return;
      this.currentTab = item.value;
      this.resourceList = [];
      this.page.pageNum = 1;
      this.page.total = 0;
      this.getResourceList();
    },
    /**
     * 处理资源包标题
     * @param row 信息
     */
    computeResourceTitle(row) {
      if (Number(row.cloudRecordDays) === 0 && !row.scene) return "视频纳管包";
      return "云存储" + row.cloudRecordDays + "天" + (row.scene ? " | " + row.scene : "");
    },
    /**
     * 判断是否过期
     * @param item
     * @returns {boolean}
     */
    isExpired(item) {
      if (!item.endDate) return false;
      const endDate = new Date(item.endDate.replace(/-/g, '/'));
      const now = new Date();
      // 如果结束日期小于当前日期，则过期
      // 将当前时间设为当天的 00:00:00 以避免当天未过期的情况
      now.setHours(0, 0, 0, 0);
      return endDate < now;
    },
  },
  /**
   * 刷新事件
   */
  onPullDownRefresh() {
    // 清空数据
    this.resourceList = [];
    // 重置页码
    this.page.pageNum = 1;
    this.getResourceList();
  },
  /**
   * 触底事件
   */
  onReachBottom() {
    // 判断是否还有数据
    if (this.page.pageNum * this.page.pageSize < this.page.total) {
      this.page.pageNum++;
      this.getResourceList();
    }
  },
};
</script>

<style scoped lang="scss">
.mine-resource {
  background: linear-gradient(180deg, #e8f1ff 0%, #eef2f5 40%, #f5f7f9 100%);
  min-height: 100vh;
  width: 100%;
  .vba-navbar {
    position: fixed;
    top: 0;
    z-index: 1;
  }
  display: flex;
  flex-direction: column;
  &--empty {
    position: relative;
    bottom: calc(var(--status-bar-height) + var(--navBarHeight) + 88rpx);
    justify-content: center;
    height: 100%;
    width: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
    flex: 1;
    .empty__icon {
      width: 251.89px;
      height: 173.77px;
    }
    .empty__text {
      font-size: 14px;
      color: #a6b0ba;
    }
  }
  .tabs {
    position: fixed;
    // 真机上导航栏通常还包含 status-bar，高度需要一起考虑，否则 tabs 会压到 navbar
    top: calc(var(--status-bar-height) + var(--navBarHeight));
    left: 0;
    right: 0;
    height: 88rpx;
    display: flex;
    align-items: center;
    justify-content: space-around;
    z-index: 9;
    
    .tab-item {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      height: 100%;
      position: relative;
      font-size: 28rpx;
      color: #666666;
      
      &.active {
        color: #2979ff;
        font-weight: bold;
      }
      
      .active-line {
        position: absolute;
        bottom: 0;
        width: 40rpx;
        height: 4rpx;
        background-color: #2979ff;
        border-radius: 2rpx;
      }
    }
  }
  .content {
    width: 100%;
    // 可滚动区域高度：屏幕高度 - (状态栏+导航栏+tabs) - 底部安全区/TabBar
    height: calc(100vh - (var(--status-bar-height) + var(--navBarHeight) + 88rpx) - var(--window-bottom));
    // 顶部留白，避免内容紧贴 tabs
    margin-top: calc(12rpx + var(--status-bar-height) + var(--navBarHeight) + 88rpx);
    padding: 0 40rpx 20rpx 40rpx;
    // 底部留白，避免被 tabbar / 安全区遮挡
    padding-bottom: calc(20rpx + env(safe-area-inset-bottom) + var(--window-bottom));
    .item {
      margin-top: 20rpx;
      padding: 32rpx 32rpx 48rpx 32rpx;
      width: 100%;
      background: #ffffff;
      border: 2rpx solid #ffffff;
      border-radius: 16rpx;
      
      .item-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 24rpx;
        
        .title {
          font-weight: bold;
          font-size: 32rpx;
          color: #333333;
        }
        
        .usage {
          display: flex;
          align-items: center;
          
          .usage-label {
            font-size: 24rpx;
            color: #999999;
            margin-right: 8rpx;
          }
          
          .usage-value {
            font-size: 36rpx;
            font-weight: bold;
            color: #2979ff;
          }
        }
      }
      
      .item-body {
        .info-row {
          display: flex;
          align-items: center;
          margin-bottom: 12rpx;
          font-size: 26rpx;
          color: #666666;
          
          &:last-child {
            margin-bottom: 0;
          }
          
          .label {
            margin-right: 8rpx;
          }
          
          .value {
            color: #333333;
          }
        }
      }
      
      // 过期样式
      &.is-expired {
        .title, .usage-value, .info-row .value {
          color: #999999 !important;
        }
      }
    }
  }
}
</style>
