<template>
  <view class="page">
    <view class="page-header">
      <view class="header">
        <image
          class="header-back"
          src="/static/images/components/navbar_back.png"
          @click="onBack"
        />
        <text class="header-title">图片中心</text>
      </view>
    </view>

    <view class="tabs">
      <view
        v-for="tab in tabs"
        :key="tab.value"
        class="tabs__item"
        :class="{ 'tabs__item--active': activeTab === tab.value }"
        @click="onTabChange(tab.value)"
      >
        <text>{{ tab.label }}</text>
      </view>
    </view>

    <scroll-view
      scroll-y
      class="content"
      @scrolltolower="onScrollToLower"
    >
      <view
        v-if="imageList.length"
        class="image-grid"
      >
        <view
          v-for="item in imageList"
          :key="item.id"
          class="image-card"
          @click="previewImage(item)"
        >
          <image
            v-if="item.url"
            class="image-card__image"
            :src="item.url"
            mode="aspectFill"
          />
          <view
            v-else
            class="image-card__placeholder"
          >
            <text>{{ item.description }}</text>
          </view>
          <view
            class="image-card__detail-btn"
            @click.stop="onViewDetail(item)"
          >
            <text>巡店详情</text>
          </view>
          <view class="image-card__mask">
            <view class="image-card__camera">
              <u-icon
                name="camera"
                :color="item.equipmentName ? '#ff9800' : '#c8cdd4'"
                size="12"
              />
              <text
                class="image-card__camera-name"
                :class="{ 'image-card__camera-name--empty': !item.equipmentName }"
              >{{ item.equipmentName || "未关联" }}</text>
            </view>
            <text class="image-card__title">
              {{ item.storeName }} {{ item.date }} {{ item.source === 'record' ? '巡店记录' : '点检项' }}
            </text>
          </view>
        </view>
      </view>

      <view
        v-else-if="!loading"
        class="empty"
        @click="onEmptyClick"
      >
        <text class="empty__text">{{ emptyText }}</text>
      </view>

      <view
        v-if="loading && page.pageNum > 1"
        class="list-footer"
      >
        <text class="list-footer__text">加载中...</text>
      </view>
      <view
        v-else-if="finished && imageList.length"
        class="list-footer"
      >
        <text class="list-footer__text">没有更多了</text>
      </view>
    </scroll-view>
  </view>
</template>

<script>
import PatrolNavbar from "@/pages/patrol/components/patrol-navbar/index.vue";
import { getInspectionPhotoPage } from "@/api/patrol";
import { loading, closeLoading } from "@/plugins/message";

const TABS = [
  { label: "全部", value: "all" },
  { label: "签到", value: "sign_in" },
  { label: "签退", value: "sign_out" },
  { label: "问题", value: "problem" },
  { label: "整改", value: "rectification" },
  // { label: "截图", value: "snapshot" },
];

function formatDate(value) {
  if (!value) return "";
  const text = String(value);
  if (text.length >= 10) return text.slice(0, 10);
  return text;
}

export default {
  name: "PatrolImage",
  components: {
    PatrolNavbar,
  },
  data() {
    return {
      activeTab: "all",
      tabs: TABS,
      recordId: "",
      /** 路由传入且未命中 Tab 的 photoType */
      queryPhotoType: "",
      imageList: [],
      page: {
        pageNum: 1,
        pageSize: 20,
      },
      total: 0,
      loading: false,
      finished: false,
      status: "idle",
    };
  },
  computed: {
    emptyText() {
      if (this.status === "fail") return "加载失败，点击重试";
      if (this.status === "loading") return "加载中...";
      return "暂无相关图片";
    },
  },
  onLoad(query = {}) {
    this.recordId = query.recordId || query.id || "";
    const photoType = query.photoType || "";
    if (photoType) {
      const matched = TABS.find((tab) => tab.value === photoType);
      if (matched) {
        this.activeTab = matched.value;
        this.queryPhotoType = "";
      } else {
        this.queryPhotoType = photoType;
      }
    }
    this.fetchList(true);
  },
  methods: {
    onBack() {
      this.$tab.navigateBack();
    },
    onTabChange(value) {
      if (this.activeTab === value) return;
      this.activeTab = value;
      // 切换 Tab 后以 Tab 为准，不再沿用路由 photoType
      this.queryPhotoType = "";
      this.fetchList(true);
    },
    onScrollToLower() {
      if (this.loading || this.finished) return;
      this.page.pageNum += 1;
      this.fetchList(false);
    },
    onEmptyClick() {
      if (this.status === "fail") {
        this.fetchList(true);
      }
    },
    buildParams() {
      const params = {
        pageNum: this.page.pageNum,
        pageSize: this.page.pageSize,
      };
      if (this.recordId) {
        params.recordId = this.recordId;
      }
      if (this.queryPhotoType) {
        params.photoType = this.queryPhotoType;
      } else if (this.activeTab && this.activeTab !== "all") {
        params.photoType = this.activeTab;
      }
      return params;
    },
    normalizeItem(item = {}, index = 0) {
      const url =
        item.url ||
        item.photoUrl ||
        item.fileUrl ||
        item.imageUrl ||
        item.photo ||
        "";
      const createTime =
        item.createTime || item.photoTime || item.captureTime || item.date || "";
      return {
        id: item.id || item.photoId || `${createTime}-${index}`,
        url,
        description: item.description || item.remark || "暂无图片",
        storeName: item.storeName || item.shopName || item.name || "",
        equipmentName: item.equipmentName || "",
        date: formatDate(createTime),
        type: item.photoType || item.type || "",
        recordId: item.recordId || "",
        raw: item,
        source: item.source || "",
      };
    },
    async fetchList(reset = false) {
      if (this.loading) return;
      if (reset) {
        this.page.pageNum = 1;
        this.imageList = [];
        this.total = 0;
        this.finished = false;
        this.status = "loading";
        loading("加载中...");
      }
      this.loading = true;
      try {
        const res = await getInspectionPhotoPage(this.buildParams());
        const records = Array.isArray(res?.data?.records)
          ? res.data.records
          : Array.isArray(res?.data?.list)
            ? res.data.list
            : Array.isArray(res?.data)
              ? res.data
              : [];
        const total = Number(res?.data?.total);
        const mapped = records.map((item, index) =>
          this.normalizeItem(item, index)
        );
        this.imageList = reset ? mapped : [...this.imageList, ...mapped];
        this.total =
          Number.isFinite(total) && total >= 0 ? total : this.imageList.length;
        this.finished =
          mapped.length < this.page.pageSize ||
          (this.total > 0 && this.imageList.length >= this.total);
        this.status = "success";
      } catch (e) {
        if (!reset && this.page.pageNum > 1) {
          this.page.pageNum -= 1;
        }
        if (reset) {
          this.imageList = [];
          this.total = 0;
          this.finished = false;
        }
        this.status = "fail";
      } finally {
        this.loading = false;
        if (reset) closeLoading();
      }
    },
    previewImage(item) {
      if (!item.url) return;
      uni.previewImage({
        current: item.url,
        urls: this.imageList.map((image) => image.url).filter(Boolean),
      });
    },
    onViewDetail(item) {
      if (!item.recordId) {
          uni.showToast({ title: "暂无巡店记录", icon: "none" });
          return;
      }
      this.$tab.navigateTo(
        `/pages/patrol/patrol-records-detail/index?id=${item.recordId}`
      );
    },
  },
};
</script>

