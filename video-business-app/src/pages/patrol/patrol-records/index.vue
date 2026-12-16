<template>
  <view class="page">
    <view class="page-header">
      <view class="header">
        <image
          class="header-back"
          src="/static/images/components/navbar_back.png"
          @click="onBack"
        />
        <text class="header-title">巡店记录</text>
      </view>
    </view>

    <view class="content">
      <view class="filter-row">
        <view class="filter-item" @click="onOpenStorePicker">
          <text class="filter-label">{{ storeText }}</text>
          <image
            src="/static/images/patrol/down.png"
            class="filter-arrow"
          />
        </view>
      </view>

      <view class="tabs">
        <view
          v-for="tab in timeTabs"
          :key="tab.value"
          class="tab-item"
          :class="{ active: activeTimeTab === tab.value }"
          @click="onTimeTabChange(tab.value)"
        >
          <text>{{ tab.label }}</text>
        </view>
      </view>

      <scroll-view
        class="list"
        scroll-y
        @scrolltolower="onScrollToLower"
      >
        <view
          v-for="item in storeList"
          :key="item._key"
          class="store-card"
          @click="onStoreClick(item)"
        >
          <view class="store-card__top">
            <view class="store-card__main">
              <view class="store-card__name-row">
                <text class="store-card__name">{{ item.storeName }}</text>
                <view
                  class="store-card__level"
                  :class="'store-card__level--' + item.scoreLevel"
                >
                  <text>{{ item.scoreLevelLabel }}</text>
                </view>
              </view>
              <view
                class="store-card__freq"
                :class="'store-card__freq--' + item.coverageLevel"
              >
                <text>{{ item.coverageText }}</text>
              </view>
            </view>
            <view
              class="store-card__score"
              :class="'store-card__score--' + item.scoreLevel"
            >
              <text class="store-card__score-value">{{ item.compositeText }}</text>
              <text class="store-card__score-label">综合</text>
            </view>
          </view>

          <view class="store-card__stats">
            <view class="store-card__stat">
              <text class="store-card__stat-label">巡店：</text>
              <text class="store-card__stat-num store-card__stat-num--primary">{{
                item.recordCount
              }}</text>
              <text class="store-card__stat-unit"> 次</text>
            </view>
            <view class="store-card__stat">
              <text class="store-card__stat-label">问题：</text>
              <text
                class="store-card__stat-num"
                :class="'store-card__stat-num--' + item.problemTone"
              >{{ item.problemCount }}</text>
              <text class="store-card__stat-unit"> 个</text>
            </view>
            <view class="store-card__stat">
              <text class="store-card__stat-label">累计得分：</text>
              <text class="store-card__stat-num store-card__stat-num--primary">{{
                item.scoreSumText
              }}</text>
            </view>
          </view>

          <view class="store-card__footer">
            <text class="store-card__time">最近巡店：{{ item.lastInspectionTime }}</text>
            <text class="store-card__link">查看详情 →</text>
          </view>
        </view>

        <view v-if="!storeList.length && !loading" class="empty">
          <text class="empty-text">暂无门店巡店记录</text>
        </view>
        <view v-if="loading && page.pageNum > 1" class="loading-more">
          <text>加载中...</text>
        </view>
        <view v-if="finished && storeList.length" class="no-more">
          <text>没有更多了</text>
        </view>
      </scroll-view>
    </view>

    <u-picker
      :show="pickerVisible"
      :columns="[storeOptions]"
      keyName="label"
      @confirm="onSelectStore"
      @cancel="pickerVisible = false"
    />
  </view>
</template>

<script>
import { loading, closeLoading } from "@/plugins/message";
import { getStoreList, getStoreMonthlyPage } from "@/api/patrol";

const TIME_TABS = [
  { label: "今日", value: "today" },
  { label: "本周", value: "week" },
  { label: "本月", value: "month" },
  { label: "全部", value: "all" },
];

