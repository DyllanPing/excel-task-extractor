<template>
  <view class="page">
    <view class="page-header">
      <view class="header">
        <image
          class="header-back"
          src="/static/images/components/navbar_back.png"
          @click="onBack"
        />
        <text class="header-title">一键创建工单</text>
      </view>
    </view>

    <scroll-view class="content" scroll-y>
      <!-- <view class="content-header">
        <text class="header-count">{{ problemList.length }}项不合格</text>
      </view> -->

      <u--form ref="workOrderForm" :model="formList">
        <view 
          v-for="(item, index) in formList" 
          :key="index" 
          class="create-item"
        >
          <view class="form-subtitle">
            <view class="item-number">{{ index + 1 }}</view>
            <text class="item-title">{{ item.mainTitle }}</text>
            <text class="item-status">不合格</text>
          </view>

          <view class="form-content">
            <!-- 图片展示 -->
            <view v-if="item.images && item.images.length" class="problem-images">
              <image
                v-for="(img, imgIndex) in item.images"
                :key="imgIndex"
                class="problem-image"
                :src="img"
                mode="aspectFill"
                @click="onPreviewImage(item.images, imgIndex)"
              />
            </view>

           

            <u-form-item>
              <view class="form-item">
                <view class="form-item-title">工单标题</view>
                <u-input
                  v-model="item.title"
                  inputAlign="right"
                  placeholder="请输入工单标题"
                  :placeholderStyle="placeholderStyle"
                  :customStyle="customTextStyle"
                  disabledColor="#ffffff"
                />
              </view>
            </u-form-item>
            <u-line />

            <u-form-item @click="onOpenSelect('category', index)">
              <view class="form-item">
                <view class="form-item-title">工单分类</view>
                <u-input
                  v-model="item.categoryName"
                  placeholder="请选择"
                  disabled
                  disabledColor="#ffffff"
                  inputAlign="right"
                  style="pointer-events: none"
                  :placeholderStyle="placeholderStyle"
                  :customStyle="customTextStyle"
                />
                <u-icon name="arrow-right" color="#8E8E8E" />
              </view>
            </u-form-item>
            <u-line />

            <u-form-item @click="onOpenSelect('severity', index)">
              <view class="form-item">
                <view class="form-item-title">严重程度</view>
                <u-input
                  v-model="item.severityLabel"
                  placeholder="请选择"
                  disabled
                  disabledColor="#ffffff"
                  inputAlign="right"
                  style="pointer-events: none"
                  :placeholderStyle="placeholderStyle"
                  :customStyle="customTextStyle"
                />
                <u-icon name="arrow-right" color="#8E8E8E" />
              </view>
            </u-form-item>
            <u-line />

            <u-form-item @click="onOpenSelect('deadline', index)">
              <view class="form-item">
                <view class="form-item-title">整改时限</view>
                <u-input
                  v-model="item.deadlineLabel"
                  placeholder="请选择"
                  disabled
                  disabledColor="#ffffff"
                  inputAlign="right"
                  style="pointer-events: none"
                  :placeholderStyle="placeholderStyle"
                  :customStyle="customTextStyle"
                />
                <u-icon name="arrow-right" color="#8E8E8E" />
              </view>
            </u-form-item>
            <u-line />
            <u-form-item>
              <view class="form-item form-item-textarea">
                <view class="form-item-title-2">不合格原因</view>
                <view class="textarea-wrap">
                  <u-textarea
                    v-model="item.workOrderReason"
                    placeholder="请输入不合格原因"
                    :maxlength="200"
                    :customStyle="customTextareaStyle"
                    :placeholderStyle="placeholderStyle"
                    border="none"
                  />
                  <text class="word-count">{{ (item.workOrderReason || '').length }}/200</text>
                </view>
              </view>
            </u-form-item>
            <u-line />
            <u-form-item>
              <view class="form-item form-item-textarea">
                <view class="form-item-title-2">整改要求</view>
                <view class="textarea-wrap">
                  <u-textarea
                    v-model="item.requirement"
                    placeholder="请输入整改要求"
                    :maxlength="50"
                    :customStyle="customTextareaStyle"
                    :placeholderStyle="placeholderStyle"
                    border="none"
                  />
                  <text class="word-count">{{ (item.requirement || '').length }}/50</text>
                </view>
              </view>
            </u-form-item>
          </view>
        </view>
      </u--form>
    </scroll-view>

    <view class="page-footer">
      <!-- <view class="footer-btn cancel" @click="onBack">取消</view> -->
      <view class="footer-btn confirm" @click="onConfirmCreate">
        确认创建{{ problemList.length }}个工单
      </view>
    </view>

    <u-picker
      :show="showPicker"
      :columns="[pickerOptions]"
      keyName="label"
      :defaultIndex="pickerDefaultIndex"
      @confirm="handlePickerConfirm"
      @cancel="showPicker = false"
    />
  </view>
