<template>
  <!--场景选择-->
  <view class="scene-selection">
    <view class="remaining-resources">
      <view class="card">
         <view class="title">资源包余量</view>
        <view class="content">
          <view
            class="resource-item"
            v-for="(item, index) in resourceUsageList"
            :key="index"
          >
            <view class="label">{{ item.label }}：</view>
            <view class="value">{{ item.value }}</view>
          </view>
        </view>
      </view>
    </view>
    <!--标题-->
    <view class="header-box">
      <view class="title">
        <view class="line"></view>
        <text>选择算法类型</text>
      </view>
      <view class="subtitle">请选择您想配置的算法场景，算法分析以分钟为单位自动识别。</view>
    </view>
    <!--算法列表-->
    <view
      class="list"
      v-if="algorithmList.length > 0"
    >
      <view
        v-for="(item, index) in algorithmList"
        :key="index"
        class="list-item"
        :class="{ 'list-current': item.algorithmId === selectAlgorithmId }"
        @click="onCheckAlgorithm(item)"
      >
        <view class="item-top">
          <view class="name-box">
            <view class="name">{{ item.algorithmName }}</view>
            <vba-tag
              text="已配置"
              size="small"
              v-if="item.configured"
              class="tag"
            />
            <vba-tag
              text="未配置"
              size="small"
              v-else
              class="tag"
            />
          </view>
          <!--在u-switch 外面包一个view标签，并使用@tap.stop.prevent 可以阻止事件冒泡-->
          <view @tap.stop.prevent>
            <u-switch
              v-model="item.isStarted"
              activeColor="#436FFF"
              inactiveColor="rgba(0, 0, 0, 0.15)"
              :disabled="!item.configured"
              @change="onSwitch(item)"
            />
          </view>
        </view>
        <!--应用场景-->
        <view class="scene">
          {{ item.resourceAlgorithmSceneName }}
        </view>
      </view>
    </view>
    <!--算法列表为空-->
    <view
      class="empty"
      v-else
    >
      <image
        src="/static/images/device/deploy/icon_scene_empty.png"
        class="empty-icon"
      />
      <text class="empty-label">暂无可配置算法场景</text>
    </view>
  </view>
</template>

<script>
import { getSelectableAlgorithmList, changeConfigStatus , getSceneRemain } from "@/api/device/monitor";

export default {
  name: "SceneSelection",
  props: {
    // 设备id
    equipmentId: {
      type: [Number, String],
      default: "",
    },
    // 选中算法编号
    currentAlgorithmId: {
      type: [Number, String],
      default: "",
    },

    // 选中算法是否需要设置间隔时间
    currentAlgorithmNeedTime: {
      type: Boolean,
      default: false,
    },
    // 选中算法信息
    selectAlgorithmInfo: {
      type: Object,
      default: () => {},
    },
  },
  data() {
    return {
      // 已配置算法数量
      deployCount: 0,
      // 总共算法数量
      totalCount: 0,
      // 算法列表
      algorithmList: [],
      // 资源包余量列表
      resourceUsageList: [],
      // 资源包id
    };
  },
  computed: {
    // 选中算法编号
    selectAlgorithmId: {
      get() {
        return this.currentAlgorithmId;
      },
      set(val) {
        this.$emit("update:currentAlgorithmId", val);
      },
    },
      // 选中算法编码 
      /**
       *  { 
       *    currentAlgorithmCode,
       *    isStarted,
       *    configured,
       *    resourceId
       *  }
       */
    selectAlgorithmInfo_: {
      get() {
        return this.selectAlgorithmInfo; 
      },
      set(val) {
        console.log('selectAlgorithmInfo', val);
        this.$emit("update:selectAlgorithmInfo", val);
      },
    },
    // 选中算法是否需要设置间隔时间
    selectAlgorithmNeedTime: {
      get() {
        return this.currentAlgorithmNeedTime;
      },
      set(val) {
        this.$emit("update:currentAlgorithmNeedTime", val);
      },
    },
  },
  created() {
    this.getSelectableAlgorithmList();
    this.getSceneRemainInfo()
  },
  methods: {
    /**
     * 选择算法
     * @param item 算法信息
     */
    onCheckAlgorithm(item) {
      // 选中资源包id
      this.selectAlgorithmInfo_ = item;
      this.selectAlgorithmId = item.algorithmId;
      this.selectAlgorithmNeedTime = item.isNeedIntervalTime;
      item.configured && this.$emit("echo");
      !item.configured && this.$emit("clear");
    },
    /**
     * 获取设备下的所有算法以及配置情况
     */
    getSelectableAlgorithmList() {
      getSelectableAlgorithmList({ equipmentId: this.equipmentId }).then((res) => {
        this.algorithmList = res.data;
        this.totalCount = res.data.length;
        this.deployCount = res.data.filter((item) => item.configured).length;
      });
    },

    // 获取资源包余量信息
    getSceneRemainInfo() {
      getSceneRemain({ equipmentId: this.equipmentId }).then((res) => {
        let usageLst = res.data.map((item) => ({
          label: item.sceneName,
          value: `${ item.remainCount }/${ item.totalCount }`,
        }));
        this.resourceUsageList = usageLst;
      });
    },
    /**
     * 预警开关控制
     * @param item 值
     */
    onSwitch(item) {
      const params = {
        algorithmId: item.algorithmId,
        equipmentId: item.equipmentId,
        isStarted: item.isStarted,
      };
      changeConfigStatus(params).then(() => {});
    },
  },
};
</script>

