<template>
  <view>
    <view v-if="visible" class="modal-overlay" @click="handleCancel">
      <view class="modal-content" @click.stop>
        <view class="modal-header">
          <text class="modal-title">创建工单</text>
          <view class="modal-close" @click="handleCancel">
            <text class="close-icon">×</text>
          </view>
        </view>

        <scroll-view class="modal-body" scroll-y :show-scrollbar="false">
          <u--form
            ref="orderForm"
            labelPosition="top"
            :model="form"
            :rules="rules"
            labelWidth="100px"
          >
            <u-form-item label="工单标题" prop="title" required>
              <input
                class="form-input"
                v-model="form.title"
                placeholder="请输入工单标题"
              />
            </u-form-item>

            <u-form-item label="工单分类" prop="category" required>
              <view class="select-field" @click="openCategoryPicker">
                <text :class="{ placeholder: !form.category }">
                  {{ selectedCategoryName || '请选择' }}
                </text>
                <view class="select-field__arrow" />
              </view>
            </u-form-item>

            <u-form-item label="严重程度" prop="severity" required>
              <view class="select-field" @click="openSeverityPicker">
                <text :class="{ placeholder: !form.severity }">
                  {{ selectedSeverityName || '请选择' }}
                </text>
                <view class="select-field__arrow" />
              </view>
            </u-form-item>

            <u-form-item label="整改时限" prop="deadline" required>
              <view class="select-field" @click="openDeadlinePicker">
                <text :class="{ placeholder: !form.deadline }">
                  {{ selectedDeadlineName || '请选择' }}
                </text>
                <view class="select-field__arrow" />
              </view>
            </u-form-item>

            <u-form-item label="整改要求">
              <view class="textarea-wrap">
                <textarea
                  class="textarea-field"
                  v-model="form.requirement"
                  placeholder="请输入整改要求"
                  :maxlength="50"
                />
                <text class="word-count">{{ (form.requirement || '').length }}/50</text>
              </view>
            </u-form-item>
          </u--form>
        </scroll-view>

        <view class="modal-footer">
          <view class="footer-btn footer-btn--cancel" @click="handleCancel">
            <text>取消</text>
          </view>
          <view class="footer-btn footer-btn--submit" @click="handleSubmit">
            <text>创建工单</text>
          </view>
        </view>
      </view>
    </view>

    <u-picker
      :show="pickerVisible"
      :columns="[currentOptions]"
      keyName="label"
      :defaultIndex="pickerDefaultIndex"
      @confirm="handlePickerConfirm"
      @cancel="pickerVisible = false"
    />
  </view>
</template>

<script>
import { getCurrentCategories, saveWorkOrder } from "@/api/patrol";
import { debounce } from "@/utils/common";

const SEVERITY_OPTIONS = [
  { label: "严重", value: "serious" },
  { label: "一般", value: "general" },
  { label: "轻微", value: "minor" },
];

const DEADLINE_OPTIONS = [
  { label: "24小时内", value: "24h" },
  { label: "48小时内", value: "48h" },
  { label: "72小时内", value: "72h" },
  { label: "7天内", value: "7d" },
];

