<template>
  <view class="page">
    <view class="page-header">
    <view class="header">
        <image
          class="header-back"
          src="/static/images/components/navbar_back.png"
          @click="onBack"
        />
        <text class="header-title">远程巡店详情</text>
        <view
          class="header-create"
          @click="onSubmit"
        >
          <text>提交</text>
        </view>
      </view>
      </view>
    <view class="body">
      <view class="video-spacer" />
      <!-- 仅远程巡店：摄像头信息固定，点检列表单独滚动 -->
      <view class="camera-info-wrapper">
        <view class="camera-bar">
        <view class="camera-bar__center" @click="onOpenChangeView">
          <view class="camera-bar__badge">
            <u-icon name="camera-fill" color="#ffffff" size="16" />
          </view>
          <text class="camera-bar__name">{{
            currentEquipmentName || "未选择摄像头"
          }}</text>
        </view>
        <view class="camera-bar__switch" @click="onOpenChangeView">
          <text class="camera-bar__switch-text">切换摄像头</text>
        </view>
      </view>

      <!-- 分数进度与统计 -->
      <view class="score-panel">
        <view class="score-panel__summary">
          <view class="score-panel__progress">
            <text class="score-panel__label">巡店进度</text>
            <text class="score-panel__value">{{ evaluatedCount }}/{{ flatItems.length }}</text>
          </view>
          <view class="score-stats">
            <view
              v-for="item in statsList"
              :key="item.key"
              class="score-stats__item"
              :class="'score-stats__item--' + item.key"
            >
              <text class="score-stats__label">{{ item.label }}</text>
              <text class="score-stats__num">{{ item.count }}</text>
            </view>
          </view>
        </view>

        <view class="score-bar">
          <view
            class="score-bar__inner"
            :style="{ width: scorePercent + '%' }"
          />
        </view>

        <view class="score-panel__duration">
          <text class="score-panel__duration-label">巡店时长</text>
          <text class="score-panel__duration-value">{{ formattedDuration }}</text>
        </view>
      </view>

      <!-- 搜索点检项 -->
      <view class="search-wrapper">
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
            placeholder="请输入点检项"
            confirm-type="search"
            placeholder-class="search__placeholder"
          />
        </view>
        <view class="search-link" @click="onOpenLinkItems">
          <text class="search-link__text">关联点检项</text>
        </view>
      </view>
      </view>

      <scroll-view scroll-y class="check-scroll">
      <!-- 点检项列表 -->
      <view
        v-if="filteredGroups.length"
        class="check-list"
      >
        <view
          v-for="group in filteredGroups"
          :key="group.type"
          class="check-group"
        >
          <view
            class="check-group__header"
            @click="toggleGroup(group)"
          >
            <view class="check-group__header-left">
              <view
                class="check-group__arrow"
                :class="{ 'check-group__arrow--collapsed': isGroupCollapsed(group) }"
              >
                <u-icon
                  name="arrow-down"
                  size="14"
                  color="#9aa0aa"
                />
              </view>
              <text class="check-group__title">{{ group.type }}</text>
            </view>
            <text class="check-group__count">
              {{ groupEvaluatedCount(group) }}/{{ group.list.length }}
            </text>
          </view>

          <view
            class="check-group__content"
            :class="{ 'check-group__content--collapsed': isGroupCollapsed(group) }"
          >
            <view class="check-group__content-inner">
              <view
                v-for="item in group.list"
                :key="item.id"
                class="check-card"
              >
                <view class="check-card__head">
                  <view class="check-card__title-wrap">
                      <text class="check-card__title">{{ item.title }}</text>
                      <text
                        v-if="itemLastTagText(item)"
                        class="check-card__tag"
                        :class="{ 'check-card__tag--na': item.lastStatus === 'not_applicable' }"
                      >{{ itemLastTagText(item) }}</text>
                    </view>
                  <!-- <text class="check-card__score">{{ item.score }}分</text> -->
                </view>
                <text class="check-card__desc">{{ item.content }}</text>

                <view class="check-card__actions">
                  <view
                    v-for="action in actionOptions"
                    :key="action.key"
                    class="action-btn"
                    :class="{
                      'action-btn--active': item.status === action.key,
                      ['action-btn--' + action.key]: true,
                    }"
                    @click="onSelectStatus(item, action.key)"
                  >
                    <text class="action-btn__text">{{ action.label }}</text>
                  </view>
                  <view
                    class="action-btn action-btn--shot"
                    @click="onScreenshot(item)"
                  >
                    <u-icon
                      name="camera"
                      size="14"
                      color="#ffffff"
                    />
                  </view>
                </view>

                <view
                  v-if="item.images && item.images.length"
                  class="check-card__images"
                >
                  <image
                    v-for="(img, imgIndex) in item.images"
                    :key="imgIndex"
                    class="check-card__image"
                    :src="img"
                    mode="aspectFill"
                    @click="previewImage(item.images, imgIndex)"
                  />
                </view>

                <view
                  v-if="item.status === 'deduct' && item.deductReason"
                  class="check-card__extra"
                >
                  <text class="check-card__extra-text">
                    减分原因：{{ item.deductReason }}
                  </text>
                </view>
                <view
                  v-if="item.status === 'fail' && item.failReason"
                  class="check-card__extra"
                >
                  <text class="check-card__extra-text">
                    问题描述：{{ item.failReason }}
                  </text>
                </view>
              </view>
            </view>
          </view>
        </view>
      </view>

      <view
        v-else
        class="empty"
        @click="onEmptyClick"
      >
        <text class="empty__text">{{ emptyText }}</text>
      </view>
      </scroll-view>
    </view>

    <view class="footer">
      <vba-button
        text="提交巡店结果"
        @click="onSubmit"
      />
          <!-- 减分弹窗：底部弹出，避免被顶部 video subNVue 遮挡 -->
    <deduct-popup
      :show="deductModalShow"
      :form.sync="deductForm"
      @cancel="onCancelDeduct"
      @confirm="onConfirmDeduct"
    />

    <!-- 不合格 / 问题标注弹窗 -->
    <fail-popup
      :show="failModalShow"
      :form.sync="failForm"
      @cancel="onCancelFail"
      @confirm="onConfirmFail"
    />

    <!-- 巡店结果确认弹窗 -->
    <result-popup
      :show="resultModalShow"
      :evaluated-count="submitPreview.evaluatedCount"
      :total-count="submitPreview.totalCount"
      :duration="formattedDuration"
      :counts="submitPreview.counts"
      :unchecked-count="submitPreview.uncheckedCount"
      :camera-count="submitPreview.cameraCount"
      @continue="onCloseResultModal"
      @confirm="onConfirmSubmit"
    />

    <!-- 切换摄像头弹窗 -->
    <change-view-popup
      :show="changeViewShow"
      :device-list="deviceList"
      :current-id="currentEquipmentId"
      @cancel="onCloseChangeView"
      @confirm="onConfirmChangeView"
    />

    <link-items-popup
      :show="linkPopupVisible"
      :store-id="storeId"
      :equipment-id="currentEquipmentId"
      :equipment-name="currentEquipmentName"
      @close="linkPopupVisible = false"
      @saved="onLinkSaved"
    />
    </view>
  </view>
