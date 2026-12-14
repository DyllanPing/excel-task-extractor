<template>
    <!--接入类型选择-->
    <uni-popup
      ref="popup"
      type="bottom"
    >
      <!--弹框内容-->
      <view class="popup-container">
        <!--标题-->
        <view class="title">接入方式</view>
        <picker-view
          class="picker-view"
          indicator-class="active-item"
          :value="value"
          @change="onChange"
        >
          <picker-view-column>
            <view
              class="item"
              v-for="(item, index) in accessTypeList"
              :key="index"
            >
              {{ item.label }}
            </view>
          </picker-view-column>
        </picker-view>
        <!--确认-->
        <view class="confirm">
          <vba-button
            text="确认"
            @click="onConfirm"
          />
        </view>
      </view>
    </uni-popup>
  </template>
  
  <script>
  export default {
    name: "AccessTypePicker",
    data() {
      return {
        //绑定值
        value: [0],
        //接入类型列表
        accessTypeList: [
          {
            label: "有线接入",
            value: "wired"
          },
          {
            label: "无线接入",
            value: "wireless"
          }
        ]
      };
    },
    methods: {
      /**
       * 打开弹窗
       */
      open() {
        console.log(" ----------------- 点击弹窗打开 -------")
        this.$refs.popup.open();
      },
      /**
       * picker-view选择事件
       * @param e 值
       */
      onChange(e) {
        const { value } = e.detail;
        this.value = value;
      },
      /**
       * 确认
       */
      onConfirm() {
        const selectedItem = this.accessTypeList[this.value[0]];
        this.$emit("confirm", {
          accessTypeLabel: selectedItem.label,
          accessTypeValue: selectedItem.value
        });
        this.$refs.popup.close();
      },
    },
  };
  </script>
  
  <style scoped lang="scss">
  .popup-container {
    width: 100%;
    height: 480rpx;
    background-color: #ffffff;
    border-radius: 16rpx 16rpx 0 0;
    padding-top: 32rpx;
    box-sizing: border-box;
    .title {
      width: 100%;
      height: 44rpx;
      text-align: center;
      line-height: 44rpx;
      font-weight: 500;
      font-size: 32rpx;
      color: #222222;
    }
    .picker-view {
      width: 100%;
      height: 240rpx;
      padding: 0 46.5rpx;
      box-sizing: border-box;
      .item {
        text-align: center;
        height: 90rpx;
        line-height: 90rpx;
        font-size: 30rpx;
        color: #333333;
      }
      ::v-deep .active-item {
        height: 90rpx;
        line-height: 90rpx;
      }
    }
    .confirm {
      width: 100%;
      height: 128rpx;
      background: #ffffff;
      box-shadow: 0 0 10rpx 0 rgba(0, 0, 0, 0.04);
      padding: 16rpx 40rpx;
      box-sizing: border-box;
    }
  }
  </style>
  