<style lang="scss" scoped>
.page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: transparent url("~@/static/images/serve/background.png")
  center/100% 100%;
  overflow: hidden;
}

.page-header {
  position: sticky;
  top: 0;
  z-index: 10;
  flex-shrink: 0;
}

.header {
  position: relative;
  width: 100%;
  height: calc(96rpx + var(--status-bar-height));
  padding: calc(26rpx + var(--status-bar-height)) 112rpx 26rpx;
  box-sizing: border-box;
  background: transparent;
  text-align: center;
}

.header-back {
  position: absolute;
  left: 40rpx;
  width: 48rpx;
  height: 48rpx;
}

.header-title {
  width: 100%;
  height: 44rpx;
  line-height: 44rpx;
  font-size: 32rpx;
  color: #1e2128;
  text-align: center;
}

.tabs {
  height: 96rpx;
  display: flex;
  flex-shrink: 0;
  border-bottom: 1rpx solid #eef0f3;

  &__item {
    flex: 1;
    height: 96rpx;
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 28rpx;
    color: #8a9099;

    &::after {
      content: "";
      width: 0;
      height: 4rpx;
      position: absolute;
      left: 50%;
      bottom: 0;
      border-radius: 2rpx;
      background-color: #436fff;
      transform: translateX(-50%);
      transition: width 0.2s ease;
    }

    &--active {
      color: #436fff;
      font-weight: 500;

      &::after {
        width: 96rpx;
      }
    }
  }
}

.content {
  flex: 1;
  height: 0;
  box-sizing: border-box;
}

.image-grid {
  display: flex;
  flex-wrap: wrap;
  padding: 24rpx 16rpx 32rpx;
  box-sizing: border-box;
}

.image-card {
  width: calc((100% - 32rpx) / 2);
  height: 320rpx;
  margin: 8rpx;
  position: relative;
  overflow: hidden;
  border-radius: 16rpx;
  background-color: #eef0f3;

  &__image,
  &__placeholder {
    width: 100%;
    height: 100%;
  }

  &__placeholder {
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 24rpx;
    box-sizing: border-box;
    font-size: 26rpx;
    color: #9aa0aa;
    text-align: center;
    line-height: 38rpx;
  }

  &__mask {
    width: 100%;
    min-height: 72rpx;
    padding: 8rpx 14rpx;
    position: absolute;
    right: 0;
    bottom: 0;
    left: 0;
    display: flex;
    flex-direction: column;
    align-items: stretch;
    justify-content: center;
    box-sizing: border-box;
    background: rgba(30, 33, 40, 0.68);
  }

  &__camera {
    width: 100%;
    display: flex;
    align-items: center;
    margin-bottom: 2rpx;
  }

  &__camera-name {
    flex: 1;
    min-width: 0;
    margin-left: 6rpx;
    overflow: hidden;
    font-size: 22rpx;
    color: #ff9800;
    line-height: 30rpx;
    white-space: nowrap;
    text-overflow: ellipsis;

    &--empty {
      color: #c8cdd4;
    }
  }

  &__detail-btn {
    position: absolute;
    top: 0;
    right: 0;
    padding: 6rpx 16rpx;
    background: rgba(67, 111, 255, 0.9);
    border-radius: 20rpx;
    font-size: 22rpx;
    color: #ffffff;
    z-index: 2;
  }

  &__title {
    flex: 1;
    overflow: hidden;
    font-size: 22rpx;
    color: #ffffff;
    line-height: 32rpx;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__source {
    font-size: 20rpx;
    color: #ffffff;
    line-height: 32rpx;
    opacity: 0.8;
    flex-shrink: 0;
    margin-left: 8rpx;
  }
}

.empty {
  min-height: 480rpx;
  display: flex;
  align-items: center;
  justify-content: center;

  &__text {
    font-size: 28rpx;
    color: #9aa0aa;
  }
}

.list-footer {
  padding: 24rpx 0 40rpx;
  display: flex;
  align-items: center;
  justify-content: center;

  &__text {
    font-size: 24rpx;
    color: #9aa0aa;
  }
}
</style>
