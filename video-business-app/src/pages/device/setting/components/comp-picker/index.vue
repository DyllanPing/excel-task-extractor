<template>
  <uni-popup
    ref="compPopup"
    type="bottom"
  >
    <view class="picker-content">
      <!--标题-->
      <view class="picker-content-title">
        {{ relationship[code].title }}
      </view>
      <!--关闭按钮-->
      <view
        class="picker-content-close"
        @click="onClose"
      >
        <image
          src="@/static/images/device/deploy/icon_close.png"
          class="icon"
        />
      </view>
      <!--选择器-->
      <picker-view
        class="picker-content-pick"
        indicator-class="active-item"
        :value="value"
        @change="onChange"
      >
        <!--类型-->
        <picker-view-column>
          <view
            class="item"
            v-for="(item, index) in relationship[code].options"
            :key="index"
          >
            {{ item.text }}
          </view>
        </picker-view-column>
      </picker-view>
      <!--确认按钮-->
      <view class="picker-content-confirm">
        <vba-button
          text="确认"
          @click="onConfirm"
        />
      </view>
    </view>
  </uni-popup>
</template>

<script>
import { STATIC } from "@/utils/constant";
import { getNvrDeviceIds } from '@/api/device/setting';
import { toast } from '@/plugins/message';

export default {
  name: "CompPicker",
  data() {
    return {
      // 设备类型列表
      deviceTypeList: [
        {
          value: 131,
          text: "普通摄像头",
        },
        {
          value: 118,
          text: "NVR",
        },
      ],
      // 所属行业选项
      industryList: STATIC.INDUSTRY_LIST,
      // 设备编号列表
      deviceIdList: [],
      // 值
      value: [0],
      // 选项编码，默认为设备类型
      code: "industry",
    };
  },
  computed: {
    // 关联关系
    relationship() {
      return {
        deviceType: {
          title: "设备类型",
          options: this.deviceTypeList,
          key: "type",
        },
        industry: {
          title: "所属行业",
          options: this.industryList,
          key: "industry",
        },
        deviceId: {
          title: "设备编号",
          options: this.deviceIdList,
          key: "deviceId",
        },
      };
    },
  },
  methods: {
    /**
     * 打开弹窗
     * @param code 选项编码
     */
    async open(code) {
      this.code = code;
      
      // 如果是设备编号，需要先获取数据
      if (code === 'deviceId') {
        if (this.deviceIdList.length === 0) {
          try {
            const res = await getNvrDeviceIds();
            if (res.data && Array.isArray(res.data)) {
              this.deviceIdList = res.data.map(item => ({
                text: item.deviceId,
                value: item.deviceId,
                areaCode: item.areaCode,
                hyCode: item.hyCode,
              }));
            }
          } catch (err) {
            console.error('获取NVR设备编号列表失败:', err);
            toast('获取设备编号列表失败');
            return;
          }
        }
      }
      
      // 找到当前选中项的索引
      const relationship = this.relationship[code];
      if (relationship && relationship.options && relationship.options.length > 0) {
        // 尝试从父组件获取当前值
        const parentForm = this.$parent.deviceForm || {};
        const currentVal = parentForm[relationship.key] || '';
        const index = relationship.options.findIndex(item => 
          (item.value || item.text) === currentVal
        );
        this.value = [index >= 0 ? index : 0];
      } else {
        // 如果找不到，重置为第一个
        this.value = [0];
      }
      
      this.$refs.compPopup.open();
    },  
    /**
     * 关闭
     */
    onClose() {
      this.$refs.compPopup.close();
    },
    /**
     * 确认
     */
    onConfirm() {
      this.onClose();
      const selectedOption = this.relationship[this.code].options[this.value[0]];
      const confirmData = {
        key: this.relationship[this.code].key,
        value: selectedOption.value,
        text: selectedOption.text,
      };
      // 如果是设备编号，传递额外的信息
      if (this.code === 'deviceId' && selectedOption.areaCode && selectedOption.hyCode) {
        confirmData.areaCode = selectedOption.areaCode;
        confirmData.hyCode = selectedOption.hyCode;
      }
      this.$emit("confirm", confirmData);
    },
    /**
     * picker-view选择事件
     * @param val 值
     */
    onChange(val) {
      this.value = val.detail.value;
    },
  },
};
</script>

<style scoped lang="scss">
.picker-content {
  width: 100%;
  height: 614rpx;
  background-color: #ffffff;
  border-radius: 16rpx 16rpx 0 0;
  padding-top: 32rpx;
  box-sizing: border-box;
  position: relative;
  &-title {
    width: 100%;
    height: 44rpx;
    text-align: center;
    line-height: 44rpx;
    font-weight: 600;
    font-size: 32rpx;
    color: #222222;
    margin-bottom: 24rpx;
  }
  &-close {
    width: 52rpx;
    height: 52rpx;
    background-color: rgba(34, 34, 34, 0.1);
    border-radius: 50%;
    position: absolute;
    top: 28rpx;
    right: 28rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    .icon {
      width: 24rpx;
      height: 24rpx;
    }
  }
  &-pick {
    width: 100%;
    height: 386rpx;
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
  &-confirm {
    width: 100%;
    height: 128rpx;
    background: #ffffff;
    box-shadow: 0 0 10rpx 0 rgba(0, 0, 0, 0.04);
    padding: 16rpx 40rpx;
    box-sizing: border-box;
  }
}
</style>
