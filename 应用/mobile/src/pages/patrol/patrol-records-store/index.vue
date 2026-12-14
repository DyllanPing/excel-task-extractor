<template>
  <view class="page">
    <view class="page-header">
      <view class="header">
        <image
          class="header-back"
          src="/static/images/components/navbar_back.png"
          @click="onBack"
        />
        <text class="header-title">{{ storeName || "门店巡店" }}</text>
      </view>
    </view>

    <view class="content">
    <scroll-view class="list" scroll-y>
      <store-month-card
        :store-name="summaryName"
        :summary-text="summaryText"
        :metrics="summaryMetrics"
        :ready="summaryReady"
        :placeholder="summaryPlaceholder"
      />

      <view class="filter-row">
        <view class="filter-item" @click="onOpenTypePicker">
          <text class="filter-label">{{ typeText }}</text>
          <image src="/static/images/patrol/down.png" class="filter-arrow" />
        </view>
      </view>

      <view
        v-for="session in visibleSessions"
        :key="session._key"
        class="session"
      >
        <view class="session__head" @click="onSessionHead(session)">
          <view class="session__title-row">
            <view class="session__title-main">
              <view class="session__badge">
                <text>第{{ session.ordinal }}次</text>
              </view>
              <text class="session__time">{{ session.timeText }}</text>
              <view
                class="session__type"
                :class="
                  session.isOnsite
                    ? 'session__type--onsite'
                    : 'session__type--remote'
                "
              >
                <text>{{ session.isOnsite ? "现场" : "远程" }}</text>
              </view>
            </view>
            <view class="session__title-side">
              <view class="session__rate">
                <text class="session__rate-num">{{ session.scoreRateText }}</text>
                <text class="session__rate-label">{{ session.rateLabel }}</text>
              </view>
              <u-icon
                v-if="session.isOnsite"
                name="arrow-right"
                color="#c0c4cc"
                size="14"
              />
              <u-icon
                v-else
                :name="session.expanded ? 'arrow-up' : 'arrow-down'"
                color="#8a9099"
                size="12"
              />
            </view>
          </view>
          <view class="session__sub">
            <text>{{ session.inspectorName }}</text>
            <text> · {{ session.scopeText }}</text>
            <text> · 时长 {{ session.durationText }}</text>
            <text v-if="session.problemCount > 0" class="is-danger">
              · 问题 {{ session.problemCount }} 项
            </text>
          </view>
        </view>

        <view
          v-if="session.expanded && !session.isOnsite"
          class="session__cameras"
        >
          <view
            v-for="cam in session.cameras"
            :key="cam._key"
            class="camera"
            @click.stop="onCameraClick(cam)"
          >
            <view class="camera__icon">
              <u-icon name="camera-fill" color="#8a9099" size="18" />
            </view>
            <view class="camera__main">
              <text class="camera__name">{{ cam.equipmentName }}</text>
              <view class="camera__meta">
                <text>{{ cam.timeText }}</text>
                <text v-if="cam.problemCount > 0" class="is-danger">
                  · 问题 {{ cam.problemCount }} 项
                </text>
              </view>
            </view>
            <text class="camera__score">{{ cam.scoreText }}</text>
            <u-icon name="arrow-right" color="#c0c4cc" size="12" />
          </view>
        </view>
      </view>

      <view v-if="!sessions.length && !loading" class="empty">
        <text class="empty-text">暂无巡店记录</text>
      </view>

      <view v-if="sessions.length" class="more-wrap">
        <view
          v-if="hasMoreDisplay"
          class="more-btn"
          :class="{ disabled: loading }"
          @click="onLoadMore"
        >
          <text>{{ moreButtonText }}</text>
        </view>
        <view v-else class="all-done">
          <text>已显示全部{{ totalSessionCount }}次</text>
        </view>
      </view>

      <view v-if="loading" class="loading-more">
        <text>加载中...</text>
      </view>
    </scroll-view>
    </view>

    <u-picker
      :show="pickerVisible"
      :columns="[typeOptions]"
      keyName="label"
      @confirm="onSelectType"
      @cancel="pickerVisible = false"
    />
  </view>
</template>

<script>
import { loading, closeLoading } from "@/plugins/message";
import {
  getInspectionTypes,
  getInspectionRecordPage,
  getStoreMonthlyPage,
} from "@/api/patrol";
import StoreMonthCard from "@/pages/patrol/components/store-month-card/index.vue";
import {
  buildMonthMetrics,
  rangeSummaryText,
} from "@/pages/patrol/components/store-month-card/metrics.js";