</template>

<script>
import { getCurrentCategories, batchSaveWorkOrder } from "@/api/patrol";
import { debounce } from "@/utils/common";

const SEVERITY_OPTIONS = [
  { value: "serious", label: "严重" },
  { value: "general", label: "一般" },
  { value: "minor", label: "轻微" },
];

const DEADLINE_OPTIONS = [
  { value: "24h", label: "24小时内" },
  { value: "48h", label: "48小时内" },
  { value: "72h", label: "72小时内" },
  { value: "7d", label: "7天内" },
];

export default {
  name: "CreateWorkOrder",
  data() {
    return {
      problemList: [],
      formList: [],
      showPicker: false,
      pickerType: "",
      pickerIndex: -1,
      pickerOptions: [],
      categoryOptions: [],
      pickerDefaultIndex: [0],
      storeId: "",
      inspectionRecordId: "",
      isSubmitting: false,
      placeholderStyle: "color: '#222222';opacity: 0.5;",
    };
  },
  computed: {
    customTextStyle() {
      return {};
    },
    customTextareaStyle() {
      return { padding: "0 18rpx 40rpx", minHeight: "120rpx" };
    },
  },
  onLoad(options) {
    this.loadProblemList(options);
    this.loadCategories();
  },
  methods: {
    loadProblemList(options) {
      if (options?.payload) {
        try {
          const payload = JSON.parse(decodeURIComponent(options.payload));
          this.problemList = payload.items || [];
          this.storeId = payload.storeId || "";
          this.inspectionRecordId = payload.inspectionRecordId || "";
        } catch (e) {
          console.error("解析数据失败:", e);
          this.problemList = [];
        }
      } else if (options?.items) {
        try {
          this.problemList = JSON.parse(decodeURIComponent(options.items));
        } catch (e) {
          console.error("解析不合格项数据失败:", e);
          this.problemList = [];
        }
      } else {
        this.problemList = [];
      }
      this.initFormList();
    },
    initFormList() {
      const defaultSeverity = SEVERITY_OPTIONS.find((o) => o.label === "一般");
      const defaultDeadline = DEADLINE_OPTIONS.find((o) => o.label === "48小时内");

      this.formList = this.problemList.map((item) => {
        const severity = item.severity || defaultSeverity?.value || "";
        const severityLabel = item.severityLabel || defaultSeverity?.label || "";
        const deadline = item.deadline || defaultDeadline?.value || "";
        const deadlineLabel = item.deadlineLabel || defaultDeadline?.label || "";

        // 通过 categoryName 查找对应的 category value
        let category = item.category || "";
        let categoryName = item.categoryName || "";
        if (!category && categoryName && this.categoryOptions.length) {
          const found = this.categoryOptions.find((o) => o.label === categoryName);
          if (found) {
            category = found.value;
          }
        }

        return {
          itemId: item.itemId || "",
          images: item.images || [],
          mainTitle: item.title || "",
          title: "整改：" + item.title || "",
          tip: item.tip || "",
          workOrderReason: item.tip|| "",
          category,
          categoryName,
          severity,
          severityLabel,
          deadline,
          deadlineLabel,
          requirement: item.requirement || "",
        };
      });
    },
    onPreviewImage(images, current) {
      uni.previewImage({
        urls: images,
        current: images[current],
      });
    },
    onBack() {
      this.$tab.navigateBack();
    },
    async loadCategories() {
      try {
        const res = await getCurrentCategories();
        if (res.success && res.data) {
          this.categoryOptions = (res.data || []).map((item) => ({
            value: item.id || item.value,
            label: item.name || item.label,
          }));
          // 分类加载完成后，回显已有的 categoryName 到 category
          this.formList.forEach((row) => {
            if (!row.category && row.categoryName) {
              const found = this.categoryOptions.find((o) => o.label === row.categoryName);
              if (found) {
                row.category = found.value;
              }
            }
          });
        }
      } catch (e) {
        console.error("获取工单分类失败:", e);
      }
    },
    onOpenSelect(type, index) {
      this.pickerType = type;
      this.pickerIndex = index;
      const currentRow = this.formList[index];
      let targetValue = "";
      let options = [];

      switch (type) {
        case "category":
          this.pickerOptions = this.categoryOptions;
          targetValue = currentRow.category;
          break;
        case "severity":
          this.pickerOptions = SEVERITY_OPTIONS;
          targetValue = currentRow.severity;
          break;
        case "deadline":
          this.pickerOptions = DEADLINE_OPTIONS;
          targetValue = currentRow.deadline;
          break;
      }
      options = this.pickerOptions;

      // 查找当前值在选项数组中的索引
      let findIndex = options.findIndex((item) => item.value === targetValue);
      // 如果找不到（为空/不存在）默认0
      if (findIndex === -1) findIndex = 0;
      this.pickerDefaultIndex = [findIndex];

      this.showPicker = true;
    },
    handlePickerConfirm(event) {
      const selected = event.value && event.value[0];
      if (!selected) return;
      if (this.pickerIndex >= 0) {
        const row = this.formList[this.pickerIndex];
        row[this.pickerType] = selected.value;

        // 修正字段映射
        if (this.pickerType === "category") {
          row.categoryName = selected.label; // 模板绑定的是categoryName
        } else if (this.pickerType === "severity") {
          row.severityLabel = selected.label;
        } else if (this.pickerType === "deadline") {
          row.deadlineLabel = selected.label;
        }
      }
      this.showPicker = false;
    },
    async confirmCreateWorkOrders() {
      if (this.isSubmitting) return;
      this.isSubmitting = true;

      const validList = this.formList.filter(
        (item) => item.title && item.deadlineLabel && item.categoryName && item.severityLabel,
      );
      console.log("validList:", validList,this.formList);
      if (validList.length !== this.formList.length) {
        this.isSubmitting = false;
        uni.showToast({ title: "请填写完整信息", icon: "none" });
        return;
      }

      const deadlineMap = {
        "24h": 24,
        "48h": 48,
        "72h": 72,
        "7d": 168,
      };

      const body = this.formList.map((item) => {
        const deadlineHours = deadlineMap[item.deadline] || 48;
        const deadlineDate = new Date(Date.now() + deadlineHours * 60 * 60 * 1000);
        const y = deadlineDate.getFullYear();
        const m = String(deadlineDate.getMonth() + 1).padStart(2, "0");
        const d = String(deadlineDate.getDate()).padStart(2, "0");
        const hh = String(deadlineDate.getHours()).padStart(2, "0");
        const mm = String(deadlineDate.getMinutes()).padStart(2, "0");
        const ss = String(deadlineDate.getSeconds()).padStart(2, "0");

        const categoryOption = this.categoryOptions.find((o) => o.value === item.category);

        return {
          storeId: this.storeId,
          category: categoryOption ? categoryOption.label : item.categoryName,
          severity: item.severity,
          description: item.workOrderReason,
          requirement: item.requirement,
          deadline: `${y}-${m}-${d} ${hh}:${mm}:${ss}`,
          inspectionRecordId: this.inspectionRecordId,
          inspectionRecordItemId: item.itemId,
          photoUrls: item.images || [],
        };
      });

      try {
        uni.showLoading({ title: "创建中..." });
        const res = await batchSaveWorkOrder(body);
        uni.hideLoading();

        if (res.success && res.data) {
          uni.showToast({
            title: `成功创建${res.data.length}个工单`,
            icon: "none",
            duration: 2000,
          });
          setTimeout(() => {
            this.$tab.navigateBack();
          }, 2000);
          
        } else {
          this.isSubmitting = false;
          uni.showToast({ title: res.message || "创建失败", icon: "none" });
        }
      } catch (e) {
        this.isSubmitting = false;
        uni.hideLoading();
        console.error("批量创建工单失败:", e);
        uni.showToast({ title: "创建失败，请重试", icon: "none" });
      }
    },
    onConfirmCreate: debounce(function () {
      return this.confirmCreateWorkOrders();
    }, 500),
  },
};
</script>

