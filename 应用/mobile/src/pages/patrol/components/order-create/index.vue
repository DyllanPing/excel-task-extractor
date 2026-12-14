<template>
  <view>
    <u-modal
      :show="visible"
      :showConfirmButton="false"
      class="order-create-modal"
      width="686rpx"
    >
      <view class="order-create" @touchmove.stop>
        <view class="order-create__header">
          <text class="order-create__title">新增工单</text>
          <u-icon name="close" size="22" color="#999999" @click="handleCancel" />
        </view>

        <scroll-view class="order-create__body" scroll-y :show-scrollbar="false">
          <u--form
            ref="orderForm"
            labelPosition="top"
            :model="form"
            :rules="rules"
          >
            <u-form-item label="门店" prop="storeId" required>
              <view class="select-field" @click="openPicker('store')">
                <text :class="{ placeholder: !form.storeId }">
                  {{ selectedStoreName || "请选择门店" }}
                </text>
                <view class="select-field__arrow" />
              </view>
            </u-form-item>

            <u-form-item label="问题分类" prop="category" required>
              <view class="select-field" @click="openPicker('category')">
                <text :class="{ placeholder: !form.category }">
                  {{ selectedCategoryName || "请选择" }}
                </text>
                <view class="select-field__arrow" />
              </view>
            </u-form-item>

            <u-form-item label="严重程度" prop="severity" required>
              <view class="select-field" @click="openPicker('severity')">
                <text :class="{ placeholder: !form.severity }">
                  {{ selectedSeverityName || "请选择" }}
                </text>
                <view class="select-field__arrow" />
              </view>
            </u-form-item>

            <u-form-item label="问题描述" prop="description" required>
              <u--textarea
                v-model="form.description"
                placeholder="请描述具体问题"
                height="160rpx"
                maxlength="500"
                border="surround"
              />
            </u-form-item>

            <u-form-item label="处理时限(小时)" prop="deadlineHours" required>
              <u-input
                v-model="form.deadlineHours"
                type="number"
                placeholder="请输入处理时限"
                border="surround"
              />
            </u-form-item>

            <u-form-item label="照片上传">
              <view class="photo-list">
                <view
                  v-for="(image, index) in form.images"
                  :key="image"
                  class="photo-preview"
                >
                  <image class="photo-preview__image" :src="image" mode="aspectFill" />
                  <view class="photo-preview__remove" @click.stop="removeImage(index)">
                    <u-icon name="close" size="12" color="#ffffff" />
                  </view>
                </view>
                <view
                  v-if="form.images.length < maxImageCount"
                  class="photo-upload"
                  @click="chooseImages"
                >
                  <text class="photo-upload__icon">📸</text>
                  <text class="photo-upload__text">点击上传照片</text>
                </view>
              </view>
            </u-form-item>
          </u--form>
        </scroll-view>

        <view class="order-create__footer">
          <u-button
            class="footer-button footer-button--cancel"
            text="取消"
            plain
            @click="handleCancel"
          />
          <u-button
            class="footer-button footer-button--submit"
            text="提交"
            color="#ff6435"
            @click="handleSubmit"
          />
        </view>
      </view>
    </u-modal>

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
const DEFAULT_CATEGORIES = [
  { label: "环境卫生", value: "environment" },
  { label: "设备设施", value: "device" },
  { label: "商品陈列", value: "display" },
  { label: "服务规范", value: "service" },
  { label: "其他", value: "other" },
];

