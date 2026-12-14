<template>
  <u-popup
    :show="show"
    mode="bottom"
    round="16"
    :closeOnClickOverlay="true"
    @close="onClose"
  >
    <view class="popup-panel">
      <view class="popup-panel__handle" />
      <view class="popup-panel__header">
        <text class="popup-panel__title">选择门店</text>
        <text class="popup-panel__subtitle">筛选后只看该门店的摄像头</text>
      </view>

      <view class="search">
        <image
          src="/static/images/mine/group/icon_search.png"
          class="search__icon"
        />
        <input
          v-model="keyword"
          class="search__input"
          type="text"
          maxlength="30"
          placeholder="搜索店铺名称"
          confirm-type="search"
          placeholder-class="search__placeholder"
          @input="onKeywordInput"
          @confirm="reload"
        />
        <u-icon
          v-if="keyword"
          name="close-circle-fill"
          size="16"
          color="#cccccc"
          @click="onClearKeyword"
        />
      </view>

      <scroll-view
        scroll-y
        class="store-list"
        @scrolltolower="onLoadMore"
      >
        <view
          class="store-item"
          :class="{ 'store-item--active': !selectedId }"
          @click="onSelectAll"
        >
          <view class="store-item__main">
            <text class="store-item__name">全部门店</text>
          </view>
          <u-icon
            v-if="!selectedId"
            name="checkmark"
            size="18"
            color="#436fff"
          />
        </view>

        <view
          v-for="item in list"
          :key="item.id"
          class="store-item"
          :class="{ 'store-item--active': item.id === selectedKey }"
          @click="onSelect(item)"
        >
          <view class="store-item__main">
            <text class="store-item__name">{{ item.name }}</text>
            <text v-if="item.address" class="store-item__address">{{ item.address }}</text>
          </view>
          <u-icon
            v-if="item.id === selectedKey"
            name="checkmark"
            size="18"
            color="#436fff"
          />
        </view>

        <view v-if="!list.length" class="empty" @click="onEmptyClick">
          <text class="empty__text">{{ emptyText }}</text>
        </view>
        <view v-else-if="loading && pageNum > 1" class="list-footer">
          <text class="list-footer__text">加载中...</text>
        </view>
        <view v-else-if="finished" class="list-footer">
          <text class="list-footer__text">没有更多了</text>
        </view>
      </scroll-view>
    </view>
  </u-popup>
</template>

<script>
import { getStorePage } from "@/api/patrol";

const PAGE_SIZE = 20;