</template>

<script>
import {
  getRemoteTemplate,
  getStoreDetail,
  submitRemoteInspection,
  uploadInspectionFile,
} from "@/api/patrol";
import { startPlay, stopPlay } from "@/api/device/monitor";
import { STATIC } from "@/utils/constant";
import { createInspectionSessionId } from "@/utils/common";
import { toast, loading, closeLoading } from "@/plugins/message";
import DeductPopup from "./components/deduct-popup/index.vue";
import FailPopup from "./components/fail-popup/index.vue";
import ResultPopup from "./components/result-popup/index.vue";
import ChangeViewPopup from "./components/change-view-popup/index.vue";
import LinkItemsPopup from "../patrol-equipment-list/components/link-items-popup/index.vue";

const ACTION_OPTIONS = [
  { key: "deduct", label: "减分" },
  { key: "pass", label: "合格" },
  { key: "fail", label: "不合格" },
  { key: "na", label: "不适用" },
];

/**
 * 页面状态 → InspectionRecordItemDTO.status
 * qualified / unqualified / deducted / not_applicable
 */
const SUBMIT_STATUS_MAP = {
  pass: "qualified",
  fail: "unqualified",
  na: "not_applicable",
  deduct: "deducted",
};

/** 上次结果回显到页面状态，目前仅回填不适用 */
const LAST_STATUS_ECHO_MAP = {
  not_applicable: "na",
};

const DEFAULT_DEDUCT_REASON = "未达到合格标准";
const REMOTE_SESSION_KEY = "patrolRemoteSession";
const REMOTE_DRAFT_KEY = "patrolRemoteCameraDrafts";

function isSessionId(value) {
  return /^[1-9]\d*$/.test(String(value || ""));
}

