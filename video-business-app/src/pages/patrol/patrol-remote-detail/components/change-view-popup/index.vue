<template>
  <u-popup
    :show="show"
    mode="bottom"
    round="16"
    :closeOnClickOverlay="true"
    @close="onCancel"
  >
    <view class="popup-panel">
      <view class="popup-panel__handle" />
      <view class="popup-panel__header">
        <text class="popup-panel__title">切换摄像头</text>
        <text class="popup-panel__subtitle">请选择要查看的门店摄像头</text>
      </view>

      <scroll-view
        v-if="deviceList.length"
        scroll-y
        class="device-list"
      >
        <view
          v-for="item in deviceList"
          :key="item.equipmentId"
          class="device-item"
          :class="{
            'device-item--active': String(item.equipmentId) === String(currentId),
            'device-item--disabled': isDisabled(item),
          }"
          @click="onSelect(item)"
        >
          <view class="device-item__main">
            <text class="device-item__name">{{ item.equipmentName }}</text>
            <view class="device-item__tags">
              <text
                class="device-item__tag"
                :class="item.online == 1 ? 'device-item__tag--online' : 'device-item__tag--offline'"
              >
                {{ onlineStatus[item.online] }}
              </text>
              <text
                v-if="item.occupied"
                class="device-item__tag device-item__tag--occupied"
              >
                占用中
              </text>
            </view>
            <text
              v-if="item.occupied && item.occupiedStoreName"
              class="device-item__tip"
            >
              被「{{ item.occupiedStoreName }}」占用
            </text>
          </view>
          <u-icon
            v-if="String(item.equipmentId) === String(currentId)"
            name="checkmark"
            size="18"
            color="#436fff"
          />
        </view>
      </scroll-view>

      <view
        v-else
        class="empty"
      >
        <text class="empty__text">暂无关联摄像头</text>
      </view>

      <view class="popup-panel__footer">
        <view
          class="popup-panel__btn popup-panel__btn--cancel"
          @click="onCancel"
        >
          <text class="popup-panel__btn-text">取消</text>
        </view>
      </view>
    </view>
  </u-popup>
</template>

<script>
import { toast } from "@/plugins/message";
import { mapGetters } from "vuex";
export default {
  name: "ChangeViewPopup",
  props: {
    show: {
      type: Boolean,
      default: false,
    },
    deviceList: {
      type: Array,
      default: () => [],
    },
    currentId: {
      type: [String, Number],
      default: "",
    },
  },
  computed: {
    ...mapGetters(['dict']),
    // 在线状态
    onlineStatus() {
      return this.dict.onlineStatus;
    },
  },
  methods: {
    isDisabled(item = {}) {
      return !item.online || !!item.occupied;
    },
    onCancel() {
      this.$emit("cancel");
    },
    onSelect(item = {}) {
      if (!item.equipmentId) return;
      if (String(item.equipmentId) === String(this.currentId)) {
        this.$emit("cancel");
        return;
      }
      if (item.online != 1) {
        toast("该摄像头无法播放");
        return;
      }
      if (item.occupied) {
        toast(
          item.occupiedStoreName
            ? `该摄像头已被「${item.occupiedStoreName}」占用`
            : "该摄像头已被占用"
        );
        return;
      }
      this.$emit("confirm", item);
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

  &__footer {
    margin-top: 28rpx;
  }

  &__btn {
    height: 88rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 12rpx;

    &--cancel {
      background: #edf1ff;
    }
  }

  &__btn-text {
    font-size: 30rpx;
    color: #436fff;
    line-height: 42rpx;
    font-weight: 500;
  }
}

.device-list {
  max-height: 560rpx;
}

.device-item {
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
  }

  &--disabled {
    opacity: 0.55;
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

  &__tags {
    display: flex;
    align-items: center;
    margin-top: 8rpx;
  }

  &__tag {
    margin-right: 12rpx;
    padding: 2rpx 12rpx;
    border-radius: 26rpx;
    font-size: 22rpx;
    line-height: 32rpx;

    &--online {
      color: #00baad;
      background: rgba(0, 186, 173, 0.12);
    }

    &--offline {
      color: #747b87;
      background: rgba(116, 123, 135, 0.12);
    }

    &--occupied {
      color: #ff9800;
      background: rgba(255, 152, 0, 0.12);
    }
  }

  &__tip {
    display: block;
    margin-top: 8rpx;
    font-size: 22rpx;
    color: #ff9800;
    line-height: 32rpx;
  }
}

.empty {
  padding: 48rpx 0;
  text-align: center;

  &__text {
    font-size: 26rpx;
    color: #9aa0aa;
    line-height: 36rpx;
  }
}
</style>
