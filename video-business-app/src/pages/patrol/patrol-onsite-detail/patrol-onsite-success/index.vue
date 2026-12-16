<template>
  <view class="page">
    <!-- 提交成功态 -->
    <view v-if="submitted" class="success-page">
      <view class="success-page__content">
        <view class="success-mark">
          <view class="success-mark__icon">
            <view class="success-mark__check" />
          </view>
        </view>

        <text class="success-page__title">巡店提交成功</text>
        <text class="success-page__tip">如需创建整改工单，请前往巡店记录</text>

        <view class="result-card result-card--plain">
          <text class="result-card__title">巡店结果</text>
          <view class="result-card__stats">
            <view class="result-card__stat">
              <text class="result-card__value">
                {{ score }}/{{ totalScore }}
              </text>
              <text class="result-card__label">得分</text>
            </view>
            <view class="result-card__stat">
              <text class="result-card__value">
                {{ checkedCount }}/{{ totalCount }}
              </text>
              <text class="result-card__label">已检查项</text>
            </view>
            <view class="result-card__stat">
              <text class="result-card__value">{{ formattedDuration }}</text>
              <text class="result-card__label">耗时</text>
            </view>
          </view>

          <view class="result-card__divider" />
          <view class="result-card__store">
            <text class="result-card__store-name">{{
              result.storeName || storeName || "—"
            }}</text>
            <text class="result-card__type">现场巡店</text>
          </view>
        </view>

        <view class="success-page__actions">
          <view class="action-button action-button--primary" @click="viewRecords">
            <text>查看巡店记录</text>
          </view>
          <view
            class="action-button action-button--order"
            :class="{ 'action-button--disabled': !canCreateOrder }"
            @click="createOrder"
          >
            <text>{{ createOrderText }}</text>
          </view>
          <view class="action-button action-button--back" @click="backToPatrol">
            <text>返回巡检首页</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 现场确认态 -->
    <template v-else>
      <view class="page-header">
        <view class="header">
          <image
            class="header-back"
            src="/static/images/components/navbar_back.png"
            @click="onBack"
          />
          <text class="header-title">现场巡店确认</text>
        </view>
      </view>

      <scroll-view
        class="content"
        :scroll-y="!signBoardShow"
        :show-scrollbar="false"
      >
        <view class="result-card result-card--confirm">
          <view class="section-heading">
            <view class="section-heading__icon" />
            <text class="section-heading__title">巡店结果</text>
            <text class="section-heading__tag">{{ storeName || "—" }}</text>
          </view>
          <view class="result-card__stats">
            <view class="result-card__stat">
              <text class="result-card__value">
                {{ checkedCount }}/{{ totalCount }}
              </text>
              <text class="result-card__label">已检查项</text>
            </view>
            <view class="result-card__stat">
              <text class="result-card__value">{{ formattedDuration }}</text>
              <text class="result-card__label">耗时</text>
            </view>
          </view>
          <text class="unchecked-tip">
            当前巡店有 {{ uncheckedCount }} 项未检查，未检查项将按合格计分
          </text>
        </view>

        <view class="confirm-section">
          <view class="section-heading section-heading--outside">
            <view class="section-heading__icon" />
            <text class="section-heading__title">现场确认</text>
          </view>

          <view class="confirm-section__body">
            <!-- 店长签名 -->
            <view class="field">
              <view class="sign-card">
                <view class="sign-card__head">
                  <view class="sign-card__title">
                    <view
                      class="field__status"
                      :class="
                        managerSignLocal
                          ? 'field__status--done'
                          : 'field__status--todo'
                      "
                    >
                      <u-icon
                        :name="managerSignLocal ? 'checkmark' : 'close'"
                        color="#ffffff"
                        size="12"
                      />
                    </view>
                    <text class="sign-card__name">店长签名</text>
                  </view>
                  <text
                    v-if="managerSignLocal"
                    class="sign-card__clear"
                    @click="clearManagerSign"
                  >
                    清除
                  </text>
                </view>
                <view class="sign-card__pad" @click="openSignPad('manager')">
                  <image
                    v-if="managerSignLocal"
                    class="sign-card__preview"
                    :src="managerSignLocal"
                    mode="aspectFit"
                  />
                  <view v-else class="sign-card__placeholder">
                    <u-icon name="edit-pen" color="#436fff" size="28" />
                    <text class="sign-card__placeholder-text">点击签名</text>
                  </view>
                </view>
              </view>
            </view>

            <!-- 巡店总结 -->
            <view class="field">
              <view class="field__label-row">
                <text class="field__label">
                  巡店总结
                  <text class="field__required">*</text>
                </text>
              </view>
              <view class="summary-card">
                <textarea
                  class="summary-card__input"
                  v-model="summary"
                  maxlength="500"
                  placeholder="请输入巡店总结 (限500字)"
                  placeholder-class="summary-card__placeholder"
                  :auto-height="false"
                />
                <text class="summary-card__count">{{ summaryLength }}/500</text>
              </view>
            </view>

            <!-- 巡店人签名 -->
            <view class="field">
              <view class="sign-card">
                <view class="sign-card__head">
                  <view class="sign-card__title">
                    <view
                      class="field__status"
                      :class="
                        inspectorSignLocal
                          ? 'field__status--done'
                          : 'field__status--todo'
                      "
                    >
                      <u-icon
                        :name="inspectorSignLocal ? 'checkmark' : 'close'"
                        color="#ffffff"
                        size="12"
                      />
                    </view>
                    <text class="sign-card__name">巡店人签名</text>
                  </view>
                  <text
                    v-if="inspectorSignLocal"
                    class="sign-card__clear"
                    @click="clearInspectorSign"
                  >
                    清除
                  </text>
                </view>
                <view class="sign-card__pad" @click="openSignPad('inspector')">
                  <image
                    v-if="inspectorSignLocal"
                    class="sign-card__preview"
                    :src="inspectorSignLocal"
                    mode="aspectFit"
                  />
                  <view v-else class="sign-card__placeholder">
                    <u-icon name="edit-pen" color="#436fff" size="28" />
                    <text class="sign-card__placeholder-text">点击签名</text>
                  </view>
                </view>
              </view>
            </view>

            <!-- 拍照签退 -->
            <view class="field field--last">
              <view class="field__label-row">
                <view
                  class="field__status"
                  :class="
                    signOutLocal ? 'field__status--done' : 'field__status--todo'
                  "
                >
                  <u-icon
                    :name="signOutLocal ? 'checkmark' : 'close'"
                    color="#ffffff"
                    size="12"
                  />
                </view>
                <text class="field__label">拍照签退</text>
              </view>
              <view class="photo-card" @click="onChooseSignOut">
                <image
                  v-if="signOutLocal"
                  class="photo-card__preview"
                  :src="signOutLocal"
                  mode="aspectFill"
                  @click.stop="onPreviewSignOut"
                />
                <view v-else class="photo-card__placeholder">
                  <u-icon name="camera" color="#c0c4cc" size="40" />
                  <text class="photo-card__placeholder-text">拍照签退</text>
                </view>
              </view>
            </view>
          </view>
        </view>
      </scroll-view>

      <view class="footer">
        <vba-button
          text="确认提交"
          :disabled="!canSubmit || submitting"
          :loading="submitting"
          @click="onConfirmSubmit"
        />
      </view>

      <sign-board
        :show="signBoardShow"
        :title="signBoardTitle"
        @close="onSignBoardClose"
        @confirm="onSignBoardConfirm"
      />
    </template>
  </view>
