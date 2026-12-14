<template>
  <view>
    <u-popup
      :show="visible"
      mode="center"
      round="16"
      :closeOnClickOverlay="false"
      @close="handleCancel"
    >
      <view class="order-create" @touchmove.stop>
        <view class="order-create__header">
          <text class="order-create__title">新增工单</text>
          <view class="order-create__close" @click="handleCancel">
            <u-icon name="close" size="18" color="#8a9099" />
          </view>
        </view>

        <scroll-view class="order-create__body" scroll-y :show-scrollbar="false">
          <view class="form-field">
            <view class="form-field__label-row">
              <text class="form-field__required">*</text>
              <text class="form-field__label">门店</text>
            </view>
            <view class="select-field" @click="openPicker('store')">
              <text
                class="select-field__text"
                :class="{ 'select-field__text--placeholder': !form.storeId }"
              >
                {{ selectedStoreName || "请选择门店" }}
              </text>
              <u-icon name="arrow-down" size="14" color="#c0c4cc" />
            </view>
          </view>

          <view class="form-field">
            <view class="form-field__label-row">
              <text class="form-field__required">*</text>
              <text class="form-field__label">问题分类</text>
            </view>
            <view class="select-field" @click="openPicker('category')">
              <text
                class="select-field__text"
                :class="{ 'select-field__text--placeholder': !form.category }"
              >
                {{ form.category || "请选择" }}
              </text>
              <u-icon name="arrow-down" size="14" color="#c0c4cc" />
            </view>
          </view>

          <view class="form-field">
            <view class="form-field__label-row">
              <text class="form-field__required">*</text>
              <text class="form-field__label">严重程度</text>
            </view>
            <view class="severity-group">
              <view
                v-for="item in severityOptions"
                :key="item.value"
                class="severity-item"
                :class="{
                  'severity-item--active': form.severity === item.value,
                  ['severity-item--' + item.value]: true,
                }"
                @click="form.severity = item.value"
              >
                <text>{{ item.label }}</text>
              </view>
            </view>
          </view>

          <view class="form-field">
            <view class="form-field__label-row">
              <text class="form-field__required">*</text>
              <text class="form-field__label">问题描述</text>
              <text class="form-field__count">{{ form.description.length }}/200</text>
            </view>
            <textarea
              :value="form.description"
              class="form-textarea"
              maxlength="200"
              placeholder="请描述具体问题"
              placeholder-class="form-placeholder"
              @input="onDescriptionInput"
            />
          </view>

          <view class="form-field">
            <view class="form-field__label-row">
              <text class="form-field__label">整改要求</text>
              <text class="form-field__count">{{ form.requirement.length }}/200</text>
            </view>
            <textarea
              :value="form.requirement"
              class="form-textarea form-textarea--sm"
              maxlength="200"
              placeholder="请输入整改要求（选填）"
              placeholder-class="form-placeholder"
              @input="onRequirementInput"
            />
          </view>

          <view class="form-field">
            <view class="form-field__label-row">
              <text class="form-field__required">*</text>
              <text class="form-field__label">处理时限(小时)</text>
            </view>
            <input
              :value="form.deadlineHours"
              class="form-input"
              type="number"
              placeholder="请输入处理时限"
              placeholder-class="form-placeholder"
              @input="onDeadlineHoursInput"
            />
          </view>

          <view v-if="normalizedAssignees.length" class="form-field">
            <view class="form-field__label-row">
              <text class="form-field__required">*</text>
              <text class="form-field__label">责任人</text>
            </view>
            <view class="select-field" @click="openPicker('assignee')">
              <text
                class="select-field__text"
                :class="{ 'select-field__text--placeholder': !form.assigneeId }"
              >
                {{ selectedAssigneeName || "请选择责任人" }}
              </text>
              <u-icon name="arrow-down" size="14" color="#c0c4cc" />
            </view>
          </view>

          <view class="form-field form-field--last">
            <view class="form-field__label-row">
              <text class="form-field__label">照片上传</text>
              <text class="form-field__count">{{ form.images.length }}/{{ maxImageCount }}</text>
            </view>
            <view v-if="form.images.length" class="photo-list">
              <view
                v-for="(image, index) in form.images"
                :key="'order-img-' + index"
                class="photo-item"
              >
                <image
                  class="photo-item__img"
                  :src="image"
                  mode="aspectFill"
                  @click="previewImages(index)"
                />
                <view class="photo-item__remove" @click.stop="removeImage(index)">
                  <u-icon name="close" size="10" color="#ffffff" />
                </view>
              </view>
              <view
                v-if="form.images.length < maxImageCount"
                class="photo-item photo-item--add"
                @click="chooseImages"
              >
                <u-icon name="camera" color="#c0c4cc" :size="28" />
                <text class="photo-item__add-text">拍照/上传</text>
              </view>
            </view>
            <view v-else class="photo-uploader" @click="chooseImages">
              <u-icon name="camera" color="#c0c4cc" :size="36" />
              <text class="photo-uploader__text">拍照/上传</text>
            </view>
          </view>
        </scroll-view>

        <view class="order-create__footer">
          <view
            class="order-create__btn order-create__btn--cancel"
            @click="handleCancel"
          >
            <text>取消</text>
          </view>
          <view
            class="order-create__btn order-create__btn--submit"
            :class="{ 'order-create__btn--disabled': submitting }"
            @click="handleSubmit"
          >
            <text>{{ submitting ? "提交中..." : "提交" }}</text>
          </view>
        </view>
      </view>
    </u-popup>

    <u-picker
      :show="pickerVisible"
      :columns="[currentOptions]"
      keyName="label"
      @confirm="handlePickerConfirm"
      @cancel="pickerVisible = false"
    />
  </view>
