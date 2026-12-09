<template>
  <view class="page">
    <!-- 顶部固定：导航 + 状态筛选 -->
    <view class="page-header">
      <view class="header">
        <image
          class="header-back"
          src="/static/images/components/navbar_back.png"
          @click="onBack"
        />
        <text class="header-title">工单管理</text>
        <view v-if="canCreate" class="header-create" @click="onCreate">
          <text>创建工单</text>
        </view>
      </view>

      <scroll-view class="tabs" scroll-x :show-scrollbar="false">
        <view class="tabs-inner">
          <view
            v-for="tab in tabs"
            :key="tab.value"
            class="tab-item"
            :class="{ active: activeTab === tab.value }"
            @click="onTabChange(tab.value)"
          >
            <text>{{ tab.label }}</text>
          </view>
        </view>
      </scroll-view>

      <view v-if="pendingBannerVisible" class="pending-banner">
        <text class="pending-banner__text">{{ pendingBannerText }}</text>
        <view class="pending-banner__close" @click="onClosePendingBanner">
          <u-icon name="close" color="#c47d12" :size="14" />
        </view>
      </view>
    </view>

    <!-- 待办列表 -->
    <scroll-view
      class="list"
      scroll-y
      @scrolltolower="onScrollToLower"
    >
      <view
        v-for="item in list"
        :key="item.id"
        class="card"
        @click="onOpenDetail(item)"
      >
        <view class="card-header">
          <text class="card-id">{{ item.code }}</text>
          <view class="status-tag" :class="item.status">
            <text>{{ statusLabelMap[item.status] || item.status }}</text>
          </view>
        </view>

        <view class="card-body">
          <text class="card-title">{{ item.title }}</text>
          <text class="card-desc">{{ item.description }}</text>
        </view>

        <view class="card-divider"></view>

        <view class="card-footer">
          <view class="footer-left">
            <text class="footer-time">{{ item.createTime }}</text>
            <view v-if="item.overdue" class="overdue-tag">
              <text>已超时</text>
            </view>
            <text v-else-if="item.remainText" class="remain-text">{{ item.remainText }}</text>
          </view>
          <view
            v-if="canOperate(item)"
            class="action-btn"
            :class="item.status"
            @click.stop="onOpenDetail(item)"
          >
            <text>{{ actionLabelMap[item.status] }}</text>
          </view>
        </view>
      </view>

      <view v-if="!list.length" class="empty" @click="onEmptyClick">
        <text class="empty-text">{{ emptyText }}</text>
      </view>
      <view v-else-if="listLoading && page.pageNum > 1" class="list-footer">
        <text class="list-footer-text">加载中...</text>
      </view>
      <view v-else-if="finished && list.length" class="list-footer">
        <text class="list-footer-text">没有更多了</text>
      </view>
    </scroll-view>

    <order-create
      ref="orderCreate"
      :show.sync="orderCreateShow"
      :store-options="storeOptions"
      @submit="onOrderSubmit"
      @cancel="onOrderCancel"
    />
  </view>
</template>

<script>
import OrderCreate from "@/pages/patrol/patrol-todo/components/order-create/index.vue";
import {
  getWorkOrderPage,
  getWorkOrderPendingCount,
  getRemoteStores,
  saveWorkOrder,
  uploadInspectionFile,
} from "@/api/patrol";
import { toast, loading, closeLoading } from "@/plugins/message";

const STATUS_LABEL_MAP = {
  pending_assign: "待指派",
  assigned: "待处理",
  pending: "待处理",
  processing: "处理中",
  audit: "待验收",
  closed: "已关闭",
  rejected: "已退回",
};

/** 列表操作按钮文案 */
const ACTION_LABEL_MAP = {
  pending_assign: "指派",
  pending: "开始处理",
  processing: "提交整改",
  rejected: "重新处理",
  audit: "待验收",
};

/** UI tab -> 后端 status；后端 assigned 对应 UI pending */
const TAB_TO_API_STATUS = {
  pending: "assigned",
};

/** 公共 tab：全部 / 已关闭 / 已退回 */
const COMMON_TABS = [
  { label: "全部", value: "all" },
  { label: "已关闭", value: "closed" },
  { label: "已退回", value: "rejected" },
];

