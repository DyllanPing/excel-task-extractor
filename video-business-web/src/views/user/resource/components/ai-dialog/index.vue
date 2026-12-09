<template>
  <vbw-dialog
    :title="aiTitle"
    :visible="visible"
    :append-to-body="true"
    :modal-append-to-body="true"
    @cancel="onCancel"
    @confirm="onConfirm"
    width="568px"
    confirmText="保存"
    :disabled="isDisabled"
  >
    <div @click="onCancelValidate">
      <!-- AI场景包设备详情 -->
      <!-- <el-form
        inline
        :model="aiDeviceForm"
        ref="aiDeviceForm"
        label-width="86px"
      >
        <el-form-item label="资源包信息">
          <el-input
            v-model="aiDeviceForm.resourceInfo"
            disabled
            size="default"
          />
        </el-form-item>
        <el-form-item label="有效期">
          <el-input
            v-model="aiDeviceForm.expireTime"
            size="default"
            disabled
          />
        </el-form-item>
        <el-form-item label="绑定设备">
          <el-input
            v-model="aiDeviceForm.deviceName"
            size="default"
            disabled
          />
        </el-form-item>
      </el-form> -->
      <!-- 算法配置详情 -->
      <div class="ai-config">
        <!-- 算法配置标题 -->
        <div class="ai-config-title">
          <span>*</span>
          <span class="ai-config-title__label">算法配置</span>
          <el-tooltip
            content="算法分析以分钟为单位自动识别"
            placement="top-start"
            effect="dark"
          >
            <i class="el-icon-warning" />
          </el-tooltip>
        </div>
        <!-- 算法列表 -->
        <el-radio-group
          v-model="aiRadio"
          id="scroll-content"
          @change="onRadioChange"
        >
          <div
            v-for="item in radioList"
            :key="item.id"
            class="radio-item"
          :class="{ 'radio-check': isChecked(item) }"
          >
            <el-radio :label="item.algorithmName" />
            <div
              class="config-status"
            >
              <vbw-tag :text="aiStatus(item)" />
            </div>
            <!-- 阻止冒泡，防止切换算法时立即被接口数据覆盖 -->
            <el-switch
              v-model="item.isStarted"
              @click.stop
            />
          </div>
        </el-radio-group>
        <!-- 自定义滑块 -->
        <div
          id="scroll-bar"
          @mousedown="onMousedown"
          @mouseup="onMouseup"
          v-if="radioList.length > 3"
        >
          <div id="scroll-thumb" />
        </div>
        <!-- 画布以及视频播放 -->
        <div
          class="play-container"
          id="playerContainerIntel"
          @click="onDrawArea"
          v-if="aiDeviceForm.deviceName"
        >
          <vbw-player
            :isLarge="false"
            :id="videoList.id"
            :name="videoList.name"
            style="position: absolute"
            :style="`z-index:${isDrawing || drawedPoints.length >= 1 ? '9' : '14'}`"
            @getResolution="onGetResolution"
          />

          <div class="canvas-wrap">
            <canvas
              id="imgCanvas"
              ref="canvaxbox"
            />
            <!--用来和鼠标进行交互操作的canvas-->
            <canvas
              id="drawCanvas"
              ref="canvas"
              :style="{ cursor: isDrawing ? 'crosshair' : 'default' }"
            />
            <!--存储已生成的点线，避免被清空-->
            <canvas
              id="saveCanvas"
              ref="canvasSave"
            />
          </div>
        </div>
        <!-- 绘制区域 -->
        <div
          class="drawn-region"
          :class="{ 'drawn-unregion': isDrawArea }"
          v-if="aiDeviceForm.deviceName"
        >
          <!-- 绘制区域的标题 -->
          <div class="drawn-list-head">
            <span class="drawn-list-head-title">绘制区域</span>
          </div>
          <!-- 绘制区域的内容 -->
          <div class="drawn-list-content">
            <div
              v-show="!aiRadio"
              class="not-ai"
            >
              请选择配置算法
            </div>
            <div
              v-show="!drawedPoints.length && aiRadio && isDrawing"
              class="doing-region"
            >
              正在绘制中，可通过双击完成绘制
            </div>
            <div
              v-show="!drawedPoints.length && aiRadio && !isDrawing"
              class="doing-region not-region"
            >
              请
              <div style="font-weight: 700">点击</div>
              视频播放界面，绘制算法检测的区域，一个区域最多绘制10个锚点
            </div>
            <div
              v-show="drawedPoints.length > 0 && aiRadio"
              class="show-region"
            >
              <el-button
                class="region"
                type="text"
                @click="clearAll"
              >
                区域
                <i class="el-icon-error" />
              </el-button>
            </div>
          </div>
        </div>
        <!-- 正在绘制时，绘制区域不可点击 -->
        <div
          class="aside-shield"
          v-show="isDrawing"
          @click="onDrawing"
        />
        <!-- 布防设置 -->
        <div
          class="config-deploy"
          v-if="aiDeviceForm.deviceName"
          :class="{
            'unconfig-setting': isSetConfig,
          }"
          @click="onSetConfig"
        >
          <!--标题-->
          <div class="config-deploy-title">布防设置</div>
          <!--内容-->
          <div class="config-deploy-content">
            <!--离岗时长-->
            <div
              class="duration"
              v-if="isNeedIntervalTime"
            >
              <div class="duration-label">离岗时长</div>
              <el-input-number
                v-model="departureTime"
                :min="1"
                :max="60"
                :controls="false"
                step-strictly
              />
              <div class="duration-label">分钟</div>
            </div>
            <!--布防周期-->
            <div class="cycle">
              <div class="cycle-label">布防周期：</div>
              <div class="cycle-weeks">
                <div
                  class="cycle-weeks-item"
                  v-for="(item, index) in cycleList"
                  :key="index"
                  :class="{
                    'cycle-weeks-item__config': item.interval.length,
                    'cycle-weeks-item__active': currentWeek === item.weekDay,
                  }"
                  @click="onWeekConfig(item)"
                >
                  {{ STATIC_WEEK_MAP[item.weekDay] }}
                </div>
              </div>
              <el-button
                type="text"
                class="cycle-reset"
                @click="onReset"
              >
                重置
              </el-button>
            </div>
            <!--布防时段-->
            <div class="interval">
              <!--描述-->
              <div class="label">选择布防时段</div>
              <!--配置-->
              <div class="deploy">
                <!--时间轴-->
                <div class="deploy-timeline">
                  <CompTimeline
                    ref="timeline"
                    :times.sync="deployTime"
                    @change="onChangeDeployTime"
                    :isEditable="!isDrawing"
                  />
                </div>
                <!--已配置时段-->
                <div class="deploy-already">
                  <div
                    class="deploy-already-item"
                    v-for="(item, index) in deployTime"
                    :key="index"
                  >
                    <!--时段 -->
                    {{ item.split("-")[0] }}:00-{{ item.split("-")[1] }}:00
                    <!--删除图标-->
                    <i
                      class="el-icon-error"
                      @click="onDeleteDeployTime(index)"
                    />
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </vbw-dialog>
</template>

