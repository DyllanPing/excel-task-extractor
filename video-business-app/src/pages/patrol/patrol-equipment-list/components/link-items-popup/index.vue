<template>
  <u-popup
    :show="show"
    mode="bottom"
    round="16"
    :closeOnClickOverlay="true"
    @close="onClose"
  >
    <view class="popup-panel">
      <view class="popup-panel__handle" />
      <view class="popup-panel__header">
        <text class="popup-panel__title">关联点检类型</text>
        <text class="popup-panel__subtitle">{{ equipmentName || "当前摄像头" }}</text>
      </view>

      <scroll-view v-if="categories.length" scroll-y class="category-list">
        <view
          v-for="category in categories"
          :key="category._key"
          class="category"
        >
          <view class="category__head" @click="onToggleCategory(category)">
            <view
              class="checkbox"
              :class="{
                'checkbox--checked': isCategoryChecked(category),
                'checkbox--partial': isCategoryPartial(category),
              }"
            >
              <u-icon
                v-if="isCategoryChecked(category)"
                name="checkmark"
                size="12"
                color="#ffffff"
              />
              <view v-else-if="isCategoryPartial(category)" class="checkbox__dash" />
            </view>
            <text class="category__name">{{ category.name }}</text>
            <text class="category__count">{{ checkedCount(category) }}/{{ category.items.length }}</text>
          </view>
          <view
            v-for="item in category.items"
            :key="item._key"
            class="check-item"
            @click="onToggleItem(item)"
          >
            <view
              class="checkbox"
              :class="{ 'checkbox--checked': item.checked }"
            >
              <u-icon
                v-if="item.checked"
                name="checkmark"
                size="12"
                color="#ffffff"
              />
            </view>
            <text class="check-item__name">{{ item.name }}</text>
          </view>
        </view>
      </scroll-view>

      <view v-else class="empty" @click="onEmptyClick">
        <text class="empty__text">{{ emptyText }}</text>
      </view>

      <view class="popup-panel__footer">
        <view class="popup-panel__btn popup-panel__btn--cancel" @click="onClose">
          <text>取消</text>
        </view>
        <view
          class="popup-panel__btn popup-panel__btn--confirm"
          :class="{ 'popup-panel__btn--disabled': !canSave }"
          @click="onSave"
        >
          <text>{{ submitting ? "保存中..." : confirmText }}</text>
        </view>
      </view>
    </view>
  </u-popup>
</template>

<script>
import {
  getInspectionTemplateList,
  getInspectionTemplateDetail,
  getCameraItems,
  saveCameraItems,
} from "@/api/patrol";
import { toast, loading, closeLoading } from "@/plugins/message";

export default {
  name: "PatrolLinkItemsPopup",
  props: {
    show: {
      type: Boolean,
      default: false,
    },
    storeId: {
      type: [String, Number],
      default: "",
    },
    equipmentId: {
      type: [String, Number],
      default: "",
    },
    equipmentName: {
      type: String,
      default: "",
    },
  },
  data() {
    return {
      categories: [],
      loadingData: false,
      submitting: false,
      // idle | loading | success | fail | empty
      status: "idle",
      emptyTip: "暂无点检项",
    };
  },
  computed: {
    emptyText() {
      if (this.status === "loading") return "正在加载点检项...";
      if (this.status === "fail") return "点检项加载失败，点击重试";
      return this.emptyTip;
    },
    selectedIds() {
      const ids = [];
      this.categories.forEach((category) => {
        (category.items || []).forEach((item) => {
          if (item.checked && item.id) ids.push(String(item.id));
        });
      });
      return ids;
    },
    canSave() {
      return this.status === "success" && !this.submitting && !this.loadingData;
    },
    confirmText() {
      if (!this.categories.length) return "保存";
      return `保存（${this.selectedIds.length}）`;
    },
  },
  watch: {
    show(val) {
      if (val) this.loadOptions();
    },
  },
  methods: {
    onClose() {
      if (this.submitting) return;
      this.$emit("close");
    },
    onEmptyClick() {
      if (this.status === "fail") this.loadOptions();
    },
    isCurrentTemplate(item = {}) {
      return (
        item.isCurrent === 1 ||
        item.isCurrent === true ||
        String(item.isCurrent) === "1"
      );
    },
    isCategoryChecked(category = {}) {
      const items = category.items || [];
      return items.length > 0 && items.every((item) => item.checked);
    },
    isCategoryPartial(category = {}) {
      const items = category.items || [];
      const count = items.filter((item) => item.checked).length;
      return count > 0 && count < items.length;
    },
    checkedCount(category = {}) {
      return (category.items || []).filter((item) => item.checked).length;
    },
    onToggleCategory(category = {}) {
      const next = !this.isCategoryChecked(category);
      (category.items || []).forEach((item) => {
        item.checked = next;
      });
    },
    onToggleItem(item = {}) {
      item.checked = !item.checked;
    },
    normalizeCategories(detail = {}, selected) {
      const categories = Array.isArray(detail.categories) ? detail.categories : [];
      return categories
        .map((category, categoryIndex) => {
          const rawItems = Array.isArray(category.items) ? category.items : [];
          const items = rawItems
            .map((item, itemIndex) => {
              const id = item.id != null && item.id !== "" ? String(item.id) : "";
              return {
                id,
                name: item.name || "未命名点检项",
                _key: id || `item-${categoryIndex}-${itemIndex}`,
                checked: !!(id && selected.has(id)),
              };
            })
            .filter((item) => item.id);
          const categoryId =
            category.id != null && category.id !== "" ? String(category.id) : "";
          return {
            id: categoryId,
            name: category.name || "未命名分类",
            _key: categoryId || `cat-${categoryIndex}`,
            items,
          };
        })
        .filter((category) => category.items.length);
    },
    async loadOptions() {
      if (this.loadingData) return;
      if (!this.storeId || !this.equipmentId) {
        this.status = "empty";
        this.emptyTip = "缺少摄像头信息";
        this.categories = [];
        return;
      }
      this.loadingData = true;
      this.status = "loading";
      this.categories = [];
      loading("加载点检项...");
      try {
        const listRes = await getInspectionTemplateList();
        const templates = Array.isArray(listRes?.data)
          ? listRes.data
          : Array.isArray(listRes?.data?.list)
            ? listRes.data.list
            : [];
        const current = templates.find((item) => this.isCurrentTemplate(item));
        if (!current?.id) {
          this.categories = [];
          this.status = "empty";
          this.emptyTip = "暂无当前巡店模板";
          return;
        }
        const [detailRes, itemsRes] = await Promise.all([
          getInspectionTemplateDetail({ id: String(current.id) }),
          getCameraItems({
            storeId: String(this.storeId),
            equipmentId: String(this.equipmentId),
          }),
        ]);
        const selected = new Set(
          (Array.isArray(itemsRes?.data) ? itemsRes.data : []).map((id) => String(id))
        );
        this.categories = this.normalizeCategories(detailRes?.data || {}, selected);
        if (this.categories.length) {
          this.status = "success";
        } else {
          this.status = "empty";
          this.emptyTip = "当前模板暂无点检项";
        }
      } catch (e) {
        this.categories = [];
        this.status = "fail";
      } finally {
        this.loadingData = false;
        closeLoading();
      }
    },
    async onSave() {
      if (!this.canSave) return;
      const itemIds = [...new Set(this.selectedIds)];
      this.submitting = true;
      loading("保存中...");
      try {
        await saveCameraItems({
          storeId: String(this.storeId),
          equipmentId: String(this.equipmentId),
          itemIds,
        });
        toast("保存成功");
        this.$emit("saved", {
          storeId: String(this.storeId),
          equipmentId: String(this.equipmentId),
          itemIds,
        });
        this.$emit("close");
      } catch (e) {
        // 错误提示由 request 统一处理
      } finally {
        this.submitting = false;
        closeLoading();
      }
    },
  },
};
</script>