<style scoped lang="scss">
.scene-selection {
  width: 100%;
  height: 100%;
  .remaining-resources{
    padding: 0 16px 16px 16px;
    .card{
      width: 100%;
      height: 100%;
      background: #ffffff;
      border-radius: 8rpx;
      padding: 24rpx 32rpx;
      box-sizing: border-box;
      .title {
        width: 100%;
        height: 44rpx;
        font-weight: 500;
        font-size: 32rpx;
        color: #1e2128;
        margin-bottom: 12rpx;
        display: flex;
        align-items: center;
      }
      .content {
        padding-top: 12rpx;
        .resource-item {
          display: flex;
          justify-content: space-between;
          align-items: center;
          margin-bottom: 24rpx;
          font-size: 28rpx;
          &:last-child {
            margin-bottom: 0;
          }
          .label {
            color: rgba(30, 33, 40, 0.6);
          }
          .value {
            color: #436FFF;
            font-weight: 500;
          }
        }
      }
    }
  }
  .header-box {
    padding: 0 40rpx;
    margin-bottom: 24rpx;
    .title {
      display: flex;
      align-items: center;
      font-size: 32rpx;
      font-weight: 600;
      color: #1E2128;
      margin-bottom: 12rpx;
      .line {
        width: 6rpx;
        height: 28rpx;
        background: #436FFF;
        margin-right: 12rpx;
        border-radius: 3rpx;
      }
    }
    .subtitle {
      font-size: 24rpx;
      color: rgba(30, 33, 40, 0.6);
      line-height: 34rpx;
    }
  }
  .list {
    width: 100%;
    height: calc(100% - 460rpx);
    padding: 0 40rpx;
    box-sizing: border-box;
    overflow: auto;
    &-item {
      width: 100%;
      background: #ffffff;
      border-radius: 16rpx;
      padding: 32rpx;
      box-sizing: border-box;
      margin-bottom: 20rpx;
      border: 2rpx solid transparent;
      .item-top {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 16rpx;
        .name-box {
          display: flex;
          align-items: center;
          .name {
            font-size: 32rpx;
            font-weight: 600;
            color: #1E2128;
            margin-right: 16rpx;
          }
        }
      }
      .scene {
        font-size: 26rpx;
        color: rgba(30, 33, 40, 0.6);
        line-height: 36rpx;
      }
      &:last-child {
        margin-bottom: 0;
      }
    }
    &-current {
      border-color: #436fff;
    }
  }
  .empty {
    width: 100%;
    height: calc(100% - 90rpx);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    &-icon {
      width: 462rpx;
      height: 348rpx;
      margin-bottom: 32rpx;
    }
    &-label {
      font-weight: 400;
      font-size: 28rpx;
      color: #a6b0ba;
      line-height: 40rpx;
    }
  }
}
</style>