const DEFAULT_SEVERITIES = [
  { label: "一般", value: "normal" },
  { label: "严重", value: "serious" },
  { label: "紧急", value: "urgent" },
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
    categoryOptions: {
      type: Array,
      default: () => DEFAULT_CATEGORIES,
    },
    severityOptions: {
      type: Array,
      default: () => DEFAULT_SEVERITIES,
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
      form: this.createDefaultForm(),
      rules: {
        storeId: [{ required: true, message: "请选择门店", trigger: ["change", "blur"] }],
        category: [{ required: true, message: "请选择问题分类", trigger: ["change", "blur"] }],
        severity: [{ required: true, message: "请选择严重程度", trigger: ["change", "blur"] }],
        description: [{ required: true, message: "请输入问题描述", trigger: ["change", "blur"] }],
        deadlineHours: [
          { required: true, message: "请输入处理时限", trigger: ["change", "blur"] },
          {
            validator: (rule, value, callback) => {
              if (Number(value) <= 0) {
                callback(new Error("处理时限必须大于0"));
                return;
              }
              callback();
            },
            trigger: ["change", "blur"],
          },
        ],
      },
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
      return this.normalizeOptions(this.categoryOptions);
    },
    normalizedSeverities() {
      return this.normalizeOptions(this.severityOptions);
    },
    currentOptions() {
      const optionMap = {
        store: this.normalizedStores,
        category: this.normalizedCategories,
        severity: this.normalizedSeverities,
      };
      return optionMap[this.pickerType] || [];
    },
    selectedStoreName() {
      return this.getOptionLabel(this.normalizedStores, this.form.storeId);
    },
    selectedCategoryName() {
      return this.getOptionLabel(this.normalizedCategories, this.form.category);
    },
    selectedSeverityName() {
      return this.getOptionLabel(this.normalizedSeverities, this.form.severity);
    },
  },
  methods: {
    createDefaultForm() {
      return {
        storeId: "",
        category: "",
        severity: "",
        description: "",
        deadlineHours: "48",
        images: [],
      };
    },
    normalizeOptions(options) {
      return options.map((item) => {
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
      const target = options.find((item) => item.value === value);
      return target ? target.label : "";
    },
    openPicker(type) {
      this.pickerType = type;
      this.pickerVisible = true;
    },
    handlePickerConfirm(event) {
      const selected = event.value && event.value[0];
      if (!selected) return;
      const fieldMap = {
        store: "storeId",
        category: "category",
        severity: "severity",
      };
      this.form[fieldMap[this.pickerType]] = selected.value;
      this.pickerVisible = false;
    },
    chooseImages() {
      const remainCount = this.maxImageCount - this.form.images.length;
      uni.chooseImage({
        count: remainCount,
        sizeType: ["compressed"],
        sourceType: ["album", "camera"],
        success: ({ tempFilePaths }) => {
          this.form.images = this.form.images.concat(tempFilePaths);
        },
      });
    },
    removeImage(index) {
      this.form.images.splice(index, 1);
    },
    close() {
      this.$emit("input", false);
      this.$emit("update:show", false);
    },
    handleCancel() {
      this.close();
      this.$emit("cancel");
    },
    handleSubmit() {
      this.$refs.orderForm
        .validate()
        .then(() => {
          this.$emit("submit", {
            ...this.form,
            deadlineHours: Number(this.form.deadlineHours),
          });
        })
        .catch(() => {});
    },
    reset() {
      this.form = this.createDefaultForm();
      this.$nextTick(() => {
        if (this.$refs.orderForm) {
          this.$refs.orderForm.clearValidate();
        }
      });
    },
  },
};
</script>

<style lang="scss" scoped>
.order-create-modal {
  ::v-deep .u-popup__content {
    background-color: transparent;
  }

  ::v-deep .u-modal {
    overflow: hidden;
    border-radius: 16rpx;
  }

  ::v-deep .u-modal__content {
    padding: 0;
  }
}

.order-create {
  width: 100%;
  max-height: calc(100vh - 100rpx);
  background: #ffffff;
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
}

.order-create__header {
  height: 112rpx;
  padding: 0 34rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1rpx solid #eeeeee;
  flex-shrink: 0;
}

.order-create__title {
  font-size: 30rpx;
  line-height: 42rpx;
  color: #303133;
  font-weight: 600;
}

.order-create__body {
  flex: 1;
  max-height: calc(100vh - 376rpx);
  padding: 32rpx 34rpx 20rpx;
  box-sizing: border-box;
}

.select-field {
  width: 100%;
  height: 68rpx;
  padding: 0 22rpx;
  border: 1rpx solid #dcdfe6;
  border-radius: 7rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-sizing: border-box;
  color: #303133;
  font-size: 28rpx;
}

.select-field .placeholder {
  color: #909399;
}

.select-field__arrow {
  width: 0;
  height: 0;
  border-left: 9rpx solid transparent;
  border-right: 9rpx solid transparent;
  border-top: 10rpx solid #999999;
}

.photo-list {
  width: 100%;
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}

.photo-upload {
  width: 100%;
  height: 224rpx;
  border: 2rpx dashed #e4e7ed;
  border-radius: 24rpx;
  background: #fdfdfd;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
}

.photo-upload__icon {
  font-size: 48rpx;
  line-height: 56rpx;
}

.photo-upload__text {
  margin-top: 12rpx;
  font-size: 24rpx;
  color: #c0c4cc;
}

.photo-preview {
  position: relative;
  width: 160rpx;
  height: 160rpx;
  border-radius: 10rpx;
  overflow: hidden;
}

.photo-preview__image {
  width: 100%;
  height: 100%;
}

.photo-preview__remove {
  position: absolute;
  top: 8rpx;
  right: 8rpx;
  width: 32rpx;
  height: 32rpx;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
}

.order-create__footer {
  height: 108rpx;
  padding: 20rpx 34rpx;
  border-top: 1rpx solid #eeeeee;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-sizing: border-box;
  flex-shrink: 0;
}

.footer-button {
  width: auto;
  height: 68rpx;
  padding: 0 26rpx;
  margin: 0;
  border-radius: 7rpx;
  font-size: 28rpx;
  box-sizing: border-box;
}

.footer-button--cancel {
  color: #606266 !important;
  border-color: #dcdfe6 !important;
}

.footer-button--submit {
  min-width: 108rpx;
}

::v-deep .u-form-item {
  margin-bottom: 22rpx;
}

::v-deep .u-form-item__body {
  padding: 0;
}

::v-deep .u-form-item__body__left {
  width: auto !important;
  margin-bottom: 10rpx;
}

::v-deep .u-form-item__body__left__content__label {
  font-size: 27rpx;
  line-height: 38rpx;
  color: #606266;
}

::v-deep .u-form-item__body__right__content__slot {
  flex-direction: column;
  align-items: stretch;
}

::v-deep .u-input {
  min-height: 68rpx;
  padding: 0 22rpx !important;
  box-sizing: border-box;
}

::v-deep .u-textarea {
  padding: 18rpx 22rpx;
  box-sizing: border-box;
}

::v-deep .u-picker__view__column__item {
  display: flex !important;
  justify-content: center !important;
  align-items: center !important;
  text-align: center;
}
</style>