export default {
  name: "PatrolRemoteDetail",
  components: {
    DeductPopup,
    FailPopup,
    ResultPopup,
    ChangeViewPopup,
    LinkItemsPopup,
  },
  data() {
    return {
      storeId: "",
      storeName: "",
      sessionId: "",
      templateId: "",
      keyword: "",
      actionOptions: ACTION_OPTIONS,
      deductModalShow: false,
      failModalShow: false,
      resultModalShow: false,
      changeViewShow: false,
      currentItem: null,
      deductForm: {
        reason: "",
      },
      linkPopupVisible: false,
      currentEquipmentName: "",
      failForm: {
        reason: "",
      },
      checkGroups: [],
      // groupId -> true 表示折叠
      collapsedGroups: {},
      // 门店关联摄像头
      deviceList: [],
      currentEquipmentId: "",
      currentPreviewUrl: "",
      deviceFetching: false,
      playSwitching: false,
      // idle | loading | success | fail
      status: "idle",
      fetching: false,
      submitting: false,
      patrolStartedAt: 0,
      patrolDuration: 0,
      durationTimer: null,
      // 点检项截图目标（相机按钮触发）
      shotTargetItem: null,
      shotUploading: false,
      // equipmentId -> 本次会话草稿，切换摄像头不提交
      cameraDrafts: {},
      cameraDurations: {},
      cameraClockAt: 0,
      sessionFinished: false,
    };
  },
  computed: {
    flatItems() {
      return this.checkGroups.reduce((list, group) => {
        return list.concat(group.list || []);
      }, []);
    },
    uncheckedCount() {
      return this.flatItems.filter((item) => !item.status).length;
    },
    scorePercent() {
      const total = this.flatItems.length;
      if (!total) return 0;
      return Math.round((this.evaluatedCount / total) * 100);
    },
    evaluatedCount() {
      return this.flatItems.filter((item) => !!item.status).length;
    },
    formattedDuration() {
      const totalSeconds = Math.max(0, this.patrolDuration);
      const hours = Math.floor(totalSeconds / 3600);
      const minutes = Math.floor((totalSeconds % 3600) / 60);
      const seconds = totalSeconds % 60;
      const pad = (value) => String(value).padStart(2, "0");
      return hours
        ? `${pad(hours)}:${pad(minutes)}:${pad(seconds)}`
        : `${pad(minutes)}:${pad(seconds)}`;
    },
    resultStatCounts() {
      const counts = { pass: 0, fail: 0, na: 0 };
      this.flatItems.forEach((item) => {
        if (item.status === "pass") counts.pass += 1;
        else if (item.status === "fail") counts.fail += 1;
        else if (item.status === "na") counts.na += 1;
      });
      return counts;
    },
    statsList() {
      const counts = {
        pass: 0,
        fail: 0,
        deduct: 0,
        na: 0,
        pending: 0,
      };
      this.flatItems.forEach((item) => {
        if (item.status && counts[item.status] !== undefined) {
          counts[item.status] += 1;
        } else {
          counts.pending += 1;
        }
      });
      return [
        { key: "deduct", label: "减分", count: counts.deduct },
        { key: "fail", label: "不合格", count: counts.fail },
        { key: "pass", label: "合格", count: counts.pass },
        { key: "na", label: "不适用", count: counts.na },
      ];
    },
    filteredGroups() {
      const keyword = (this.keyword || "").trim().toLowerCase();
      if (!keyword) return this.checkGroups;

      return this.checkGroups
        .map((group) => {
          const list = (group.list || []).filter((item) => {
            return (
              (item.title || "").toLowerCase().includes(keyword) ||
              (item.content || "").toLowerCase().includes(keyword) ||
              (group.type || "").toLowerCase().includes(keyword)
            );
          });
          return { ...group, list };
        })
        .filter((group) => group.list.length);
    },
    emptyText() {
      if (this.status === "loading") return "正在加载点检模板...";
      if (this.status === "fail") return "模板加载失败，点击重试";
      if (this.keyword) return "暂无匹配的点检项";
      return "暂无点检项";
    },
    submitPreview() {
      const drafts = this.listSubmitDrafts();
      const items = [];
      drafts.forEach((draft) => {
        const map = draft.items || {};
        items.push(...Object.keys(map).map((key) => map[key]));
      });
      return {
        ...this.summarizeCheckItems(items),
        cameraCount: drafts.length,
      };
    },
  },
  onLoad(query = {}) {
    this.patrolStartedAt = Date.now();
    this.startDurationTimer();
    this.storeId = query.storeId || "";
    this.storeName = query.storeName
      ? decodeURIComponent(query.storeName)
      : "";
    this.currentEquipmentId = query.equipmentId || "";
    this.currentEquipmentName = query.equipmentName
      ? decodeURIComponent(query.equipmentName)
      : "";
    uni.$on("patrol::changeView", this.onOpenChangeView);
    if (!this.storeId) {
      toast("缺少门店信息");
      return;
    }
    this.resetPatrolMemory();
    this.ensureRemoteSession();

    uni.$on('video::patrol::shotCallback', this.onShotCallback);
    this.fetchDevicesAndPlay();
  },
  onShow() {
    if (this.patrolStartedAt) {
      this.startDurationTimer();
    }
  },
  onHide() {
    this.stopDurationTimer();
  },
  onUnload() {
    this.stopDurationTimer();
    uni.$off("patrol::changeView", this.onOpenChangeView);
    uni.$off("video::patrol::shotCallback", this.onShotCallback);

    this.stopCurrentPlay();
    uni.$emit("video::patrol::changeUrl", STATIC.VIDEO_LINK_EMPTY_SYMBOL);
  },
  methods: {
    /**
     * 播放器截图回调：按 filePath 上传并回写远端 URL
     * @param {Object} params takeScreenshot 返回值
     */
    async onShotCallback(params = {}) {
      if (!params || Number(params.code) !== 0) {
        toast("截图失败");
        return;
      }
      const filePath = params.filePath || "";
      if (!filePath) {
        toast("截图失败");
        return;
      }
      if (this.shotUploading) return;

      this.shotUploading = true;
      loading("上传中...");
      try {
        const url = await this.uploadLocalImage(filePath);
        // 点检项相机按钮：写入对应项的图片列表
        const item = this.shotTargetItem;
        if (!item) return;
        if (!item.images) {
          this.$set(item, "images", []);
        }
        item.images.push(url);
        toast("截图已添加");
      } catch (e) {
        if (
          e &&
          (e.message === "empty_upload_url" || e.message === "invalid_local_path")
        ) {
          toast("图片上传失败");
        }
      } finally {
        this.shotUploading = false;
        this.shotTargetItem = null;
        closeLoading();
      }
    },
    startDurationTimer() {
      this.stopDurationTimer();
      this.updateDuration();
      this.durationTimer = setInterval(() => {
        this.updateDuration();
      }, 1000);
    },
    stopDurationTimer() {
      if (this.durationTimer) {
        clearInterval(this.durationTimer);
        this.durationTimer = null;
      }
    },
    updateDuration() {
      if (!this.patrolStartedAt) return;
      this.patrolDuration = Math.floor((Date.now() - this.patrolStartedAt) / 1000);
    },
    /**
     * 进入页面时丢弃本地巡店缓存，检查结果只留在当前页内存
     */
    resetPatrolMemory() {
      this.sessionFinished = false;
      this.sessionId = "";
      this.cameraDrafts = {};
      this.cameraDurations = {};
      this.checkGroups = [];
      this.collapsedGroups = {};
      try {
        uni.removeStorageSync(REMOTE_SESSION_KEY);
        uni.removeStorageSync(REMOTE_DRAFT_KEY);
      } catch (e) {
        // 旧缓存清不掉也不恢复
      }
    },
    ensureRemoteSession() {
      if (isSessionId(this.sessionId)) return;
      this.sessionId = createInspectionSessionId();
    },
    clearRemoteSession() {
      this.sessionFinished = true;
      this.sessionId = "";
      this.cameraDrafts = {};
      this.cameraDurations = {};
      try {
        uni.removeStorageSync(REMOTE_SESSION_KEY);
        uni.removeStorageSync(REMOTE_DRAFT_KEY);
      } catch (e) {
        // ignore
      }
    },
    flushCameraClock() {
      if (!this.currentEquipmentId || !this.cameraClockAt) return;
      const delta = Math.max(
        0,
        Math.floor((Date.now() - this.cameraClockAt) / 1000)
      );
      const id = String(this.currentEquipmentId);
      const next = (Number(this.cameraDurations[id]) || 0) + delta;
      this.$set(this.cameraDurations, id, next);
      this.cameraClockAt = Date.now();
    },
    /**
     * 把当前摄像头的检查结果留在本页内存里，不写本地缓存，也不请求提交接口
     */
    saveCurrentDraft() {
      if (!this.currentEquipmentId) return;
      if (this.fetching || this.status !== "success") return;
      this.flushCameraClock();
      const id = String(this.currentEquipmentId);
      const prev = this.cameraDrafts[id] || {};
      const items = {};
      this.flatItems.forEach((item) => {
        items[String(item.id)] = {
          id: String(item.id),
          status: item.status || "",
          lastStatus: item.lastStatus || "",
          deductReason: item.deductReason || "",
          failReason: item.failReason || "",
          images: Array.isArray(item.images) ? item.images.slice() : [],
        };
      });
      this.$set(this.cameraDrafts, id, {
        equipmentId: id,
        equipmentName: this.currentEquipmentName || prev.equipmentName || "",
        items,
        totalCount: this.flatItems.length,
        duration: Number(this.cameraDurations[id]) || 0,
        submitted: !!prev.submitted,
        record: prev.record || null,
      });
    },
    restoreCurrentDraft() {
      const draft = this.cameraDrafts[String(this.currentEquipmentId)];
      if (!draft || !draft.items) return;
      this.checkGroups.forEach((group) => {
        (group.list || []).forEach((item) => {
          const saved = draft.items[String(item.id)];
          if (!saved) return;
          item.status = saved.status || "";
          item.deductReason = saved.deductReason || "";
          item.failReason = saved.failReason || "";
          item.images = Array.isArray(saved.images) ? saved.images.slice() : [];
        });
      });
    },
    listSubmitDrafts() {
      const ordered = [];
      const used = {};
      (this.deviceList || []).forEach((device) => {
        const id = String(device.equipmentId || "");
        const draft = this.cameraDrafts[id];
        if (!draft || !draft.totalCount || draft.submitted) return;
        used[id] = true;
        ordered.push(draft);
      });
      Object.keys(this.cameraDrafts).forEach((id) => {
        if (used[id]) return;
        const draft = this.cameraDrafts[id];
        if (!draft || !draft.totalCount || draft.submitted) return;
        ordered.push(draft);
      });
      return ordered;
    },
    summarizeCheckItems(items = []) {
      const counts = { pass: 0, fail: 0, na: 0 };
      let evaluatedCount = 0;
      items.forEach((item) => {
        if (!item || !item.status) return;
        evaluatedCount += 1;
        if (item.status === "pass") counts.pass += 1;
        else if (item.status === "fail") counts.fail += 1;
        else if (item.status === "na") counts.na += 1;
      });
      return {
        evaluatedCount,
        totalCount: items.length,
        counts,
        uncheckedCount: Math.max(items.length - evaluatedCount, 0),
      };
    },
    countFailWithoutPhoto(drafts = []) {
      let count = 0;
      drafts.forEach((draft) => {
        const map = draft.items || {};
        Object.keys(map).forEach((key) => {
          const item = map[key];
          if (
            item &&
            item.status === "fail" &&
            !(item.images && item.images.length)
          ) {
            count += 1;
          }
        });
      });
      return count;
    },
    markCameraSubmitted(equipmentId, record) {
      const id = String(equipmentId || "");
      const draft = this.cameraDrafts[id];
      if (!draft) return;
      this.$set(this.cameraDrafts, id, {
        ...draft,
        submitted: true,
        record: record && record.id ? record : draft.record || null,
      });
    },
    isDuplicateSubmitError(error) {
      const message = error && error.message ? String(error.message) : "";
      return message.indexOf("请勿重复提交") !== -1;
    },
    groupEvaluatedCount(group) {
      return (group.list || []).filter((item) => !!item.status).length;
    },
    groupCollapseKey(group = {}) {
      return group.id || group.type || "";
    },
    isGroupCollapsed(group) {
      const key = this.groupCollapseKey(group);
      return !!(key && this.collapsedGroups[key]);
    },
    toggleGroup(group) {
      const key = this.groupCollapseKey(group);
      if (!key) return;
      this.$set(this.collapsedGroups, key, !this.collapsedGroups[key]);
    },

    normalizeDevice(item = {}) {
      return {
        equipmentId: item.equipmentId || item.id || item.videoId || "",
        equipmentName:
          item.equipmentName || item.name || item.deviceName || "未命名摄像头",
        online: item.online ,
        deviceId: item.deviceId || "",
        occupied: !!item.occupied,
        occupiedStoreName: item.occupiedStoreName || "",
      };
    },

    /**
     * 拉取门店关联摄像头，并点播首个可用设备
     */
    async fetchDevicesAndPlay() {
      if (this.deviceFetching || !this.storeId) return;
      this.deviceFetching = true;
      try {
        const res = await getStoreDetail({ id: this.storeId });
        const data = res?.data || {};
        const rawList = Array.isArray(data.devices)
          ? data.devices
          : Array.isArray(data.deviceList)
            ? data.deviceList
            : [];
        this.deviceList = rawList
          .map((item) => this.normalizeDevice(item))
          .filter((item) => item.equipmentId);

        const preferred =
          this.deviceList.find(
            (item) =>
              this.currentEquipmentId &&
              String(item.equipmentId) === String(this.currentEquipmentId)
          ) ||
          this.deviceList.find((item) => item.online == 1 && !item.occupied) ||
          this.deviceList[0];
        if (preferred) {
          this.currentEquipmentId = preferred.equipmentId;
          this.currentEquipmentName = preferred.equipmentName || "";
          this.cameraClockAt = Date.now();
          await this.playCamera(preferred);
        } else {
          this.currentEquipmentId = "";
          uni.$emit("video::patrol::changeUrl", STATIC.VIDEO_LINK_EMPTY_SYMBOL);
        }
      } catch (e) {
        this.deviceList = [];
        uni.$emit("video::patrol::changeUrl", STATIC.VIDEO_LINK_EMPTY_SYMBOL);
      } finally {
        this.deviceFetching = false;
      }
      if (this.currentEquipmentId) {
        await this.fetchTemplate();
      } else {
        this.checkGroups = [];
        this.status = "success";
      }
    },

    /**
     * 点播摄像头并通知 video subNVue 换链
     */
    async playCamera(device = {}) {
      if (!device.equipmentId || this.playSwitching) return;
      this.playSwitching = true;
      try {
        // if (
        //   this.currentEquipmentId &&
        //   String(this.currentEquipmentId) !== String(device.equipmentId)
        // ) {
        //   await this.stopCurrentPlay();
        // }
        const res = await startPlay({ id: device.equipmentId });
        console.log("res", res);
        
        const url = res?.data?.fmp4 || "";
        this.currentEquipmentId = device.equipmentId;
        this.currentEquipmentName =
          device.equipmentName || this.currentEquipmentName;
        this.currentPreviewUrl = url;
        this.$nextTick(() => {
          uni.$emit("video::patrol::changeUrl", url || STATIC.VIDEO_LINK_EMPTY_SYMBOL);
          uni.$emit("video::patrol::setTitle", device.equipmentName || "");
        });
        if (!url) {
          toast("获取视频流失败");
        }
      } catch (e) {
        // code 500/401 已由 request 处理
        uni.$emit("video::patrol::changeUrl", STATIC.VIDEO_LINK_EMPTY_SYMBOL);
      } finally {
        this.playSwitching = false;
      }
    },

    async stopCurrentPlay() {
      if (!this.currentEquipmentId) return;
      const id = this.currentEquipmentId;
      try {
        await stopPlay({ id });
      } catch (e) {
        // 断流失败不阻断后续点播
      }
    },

    onOpenChangeView() {
      this.changeViewShow = true;
    },

    onCloseChangeView() {
      this.changeViewShow = false;
    },

    async onConfirmChangeView(device) {
      this.changeViewShow = false;
      await this.switchToCamera(device);
    },

    /**
     * 切换摄像头：先把当前结果留在本页，再按新摄像头重新加载巡店模板
     */
    async switchToCamera(device) {
      if (!device || !device.equipmentId) return;
      if (this.submitting || this.playSwitching || this.fetching) return;
      if (String(device.equipmentId) === String(this.currentEquipmentId)) return;
      const equipmentId = device.equipmentId;
      const alreadySubmitted = !!(
        this.cameraDrafts[String(equipmentId)] &&
        this.cameraDrafts[String(equipmentId)].submitted
      );
      this.saveCurrentDraft();
      this.status = "loading";
      this.checkGroups = [];
      this.collapsedGroups = {};
      this.keyword = "";
      this.currentEquipmentId = equipmentId;
      this.currentEquipmentName = device.equipmentName || "";
      this.cameraClockAt = Date.now();
      loading("切换中...");
      try {
        await this.playCamera(device);
        await this.fetchTemplate({ withLoading: false, equipmentId });
        if (
          alreadySubmitted &&
          String(this.currentEquipmentId) === String(equipmentId)
        ) {
          toast("该摄像头已提交，本次不会重复提交");
        }
      } finally {
        closeLoading();
      }
    },

    async fetchTemplate(options = {}) {
      const withLoading = options.withLoading !== false;
      const equipmentId = options.equipmentId || this.currentEquipmentId;
      if (this.fetching || !this.storeId || !equipmentId) return;
      this.fetching = true;
      this.status = "loading";
      if (withLoading) loading("加载模板...");
      try {
        const res = await getRemoteTemplate({
          storeId: this.storeId,
          equipmentId,
        });
        if (String(this.currentEquipmentId) !== String(equipmentId)) return;
        const data = res?.data || {};
        this.templateId = data.id || data.templateId || "";
        this.checkGroups = this.normalizeTemplate(data);
        this.restoreCurrentDraft();
        this.collapsedGroups = {};
        this.status = "success";
      } catch (e) {
        if (String(this.currentEquipmentId) !== String(equipmentId)) return;
        this.checkGroups = [];
        this.collapsedGroups = {};
        this.status = "fail";
      } finally {
        this.fetching = false;
        if (withLoading) closeLoading();
      }
    },

    /**
     * 将 InspectionTemplateVO 归一为页面 checkGroups
     * 兼容 categories[].items / categories[].list / 顶层 items
     */
    normalizeTemplate(data = {}) {
      const categories = Array.isArray(data.categories)
        ? data.categories
        : Array.isArray(data.categoryList)
          ? data.categoryList
          : [];

      if (categories.length) {
        const groups = categories
          .map((category, categoryIndex) => {
            const items = Array.isArray(category.items)
              ? category.items
              : Array.isArray(category.list)
                ? category.list
                : [];
            return {
              id: category.id || category.categoryId || `cat-${categoryIndex}`,
              type:
                category.name ||
                category.categoryName ||
                category.type ||
                category.title ||
                `分类${categoryIndex + 1}`,
              list: items.map((item, itemIndex) =>
                this.normalizeItem(item, categoryIndex, itemIndex)
              ),
            };
          })
          .filter((group) => group.list.length);
        return groups;
      }

      // 顶层扁平 items：按 categoryName / categoryId 分组
      const flatItems = Array.isArray(data.items)
        ? data.items
        : Array.isArray(data.itemList)
          ? data.itemList
          : [];
      if (!flatItems.length) return [];

      const map = {};
      const order = [];
      flatItems.forEach((item, index) => {
        const key =
          item.categoryId ||
          item.categoryName ||
          item.category ||
          item.type ||
          "default";
        if (!map[key]) {
          map[key] = {
            id: item.categoryId || key,
            type:
              item.categoryName ||
              item.category ||
              item.type ||
              "点检项",
            list: [],
          };
          order.push(key);
        }
        map[key].list.push(this.normalizeItem(item, order.indexOf(key), index));
      });
      const groups = order.map((key) => map[key]);
      return groups;
    },

    itemLastTagText(item = {}) {
      if (item.lastStatus === "not_applicable") return "上次不适用";
      if (item.lastStatus === "qualified" || item.lastStatus === "deducted") {
        return "";
      }
      if (item.lastStatus === "unqualified" || !item.lastQualified) {
        return "上次不合格";
      }
      return "";
    },

    normalizeItem(item = {}, categoryIndex = 0, itemIndex = 0) {
      return {
        id: item.id || item.itemId || `item-${categoryIndex}-${itemIndex}`,
        title:
          item.title ||
          item.name ||
          item.itemName ||
          item.checkName ||
          "",
        content:
          item.content ||
          item.description ||
          item.standard ||
          item.remark ||
          item.detail ||
          "",
        score: item.score ?? item.itemScore ?? "",
        lastQualified: item.lastQualified,
        lastStatus: item.lastStatus || "",
        status: LAST_STATUS_ECHO_MAP[item.lastStatus] || "",
        deductReason: "",
        failReason: "",
        images: [],
        raw: item,
      };
    },

    onEmptyClick() {
      if (this.status === "fail") {
        this.fetchTemplate();
      }
    },

    onBack() {
      this.$tab.navigateBack();
    },
    onSelectStatus(item, status) {
      if (status === "deduct") {
        this.openDeductModal(item);
        return;
      }
      if (status === "fail") {

        this.openFailModal(item);
        return;
      }
      if (item.status === status) {
        item.status = "";
        return;
      }
      item.status = status;
      item.deductReason = "";
      item.failReason = "";
    },
    openDeductModal(item) {
      this.currentItem = item;
      this.deductForm = {
        reason: item.deductReason || DEFAULT_DEDUCT_REASON,
      };
      this.deductModalShow = true;
    },
    onConfirmDeduct() {
      const reason = (this.deductForm.reason || "").trim();
      if (!reason) {
        toast("请填写减分原因");
        return;
      }
      if (!this.currentItem) return;

      this.currentItem.status = "deduct";
      this.currentItem.deductReason = reason;
      this.currentItem.failReason = "";
      this.deductModalShow = false;
      this.currentItem = null;
    },
    onCancelDeduct() {
      this.deductModalShow = false;
      this.currentItem = null;
    },
    onOpenLinkItems() {
      if (!this.storeId || !this.currentEquipmentId) {
        toast("请先选择摄像头");
        return;
      }
      this.linkPopupVisible = true;
    },
    async onLinkSaved() {
      this.linkPopupVisible = false;
      this.saveCurrentDraft();
      await this.fetchTemplate();
    },
    openFailModal(item) {
      this.currentItem = item;
      this.failForm = {
        reason: item.failReason || "",
      };
      this.failModalShow = true;
    },
    onConfirmFail() {
      const reason = (this.failForm.reason || "").trim();
      if (!reason) {
        toast("请输入问题描述");
        return;
      }
      if (!this.currentItem) return;

      this.currentItem.status = "fail";
      this.currentItem.failReason = reason;
      this.currentItem.deductReason = "";
      this.failModalShow = false;
      this.currentItem = null;
    },
    onCancelFail() {
      this.failModalShow = false;
      this.currentItem = null;
    },
    onScreenshot(item) {
      if (this.submitting || this.shotUploading) return;
      this.shotTargetItem = item;
      uni.$emit("video::patrol::shotControl");
    },
    previewImage(urls, current) {
      uni.previewImage({
        urls,
        current: urls[current],
      });
    },
    getItemRemark(item = {}) {
      if (item.status === "fail") return item.failReason || "";
      if (item.status === "deduct") return item.deductReason || "";
      return "";
    },

    isRemoteUrl(url = "") {
      return /^https?:\/\//i.test(url);
    },

    isUploadableLocalPath(url = "") {
      if (!url || this.isRemoteUrl(url)) return false;
      // 静态占位图不上传
      if (url.indexOf("/static/") === 0) return false;
      return true;
    },

    /**
     * 解析 /inspection/file/upload 返回的文件地址
     */
    extractUploadUrl(res) {
      const data = res?.data;
      if (typeof data === "string" && data) return data;
      if (data && typeof data === "object") {
        return (
          data.url ||
          data.fileUrl ||
          data.path ||
          data.filePath ||
          data.ossUrl ||
          ""
        );
      }
      return "";
    },

    /**
     * 上传本地图片，返回远端 URL
     * @param {String} filePath
     * @returns {Promise<String>}
     */
    async uploadLocalImage(filePath) {
      if (!this.isUploadableLocalPath(filePath)) {
        throw new Error("invalid_local_path");
      }
      const res = await uploadInspectionFile(filePath);
      const url = this.extractUploadUrl(res);
      if (!url) {
        throw new Error("empty_upload_url");
      }
      return url;
    },

    /**
     * 将点检项图片列表转为可提交的远端 URL
     * 已是 http(s) 的直接保留；本地路径走 /inspection/file/upload
     */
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
        if (!this.isUploadableLocalPath(img)) continue;
        const url = await this.uploadLocalImage(img);
        urls.push(url);
        // 回写远端地址，避免重复上传
        this.$set(list, i, url);
      }
      return urls;
    },

    async buildPayloadFromDraft(draft = {}) {
      const source = draft.items || {};
      const keys = Object.keys(source);
      const items = [];
      for (let i = 0; i < keys.length; i += 1) {
        const item = source[keys[i]];
        if (!item || !item.status) continue;
        const photoUrls = (await this.resolvePhotoUrls(item.images)).filter(
          (url) => url && String(url).trim()
        );
        const row = {
          itemId: String(item.id),
          status: SUBMIT_STATUS_MAP[item.status] || item.status,
        };
        // 分数、分值和统计数由服务端计分，不传入
        const remark = (this.getItemRemark(item) || "").trim();
        if (remark) row.remark = remark;
        if (photoUrls.length) row.photoUrls = photoUrls;
        items.push(row);
      }
      return {
        sessionId: String(this.sessionId),
        storeId: String(this.storeId),
        equipmentId: String(draft.equipmentId),
        type: "remote",
        duration: Math.max(0, Math.floor(Number(draft.duration) || 0)),
        items,
      };
    },

    buildSuccessSummary() {
      const records = [];
      Object.keys(this.cameraDrafts).forEach((id) => {
        const record = this.cameraDrafts[id] && this.cameraDrafts[id].record;
        if (record && record.id) records.push(record);
      });
      const sum = (key) =>
        records.reduce((total, item) => total + Number(item[key] || 0), 0);
      let uncheckedCount = 0;
      Object.keys(this.cameraDrafts).forEach((id) => {
        const items = (this.cameraDrafts[id] && this.cameraDrafts[id].items) || {};
        Object.keys(items).forEach((key) => {
          if (items[key] && !items[key].status) uncheckedCount += 1;
        });
      });
      const first = records[0] || {};
      return {
        id: first.id || "",
        sessionId: first.sessionId || this.sessionId,
        storeId: first.storeId || this.storeId,
        storeName: first.storeName || this.storeName,
        type: "remote",
        score: sum("score"),
        totalScore: sum("totalScore"),
        checkedCount: sum("checkedCount"),
        totalCount: sum("totalCount"),
        uncheckedCount,
        qualifiedCount: sum("qualifiedCount"),
        unqualifiedCount: sum("unqualifiedCount"),
        deductedCount: sum("deductedCount"),
        notApplicableCount: sum("notApplicableCount"),
        duration: Math.max(0, Math.floor(Number(this.patrolDuration) || 0)),
        status: "completed",
      };
    },

    finishRemoteSubmit() {
      const summary = this.buildSuccessSummary();
      this.clearRemoteSession();
      this.resultModalShow = false;
      this.$tab.redirectTo(
        `/pages/patrol/patrol-remote-detail/success/index?data=${encodeURIComponent(
          JSON.stringify(summary)
        )}`
      );
    },

    onSubmit() {
      if (this.submitting) return;
      if (this.fetching || this.status === "loading") {
        toast("模板加载中，请稍候");
        return;
      }
      if (!this.storeId) {
        toast("缺少门店信息");
        return;
      }
      if (!this.currentEquipmentId) {
        toast("请先选择摄像头");
        return;
      }
      if (!isSessionId(this.sessionId)) {
        this.ensureRemoteSession();
      }
      if (!isSessionId(this.sessionId)) {
        toast("巡店会话无效，请重新进入");
        return;
      }
      this.saveCurrentDraft();
      const pending = this.listSubmitDrafts();
      if (!pending.length) {
        const submitted = Object.keys(this.cameraDrafts).some(
          (id) => this.cameraDrafts[id] && this.cameraDrafts[id].submitted
        );
        toast(submitted ? "本次摄像头均已提交" : "无有效点检项，请配置模板");
        return;
      }
      const failWithoutShot = this.countFailWithoutPhoto(pending);
      if (failWithoutShot > 0) {
        toast(`有${failWithoutShot}项不合格未提交截图`);
        return;
      }

      this.updateDuration();
      this.stopDurationTimer();
      this.resultModalShow = true;
    },

    onCloseResultModal() {
      if (this.submitting) return;
      this.resultModalShow = false;
      // 排除结果弹窗停留时长，从冻结的时刻继续计时
      this.patrolStartedAt = Date.now() - this.patrolDuration * 1000;
      this.startDurationTimer();
    },

    async onConfirmSubmit() {
      if (this.submitting) return;
      this.saveCurrentDraft();
      const targets = this.listSubmitDrafts();
      if (!targets.length) {
        const hasSubmitted = Object.keys(this.cameraDrafts).some(
          (id) => this.cameraDrafts[id] && this.cameraDrafts[id].submitted
        );
        if (!hasSubmitted) {
          toast("无有效点检项，请配置模板");
          return;
        }
        this.finishRemoteSubmit();
        return;
      }
      this.submitting = true;
      loading("提交中...");
      try {
        for (let i = 0; i < targets.length; i += 1) {
          const draft = targets[i];
          if (!draft || draft.submitted) continue;
          const itemMap = draft.items || {};
          const hasLocalPhotos = Object.keys(itemMap).some((key) =>
            (itemMap[key].images || []).some((img) => this.isUploadableLocalPath(img))
          );
          loading(
            hasLocalPhotos
              ? `上传图片中（${i + 1}/${targets.length}）...`
              : `提交中（${i + 1}/${targets.length}）...`
          );
          try {
            const payload = await this.buildPayloadFromDraft(draft);
            const res = await submitRemoteInspection(payload);
            this.markCameraSubmitted(draft.equipmentId, res?.data || {});
          } catch (e) {
            if (this.isDuplicateSubmitError(e)) {
              this.markCameraSubmitted(draft.equipmentId, {});
              continue;
            }
            throw e;
          }
        }
        this.finishRemoteSubmit();
      } catch (e) {
        // 已成功的摄像头保留；会话 ID 不变，可再次提交剩余摄像头
        if (
          e &&
          (e.message === "empty_upload_url" || e.message === "invalid_local_path")
        ) {
          toast("图片上传失败，请重试");
        }
      } finally {
        this.submitting = false;
        closeLoading();
      }
    },
  },
};
</script>

