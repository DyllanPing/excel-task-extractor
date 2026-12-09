<template>
  <view class="page">
    <view class="page-header">
      <view class="header">
        <image
          class="header-back"
          src="/static/images/components/navbar_back.png"
          @click="onBack"
        />
        <text class="header-title">工单详情</text>
      </view>
    </view>

    <view v-if="bannerMessage" class="order-banner">
      <view class="order-banner__mark" />
      <text class="order-banner__text">{{ bannerMessage }}</text>
    </view>

    <scroll-view class="content" :class="{ 'content--with-footer': showFooter }" scroll-y>
      <!-- 基本信息 -->
      <view class="card">
        <view class="card-header">
          <view class="section-header">
            <view class="title-bar" />
            <text class="section-title">基本信息</text>
          </view>
          <view class="status-tag" :class="orderStatus">
            <text>{{ statusLabel }}</text>
          </view>
        </view>

        <view class="info-list">
          <view class="info-row">
            <text class="info-label">工单编号：</text>
            <text class="info-value">{{ detail.orderNo || "-" }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">门店：</text>
            <text class="info-value">{{ detail.storeName || "-" }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">问题分类：</text>
            <text class="info-value">{{ detail.category || "-" }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">严重程度：</text>
            <view class="severity-tag" :class="detail.severity">
              <text>{{ severityLabel }}</text>
            </view>
          </view>
          <view class="info-row">
            <text class="info-label">创建人：</text>
            <text class="info-value">{{ detail.creatorName || "-" }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">创建时间：</text>
            <text class="info-value">{{ detail.createTime || "-" }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">责任人：</text>
            <text class="info-value">{{ detail.assigneeName || "-" }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">处理时限：</text>
            <text class="info-value">{{ deadlineText }}</text>
          </view>
        </view>
      </view>

      <!-- 问题信息 -->
      <view class="card">
        <view class="card-header">
          <view class="section-header">
            <view class="title-bar" />
            <text class="section-title">问题信息</text>
          </view>
        </view>

        <view class="info-list">
          <view class="info-row info-row--block">
            <text class="info-label">问题描述：</text>
            <text class="info-value info-value--block">{{ detail.description || "-" }}</text>
          </view>
          <view class="info-row info-row--block">
            <text class="info-label">整改要求：</text>
            <text class="info-value info-value--block">{{ detail.requirement || "-" }}</text>
          </view>
          <view class="info-row info-row--block">
            <text class="info-label">问题图片：</text>
            <view v-if="photoUrls.length" class="photo-grid">
              <image
                v-for="(url, index) in photoUrls"
                :key="index"
                class="photo-item"
                :src="url"
                mode="aspectFill"
                @click="previewImages(photoUrls, index)"
              />
            </view>
            <text v-else class="info-value">暂无图片</text>
          </view>
        </view>
      </view>

      <!-- 处理信息 -->
      <view class="card">
        <view class="card-header">
          <view class="section-header">
            <view class="title-bar" />
            <text class="section-title">处理信息</text>
          </view>
        </view>

        <view class="info-list">
          <view class="info-row info-row--block">
            <text class="info-label">整改说明：</text>
            <text class="info-value info-value--block">{{ detail.rectificationRemark || "-" }}</text>
          </view>
          <view
            v-if="detail.rejectReason"
            class="info-row info-row--block"
          >
            <text class="info-label">退回原因：</text>
            <text class="info-value info-value--block">{{ detail.rejectReason }}</text>
          </view>
          <view class="info-row info-row--block">
            <text class="info-label">整改图片：</text>
            <view v-if="rectificationPhotoUrls.length" class="photo-grid">
              <image
                v-for="(url, index) in rectificationPhotoUrls"
                :key="index"
                class="photo-item"
                :src="url"
                mode="aspectFill"
                @click="previewImages(rectificationPhotoUrls, index)"
              />
            </view>
            <text v-else class="info-value">暂无图片</text>
          </view>
        </view>
      </view>

      <!-- 操作日志 -->
      <view class="card">
        <view class="card-header">
          <view class="section-header">
            <view class="title-bar" />
            <text class="section-title">操作日志</text>
          </view>
        </view>

        <view v-if="operationLogs.length" class="steps">
          <view
            v-for="(log, index) in operationLogs"
            :key="index"
            class="step-item"
          >
            <view class="step-axis">
              <view class="step-dot">
                <u-icon name="checkbox-mark" color="#ffffff" :size="10" />
              </view>
              <view
                v-if="index < operationLogs.length - 1"
                class="step-line"
              />
            </view>
            <view class="step-content">
              <view class="step-head">
                <text class="step-action">{{ log.remark }}</text>
                <text class="step-time">{{ formatLogTime(log.createTime) }}</text>
              </view>
              <text class="step-operator">{{ log.operatorName || "-" }}</text>

              <view
                v-if="log.remark"
                class="step-remark-box"
              >
                <text class="step-remark-text">
                  {{ getRemarkDisplay(log.remark, index) }}
                </text>
                <text
                  v-if="needRemarkDetail(log.remark)"
                  class="step-remark-detail"
                  @click="toggleRemark(index)"
                >{{ expandedRemarks[index] ? "收起" : "详情" }}</text>
              </view>

              <view
                v-if="getLogPhotos(log).length"
                class="step-photos"
              >
                <image
                  v-for="(url, imgIndex) in getLogPhotos(log)"
                  :key="imgIndex"
                  class="step-photo"
                  :src="url"
                  mode="aspectFill"
                  @click="previewImages(getLogPhotos(log), imgIndex)"
                />
              </view>
            </view>
          </view>
        </view>
        <view v-else class="empty-log">
          <text class="empty-log-text">暂无操作日志</text>
        </view>
      </view>
      <accept-popup
      :show="acceptPopupVisible"
      :before-images="photoUrls"
      :after-images="rectificationPhotoUrls"
      @close="closeAcceptPopup"
      @reject="onReject"
      @accept="onAccept"
    />

    <submit-rectify-popup
      :show="rectifyPopupVisible"
      @close="closeRectifyPopup"
      @submit="onRectifySubmit"
    />

    <assign-popup
      :show="assignPopupVisible"
      :store-id="detail.storeId"
      :current-id="detail.assigneeId"
      :mode="assignMode"
      :submitting="submittingAssign"
      @close="closeAssignPopup"
      @confirm="onAssignConfirm"
    />
    </scroll-view>

    <!-- 按工单状态展示底部操作 -->
    <view v-if="showFooter" class="footer">
      <view
        v-if="showAcceptAction"
        class="footer-btn footer-btn--primary"
        @click="openAcceptPopup"
      >
        <text>工单验收</text>
      </view>
      <view
        v-else-if="showAssignAction"
        class="footer-btn footer-btn--primary"
        @click="onAssign"
      >
        <text>指派责任人</text>
      </view>
      <view
        v-else-if="showStartAction"
        class="footer-btn footer-btn--primary"
        @click="onStartHandle"
      >
        <text>开始处理</text>
      </view>
      <view
        v-else-if="showRectifyAction"
        class="footer-btn footer-btn--primary"
        @click="onSubmitRectify"
      >
        <text>提交整改</text>
      </view>
      <view
        v-if="canReassign"
        class="footer-btn"
        :class="hasRoleAction ? 'footer-btn--secondary' : 'footer-btn--primary'"
        @click="onReassign"
      >
        <text>改派</text>
      </view>
    </view>
  </view>
</template>

<script>
import {
  getWorkOrderDetail,
  startWorkOrder,
  assignWorkOrder,
  reassignWorkOrder,
  submitWorkOrder,
  acceptWorkOrder,
  rejectWorkOrder,
  uploadInspectionFile,
} from "@/api/patrol";
import { toast, loading, closeLoading } from "@/plugins/message";
import AcceptPopup from "./components/accept-popup";
import SubmitRectifyPopup from "./components/submit-rectify-popup";
import AssignPopup from "./components/assign-popup";

const STATUS_LABEL_MAP = {
  pending_assign: "待指派",
  assigned: "待处理",
  pending: "待处理",
  processing: "处理中",
  audit: "待验收",
  closed: "已关闭",
  rejected: "已退回",
};

const SEVERITY_LABEL_MAP = {
  minor: "轻微",
  general: "一般",
  serious: "严重",
};


const REMARK_MAX_LEN = 36;

/** 有底部操作的工单状态 */
const FOOTER_ACTION_STATUS = ["pending_assign", "pending", "processing", "audit", "rejected"];

/**
 * 三种巡店角色：
 * admin → 巡店管理员
 * inspector → 巡检员
 * store_manager → 门店员工
 */
/** 各角色可操作的工单状态（与列表页对齐） */
const ROLE_OPERABLE_STATUS = {
  admin: ["pending_assign", "audit", "pending", "processing", "rejected"],
  inspector: ["pending_assign", "audit"],
  store_manager: ["pending", "processing", "rejected"],
};

const VALID_ROLES = ["admin", "inspector", "store_manager"];

const PATROL_IDENTITY_KEY = "patrolIdentity";

/** 已指派后仍可改派的状态：待处理(assigned)、处理中 */
const REASSIGN_STATUS = ["pending", "processing"];

/** 后端状态归一：assigned→pending，audit→audit */
function normalizeStatus(status) {
  if (!status) return "";
  if (status === "assigned") return "pending";
  if (status === "audit") return "audit";
  return status;
}

function resolveRole(role) {
  return VALID_ROLES.includes(role) ? role : "";
}

/** 详情横幅只展示服务端文案，空值不展示 */
function normalizeBannerMessage(value) {
  if (typeof value !== "string") return "";
  return value.trim();
}

/** 兼容数组或逗号分隔字符串的图片字段 */
function normalizePhotoUrls(value) {
  if (Array.isArray(value)) {
    return value.filter(Boolean);
  }
  if (typeof value === "string" && value.trim()) {
    return value
      .split(",")
      .map((item) => item.trim())
      .filter(Boolean);
  }
  return [];
}

const EMPTY_DETAIL = {
  id: "",
  orderNo: "",
  storeId: "",
  storeName: "",
  category: "",
  severity: "",
  description: "",
  requirement: "",
  deadline: "",
  assigneeId: "",
  assigneeName: "",
  creatorId: "",
  creatorName: "",
  status: "",
  inspectionRecordId: "",
  photoUrls: [],
  rectificationPhotoUrls: [],
  rectificationRemark: null,
  rejectReason: null,
  bannerMessage: "",
  isOvertime: 0,
  createTime: "",
  operationLogs: [],
};

export default {
  name: "PatrolTodoDetail",
  components: {
    AcceptPopup,
    SubmitRectifyPopup,
    AssignPopup,
  },
  data() {
    return {
      orderId: "",
      currentRole: "",
      currentUserId: "",
      expandedRemarks: {},
      fetching: false,
      // idle | loading | success | fail
      status: "idle",
      detail: { ...EMPTY_DETAIL },
      acceptPopupVisible: false,
      submittingAccept: false,
      rectifyPopupVisible: false,
      submittingRectify: false,
      submittingStart: false,
      assignPopupVisible: false,
      assignMode: "assign",
      submittingAssign: false,
    };
  },
  computed: {
    /** 当前工单状态（已归一化） */
    orderStatus() {
      return normalizeStatus(this.detail.status);
    },
    statusLabel() {
      return STATUS_LABEL_MAP[this.orderStatus] || this.orderStatus || "-";
    },
    bannerMessage() {
      return normalizeBannerMessage(this.detail.bannerMessage);
    },
    severityLabel() {
      return SEVERITY_LABEL_MAP[this.detail.severity] || this.detail.severity || "-";
    },
    deadlineText() {
      return this.formatDeadlineHours(this.detail.createTime, this.detail.deadline);
    },
    photoUrls() {
      return Array.isArray(this.detail.photoUrls) ? this.detail.photoUrls : [];
    },
    rectificationPhotoUrls() {
      return Array.isArray(this.detail.rectificationPhotoUrls)
        ? this.detail.rectificationPhotoUrls
        : [];
    },
    operationLogs() {
      return Array.isArray(this.detail.operationLogs) ? this.detail.operationLogs : [];
    },
    /** 当前角色是否可执行该状态的原有操作（验收 / 指派 / 开始 / 整改） */
    roleCanOperate() {
      if (!FOOTER_ACTION_STATUS.includes(this.orderStatus)) return false;
      const operable = ROLE_OPERABLE_STATUS[this.currentRole] || [];
      return operable.includes(this.orderStatus);
    },
    showAcceptAction() {
      return this.orderStatus === "audit" && this.roleCanOperate;
    },
    showAssignAction() {
      return this.orderStatus === "pending_assign" && this.roleCanOperate;
    },
    showStartAction() {
      return (
        (this.orderStatus === "pending" || this.orderStatus === "rejected") &&
        this.roleCanOperate
      );
    },
    showRectifyAction() {
      return this.orderStatus === "processing" && this.roleCanOperate;
    },
    hasRoleAction() {
      return (
        this.showAcceptAction ||
        this.showAssignAction ||
        this.showStartAction ||
        this.showRectifyAction
      );
    },
    /**
     * 巡店管理员，或创建该工单的巡检员，
     * 在待处理 / 处理中可改派，改派后状态不变。
     */
    canReassign() {
      if (!REASSIGN_STATUS.includes(this.orderStatus)) return false;
      if (this.currentRole === "admin") return true;
      if (this.currentRole !== "inspector") return false;
      const creatorId = this.detail.creatorId;
      if (creatorId === "" || creatorId == null || !this.currentUserId) return false;
      return String(creatorId) === String(this.currentUserId);
    },
    /** 原有操作或改派任一可用时展示底部栏 */
    showFooter() {
      return this.hasRoleAction || this.canReassign;
    },
  },

  onLoad(options) {
    this._detailAlive = true;
    this._detailReqSeq = 0;
    this.orderId = (options && (options.id || options.orderId)) || "";
    this.currentRole = resolveRole(
      (options && (options.role || options.inspectionRole)) || ""
    );
    this.currentUserId = this.readPatrolUserId();
    // 列表带入状态，接口返回前即可展示对应底部操作
    const statusFromQuery = normalizeStatus((options && options.status) || "");
    if (this.orderId || statusFromQuery) {
      this.detail = {
        ...EMPTY_DETAIL,
        id: this.orderId,
        status: statusFromQuery,
      };
    }
    this.fetchDetail();
  },
  onUnload() {
    this._detailAlive = false;
    this._detailReqSeq = (this._detailReqSeq || 0) + 1;
  },
  methods: {
    onBack() {
      this.$tab.navigateBack();
    },
    readPatrolUserId() {
      try {
        const identity = uni.getStorageSync(PATROL_IDENTITY_KEY) || null;
        if (!identity || identity.userId == null || identity.userId === "") return "";
        return String(identity.userId);
      } catch (e) {
        return "";
      }
    },
    normalizeDetail(data = {}) {
      return {
        id: data.id || "",
        orderNo: data.orderNo || "",
        storeId: data.storeId || "",
        storeName: data.storeName || "",
        category: data.category || "",
        severity: data.severity || "",
        description: data.description || "",
        requirement: data.requirement || "",
        deadline: data.deadline || "",
        assigneeId: data.assigneeId || "",
        assigneeName: data.assigneeName || "",
        creatorId: data.creatorId || "",
        creatorName: data.creatorName || "",
        status: normalizeStatus(data.status),
        inspectionRecordId: data.inspectionRecordId || "",
        photoUrls: normalizePhotoUrls(data.photoUrls),
        rectificationPhotoUrls: normalizePhotoUrls(data.rectificationPhotoUrls),
        rectificationRemark: data.rectificationRemark || null,
        rejectReason: data.rejectReason || null,
        bannerMessage: normalizeBannerMessage(data.bannerMessage),
        isOvertime: data.isOvertime || 0,
        createTime: data.createTime || "",
        operationLogs: Array.isArray(data.operationLogs) ? data.operationLogs : [],
      };
    },
    async fetchDetail() {
      if (this.fetching) return;
      if (!this.orderId) {
        toast("工单不存在");
        this.status = "fail";
        return;
      }
      this.fetching = true;
      this.status = "loading";
      loading("加载中...");
      const prevStatus = this.detail.status;
      const seq = (this._detailReqSeq || 0) + 1;
      this._detailReqSeq = seq;
      try {
        const res = await getWorkOrderDetail({ id: this.orderId });
        if (!this._detailAlive || seq !== this._detailReqSeq) return;
        this.detail = this.normalizeDetail(res?.data || {});
        // 接口未带回状态时保留列表带入的状态
        if (!this.detail.status && prevStatus) {
          this.detail.status = prevStatus;
        }
        this.expandedRemarks = {};
        this.status = "success";
      } catch (e) {
        if (!this._detailAlive || seq !== this._detailReqSeq) return;
        // 失败时保留已有状态，但不沿用上一次横幅
        this.detail = {
          ...EMPTY_DETAIL,
          id: this.orderId,
          status: prevStatus || "",
          bannerMessage: "",
        };
        this.status = "fail";
      } finally {
        this.fetching = false;
        closeLoading();
      }
    },
    openAssignPopup(mode) {
      if (!this.detail.storeId && this.detail.storeId !== 0) {
        toast("门店信息不存在");
        return;
      }
      this.assignMode = mode;
      this.assignPopupVisible = true;
    },
    onAssign() {
      this.openAssignPopup("assign");
    },
    onReassign() {
      if (!this.canReassign) return;
      this.openAssignPopup("reassign");
    },
    closeAssignPopup() {
      this.assignPopupVisible = false;
    },
    onAssignConfirm(user = {}) {
      if (this.submittingAssign) return;
      const id = this.detail.id || this.orderId;
      if (!id) {
        toast("工单不存在");
        return;
      }
      if (!user.id) {
        toast("请选择责任人");
        return;
      }
      if (this.assignMode === "reassign") {
        this.doReassign(id, user);
        return;
      }
      this.doAssign(id, user);
    },
    async doAssign(id, user) {
      this.submittingAssign = true;
      loading("提交中...");
      try {
        await assignWorkOrder({
          id,
          assigneeId: user.id,
        });
        toast("指派成功");
        this.assignPopupVisible = false;
        this.$tab.navigateBack();
      } catch (e) {
        // 错误提示由 request 统一处理
      } finally {
        this.submittingAssign = false;
        closeLoading();
      }
    },
    async doReassign(id, user) {
      this.submittingAssign = true;
      loading("提交中...");
      let ok = false;
      try {
        await reassignWorkOrder({
          id,
          assigneeId: user.id,
        });
        ok = true;
        this.assignPopupVisible = false;
      } catch (e) {
        // 错误提示由 request 统一处理
      } finally {
        this.submittingAssign = false;
        closeLoading();
      }
      if (!ok) return;
      toast("改派成功");
      // 改派后状态保持不变，以详情接口为准，不在本地改回待指派
      this.fetchDetail();
    },
    async onStartHandle() {
      if (this.submittingStart) return;
      const id = this.detail.id || this.orderId;
      if (!id) {
        toast("工单不存在");
        return;
      }
      this.submittingStart = true;
      loading("提交中...");
      let failed = false;
      try {
        await startWorkOrder({ id });
        toast("已开始处理");
        this.$tab.navigateBack();
      } catch (e) {
        // 旧责任人被改派后继续开始会失败，刷新当前工单
        failed = true;
      } finally {
        this.submittingStart = false;
        closeLoading();
      }
      if (failed) this.fetchDetail();
    },
    onSubmitRectify() {
      this.rectifyPopupVisible = true;
    },
    closeRectifyPopup() {
      this.rectifyPopupVisible = false;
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
    async onRectifySubmit({ remark, images } = {}) {
      if (this.submittingRectify) return;
      const id = this.detail.id || this.orderId;
      if (!id) {
        toast("工单不存在");
        return;
      }
      const rectificationRemark = (remark || "").trim();
      if (!rectificationRemark) {
        toast("请输入处理说明");
        return;
      }
      if (!images || !images.length) {
        toast("请上传整改图片");
        return;
      }
      this.submittingRectify = true;
      loading("提交中...");
      let failed = false;
      try {
        const photoUrls = await this.resolvePhotoUrls(images);
        await submitWorkOrder({
          id,
          rectificationPhotoUrls: photoUrls.join(","),
          rectificationRemark,
        });
        toast("提交成功");
        this.rectifyPopupVisible = false;
        this.$tab.navigateBack();
      } catch (e) {
        if (e && e.message === "empty_upload_url") {
          toast("图片上传失败，请重试");
        } else {
          // 旧责任人被改派后继续提交会失败，关闭弹层并刷新当前工单
          failed = true;
        }
      } finally {
        this.submittingRectify = false;
        closeLoading();
      }
      if (failed) {
        this.rectifyPopupVisible = false;
        this.fetchDetail();
      }
    },
    openAcceptPopup() {
      this.acceptPopupVisible = true;
    },
    closeAcceptPopup() {
      this.acceptPopupVisible = false;
    },
    async onAccept(remark) {
      if (this.submittingAccept) return;
      const id = this.detail.id || this.orderId;
      if (!id) {
        toast("工单不存在");
        return;
      }
      this.submittingAccept = true;
      loading("提交中...");
      try {
        const payload = { id };
        const acceptRemark = (remark || "").trim();
        if (acceptRemark) {
          payload.remark = acceptRemark;
        }
        await acceptWorkOrder(payload);
        toast("验收通过");
        this.acceptPopupVisible = false;
        this.$tab.navigateBack();
      } catch (e) {
        // 错误提示由 request 统一处理
      } finally {
        this.submittingAccept = false;
        closeLoading();
      }
    },
    async onReject(remark) {
      if (this.submittingAccept) return;
      const id = this.detail.id || this.orderId;
      if (!id) {
        toast("工单不存在");
        return;
      }
      const rejectReason = (remark || "").trim();
      if (!rejectReason) {
        toast("请输入验收说明");
        return;
      }
      this.submittingAccept = true;
      loading("提交中...");
      try {
        await rejectWorkOrder({
          id,
          rejectReason,
        });
        toast("已退回重改");
        this.acceptPopupVisible = false;
        this.$tab.navigateBack();
      } catch (e) {
        // 错误提示由 request 统一处理
      } finally {
        this.submittingAccept = false;
        closeLoading();
      }
    },


    formatLogTime(time) {
      if (!time) return "-";
      return String(time).replace(/-/g, "/").replace(/:\d{2}$/, "");
    },
    getLogPhotos(log) {
      if (!log) return [];
      const fromPhotoUrls = normalizePhotoUrls(log.photoUrls);
      if (fromPhotoUrls.length) return fromPhotoUrls;
      return normalizePhotoUrls(log.images);
    },
    needRemarkDetail(remark) {
      return !!remark && String(remark).length > REMARK_MAX_LEN;
    },
    getRemarkDisplay(remark, index) {
      const text = String(remark || "");
      if (!text) return "";
      if (this.expandedRemarks[index] || !this.needRemarkDetail(text)) {
        return text;
      }
      return `${text.slice(0, REMARK_MAX_LEN)}...`;
    },
    toggleRemark(index) {
      this.$set(this.expandedRemarks, index, !this.expandedRemarks[index]);
    },
    formatDeadlineHours(createTime, deadline) {
      if (!createTime || !deadline) return "-";
      const start = new Date(String(createTime).replace(/-/g, "/")).getTime();
      const end = new Date(String(deadline).replace(/-/g, "/")).getTime();
      if (Number.isNaN(start) || Number.isNaN(end) || end <= start) {
        return deadline;
      }
      const hours = Math.round((end - start) / 3600000);
      return `${hours}小时`;
    },
    previewImages(urls, current) {
      if (!urls || !urls.length) return;
      uni.previewImage({
        urls,
        current: urls[current] || urls[0],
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

.order-banner {
  display: flex;
  align-items: flex-start;
  flex-shrink: 0;
  margin: 0 24rpx 8rpx;
  padding: 20rpx 24rpx;
  background: #fff7e8;
  border-radius: 12rpx;
  box-sizing: border-box;
}

.order-banner__mark {
  width: 8rpx;
  height: 28rpx;
  margin-top: 6rpx;
  margin-right: 16rpx;
  border-radius: 4rpx;
  background: #ff9800;
  flex-shrink: 0;
}

.order-banner__text {
  flex: 1;
  min-width: 0;
  font-size: 26rpx;
  color: #c47d12;
  line-height: 1.5;
}

.content {
  flex: 1;
  height: 0;
  padding: 16rpx 24rpx 40rpx;
  box-sizing: border-box;

  &--with-footer {
    padding-bottom: calc(40rpx + 128rpx + env(safe-area-inset-bottom));
  }
}

.footer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 16rpx 32rpx;
  padding-bottom: calc(16rpx + env(safe-area-inset-bottom));
  background: #ffffff;
  box-shadow: 0 -4rpx 16rpx rgba(30, 33, 40, 0.06);
  box-sizing: border-box;
}

.footer-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 88rpx;
  border-radius: 12rpx;
  font-size: 30rpx;
  font-weight: 500;
  line-height: 1;
  box-sizing: border-box;

  &--primary {
    background-color: #436fff;
    color: #ffffff;
  }

  &--secondary {
    background-color: #edf1ff;
    color: #436fff;
  }
}

.card {
  margin-bottom: 20rpx;
  padding-bottom: 28rpx;
  background-color: #ffffff;
  border-radius: 16rpx;
  box-shadow: 0 4rpx 16rpx rgba(30, 33, 40, 0.04);
  overflow: hidden;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 88rpx;
  padding: 0 28rpx;
  margin-bottom: 28rpx;
  border-bottom: 1rpx solid #ebedf0;
  box-sizing: border-box;
}

.section-header {
  display: flex;
  align-items: center;
}

.title-bar {
  width: 6rpx;
  height: 28rpx;
  margin-right: 12rpx;
  background-color: #436fff;
  border-radius: 3rpx;
  flex-shrink: 0;
}

.section-title {
  font-size: 30rpx;
  font-weight: 600;
  color: #1e2128;
  line-height: 1.2;
}

.status-tag,
.severity-tag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 40rpx;
  padding: 0 16rpx;
  border-radius: 20rpx;
  border: 1rpx solid currentColor;
  font-size: 22rpx;
  line-height: 1;
  box-sizing: border-box;
}

.status-tag {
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

  &.closed,
  &.rejected {
    color: #8a94a6;
  }
}

.severity-tag {
  &.minor {
    color: #436fff;
  }

  &.general {
    color: #ff9800;
  }

  &.serious {
    color: #ff5778;
  }
}

.info-list {
  display: flex;
  flex-direction: column;
  padding: 0 28rpx;
}

.info-row {
  display: flex;
  align-items: flex-start;
  margin-bottom: 20rpx;

  &:last-child {
    margin-bottom: 0;
  }

  &--block {
    flex-direction: column;
  }
}

.info-label {
  flex-shrink: 0;
  font-size: 26rpx;
  color: #8a94a6;
  line-height: 1.5;
}

.info-value {
  flex: 1;
  min-width: 0;
  font-size: 26rpx;
  color: #1e2128;
  line-height: 1.5;
  word-break: break-all;

  &--block {
    margin-top: 8rpx;
  }
}

.photo-grid {
  display: flex;
  flex-wrap: wrap;
  margin-top: 12rpx;
}

.photo-item {
  width: 160rpx;
  height: 160rpx;
  margin: 0 16rpx 16rpx 0;
  border-radius: 12rpx;
  background-color: #f5f6f8;
}

.steps {
  padding: 8rpx 28rpx 0;
}

.step-item {
  display: flex;
  align-items: stretch;
}

.step-axis {
  position: relative;
  width: 36rpx;
  margin-right: 20rpx;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.step-dot {
  width: 32rpx;
  height: 32rpx;
  margin-top: 4rpx;
  border-radius: 50%;
  background-color: #52c41a;
  flex-shrink: 0;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.step-line {
  flex: 1;
  width: 2rpx;
  margin-top: 8rpx;
  background-color: #52c41a;
  min-height: 48rpx;
}

.step-content {
  flex: 1;
  min-width: 0;
  padding-bottom: 36rpx;
}

.step-item:last-child .step-content {
  padding-bottom: 0;
}

.step-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.step-action {
  font-size: 26rpx;
  color: #8a94a6;
  line-height: 1.4;
}

.step-time {
  margin-left: 16rpx;
  font-size: 24rpx;
  color: #8a94a6;
  line-height: 1.4;
  flex-shrink: 0;
}

.step-operator {
  display: block;
  margin-top: 8rpx;
  font-size: 30rpx;
  font-weight: 600;
  color: #1e2128;
  line-height: 1.4;
}

.step-remark-box {
  margin-top: 16rpx;
  padding: 16rpx 20rpx;
  background-color: #f5f7fa;
  border-radius: 12rpx;
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
}

.step-remark-text {
  font-size: 24rpx;
  color: #666666;
  line-height: 1.5;
  word-break: break-all;
}

.step-remark-detail {
  margin-left: 8rpx;
  font-size: 24rpx;
  color: #436fff;
  line-height: 1.5;
  flex-shrink: 0;
}

.step-photos {
  display: flex;
  flex-wrap: wrap;
  margin-top: 16rpx;
}

.step-photo {
  width: 140rpx;
  height: 140rpx;
  margin: 0 12rpx 12rpx 0;
  border-radius: 8rpx;
  background-color: #f5f6f8;
}

.empty-log {
  padding: 24rpx 28rpx 8rpx;
  display: flex;
  justify-content: center;
}

.empty-log-text {
  font-size: 26rpx;
  color: #a6b0ba;
}
</style>