<script>
import { setAiConfig, getResourceAlgorithmList, getAiConfigInfo } from "@/api/user/resource";
import CompTimeline from "../ai-dialog-timeline";
import { deepClone } from "@/utils/common";
import { STATIC } from "@/utils/constant";
export default {
  name: "AiDialog",
  components: {
    CompTimeline,
  },
  data() {
    return {
      // 自定义滑块是否在拖拽
      isDragging: false,
      // 弹窗标题
      aiTitle: "",
      // 绑定AI设备表单
      aiDeviceForm: {
        // 资源包信息
        resourceInfo: "",
        // 绑定设备
        deviceName: "",
        // 有效期
        expireTime: "",
      },
      // 资源包id
      resourceId: "",
      // 绑定AI配置弹窗是否显示
      visible: false,
      // 算法配置中的算法列表
      radioList: [],
      // 当前绑定算法
      aiRadio: "",
      // 当前勾选算法id
      aiCheckedId: "",
      // ai算法配置情况
      aiStatusList: [],
      // 存储当前点击算法
      checkedAi: {},
      // 存储当前设备信息
      deviceInfo: {},
      // 是否在绘制
      isDrawing: false,
      // 当前播放的设备
      videoList: { ...this.STATIC_VIDEO },
      // 绘制区域(是否)
      isDrawArea: false,
      // 配置区域(是否)
      isSetConfig: false,
      // 图片宽度
      imgWidth: 1920,
      // 图片高度
      imgHeight: 1080,
      // 画布宽度
      wrapWidth: 300,
      // 画布高度
      wrapHeight: 300,
      // 绘制宽度
      canvasWidth: 300,
      // 绘制高度
      canvasHeight: 300,
      // 绘制中的点
      drawingPoints: [],
      // canvas画布
      imgCanvas: null,
      // 图像绘制上下文
      imgCtx: null,
      // 绘图用的canvas元素
      drawCanvas: null,
      // 绘图上下文
      drawCtx: null,
      // 用于保存图像的canvas元素
      saveCanvas: null,
      // 保存图像的上下文
      saveCtx: null,
      //画布分辨率宽度
      resolutionWidth: 1920,
      //画布分辨率高度
      resolutionHeight: 1080,
      // 绘制完成后的点位
      drawedPoints: [],
      // 提交数据
      submitData: [],
      //布防时段
      deployTime: [],
      //周期列表
      cycleList: deepClone(this.STATIC_CYCLE_LIST),
      // 滑块初始位置
      startX: 0,
      // 鼠标按下时的位置
      startLeft: 0,
      // 选择周期
      currentWeek: 0,
      // 离岗时长
      departureTime: 1,
      // 是否需要设置间隔时间
      isNeedIntervalTime: false,
    };
  },
  computed: {
    // 按钮是否禁用
    isDisabled() {
      // 未选择设备或算法时，禁用
      if (!this.aiDeviceForm.deviceName || !this.aiRadio) return true;
      // 当前选中算法
      const current =
        (this.radioList || []).find((item) => item.algorithmId === this.aiCheckedId) || {};
      const isStarted = !!current.isStarted;
      // 当算法处于开启状态且未配置任一布防时段时，禁用
      if (
        isStarted &&
        !(this.cycleList || []).some((item) => Array.isArray(item.interval) && item.interval.length)
      ) {
        return true;
      }
      return false;
    },
    /**
     * 获取ai场景包名字
     */
    getAiName() {
      return this.aiDeviceForm.resourceInfo.split("，")[1];
    },
  },
  beforeCreate() {
    // 默认视频数据
    this.STATIC_VIDEO = {
      name: "",
      id: "",
    };
    //默认周期列表
    this.STATIC_CYCLE_LIST = [
      {
        weekDay: 1,
        interval: [],
      },
      {
        weekDay: 2,
        interval: [],
      },
      {
        weekDay: 3,
        interval: [],
      },
      {
        weekDay: 4,
        interval: [],
      },
      {
        weekDay: 5,
        interval: [],
      },
      {
        weekDay: 6,
        interval: [],
      },
      {
        weekDay: 7,
        interval: [],
      },
    ];
    // 画笔颜色
    this.STATIC_PEN_COLOR = "#2D68F6";
    // 绘制区域填充颜色
    this.STATIC_FILL_COLOR = "#2d68f64d";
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
  },
  methods: {
    /**
     * 单选框变化时切换算法
     * @param label 当前选中的算法名称
     */
    onRadioChange(label) {
      const target = (this.radioList || []).find((item) => item.algorithmName === label);
      if (!target) return;
      this.onChangeAi(target);
    },
    /**
     * 鼠标按下事件
     * @param e 鼠标事件
     */
    onMousedown(e) {
      e.preventDefault();
      document.addEventListener("mousemove", this.onMousemove);
      document.addEventListener("mouseup", this.onMouseup);
      this.isDragging = true;
      this.startX = e.clientX;
      this.startLeft = e.target.style.left ? parseFloat(e.target.style.left) : 0;
    },
    /**
     * 鼠标移动事件
     * @param e 鼠标事件
     */
    onMousemove(e) {
      if (!this.isDragging) return;
      let l = e.clientX - this.startX + this.startLeft;
      // 获取可滑动内容的最大长度
      const w =
        document.getElementById("scroll-content").scrollWidth - document.getElementById("scroll-content").clientWidth;
      document.getElementById("scroll-content").scrollTo((Math.max(0, Math.min(l, 50)) / 50) * w, 0);
      document.getElementById("scroll-thumb").style.left = Math.max(0, Math.min(l, 50)) + "px";
    },
    /**
     * 鼠标释放按下事件
     */
    onMouseup() {
      this.isDragging = false;
      document.removeEventListener("mousemove", this.onMousemove);
      document.removeEventListener("mouseup", this.onMouseup);
    },
    /**
     * 鼠标离开事件（包括离开父节点）
     */
    onMouseout() {
      this.isDragging = false;
    },
    /**
     * 获取摄像头分辨率
     * @param val 分辨率存储对象
     */
    onGetResolution(val) {
      this.resolutionHeight = val.basicHeight;
      this.resolutionWidth = val.basicWidth;
    },
    /**
     * 正在绘制时，不可点击布防设置
     */
    onSetConfig() {
      if (this.isDrawing) {
        this.onDrawing();
      }
    },
    /**
     * 取消区域和布防时段的校验框
     */
    onCancelValidate() {
      this.isDrawArea = false;
      this.isSetConfig = false;
    },
    /**
     * 获取资源下所有算法
     */
    getResourceAlgorithmList() {
      getResourceAlgorithmList({
        resourceId: this.resourceId,
        equipmentId: this.deviceInfo.id,
      }).then((res) => {
        const prevList = this.radioList || [];
        const list = (res.data || []).map((item) => {
          const algorithmId = item.algorithmId ?? item.id;
          const old = prevList.find((o) => o.algorithmId === algorithmId) || {};
          return {
            ...item,
            algorithmId,
            // 如果用户在界面上已经手动切过开关，则优先保留手动状态
            isStarted: old.isStarted !== undefined ? old.isStarted : item.isStarted,
          };
        });
        this.radioList = list;
        this.aiStatusList = list;
      });
    },
    /**
     * 绘制中点击其他区域提示
     */
    onDrawing() {
      this.$message.error("正在绘制中");
    },
    /**
     * 布防时段选择回调事件
     * @param val 布防时段
     */
    onChangeDeployTime(val) {
      this.cycleList.forEach((item) => {
        if (this.currentWeek === item.weekDay) item.interval = val;
      });
    },
    /**
     * 删除布防时段
     * @param index 序号
     */
    onDeleteDeployTime(index) {
      this.deployTime.splice(index, 1);
      this.$refs.timeline.changeSelectTime(this.deployTime, true);
    },
    /**
     * 确定绑定Ai场景设备
     */
    onConfirm() {
      // 首先确保绘制了区域以及布防设置
      // 检查绘制区域和布防时段
      if (!this.validateAiConfig()) return;
      // 同步当前算法的开关状态（来自列表中的 el-switch）
      const currentAlgorithm =
        this.radioList.find((item) => item.algorithmId === this.checkedAi.algorithmId) || {};
      this.checkedAi.isStarted = currentAlgorithm.isStarted;
      const aiPlanList = this.cycleList
        .filter((item) => item.interval.length)
        .map((item) => {
          return {
            algorithmId: this.checkedAi.algorithmId,
            weekDay: item.weekDay,
            cron: `0 0/1 ${this.$refs.timeline.expandRanges(item.interval)} ? * ${
              item.weekDay === 7 ? 1 : item.weekDay + 1
            }`,
          };
        });
      // 算法配置
      const alarmCfg = {
        equipmentId: this.deviceInfo.id,
        algorithmId: this.checkedAi.algorithmId,
        points: JSON.stringify(this.extractSubmitFromPolygon(this.submitData[0].polygon)),
        aiPlanList: aiPlanList,
        frequency: this.isNeedIntervalTime ? this.departureTime : "",
        isStarted: this.checkedAi.isStarted,
      };
      setAiConfig({...alarmCfg, resourceId: this.resourceId}).then(() => {
        this.$message.success(`${this.checkedAi.algorithmName}算法配置成功`);
        // 保存成功后通知父组件刷新列表，再关闭弹窗并清理缓存
        this.$emit("save-success");
        this.onCancel();
      });
    },
    /**
     * 检查绘制区域和布防时段
     */
    validateAiConfig() {
      if (!this.submitData.length) {
        this.$message.error("请确定检测区域");
        this.isDrawArea = true;
        return false;
      }
      if (!this.cycleList.some((item) => item.interval.length)) {
        this.$message.error("请确定布防时段");
        this.isSetConfig = true;
        return false;
      }
      return true;
    },
    /**
     * 将绘制坐标修改为提交格式
     * @param polygon 绘制的坐标
     */
    extractSubmitFromPolygon(polygon) {
      return Object.entries(polygon)
        .filter(([key]) => key.startsWith("x"))
        .map(([xKey]) => {
          const yKey = "y" + xKey.slice(1);
          if (Object.hasOwn(polygon, yKey)) {
            return [polygon[xKey], polygon[yKey]];
          }
        })
        .filter((point) => !!point);
    },
    /**
     * 取消绑定云存设备
     */
    onCancel() {
      this.visible = false;
      // 清空算法列表及当前算法相关缓存
      this.radioList = [];
      this.aiStatusList = [];
      this.aiCheckedId = "";
      this.aiRadio = "";
      this.checkedAi = {};
      // 清空设备与资源缓存
      this.resourceId = "";
      this.deviceInfo = {};
      this.videoList = { ...this.STATIC_VIDEO };
      this.aiDeviceForm.deviceName = "";
      this.aiDeviceForm.resourceInfo = "";
      this.submitData = [];
      this.deployTime = [];
      this.cycleList = deepClone(this.STATIC_CYCLE_LIST);
      this.$refs.timeline.changeSelectTime(this.deployTime, false);
      this.isDrawing = false;
      this.isDragging = false;
      this.isNeedIntervalTime = false;
      this.departureTime = 1;
      // 清空绘制区域以及布防设置校验
      this.isDrawArea = false;
      this.isSetConfig = false;
      // 清空已经绘制完成的点
      this.drawedPoints = [];
      // 清空画布内容并移除事件监听，避免残留状态
      if (this.saveCtx) {
        this.saveCtx.clearRect(0, 0, this.canvasWidth, this.canvasHeight);
      }
      if (this.drawCtx) {
        this.drawCtx.clearRect(0, 0, this.canvasWidth, this.canvasHeight);
      }
      if (this.drawCanvas) {
        this.drawCanvas.removeEventListener("click", this.drawImageClickFn);
        this.drawCanvas.removeEventListener("dblclick", this.drawImageDblClickFn);
        this.drawCanvas.removeEventListener("mousemove", this.drawImageMoveFn);
      }
      // 将算法列表滑块位置重置
      const thumb = document.getElementById("scroll-thumb");
      if (thumb) thumb.style.left = "";
      // 将算法列表内容位置重置
      const content = document.getElementById("scroll-content");
      if (content) content.scrollLeft = 0;
    },
    /**
     * 打开Ai算法详情弹窗
     * @param row 当前行
     */
    openDetailDialog(row) {
      this.resourceId = row.resourceId;
      this.visible = true;
      this.aiTitle = "AI配置";
      // 有效期回显
      this.aiDeviceForm.expireTime = row.startDate + "-" + row.endDate;
      // 资源包信息回显
      this.aiDeviceForm.resourceInfo = row.cloudRecordDays + "天云存储，" + row.scene;
      // 设备名回显
      this.aiDeviceForm.deviceName = row.equipmentName;
      // 存储设备id
      this.deviceInfo.id = row.equipmentId;
      // 播放视频
      this.videoList.id = row.equipmentId;
      this.videoList.name = row.equipmentName;
      // 获取当前设备下的算法
      this.getResourceAlgorithmList();
      // 重置选择周期
      this.currentWeek = 0;
    },
    /**
     * 判断当前算法是否选中
     * @param item 当前算法
     */
    isChecked(item) {
      return this.aiCheckedId === item.algorithmId && this.aiRadio;
    },
    /**
     * 获取算法配置状态
     * @param ai 当前算法
     */
    aiStatus(ai) {
      let algorithmStatus = this.aiStatusList.find((item) => item.algorithmName === ai.algorithmName) || {};
      if (this.aiCheckedId === ai.algorithmId) {
        return "正在配置";
      } else if (algorithmStatus.configured) {
        return "已完成";
      } else {
        return "未配置";
      }
    },
    /**
     * 绘图回显
     * @param {*} pointsArray 回显的数据
     */
    convertPointsToPolygon(pointsArray) {
      const newPolygonObject = {};
      for (let i = 0; i < pointsArray.length; i += 1) {
        const xKey = "x" + (i + 1);
        const yKey = "y" + (i + 1);
        newPolygonObject[xKey] = pointsArray[i][0];
        newPolygonObject[yKey] = pointsArray[i][1];
      }
      return newPolygonObject;
    },
    /**
     * 点击算法
     * @param {*} item 点击的算法
     */
    onChangeAi(item) {
      // 如果正在绘制，则禁止算法切换
      if (this.isDrawing) {
        this.onDrawing();
        return;
      }
      this.isNeedIntervalTime = item.isNeedIntervalTime;
      // 点击算法赋值
      this.aiCheckedId = item.algorithmId;
      this.aiRadio = item.algorithmName;
      // 存储当前点击的算法
      this.checkedAi = { ...item };
      // 将原有的区域数据清空
      this.drawedPoints = [];
      this.submitData = [];
      this.cycleList = deepClone(this.STATIC_CYCLE_LIST);
      // 初始化画布
      this.initCanvas();
      // 初始化画布image
      this.getImage();
      this.getResourceAlgorithmList();
      // 数据回显（区域数据与布防时间）
      this.getAiConfigInfo();
      // 渲染原有数据
      this.renderDatas();
    },
    /**
     * 获取算法配置信息
     */
    getAiConfigInfo() {
      getAiConfigInfo({
        equipmentId: this.deviceInfo.id,
        algorithmId: this.checkedAi.algorithmId,
      })
        .then((res) => {
          // 区域数据回显
          this.drawedPoints = JSON.parse(res.data.points);
          const newPolygon = this.convertPointsToPolygon(this.drawedPoints);
          this.submitData.push({ polygon: { ...newPolygon } });
          this.renderDatas();
          if (this.isNeedIntervalTime) this.departureTime = res.data.frequency;
          // 布防时间回显
          if (res.data.aiPlanList.length) {
            res.data.aiPlanList.forEach((item) => {
              // 判断cron表达式是否存在
              if (item.cron) {
                const cronList = item.cron.split(" ");
                const day = cronList[5] === "1" ? 7 : cronList[5] - 1;
                this.cycleList.forEach((cycle) => {
                  if (cycle.weekDay === day && cronList[2].length) {
                    cycle.interval = this.$refs.timeline.mergeConsecutiveNumbers(cronList[2].split(",").map(Number));
                  }
                });
              }
            });
            this.onWeekConfig(this.cycleList.find((item) => item.interval.length));
          }
        })
        .catch(() => {
          // 清空区域回显和布防时间
          this.submitData = [];
          this.deployTime = [];
          this.cycleList = deepClone(this.STATIC_CYCLE_LIST);
          this.currentWeek = 0;
        })
        .finally(() => {
          this.$refs.timeline.changeSelectTime(this.deployTime, false);
        });
    },
    /**
     * 保存绘制点坐标
     */
    savePoints() {
      // 将画布坐标数据转换成提交数据
      let objectPoints = [];
      objectPoints = this.drawedPoints.map((area) => {
        let polygon = {};
        area.forEach((point, i) => {
          polygon[`x${i + 1}`] = Math.round(
            ((point[0] * this.resolutionWidth) / this.canvasWidth).toFixed(0) * this.ratio
          );
          polygon[`y${i + 1}`] = Math.round(
            ((point[1] * this.resolutionHeight) / this.canvasHeight).toFixed(0) * this.ratio
          );
        });
        return {
          polygon: polygon,
        };
      });
      this.submitData = objectPoints;
    },
    /**
     * 初始化canvas画布
     */
    initCanvas() {
      // 初始化canvas画布 this.imgCanvas this.imgCtx
      // 绘制canvas this.drawCanvas this.drawCtx
      // 保存绘制区域 this.saveCanvas this.saveCtx
      const strArr = ["img", "draw", "save"];
      strArr.forEach((str) => {
        this[str + "Canvas"] = document.getElementById(str + "Canvas");
        this[str + "Ctx"] = this[str + "Canvas"].getContext("2d");
      });
    },
    /**
     * 初始化画布image
     */
    initImgCanvas() {
      // 计算宽高比
      // 画布宽度
      let ww = this.wrapWidth;
      // 画布高度
      let wh = this.wrapHeight;
      // 图片宽度
      let iw = this.imgWidth;
      // 图片高度
      let ih = this.imgHeight;
      if (iw / ih < ww / wh) {
        // 以高为主
        this.ratio = ih / wh;
        this.canvasHeight = wh;
        this.canvasWidth = (wh * iw) / ih;
      } else {
        // 以宽为主
        this.ratio = iw / ww;
        this.canvasWidth = ww;
        this.canvasHeight = (ww * ih) / iw;
      }
      // 初始化画布大小
      const playerContainer = document.getElementById("playerContainerIntel");
      this.canvasWidth = playerContainer.offsetWidth;
      this.canvasHeight = playerContainer.offsetHeight;
      this.imgCanvas.width = this.canvasWidth;
      this.imgCanvas.height = this.canvasHeight;
      this.drawCanvas.width = this.canvasWidth;
      this.drawCanvas.height = this.canvasHeight;
      this.saveCanvas.width = this.canvasWidth;
      this.saveCanvas.height = this.canvasHeight;
    },
    /**
     * 绘制区域
     */
    onDrawArea() {
      if (!this.aiRadio || (this.aiRadio && this.drawedPoints.length)) return;
      this.isDrawing = true;
      // 绘制逻辑
      // 鼠标单击事件
      this.drawCanvas.addEventListener("click", this.drawImageClickFn);
      // 鼠标双击事件
      this.drawCanvas.addEventListener("dblclick", this.drawImageDblClickFn);
      // 鼠标移动事件
      this.drawCanvas.addEventListener("mousemove", this.drawImageMoveFn);
    },
    /**
     * 移除区域
     */
    clearAll() {
      // 清空所有绘制区域
      this.saveCtx.clearRect(0, 0, this.canvasWidth, this.canvasHeight);
      this.drawedPoints = [];
      this.submitData = [];
      this.isDrawing = false;
    },
    /**
     * 初始化画布image
     */
    getImage() {
      this.imgWidth = 200;
      this.imgHeight = 300;
      this.initImgCanvas();
    },
    /**
     * 绘制区域中鼠标单击事件
     * @param e 事件对象
     */
    drawImageClickFn(e) {
      // e.offsetX 和 e.layerX 的使用是为了兼容不同的浏览器,如果 e.offsetX 存在,则优先使用 e.offsetX
      if (e.offsetX || e.layerX) {
        let pointX = !e.offsetX ? e.layerX : e.offsetX;
        let pointY = !e.offsetY ? e.layerY : e.offsetY;
        // 记录正在绘制时存储的最后一个点
        let lastPoint = this.drawingPoints[this.drawingPoints.length - 1] || [];
        // 比较最新点和上一次绘制的点是否相同
        // 如果两者在 X 轴或 Y 轴上的值不同,说明鼠标位置发生了变化,则存储
        if (lastPoint[0] !== pointX || lastPoint[1] !== pointY) {
          this.drawingPoints.push([pointX, pointY]);
        }
      }
      // 对统计人流算法进行特殊处理
      const isAiCrowd = STATIC.AI_CROWD_CODE === this.checkedAi.algorithmCode && this.drawingPoints.length === 2;
      // 当绘制点大于等于10个时，自动触发双击事件
      if (isAiCrowd || this.drawingPoints.length >= 10) {
        this.drawImageDblClickFn(e);
      }
    },
    /**
     * 绘制区域中鼠标移动事件
     * @param e 事件对象
     */
    drawImageMoveFn(e) {
      let drawCtx = this.drawCtx;
      if (e.offsetX || e.layerX) {
        let pointX = !e.offsetX ? e.layerX : e.offsetX;
        let pointY = !e.offsetY ? e.layerY : e.offsetY;
        // 清除绘制中的矩形区域内容
        drawCtx.clearRect(0, 0, this.canvasWidth, this.canvasHeight);
        // 设置填充颜色
        drawCtx.fillStyle = this.STATIC_PEN_COLOR;
        // 单击后滑动将滑动前的点画出来(圆点)
        this.drawingPoints.forEach((item) => {
          drawCtx.beginPath();
          drawCtx.arc(...item, 6, 0, 180);
          // 填充
          drawCtx.fill();
        });

        // 保存当前绘制上下文状态
        drawCtx.save();
        // 开始新路径
        drawCtx.beginPath();
        // 遍历 drawingPoints 数组中的每个点，并将这些点依次连接起来
        this.drawingPoints.forEach((item) => {
          drawCtx.lineTo(...item);
        });
        // 连接到当前点
        drawCtx.lineTo(pointX, pointY);
        // 设置线条宽度
        drawCtx.lineWidth = "3";
        // 设置描边区域颜色
        drawCtx.strokeStyle = this.STATIC_PEN_COLOR;
        // 填充颜色
        drawCtx.fillStyle = this.STATIC_FILL_COLOR;
        // 描边当前路径
        drawCtx.stroke();
        // 填充
        drawCtx.fill();
        // 恢复之前的绘图状态
        drawCtx.restore();
      }
    },
    /**
     * 绘制区域中鼠标双击事件
     * @param e 事件对象
     */
    drawImageDblClickFn(e) {
      // 对统计人流算法进行特殊处理
      const isAiCrowd = STATIC.AI_CROWD_CODE === this.checkedAi.algorithmCode && this.drawingPoints.length === 2;
      if (isAiCrowd || this.drawingPoints.length >= 3) {
        if (e.offsetX || e.layerX) {
          let pointX = !e.offsetX ? e.layerX : e.offsetX;
          let pointY = !e.offsetY ? e.layerY : e.offsetY;
          let lastPoint = this.drawingPoints[this.drawingPoints.length - 1] || [];
          if (lastPoint[0] !== pointX || lastPoint[1] !== pointY) {
            this.drawingPoints.push([pointX, pointY]);
          }
        }
        // 绘制区域至保存图层
        this.drawSaveArea(this.drawingPoints);
        this.drawedPoints.push(this.drawingPoints);
        this.savePoints();
        // 清除绘画区域
        this.overLogic();
      } else {
        if (STATIC.AI_CROWD_CODE === this.checkedAi.algorithmCode && this.drawingPoints.length < 2)
          this.$message.error("该算法只能绘制两个锚点");
        else this.$message.error("请至少绘制三个锚点");
      }
    },
    /**
     * 清除绘画区域
     */
    overLogic() {
      // 清空绘制图层
      this.drawCtx.clearRect(0, 0, this.canvasWidth, this.canvasHeight);
      this.drawingPoints = [];
      this.isDrawing = false;
      // 绘制结束逻辑
      this.drawCanvas.removeEventListener("click", this.drawImageClickFn);
      this.drawCanvas.removeEventListener("dblclick", this.drawImageDblClickFn);
      this.drawCanvas.removeEventListener("mousemove", this.drawImageMoveFn);
    },
    /**
     * 绘制区域至保存图层
     * @param points 绘制点
     */
    drawSaveArea(points) {
      if (points.length === 0) return;
      this.saveCtx.save();
      this.saveCtx.beginPath();
      points.forEach((item) => {
        this.saveCtx.lineTo(...item);
      });
      this.saveCtx.closePath();
      this.saveCtx.lineWidth = "2";
      this.saveCtx.fillStyle = this.STATIC_FILL_COLOR;
      this.saveCtx.strokeStyle = this.STATIC_PEN_COLOR;
      this.saveCtx.stroke();
      //填充
      this.saveCtx.fill();
      this.saveCtx.restore();
    },
    /**
     * 渲染原有数据
     */
    renderDatas() {
      // 将提交数据数据转换成画布坐标
      this.drawedPoints = this.submitData.map((item) => {
        let polygon = item.polygon;
        let points = [];
        for (let i = 1; i < Object.keys(polygon).length / 2 + 1; i++) {
          if (!isNaN(polygon[`x${i}`]) && !isNaN(polygon[`y${i}`])) {
            points.push([
              ((polygon[`x${i}`] / this.resolutionWidth) * this.canvasWidth).toFixed(0) / this.ratio,
              ((polygon[`y${i}`] / this.resolutionHeight) * this.canvasHeight).toFixed(0) / this.ratio,
            ]);
          }
        }
        this.drawSaveArea(points);
        return points;
      });
    },
    /**
     * 重置周期布防时段
     */
    onReset() {
      this.cycleList.forEach((item) => {
        if (this.currentWeek === item.weekDay) item.interval = [];
      });
      this.deployTime = [];
      this.$refs.timeline.changeSelectTime(this.deployTime, false);
    },
    /**
     * 周期布防时段配置
     * @param info 布防周期数据
     */
    onWeekConfig(info) {
      this.currentWeek = info.weekDay;
      this.deployTime = info.interval;
      this.$refs.timeline.changeSelectTime(this.deployTime, false);
    },
  },
};
</script>