<style lang="scss" scoped>
.page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: transparent url("~@/static/images/serve/background.png") center/100% 100%;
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

.body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.video-spacer {
  flex-shrink: 0;
  height: 460rpx;
}

.camera-info-wrapper {
  flex-shrink: 0;
}

.check-scroll {
  flex: 1;
  height: 0;
  padding-bottom: calc(24rpx + 128rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
}
.camera-bar {
  padding: 16rpx 20rpx;
  display: flex;
  align-items: flex-start;
  background: #ffffff;
  // border-radius: 16rpx;
  // border: 2rpx solid rgba(67, 111, 255, 0.35);
  // box-shadow: 0 8rpx 20rpx rgba(67, 111, 255, 0.16);
  box-sizing: border-box;

  &__center {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: flex-start;
  }

  &__badge {
    flex-shrink: 0;
    width: 40rpx;
    height: 40rpx;
    margin-top: 2rpx;
    border-radius: 20rpx;
    background: #436fff;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  &__name {
    flex: 1;
    min-width: 0;
    margin-left: 12rpx;
    font-size: 24rpx;
    font-weight: 500;
    color: #1e2128;
    line-height: 36rpx;
    word-break: break-all;
  }

  &__switch {
    flex-shrink: 0;
    height: 56rpx;
    margin-left: 16rpx;
    padding: 0 20rpx;
    border-radius: 28rpx;
    background: #436fff;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  &__switch-text {
    font-size: 24rpx;
    font-weight: 600;
    color: #ffffff;
    line-height: 34rpx;
    white-space: nowrap;
  }
}

.footer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 20;
  padding: 16rpx 40rpx;
  padding-bottom: calc(16rpx + env(safe-area-inset-bottom));
  background: #ffffff;
  box-shadow: 0 -4rpx 16rpx rgba(30, 33, 40, 0.06);
  box-sizing: border-box;
}

