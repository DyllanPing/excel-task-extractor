<template>
  <!--AI配置-->
  <view
    class="deploy-container"
    :style="{ '--navbar-height': `${navBarHeight}px` }"
  >
    <!--头部导航栏-->
    <vba-navbar text="AI配置" background="rgba(0,0,0,0)"/>
    <!--步骤条-->
    <comp-steps
      :options="STATIC_STEP_LIST"
      :current="currentStep"
    />
    <!--内容-->
    <view class="content">
      <!--场景选择-->
      <scene-selection
        v-if="currentStep === STATIC_SCENE"
        :equipmentId="equipmentId"
        :currentAlgorithmId.sync="currentAlgorithmId"
        :currentAlgorithmNeedTime.sync="currentAlgorithmNeedTime"
        :selectAlgorithmInfo.sync="selectAlgorithmInfo"
        @echo="onEchoConfigDetail"
        @clear="onClearConfig"
      />
      <!--绘制区域-->
      <regional-drawing
        :equipmentId="equipmentId"
        :currentAlgorithmId="currentAlgorithmId"
        :drawPoints.sync="drawPoints"
        :currentAlgorithmCode="currentAlgorithmCode"
        v-else-if="currentStep === STATIC_REGION"
      />
      <!--配置时间-->
      <time-configuration
        :currentAlgorithmId="currentAlgorithmId"
        :alarmPeriodList.sync="alarmPeriodList"
        :currentAlgorithmNeedTime="currentAlgorithmNeedTime"
        :currentDepartureTime.sync="currentDepartureTime"
        v-else-if="currentStep === STATIC_TIME"
      />
    </view>
    <!--操作-->
    <view class="operate">
      <view
        class="operate-preview"
        v-show="currentStep !== STATIC_SCENE && !isSaving"
      >
        <vba-button
          text="上一步"
          type="text"
          @click="onPreview"
        />
      </view>
      <view
        class="operate-next"
        :style="{
          width: currentStep === STATIC_SCENE || isSaving ? '100%' : 'calc(100% - 184rpx)',
        }"
      >
        <vba-button
          v-if="currentStep !== STATIC_TIME"
          text="下一步"
          :disabled="judgeNextDisabled"
          @click="onNext"
        />
        <vba-button
          v-else
          text="保存"
          :disabled="judgeSaveDisabled"
          :loading="isSaving"
          @click="onSave"
        />
      </view>
    </view>
  </view>
</template>

<script>
import SceneSelection from "@/pages/device/deploy/components/scene-selection/index.vue";
import RegionalDrawing from "@/pages/device/deploy/components/regional-drawing/index.vue";
import TimeConfiguration from "@/pages/device/deploy/components/time-configuration/index.vue";
import CompSteps from "@/pages/device/deploy/components/comp-steps/index.vue";
import { setAiConfigure, getAiConfigureDetail } from "@/api/device/monitor";
import { toast } from "@/plugins/message";