export default {
  name: "PatrolRecord",
  data() {
    return {
      storeValue: "",
      storeOptions: [{ label: "全部门店", value: "" }],
      pickerVisible: false,
      activeTimeTab: "month",
      timeTabs: TIME_TABS,
      storeList: [],
      page: {
        pageNum: 1,
        pageSize: 10,
      },
      total: 0,
      loading: false,
      finished: false,
    };
  },
  computed: {
    storeText() {
      const found = this.storeOptions.find((s) => s.value === this.storeValue);
      return found ? found.label : "全部门店";
    },
  },
  onLoad() {
    this.fetchStoreList();
    this.fetchStoreMonthly(true);
  },
  methods: {
    onBack() {
      this.$tab.navigateBack();
    },
    onOpenStorePicker() {
      this.pickerVisible = true;
    },
    onSelectStore(event) {
      const item = event.value && event.value[0];
      if (!item) return;
      this.storeValue = item.value;
      this.pickerVisible = false;
      this.fetchStoreMonthly(true);
    },
    onTimeTabChange(value) {
      if (this.activeTimeTab === value) return;
      this.activeTimeTab = value;
      this.fetchStoreMonthly(true);
    },
    onStoreClick(item) {
      if (!item || !item.storeId) return;
      const query = [
        `storeId=${encodeURIComponent(item.storeId)}`,
        `storeName=${encodeURIComponent(item.storeName || "")}`,
        `dateRange=${encodeURIComponent(this.activeTimeTab)}`,
        `recordCount=${encodeURIComponent(String(item.recordCount || 0))}`,
      ];
      this.$tab.navigateTo(
        `/pages/patrol/patrol-records-store/index?${query.join("&")}`
      );
    },
    onScrollToLower() {
      if (this.loading || this.finished) return;
      this.page.pageNum += 1;
      this.fetchStoreMonthly(false);
    },
    async fetchStoreList() {
      try {
        const res = await getStoreList();
        const list = Array.isArray(res?.data) ? res.data : [];
        const stores = list.map((item) => ({
          label: item.name || item.storeName || "",
          value: String(item.id || item.storeId || ""),
        }));
        this.storeOptions = [{ label: "全部门店", value: "" }, ...stores];
      } catch (e) {
        // request 已处理业务错误
      }
    },
    async fetchStoreMonthly(reset = false) {
      if (this.loading) return;
      if (reset) {
        this.page.pageNum = 1;
        this.storeList = [];
        this.total = 0;
        this.finished = false;
        loading("加载中...");
      }
      this.loading = true;
      try {
        const res = await getStoreMonthlyPage(this.buildParams());
        const pageData = res?.data || {};
        const records = Array.isArray(pageData.records)
          ? pageData.records
          : Array.isArray(pageData.list)
            ? pageData.list
            : [];
        const normalized = records.map((item, index) =>
          this.normalizeStoreItem(item, index)
        );
        this.storeList = reset ? normalized : [...this.storeList, ...normalized];
        this.total = Number(pageData.total) || 0;
        this.finished =
          !records.length ||
          (this.total > 0 && this.storeList.length >= this.total);
      } catch (e) {
        if (this.page.pageNum > 1) {
          this.page.pageNum -= 1;
        }
      } finally {
        this.loading = false;
        if (reset) closeLoading();
      }
    },
    buildParams() {
      const params = {
        pageNum: this.page.pageNum,
        pageSize: this.page.pageSize,
        dateRange: this.activeTimeTab,
      };
      if (this.storeValue) {
        params.storeId = this.storeValue;
      }
      return params;
    },
    normalizeStoreItem(item = {}, index = 0) {
      const storeId =
        item.storeId != null && item.storeId !== "" ? String(item.storeId) : "";
      const recordCount = this.toNumber(item.recordCount);
      const problemCount = this.toNumber(item.problemCount);
      const hasRecord = recordCount > 0;
      const composite = this.formatComposite(item.compositeScore);
      const scoreLevel = !hasRecord
        ? "empty"
        : composite == null
          ? "unknown"
          : this.resolveScoreLevel(composite);
      const coverageLevel = hasRecord
        ? this.resolveCoverageLevel(this.toNumber(item.coverageRate))
        : "empty";
      const freqText = this.buildFreqText(recordCount, item.targetCount);

      return {
        _key: storeId || `store_${this.page.pageNum}_${index}`,
        storeId,
        storeName: item.storeName || "—",
        region: item.region || "—",
        recordCount,
        problemCount,
        problemTone: problemCount > 0 ? "danger" : "muted",
        scoreSumText: `${this.formatScore(item.scoreSum)}/${this.formatScore(item.totalScoreSum)}`,
        compositeText: composite == null ? "—" : `${composite}分`,
        scoreLevel,
        scoreLevelLabel: this.scoreLevelLabel(scoreLevel),
        coverageLevel,
        coverageText: hasRecord
          ? `${this.coverageLabel(coverageLevel)} · ${freqText}`
          : "暂无巡店",
          lastInspectionTime: item.lastInspectionTime || "—",
      };
    },
    toNumber(val) {
      const n = Number(val);
      return Number.isFinite(n) ? n : 0;
    },
    formatScore(val) {
      return String(Math.round(this.toNumber(val)));
    },
    formatComposite(val) {
      if (val === null || val === undefined || val === "") return null;
      const n = Number(val);
      if (!Number.isFinite(n)) return null;
      return Math.round(n);
    },
    buildFreqText(recordCount, targetCount) {
      if (targetCount === null || targetCount === undefined || targetCount === "") {
        return `${recordCount}次`;
      }
      const target = Number(targetCount);
      if (!Number.isFinite(target)) return `${recordCount}次`;
      return `${recordCount}/${Math.round(target)}次`;
    },
    resolveScoreLevel(score) {
      if (score >= 90) return "excellent";
      if (score >= 80) return "good";
      if (score >= 60) return "normal";
      return "poor";
    },
    scoreLevelLabel(level) {
      const map = { 
        excellent: "优秀",
        good: "良好",
        normal: "合格",
        poor: "待提升",
        empty: "暂无巡店",
        unknown: "未评分",
      };
      return map[level] || "暂无巡店";
    },
    resolveCoverageLevel(coverageRate) {
      if (coverageRate >= 100) return "enough";
      if (coverageRate >= 50) return "basic";
      return "low";
    },
    coverageLabel(level) {
      const map = {
        enough: "充足",
        basic: "基本达标",
        low: "偏少",
      };
      return map[level] || "未达标";
    },
  },
};
</script>