.score-panel {
 
  background: #ffffff;
  padding: 20rpx 28rpx 18rpx;
  box-shadow: 0 4rpx 12rpx rgba(30, 33, 40, 0.08);

  &__summary {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  &__progress {
    display: flex;
    align-items: center;
    white-space: nowrap;
  }

  &__label {
    font-size: 26rpx;
    color: #747b87;
    line-height: 38rpx;

    &--score {
      margin-left: 18rpx;
    }
  }

  &__value {
    margin-left: 6rpx;
    font-size: 27rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 38rpx;
  }

  &__duration {
    margin-top: 14rpx;
    display: flex;
    justify-content: flex-end;
    align-items: center;
  }

  &__duration-label {
    font-size: 24rpx;
    color: #747b87;
    line-height: 34rpx;
  }

  &__duration-value {
    margin-left: 8rpx;
    font-size: 26rpx;
    font-weight: 600;
    color: #343942;
    line-height: 36rpx;
  }
}

.score-bar {
  margin-top: 16rpx;
  height: 10rpx;
  border-radius: 5rpx;
  background: #e6eaf2;
  overflow: hidden;

  &__inner {
    height: 100%;
    border-radius: 5rpx;
    background: #436fff;
  }
}

.score-stats {
  display: flex;
  align-items: center;
  margin-left: 14rpx;
  padding: 5rpx 10rpx;
  border-radius: 18rpx;
  background: #f0f2f7;

  &__item {
    display: flex;
    align-items: center;
    margin-left: 12rpx;

    &:first-child {
      margin-left: 0;
    }

    &--deduct {
      color: #ff9800;
    }

    &--fail {
      color: #ff5778;
    }

    &--pass {
      color: #00b82f;
    }

    &--na {
      color: #505662;
    }
  }

  &__num {
    margin-left: 3rpx;
    font-size: 22rpx;
    font-weight: 600;
    line-height: 30rpx;
  }

  &__label {
    font-size: 22rpx;
    color: inherit;
    line-height: 30rpx;
  }
}

.search-wrapper {
  margin-top: 16rpx;
  padding: 0 24rpx;
  display: flex;
  align-items: center;
}

.search-link {
  flex-shrink: 0;
  margin-left: 16rpx;
  height: 70rpx;
  padding: 0 20rpx;
  border-radius: 16rpx;
  background: #ffffff;
  border: 2rpx solid #436fff;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: center;

  &__text {
    font-size: 26rpx;
    font-weight: 500;
    color: #436fff;
    line-height: 36rpx;
    white-space: nowrap;
  }
}

.search {
  flex: 1;
  min-width: 0;
  padding: 0 30rpx;
  height: 70rpx;
  background: #ffffff;
  border-radius: 16rpx;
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
    height: 88rpx;
    font-size: 28rpx;
    color: #1e2128;
  }

  &__placeholder {
    color: #9aa0aa;
  }
}