</template>

<script>
import { submitOnsiteInspection, uploadInspectionFile } from "@/api/patrol";
import { toast, loading, closeLoading } from "@/plugins/message";
import SignBoard from "../components/sign-board/index.vue";

const ONSITE_SIGN_IN_KEY = "patrolOnsiteSignIn";
const ONSITE_DRAFT_KEY = "patrolOnsiteDraft";

const toNumber = (value, fallback = 0) => {
  const number = Number(value);
  return Number.isFinite(number) ? number : fallback;
};

const parseResult = (value) => {
  if (value && typeof value === "object") return value;
  if (typeof value !== "string") return {};
  try {
    return JSON.parse(value);
  } catch (e) {
    return JSON.parse(decodeURIComponent(value));
  }
};

export default {
  name: "PatrolOnsiteConfirm",
  components: {
    SignBoard,
  },
  data() {
    return {
      submitted: false,
      submitting: false,
      leavingToPatrol: false,
      storeName: "",
      draftPayload: null,
      result: {},
      summary: "",
      preview: {
        checkedCount: 0,
        totalCount: 0,
      },
      managerSignLocal: "",
      inspectorSignLocal: "",
      signOutLocal: "",
      signBoardShow: false,
      signTarget: "", // manager | inspector
    };
  },
  computed: {
    score() {
      return toNumber(this.result.score);
    },
    totalScore() {
      return toNumber(this.result.totalScore);
    },
    checkedCount() {
      if (this.submitted) return toNumber(this.result.checkedCount);
      return toNumber(this.preview.checkedCount);
    },
    totalCount() {
      if (this.submitted) return toNumber(this.result.totalCount);
      return toNumber(this.preview.totalCount);
    },
    uncheckedCount() {
      return Math.max(0, this.totalCount - this.checkedCount);
    },
    formattedDuration() {
      const seconds = Math.max(
        0,
        toNumber(this.result.duration ?? this.draftPayload?.duration)
      );
      const hours = Math.floor(seconds / 3600);
      const minutes = Math.floor((seconds % 3600) / 60);
      const remainSeconds = seconds % 60;
      const parts = [minutes, remainSeconds].map((item) =>
        String(item).padStart(2, "0")
      );
      if (hours > 0) parts.unshift(String(hours).padStart(2, "0"));
      return parts.join(":");
    },
    summaryLength() {
      return (this.summary || "").length;
    },
    canSubmit() {
      return !!(
        this.managerSignLocal &&
        this.inspectorSignLocal &&
        this.signOutLocal &&
        (this.summary || "").trim()
      );
    },
    signBoardTitle() {
      return this.signTarget === "inspector" ? "巡店人签名" : "店长签名";
    },
    pendingOrderCount() {
      return Math.max(0, toNumber(this.result.unqualifiedCount));
    },
    canCreateOrder() {
      return this.pendingOrderCount > 0;
    },
    createOrderText() {
      return this.canCreateOrder
        ? `一键创建工单 · ${this.pendingOrderCount}项待创建`
        : "一键创建工单 · 无待创建项";
    },
  },
  onLoad(query = {}) {
    // 兼容：若直接带提交结果 data，进入成功态
    if (query.data) {
      try {
        const data = parseResult(query.data);
        this.result = data && typeof data === "object" ? data : {};
        this.storeName = this.result.storeName || "";
        this.submitted = true;
      } catch (e) {
        toast("巡店结果解析失败");
      }
      return;
    }
    this.loadDraft();
  },
  onBackPress() {
    if (this.signBoardShow) {
      this.onSignBoardClose();
      return true;
    }
    if (this.submitted && !this.leavingToPatrol) {
      this.backToPatrol();
      return true;
    }
    return false;
  },
  methods: {
    loadDraft() {
      let draft = null;
      try {
        draft = uni.getStorageSync(ONSITE_DRAFT_KEY) || null;
      } catch (e) {
        draft = null;
      }
      if (!draft || !draft.payload || typeof draft.payload !== "object") {
        toast("缺少巡店草稿，请重新提交");
        setTimeout(() => {
          this.$tab.navigateBack();
        }, 500);
        return;
      }
      this.draftPayload = draft.payload;
      this.preview =
        draft.preview && typeof draft.preview === "object" ? draft.preview : {};
      this.storeName = draft.storeName || draft.payload.storeName || "";
      this.summary = "";
      this.managerSignLocal = draft.payload.storeManagerSignUrl || "";
      this.inspectorSignLocal = draft.payload.inspectorSignUrl || "";
      this.signOutLocal = draft.payload.signOutPhotoUrl || "";
    },

    onBack() {
      this.$tab.navigateBack();
    },

    isRemoteUrl(url = "") {
      return /^https?:\/\//i.test(url);
    },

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

    async uploadLocalFile(filePath) {
      if (this.isRemoteUrl(filePath)) return filePath;
      if (!filePath) throw new Error("invalid_local_path");
      const res = await uploadInspectionFile(filePath);
      const url = this.extractUploadUrl(res);
      if (!url) throw new Error("empty_upload_url");
      return url;
    },

    openSignPad(target) {
      if (this.submitting) return;
      this.signTarget = target;
      this.signBoardShow = true;
    },

    onSignBoardClose() {
      this.signBoardShow = false;
      this.signTarget = "";
    },

    onSignBoardConfirm({ path } = {}) {
      if (!path) return;
      if (this.signTarget === "inspector") {
        this.inspectorSignLocal = path;
      } else {
        this.managerSignLocal = path;
      }
      this.signBoardShow = false;
      this.signTarget = "";
    },

    clearManagerSign() {
      this.managerSignLocal = "";
    },

    clearInspectorSign() {
      this.inspectorSignLocal = "";
    },

    onChooseSignOut() {
      if (this.submitting) return;
      uni.chooseImage({
        count: 1,
        sizeType: ["compressed"],
        sourceType: ["camera", "album"],
        success: (res) => {
          const path = (res && res.tempFilePaths && res.tempFilePaths[0]) || "";
          if (!path) return;
          this.signOutLocal = path;
        },
      });
    },

    onPreviewSignOut() {
      if (!this.signOutLocal) return;
      uni.previewImage({
        urls: [this.signOutLocal],
        current: this.signOutLocal,
      });
    },

    validateBeforeSubmit() {
      if (!this.draftPayload) {
        toast("缺少巡店草稿");
        return false;
      }
      if (!/^[1-9]\d*$/.test(String(this.draftPayload.sessionId || ""))) {
        toast("巡店会话无效，请重新签到");
        return false;
      }
      if (!(this.draftPayload.signInPhotoUrl || "").trim()) {
        toast("请先完成签到");
        return false;
      }
      if (!(this.summary || "").trim()) {
        toast("请填写巡店总结");
        return false;
      }
      if (!this.managerSignLocal) {
        toast("请完成店长签名");
        return false;
      }
      if (!this.inspectorSignLocal) {
        toast("请完成巡店人签名");
        return false;
      }
      if (!this.signOutLocal) {
        toast("请拍照签退");
        return false;
      }
      return true;
    },

    clearLocalCaches() {
      try {
        uni.removeStorageSync(ONSITE_SIGN_IN_KEY);
      } catch (e) {
        // ignore
      }
      try {
        uni.removeStorageSync(ONSITE_DRAFT_KEY);
      } catch (e) {
        // ignore
      }
    },

    async onConfirmSubmit() {
      if (this.submitting) return;
      if (!this.validateBeforeSubmit()) return;

      this.submitting = true;
      loading("上传确认资料...");
      try {
        const [storeManagerSignUrl, inspectorSignUrl, signOutPhotoUrl] =
          await Promise.all([
            this.uploadLocalFile(this.managerSignLocal),
            this.uploadLocalFile(this.inspectorSignLocal),
            this.uploadLocalFile(this.signOutLocal),
          ]);

        loading("提交中...");
        const base = this.draftPayload || {};
        const payload = {
          sessionId: String(base.sessionId),
          storeId: String(base.storeId || ""),
          type: "onsite",
          duration: Math.max(0, Math.floor(Number(base.duration) || 0)),
          summary: (this.summary || "").trim().slice(0, 500),
          signInPhotoUrl: base.signInPhotoUrl,
          signOutPhotoUrl,
          storeManagerSignUrl,
          inspectorSignUrl,
          items: Array.isArray(base.items) ? base.items : [],
        };

        const res = await submitOnsiteInspection(payload);
        this.clearLocalCaches();
        this.result = {
          ...(res?.data || {}),
          storeName:
            (res?.data && res.data.storeName) || this.storeName || "",
          type: "onsite",
        };
        this.submitted = true;
        toast("提交成功");
      } catch (e) {
        if (
          e &&
          (e.message === "empty_upload_url" || e.message === "invalid_local_path")
        ) {
          toast("资料上传失败，请重试");
        }
      } finally {
        this.submitting = false;
        closeLoading();
      }
    },

    viewRecords() {
      const id = encodeURIComponent(this.result.id || "");
      this.$tab.redirectTo(
        `/pages/patrol/patrol-records-detail/index?id=${id}`
      );
    },

    createOrder() {
      if (!this.canCreateOrder) return;
      const id = encodeURIComponent(this.result.id || "");
      this.$tab.redirectTo(
        `/pages/patrol/patrol-records-detail/index?id=${id}`
      );
    },

    backToPatrol() {
      if (this.leavingToPatrol) return;
      // navigateBack 会再次触发 onBackPress，需用标记放行，避免递归导致导航被取消
      this.leavingToPatrol = true;
      this.$tab.backTo("/pages/patrol/index").catch(() => {
        this.leavingToPatrol = false;
        this.$tab.reLaunch("/pages/patrol/index");
      });
    },
  },
};
</script>

