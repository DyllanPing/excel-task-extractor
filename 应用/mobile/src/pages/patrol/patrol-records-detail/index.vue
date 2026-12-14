<template>
  <view class="page">
    <view class="page-header">
      <view class="header">
        <image
          class="header-back"
          src="/static/images/components/navbar_back.png"
          @click="onBack"
        />
        <text class="header-title">巡店详情</text>
      </view>
    </view>

    <scroll-view class="content" scroll-y>
      <!-- 本次巡店概要 -->
      <view class="score-card">
        <view class="score-card__top">
          <view class="score-card__tags">
            <view
              class="type-tag"
              :class="detail.type === 'onsite' ? 'type-tag--onsite' : 'type-tag--remote'"
            >
              <text>{{ detail.type === "onsite" ? "现场" : "远程" }}</text>
            </view>
          </view>
          <view class="score-card__rate">
            <text class="score-card__rate-num">{{ detailScoreRateText }}</text>
            <text class="score-card__rate-label">得分率</text>
          </view>
        </view>
        <text v-if="detail.storeName" class="score-card__store">{{ detail.storeName }}</text>
        <text class="score-card__title">{{ detailSourceTitle }}</text>
        <view class="score-card__score-row">
          <text class="score-card__score">{{ detailScoreText }}</text>
          <text class="score-card__total">/{{ detailTotalText }}</text>
        </view>
        <view class="score-card__meta">
          <text>{{ detail.inspectorName || "—" }}</text>
          <text> · 时长 {{ detail.duration || "—" }}</text>
          <text v-if="recordProblemCount > 0" class="is-danger">
            · 问题 {{ recordProblemCount }} 项
          </text>
        </view>
      </view>

      <!-- 维度评分 -->
      <view class="dimension-list">
        <view v-for="item in dimensionList" :key="item.name" class="dimension-item">
          <view class="dimension-content">
            <text class="dimension-name">{{ item.name }}</text>
            <text class="dimension-score">{{ item.score }}/{{ item.total }}</text>
          </view>
          <view class="dimension-bar-wrap">
            <view class="dimension-bar" :style="{ width: item.percent + '%', backgroundColor: item.color }"></view>
          </view>
        </view>
      </view>

      <!-- 巡店总结 -->
      <view class="section-summary">
        <view class="summary-header">
          <view class="summary-header-left">
            <view class="summary-icon"></view>
            <text class="summary-title">巡店总结</text>
            <text class="summary-arrow" @click="onToggleSummary">{{ summaryExpanded ? '▲' : '▼' }}</text>
          </view>
        </view>
        <view v-if="summaryExpanded" class="summary-content">
          <text class="summary-text">{{ detail.summary }}</text>
        </view>
        <view class="summary-tags">
          <view 
            class="summary-tag" 
            v-for="tag in summaryTags" 
            :key="tag"
            :class="{ active: selectedTag === tag }"
            @click="onTagClick(tag)"
          >
            <text>{{ tag }}</text>
          </view>
        </view>
      </view>
      <view v-if="selectedTag === '不合格'" class="section-problem"> 
        <view class="summary-footer">
          <text class="footer-text">共<text class="footer-count">{{ unqualifiedCount }}</text>项未创建工单</text>
          <u-button 
            class="create-all-btn" 
            :disabled="unqualifiedCount === 0"
            @click="onCreateAll"
          >
            一键创建工单
          </u-button>
        </view>
      </view>

      <!-- 问题列表 -->
      <view class="section">
        <view v-for="(item, index) in filteredProblemList" :key="index" class="problem-item">
          <view class="problem-header">
            <text class="problem-title">{{ item.title }}</text>
            <view 
              v-if="item.status !== 'unqualified'"
              class="status-tag" 
              :class="item.status"
            >
              <text>{{ getStatusText(item.status) }}</text>
            </view>
            <view 
              v-if="selectedTag === '不合格' && !item.workOrderNo" 
              class="create-btn" 
              @click="onCreateItem(item)"
            >
              <text>创建工单</text>
            </view>
          </view>
          <text class="problem-desc">{{ item.desc }}</text>
          <view class="problem-images" v-if="item.images && item.images.length">
            <image
              v-for="(img, i) in item.images"
              :key="i"
              class="problem-image"
              :src="img"
              mode="aspectFill"
              @click="onImageClick(item.images, i)"
            />
          </view>
          <view class="problem-tip-row">
            <text class="problem-tip">{{ item.tip }}</text>
            <view 
              v-if="item.workOrderNo" 
              class="work-order-info"
            >
              <text class="work-order-value">{{ item.workOrderNo }}</text>
              <text class="work-order-status">{{ getWorkOrderStatusText(item.workOrderStatus) }}</text>
            </view>
          </view>
        </view>
        <view v-if="filteredProblemList.length === 0" class="empty-list">
          <text>暂无{{ selectedTag }}项</text>
        </view>
      </view>
    </scroll-view>
    <!-- 创建单个工单并回显 -->
    <rectify-order
      ref="rectifyOrder"
      :show.sync="orderCreateShow"
      :store-id="detail.storeId"
      :inspection-record-id="detail.id"
      :problem-item="selectedProblemItem"
      @submit="onOrderSubmit"
      @cancel="onOrderCancel"
    />
  </view>