.check-list {
  margin-top: 12rpx;
  padding: 0 24rpx 24rpx;
}

.check-group {
  margin-top: 24rpx;

  &__header {
    padding: 0 0 16rpx;
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  &__header-left {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: center;
  }

  &__arrow {
    width: 28rpx;
    height: 28rpx;
    margin-right: 8rpx;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    transition: transform 0.2s ease;

    &--collapsed {
      transform: rotate(-90deg);
    }
  }

  &__title {
    font-size: 30rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 42rpx;
  }

  &__count {
    margin-left: 16rpx;
    font-size: 30rpx;
    font-weight: 600;
    color: #343942;
    line-height: 42rpx;
    flex-shrink: 0;
  }

  &__content {
    display: grid;
    grid-template-rows: 1fr;
    opacity: 1;
    transition:
      grid-template-rows 0.3s ease,
      opacity 0.22s ease;

    &--collapsed {
      grid-template-rows: 0fr;
      opacity: 0;
    }
  }

  &__content-inner {
    min-height: 0;
    overflow: hidden;
    transform: translateY(0);
    transition: transform 0.3s ease;
  }

  &__content--collapsed &__content-inner {
    transform: translateY(-12rpx);
  }
}

.check-card {
  background: #ffffff;
  border-radius: 16rpx;
  padding: 28rpx 24rpx 26rpx;
  margin-bottom: 20rpx;

  &__head {
    display: flex;
    align-items: flex-start;
  }

 
  &__title-wrap {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-wrap: wrap;
    align-items: center;
  }
  
  &__title {
    font-size: 30rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 42rpx;
  }

  &__tag {
    margin-left: 12rpx;
    padding: 2rpx 12rpx;
    border-radius: 26rpx;
    font-size: 22rpx;
    line-height: 32rpx;
    color: #ff5778;
    background: rgba(255, 87, 120, 0.12);
    flex-shrink: 0;

    &--na {
      color: #6b7280;
      background: rgba(154, 160, 170, 0.16);
    }
  }
  &__score {
    margin-left: 16rpx;
    font-size: 28rpx;
    font-weight: 600;
    color: #436fff;
    line-height: 42rpx;
    flex-shrink: 0;
  }

  &__desc {
    display: block;
    margin-top: 8rpx;
    font-size: 26rpx;
    color: #6b7280;
    line-height: 38rpx;
  }

  &__actions {
    margin-top: 20rpx;
    display: flex;
    align-items: center;
  }

  &__extra {
    margin-top: 12rpx;
    padding: 12rpx 16rpx;
    background: #f5f6f8;
    border-radius: 12rpx;
  }

  &__extra-text {
    font-size: 24rpx;
    color: #6b7280;
    line-height: 36rpx;
  }

  &__images {
    margin-top: 16rpx;
    display: flex;
    gap: 16rpx;
  }

  &__image {
    width: 31.5%;
    height: 128rpx;
    border-radius: 8rpx;
    background: #eef0f4;
  }
}

.action-btn {
  flex: 1;
  min-width: 0;
  height: 64rpx;
  padding: 0 8rpx;
  margin-right: 12rpx;
  border-radius: 14rpx;
  background: rgba(67, 111, 255, 0.09);
  display: flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;

  &__text {
    font-size: 25rpx;
    font-weight: 500;
    color: #436fff;
    line-height: 34rpx;
  }

  &--shot {
    flex: 0 0 64rpx;
    width: 64rpx;
    padding: 0;
    margin-right: 0;
    background: #436fff;
  }

  &--active.action-btn--pass {
    background: rgba(0, 186, 173, 0.12);

    .action-btn__text {
      color: #00baad;
      font-weight: 600;
    }
  }

  &--active.action-btn--fail {
    background: rgba(255, 87, 120, 0.12);

    .action-btn__text {
      color: #ff5778;
      font-weight: 600;
    }
  }

  &--active.action-btn--deduct {
    background: rgba(255, 152, 0, 0.12);

    .action-btn__text {
      color: #ff9800;
      font-weight: 600;
    }
  }

  &--active.action-btn--na {
    background: rgba(154, 160, 170, 0.16);

    .action-btn__text {
      color: #6b7280;
      font-weight: 600;
    }
  }
}

.empty {
  padding: 80rpx 0;
  display: flex;
  align-items: center;
  justify-content: center;

  &__text {
    font-size: 28rpx;
    color: #9aa0aa;
  }
}
</style>