<style lang="scss" scoped>
.page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: linear-gradient(180deg, #e8f1ff 0%, #eef2f5 40%, #f5f7f9 100%);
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
  height: calc(100vh - 196rpx);
  overflow: auto;
  padding: 0 32rpx 160rpx;
  box-sizing: border-box;
}

.content-header {
  margin-bottom: 8rpx;
}

.header-count {
  font-size: 24rpx;
  font-weight: 400;
  color: #222222;
  opacity: 0.6;
  height: 68rpx;
  display: flex;
  align-items: center;
}

.form-subtitle {
  display: flex;
  align-items: center;
  gap: 16rpx;
  font-weight: 400;
  font-size: 24rpx;
  color: #222222;
  height: 68rpx;
  margin-top: 20rpx;
  padding: 32rpx 32rpx 22rpx 32rpx;
}

.item-number {
  width: 40rpx;
  height: 40rpx;
  background: #436fff;
  color: #ffffff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22rpx;
  font-weight: 600;
}
.create-item {
  background: #ffffff;
  border-radius: 24rpx;
  box-shadow: 0 -20rpx 20rpx 0 #1883800a;
}
.item-title {
  flex: 1;
  font-weight: 500;
  font-size: 32rpx;
  color: #222222;
  opacity: 1;
}