</template>

<script>
import { getCurrentCategories } from "@/api/patrol";
import { toast } from "@/plugins/message";

const DEFAULT_SEVERITIES = [
  { label: "轻微", value: "minor" },
  { label: "一般", value: "general" },
  { label: "严重", value: "serious" },
];

export default {
  name: "OrderCreate",
  props: {
    value: {
      type: Boolean,
      default: false,
    },
    show: {
      type: Boolean,
      default: null,
    },
    storeOptions: {
      type: Array,
      default: () => [],
    },
    severityOptions: {
      type: Array,
      default: () => DEFAULT_SEVERITIES,
    },
    assigneeOptions: {
      type: Array,
      default: () => [],
    },
    /** 关联巡店记录（可选） */
    inspectionRecordId: {
      type: [String, Number],
      default: "",
    },
    inspectionRecordItemId: {
      type: [String, Number],
      default: "",
    },
    maxImageCount: {
      type: Number,
      default: 9,
    },
  },
  data() {
    return {
      pickerVisible: false,
      pickerType: "store",
      submitting: false,
      categoryLoading: false,
      categoryOptions: [],
      form: this.createDefaultForm(),
    };
  },
  computed: {
    visible() {
      return this.show === null ? this.value : this.show;
    },
    normalizedStores() {
      return this.normalizeOptions(this.storeOptions);
    },
    normalizedCategories() {
      // 分类接口直接取 name，展示与提交都用 name
      return (this.categoryOptions || [])
        .map((item) => {
          const name =
            typeof item === "string"
              ? item
              : (item && (item.name || item.label)) || "";
          return name ? { label: name, value: name } : null;
        })
        .filter(Boolean);
    },
    normalizedAssignees() {
      return this.normalizeOptions(this.assigneeOptions);
    },
    currentOptions() {
      const optionMap = {
        store: this.normalizedStores,
        category: this.normalizedCategories,
        assignee: this.normalizedAssignees,
      };
      return optionMap[this.pickerType] || [];
    },
    selectedStoreName() {
      return this.getOptionLabel(this.normalizedStores, this.form.storeId);
    },
    selectedAssigneeName() {
      return this.getOptionLabel(this.normalizedAssignees, this.form.assigneeId);
    },
  },
  watch: {
    visible(val) {
      if (val) {
        this.submitting = false;
        this.fetchCategories();
      }
    },
  },
  methods: {
    createDefaultForm() {
      return {
        storeId: "",
        category: "",
        severity: "general",
        description: "",
        requirement: "",
        deadlineHours: "48",
        assigneeId: "",
        images: [],
      };
    },
    async fetchCategories() {
      if (this.categoryLoading) return;
      this.categoryLoading = true;
      try {
        const res = await getCurrentCategories();
        const list = Array.isArray(res?.data)
          ? res.data
          : Array.isArray(res?.data?.list)
            ? res.data.list
            : [];
        this.categoryOptions = list;
      } catch (e) {
        this.categoryOptions = [];
      } finally {
        this.categoryLoading = false;
      }
    },
    normalizeOptions(options) {
      return (options || []).map((item) => {
        if (typeof item === "string") {
          return { label: item, value: item };
        }
        return {
          ...item,
          label: item.label || item.name || "",
          value: item.value !== undefined ? item.value : item.id,
        };
      });
    },
    getOptionLabel(options, value) {
      const target = options.find(
        (item) => String(item.value) === String(value)
      );
      return target ? target.label : "";
    },
    onDescriptionInput(e) {
      this.form.description = (e && e.detail && e.detail.value) || "";
    },
    onRequirementInput(e) {
      this.form.requirement = (e && e.detail && e.detail.value) || "";
    },
    onDeadlineHoursInput(e) {
      this.form.deadlineHours = (e && e.detail && e.detail.value) || "";
    },
    openPicker(type) {
      if (type === "store" && !this.normalizedStores.length) {
        toast("暂无可选门店");
        return;
      }
      if (type === "category") {
        if (this.categoryLoading) {
          toast("分类加载中...");
          return;
        }
        if (!this.normalizedCategories.length) {
          toast("暂无可选问题分类");
          return;
        }
      }
      if (type === "assignee" && !this.normalizedAssignees.length) {
        toast("暂无可选责任人");
        return;
      }
      this.pickerType = type;
      this.pickerVisible = true;
    },
    handlePickerConfirm(event) {
      const selected = event.value && event.value[0];
      if (!selected) return;
      const fieldMap = {
        store: "storeId",
        category: "category",
        assignee: "assigneeId",
      };
      this.form[fieldMap[this.pickerType]] = selected.value;
      this.pickerVisible = false;
    },
    chooseImages() {
      const remainCount = this.maxImageCount - this.form.images.length;
      if (remainCount <= 0) {
        toast(`最多上传${this.maxImageCount}张图片`);
        return;
      }
      uni.chooseImage({
        count: remainCount,
        sizeType: ["compressed"],
        sourceType: ["album", "camera"],
        success: ({ tempFilePaths }) => {
          const paths = tempFilePaths || [];
          if (!paths.length) return;
          this.form.images = this.form.images
            .concat(paths)
            .slice(0, this.maxImageCount);
        },
      });
    },
    removeImage(index) {
      this.form.images.splice(index, 1);
    },
    previewImages(current) {
      if (!this.form.images.length) return;
      uni.previewImage({
        urls: this.form.images,
        current: this.form.images[current] || this.form.images[0],
      });
    },
    close() {
      this.$emit("input", false);
      this.$emit("update:show", false);
    },
    handleCancel() {
      if (this.submitting) return;
      this.reset();
      this.close();
      this.$emit("cancel");
    },
    validate() {
      if (!this.form.storeId) {
        toast("请选择门店");
        return false;
      }
      if (!this.form.category) {
        toast("请选择问题分类");
        return false;
      }
      if (!this.form.severity) {
        toast("请选择严重程度");
        return false;
      }
      const description = (this.form.description || "").trim();
      if (!description) {
        toast("请输入问题描述");
        return false;
      }
      const hours = Number(this.form.deadlineHours);
      if (!this.form.deadlineHours || Number.isNaN(hours) || hours <= 0) {
        toast("请输入有效的处理时限");
        return false;
      }
      if (this.normalizedAssignees.length && !this.form.assigneeId) {
        toast("请选择责任人");
        return false;
      }
      return true;
    },
    pad2(n) {
      return n < 10 ? `0${n}` : `${n}`;
    },
    formatDeadline(hours) {
      const date = new Date(Date.now() + Number(hours) * 3600000);
      return `${date.getFullYear()}-${this.pad2(date.getMonth() + 1)}-${this.pad2(
        date.getDate()
      )} ${this.pad2(date.getHours())}:${this.pad2(date.getMinutes())}:${this.pad2(
        date.getSeconds()
      )}`;
    },
    buildPayload() {
      const payload = {
        storeId: String(this.form.storeId),
        category: this.form.category,
        severity: this.form.severity,
        description: (this.form.description || "").trim(),
        requirement: (this.form.requirement || "").trim(),
        deadline: this.formatDeadline(this.form.deadlineHours),
        photoUrls: [],
        images: [...this.form.images],
      };
      if (this.form.assigneeId) {
        payload.assigneeId = String(this.form.assigneeId);
      }
      if (this.inspectionRecordId) {
        payload.inspectionRecordId = String(this.inspectionRecordId);
      }
      if (this.inspectionRecordItemId) {
        payload.inspectionRecordItemId = String(this.inspectionRecordItemId);
      }
      return payload;
    },
    handleSubmit() {
      if (this.submitting) return;
      if (!this.validate()) return;
      this.$emit("submit", this.buildPayload());
    },
    setSubmitting(val) {
      this.submitting = !!val;
    },
    reset() {
      this.form = this.createDefaultForm();
      this.submitting = false;
      this.pickerVisible = false;
      this.categoryOptions = [];
    },
  },
};
</script>