/**
 * 三种角色：
 * admin → 巡店管理员
 * inspector → 巡检员
 * store_manager → 门店员工
 */
/** 各角色专属 tab（插入在「全部」之后） */
const ROLE_EXTRA_TABS = {
  admin: [
    { label: "待指派", value: "pending_assign" },
    { label: "待验收", value: "audit" },
    { label: "待处理", value: "pending" },
    { label: "处理中", value: "processing" },
  ],
  inspector: [
    { label: "待指派", value: "pending_assign" },
    { label: "待验收", value: "audit" },
  ],
  store_manager: [
    { label: "待处理", value: "pending" },
    { label: "处理中", value: "processing" },
  ],
};

/** 可创建工单的角色 */
const CREATE_ROLES = ["admin", "inspector"];

/** 各角色可操作的工单状态（与角色 tab 对齐；门店员工含已退回） */
const ROLE_OPERABLE_STATUS = {
  admin: ["pending_assign", "audit","pending", "processing", "rejected"],
  inspector: ["pending_assign", "audit"],
  store_manager: ["pending", "processing", "rejected"],
};

/** 有效角色 */
const VALID_ROLES = ["admin", "inspector", "store_manager"];

const PATROL_IDENTITY_KEY = "patrolIdentity";

/** 列表横幅自动关闭时长 */
const PENDING_BANNER_DURATION = 3000;

function buildTabsByRole(role) {
  const extras = ROLE_EXTRA_TABS[role] || [];
  return [COMMON_TABS[0], ...extras, ...COMMON_TABS.slice(1)];
}

function getOperableStatuses(role) {
  return ROLE_OPERABLE_STATUS[role] || [];
}

/** 只接受非负整数，避免把错误对象当成数量 */
function parsePendingCount(data) {
  if (typeof data === "number") {
    if (!Number.isFinite(data) || !Number.isInteger(data) || data < 0) return null;
    return data;
  }
  if (typeof data === "string" && /^\d+$/.test(data.trim())) {
    return Number(data.trim());
  }
  return null;
}

function readPatrolIdentityToken() {
  try {
    const identity = uni.getStorageSync(PATROL_IDENTITY_KEY) || null;
    if (!identity) return "";
    return [
      identity.id || "",
      identity.inspectionRole || "",
      identity.userId || "",
      identity.enterpriseId || "",
      identity.storeId || "",
    ].join(":");
  } catch (e) {
    return "";
  }
}

function formatRemainText(deadline) {
  if (!deadline) return "";
  const end = new Date(String(deadline).replace(/-/g, "/")).getTime();
  if (Number.isNaN(end)) return "";
  const diff = end - Date.now();
  if (diff <= 0) return "";
  const hours = Math.floor(diff / 3600000);
  const minutes = Math.floor((diff % 3600000) / 60000);
  return `剩余${hours}小时${minutes}分`;
}