export default {
  name: "RectifyOrder",
  props: {
    show: {
      type: Boolean,
      default: false,
    },
    storeId: {
      type: [String, Number],
      default: "",
    },
    inspectionRecordId: {
      type: [String, Number],
      default: "",
    },
    problemItem: {
      type: Object,
      default: () => ({}),
    },
  },
  data() {
    return {
      pickerVisible: false,
      pickerType: "category",
      form: this.createDefaultForm(),
      rules: {
        title: [{ required: true, message: "请输入工单标题", trigger: ["change", "blur"] }],
        category: [{ required: true, message: "请选择工单分类", trigger: ["change", "blur"] }],
        severity: [{ required: true, message: "请选择严重程度", trigger: ["change", "blur"] }],
        deadline: [{ required: true, message: "请选择整改时限", trigger: ["change", "blur"] }],
      },
      categoryOptions: [],
      pickerDefaultIndex: [0],
    };
  },
  watch: {
    show(newVal) {
      if (newVal) {
        this.form = this.createDefaultForm();
      }
    },
  },
  mounted() {
    this.loadCategories();
  },
  computed: {
    visible() {
      return this.show;
    },
    severityOptions() {
      return SEVERITY_OPTIONS;
    },
    deadlineOptions() {
      return DEADLINE_OPTIONS;
    },
    currentOptions() {
      const optionMap = {
        category: this.categoryOptions,
        severity: this.severityOptions,
        deadline: this.deadlineOptions,
      };
      return optionMap[this.pickerType] || [];
    },
    selectedCategoryName() {
      const found = this.categoryOptions.find((c) => c.value === this.form.category);
      return found ? found.label : "";
    },
    selectedSeverityName() {
      const found = this.severityOptions.find((s) => s.value === this.form.severity);
      return found ? found.label : "";
    },
    selectedDeadlineName() {
      const found = this.deadlineOptions.find((d) => d.value === this.form.deadline);
      return found ? found.label : "";
    },
  },
  methods: {
    async loadCategories() {
      try {
        const res = await getCurrentCategories();
        if (res.success && res.data) {
          this.categoryOptions = (res.data || []).map((item) => ({
            value: item.id || item.value,
            label: item.name || item.label,
          }));
          // 分类加载完成后，如果 form.category 为空则尝试通过 categoryName 匹配
          if (!this.form.category && this.defaultCategoryName) {
            const found = this.categoryOptions.find((o) => o.label === this.defaultCategoryName);
            if (found) {
              this.form.category = found.value;
            }
          }
        }
      } catch (e) {
        console.error('获取工单分类失败:', e);
      }
    },
    createDefaultForm() {
      const { problemItem } = this;
      let category = problemItem.category || "";
      if (!category && problemItem.categoryName && this.categoryOptions.length) {
        const found = this.categoryOptions.find((o) => o.label === problemItem.categoryName);
        if (found) {
          category = found.value;
        }
      }

      return {
        title: "整改：" + problemItem.title || "",
        desc: problemItem.desc || "",
        category,
        description: problemItem.tip || "",
        severity: problemItem.severity || "general",
        deadline: problemItem.deadline || "48h",
        requirement: problemItem.requirement || "",
      };
    },
    openCategoryPicker() {
      this.pickerType = "category";
      const findIndex = this.categoryOptions.findIndex((o) => o.value === this.form.category);
      this.pickerDefaultIndex = [findIndex !== -1 ? findIndex : 0];
      this.pickerVisible = true;
    },
    openSeverityPicker() {
      this.pickerType = "severity";
      const findIndex = this.severityOptions.findIndex((o) => o.value === this.form.severity);
      this.pickerDefaultIndex = [findIndex !== -1 ? findIndex : 0];
      this.pickerVisible = true;
    },
    openDeadlinePicker() {
      this.pickerType = "deadline";
      const findIndex = this.deadlineOptions.findIndex((o) => o.value === this.form.deadline);
      this.pickerDefaultIndex = [findIndex !== -1 ? findIndex : 0];
      this.pickerVisible = true;
    },
    handlePickerConfirm(event) {
      const selected = event.value && event.value[0];
      if (!selected) return;
      const fieldMap = {
        category: "category",
        severity: "severity",
        deadline: "deadline",
      };
      this.form[fieldMap[this.pickerType]] = selected.value;
      this.pickerVisible = false;
    },
    close() {
      this.$emit("update:show", false);
    },
    handleCancel() {
      this.close();
      this.$emit("cancel");
    },
    async submitWorkOrder() {
      try {
        await this.$refs.orderForm.validate();

        const deadlineMap = {
          "24h": 24,
          "48h": 48,
          "72h": 72,
          "7d": 168,
        };

        const deadlineHours = deadlineMap[this.form.deadline] || 48;
        const deadlineDate = new Date(Date.now() + deadlineHours * 60 * 60 * 1000);
        const y = deadlineDate.getFullYear();
        const m = String(deadlineDate.getMonth() + 1).padStart(2, "0");
        const d = String(deadlineDate.getDate()).padStart(2, "0");
        const hh = String(deadlineDate.getHours()).padStart(2, "0");
        const mm = String(deadlineDate.getMinutes()).padStart(2, "0");
        const ss = String(deadlineDate.getSeconds()).padStart(2, "0");

        const categoryOption = this.categoryOptions.find((c) => c.value === this.form.category);

        const { problemItem } = this;
        const payload = {
          storeId: this.storeId,
          category: categoryOption ? categoryOption.label : "",
          severity: this.form.severity,
          description: this.form.description,
          requirement: this.form.requirement,
          deadline: `${y}-${m}-${d} ${hh}:${mm}:${ss}`,
          inspectionRecordId: this.inspectionRecordId,
          inspectionRecordItemId: problemItem.itemId || "",
          photoUrls: problemItem.images || [],
        };

        uni.showLoading({ title: "创建中..." });
        const res = await saveWorkOrder(payload);
        uni.hideLoading();

        if (res.success && res.data) {
          this.$emit("submit", {
            ...res.data,
            itemId: this.inspectionRecordItemId,
          });
          this.close();
        } else {
          uni.showToast({ title: res.message || "创建失败", icon: "none" });
        }
      } catch (e) {
        uni.hideLoading();
        if (e && e.message) {
          uni.showToast({ title: e.message, icon: "none" });
        }
      }
    },
    handleSubmit: debounce(function () {
      return this.submitWorkOrder();
    }, 500),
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
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  padding: 40rpx;
}

.modal-content {
  width: 100%;
  max-width: 686rpx;
  background: #ffffff;
  border-radius: 16rpx;
  display: flex;
  flex-direction: column;
  max-height: 80vh;
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 32rpx;
  border-bottom: 1rpx solid #f0f0f0;
}

.modal-title {
  font-size: 32rpx;
  font-weight: 600;
  color: #303133;
}

.modal-close {
  width: 48rpx;
  height: 48rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.close-icon {
  font-size: 40rpx;
  color: #999999;
  line-height: 1;
}

.modal-body {
  flex: 1;
  padding: 32rpx;
  max-height: 60vh;
}

.modal-footer {
  display: flex;
  gap: 24rpx;
  padding: 24rpx 32rpx;
  border-top: 1rpx solid #f0f0f0;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
}

.footer-btn {
  flex: 1;
  height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 44rpx;
  font-size: 30rpx;
  font-weight: 500;
}

.footer-btn--cancel {
  background: #f5f6f8;
  color: #8a94a6;
}

.footer-btn--submit {
  background: #436FFF;
  color: #ffffff;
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

.form-input {
  width: 100%;
  min-height: 68rpx;
  padding: 0 22rpx;
  border: 0.5px solid #dcdfe6;
  border-radius: 7rpx;
  font-size: 28rpx;
  box-sizing: border-box;
}

.textarea-field {
  width: 100%;
  min-height: 160rpx;
  padding: 18rpx 22rpx 40rpx;
  background: #fafafa;
  border: 1rpx solid #dcdfe6;
  border-radius: 7rpx;
  font-size: 28rpx;
  color: #303133;
  box-sizing: border-box;
}

.textarea-wrap {
  position: relative;
  width: 100%;
}

.word-count {
  position: absolute;
  right: 22rpx;
  bottom: 12rpx;
  font-size: 24rpx;
  color: #8a94a6;
  pointer-events: none;
}

::v-deep .u-form-item {
  margin-bottom: 22rpx;
}

::v-deep .u-form-item__body {
  padding: 0;
}

::v-deep .u-form-item__body__left__content {
  position: relative;
  padding-left: 24rpx !important; /* 给左侧星号预留空间 */
}
::v-deep .u-form-item__body__left__content__required {
  position: absolute !important;
  left: 0 !important;  // 不要负数，挪进容器内
  top: 3rpx !important;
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

::v-deep .u-picker__view__column__item {
  display: flex !important;
  justify-content: center !important;
  align-items: center !important;
  text-align: center;
}
</style>
