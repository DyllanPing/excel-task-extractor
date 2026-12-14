<template>
  <uni-popup
    ref="popup"
    type="center"
    @change="onChange"
  >
    <view class="device-popup">
      <view
        v-for="(item, index) in accessType"
        :key="index"
        class="device-popup-item"
        @click="onSelect(item.value)"
      >
        {{ item.label }}
      </view>
    </view>
  </uni-popup>
</template>

<script>
export default {
  name: 'AccessTypePopup',
  data() {
    return {
      accessType: [
        { label: '扫码接入', value: 'scan' },
        { label: '国标接入', value: 'hand' },
      ],
    };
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
    onSelect(type) {
      this.close();
      this.$emit('select', type);
    },
  },
};
</script>

<style scoped lang="scss">
.device-popup {
  width: 558rpx;
  height: 240rpx;
  background: #ffffff;
  border-radius: 16rpx;
  &-item {
    width: 100%;
    height: 50%;
    padding: 40rpx 0;
    box-sizing: border-box;
    text-align: center;
    font-size: 28rpx;
    color: #222222;
    &:first-child {
      background: #22222214;
    }
  }
}
</style>