export default {
  name: "PatrolTodo",
  components: {
    OrderCreate,
  },
  data() {
    return {
      currentRole: "admin",
      activeTab: "all",
      statusLabelMap: STATUS_LABEL_MAP,
      actionLabelMap: ACTION_LABEL_MAP,
      orderCreateShow: false,
      orderSubmitting: false,
      storeOptions: [],
      list: [],
      page: {
        pageNum: 1,
        pageSize: 10,
      },
      total: 0,
      listLoading: false,
      // idle | loading | success | fail
      status: "idle",
      pendingBannerVisible: false,
      pendingBannerText: "",
    };
  },
  computed: {
    canCreate() {
      return CREATE_ROLES.includes(this.currentRole);
    },
    tabs() {
      return buildTabsByRole(this.currentRole);
    },
    finished() {
      return this.list.length >= this.total && this.total > 0;
    },
    emptyText() {
      if (this.status === "loading") return "正在加载...";
      if (this.status === "fail") return "加载失败，点击重试";
      return "暂无待办单";
    },
  },
  onLoad(query) {
    this._ready = false;
    this._pageAlive = true;
    this._bannerReqSeq = 0;
    this._bannerTimer = null;
    this.applyInspectionRole(query?.inspectionRole);
    this.fetchPendingBanner();
    this.fetchList(true);
  },
  onShow() {
    if (!this._ready) {
      this._ready = true;
      return;
    }
    this.fetchPendingBanner();
    this.fetchList(true);
  },
  onHide() {
    this.invalidatePendingBanner();
  },
  onUnload() {
    this._pageAlive = false;
    this.invalidatePendingBanner();
  },
  methods: {
    applyInspectionRole(inspectionRole) {
      if (!inspectionRole || !VALID_ROLES.includes(inspectionRole)) return;
      this.currentRole = inspectionRole;
      const values = buildTabsByRole(inspectionRole).map((t) => t.value);
      if (!values.includes(this.activeTab)) {
        this.activeTab = "all";
      }
    },
    onBack() {
      this.$tab.navigateBack();
    },
    clearPendingBannerTimer() {
      if (this._bannerTimer) {
        clearTimeout(this._bannerTimer);
        this._bannerTimer = null;
      }
    },
    invalidatePendingBanner() {
      this._bannerReqSeq = (this._bannerReqSeq || 0) + 1;
      this.clearPendingBannerTimer();
      this.pendingBannerVisible = false;
    },
    onClosePendingBanner() {
      this.clearPendingBannerTimer();
      this.pendingBannerVisible = false;
    },
    /**
     * 每次进入列表查一次待办数量。
     * 翻页和切换筛选不调用；离开页面或身份变化后丢弃迟到响应。
     */
    async fetchPendingBanner() {
      if (!this._pageAlive) return;
      const seq = (this._bannerReqSeq || 0) + 1;
      this._bannerReqSeq = seq;
      const identityToken = readPatrolIdentityToken();
      this.clearPendingBannerTimer();
      this.pendingBannerVisible = false;
      this.pendingBannerText = "";
      try {
        const res = await getWorkOrderPendingCount();
        if (!this._pageAlive || seq !== this._bannerReqSeq) return;
        if (identityToken !== readPatrolIdentityToken()) return;
        const count = parsePendingCount(res?.data);
        if (count == null || count <= 0) return;
        this.pendingBannerText = `你有${count}条待流转工单，请及时处理`;
        this.pendingBannerVisible = true;
        this._bannerTimer = setTimeout(() => {
          if (!this._pageAlive || seq !== this._bannerReqSeq) return;
          this.pendingBannerVisible = false;
          this._bannerTimer = null;
        }, PENDING_BANNER_DURATION);
      } catch (e) {
        if (!this._pageAlive || seq !== this._bannerReqSeq) return;
        this.pendingBannerVisible = false;
        this.pendingBannerText = "";
      }
    },
    onTabChange(value) {
      if (this.activeTab === value) return;
      this.activeTab = value;
      this.fetchList(true);
    },
    onCreate() {
      this.ensureStoreOptions();
      this.orderCreateShow = true;
    },
    onOrderCancel() {
      if (this.orderSubmitting) return;
      this.orderCreateShow = false;
    },
    async ensureStoreOptions() {
      if (this.storeOptions.length) return;
      try {
        const res = await getRemoteStores();
        const list = Array.isArray(res?.data)
          ? res.data
          : Array.isArray(res?.data?.list)
            ? res.data.list
            : [];
        this.storeOptions = list.map((item) => ({
          label: item.name || item.storeName || "",
          value: item.id || item.storeId,
        })).filter((item) => item.value && item.label);
      } catch (e) {
        // 门店列表失败时保持空，提交前由弹窗提示
      }
    },
    isRemoteUrl(url) {
      return /^https?:\/\//i.test(String(url || ""));
    },
    extractUploadUrl(res) {
      if (!res) return "";
      if (typeof res.data === "string") return res.data;
      if (res.data && typeof res.data === "object") {
        return res.data.url || res.data.fileUrl || res.data.path || "";
      }
      return "";
    },
    async resolvePhotoUrls(images = []) {
      const list = Array.isArray(images) ? images : [];
      const urls = [];
      for (let i = 0; i < list.length; i += 1) {
        const img = list[i];
        if (!img) continue;
        if (this.isRemoteUrl(img)) {
          urls.push(img);
          continue;
        }
        const res = await uploadInspectionFile(img);
        const url = this.extractUploadUrl(res);
        if (!url) {
          throw new Error("empty_upload_url");
        }
        urls.push(url);
      }
      return urls;
    },
    async onOrderSubmit(form = {}) {
      if (this.orderSubmitting) return;
      this.orderSubmitting = true;
      if (this.$refs.orderCreate) {
        this.$refs.orderCreate.setSubmitting(true);
      }
      loading("提交中...");
      try {
        const photoUrls = await this.resolvePhotoUrls(form.images);
        const payload = {
          storeId: form.storeId,
          category: form.category,
          severity: form.severity,
          description: form.description,
          requirement: form.requirement || "",
          deadline: form.deadline,
          photoUrls,
        };
        if (form.assigneeId) {
          payload.assigneeId = form.assigneeId;
        }
        if (form.inspectionRecordId) {
          payload.inspectionRecordId = form.inspectionRecordId;
        }
        if (form.inspectionRecordItemId) {
          payload.inspectionRecordItemId = form.inspectionRecordItemId;
        }
        await saveWorkOrder(payload);
        toast("提交成功");
        this.orderCreateShow = false;
        if (this.$refs.orderCreate) {
          this.$refs.orderCreate.reset();
        }
        this.fetchList(true);
      } catch (e) {
        // code 500/401 已由 request 处理；上传失败补提示
        if (e && e.message === "empty_upload_url") {
          toast("图片上传失败，请重试");
        }
      } finally {
        this.orderSubmitting = false;
        if (this.$refs.orderCreate) {
          this.$refs.orderCreate.setSubmitting(false);
        }
        closeLoading();
      }
    },
    /** 当前角色是否可操作该工单状态 */
    canOperate(item) {
      if (!item || !item.status) return false;
      if (!ACTION_LABEL_MAP[item.status]) return false;
      return getOperableStatuses(this.currentRole).includes(item.status);
    },
    onOpenDetail(item) {
      if (!item || !item.id) return;
      const status = item.status || "";
      const role = this.currentRole || "";
      this.$tab.navigateTo(
        `/pages/patrol/patrol-todo-detail/index?id=${item.id}&status=${status}&role=${role}`
      );
    },
    onEmptyClick() {
      if (this.status === "fail") {
        this.fetchList(true);
      }
    },
    onScrollToLower() {
      if (this.listLoading || this.finished) return;
      this.page.pageNum += 1;
      this.fetchList(false);
    },
    buildListParams() {
      const params = {
        pageNum: this.page.pageNum,
        pageSize: this.page.pageSize,
      };
      if (this.activeTab && this.activeTab !== "all") {
        params.status = TAB_TO_API_STATUS[this.activeTab] || this.activeTab;
      }
      return params;
    },
    normalizeItem(item = {}) {
      const apiStatus = item.status || "";
      const status = apiStatus === "assigned" ? "pending" : apiStatus;
      const deadline = item.deadline || "";
      const isOvertime =
        item.isOvertime === 1 ||
        item.isOvertime === true ||
        item.overdue === true;
      return {
        id: item.id,
        code: item.orderNo || item.code || "",
        title: item.storeName || item.title || "",
        description: item.description || "",
        createTime: item.createTime || "",
        deadline,
        remainText: isOvertime ? "" : formatRemainText(deadline),
        overdue: !!isOvertime,
        status,
        raw: item,
      };
    },
    async fetchList(reset = false) {
      if (this.listLoading) return;
      if (reset) {
        this.page.pageNum = 1;
        this.list = [];
        this.total = 0;
        this.status = "loading";
        loading("加载中...");
      }
      this.listLoading = true;
      const params = this.buildListParams();
      try {
        const res = await getWorkOrderPage(params);
        const records = Array.isArray(res?.data?.records)
          ? res.data.records
          : Array.isArray(res?.data?.list)
            ? res.data.list
            : Array.isArray(res?.data)
              ? res.data
              : [];
        const total = Number(res?.data?.total);
        const mapped = records.map((item) => this.normalizeItem(item));
        this.list = reset ? mapped : [...this.list, ...mapped];
        this.total =
          Number.isFinite(total) && total >= 0 ? total : this.list.length;
        this.status = "success";
      } catch (e) {
        if (!reset && this.page.pageNum > 1) {
          this.page.pageNum -= 1;
        }
        if (reset) {
          this.list = [];
          this.total = 0;
        }
        this.status = "fail";
      } finally {
        this.listLoading = false;
        if (reset) closeLoading();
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

.header-create {
  position: absolute;
  right: 32rpx;
  top: calc(26rpx + var(--status-bar-height));
  height: 44rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28rpx;
  color: #436fff;
  line-height: 1;
}

.pending-banner {
  display: flex;
  align-items: center;
  margin: 8rpx 24rpx 12rpx;
  padding: 8rpx 8rpx 8rpx 24rpx;
  background: #fff7e8;
  border-radius: 12rpx;
  box-sizing: border-box;
  animation: pending-banner-in 0.25s ease;
}

.pending-banner__text {
  flex: 1;
  min-width: 0;
  font-size: 26rpx;
  color: #c47d12;
  line-height: 1.5;
}

.pending-banner__close {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 72rpx;
  height: 72rpx;
}

@keyframes pending-banner-in {
  from {
    opacity: 0;
    transform: translateY(-16rpx);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.tabs {
  width: 100%;
  white-space: nowrap;
  padding: 16rpx 0 8rpx;
}

.tabs-inner {
  display: inline-flex;
  align-items: center;
  padding: 0 24rpx;
}

.tab-item {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 56rpx;
  padding: 0 28rpx;
  margin-right: 16rpx;
  border-radius: 12rpx;
  background-color: #ffffff;
  font-size: 26rpx;
  color: #333333;
  line-height: 1;

  &.active {
    background-color: #e8efff;
    color: #436fff;
    font-weight: 600;
  }
}

.list {
  flex: 1;
  height: 0;
  padding: 16rpx 24rpx 32rpx;
  box-sizing: border-box;
}

.card {
  margin-bottom: 20rpx;
  padding: 28rpx 28rpx 24rpx;
  background-color: #ffffff;
  border-radius: 16rpx;
  box-shadow: 0 4rpx 16rpx rgba(30, 33, 40, 0.04);
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-id {
  font-size: 24rpx;
  color: #999999;
  line-height: 1.2;
}

.status-tag {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 40rpx;
  padding: 0 16rpx;
  border-radius: 8rpx;
  border: 1rpx solid currentColor;
  font-size: 22rpx;
  line-height: 1;
  box-sizing: border-box;

  &.pending_assign {
    color: #8a94a6;
  }

  &.assigned,
  &.pending {
    color: #436fff;
  }

  &.processing {
    color: #00baad;
  }

  &.audit {
    color: #ff9800;
  }

  &.closed {
    color: #8a94a6;
  }

  &.rejected {
    color: #ff5778;
  }
}

.card-body {
  margin-top: 20rpx;
}

.card-title {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
  color: #1e2128;
  line-height: 1.3;
}

.card-desc {
  display: block;
  margin-top: 12rpx;
  font-size: 26rpx;
  color: #8a94a6;
  line-height: 1.5;
}

.card-divider {
  margin: 24rpx 0 20rpx;
  height: 1rpx;
  background-color: #eef0f3;
}

.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 56rpx;
}

.footer-left {
  display: flex;
  align-items: center;
  flex: 1;
  min-width: 0;
  margin-right: 16rpx;
}

.footer-time,
.remain-text {
  font-size: 24rpx;
  color: #8a94a6;
  line-height: 1.2;
}

.remain-text {
  margin-left: 16rpx;
}

.overdue-tag {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 36rpx;
  margin-left: 16rpx;
  padding: 0 12rpx;
  border-radius: 6rpx;
  background-color: #ff4d4f;
  font-size: 22rpx;
  color: #ffffff;
  line-height: 1;
}

.action-btn {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 56rpx;
  padding: 0 28rpx;
  border-radius: 12rpx;
  background-color: #436fff;
  font-size: 26rpx;
  color: #ffffff;
  line-height: 1;

  &.pending_assign {
    background-color: #8a94a6;
  }

  &.rejected {
    background-color: #ff5778;
  }

  &.pending {
    background-color: #436fff;
  }

  &.processing {
    background-color: #00baad;
  }

  &.audit {
    background-color: #ff9800;
  }
}

.empty {
  padding-top: 200rpx;
  display: flex;
  justify-content: center;
}

.empty-text {
  font-size: 28rpx;
  color: #a6b0ba;
}

.list-footer {
  padding: 16rpx 0 8rpx;
  display: flex;
  justify-content: center;
}

.list-footer-text {
  font-size: 24rpx;
  color: #a6b0ba;
}
</style>
