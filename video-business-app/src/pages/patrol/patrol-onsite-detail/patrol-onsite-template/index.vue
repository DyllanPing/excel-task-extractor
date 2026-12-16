<template>
    <view class="page">
      <view class="page-header">
      <view class="header">
          <image
            class="header-back"
            src="/static/images/components/navbar_back.png"
            @click="onBack"
          />
          <text class="header-title">{{ templateName }}</text>
          <view
            class="header-create"
            @click="onSubmit"
          >
            <text>提交</text>
          </view>
        </view>
        </view>
      <view class="content">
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
  
      </view>
    </view>
  </template>
  
  <script>
  import {
    getOnsiteTemplate,
    uploadInspectionFile,
  } from "@/api/patrol";
  import { createInspectionSessionId } from "@/utils/common";
  import { toast, loading, closeLoading } from "@/plugins/message";
  import DeductPopup from "../components/deduct-popup/index.vue";
  import FailPopup from "../components/fail-popup/index.vue";
  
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

  const ONSITE_SIGN_IN_KEY = "patrolOnsiteSignIn";
  const ONSITE_DRAFT_KEY = "patrolOnsiteDraft";
  const DEFAULT_DEDUCT_REASON = "未达到合格标准";

  function isSessionId(value) {
    return /^[1-9]\d*$/.test(String(value || ""));
  }
  
  export default {
    name: "PatrolOnsiteTemplate",
    components: {
      DeductPopup,
      FailPopup,
    },
    data() {
      return {
        storeId: "",
        storeName: "",
        sessionId: "",
        templateId: "",
        templateName: "",
        keyword: "",
        actionOptions: ACTION_OPTIONS,
        deductModalShow: false,
        failModalShow: false,
        currentItem: null,
        deductForm: {
          reason: "",
        },
        failForm: {
          reason: "",
        },
        checkGroups: [],
        // groupId -> true 表示折叠
        collapsedGroups: {},
        // idle | loading | success | fail
        status: "idle",
        fetching: false,
        submitting: false,
        patrolStartedAt: 0,
        patrolDuration: 0,
        durationTimer: null,
        // 现场巡店额外字段（签到页写入缓存）
        signInPhotoUrl: null,
        signOutPhotoUrl: null,
        storeManagerSignUrl: null,
        inspectorSignUrl: null,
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
    },
    onLoad(query = {}) {
      this.patrolStartedAt = Date.now();
      this.startDurationTimer();
      this.storeId = query.storeId || "";
      this.storeName = query.storeName
        ? decodeURIComponent(query.storeName)
        : "";
      this.resetPatrolMemory();
      this.restoreOnsiteExtras(query);
      if (!this.storeId) {
        toast("缺少门店信息");
        return;
      }
      this.fetchTemplate();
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
    },
    methods: {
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
      /**
       * 进入页面时丢掉上次巡店草稿。检查结果只留在当前页，不从本地恢复。
       */
      resetPatrolMemory() {
        this.checkGroups = [];
        this.collapsedGroups = {};
        this.keyword = "";
        this.signOutPhotoUrl = null;
        this.storeManagerSignUrl = null;
        this.inspectorSignUrl = null;
        try {
          uni.removeStorageSync(ONSITE_DRAFT_KEY);
        } catch (e) {
          // 旧草稿清不掉也不恢复
        }
      },
      /**
       * 只接手本次签到写入的照片和会话，不恢复上一次巡店填写结果
       */
      restoreOnsiteExtras(query = {}) {
        let cache = {};
        try {
          cache = uni.getStorageSync(ONSITE_SIGN_IN_KEY) || {};
        } catch (e) {
          cache = {};
        }
        const sameStore =
          !cache.storeId || String(cache.storeId) === String(this.storeId);
        this.signInPhotoUrl =
          query.signInPhotoUrl ||
          (sameStore ? cache.signInPhotoUrl : null) ||
          null;
        const cachedSessionId = sameStore ? cache.sessionId : "";
        if (isSessionId(cachedSessionId)) {
          this.sessionId = String(cachedSessionId);
        } else if (this.storeId) {
          this.sessionId = createInspectionSessionId();
        }
      },

      async fetchTemplate() {
        if (this.fetching || !this.storeId) return;
        this.fetching = true;
        this.status = "loading";
        loading("加载模板...");
        try {
          const res = await getOnsiteTemplate({ storeId: this.storeId });
          const data = res?.data || {};
          this.templateId = data.id || data.templateId || "";
          this.checkGroups = this.normalizeTemplate(data);
          this.collapsedGroups = {};
          this.templateName = data.name || data.templateName;
          this.status = "success";
        } catch (e) {
          this.checkGroups = [];
          this.collapsedGroups = {};
          this.status = "fail";
        } finally {
          this.fetching = false;
          closeLoading();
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
        if (this.submitting) return;
        uni.chooseImage({
          count: 1,
          sizeType: ["compressed"],
          sourceType: ["camera", "album"],
          success: async (res) => {
            console.log("chooseImage success", res); 
            
            const path = (res.tempFilePaths && res.tempFilePaths[0]) || "";
            if (!path) return;
            if (!item.images) {
              this.$set(item, "images", []);
            }
            loading("上传中...");
            try {
              const url = await this.uploadLocalImage(path);
              item.images.push(url);
              toast("照片已添加");
            } catch (e) {
              // code 500/401 已由 request 处理；空 URL 等本地异常再提示
              if (e && (e.message === "empty_upload_url" || e.message === "invalid_local_path")) {
                toast("图片上传失败");
              }
            } finally {
              closeLoading();
            }
          },
        });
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
  
      buildResultPreview() {
        const checkedCount = this.flatItems.filter((item) => item.status).length;
        return {
          checkedCount,
          totalCount: this.flatItems.length,
        };
      },

      async buildSubmitPayload() {
        const items = [];
        for (let i = 0; i < this.flatItems.length; i += 1) {
          const item = this.flatItems[i];
          if (!item.status) continue;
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
          type: "onsite",
          duration: Math.max(0, Math.floor(Number(this.patrolDuration) || 0)),
          summary: "",
          signInPhotoUrl: this.signInPhotoUrl || "",
          items,
        };
      },
  
      onSubmit() {
        if (this.submitting) return;
        if (!this.storeId) {
          toast("缺少门店信息");
          return;
        }
        if (!isSessionId(this.sessionId)) {
          toast("巡店会话无效，请重新签到");
          return;
        }
        if (!this.signInPhotoUrl) {
          toast("请先完成签到");
          return;
        }
        if (!this.flatItems.length) {
          toast("无有效点检项，请配置企业当前模板");
          return;
        }

        const failWithoutShot = this.flatItems.filter(
          (item) => item.status === "fail" && !(item.images && item.images.length)
        );
        if (failWithoutShot.length > 0) {
          toast(`有${failWithoutShot.length}项不合格未提交图片`);
          return;
        }

        this.updateDuration();
        this.onConfirmSubmit();
      },

      async onConfirmSubmit() {
        if (this.submitting) return;
        this.submitting = true;
        const hasLocalPhotos = this.flatItems.some((item) =>
          (item.images || []).some((img) => this.isUploadableLocalPath(img))
        );
        loading(hasLocalPhotos ? "上传图片中..." : "生成确认单...");
        try {
          const payload = await this.buildSubmitPayload();
          uni.setStorageSync(ONSITE_DRAFT_KEY, {
            storeId: this.storeId,
            storeName: this.storeName,
            payload,
            preview: this.buildResultPreview(),
            savedAt: Date.now(),
          });
          this.$tab.navigateTo(
            "/pages/patrol/patrol-onsite-detail/patrol-onsite-success/index"
          );
        } catch (e) {
          // code 500/401 已由 request 处理；上传失败补本地提示
          if (e && (e.message === "empty_upload_url" || e.message === "invalid_local_path")) {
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
  
  .content {
    flex: 1;
    min-height: 0;
    height: 0;
    display: flex;
    flex-direction: column;
    box-sizing: border-box;
  }

  .check-scroll {
    flex: 1;
    height: 0;
    padding-bottom: calc(24rpx + 128rpx + env(safe-area-inset-bottom));
    box-sizing: border-box;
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
  
  .search-wrapper{
    padding: 0 24rpx;
  }
  
  .search {
    margin-top: 24rpx;
    padding: 0 30rpx;
    height: 88rpx;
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
  