<style lang="scss" scoped>
.page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: transparent url("~@/static/images/serve/background.png") center/100%
    100%;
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

.content {
  height: calc(100% - 104rpx - var(--status-bar-height));
  display: flex;
  flex-direction: column;
  padding: 24rpx;
  box-sizing: border-box;
}

.filter-row {
  display: flex;
  gap: 20rpx;
  margin-bottom: 20rpx;
}

.filter-item {
  flex: 1;
  height: 80rpx;
  padding: 0 24rpx;
  background-color: #ffffff;
  border-radius: 12rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-sizing: border-box;
}

.filter-label {
  font-size: 28rpx;
  color: #1e2128;
}

.filter-arrow {
  width: 24rpx;
  height: 16rpx;
}

.tabs {
  display: flex;
  justify-content: flex-end;
  border-radius: 12rpx;
  padding: 8rpx;
  margin-bottom: 20rpx;
  gap: 16rpx;
}

.tab-item {
  min-width: 88rpx;
  height: 56rpx;
  padding: 0 16rpx;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8rpx;
  font-size: 26rpx;
  color: #666666;
  box-sizing: border-box;

  &.active {
    background: #9ab1fb33;
    box-shadow: 0 1px 4px 0 #00000014;
    color: #436fff;
  }
}

.list {
  height: calc(100% - 180rpx);
  overflow-y: auto;
}

