<template>
  <!--配置信息-->
  <view
    class="device-setting"
    :style="{
      '--nav-bar-height': navBarHeight + 'px',
    }"
  >
    <vba-navbar text="配置信息" />
    <view class="device-setting-body">
      <u--form ref="settingForm" :model="deviceForm" :rules="rules">
        <view class="form-subtitle" v-if="isScan && !isEdit"> 接入方式   
          <u-icon name="question-circle-fill" @click="showTooltip('AccessType')"></u-icon>
        </view>
        <view class="form-content" v-if="isScan && !isEdit">
          <u-form-item prop="deviceAccessType" @click="onOpenAccessType">
            <view class="form-item">
              <view class="form-item-title-2">接入方式</view>
              <u-input
                v-model="deviceAccessType"
                inputAlign="right"
                disabled
                style="pointer-events: none"
                disabledColor="#ffffff"
                placeholder="请选择接入方式"
                :customStyle="customTextStyle"
                :placeholderStyle="placeholderStyle"
              ></u-input>
              <u-icon name="arrow-right" />
            </view>
          </u-form-item>
        </view>
        <view class="form-subtitle" v-if="isScan">
          {{ `设备${codeType === "MAC" ? "Mac地址" : "SN码"}信息` }}
        </view>
        <view class="form-content" v-if="isScan">
          <u-form-item prop="macAddress">
            <view class="form-item">
              <view class="form-item-title">{{
                codeType === "MAC" ? "Mac地址" : "SN码"
              }}</view>
              <u-input
                v-model="deviceForm.macAddress"
                inputAlign="right"
                :customStyle="customTextStyle"
                placeholder="请输入Mac地址或SN码"
                :placeholderStyle="placeholderStyle"
                :disabled="isEdit"
                disabledColor="#ffffff"
              />
              <view class="form-item-line" />
              <u-icon
                name="scan"
                color="#4470FF"
                size="48rpx"
                @click="onScanQrcode"
              />
            </view>
          </u-form-item>
        </view>
        <view class="form-subtitle">设备信息（必填）</view>
        <view class="form-content">
          <u-form-item
            prop="type"
            v-if="isHand"
            key="type"
            @click="onOpenPicker('deviceType')"
          >
            <view class="form-item">
              <view class="form-item-title">设备类型</view>
              <u-input
                v-model="deviceForm.type"
                placeholder="请选择设备类型"
                disabled
                disabledColor="#ffffff"
                inputAlign="right"
                style="pointer-events: none"
                :placeholderStyle="placeholderStyle"
                :customStyle="customTextStyle"
              />
              <u-icon name="arrow-right" color="#8E8E8E" />
            </view>
          </u-form-item>
          <view class="nvr-tabs" v-if="isNvr && !isEdit">
            <view class="nvr-tabs-container">
              <view 
                class="nvr-tab-item" 
                :class="{ 'active': activeNvrTab === 0 }"
                @click="onChangeNvrTab({ index: 0 })"
              >
                <text class="nvr-tab-text">添加新的NVR设备</text>
              </view>
              <view 
                class="nvr-tab-item" 
                :class="{ 'active': activeNvrTab === 1 }"
                @click="onChangeNvrTab({ index: 1 })"
              >
                <text class="nvr-tab-text">为现有NVR设备添加通道</text>
              </view>
            </view>
          </view>
          <u-line v-if="isHand" />
          <u-form-item
            prop="industry"
            v-if="isHand && (isEdit || !(isNvr && nvrDeviceType === 1))"
            key="industry"
            @click="onOpenPicker('industry')"
          >
            <view class="form-item">
              <view class="form-item-title">所属行业</view>
              <u-input
                v-model="deviceForm.industry"
                placeholder="请选择所属行业"
                disabled
                disabledColor="#ffffff"
                inputAlign="right"
                style="pointer-events: none"
                :placeholderStyle="placeholderStyle"
                :customStyle="customTextStyle"
              />
              <u-icon name="arrow-right" color="#8E8E8E" />
            </view>
          </u-form-item>
          <u-line v-if="isHand && !(isNvr && nvrDeviceType === 1)" />
          <u-form-item prop="name">
            <view class="form-item">
              <view class="form-item-title">设备名称</view>
              <u-input
                v-model="deviceForm.name"
                placeholder="请输入设备名称"
                inputAlign="right"
                maxlength="50"
                :placeholderStyle="placeholderStyle"
                :disabled="isExist || isEdit"
                disabledColor="#ffffff"
                :customStyle="customTextStyle"
              />
            </view>
          </u-form-item>
          <u-line />
          <u-form-item prop="areaName" @click="onOpenArea" v-if="isEdit || !(isNvr && nvrDeviceType === 1)">
            <view class="form-item">
              <view class="form-item-title">行政区域</view>
              <u-input
                v-model="deviceForm.areaName"
                placeholder="请选择行政区域"
                disabled
                disabledColor="#ffffff"
                inputAlign="right"
                style="pointer-events: none"
                :placeholderStyle="placeholderStyle"
                :customStyle="customTextStyle"
              />
              <u-icon name="arrow-right" color="#8E8E8E" />
            </view>
          </u-form-item>
          <u-line v-if="isHand" />
          <u-form-item prop="deviceId" v-if="isHand" key="deviceId" @click="onOpenDeviceIdPicker">
            <view class="form-item" style="justify-content: space-between;">
              <view class="form-item-title">设备编号</view>
              <!-- 为现有NVR设备添加通道时，使用下拉选择框 -->
              <view v-if="isNvr && nvrDeviceType === 1" style="display: flex; flex-direction: row;">
                <u-input
                  v-model="deviceForm.deviceId"
                  placeholder="请选择设备编号"
                  inputAlign="right"
                  :placeholderStyle="placeholderStyle"
                  disabled
                  disabledColor="#ffffff"
                  :customStyle="customTextStyle"
                />
                <u-icon
                  name="arrow-right"
                  color="#8E8E8E"
                />
              </view>
              <!-- 添加新NVR设备时，使用输入框（自动生成） -->
              <u-input
                v-else
                v-model="deviceForm.deviceId"
                placeholder="请输入设备编号"
                inputAlign="right"
                :placeholderStyle="placeholderStyle"
                :disabled="isEdit || (isNvr && nvrDeviceType === 0)"
                disabledColor="#ffffff"
                :customStyle="customTextStyle"
              />
            </view>
          </u-form-item>
        </view>
        <view class="form-subtitle" v-if="isNvr"> 设备通道信息 </view>
        <view class="channel form-content" v-if="isNvr">
          <!--通道数量-->
          <u-form-item prop="channelCount">
            <view class="channel-count">
              <text class="label">通道数量：</text>
              <u-number-box
                :value="deviceForm.channelCount"
                :min="0"
                :max="60"
                integer
                :disabled="!deviceForm.deviceId || isEdit"
                @change="onChangeCount"
              />
            </view>
          </u-form-item>
          <!--通道列表-->
          <view class="channel-list">
            <view
              class="channel-list-item"
              v-for="(item, index) in channelList"
              :key="index"
            >
              <text class="label">通道编号</text>
              <text class="code">{{ item }}</text>
              <u-icon
                name="close-circle-fill"
                color="rgba(140, 145, 161, 0.5)"
                size="12"
                @click="onRemoveChannel(index)"
              />
            </view>
          </view>
        </view>
        <view class="form-subtitle">资源包信息（必填）</view>
        <view class="form-content">
          <u-form-item prop="resourcePackageName" @click="onSelectSource">
            <view class="form-item">
              <view class="form-item-title">资源关联包</view>
              <u-input
                v-model="deviceForm.resourcePackageName"
                :placeholder="isSelectSource ? '' : '请选择资源包'"
                disabled
                disabledColor="#ffffff"
                inputAlign="right"
                style="pointer-events: none"
                :placeholderStyle="placeholderStyle"
              />
              <u-icon
                :name="isSelectSource ? 'arrow-down' : 'arrow-right'"
                color="#8E8E8E"
              />
            </view>
          </u-form-item>
        </view>
        <view v-if="isMeiTuanSourceBag == 1" class="form-content">
          <u-form-item prop="creditCode">
            <view class="form-item">
              <view class="form-item-title">统一社会信用代码</view>
              <u-input
                v-model="deviceForm.creditCode"
                inputAlign="right"
                :customStyle="customTextStyle"
                placeholder="请输入代码"
                :placeholderStyle="placeholderStyle"
                :disabled="isOverTime || isMeituan"
                disabledColor="#ffffff"
              />
              <!-- <view class="form-item-line" />
              <view style="margin-left: 10rpx">
                <u-icon
                  name="scan"
                  color="#4470FF"
                  size="48rpx"
                  @click="handleCameraShow"
                />
              </view> -->
            </view>
          </u-form-item>
        </view>


      <view v-if="isSelectSource" class="source-list">
        <source-bag
          v-for="(item, index) in sourceBags"
          :key="index"
          :sourceItem="item"
          :currentResourceId="currentSourceId"
          @selectSourceBag="onSelectedSourceBag"
        />
      </view>

      <view class="form-subtitle" v-if="isScan && !isEdit && deviceAccessType == '无线接入'"> Wi-Fi设置
        <u-icon name="question-circle-fill" @click="showTooltip('Wifi')"></u-icon>
      </view>
        <view class="form-content" v-if="isScan && !isEdit && deviceAccessType == '无线接入'">
          <u-form-item prop="ssid">
            <view class="form-item">
              <view class="form-item-title">WLAN名称</view>
              <u-input
                v-model="deviceForm.ssid"
                inputAlign="right"
                disabledColor="#ffffff"
                maxlength="32"
                minlength="1"
                placeholder="请选择/输入WLAN名称"
                :customStyle="customTextStyle"
                :placeholderStyle="placeholderStyle"
              ></u-input>
              <u-icon name="arrow-right" @click="onSelectWlanName"/>
            </view>
          </u-form-item>
          <u-form-item prop="psword">
            <view class="form-item">
              <view class="form-item-title-2">密码</view>
              <u-input
                v-model="deviceForm.psword"
                inputAlign="right"
                disabledColor="#ffffff"
                placeholder="请输入Wi-Fi密码"
                maxlength="64"
                :customStyle="customTextStyle"
                :placeholderStyle="placeholderStyle"
              ></u-input>
            </view>
          </u-form-item>
          <u-form-item>
            <u-button color="#436FFF" text="生成联网二维码" @click="generateUQRCode"></u-button>
          </u-form-item>
          <u-form-item>
            <view class="form-item-qr-code" v-if="qecodeShow">
              <view class="qr-title">摄像头扫描二维码联网</view>
              <canvas ref="qrCanvas"  canvas-id="qrCanvas"  class="qr-code-placeholder" @click="onClickScanQrcode"></canvas>
              <view class="qr-desc">摄像头通电后扫描此二维码自动连接Wi-Fi</view>
            </view>
          </u-form-item>
        </view>

      </u--form>
    </view>
    <view class="device-setting-footer">
      <vba-button
        :text="isEdit ? '保存' : '确认添加'"
        :disabled="isRegister"
        :loading="isWaiting"
        @click="onConfirm"
      />
    </view>
    <area-picker ref="areaPicker" @confirm="onConfirmArea" />
    <!--设备类型与所属行业弹出层-->
    <comp-picker ref="typePicker" @confirm="onConfirmType" />
    <!-- 接入方式弹出层 -->
    <access-type-picker ref="accessTypePicker" @confirm="onConfirmAccessType" />
    <!-- 选择WLAN名称弹出层 -->
    <WifiSelect ref="wifiselect" @confirm="onSelectWlanNameConfirm"></WifiSelect>
  </view>