export default {
  name: "PatrolStorePicker",
  props: {
    show: {
      type: Boolean,
      default: false,
    },
    selectedId: {
      type: [String, Number],
      default: "",
    },
  },
  data() {
    return {
      keyword: "",
      list: [],
      pageNum: 1,
      finished: false,
      loading: false,
      // idle | loading | success | fail
      status: "idle",
      keywordTimer: null,
      fetchToken: 0,
    };
  },
  computed: {
    selectedKey() {
      return this.selectedId ? String(this.selectedId) : "";
    },
    emptyText() {
      if (this.status === "loading") return "正在加载门店...";
      if (this.status === "fail") return "门店加载失败，点击重试";
      if ((this.keyword || "").trim()) return "暂无匹配的门店";
      return "暂无门店";
    },
  },
  watch: {
    show(val) {
      this.reload();
    },
  },
  beforeDestroy() {
    this.clearKeywordTimer();
  },
  methods: {
    onClose() {
      this.$emit("close");
    },
    onSelectAll() {
      this.$emit("select", null);
    },
    onSelect(item) {
      if (!item?.id) return;
      this.$emit("select", item);
    },
    onClearKeyword() {
      this.keyword = "";
      this.reload();
    },
    onKeywordInput() {
      this.clearKeywordTimer();
      this.keywordTimer = setTimeout(() => {
        this.reload();
      }, 300);
    },
    clearKeywordTimer() {
      if (this.keywordTimer) {
        clearTimeout(this.keywordTimer);
        this.keywordTimer = null;
      }
    },
    onEmptyClick() {
      if (this.status === "fail") this.reload();
    },
    onLoadMore() {
      if (this.loading || this.finished) return;
      this.fetchStores(false);
    },
    reload() {
      this.fetchStores(true);
    },
    pickPage(res) {
      const data = res?.data;
      if (Array.isArray(data)) {
        return { records: data, total: data.length, knownTotal: true };
      }
      const records = Array.isArray(data?.records)
        ? data.records
        : Array.isArray(data?.list)
          ? data.list
          : [];
      const knownTotal = data && data.total != null && data.total !== "";
      return {
        records,
        total: knownTotal ? Number(data.total) : 0,
        knownTotal,
      };
    },
    normalizeStore(item = {}) {
      const id =
        item.id != null && item.id !== ""
          ? String(item.id)
          : item.storeId != null && item.storeId !== ""
            ? String(item.storeId)
            : "";
      return {
        id,
        name: item.name || item.storeName || item.shopName || "未命名门店",
        address: item.fullAddress || item.address || "",
      };
    },
    async fetchStores(reset) {
      if (this.loading && !reset) return;
      const token = ++this.fetchToken;
      if (reset) {
        this.pageNum = 1;
        this.finished = false;
        this.list = [];
        this.status = "loading";
      }
      this.loading = true;
      try {
        const params = {
          pageNum: this.pageNum,
          pageSize: PAGE_SIZE,
        };
        const keyword = (this.keyword || "").trim();
        if (keyword) params.keyword = keyword;
        const res = await getStorePage(params);
        if (token !== this.fetchToken) return;
        const page = this.pickPage(res);
        const stores = page.records
          .map((item) => this.normalizeStore(item))
          .filter((item) => item.id);
        if (reset) {
          this.list = stores;
        } else {
          const exists = {};
          this.list.forEach((item) => {
            exists[item.id] = true;
          });
          stores.forEach((item) => {
            if (exists[item.id]) return;
            exists[item.id] = true;
            this.list.push(item);
          });
        }
        const loaded = reset ? stores.length : this.list.length;
        const reachedEnd =
          page.records.length < PAGE_SIZE ||
          (page.knownTotal && loaded >= page.total);
        this.finished = reachedEnd;
        if (!reachedEnd) this.pageNum += 1;
        this.status = "success";
      } catch (e) {
        if (token !== this.fetchToken) return;
        if (reset) this.list = [];
        this.status = "fail";
      } finally {
        if (token === this.fetchToken) this.loading = false;
      }
    },
  },
};
</script>

<style lang="scss" scoped>
.popup-panel {
  padding: 16rpx 32rpx calc(24rpx + env(safe-area-inset-bottom));
  background: #ffffff;
  box-sizing: border-box;

  &__handle {
    width: 64rpx;
    height: 8rpx;
    margin: 0 auto 20rpx;
    border-radius: 8rpx;
    background: #e5e7eb;
  }

  &__header {
    margin-bottom: 24rpx;
    text-align: center;
  }

  &__title {
    display: block;
    font-size: 34rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 48rpx;
  }

  &__subtitle {
    display: block;
    margin-top: 8rpx;
    font-size: 24rpx;
    color: #9aa0aa;
    line-height: 34rpx;
  }
}

.search {
  height: 80rpx;
  padding: 0 24rpx;
  margin-bottom: 20rpx;
  background: #f5f7f9;
  border-radius: 40rpx;
  display: flex;
  align-items: center;
  box-sizing: border-box;

  &__icon {
    width: 36rpx;
    height: 36rpx;
    flex-shrink: 0;
    margin-right: 16rpx;
  }

  &__input {
    flex: 1;
    height: 80rpx;
    font-size: 28rpx;
    color: #1e2128;
  }

  &__placeholder {
    color: #9aa0aa;
  }
}

.store-list {
  height: 640rpx;
}

.store-item {
  display: flex;
  align-items: center;
  min-height: 96rpx;
  padding: 20rpx 24rpx;
  margin-bottom: 16rpx;
  box-sizing: border-box;
  border-radius: 16rpx;
  background: #f5f6f8;
  border: 2rpx solid transparent;

  &--active {
    background: #edf1ff;
    border-color: #436fff;
  }

  &__main {
    flex: 1;
    min-width: 0;
    margin-right: 16rpx;
  }

  &__name {
    display: block;
    font-size: 28rpx;
    font-weight: 500;
    color: #1e2128;
    line-height: 40rpx;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__address {
    display: block;
    margin-top: 6rpx;
    font-size: 22rpx;
    color: #9aa0aa;
    line-height: 32rpx;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }
}

.empty {
  padding: 80rpx 0;
  text-align: center;

  &__text {
    font-size: 26rpx;
    color: #9aa0aa;
    line-height: 36rpx;
  }
}

.list-footer {
  padding: 12rpx 0 24rpx;
  text-align: center;

  &__text {
    font-size: 24rpx;
    color: #9aa0aa;
    line-height: 34rpx;
  }
}
</style>
