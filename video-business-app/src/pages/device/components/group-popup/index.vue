<template>
  <uni-popup
    ref="popup"
    type="center"
    @change="onChange"
  >
    <view class="group-popup">
      <view
        v-for="(item, index) in list"
        :key="index"
        class="group-popup-item"
        :class="{ 'group-popup-item__active': item.id === currentId }"
        @click="onSelect(item)"
      >
        {{ item.groupName }}
      </view>
    </view>
  </uni-popup>
</template>

<script>
export default {
  name: 'GroupPopup',
  props: {
    list: {
      type: Array,
      default: () => [],
    },
    currentId: {
      type: [String, Number],
      default: '',
    },
  },
  methods: {
    open() {
      this.$refs.popup && this.$refs.popup.open();
    },
    close() {
      this.$refs.popup && this.$refs.popup.close();
    },
    onChange(e) {
      this.$emit('change', e);
    },
    onSelect(group) {
      this.$emit('select', group);
      this.close();
    },
  },
};
</script>

<style scoped lang="scss">
.group-popup {
  width: 340rpx;
  max-height: 508rpx;
  overflow-y: auto;
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 8rpx 0;
  box-sizing: border-box;
  position: fixed;
  top: calc(106rpx + var(--status-bar-height));
  left: 224rpx;
  &-item {
    width: 100%;
    min-height: 82rpx;
    padding: 24rpx 40rpx;
    box-sizing: border-box;
    font-weight: 600;
    font-size: 24rpx;
    color: #222222;
    line-height: 34rpx;
    &__active {
      background-color: rgba(34, 34, 34, 0.08);
    }
  }
}
</style>