</template>

<script>
import { loading, closeLoading } from "@/plugins/message";
import { getInspectionRecordDetail } from "@/api/patrol";
import RectifyOrder from "@/pages/patrol/components/rectify-order/index.vue";

const DIMENSION_COLORS = [
  '#13C2C2',
  '#FAAD14',
  '#436FFF',
  '#F5222D',
  '#722ED1',
  '#EB2F96',
];


const CREATE_ROLES = ["admin", "patrolAdmin", "inspector"];

export default {
  name: 'PatrolRecordsDetail',
  components: {
    RectifyOrder,
  },
  data() {
    return {
      detail: {},
      dimensionList: [],
      summaryTags: ['不合格', '合格','不适用'],
      problemList: [],
      summaryExpanded: true,
      selectedTag: '不合格',
      currentRole: "admin",
      orderCreateShow: false,
      selectedProblemItem: {},
    };
  },
  computed: {
    canCreate() {
      return CREATE_ROLES.includes(this.currentRole);
    },
    filteredProblemList() {
      const tag = this.selectedTag;
      return this.problemList.filter((item) => {
        if (tag === '不合格') {
          return item.status === 'unqualified';
        }
        if (tag === '合格') {
          // qualified 和 deducted 都归类为合格
          return item.status === 'qualified' || item.status === 'deducted';
        }
        if (tag === '不适用') {
          return item.status === 'not_applicable';
        }
        return false;
      });
    },
    unqualifiedCount() {
      return this.problemList.filter((item) => item.status === 'unqualified' && !item.workOrderNo).length;
    },
    recordProblemCount() {
      if (this.problemList.length) {
        return this.problemList.filter(
          (item) => item.status === "unqualified" || item.status === "deducted"
        ).length;
      }
      return Number(this.detail.problemCount) || 0;
    },

    detailSourceTitle() {
      if (this.detail.type === "onsite") return "门店整体检查";
      return this.detail.equipmentName || "未关联摄像头";
    },
    detailScoreText() {
      return this.formatScorePart(this.detail.score);
    },
    detailTotalText() {
      return this.formatScorePart(this.detail.totalScore);
    },
    detailScoreRateText() {
      const total = Number(this.detail.totalScore);
      const score = Number(this.detail.score);
      if (!Number.isFinite(total) || total <= 0) return "0%";
      const safeScore = Number.isFinite(score) ? score : 0;
      return `${Math.round((safeScore / total) * 100)}%`;
    },
  },
  onLoad(options) {
    const id = options?.id;
    if (id) {
      this.fetchDetail(id);
    }
  },
  onShow() {
    // 页面被重新展示时刷新详情（从创建工单页面返回就会触发）
    if (this.detail.id) {
      this.refreshDetail();
    }
  },
  methods: {
    onBack() {
      this.$tab.navigateBack();
    },
    getTagClass(tag) {
      if (tag === '不合格') return 'tag-fail';
      if (tag === '合格') return 'tag-pass';
      return 'tag-na';
    },
    getStatusText(status) {
      const statusMap = {
        'unqualified': '不合格',
        'qualified': '合格',
        'deducted': '减分', // 扣款合格，前端统一展示为合格
        'not_applicable': '不适用',
      };
      return statusMap[status] || '未知';
    },
    getWorkOrderStatusText(status) {
      const statusMap =  {
        "pending_assign": "待指派",
        "assigned": "待处理",
        "pending": "待处理",
        "processing": "处理中",
        "audit": "待验收",
        "closed": "已关闭",
        "rejected": "已退回",
      };
      return statusMap[status] || '';
    },
    onToggleSummary() {
      this.summaryExpanded = !this.summaryExpanded;
    },
    onTagClick(tag) {
      this.selectedTag = tag;
    },
    async fetchDetail(id) {
      loading("加载中...");
      try {
        const res = await getInspectionRecordDetail({ id });
        const data = res?.data;
        if (data) {
          const hasCounts =
            data.unqualifiedCount != null || data.deductedCount != null;
          this.detail = {
            id: data.id,
            storeId: data.storeId || '',
            score: data.score ?? 0,
            totalScore: data.totalScore ?? 0,
            type: data.type || 'remote',
            inspectorName: data.inspectorName || '',
            equipmentName: data.equipmentName || '',
            duration: this.formatDuration(data.duration || 0),
            summary: data.summary || '',
            storeName: data.storeName || '',
            storeFullAddress: data.storeFullAddress || '',
            qualifiedCount: data.qualifiedCount || 0,
            unqualifiedCount: data.unqualifiedCount || 0,
            notApplicableCount: data.notApplicableCount || 0,
            problemCount: hasCounts
              ? this.toNumber(data.unqualifiedCount) + this.toNumber(data.deductedCount)
              : this.toNumber(data.problemCount),
            status: data.status || '',
          };
          this.dimensionList = this.buildDimensionList(data.categoryScores || []);
          this.problemList = this.workOrderStatus(data.items || []);
        }
      } catch (e) {
        console.error("获取巡店记录详情失败:", e);
      } finally {
        closeLoading();
      }
    },
    // 对外刷新方法
    refreshDetail() {
      if (!this.detail.id) return;
      this.fetchDetail(this.detail.id);
    },
    toNumber(val) {
      const n = Number(val);
      return Number.isFinite(n) ? n : 0;
    },
    formatScorePart(val) {
      const n = Number(val);
      if (!Number.isFinite(n)) return "0";
      return String(Math.round(n));
    },
    formatRecordTime(value) {
      if (!value) return "—";
      const date = new Date(String(value).trim().replace(/-/g, "/"));
      if (Number.isNaN(date.getTime())) return String(value);
      const pad = (num) => (num < 10 ? `0${num}` : String(num));
      return `${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
    },
    formatDuration(seconds) {
      const total = Math.max(0, Math.floor(Number(seconds) || 0));
      const mins = Math.floor(total / 60);
      const secs = total % 60;
      if (mins > 0 && secs === 0) return `${mins}分`;
      if (mins > 0) return `${mins}分${secs}秒`;
      return `${secs}秒`;
    },
    buildDimensionList(categoryScores) {
      return categoryScores.map((item, index) => {
        const total = item.totalScore || 0;
        const score = item.score || 0;
        const percent = total > 0 ? Math.round((score / total) * 100) : 0;
        return {
          name: item.categoryName || `维度${index + 1}`,
          score,
          total,
          percent,
          color: DIMENSION_COLORS[index % DIMENSION_COLORS.length],
        };
      });
    },
    workOrderStatus(items) {
      return items.map((item) => ({
        itemId: item.id || item.itemId || '',
        title: item.itemName || '',
        desc: item.itemStandard || '',
        images: item.photoUrls || [],
        tip: item.remark || '',
        status: item.status || '',
        workOrderNo: item.workOrderNo || '',
        workOrderStatus: item.workOrderStatus || '',
        category: item.category || '',
        categoryName: item.categoryName || '',
        severity: item.severity || '',
        severityLabel: item.severityLabel || '',
        deadline: item.deadline || '',
        deadlineLabel: item.deadlineLabel || '',
        requirement: item.requirement || '',
      }));
    },
    onCreateAll() {
      const unqualifiedItems = this.problemList.filter((item) => item.status === 'unqualified' && !item.workOrderNo);
      if (unqualifiedItems.length === 0) {
        uni.showToast({ title: '暂无不合格项', icon: 'none' });
        return;
      }
      const payload = {
        items: unqualifiedItems,
        storeId: this.detail.storeId,
        inspectionRecordId: this.detail.id,
      };
      const payloadStr = encodeURIComponent(JSON.stringify(payload));
      uni.navigateTo({
        url: `/pages/patrol/create-all-work-order/index?payload=${payloadStr}`,
      });
    },
    onCreateItem(item) {
      this.selectedProblemItem = item;
      this.orderCreateShow = true;
    },
    onOrderSubmit(data) {
      this.orderCreateShow = false;
      uni.showToast({ title: "工单创建成功", icon: "success" });
      this.fetchDetail(this.detail.id);
    },
    onOrderCancel() {
      this.orderCreateShow = false;
    },
    onImageClick(images, current) {
      uni.previewImage({
        urls: images,
        current: current,
        fail: (err) => {
          console.error('图片预览失败:', err);
        }
      });
    },
  },
};
</script>

<style lang="scss" scoped>
.page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: transparent url("~@/static/images/serve/background.png") center/100% 100%;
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
  flex: 1;
  height: 0;
  padding: 24rpx;
  box-sizing: border-box;
}

.score-card {
  background: #ffffff;
  border-radius: 16rpx;
  padding: 28rpx 24rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 4rpx 12rpx rgba(30, 33, 40, 0.06);
}

.score-card__top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16rpx;
}

.score-card__tags {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12rpx;
  min-width: 0;
}

.type-tag {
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

.score-card__time {
  font-size: 28rpx;
  font-weight: 500;
  color: #101318;
  line-height: 40rpx;
}

.score-card__rate {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  flex-shrink: 0;
}

.score-card__rate-num {
  font-size: 36rpx;
  font-weight: 600;
  color: #101318;
  line-height: 44rpx;
}

.score-card__rate-label {
  font-size: 20rpx;
  color: #8a9099;
  line-height: 28rpx;
}

.score-card__store {
  display: block;
  margin-top: 20rpx;
  font-size: 24rpx;
  color: #8a9099;
  line-height: 34rpx;
}

.score-card__title {
  display: block;
  margin-top: 8rpx;
  font-size: 32rpx;
  font-weight: 600;
  color: #101318;
  line-height: 44rpx;
}

.score-card__score-row {
  display: flex;
  align-items: baseline;
  margin-top: 12rpx;
}

.score-card__score {
  font-size: 56rpx;
  font-weight: 600;
  color: #436fff;
  line-height: 68rpx;
}

.score-card__total {
  margin-left: 4rpx;
  font-size: 28rpx;
  color: #747b87;
}

.score-card__meta {
  margin-top: 12rpx;
  font-size: 24rpx;
  color: #747b87;
  line-height: 36rpx;
}

.is-danger {
  color: #ff5778;
}
.section-summary {
  border-radius: 16rpx;
  margin-bottom: 20rpx;
}
.section-problem {
  background: #FFFFFF;
  border-radius: 16rpx;
  padding: 10rpx 16rpx;
}
.section-title {
  font-size: 30rpx;
  font-weight: 600;
  color: #1e2128;
  margin-bottom: 24rpx;
}
.section {
  margin-top: 20rpx;
}

.dimension-list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
  margin-bottom: 20rpx;
}

.dimension-item {
  height: 138rpx;
  border-radius: 16rpx;
  padding: 20rpx 24rpx;
  background: #FFFFFF;
  display: flex;
  flex-direction: column;
  justify-content: space-around;
}

.dimension-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.dimension-name {
  font-size: 28rpx;
  color: #333333;
  font-weight: 500;
}

.dimension-score {
  font-size: 28rpx;
  color: #ff4d4f;
  font-weight: 500;
}

.dimension-bar-wrap {
  width: 100%;
  height: 12rpx;
  background-color: #e8e8e8;
  border-radius: 6rpx;
  overflow: hidden;
}

.dimension-bar {
  height: 100%;
  border-radius: 6rpx;
  transition: width 0.3s;
}

.summary-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}

.summary-header-left {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.summary-icon {
  width: 4rpx;
  height: 28rpx;
  background: #0052D9;
}

.summary-title {
  font-size: 32rpx;
  font-weight: 600;
  color: #1e2128;
}

.summary-arrow {
  font-size: 20rpx;
  color: #000000;
  margin-left: 8rpx;
  transition: transform 0.2s;
  display: inline-block;
}

.summary-content {
  margin-bottom: 20rpx;
  padding: 0 8rpx;
}

.summary-text {
  font-size: 26rpx;
  color: #4C505C;
  line-height: 1.8;
  white-space: pre-wrap;
}

.summary-tags {
  display: flex;
  gap: 24rpx;
  margin-bottom: 24rpx;
  padding: 0 8rpx;
}

.summary-tag {
  padding: 10rpx 28rpx;
  border-radius: 16rpx;
  font-size: 26rpx;
  background-color: #F5F5F5;
  color: #4C505C;
  transition: all 0.2s;

  &.active {
    background: #436fff1a;
    color: #436FFF;
  }
}

.footer-left,
.footer-right {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.footer-text {
  font-size: 28rpx;
  color: #8a94a6;
}

.footer-count {
  color: #ff4d4f;
  font-weight: 500;
}
.summary-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.create-all-btn {
  padding: 10rpx 32rpx;
  background-color: #436FFF;
  border-radius: 16rpx;
  font-size: 26rpx;
  color: #ffffff;
  width: 226rpx;
  height: 64rpx;
  line-height: 50rpx;
  text-align: center;
  transition: all 0.2s;
  margin-right: 0;
  &.disabled {
    background-color: #cccccc;
    color: #999999;
    pointer-events: none;
  }
}

.problem-item {
  padding: 20rpx;
  border-bottom: 1rpx solid #f0f0f0;
  background: #FFFFFF;
  margin-bottom: 20rpx;
  &:last-child {
    border-bottom: none;
  }
}

.problem-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.problem-title {
  font-family: PingFangSC-Medium;
  font-weight: 500;
  font-size: 32rpx;
  color: #333131;
  letter-spacing: 0;
}

.status-tag {
  padding: 6rpx 16rpx;
  border-radius: 8rpx;
  font-size: 22rpx;

  &.unqualified {
    background: #fff2f0;
    color: #ff4d4f;
  }

  &.qualified {
    background: #f6ffed;
    color: #52c41a;
  }
  &.deducted {
    background: #9ab1fb33;
    color: #436FFF;
  }
  &.not_applicable {
    background: #f5f5f5;
    color: #8c8c8c;
  }
}

.create-btn {
  padding: 6rpx 16rpx;
  background: #9ab1fb33;
  border-radius: 8rpx;
  height: 56rpx;
  color: #436fff;
  line-height: 48rpx;
  font-family: PingFangSC-Regular;
  font-weight: 400;
  font-size: 24rpx;
  color: #436FFF;
}

.problem-desc {
  font-family: PingFangSC-Regular;
  font-weight: 400;
  font-size: 28rpx;
  color: #4C505C;
}

.problem-images {
  display: flex;
  gap: 12rpx;
  margin-bottom: 12rpx;
}

.problem-image {
  width: 160rpx;
  height: 120rpx;
  border-radius: 8rpx;
}

.problem-tip-row {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.problem-tip {
  font-family: PingFangSC-Regular;
  font-weight: 400;
  font-size: 28rpx;
  color: #4C505C;
  line-height: 40rpx;
}

.work-order-info {
  align-self: flex-end;
  display: flex;
  align-items: center;
  gap: 8rpx;
  padding: 8rpx 16rpx;
  background: #fff2f0;
  border-radius: 8rpx;
  height: 52rpx;
}

.work-order-value {
  font-size: 24rpx;
  color: #ff4d4f;
  font-weight: 500;
}

.work-order-status {
  font-size: 22rpx;
  color: #ff4d4f;
  padding: 4rpx 12rpx;
  border-radius: 6rpx;
}

.empty-list {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40rpx 0;
  font-size: 28rpx;
  color: #9aa0aa;
  background: #ffffff;
  border-radius: 16rpx;
}
</style>
