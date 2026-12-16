<template>
  <!--行政区域选择-->
  <uni-popup
    ref="popup"
    type="bottom"
  >
    <!--弹框内容-->
    <view class="popup-container">
      <!--标题-->
      <view class="title">行政区域</view>
      <picker-view
        class="picker-view"
        indicator-class="active-item"
        :value="value"
        @change="onChange"
      >
        <picker-view-column>
          <view
            class="item"
            v-for="(item, index) in provinceList"
            :key="index"
          >
            {{ item.label }}
          </view>
        </picker-view-column>
        <picker-view-column>
          <view
            class="item"
            v-for="(item, index) in cityList"
            :key="index"
          >
            {{ item.label }}
          </view>
        </picker-view-column>
        <picker-view-column>
          <view
            class="item"
            v-for="(item, index) in areaList"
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
import { getAreaList } from "@/api/device/setting";
export default {
  name: "AreaPicker",
  data() {
    return {
      //绑定值
      value: [0, 0, 0],
      //当前绑定值
      currentValue: [0, 0, 0],
      //省
      provinceList: [],
      //市
      cityList: [],
      //区
      areaList: [],
      //原始数据
      originData: [],
    };
  },
  mounted() {
    //获取区域列表
    this.getAreaList();
  },
  methods: {
    /**
     * 获取区域列表
     */
    getAreaList() {
      getAreaList().then((res) => {
        this.originData = res.data;
        this.updateAreaData();
      });
    },
    /**
     * 打开弹窗
     */
    open() {
      this.$refs.popup.open();
    },
    /**
     * 刷新列表数据
     */
    updateAreaData() {
      //省列表
      this.provinceList = this.originData.map((item) => {
        return {
          label: item.name,
          value: item.id,
        };
      });
      //市列表
      this.cityList = this.originData[this.value[0]].children.map((item) => {
        return {
          label: item.name,
          value: item.id,
        };
      });
      //区列表
      this.areaList = this.originData[this.value[0]].children[this.value[1]].children.map((item) => {
        return {
          label: item.name,
          value: item.id,
        };
      });
    },
    /**
     * picker-view选择事件
     * @param e 值
     */
    onChange(e) {
      const { value } = e.detail;
      if (value[0] !== this.value[0]) {
        //切换省列时，市列置为0
        this.value = [value[0], 0, 0];
      } else if (value[1] !== this.value[1]) {
        //切换市列时，区列置为0
        this.value = [value[0], value[1], 0];
      } else if (value[2] !== this.value[2]) {
        //切换区列时直接赋值
        this.value = value;
      }
      this.updateAreaData();
    },
    /**
     * 确认
     */
    onConfirm() {
      let areaLabel =
        this.provinceList[this.value[0]].label +
        this.cityList[this.value[1]].label +
        this.areaList[this.value[2]].label;
      let areaValue = this.areaList[this.value[2]].value;
      this.$emit("confirm", { areaLabel, areaValue });
      this.$refs.popup.close();
    },
  },
};
</script>

<style scoped lang="scss">
.popup-container {
  width: 100%;
  height: 614rpx;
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
    height: 348rpx;
    padding: 0 46.5rpx;
    box-sizing: border-box;
    .item {
      text-align: center;
      height: 90rpx;
      line-height: 90rpx;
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