<style lang="scss" scoped>
.page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f5f7f9;
  overflow: hidden;
}

.page-header {
  flex-shrink: 0;
  background: #ffffff;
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
  text-align: center;
}

.content {
  flex: 1;
  height: 0;
  padding: 24rpx 32rpx;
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

.result-card {
  padding: 28rpx 24rpx 8rpx;
  background: #ffffff;
  border-radius: 16rpx;
  box-shadow: 0 4rpx 12rpx rgba(30, 33, 40, 0.06);
  box-sizing: border-box;

  &--plain {
    margin-top: 72rpx;
    padding: 0 12rpx;
    background: transparent;
    box-shadow: none;
  }

  &--confirm {
    padding: 24rpx 24rpx 28rpx;
    box-shadow: none;

    .result-card__stats {
      margin-top: 20rpx;
    }
  }

  &__title {
    display: block;
    color: #1e2128;
    font-size: 30rpx;
    font-weight: 600;
    line-height: 44rpx;
  }

  &__stats {
    margin-top: 28rpx;
    display: flex;
  }

  &__stat {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
  }

  &__value {
    color: #436fff;
    font-size: 40rpx;
    font-weight: 500;
    line-height: 54rpx;
  }

  &__label {
    margin-top: 6rpx;
    color: #8a9099;
    font-size: 24rpx;
    line-height: 34rpx;
  }

  &__divider {
    height: 2rpx;
    margin-top: 28rpx;
    background: #eef0f3;
  }

  &__store {
    min-height: 88rpx;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 24rpx;
  }

  &__store-name,
  &__type {
    color: #747b87;
    font-size: 26rpx;
    line-height: 38rpx;
  }

  &__store-name {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.section-heading {
  display: flex;
  align-items: center;

  &--outside {
    height: 44rpx;
    padding: 0 4rpx;
  }

  &__icon {
    width: 6rpx;
    height: 28rpx;
    margin-right: 12rpx;
    border-radius: 3rpx;
    background: #436fff;
  }

  &__title {
    color: #1e2128;
    font-size: 30rpx;
    font-weight: 600;
    line-height: 44rpx;
  }

  &__tag {
    max-width: 360rpx;
    margin-left: auto;
    padding: 4rpx 14rpx;
    overflow: hidden;
    border: 2rpx solid #436fff;
    border-radius: 22rpx;
    color: #436fff;
    font-size: 22rpx;
    line-height: 28rpx;
    text-overflow: ellipsis;
    white-space: nowrap;
    box-sizing: border-box;
  }
}

.confirm-section {
  margin-top: 24rpx;
  box-sizing: border-box;

  &__body {
    margin-top: 16rpx;
    padding: 2rpx 24rpx 8rpx;
    background: #ffffff;
    border-radius: 16rpx;
    box-sizing: border-box;
  }
}

.field {
  margin-top: 28rpx;

  &--last {
    padding-bottom: 24rpx;
  }

  &__label-row {
    display: flex;
    align-items: center;
    margin-bottom: 16rpx;
  }

  &__status {
    width: 28rpx;
    height: 28rpx;
    margin-right: 8rpx;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;

    &--todo {
      background: #436fff;
    }

    &--done {
      background: #436fff;
    }
  }

  &__label {
    font-size: 28rpx;
    color: #1e2128;
    line-height: 40rpx;
  }

  &__required {
    color: #ff5778;
  }
}

.unchecked-tip {
  display: block;
  margin-top: 20rpx;
  font-size: 24rpx;
  color: #ff5778;
  line-height: 34rpx;
}

.sign-card {
  padding: 0;
  box-sizing: border-box;

  &__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 16rpx;
  }

  &__title {
    display: flex;
    align-items: center;
  }

  &__name {
    font-size: 28rpx;
    color: #1e2128;
    line-height: 40rpx;
  }

  &__clear {
    font-size: 26rpx;
    color: #436fff;
    line-height: 36rpx;
  }

  &__pad {
    height: 220rpx;
    border: 2rpx dashed #d9dce2;
    border-radius: 12rpx;
    background: #fafbfc;
    overflow: hidden;
    box-sizing: border-box;
  }

  &__preview {
    width: 100%;
    height: 100%;
  }

  &__placeholder {
    height: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
  }

  &__placeholder-text {
    margin-top: 12rpx;
    font-size: 26rpx;
    color: #9aa0aa;
    line-height: 36rpx;
  }
}

.summary-card {
  position: relative;
  padding: 20rpx 20rpx 48rpx;
  border: 2rpx solid #eef0f3;
  border-radius: 12rpx;
  background: #ffffff;
  box-sizing: border-box;

  &__input {
    width: 100%;
    min-height: 160rpx;
    font-size: 28rpx;
    color: #1e2128;
    line-height: 40rpx;
  }

  &__placeholder {
    color: #9aa0aa;
    font-size: 28rpx;
  }

  &__count {
    position: absolute;
    right: 20rpx;
    bottom: 12rpx;
    font-size: 22rpx;
    color: #9aa0aa;
    line-height: 32rpx;
  }
}

.photo-card {
  height: 280rpx;
  border: 2rpx dashed #d9dce2;
  border-radius: 12rpx;
  background: #fafbfc;
  overflow: hidden;
  box-sizing: border-box;

  &__preview {
    width: 100%;
    height: 100%;
  }

  &__placeholder {
    height: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
  }

  &__placeholder-text {
    margin-top: 12rpx;
    font-size: 26rpx;
    color: #9aa0aa;
    line-height: 36rpx;
  }
}

.success-page {
  flex: 1;
  min-height: 0;
  padding: 56rpx 28rpx calc(48rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
  background: #ffffff;
  overflow-y: auto;

  &__content {
    width: 100%;
    max-width: 686rpx;
    margin: 0 auto;
  }

  &__title,
  &__tip {
    display: block;
    text-align: center;
  }

  &__title {
    margin-top: 32rpx;
    color: #1e2128;
    font-size: 38rpx;
    font-weight: 600;
    line-height: 54rpx;
  }

  &__tip {
    margin-top: 12rpx;
    color: #8a9099;
    font-size: 26rpx;
    line-height: 38rpx;
  }

  &__actions {
    margin-top: 64rpx;
  }
}

.success-mark {
  width: 112rpx;
  height: 112rpx;
  margin: 0 auto;
  border-radius: 50%;
  background: rgba(0, 186, 173, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;

  &__icon {
    width: 56rpx;
    height: 56rpx;
    border-radius: 10rpx;
    background: #00baad;
    box-shadow: 0 6rpx 14rpx rgba(0, 186, 173, 0.24);
    display: flex;
    align-items: center;
    justify-content: center;
  }

  &__check {
    width: 28rpx;
    height: 14rpx;
    margin-top: -6rpx;
    border-left: 6rpx solid #ffffff;
    border-bottom: 6rpx solid #ffffff;
    transform: rotate(-45deg);
  }
}

.action-button {
  width: 100%;
  height: 88rpx;
  margin-top: 22rpx;
  border-radius: 44rpx;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30rpx;
  font-weight: 600;

  &--primary {
    margin-top: 0;
    color: #ffffff;
    background: #436fff;
  }

  &--order {
    color: #436fff;
    border: 2rpx solid #436fff;
    background: #ffffff;
  }

  &--back {
    color: #4c505c;
    border: 2rpx solid #d9dce2;
    background: #ffffff;
  }

  &--disabled {
    color: #c5c8ce;
    border-color: #e5e7eb;
    background: #fafafa;
  }
}
</style>