.store-card {
  background: #ffffff;
  border-radius: 16rpx;
  padding: 28rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 4rpx 12rpx rgba(30, 33, 40, 0.06);

  &:active {
    background: #f8f9fb;
  }
}

.store-card__top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16rpx;
}

.store-card__main {
  flex: 1;
  min-width: 0;
}

.store-card__name-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
  min-width: 0;
}

.store-card__name {
  min-width: 0;
  font-size: 32rpx;
  font-weight: 600;
  color: #101318;
  line-height: 44rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.store-card__level {
  flex-shrink: 0;
  height: 36rpx;
  padding: 0 12rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
  display: flex;
  align-items: center;

  &--excellent {
    background: rgba(0, 186, 173, 0.12);
    color: #00baad;
  }

  &--good {
    background: rgba(67, 111, 255, 0.12);
    color: #436fff;
  }

  &--normal {
    background: rgba(255, 152, 0, 0.12);
    color: #ff9800;
  }

  &--poor {
    background: rgba(255, 87, 120, 0.12);
    color: #ff5778;
  }

  &--empty,
  &--unknown {
    background: #f2f3f5;
    color: #8a9099;
  }
}

.store-card__region {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #8a9099;
  line-height: 34rpx;
}

.store-card__freq {
  display: inline-flex;
  align-items: center;
  max-width: 100%;
  margin-top: 16rpx;
  padding: 6rpx 16rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
  line-height: 32rpx;

  &--enough {
    background: rgba(0, 186, 173, 0.12);
    color: #00baad;
  }

  &--basic {
    background: rgba(255, 152, 0, 0.14);
    color: #ff9800;
  }

  &--low {
    background: rgba(255, 87, 120, 0.12);
    color: #ff5778;
  }

  &--empty {
    background: #f2f3f5;
    color: #8a9099;
  }
}

.store-card__score {
  width: 120rpx;
  height: 120rpx;
  flex-shrink: 0;
  border-radius: 16rpx;
  background: #436fff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;

  &--empty,
  &--unknown {
    background: #e8ecf2;
  }
}

.store-card__score-value {
  font-size: 30rpx;
  font-weight: 600;
  color: #ffffff;
  line-height: 40rpx;
  white-space: nowrap;
}

.store-card__score--empty .store-card__score-value,
.store-card__score--empty .store-card__score-label,
.store-card__score--unknown .store-card__score-value,
.store-card__score--unknown .store-card__score-label {
  color: #8a9099;
}

.store-card__score-label {
  margin-top: 4rpx;
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.9);
  line-height: 30rpx;
}

.store-card__stats {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 12rpx 28rpx;
  margin-top: 24rpx;
}

.store-card__stat {
  display: flex;
  align-items: baseline;
  font-size: 26rpx;
  color: #747b87;
  line-height: 36rpx;
}

.store-card__stat-num {
  font-size: 28rpx;
  font-weight: 600;

  &--primary {
    color: #436fff;
  }

  &--danger {
    color: #ff5778;
  }

  &--muted {
    color: #747b87;
  }
}

.store-card__stat-unit {
  color: #747b87;
}

.store-card__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  margin-top: 24rpx;
  padding-top: 20rpx;
  border-top: 1rpx solid #eef0f3;
}

.store-card__time {
  flex: 1;
  min-width: 0;
  font-size: 24rpx;
  color: #8a9099;
  line-height: 34rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.store-card__link {
  flex-shrink: 0;
  font-size: 26rpx;
  color: #436fff;
  line-height: 36rpx;
}

.empty {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 100rpx 0;
}

.empty-text {
  font-size: 28rpx;
  color: #9aa0aa;
}

.loading-more,
.no-more {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24rpx 0;
  font-size: 24rpx;
  color: #9aa0aa;
}

::v-deep .u-picker__view__column__item {
  display: flex !important;
  justify-content: center !important;
  align-items: center !important;
  text-align: center;
}
</style>
