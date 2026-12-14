<template>
  <u-popup
    :show="show"
    mode="bottom"
    round="16"
    :closeOnClickOverlay="true"
    @close="onClose"
  >
    <view class="assign-popup" @touchmove.stop>
      <view class="assign-popup__handle" />
      <view class="assign-popup__header">
        <text class="assign-popup__title">{{ popupTitle }}</text>
        <text class="assign-popup__subtitle">{{ popupSubtitle }}</text>
      </view>

      <scroll-view
        v-if="userList.length"
        scroll-y
        class="assign-popup__list"
      >
        <view
          v-for="item in userList"
          :key="item.id"
          class="user-item"
          :class="{ 'user-item--active': String(item.id) === String(selectedId) }"
          @click="onSelect(item)"
        >
          <view class="user-item__main">
            <text class="user-item__name">{{ item.realName || "-" }}</text>
            <text
              v-if="item.username"
              class="user-item__account"
            >{{ item.username }}</text>
          </view>
          <u-icon
            v-if="String(item.id) === String(selectedId)"
            name="checkmark"
            size="18"
            color="#436fff"
          />
        </view>
      </scroll-view>

      <view
        v-else-if="!loading"
        class="assign-popup__empty"
      >
        <text class="assign-popup__empty-text">暂无可选责任人</text>
      </view>

      <view
        v-else
        class="assign-popup__empty"
      >
        <text class="assign-popup__empty-text">加载中...</text>
      </view>

      <view class="assign-popup__footer">
        <view
          class="assign-popup__btn assign-popup__btn--cancel"
          @click="onClose"
        >
          <text>取消</text>
        </view>
        <view
          class="assign-popup__btn assign-popup__btn--confirm"
          :class="{ 'assign-popup__btn--disabled': !selectedId || submitting }"
          @click="onConfirm"
        >
          <text>{{ confirmLabel }}</text>
        </view>
      </view>
    </view>
  </u-popup>
</template>

<script>
import { getAssignableUsers } from "@/api/patrol";
import { toast, loading, closeLoading } from "@/plugins/message";

export default {
  name: "AssignPopup",
  props: {
    show: {
      type: Boolean,
      default: false,
    },
    storeId: {
      type: [String, Number],
      default: "",
    },
    /** 当前已选责任人 ID（用于回显） */
    currentId: {
      type: [String, Number],
      default: "",
    },
    /** assign 首次指派 | reassign 改派 */
    mode: {
      type: String,
      default: "assign",
    },
    submitting: {
      type: Boolean,
      default: false,
    },
  },
  computed: {
    isReassign() {
      return this.mode === "reassign";
    },
    popupTitle() {
      return this.isReassign ? "改派责任人" : "指派责任人";
    },
    popupSubtitle() {
      return this.isReassign ? "请选择其他门店员工" : "请选择门店员工";
    },
    confirmLabel() {
      if (this.submitting) return "提交中...";
      return this.isReassign ? "确认改派" : "确认指派";
    },
  },
  data() {
    return {
      loading: false,
      userList: [],
      selectedId: "",
    };
  },
  watch: {
    show(val) {
      if (val) {
        this.selectedId = this.currentId || "";
        this.fetchUsers();
      } else {
        this.userList = [];
        this.selectedId = "";
        this.loading = false;
      }
    },
  },
  methods: {
    normalizeUser(item = {}) {
      return {
        id: item.id != null ? String(item.id) : "",
        username: item.username || "",
        realName: item.realName || item.name || "",
      };
    },
    async fetchUsers() {
      if (this.loading) return;
      const storeId = this.storeId;
      if (!storeId && storeId !== 0) {
        this.userList = [];
        toast("门店信息不存在");
        return;
      }
      this.loading = true;
      loading("加载中...");
      try {
        const res = await getAssignableUsers({ storeId });
        const list = Array.isArray(res?.data)
          ? res.data
          : Array.isArray(res?.data?.list)
            ? res.data.list
            : [];
        this.userList = list.map((item) => this.normalizeUser(item)).filter((u) => u.id);
      } catch (e) {
        this.userList = [];
      } finally {
        this.loading = false;
        closeLoading();
      }
    },
    onSelect(item = {}) {
      if (!item.id) return;
      this.selectedId = String(item.id);
    },
    onClose() {
      this.$emit("close");
    },
    onConfirm() {
      if (this.submitting) return;
      if (!this.selectedId) {
        toast("请选择责任人");
        return;
      }
      const user = this.userList.find(
        (item) => String(item.id) === String(this.selectedId)
      );
      if (!user) {
        toast("请选择责任人");
        return;
      }
      if (
        this.isReassign &&
        this.currentId !== "" &&
        String(user.id) === String(this.currentId)
      ) {
        toast("请改派给其他员工");
        return;
      }
      this.$emit("confirm", { ...user });
    },
  },
};
</script>

<style lang="scss" scoped>
.assign-popup {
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
    margin-bottom: 24rpx;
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

  &__list {
    max-height: 560rpx;
  }

  &__empty {
    padding: 64rpx 0;
    text-align: center;
  }

  &__empty-text {
    font-size: 26rpx;
    color: #9aa0aa;
    line-height: 36rpx;
  }

  &__footer {
    display: flex;
    gap: 20rpx;
    margin-top: 28rpx;
  }

  &__btn {
    flex: 1;
    height: 88rpx;
    border-radius: 12rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 30rpx;
    font-weight: 500;
    line-height: 1;
    box-sizing: border-box;

    &--cancel {
      background: #edf1ff;
      color: #436fff;
    }

    &--confirm {
      background: #436fff;
      color: #ffffff;
    }

    &--disabled {
      opacity: 0.5;
    }
  }
}

.user-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 96rpx;
  padding: 20rpx 24rpx;
  margin-bottom: 16rpx;
  box-sizing: border-box;
  border-radius: 16rpx;
  background: #f5f6f8;
  border: 2rpx solid transparent;

  &--active {
    background: #edf1ff;
    border-color: #436fff;

    .user-item__name {
      color: #436fff;
    }
  }

  &__main {
    flex: 1;
    min-width: 0;
    margin-right: 16rpx;
  }

  &__name {
    display: block;
    font-size: 28rpx;
    font-weight: 500;
    color: #1e2128;
    line-height: 40rpx;
  }

  &__account {
    display: block;
    margin-top: 4rpx;
    font-size: 24rpx;
    color: #8a9099;
    line-height: 34rpx;
  }
}
</style>