<style lang="scss" scoped>
.order-create {
  width: 686rpx;
  max-height: calc(100vh - 160rpx);
  background: #ffffff;
  border-radius: 16rpx;
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
  overflow: hidden;

  &__header {
    position: relative;
    height: 96rpx;
    padding: 0 32rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }

  &__title {
    font-size: 32rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 44rpx;
  }

  &__close {
    position: absolute;
    right: 24rpx;
    top: 50%;
    transform: translateY(-50%);
    width: 48rpx;
    height: 48rpx;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  &__body {
    flex: 1;
    max-height: calc(100vh - 360rpx);
    padding: 8rpx 32rpx 8rpx;
    box-sizing: border-box;
  }

  &__footer {
    display: flex;
    gap: 20rpx;
    padding: 24rpx 32rpx 32rpx;
    flex-shrink: 0;
    box-sizing: border-box;
  }

  &__btn {
    flex: 1;
    height: 80rpx;
    border-radius: 12rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 28rpx;
    font-weight: 500;
    line-height: 1;
    box-sizing: border-box;

    &--cancel {
      background: #edf1ff;
      color: #436fff;
    }

    &--submit {
      background: #436fff;
      color: #ffffff;
    }

    &--disabled {
      opacity: 0.6;
    }
  }
}

.form-field {
  margin-bottom: 28rpx;

  &--last {
    margin-bottom: 12rpx;
  }

  &__label-row {
    display: flex;
    align-items: center;
    margin-bottom: 12rpx;
  }

  &__required {
    margin-right: 4rpx;
    font-size: 26rpx;
    color: #ff5778;
    line-height: 36rpx;
  }

  &__label {
    flex: 1;
    font-size: 26rpx;
    color: #1e2128;
    line-height: 36rpx;
  }

  &__count {
    font-size: 22rpx;
    color: #c0c4cc;
    line-height: 36rpx;
  }
}

.select-field {
  width: 100%;
  height: 80rpx;
  padding: 0 24rpx;
  border: 1rpx solid #eef0f3;
  border-radius: 12rpx;
  background: #ffffff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-sizing: border-box;

  &__text {
    flex: 1;
    font-size: 26rpx;
    color: #1e2128;
    line-height: 36rpx;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;

    &--placeholder {
      color: #c0c4cc;
    }
  }
}

.severity-group {
  display: flex;
  gap: 16rpx;
}

.severity-item {
  flex: 1;
  height: 64rpx;
  border-radius: 12rpx;
  border: 1rpx solid #eef0f3;
  background: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26rpx;
  color: #747b87;
  line-height: 1;
  box-sizing: border-box;

  &--active {
    font-weight: 600;
  }

  &--minor.severity-item--active {
    background: #edf1ff;
    border-color: #436fff;
    color: #436fff;
  }

  &--general.severity-item--active {
    background: #fff4e5;
    border-color: #ff9800;
    color: #ff9800;
  }

  &--serious.severity-item--active {
    background: #ffeef2;
    border-color: #ff5778;
    color: #ff5778;
  }
}

.form-textarea {
  width: 100%;
  min-height: 160rpx;
  padding: 20rpx 24rpx;
  box-sizing: border-box;
  border-radius: 12rpx;
  border: 1rpx solid #eef0f3;
  background: #ffffff;
  font-size: 26rpx;
  color: #1e2128;
  line-height: 40rpx;

  &--sm {
    min-height: 120rpx;
  }
}

.form-input {
  width: 100%;
  height: 80rpx;
  padding: 0 24rpx;
  box-sizing: border-box;
  border-radius: 12rpx;
  border: 1rpx solid #eef0f3;
  background: #ffffff;
  font-size: 26rpx;
  color: #1e2128;
  line-height: 80rpx;
}

.form-placeholder {
  color: #c0c4cc;
}

.photo-uploader {
  width: 100%;
  height: 220rpx;
  border-radius: 12rpx;
  border: 1rpx solid #eef0f3;
  background: #ffffff;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;

  &__text {
    margin-top: 12rpx;
    font-size: 24rpx;
    color: #c0c4cc;
    line-height: 34rpx;
  }
}

.photo-list {
  display: flex;
  flex-wrap: wrap;
}

.photo-item {
  position: relative;
  width: 168rpx;
  height: 168rpx;
  margin: 0 16rpx 16rpx 0;
  border-radius: 12rpx;
  overflow: hidden;
  background: #f5f6f8;
  box-sizing: border-box;

  &--add {
    border: 1rpx solid #eef0f3;
    background: #ffffff;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
  }

  &__img {
    width: 100%;
    height: 100%;
    display: block;
  }

  &__remove {
    position: absolute;
    top: 0;
    right: 0;
    width: 36rpx;
    height: 36rpx;
    border-radius: 0 0 0 12rpx;
    background: rgba(30, 33, 40, 0.55);
    display: flex;
    align-items: center;
    justify-content: center;
  }

  &__add-text {
    margin-top: 8rpx;
    font-size: 22rpx;
    color: #c0c4cc;
    line-height: 30rpx;
  }
}

::v-deep .u-picker__view__column__item {
  display: flex !important;
  justify-content: center !important;
  align-items: center !important;
  text-align: center;
}
</style>