export default {
  name: "DeviceDeploy",
  components: {
    SceneSelection,
    RegionalDrawing,
    TimeConfiguration,
    CompSteps,
  },
  data() {
    return {
      // 步骤列表
      STATIC_STEP_LIST: ["选择场景", "绘制区域", "配置时间"],
      // 资源包id
      selectAlgorithmInfo: {},
      // 当前步骤序号
      currentStep: this.STATIC_SCENE,
      // 视频编号
      equipmentId: "",
      // 设备编号
      deviceId: "",
      // 通道编号
      channelId: "",
      // 选中算法编号
      currentAlgorithmId: "",
      // 选中算法编码
      currentAlgorithmCode: "",
      // 选中算法是否需要设置间隔时间
      currentAlgorithmNeedTime: false,
      // 绘制区域锚点
      drawPoints: [],
      // 告警时间段
      alarmPeriodList: [],
      // 是否保存中
      isSaving: false,
      // 离岗时长
      currentDepartureTime: 1,
    };
  },
  computed: {
    // 导航栏高度
    navBarHeight() {
      return this.$store.state.system.navBarHeight;
    },
    // 判断下一步是否禁用
    judgeNextDisabled() {
      switch (this.currentStep) {
        case this.STATIC_SCENE:
          return !this.currentAlgorithmId;
        case this.STATIC_REGION:
          return !this.drawPoints.length;
        default:
          return false;
      }
    },
    // 判断保存是否禁用
    judgeSaveDisabled() {
      return (
        this.alarmPeriodList.length === 0 ||
        this.alarmPeriodList.some(
          (item) => this.STATIC_EMPTY_LIST.includes(item.startTime) || this.STATIC_EMPTY_LIST.includes(item.endTime)
        )
      );
    },
  },
  beforeCreate() {
    // 选择场景
    this.STATIC_SCENE = 0;
    // 绘制区域
    this.STATIC_REGION = 1;
    // 配置时间
    this.STATIC_TIME = 2;
    // 空数组
    this.STATIC_EMPTY_LIST = ["", null];
    // 星期映射
    this.STATIC_WEEK_MAP = {
      1: "周一",
      2: "周二",
      3: "周三",
      4: "周四",
      5: "周五",
      6: "周六",
      7: "周日",
    };
    // 星期反映射
    this.STATIC_WEEK_MAP_REVERSE = {
      周一: 1,
      周二: 2,
      周三: 3,
      周四: 4,
      周五: 5,
      周六: 6,
      周日: 7,
    };
  },
  onLoad(option) {
    this.equipmentId = option.equipmentId;
    this.deviceId = option.deviceId;
    this.channelId = option.channelId;
  },
  onBackPress() {
    const eventChannel = this.getOpenerEventChannel();
    eventChannel.emit("back");
  },
  methods: {
    /**
     * 上一步
     */
    onPreview() {
      switch (this.currentStep) {
        case this.STATIC_REGION:
          this.currentStep = this.STATIC_SCENE;
          break;
        case this.STATIC_TIME:
          this.currentStep = this.STATIC_REGION;
          break;
      }
    },
    /**
     * 下一步
     */
    onNext() {
      switch (this.currentStep) {
        case this.STATIC_SCENE:
          this.currentStep = this.STATIC_REGION;
          break;
        case this.STATIC_REGION:
          this.currentStep = this.STATIC_TIME;
          break;
      }
    },
    /**
     * 保存
     */
    onSave() {
      // 配置参数
      const aiConfigureDeviceDTO = {
        resourceId: this.selectAlgorithmInfo.resourceId,
        isStarted: true,
        equipmentId: this.equipmentId,
        algorithmId: this.currentAlgorithmId,
        points: "",
        aiPlanList: [],
        frequency: this.currentAlgorithmNeedTime ? this.currentDepartureTime : "",
      };
      // 处理锚点数据
      const points = [];
      for (const item of this.drawPoints) {
        points.push([item.x, item.y]);
      }
      aiConfigureDeviceDTO.points = JSON.stringify(points);
      // 处理布防时间段数据
      const cycleList = [];
      this.alarmPeriodList.forEach((item) => {
        if (cycleList.map((item) => item.week).includes(item.week)) {
          cycleList.find((cycle) => cycle.week === item.week).interval.push(`${item.startTime}-${item.endTime}`);
        } else {
          cycleList.push({
            week: item.week,
            weekDay: this.STATIC_WEEK_MAP_REVERSE[item.week],
            interval: [`${item.startTime}-${item.endTime}`],
          });
        }
      });
      aiConfigureDeviceDTO.aiPlanList = cycleList.map((item) => {
        return {
          algorithmId: this.currentAlgorithmId,
          weekDay: item.weekDay,
          cron: `0 0/1 ${this.expandRanges(item.interval)} ? * ${item.weekDay === 7 ? 1 : item.weekDay + 1}`,
        };
      });
      this.isSaving = true;
      setAiConfigure(aiConfigureDeviceDTO)
        .then(() => {
          toast("配置成功");
          this.currentStep = this.STATIC_SCENE;
          this.currentAlgorithmId = "";
          this.drawPoints = [];
          this.alarmPeriodList = [];
        })
        .catch(() => {
          toast("配置失败");
        })
        .finally(() => {
          this.isSaving = false;
        });
    },
    /**
     * 将数组['1-3','5-6','8-9']转换成[1,2,5,8]
     * @param arr 源数
     */
    expandRanges(arr) {
      let result = [];
      for (let value of arr) {
        if (typeof value === "string" && value.includes("-")) {
          // 处理范围字符串
          const [start, end] = value.split("-").map(Number);
          for (let j = start; j < end; j++) {
            !result.includes(j) && result.push(j);
          }
        } else {
          // 直接添加数字到结果数组
          result.push(Number(value));
        }
      }
      // 从小到大返回
      return result.sort((a, b) => {
        return a - b;
      });
    },
    /**
     * 将数组[1,2,3,5,6,8,9]转换成['1-4','5-7','8-10']
     * @param arr 源数组
     * @return {*[]}
     */
    mergeConsecutiveNumbers(arr) {
      let result = [];
      let start = null;
      let end = null;
      for (let value of arr) {
        if (!start && start !== 0) {
          start = value;
          end = value;
        } else if (value === end + 1) {
          end = value;
        } else {
          if (start === end) {
            result.push(`${start}-${start + 1}`);
          } else {
            result.push(`${start}-${end + 1}`);
          }
          start = value;
          end = value;
        }
      }
      // 处理最后一个数字或数字范围
      if (start === end) {
        result.push(`${start}-${start + 1}`);
      } else {
        result.push(`${start}-${end + 1}`);
      }
      return result;
    },
    /**
     * 获取算法配置详情
     */
    onEchoConfigDetail() {
      const params = {
        algorithmId: this.currentAlgorithmId,
        equipmentId: this.equipmentId,
      };
      getAiConfigureDetail(params).then((res) => {
        this.alarmPeriodList = [];
        this.drawPoints = [];
        // 处理锚点数据
        const points = JSON.parse(res.data.points);
        for (const item of points) {
          this.drawPoints.push({
            x: item[0],
            y: item[1],
          });
        }
        // 处理布防时间段数据
        if (this.currentAlgorithmNeedTime) this.currentDepartureTime = res.data.frequency;
        if (res.data.aiPlanList.length) {
          res.data.aiPlanList.forEach((item) => {
            // 判断cron表达式是否存在
            if (item.cron && item.cron.split(" ")[2].length) {
              const times = this.mergeConsecutiveNumbers(item.cron.split(" ")[2].split(",").map(Number));
              for (const time of times) {
                this.alarmPeriodList.push({
                  week: this.STATIC_WEEK_MAP[item.weekDay],
                  startTime: time.split("-")[0],
                  endTime: time.split("-")[1],
                });
              }
            }
          });
        }
      });
    },
    /**
     * 清空AI配置
     */
    onClearConfig() {
      this.alarmPeriodList = [];
      this.drawPoints = [];
    },
  },
};
</script>

<style scoped lang="scss">
.deploy-container {
  background: linear-gradient(180deg, #e8f1ff 0%, #eef2f5 40%, #f5f7f9 100%);
  width: 750rpx;
  height: 100vh;
  background-color: #f5f7f9;
  position: relative;
  .content {
    width: 100%;
    height: calc(100% - 300rpx - var(--status-bar-height) - var(--navbar-height));
    margin-top: 32rpx;
  }
  .operate {
    width: 100%;
    height: 128rpx;
    background: #ffffff;
    box-shadow: 0 0 10rpx 0 hsla(0, 0%, 0%, 0.039);
    position: fixed; 
    bottom: 0;
    display: flex;
    align-items: center;
    padding: 0 40rpx;
    box-sizing: border-box;
    &-preview {
      width: 144rpx;
      margin-right: 40rpx;
      padding: 0 24rpx;
      box-sizing: border-box;
    }
    &-next {
      width: calc(100% - 184rpx);
    }
  }
}
</style>