</template>

<script>
import vbaButton from "@/components/vba-button/vba-button.vue";
import sourceBag from "@/pages/device/setting/components/source-bag";
import areaPicker from "@/pages/device/setting/components/area-picker";
import CompPicker from "./components/comp-picker/index.vue";
import AccessTypePicker from "./components/access-type-picker/index.vue";
import WifiSelect from "@/pages/device/wifi-select/index.vue";
import {
  getResPackageList,
  addDevice,
  checkDevice,
  generateDeviceId,
  addDeviceManual,
  generateChannelId,
  updateDevice,
  getDeviceDetail,
  getNvrDeviceIds,
  getAreaList,
  getRegionId
} from "@/api/device/setting";
import { regEx, STATIC } from "@/utils/constant";
import { toast } from "@/plugins/message";
import UQRCode  from 'uqrcodejs'

export default {
  components: { vbaButton, sourceBag, areaPicker, CompPicker, AccessTypePicker, WifiSelect},
  name: "device-setting",
  data() {
    return {
      // code类型: MAC/SN
      codeType: "SN",
      // 扫描失败
      scanFailText: "不支持的设备，请重新扫描",
      // placeholder样式
      placeholderStyle: "color: '#222222';opacity: 0.5;",
      //设备信息
      deviceForm: { ...this.initForm },
      //资源包列表
      sourceBags: [],
      //是否选择资源包
      isSelectSource: false,
      //设备是否已存在
      isExist: false,
      // 表单验证规则
      rules: {
        macAddress: [
          {
            required: true,
            message: "请输入Mac地址或SN码",
            trigger: ["blur", "change"],
          },
          {
            trigger: ["blur", "change"],
            validator: (rule, value, callback) => {
              if (regEx.huaweiSn.test(value)) {
                return callback(new Error("输入异常，华为设备请扫描零配置码添加"));
              }
              return callback();
            },
          },
          {
            pattern: regEx.sn,
            message: "请输入正确的Mac地址或SN码",
            trigger: ["blur", "change"],
          },
        ],
        name: [
          {
            required: true,
            message: "请输入设备名称",
            trigger: ["blur", "change"],
          },
          // {
          //   pattern: regEx.deviceName,
          //   message: "请输入中文/英文数字组合",
          //   trigger: ["blur", "change"],
          // },
        ],
        areaName: [
          {
            required: true,
            message: "请选择行政区域",
            trigger: ["blur", "change"],
          },
        ],
        resourcePackageName: [
          {
            required: true,
            message: "请选择资源包",
            trigger: ["blur", "change"],
          },
        ],
        type: [
          {
            required: true,
            message: "请选择设备类型",
            trigger: ["blur", "change"],
          },
        ],
        deviceId: [
          {
            required: true,
            message: "请输入设备编号",
            trigger: ["blur", "change"],
          },
        ],
        industry: [
          {
            required: true,
            message: "请选择所属行业",
            trigger: ["blur", "change"],
          },
        ],
        channelCount: [
          {
            required: true,
            trigger: ["blur", "change"],
            validator: (rule, value, callback) => {
              if (value === 0) {
                return callback(new Error("请添加通道信息"));
              } else {
                return callback();
              }
            },
          },
        ],
        creditCode: [
          {
            required: true,
            message: "请输入统一社会信用代码",
            trigger: "blur",
          },
          // {
          //   pattern: /^[A-Z0-9]{18}$/,
          //   message: "18位大写字母或数字",
          //   trigger: "blur",
          // },
        ],
        ssid: [
          {
            required: true,
            message: "请选择或输入WLAN名称",
            trigger: "blur",
          },
          {
            length: 32,
            message: "WLAN名称为32位",
            trigger: "blur",
          },
        ],
        psword: [
          // {
          //   required: true,
          //   message: "请输入Wi-Fi密码",
          //   trigger: ["blur", "change"],
          // },
          // {
          //   validator: (rule, value, callback) => {
          //     if (value && (value.length < 8 || value.length > 64)) {
          //       return callback(new Error("密码长度为8-64位"));
          //     }
          //     return callback();
          //   },
          //   trigger: ["blur", "change"],
          // },
        ],
      },
      // 设备接入类型，默认扫码接入
      accessType: "scan",
      // 操作类型，接入设备还是编辑设备
      operateType: "add",
      // 名称与编码映射（设备类型、所属行业、行政区域）
      relationship: {
        type: "",
        industry: "",
        area: "",
      },
      // 通道列表
      channelList: [],
      // 设备id
      currentId: "",
      // 编辑时设备所选资源包编号
      currentSourceId: "",
      // 设备是否已注册
      isRegister: false,
      // 是否等待中
      isWaiting: false,

      // 美团资源包
      isMeiTuanSourceBag: 0,
      // 过期时间
      isOverTime: false,
      // 是否绑定
      isMeituan: false,
      // 设备接入方式
      deviceAccessType: "有线接入",
      // 展示二维码
      qecodeShow:false,
      // NVR 选项卡
      nvrTabs: [
        { name: '添加新的NVR设备' },
        { name: '为现有NVR设备添加通道' },
      ],
      activeNvrTab: 0,
      // NVR设备类型：0-添加新的NVR设备，1-为现有NVR设备添加通道
      nvrDeviceType: 0,
      // 保存表单数据，用于tabs切换时恢复
      savedFormData: {
        newDevice: {}, // 添加新设备时的表单数据
        existingDevice: {}, // 为现有设备添加通道时的表单数据
      },
    };
  },
  beforeCreate() {
    this.initForm = {
      //mac地址
      macAddress: "",
      //设备名称
      name: "",
      //区域名称
      areaName: "",
      //区域编码
      areaCode: "",
      //资源包ID
      resourcePackageId: "",
      //资源包名
      resourcePackageName: "",
      //设备类型
      type: "",
      //设备编号
      deviceId: "",
      // 所属行业
      industry: "",
      // 通道数量
      channelCount: 0,
      // 统一社会信用代码
      creditCode: "",
      // WLAN名称
      ssid: "",
      // WLAN密码
      psword: "",
      // 接入类型
      networkType: "wired",
    };
  },
  created() {
    if ( !this.isEdit ) {
      this.getRegionId();
    }
  },
  computed: {
    navBarHeight() {
      return this.$store.state.system.navBarHeight;
    },
    // 是否扫码接入
    isScan() {
      return this.accessType === "scan";
    },
    // 是否手动接入
    isHand() {
      return this.accessType === "hand";
    },
    // 设备类型是否为NVR
    isNvr() {
      return this.deviceForm.type === "NVR";
    },
    // 是否编辑设备
    isEdit() {
      return this.operateType === "edit";
    },
    // 自定义输入文本样式
    customTextStyle() {
      return this.isEdit ? { opacity: 0.5 } : {};
    },
  },
  watch: {
    // 监听设备名称
    "deviceForm.name": {
      handler() {
        this.$refs.settingForm.validateField("name");
      },
    },
    // 监听区域名称
    "deviceForm.areaName": {
      handler() {
        this.$refs.settingForm.validateField("areaName");
      },
    },
    // 监听资源包名称
    "deviceForm.resourcePackageName": {
      handler() {
        this.$refs.settingForm.validateField("resourcePackageName");
      },
    },
    // 监听设备类型
    "deviceForm.type": {
      handler() {
        this.$refs.settingForm.validateField("type");
      },
    },
    // 监听所属行业
    "deviceForm.industry": {
      handler() {
        this.$refs.settingForm.validateField("industry");
      },
    },
    // 监听通道数量
    "deviceForm.channelCount": {
      handler() {
        this.$refs.settingForm.validateField("channelCount");
      },
    },
    // 监听WLAN名称
    "deviceForm.ssid": {
      handler() {
        this.$refs.settingForm.validateField("ssid");
      },
    },
    // 监听设备类型、所属行业、行政区域变化
    relationship: {
      handler(newVal) {
        // 判断是否所有属性均不为空，且不是为现有NVR设备添加通道的情况
        if (Object.values(newVal).every(Boolean) && !(this.isNvr && this.nvrDeviceType === 1)) {
          this.generateDeviceId();
        }
      },
      deep: true,
    },
    // 监听MAC地址或SN码
    "deviceForm.macAddress": {
      handler(newVal) {
        newVal && this.$refs.settingForm.validateField("macAddress");
        // 判断是否存在值，格式正确，接入设备
        if (newVal && regEx.sn.test(newVal) && !this.isEdit) {
          uni.$u.debounce(this.checkDeviceStatus, 1500, false);
        }
      },
    },
  },
  onLoad(options) {
    this.accessType = options.accessType;
    this.operateType = options.operateType;
    if (this.isEdit) {
      this.getDeviceDetail(options.equipmentId, options.resourceId);
    }
  },
  methods: {
    getRegionId(){
      getRegionId().then((res)=>{
        this.deviceForm.areaName = res.data.areaName;
        this.deviceForm.areaCode = res.data.areaCode;
        this.relationship.area = res.data.areaCode;
      })
    },
    /**
     * 点击扫描二维码
     */
    onScanQrcode() {
      if (this.isEdit) return;
      uni.scanCode({
        scanType: ["barCode", "qrCode", "datamatrix", "pdf417"],
        success: (res) => {
          try {
            //判断是否为json字符串
            const obj = JSON.parse(res.result);
            let macAddress = obj.MAC ? obj.MAC : obj.SN;
            if (macAddress) {
              this.isExist = false;
              this.codeType = obj.MAC ? "MAC" : "SN";
              this.deviceForm.macAddress = macAddress;
            } else {
              this.$message.toast(this.scanFailText);
            }
          } catch (error) {
            // 判断格式是否符合SN规则
            if (regEx.sn.test(res.result)) {
              this.isExist = false;
              this.codeType = "SN";
              this.deviceForm.macAddress = res.result;
            } else {
              this.$message.toast(this.scanFailText);
            }
          }
        },
      });
    },
    /**
     * 重置表单
     * @param macAddress
     */
    resetDeviceForm(macAddress) {
      this.deviceForm = {
        ...this.initForm,
        //mac地址
        macAddress: macAddress,
      };
      this.deviceAccessType = '有线接入';
      //资源包列表置空
      this.sourceBags = [];
      this.isSelectSource = false;
    },
    /**
     * 检查设备是否已注册
     */
    checkDeviceStatus() {
      if(!this.deviceForm.macAddress) return
      checkDevice(this.deviceForm.macAddress)
        .then((res) => {
          this.isRegister = false;
          if (res.data) {
            const resData = res.data;
            this.isExist = true;
            this.deviceForm.name = resData.name;
            this.deviceForm.areaName = resData.areaName;
            this.deviceForm.areaCode = resData.areaCode;
            this.deviceForm.resourcePackageId = resData.resourceId;
          } else {
            this.isExist = false;
            // this.resetDeviceForm(this.deviceForm.macAddress);
          }
        })
        .catch(() => {
          this.isRegister = true;
          this.isExist = false;
          // this.resetDeviceForm(this.deviceForm.macAddress);
        });
    },
    /**
     * 确认添加设备
     */
    onAddDevice() {
      console.log("确认添加设备 --------------- ");
      this.$refs.settingForm
        .validate()
        .then(() => {
          console.log("this.deviceForm", this.deviceForm);
          this.isWaiting = true;
          // 共同参数
          const commonParams = {
            name: this.deviceForm.name,
            areaCode: this.deviceForm.areaCode,
            areaName: this.deviceForm.areaName,
            resourcePackageId: this.deviceForm.resourcePackageId,
            ssid: this.deviceForm.ssid,
            psword: this.deviceForm.psword,
            networkType: this.deviceForm.networkType, 
          };
          // 操作项
          const operations = {
            scan: {
              api: addDevice,
              params: {
                ...commonParams,
                macAddress: this.deviceForm.macAddress,
                creditCode: this.deviceForm.creditCode,
              },
            },
            hand: {
              api: addDeviceManual,
              params: {
                ...commonParams,
                hyCode: this.relationship.industry,
                deviceId: this.deviceForm.deviceId,
                cameraType: this.deviceForm.type,
                channelId: this.channelList.join(","),
                creditCode: this.deviceForm.creditCode,
                nvrDeviceType: this.isNvr ? this.nvrDeviceType : undefined,
              },
            },
          };
          // 当前操作
          const currentOperation = operations[this.accessType];
          currentOperation
            .api(currentOperation.params)
            .then(() => {
              this.$tab.navigateTo(
                "/pages/device/setting/result/index?isSuccess=true"
              );
            })
            .catch(() => {
              setTimeout(() => {
                this.$tab.navigateTo("/pages/device/setting/result/index");
              }, 2000);
            })
            .finally(() => {
              this.isWaiting = false;
            });
        })
        .catch(() => {});
    },
    /**
     * 打开选择行政区域弹窗
     */
    onOpenArea() {
      if (this.isEdit) return;
      if (!this.isExist) this.$refs.areaPicker.open();
    },
    /**
     * 确认选择行政区域
     * @param val
     */
    onConfirmArea(val) {
      this.deviceForm.areaName = val.areaLabel;
      this.deviceForm.areaCode = val.areaValue;
      this.relationship.area = val.areaValue;
    },
    /**
     * 获取资源包列表
     * @param params 参数
     */
    getSourceBags(params = null) {
      getResPackageList(params).then((res) => {
        if (res.data.length === 0) {
          this.$message.toast("暂无资源包");
          return;
        }
        this.sourceBags = res.data.map((item) => {
          return {
            id: item.id,
            name: this.computeResourceTitle(item),
            validate: item.startDate + " - " + item.endDate,
            usingStatus: item.usingStatus,
            usedCount: item.usedCount,
            totalCount: item.totalCount,
            serialNumber: item.serialNumber || "",
            orderSource: item.orderSource || "",
            isSelected: false,
            meiTuan: item.meiTuan || "",
          };
        });
        if (this.isEdit) {
          this.sourceBags.forEach((item) => {
            if (item.id === this.deviceForm.resourcePackageId) {
              item.isSelected = true;
              this.deviceForm.resourcePackageName = item.name || "";
              this.isMeiTuanSourceBag = item.meiTuan;
            }
          });
        }
      });
    },
    /**
     * 选择资源包
     */
    onSelectSource() {
      if (this.isOverTime || this.isMeituan) {
        return;
      }
      this.isSelectSource = !this.isSelectSource;
      if (!this.sourceBags.length) this.getSourceBags();
    },
    /**
     * 选中资源包
     * @param selectItem
     */
    onSelectedSourceBag(selectItem) {
      //当前选中的资源包
      this.deviceForm.resourcePackageId = selectItem.id;
      this.deviceForm.resourcePackageName = selectItem.name;
      this.isMeiTuanSourceBag = selectItem.meiTuan;
      this.sourceBags.forEach((item) => {
        item.isSelected = selectItem.id === item.id;
      });
    },
    /**
     * 打开选择设备类型或所属行业弹窗
     * @param code 编码
     */
    onOpenPicker(code) {
      if (this.isEdit) return;
      this.$refs.typePicker.open(code);
    },
    /**
     * 设备类型或所属行业或设备编号选择回调
     * @param val 值
     */
    async onConfirmType(val) {
      if (val.key === 'deviceId') {
        // 处理设备编号选择
        this.deviceForm.deviceId = val.value;
        // 如果选择了设备编号，设置对应的 areaCode 和 hyCode
        if (val.areaCode && val.hyCode) {
          this.deviceForm.areaCode = val.areaCode;
          this.relationship.industry = val.hyCode;
          // 根据 areaCode 获取 areaName
          await this.getAreaNameByCode(val.areaCode);
        }
        // 如果选择了设备编号，生成通道编号
        if (this.deviceForm.channelCount > 0) {
          this.generateChannelId();
        }
      } else {
        // 处理设备类型或所属行业
        this.deviceForm[val.key] = val.text;
        this.relationship[val.key] = val.value;
        if (val.key === 'type') {
          this.channelList = [];
          this.deviceForm.channelCount = 0;
        }
      }
    },
    /**
     * 根据 areaCode 获取 areaName
     * @param {string} areaCode 区域编码
     */
    async getAreaNameByCode(areaCode) {
      try {
        const res = await getAreaList();
        if (res.data && Array.isArray(res.data)) {
          // 递归查找区域名称，返回格式：省+市+区
          const findAreaName = (list, code, parentNames = []) => {
            for (const item of list) {
              if (item.id === code) {
                // 找到匹配的区域，返回完整的路径
                return [...parentNames, item.name].join('');
              }
              if (item.children && item.children.length > 0) {
                const found = findAreaName(item.children, code, [...parentNames, item.name]);
                if (found) {
                  return found;
                }
              }
            }
            return null;
          };
          const areaName = findAreaName(res.data, areaCode);
          if (areaName) {
            this.deviceForm.areaName = areaName;
          }
        }
      } catch (err) {
        console.error('获取区域名称失败:', err);
      }
    },
    /**
     * 删除通道编号
     * @param index 序号
     */
    onRemoveChannel(index) {
      if (this.isEdit) return;
      this.channelList.splice(index, 1);
      this.deviceForm.channelCount--;
    },
    /**
     * 修改通道数量
     * @param val 数据
     */
    onChangeCount(val) {
      this.deviceForm.channelCount = val.value;
      this.generateChannelId();
    },
    /**
     * 生成设备编号
     */
    generateDeviceId() {
      if (this.isEdit) return;
      // 如果是为现有NVR设备添加通道，不自动生成设备编号
      if (this.isNvr && this.nvrDeviceType === 1) return;
      const data = {
        areaCode: this.relationship.area,
        sourceCode: "05",
        hyCode: this.relationship.industry,
        typeCode: this.relationship.type,
        interCode: "7",
      };
      generateDeviceId(data).then((res) => {
        this.deviceForm.deviceId = res.data;
        if (this.deviceForm.channelCount) this.generateChannelId();
      });
    },
    /**
     * 生成通道编号
     */
    generateChannelId() {
      const data = {
        deviceId: this.deviceForm.deviceId,
        channelCount: this.deviceForm.channelCount,
      };
      generateChannelId(data).then((res) => {
        this.channelList = res.data;
      });
    },
    /**
     * 获取设备详情
     * @param equipmentId 设备编号
     * @param resourceId 资源包编号
     */
    getDeviceDetail(equipmentId, resourceId) {
      const params = {
        equipmentId,
        resourceId,
      };
      getDeviceDetail(params).then((res) => {
        // 赋值接入类型
        this.accessType = res.data.accessMethod;
        // 赋值是否过期 5 天
        this.isOverTime = res.data.isOverTime;
        //  是否绑定美团
        this.isMeituan = res.data.isMeituan;
        console.log("this.isMeituan", this.isMeituan);
        console.log("res.data.isMeituan", res.data.isMeituan);

        // 赋值设备基本信息
        this.deviceForm.macAddress = res.data.macAddress;
        this.deviceForm.name = res.data.name;
        this.deviceForm.resourcePackageId = res.data.resourceId;
        this.deviceForm.type = res.data.type;
        this.deviceForm.deviceId = res.data.deviceId;
        this.deviceForm.areaCode = res.data.areaCode;
        this.deviceForm.areaName = res.data.areaName;
        this.deviceForm.creditCode = res.data.creditCode;
        this.deviceForm.networkType = res.data.networkType;
        // 赋值设备id，用于编辑
        this.currentId = res.data.id;
        // 赋值所属行业
        this.relationship.industry = res.data.industryCode;
        this.deviceForm.industry = STATIC.INDUSTRY_LIST.find(
          (item) => item.value == res.data.industryCode
        )?.text;
        // 赋值通道信息
        this.channelList = res.data.channelId.split(",");
        this.deviceForm.channelCount = this.channelList.length;
        // 赋值资源包信息
        this.currentSourceId = res.data.resourceId;
        this.getSourceBags({ resourceId: this.deviceForm.resourcePackageId });
      });
    },
    /**
     * 编辑设备
     */
    async onUpdateDevice() {
      try {
        const valid = await this.$refs.settingForm.validate();
        console.log("valid", valid);

        if (!valid) {
          this.$message.toast("请按要求填写表单");
          return;
        }
      } catch (error) {
        console.log("error", error);

        this.$message.toast("请按要求填写表单");
        return;
      }
      this.isWaiting = true;
      const data = {
        id: this.currentId,
        areaCode: this.deviceForm.areaCode,
        areaName: this.deviceForm.areaName,
        hyCode: this.relationship.industry,
        deviceId: this.deviceForm.deviceId,
        name: this.deviceForm.name,
        cameraType: this.deviceForm.type,
        resourcePackageId: this.deviceForm.resourcePackageId,
        channelId: this.channelList.join(","),
        creditCode: this.deviceForm.creditCode,
      };
      updateDevice(data)
        .then((res) => {
          toast(res.data);
          setTimeout(() => {
            this.$tab.navigateBack();
          }, 2000);
        })
        .finally(() => {
          setTimeout(() => {
            this.isWaiting = false;
          }, 2000);
        });
    },
    /**
     * 确认事件
     */
    onConfirm() {
      if (this.isEdit) {
        this.onUpdateDevice();
      } else {
        this.onAddDevice();
      }
    },
    /**
     * 处理资源包标题
     * @param item 信息
     */
    computeResourceTitle(item) {
      if (Number(item.cloudRecordDays) === 0 && !item.scene)
        return "视频纳管包";
      return (
        "云存储" +
        item.cloudRecordDays +
        "天" +
        (item.scene ? " | " + item.scene : "")
      );
    },

    /**
     * 打开接入方式弹窗
     */
    onOpenAccessType() {
      this.$refs.accessTypePicker.open();
    },
    /**
     * 确认接入方式
     */
    onConfirmAccessType(val){
      this.deviceAccessType = val.accessTypeLabel;
      this.deviceForm.networkType = val.accessTypeValue;
    },
    /**
     * 选择WLAN名称
     */
    onSelectWlanName(){
      console.log(" -------------- 选择wlan名称 ----------- ", this.$refs.wifiselect)
      this.$refs.wifiselect.open();
    },
    /**
     * 确认选择WLAN名称
     */
    onSelectWlanNameConfirm(data){
      this.deviceForm.ssid = data.ssid;
    },
  
    async generateUQRCode(item) {
      if(this.deviceForm.ssid == ''){
        toast('WLAN名称为空');
        return;
      }
      this.qecodeShow = true;
      await this.$nextTick();
      if (!this.$refs.qrCanvas) {
        console.warn('Canvas元素未准备好');
        return;
      }
      console.log('开始生成二维码', this.$refs.qrCanvas);
      console.log('二维码数据:', this.deviceForm);

      const openWifiObj = { ssid: this.deviceForm.ssid, psword: this.deviceForm.psword}
      try {
        // 获取上下文
        const ctx = uni.createCanvasContext('qrCanvas', this)
        let qr = new UQRCode();
        qr.data = JSON.stringify(openWifiObj);
        qr.size = 200;
        qr.margin = 15;
        qr.backgroundColor = '#ffffff';
        qr.errorCorrectLevel = 0;
        // 调用制作二维码方法
        qr.make();
        // 设置uQRCode实例的canvas上下文
        qr.canvasContext = ctx;
        await  qr.drawCanvas()
      } catch (err) {
        console.error('生成二维码失败:', err);
      }
    },

    showTooltip(type){
      if(type == 'AccessType'){
        toast("请确认当前配置硬件为无线接入型号")
      }else if(type == 'Wifi'){
        toast("摄像头通电后扫码，联网成功后将发出提示")
      }
    },
    /**
     * NVR tabs 切换
     */
    onChangeNvrTab({ index }) {
      // 保存当前tab的表单数据
      const currentTabKey = this.activeNvrTab === 0 ? 'newDevice' : 'existingDevice';
      this.savedFormData[currentTabKey] = {
        name: this.deviceForm.name,
        deviceId: this.deviceForm.deviceId,
        channelList: [...this.channelList],
        channelCount: this.deviceForm.channelCount,
        ...(this.activeNvrTab === 0 ? {
          industry: this.deviceForm.industry,
          areaName: this.deviceForm.areaName,
          areaCode: this.deviceForm.areaCode,
          relationship: { ...this.relationship },
        } : {}),
      };
      
      // 更新tab状态
      this.activeNvrTab = index;
      this.nvrDeviceType = index;
      
      // 恢复目标tab的数据
      this.restoreNvrTabData(index);
    },
    /**
     * 恢复NVR tab数据
     * @param {number} tabIndex tab索引
     */
    restoreNvrTabData(tabIndex) {
      const tabKey = tabIndex === 0 ? 'newDevice' : 'existingDevice';
      const saved = this.savedFormData[tabKey] || {};
      
      // 恢复通用字段
      this.deviceForm.name = saved.name || '';
      this.deviceForm.deviceId = saved.deviceId || '';
      
      // 恢复通道信息
      if (saved.channelList && saved.channelList.length > 0) {
        this.channelList = [...saved.channelList];
        this.deviceForm.channelCount = saved.channelCount || saved.channelList.length;
      } else {
        this.channelList = [];
        this.deviceForm.channelCount = 0;
      }
      
      if (tabIndex === 0) {
        // 恢复"添加新设备"的字段
        this.deviceForm.industry = saved.industry || '';
        this.deviceForm.areaName = saved.areaName || '';
        this.deviceForm.areaCode = saved.areaCode || '';
        if (saved.relationship) {
          this.relationship = { ...saved.relationship };
        }
        // 如果条件满足且没有保存的设备编号，则自动生成设备编号
        if (Object.values(this.relationship).every(Boolean) && !saved.deviceId) {
          this.generateDeviceId();
        }
      } else {
        // 清空"为现有设备添加通道"不需要的字段
        this.deviceForm.industry = '';
        this.deviceForm.areaName = '';
        this.deviceForm.areaCode = '';
      }
    },
    /**
     * 打开设备编号选择器
     */
    onOpenDeviceIdPicker() {
      // 只有在为现有NVR设备添加通道时才打开选择器
      if (!(this.isNvr && this.nvrDeviceType === 1)) return;
      if (this.isEdit) return;
      this.onOpenPicker('deviceId');
    },
    // 预览二维码
    onClickScanQrcode(){
      uni.canvasToTempFilePath({
        destWidth: 400,
        destHeight: 400,
        canvasId: 'qrCanvas',
        success: (res) => {
          uni.previewImage({
            urls: [res.tempFilePath],
          })
        },
        fail: (err) => {
          console.log(err);
        }
      })
    }
  },
};
</script>