const SESSION_PAGE_SIZE = 5;
const DETAIL_PAGE_SIZE = 30;
/** 历史列表 dateRange 仅支持 today/week/month，无 all */
const HISTORY_DATE_RANGES = ["today", "week", "month"];

export default {
  name: "PatrolRecordsStore",
  components: {
    StoreMonthCard,
  },
  data() {
    return {
      storeId: "",
      storeName: "",
      dateRange: "",
      hintRecordCount: 0,
      typeValue: "",
      typeOptions: [{ label: "全部类型", value: "" }],
      pickerVisible: false,
      rawRecords: [],
      sessions: [],
      displayCount: SESSION_PAGE_SIZE,
      detailPage: {
        pageNum: 1,
        pageSize: DETAIL_PAGE_SIZE,
      },
      detailTotal: 0,
      detailFinished: false,
      loading: false,
      expandedMap: {},
      expandInitialized: false,
      summary: null,
      summaryState: "loading",
    };
  },
  computed: {
    typeText() {
      const found = this.typeOptions.find((t) => t.value === this.typeValue);
      return found ? found.label : "全部类型";
    },
    summaryName() {
      return (this.summary && this.summary.storeName) || this.storeName || "—";
    },
    summaryText() {
      const region = this.summary && this.summary.region;
      return rangeSummaryText(region, this.dateRange);
    },
    summaryMetrics() {
      return this.summary ? this.summary.metrics : [];
    },
    summaryReady() {
      return this.summaryState === "ready";
    },
    summaryPlaceholder() {
      if (this.summaryState === "fail") return "汇总加载失败";
      if (this.summaryState === "empty") return "暂无本店汇总";
      return "汇总加载中";
    },
    visibleSessions() {
      const total = this.ordinalTotal();
      return this.sessions.slice(0, this.displayCount).map((item, index) => ({
        ...item,
        expanded: !!this.expandedMap[item._key],
        ordinal: Math.max(1, total - index),
      }));
    },
    totalSessionCount() {
      if (this.detailFinished) {
        return this.sessions.length;
      }
      return Math.max(this.hintRecordCount, this.sessions.length);
    },
    hasMoreDisplay() {
      if (this.displayCount < this.sessions.length) return true;
      if (!this.detailFinished) return true;
      return false;
    },
    moreButtonText() {
      if (this.loading) return "加载中...";
      const remain = Math.max(0, this.totalSessionCount - this.displayCount);
      if (remain > 0) {
        return `展开更多巡店记录（还有${remain}次）`;
      }
      return "展开更多巡店记录";
    },
  },
  onLoad(query) {
    this.storeId = String(query?.storeId || "");
    this.storeName = decodeURIComponent(query?.storeName || "");
    this.dateRange = String(query?.dateRange || "");
    this.hintRecordCount = Number(query?.recordCount) || 0;
    this.fetchInspectionTypes();
    this.bootstrap();
  },
  methods: {
    onBack() {
      this.$tab.navigateBack();
    },
    onOpenTypePicker() {
      this.pickerVisible = true;
    },
    onSelectType(event) {
      const item = event.value && event.value[0];
      if (!item) return;
      this.typeValue = item.value;
      this.pickerVisible = false;
      this.resetAndReload();
    },
    onSessionHead(session) {
      if (!session) return;
      if (session.isOnsite) {
        this.onOnsiteClick(session);
        return;
      }
      this.onToggleSession(session);
    },
    onToggleSession(session) {
      if (!session || !session._key) return;
      this.$set(this.expandedMap, session._key, !this.expandedMap[session._key]);
    },
    onOnsiteClick(session) {
      const id = session && session.primaryRecordId;
      if (!id) return;
      this.$tab.navigateTo(
        `/pages/patrol/patrol-records-detail/index?id=${encodeURIComponent(id)}`
      );
    },
    onCameraClick(cam) {
      if (!cam || !cam.id) return;
      this.$tab.navigateTo(
        `/pages/patrol/patrol-records-detail/index?id=${encodeURIComponent(cam.id)}`
      );
    },
    async onLoadMore() {
      if (this.loading || !this.hasMoreDisplay) return;
      const nextCount = this.displayCount + SESSION_PAGE_SIZE;
      await this.ensureSessions(nextCount);
      this.displayCount = Math.min(nextCount, this.sessions.length);
      if (!this.detailFinished && this.displayCount < nextCount) {
        this.displayCount = this.sessions.length;
      }
    },
    async bootstrap() {
      if (!this.storeId) {
        this.summaryState = "empty";
        return;
      }
      loading("加载中...");
      try {
        await Promise.all([
          this.fetchSummary(),
          this.ensureSessions(SESSION_PAGE_SIZE),
        ]);
      } finally {
        closeLoading();
      }
    },
    async resetAndReload() {
      this.rawRecords = [];
      this.sessions = [];
      this.displayCount = SESSION_PAGE_SIZE;
      this.detailPage.pageNum = 1;
      this.detailTotal = 0;
      this.detailFinished = false;
      this.expandedMap = {};
      this.expandInitialized = false;
      loading("加载中...");
      try {
        await this.ensureSessions(SESSION_PAGE_SIZE);
      } finally {
        closeLoading();
      }
    },
    async fetchSummary() {
      this.summaryState = "loading";
      this.summary = null;
      try {
        const params = {
          pageNum: 1,
          pageSize: 10,
          storeId: this.storeId,
        };
        params.dateRange = this.dateRange || "month";
        const res = await getStoreMonthlyPage(params);
        const records = Array.isArray(res?.data?.records) ? res.data.records : [];
        const row =
          records.find((item) => String(item.storeId) === this.storeId) ||
          records[0];
        if (!row) {
          this.summaryState = "empty";
          return;
        }
        this.summary = {
          storeName: row.storeName || this.storeName || "—",
          region: row.region || "",
          metrics: buildMonthMetrics(row),
        };
        if (row.storeName) this.storeName = row.storeName;
        this.summaryState = "ready";
      } catch (e) {
        this.summary = null;
        this.summaryState = "fail";
      }
    },
    async ensureSessions(needCount) {
      while (this.sessions.length < needCount && !this.detailFinished) {
        const appended = await this.fetchDetailPage();
        if (!appended) break;
      }
    },
    async fetchDetailPage() {
      if (this.loading || this.detailFinished) return false;
      if (!this.storeId) return false;
      this.loading = true;
      try {
        const res = await getInspectionRecordPage(this.buildParams());
        const pageData = res?.data || {};
        const records = Array.isArray(pageData.records)
          ? pageData.records
          : Array.isArray(pageData.list)
            ? pageData.list
            : [];
        this.detailTotal = Number(pageData.total) || 0;
        if (!records.length) {
          this.detailFinished = true;
          this.rebuildSessions();
          return false;
        }
        this.rawRecords = this.rawRecords.concat(records);
        this.rebuildSessions();
        this.detailPage.pageNum += 1;
        if (
          this.rawRecords.length >= this.detailTotal ||
          records.length < this.detailPage.pageSize
        ) {
          this.detailFinished = true;
        }
        return true;
      } catch (e) {
        this.detailFinished = true;
        return false;
      } finally {
        this.loading = false;
      }
    },
    buildParams() {
      const params = {
        pageNum: this.detailPage.pageNum,
        pageSize: this.detailPage.pageSize,
        storeId: this.storeId,
      };
      if (this.typeValue) {
        params.type = this.typeValue;
      }
      if (HISTORY_DATE_RANGES.includes(this.dateRange)) {
        params.dateRange = this.dateRange;
      }
      return params;
    },
    rebuildSessions() {
      this.sessions = this.groupRecordsToSessions(this.rawRecords);
      this.ensureDefaultExpanded();
    },
    ensureDefaultExpanded() {
      if (this.expandInitialized) return;
      const firstRemote = this.sessions.find((item) => !item.isOnsite);
      if (!firstRemote) return;
      this.$set(this.expandedMap, firstRemote._key, true);
      this.expandInitialized = true;
    },
    ordinalTotal() {
      if (this.detailFinished || this.typeValue) return this.sessions.length;
      return Math.max(this.hintRecordCount, this.sessions.length);
    },
    groupRecordsToSessions(records = []) {
      const map = new Map();
      records.forEach((raw, index) => {
        const item = this.normalizeRecord(raw, index);
        const groupKey = item.sessionId ? `sid_${item.sessionId}` : `solo_${item.id}`;
        if (!map.has(groupKey)) {
          map.set(groupKey, {
            _key: groupKey,
            sessionId: item.sessionId,
            type: item.type,
            isOnsite: item.type === "onsite",
            startMs: 0,
            endAt: item.createTime,
            inspectorName: item.inspectorName,
            durationSec: 0,
            scoreSum: 0,
            totalScoreSum: 0,
            problemCount: 0,
            cameras: [],
            primaryRecordId: item.id,
          });
        }
        const session = map.get(groupKey);
        if (item.type) {
          session.type = item.type;
          session.isOnsite = item.type === "onsite";
        }
        const itemStartMs = this.recordStartMs(item);
        if (itemStartMs && (!session.startMs || itemStartMs < session.startMs)) {
          session.startMs = itemStartMs;
        }
        if (
          item.createTime &&
          (!session.endAt || this.compareTime(item.createTime, session.endAt) > 0)
        ) {
          session.endAt = item.createTime;
        }
        if (item.inspectorName) {
          session.inspectorName = item.inspectorName;
        }
        session.durationSec += item.durationSec;
        session.scoreSum += item.score;
        session.totalScoreSum += item.totalScore;
        session.problemCount += item.problemCount;
        if (!session.primaryRecordId) {
          session.primaryRecordId = item.id;
        }
        session.cameras.push(this.buildCamera(item, groupKey, index));
      });

      return Array.from(map.values())
        .map((session) => {
          const scoreRate =
            session.totalScoreSum > 0
              ? (session.scoreSum / session.totalScoreSum) * 100
              : 0;
          const cameras = session.isOnsite
            ? []
            : session.cameras
                .slice()
                .sort((a, b) => a.startMs - b.startMs);
          return {
            ...session,
            inspectorName: session.inspectorName || "—",
            timeText: this.formatMonthDayTimeFromMs(session.startMs),
            durationText: this.formatDuration(session.durationSec),
            scoreRateText: `${this.formatRate(scoreRate)}%`,
            rateLabel: session.isOnsite ? "得分率" : "平均得分率",
            scopeText: session.isOnsite
              ? "门店整体检查"
              : `${cameras.length} 台摄像头`,
            cameraCount: cameras.length,
            cameras,
          };
        })
        .sort((a, b) => this.compareTime(b.endAt, a.endAt));
    },
    buildCamera(item, groupKey, index) {
      const timeRange = this.formatClockRange(item.createTime, item.durationSec);
      const durationText = this.formatDuration(item.durationSec);
      const timeText = [timeRange, durationText].filter(Boolean).join(" · ") || "—";
      return {
        _key: item.id || `${groupKey}_${index}`,
        id: item.id,
        equipmentId: item.equipmentId,
        equipmentName: item.equipmentName || "未关联摄像头",
        scoreText: `${item.score}/${item.totalScore}`,
        problemCount: item.problemCount,
        startMs: this.recordStartMs(item),
        timeText,
      };
    },
    normalizeRecord(item = {}, index = 0) {
      const id = String(item.id || "");
      const sessionId = item.sessionId ? String(item.sessionId) : "";
      const type =
        item.type === "onsite" ? "onsite" : item.type === "remote" ? "remote" : "";
      const hasCounts =
        item.unqualifiedCount != null || item.deductedCount != null;
      const problemCount = hasCounts
        ? this.toNumber(item.unqualifiedCount) + this.toNumber(item.deductedCount)
        : this.toNumber(item.problemCount ?? item.issueCount);
      return {
        id: id || `tmp_${index}`,
        sessionId,
        type: type || "remote",
        createTime: item.createTime || item.submitTime || "",
        inspectorName: item.inspectorName || item.creatorName || item.userName || "",
        durationSec: this.toNumber(item.duration),
        score: this.toNumber(item.score),
        totalScore: this.toNumber(item.totalScore),
        problemCount,
        equipmentId: item.equipmentId != null ? String(item.equipmentId) : "",
        equipmentName: item.equipmentName || "",
      };
    },
    toNumber(val) {
      const n = Number(val);
      return Number.isFinite(n) ? n : 0;
    },
    formatRate(val) {
      const n = Number(val);
      if (!Number.isFinite(n)) return "0";
      return String(Math.round(n));
    },
    formatDuration(seconds) {
      const total = Math.max(0, Math.floor(this.toNumber(seconds)));
      const mins = Math.floor(total / 60);
      const secs = total % 60;
      if (mins > 0 && secs === 0) return `${mins}分`;
      if (mins > 0) return `${mins}分${secs}秒`;
      return `${secs}秒`;
    },
    parseDate(value) {
      if (!value) return null;
      const date = new Date(String(value).trim().replace(/-/g, "/"));
      if (Number.isNaN(date.getTime())) return null;
      return date;
    },
    pad(num) {
      return num < 10 ? `0${num}` : String(num);
    },
    recordStartMs(item) {
      const end = this.parseDate(item && item.createTime);
      if (!end) return 0;
      const seconds = Math.max(0, Math.floor(this.toNumber(item.durationSec)));
      return end.getTime() - seconds * 1000;
    },
    formatMonthDayTimeFromMs(ms) {
      if (!ms) return "—";
      const date = new Date(ms);
      if (Number.isNaN(date.getTime())) return "—";
      return `${this.pad(date.getMonth() + 1)}-${this.pad(date.getDate())} ${this.pad(date.getHours())}:${this.pad(date.getMinutes())}`;
    },
    formatClockRange(endValue, durationSec) {
      const end = this.parseDate(endValue);
      if (!end) return "";
      const endText = `${this.pad(end.getHours())}:${this.pad(end.getMinutes())}`;
      const seconds = Math.floor(this.toNumber(durationSec));
      if (seconds <= 0) return endText;
      const start = new Date(end.getTime() - seconds * 1000);
      return `${this.pad(start.getHours())}:${this.pad(start.getMinutes())} - ${endText}`;
    },
    compareTime(a, b) {
      const ta = this.parseDate(a);
      const tb = this.parseDate(b);
      return (ta ? ta.getTime() : 0) - (tb ? tb.getTime() : 0);
    },
    async fetchInspectionTypes() {
      try {
        const res = await getInspectionTypes();
        const list = Array.isArray(res?.data) ? res.data : [];
        const types = list.map((item) => ({
          label: item.dict_value || item.label || "",
          value: item.dict_code || item.value || "",
        }));
        this.typeOptions = [{ label: "全部类型", value: "" }, ...types];
      } catch (e) {
        // ignore
      }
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
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.content {
  height: calc(100% - 104rpx - var(--status-bar-height));
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
}

.list {
  flex: 1;
  height: 0;
  padding: 8rpx 24rpx 24rpx;
  box-sizing: border-box;
}

.filter-row {
  margin: 20rpx 0;
}

.filter-item {
  height: 72rpx;
  padding: 0 24rpx;
  background-color: #ffffff;
  border-radius: 12rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-sizing: border-box;
}

.filter-label {
  font-size: 26rpx;
  color: #1e2128;
}

.filter-arrow {
  width: 24rpx;
  height: 16rpx;
}

.session {
  background: #ffffff;
  border-radius: 16rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 4rpx 12rpx rgba(30, 33, 40, 0.06);
  overflow: hidden;
}

.session__head {
  padding: 24rpx 24rpx 20rpx;
}

.session__title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12rpx;
}

.session__title-main {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12rpx;
}

.session__badge {
  height: 40rpx;
  padding: 0 14rpx;
  border-radius: 8rpx;
  background: rgba(67, 111, 255, 0.1);
  color: #436fff;
  font-size: 22rpx;
  font-weight: 500;
  display: flex;
  align-items: center;
}

.session__time {
  font-size: 28rpx;
  font-weight: 500;
  color: #101318;
  line-height: 40rpx;
}

.session__type {
  height: 40rpx;
  padding: 0 14rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
  display: flex;
  align-items: center;

  &--remote {
    background: rgba(67, 111, 255, 0.1);
    color: #436fff;
  }

  &--onsite {
    background: rgba(255, 152, 0, 0.12);
    color: #ff9800;
  }
}

.session__title-side {
  display: flex;
  align-items: center;
  gap: 8rpx;
  flex-shrink: 0;
}

.session__rate {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.session__rate-num {
  font-size: 36rpx;
  font-weight: 600;
  color: #101318;
  line-height: 44rpx;
}

.session__rate-label {
  font-size: 20rpx;
  color: #8a9099;
  line-height: 28rpx;
}

.session__sub {
  margin-top: 16rpx;
  font-size: 24rpx;
  color: #747b87;
  line-height: 36rpx;
}

.is-danger {
  color: #ff5778;
}

.session__cameras {
  padding: 0 16rpx 8rpx;
}

.camera {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-bottom: 16rpx;
  padding: 20rpx;
  background: #f5f7f9;
  border-radius: 12rpx;
}

.camera__icon {
  width: 72rpx;
  height: 72rpx;
  border-radius: 12rpx;
  background: #e8edf3;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.camera__main {
  flex: 1;
  min-width: 0;
}

.camera__name {
  display: block;
  font-size: 28rpx;
  font-weight: 500;
  color: #1e2128;
  line-height: 40rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.camera__meta {
  margin-top: 4rpx;
  font-size: 22rpx;
  color: #8a9099;
  line-height: 32rpx;
}

.camera__score {
  flex-shrink: 0;
  font-size: 28rpx;
  font-weight: 600;
  color: #1e2128;
  line-height: 40rpx;
}

.empty {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 80rpx 0;
}

.empty-text {
  font-size: 28rpx;
  color: #9aa0aa;
}

.more-wrap {
  padding: 8rpx 0 32rpx;
}

.more-btn {
  height: 80rpx;
  border-radius: 12rpx;
  background: #ffffff;
  border: 1rpx solid #e0e6f5;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26rpx;
  color: #436fff;

  &.disabled {
    opacity: 0.6;
  }
}

.all-done,
.loading-more {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16rpx 0 32rpx;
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