<style scoped lang="scss">
::-webkit-scrollbar {
  background: #f6f7f9;
  height: 0;
}
::v-deep .el-dialog {
  margin-top: 5vh !important;
  margin-bottom: 25px !important;
  &__body {
    overflow: auto;
    max-height: 741px !important;
    .el-form {
      &-item {
        margin-bottom: 16px;
        &__label {
          padding-right: 16px;
        }
      }
    }
    .ai-config {
      position: relative;
      &-title {
        display: flex;
        align-items: center;
        span:first-child {
          color: #f56c6c;
        }
        &__label {
          padding: 0 6px;
        }
        .el-icon-warning {
          width: 14px;
          height: 14px;
          cursor: pointer;
          color: #bfbfbf;
        }
      }
      .el-radio-group {
        margin-top: 11px;
        margin-bottom: 8px;
        height: 54px;
        align-items: center;
        background: #f6f7fe;
        border-radius: 20px;
        display: flex;
        justify-content: space-around;
        overflow-x: auto;
        .radio-item {
          display: flex;
          align-items: center;
          height: 50px;
          border-radius: 20px;
          flex-direction: column;
          justify-content: space-evenly;
          .el-radio__input.is-checked + .el-radio__label {
            color: #2d68f6;
          }
          .el-radio {
            color: #000000d9;
            font-weight: 400;
          }
          .config-status {
            .vbw-tag-circle {
              font-size: 10px;
            }
          }
        }
        .radio-check {
          display: flex;
          align-items: center;
          background: #e0e7fd;
          height: 50px;
          border-radius: 20px;
          .el-radio {
            .el-radio_label {
              color: red !important;
            }
          }
        }
        .el-radio {
          margin-right: 33px;
          margin-left: 20px;
        }
        .el-radio__inner,
        .el-radio__inner::after {
          width: 0;
          height: 0;
          border: 0;
          background-color: #e0e7fd;
        }
      }
      #scroll-bar {
        width: 122px;
        height: 6px;
        border-radius: 6px;
        background: #f5f7fa;
        margin: auto;
        margin-bottom: 10px;
        cursor: pointer;
        #scroll-thumb {
          border-radius: 6px;
          width: 72px;
          height: 100%;
          background: #d8d8d8;
          position: relative;
        }
      }
      .play-container {
        width: 100%;
        position: relative;
        height: 280px;
        user-select: none;
        .vbw-player {
          border-radius: 4px;
          .reload {
            &:hover {
              opacity: 0.8;
            }
            &:active {
              color: #0043e2;
            }
            &:focus {
              color: #2d68f6;
            }
          }
        }
        .canvas-wrap {
          height: 100%;
          width: 100%;
          margin: 0 auto;
          border-width: 3px;
          border-color: #333;
          position: relative;
        }
        #imgCanvas,
        #drawCanvas,
        #saveCanvas {
          background: rgba(255, 0, 255, 0);
          position: absolute;
          width: 100%;
          height: 100%;
          top: 0;
          left: 0;
        }
        #drawCanvas {
          z-index: 13 !important;
        }
        #saveCanvas {
          z-index: 12 !important;
        }
      }
      .drawn-region {
        width: 100%;
        height: 86px;
        position: relative;
        border: 1px solid #0000001a;
        border-radius: 4px;
        overflow: auto;
        margin-top: 8px;
        box-sizing: content-box;
        .not-ai {
          font-weight: 400;
          font-size: 14px;
          color: #00000073;
          line-height: 24px;
          position: absolute;
          top: 50%;
          transform: translateY(-50%);
          width: 100%;
          text-align: center;
        }
        .drawn-list-head {
          width: 100%;
          height: 40px;
          line-height: 40px;
          background: #f2f5f9;
          border-radius: 4px 4px 0 0;
          text-align: left;
          &-title {
            margin-left: 16px;
            font-family: PingFangSC-Medium, sans-serif;
            font-weight: 500;
            font-size: 12px;
            color: #000000d9;
            // 防止双击时出现选中效果
            user-select: none;
          }
          .drawning {
            width: 28px;
            height: 24px;
            font-weight: 400;
            font-size: 14px;
            color: #00000073;
            line-height: 24px;
            margin-left: 10px;
          }
        }
        .drawn-list-content {
          height: 44px;
          width: 100%;
          border-top: 1px solid #f0f0f0;
          position: relative;
          .doing-region {
            font-weight: 400;
            font-size: 14px;
            color: #00000073;
            line-height: 24px;
            position: absolute;
            top: 50%;
            transform: translateY(-50%);
            /* 可根据需要调整宽度 */
            width: 100%;
            /* 水平居中，如果需要 */
            text-align: center;
            user-select: none;
          }
          .not-region {
            display: flex;
            margin-left: 22px;
          }
          .show-region {
            display: flex;
            height: 44px;
            padding: 0 16px;
            box-sizing: border-box;
            align-items: center;
            span {
              display: flex;
              align-items: center;
              white-space: nowrap;
              height: 100%;
              line-height: 14px;
            }
            .region {
              display: flex;
              white-space: nowrap;
              height: 28px;
              line-height: 10px;
              padding: 6px 16px;
              font-weight: 400;
              font-size: 12px;
              color: #2d68f6;
              border: 1px solid #2d68f6;
              border-radius: 2px;
              .el-icon-error {
                margin-left: 5px;
                color: #2d68f6;
                width: 12px;
                height: 12px;
              }
            }
          }
        }
      }
      .drawn-unregion {
        border: 1px solid red;
      }
      .aside-shield {
        position: absolute;
        width: 100%;
        height: 25%;
        top: 67%;
        right: 0;
        z-index: 200;
      }
      .config-deploy {
        width: 100%;
        margin-top: 8px;
        border-radius: 4px;
        border: 1px solid #d9e0ea;
        &-title {
          width: 100%;
          height: 40px;
          background: #f6f7f9;
          padding: 8px 16px;
          border-radius: 4px 4px 0 0;
          box-sizing: border-box;
          font-family: PingFangSC-Medium, sans-serif;
          font-weight: 500;
          font-size: 12px;
          color: #000000d9;
          line-height: 24px;
        }
        &-content {
          width: 100%;
          height: calc(100% - 40px);
          padding: 10px 8px;
          box-sizing: border-box;
          overflow: auto;
          .duration {
            width: 100%;
            height: 32px;
            display: flex;
            margin-bottom: 10px;
            align-items: center;
            &-label {
              height: 22px;
              font-weight: 400;
              font-size: 14px;
              color: #000000;
              line-height: 22px;
              margin-right: 16px;
            }
            .el-input-number--small {
              width: 198px;
              margin-right: 16px;
              .el-input--small {
                width: 100%;
                & .el-input__inner {
                  width: 100%;
                }
              }
            }
          }
          .cycle {
            width: 100%;
            display: flex;
            align-items: center;
            margin-bottom: 12px;
            &-label {
              width: 55px;
              height: 22px;
              font-weight: 400;
              font-size: 11px;
              color: #000000d9;
              text-align: right;
              line-height: 22px;
              margin-right: 7px;
            }
            &-weeks {
              width: calc(100% - 93px);
              height: 28px;
              display: flex;
              gap: 8px;
              &-item {
                width: calc((100% - 48px) / 7);
                height: 100%;
                background: #ffffff;
                border: 1px solid #d9d9d9;
                border-radius: 2px;
                text-align: center;
                box-sizing: border-box;
                line-height: 28px;
                font-weight: 400;
                font-size: 12px;
                color: #000000a6;
                cursor: pointer;
                &__config {
                  border: 1px solid #2d68f6;
                  color: #2d68f6;
                }
                &__active {
                  border: 1px solid #2d68f6;
                  color: #2d68f6;
                  background: #f2f5f9;
                }
              }
            }
            &-reset {
              width: 24px;
              height: 16px;
              font-weight: 400;
              font-size: 12px;
              color: #2d68f6;
              line-height: 16px;
              margin-left: 7px;
            }
          }
          .interval {
            width: 100%;
            display: flex;
            flex-direction: column;
            align-items: center;
            .label {
              width: 98px;
              height: 22px;
              font-weight: 400;
              font-size: 12px;
              color: #000000d9;
              margin-bottom: 12px;
              text-align: center;
              margin-left: -8px;
            }
            .deploy {
              width: 100%;
              &-already {
                width: 100%;
                min-height: 32px;
                display: flex;
                flex-wrap: wrap;
                &-item {
                  width: 118px;
                  height: 32px;
                  font-weight: 400;
                  font-size: 12px;
                  color: #2d68f6;
                  display: flex;
                  align-items: center;
                  padding: 5px 12px;
                  box-sizing: border-box;
                  position: relative;

                  margin-bottom: 8px;
                  .el-icon-error {
                    margin-left: 5px;
                    cursor: pointer;
                    color: #8c8c8c;
                  }
                }
              }
              &-timeline {
                width: 100%;
                height: 40px;
                padding: 0 10px;
                box-sizing: border-box;
              }
            }
          }

          &::-webkit-scrollbar {
            width: 5px;
          }
          &::-webkit-scrollbar-thumb {
            background-color: #eeeeee;
            border-radius: 5px;
            cursor: pointer;
          }
        }
      }
      .unconfig-setting {
        border: 1px solid red;
      }
    }
  }
}
::v-deep .el-radio:focus:not(.is-focus):not(:active):not(.is-disabled) .el-radio__inner {
  -webkit-box-shadow: none !important;
  box-shadow: none !important;
}
</style>