<style scoped lang="scss">
.device-setting {
  width: 100%;
  height: 100%;
  &-body {
    height: calc(
      100vh - (var(--nav-bar-height) + 128rpx + var(--status-bar-height))
    );
    background: linear-gradient(180deg, #e8f1ff 0%, #eef2f5 40%, #f5f7f9 100%);
    padding: 0 32rpx;
    display: flex;
    flex-direction: column;
    overflow-y: auto;
    .form-subtitle {
      font-weight: 400;
      font-size: 24rpx;
      color: #222222;
      opacity: 0.6;
      height: 68rpx;
      display: flex;
      align-items: center;
      margin-top: 20rpx;
    }
    .form-content {
      background: #ffffff;
      padding: 8rpx 28rpx;
      border-radius: 12rpx;
      box-shadow: 0 6rpx 12rpx 0 rgba(0, 0, 0, 0.04);
      margin-bottom: 20rpx;
      .nvr-tabs {
        padding: 12rpx 0 8rpx 0;
        
        .nvr-tabs-container {
          display: flex;
          background: #f5f7fb;
          border-radius: 12rpx;
          padding: 8rpx;
          gap: 8rpx;
        }
        
        .nvr-tab-item {
          flex: 1;
          height: 64rpx;
          display: flex;
          align-items: center;
          justify-content: center;
          border-radius: 10rpx;
          background: transparent;
          transition: all 0.3s;
          
          .nvr-tab-text {
            font-size: 26rpx;
            color: #4c505c;
            transition: color 0.3s;
          }
          
          &.active {
            background: #ffffff;
            box-shadow: 0 4rpx 8rpx rgba(67, 111, 255, 0.15);
            
            .nvr-tab-text {
              color: #436fff;
              font-weight: 500;
            }
          }
        }
      }
      .form-item {
        display: flex;
        align-items: center;
        background: #ffffff;
        width: 100%;
        max-height: 52rpx;
        &-title {
          // width: 180rpx;
          font-weight: 500;
          font-size: 28rpx;
          color: #222222;
        }
        &-title::after {
          content: "*";
          font-weight: 500;
          font-size: 28rpx;
          color: #f01243;
        }
        &-title-2 {
          // width: 180rpx;
          font-weight: 500;
          font-size: 28rpx;
          color: #222222;
        }
        &-line {
          padding: 20rpx 0;
          width: 2rpx;
          background: #222222;
          opacity: 0.3;
        }
      }
      .form-item-qr-code{
        width: 100%;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        gap: 16rpx;
        .qr-code-placeholder{
          width: 400rpx;
          height: 400rpx;
        }
        .qr-title{
          font-weight: 400;
          font-size: 28rpx;
          color: #222222;
          line-height: 32rpx;
          margin-bottom: 16rpx;
        }
        .qr-desc{
          font-weight: 400;
          font-size: 24rpx;
          color: #222222;
          line-height: 32rpx;
          margin-bottom: 16rpx;
        }
      }
    }
    .source-list {
      width: 100%;
      .source-item {
        display: flex;
        width: 100%;
        height: 112px;
        background: #ffffff;
        border-radius: 8px;
        margin-top: 16rpx;
      }
    }
    .channel {
      width: 100%;
      &-count {
        width: 100%;
        height: 48rpx;
        display: flex;
        align-items: center;
        // padding-left: 26rpx;
        box-sizing: border-box;
        .text {
          font-weight: 400;
          font-size: 28rpx;
          color: #222222;
          line-height: 40rpx;
          margin-right: 8rpx;
        }
        ::v-deep .u-number-box {
          &__plus {
            width: 48rpx;
            height: 48rpx !important;
            background: #d4d8e680 !important;
            border-radius: 0 8rpx 8rpx 0;
          }
          &__minus {
            width: 48rpx;
            height: 48rpx !important;
            background: #d4d8e680 !important;
            border-radius: 8rpx 0 0 8rpx;
          }
          &__input {
            background: none !important;
            width: 98rpx !important;
          }
          .u-icon__icon {
            font-size: 20rpx !important;
          }
        }
      }
      &-list {
        width: 100%;
        &-item {
          width: 100%;
          height: 96rpx;
          background: #ffffff;
          box-shadow: 0 8rpx 12rpx 0 #00000005;
          border-radius: 16rpx;
          margin-bottom: 20rpx;
          padding: 32rpx 72rpx 32rpx 32rpx;
          box-sizing: border-box;
          display: flex;
          align-items: center;
          justify-content: space-between;
          position: relative;
          .label {
            font-weight: 600;
            font-size: 28rpx;
            color: #8c91a1;
            line-height: 32rpx;
          }
          .code {
            font-weight: 400;
            font-size: 14rpx;
            color: #222222b3;
            line-height: 32rpx;
            opacity: 0.7;
          }
          ::v-deep .u-icon {
            position: absolute;
            right: 32rpx;
          }
          &:last-child {
            margin-bottom: 0;
          }
        }
      }
    }
  }
  &-footer {
    position: fixed;
    width: 100%;
    height: 128rpx;
    background: #ffffff;
    box-shadow: 0 0 5px 0 #0000000a;
    display: flex;
    align-items: center;
    padding: 0 40rpx;
  }
  ::v-deep .u-input {
    border: none;
    padding: 0 18rpx !important;
    &__content__field-wrapper__field {
      color: #222222 !important;
      font-size: 30rpx !important;
    }
  }
  ::v-deep .u-form-item {
    position: relative;
    &__body {
      // padding: 28rpx 0;
      &__right__message {
        position: absolute;
        right: 0;
        bottom: 0;
      }
    }
  }
}
</style>