.item-status {
  padding: 4rpx 12rpx;
  background-color: #fff2f0;
  color: #ff4d4f;
  border-radius: 6rpx;
  font-size: 22rpx;
  font-weight: 400;
}

.form-content {
  background: #ffffff;
  padding: 8rpx 32rpx;
  border-radius: 12rpx;
  box-shadow: 0 6rpx 12rpx 0 rgba(0, 0, 0, 0.04);
  margin-bottom: 20rpx;

  .problem-images {
    display: flex;
    flex-wrap: wrap;
    gap: 16rpx;
    padding: 16rpx 0;
  }

  .problem-image {
    width: 160rpx;
    height: 160rpx;
    border-radius: 8rpx;
    background-color: #f5f5f5;
  }

  .form-item {
    display: flex;
    align-items: center;
    background: #ffffff;
    width: 100%;
    max-height: 52rpx;

    &-title {
      font-weight: 500;
      font-size: 28rpx;
      color: #222222;
    }

    &-title::after {
      content: "*";
      font-weight: 500;
      font-size: 28rpx;
      color: #f01243;
    }

    &-title-2 {
      font-weight: 500;
      font-size: 28rpx;
      color: #222222;
    }

    &-value {
      flex: 1;
      text-align: right;
      font-size: 28rpx;
      color: #222222;
      padding: 0 18rpx;
    }

    &-textarea {
      align-items: flex-start;
      padding: 20rpx 0;
      max-height: none;

      .textarea-wrap {
        flex: 1;
        position: relative;
      }

      .word-count {
        position: absolute;
        right: 18rpx;
        bottom: 8rpx;
        font-size: 24rpx;
        color: #8a94a6;
        pointer-events: none;
      }
    }
  }
}

.page-footer {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  display: flex;
  gap: 24rpx;
  padding: 20rpx 40rpx;
  padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
  background-color: #ffffff;
  box-shadow: 0 0 5px 0 rgba(0, 0, 0, 0.04);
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

  &.cancel {
    background-color: #f5f6f8;
    color: #8a94a6;
  }

  &.confirm {
    background-color: #436fff;
    color: #ffffff;
  }
}

::v-deep .u-input {
  border: none;
  padding: 0 18rpx !important;

  &__content__field-wrapper__field {
    color: #222222 !important;
    font-size: 30rpx !important;
  }
}

::v-deep .u--textarea,
::v-deep .u-textarea {
  padding: 0 18rpx !important;
}

::v-deep .u-textarea__count {
  display: block !important;
  color: #8a94a6 !important;
  font-size: 24rpx !important;
}

::v-deep .u-form-item {
  position: relative;

  &__body {
    &__right__message {
      position: absolute;
      right: 0;
      bottom: 0;
    }
  }
}

::v-deep .u-picker__view__column__item {
  display: flex !important;
  justify-content: center !important;
  align-items: center !important;
  text-align: center;
}
</style>