<style lang="scss" scoped>
.popup-panel {
  padding: 16rpx 32rpx calc(24rpx + env(safe-area-inset-bottom));
  background: #ffffff;
  box-sizing: border-box;

  &__handle {
    width: 64rpx;
    height: 8rpx;
    margin: 0 auto 20rpx;
    border-radius: 8rpx;
    background: #e5e7eb;
  }

  &__header {
    margin-bottom: 16rpx;
    text-align: center;
  }

  &__title {
    display: block;
    font-size: 34rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 48rpx;
  }

  &__subtitle {
    display: block;
    margin-top: 8rpx;
    font-size: 24rpx;
    color: #9aa0aa;
    line-height: 34rpx;
  }

  &__footer {
    display: flex;
    margin-top: 24rpx;
  }

  &__btn {
    flex: 1;
    height: 88rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 12rpx;
    font-size: 30rpx;
    font-weight: 500;

    & + & {
      margin-left: 20rpx;
    }

    &--cancel {
      color: #436fff;
      background: #edf1ff;
    }

    &--confirm {
      color: #ffffff;
      background: #436fff;
    }

    &--disabled {
      opacity: 0.45;
    }
  }
}

.category-list {
  max-height: 680rpx;
  height: 680rpx;
}

.category {
  margin-bottom: 16rpx;
  padding: 8rpx 8rpx 12rpx;
  border-radius: 16rpx;
  background: #f7f8fa;

  &__head {
    display: flex;
    align-items: center;
    min-height: 80rpx;
    padding: 8rpx 16rpx;
  }

  &__name {
    flex: 1;
    min-width: 0;
    margin-left: 16rpx;
    font-size: 28rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 40rpx;
  }

  &__count {
    margin-left: 12rpx;
    font-size: 22rpx;
    color: #9aa0aa;
    line-height: 32rpx;
  }
}

.check-item {
  display: flex;
  align-items: center;
  min-height: 80rpx;
  margin: 0 8rpx 8rpx;
  padding: 12rpx 16rpx;
  border-radius: 12rpx;
  background: #ffffff;

  &__name {
    flex: 1;
    min-width: 0;
    margin-left: 16rpx;
    font-size: 26rpx;
    color: #252a32;
    line-height: 36rpx;
  }
}

.checkbox {
  width: 36rpx;
  height: 36rpx;
  border-radius: 8rpx;
  border: 2rpx solid #d0d4dc;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: #ffffff;

  &--checked {
    background: #436fff;
    border-color: #436fff;
  }

  &--partial {
    background: #edf1ff;
    border-color: #436fff;
  }

  &__dash {
    width: 16rpx;
    height: 4rpx;
    border-radius: 4rpx;
    background: #436fff;
  }
}

.empty {
  height: 360rpx;
  display: flex;
  align-items: center;
  justify-content: center;

  &__text {
    font-size: 26rpx;
    color: #9aa0aa;
    line-height: 36rpx;
  }
}
</style>
