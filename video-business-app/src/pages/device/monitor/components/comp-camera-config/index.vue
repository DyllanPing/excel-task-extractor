<template>
  <view class="camera-config">
    <!-- 视频参数 -->
    <view class="camera-config__subtitle">视频参数</view>
    <view class="camera-config__card">
      <!-- 编码协议 -->
      <picker
        mode="selector"
        :range="encodeFormatOptions"
        range-key="label"
        :value="encodeFormatIndex"
        @change="onEncodeFormatChange"
      >
        <view class="camera-config__cell">
          <text class="camera-config__cell-label">编码协议</text>
          <view class="camera-config__cell-value">
            <text>{{ optionLabel(encodeFormatOptions, encodeFormatIndex) }}</text>
            <u-icon name="arrow-right" size="28rpx" color="#c0c4cc"></u-icon>
          </view>
        </view>
      </picker>
      <!-- 分辨率 -->
      <picker
        mode="selector"
        :range="resolutionOptions"
        range-key="label"
        :value="resolutionIndex"
        @change="onResolutionChange"
      >
        <view class="camera-config__cell">
          <text class="camera-config__cell-label">分辨率</text>
          <view class="camera-config__cell-value">
            <text>{{ optionLabel(resolutionOptions, resolutionIndex) }}</text>
            <u-icon name="arrow-right" size="28rpx" color="#c0c4cc"></u-icon>
          </view>
        </view>
      </picker>
      <!-- 帧率值 -->
      <view class="camera-config__cell camera-config__cell--column">
        <text class="camera-config__cell-label">帧率值</text>
        <view class="camera-config__slider-row">
          <slider
            class="camera-config__slider"
            :min="fpsRange.min"
            :max="fpsRange.max"
            :step="1"
            :value="Number(form.videoFPS) || fpsRange.min"
            activeColor="#436FFF"
            backgroundColor="#e8e8e8"
            block-size="20"
            @changing="onFpsSlider"
            @change="onFpsSlider"
          />
          <view class="camera-config__stepper">
            <u--input
              v-model="form.videoFPS"
              type="number"
              inputAlign="center"
              border="none"
              :customStyle="stepperInputStyle"
              @blur="clampField('videoFPS', fpsRange.min, fpsRange.max)"
            />
          </view>
        </view>
        <view class="camera-config__range">
          <text>{{ fpsRange.min }}</text>
          <text>{{ fpsRange.max }}</text>
        </view>
      </view>
      <!-- 码流控制 -->
      <picker
        mode="selector"
        :range="bitrateControlOptions"
        range-key="label"
        :value="bitrateControlIndex"
        @change="onBitrateControlChange"
      >
        <view class="camera-config__cell">
          <text class="camera-config__cell-label">码流控制</text>
          <view class="camera-config__cell-value">
            <text>{{ optionLabel(bitrateControlOptions, bitrateControlIndex) }}</text>
            <u-icon name="arrow-right" size="28rpx" color="#c0c4cc"></u-icon>
          </view>
        </view>
      </picker>
      <!-- 视频码率 -->
      <view class="camera-config__cell camera-config__cell--column">
        <text class="camera-config__cell-label">视频码率 (Kbps)</text>
        <view class="camera-config__slider-row">
          <slider
            class="camera-config__slider"
            :min="bitRateRange.min"
            :max="bitRateRange.max"
            :step="1"
            :value="Number(form.videoBitRateOpt) || 0"
            activeColor="#436FFF"
            backgroundColor="#e8e8e8"
            block-size="20"
            @changing="onBitrateSlider"
            @change="onBitrateSlider"
          />
          <view class="camera-config__stepper">
            <u--input
              v-model="form.videoBitRateOpt"
              type="number"
              inputAlign="center"
              border="none"
              :customStyle="stepperInputStyle"
              @blur="clampField('videoBitRateOpt', bitRateRange.min, bitRateRange.max)"
            />
          </view>
        </view>
        <view class="camera-config__range">
          <text>{{ bitRateRange.min }}</text>
          <text>{{ bitRateRange.max }}</text>
        </view>
      </view>
      <!-- I帧间隔 -->
      <view class="camera-config__cell camera-config__cell--column camera-config__cell--last">
        <text class="camera-config__cell-label">I帧间隔</text>
        <view class="camera-config__slider-row">
          <slider
            class="camera-config__slider"
            :min="ifgRange.min"
            :max="ifgRange.max"
            :step="1"
            :value="Number(form.videoIFG) || ifgRange.min"
            activeColor="#436FFF"
            backgroundColor="#e8e8e8"
            block-size="20"
            @changing="onFrameIntervalSlider"
            @change="onFrameIntervalSlider"
          />
          <view class="camera-config__stepper">
            <u--input
              v-model="form.videoIFG"
              type="number"
              inputAlign="center"
              border="none"
              :customStyle="stepperInputStyle"
              @blur="clampField('videoIFG', ifgRange.min, ifgRange.max)"
            />
          </view>
        </view>
        <view class="camera-config__range">
          <text>{{ ifgRange.min }}</text>
          <text>{{ ifgRange.max }}</text>
        </view>
      </view>
    </view>

    <!-- 音频参数 -->
    <view class="camera-config__subtitle">音频参数</view>
    <view class="camera-config__card">
      <!-- 音频流格式 -->
      <picker
        mode="selector"
        :range="audioFormatOptions"
        range-key="label"
        :value="audioFormatIndex"
        @change="onAudioFormatChange"
      >
        <view class="camera-config__cell">
          <text class="camera-config__cell-label">音频流格式</text>
          <view class="camera-config__cell-value">
            <text>{{ optionLabel(audioFormatOptions, audioFormatIndex) }}</text>
            <u-icon name="arrow-right" size="28rpx" color="#c0c4cc"></u-icon>
          </view>
        </view>
      </picker>
      <!-- 音频采样率 -->
      <picker
        mode="selector"
        :range="audioSamplingOptions"
        range-key="label"
        :value="audioSamplingIndex"
        @change="onAudioSamplingChange"
      >
        <view class="camera-config__cell camera-config__cell--last">
          <text class="camera-config__cell-label">采样率</text>
          <view class="camera-config__cell-value">
            <text>{{ optionLabel(audioSamplingOptions, audioSamplingIndex) }}</text>
            <u-icon name="arrow-right" size="28rpx" color="#c0c4cc"></u-icon>
          </view>
        </view>
      </picker>
    </view>

    <!-- 图像参数 -->
    <view class="camera-config__subtitle">图像参数</view>
    <view class="camera-config__card">
      <!-- 夜间模式 -->
      <picker
        mode="selector"
        :range="nightModeOptions"
        range-key="label"
        :value="nightModeIndex"
        @change="onNightModeChange"
      >
        <view class="camera-config__cell">
          <text class="camera-config__cell-label">夜间模式</text>
          <view class="camera-config__cell-value">
            <text>{{ optionLabel(nightModeOptions, nightModeIndex) }}</text>
            <u-icon name="arrow-right" size="28rpx" color="#c0c4cc"></u-icon>
          </view>
        </view>
      </picker>
      <!-- 补光灯控制 -->
      <picker
        mode="selector"
        :range="fillLightOptions"
        range-key="label"
        :value="fillLightIndex"
        @change="onFillLightChange"
      >
        <view class="camera-config__cell">
          <text class="camera-config__cell-label">补光灯控制</text>
          <view class="camera-config__cell-value">
            <text>{{ optionLabel(fillLightOptions, fillLightIndex) }}</text>
            <u-icon name="arrow-right" size="28rpx" color="#c0c4cc"></u-icon>
          </view>
        </view>
      </picker>
      <!-- 图像上下翻转（绝对值：0 关闭 / 1 开启） -->
      <picker
        mode="selector"
        :range="videoAngleOptions"
        range-key="label"
        :value="videoAngleIndex"
        @change="onVideoAngleChange"
      >
        <view class="camera-config__cell camera-config__cell--last">
          <text class="camera-config__cell-label">图像上下翻转</text>
          <view class="camera-config__cell-value">
            <text>{{ optionLabel(videoAngleOptions, videoAngleIndex) }}</text>
            <u-icon name="arrow-right" size="28rpx" color="#c0c4cc"></u-icon>
          </view>
        </view>
      </picker>
    </view>

    <!-- 底部操作 -->
    <view class="camera-config__footer">
      <u-button type="primary" :loading="saving" :disabled="saving || fetching" :customStyle="primaryBtnStyle" @click="handleSave">保存配置</u-button>
      <u-button :plain="true" :disabled="saving || fetching" :customStyle="plainBtnStyle" @click="handleReset">恢复默认</u-button>
    </view>
  </view>
</template>

<script>
import { getAvConfigDict, getAvConfig, saveAvConfig } from "@/api/device/monitor";
import { toast, loading, closeLoading } from "@/plugins/message";

const FALLBACK_OPTIONS = {
  darkMode: [
    { value: "0", label: "自动转换" },
    { value: "1", label: "彩色模式" },
    { value: "2", label: "黑白模式" },
    { value: "3", label: "定时转换" },
  ],
  lightMode: [
    { value: "0", label: "关闭" },
    { value: "1", label: "开启" },
    { value: "2", label: "自动" },
  ],
  videoFormat: [
    { value: "1", label: "H.264" },
    { value: "2", label: "H.265" },
  ],
  videoControl: [
    { value: "0", label: "固定码流" },
    { value: "1", label: "可变码流" },
  ],
  videoResolution: [
    { value: "2560x1440", label: "2560*1440" },
    { value: "1920x1080", label: "1920*1080" },
    { value: "1280x720", label: "1280*720" },
    { value: "720x576", label: "720*576" },
  ],
  audioFormat: [
    { value: "1", label: "G.711" },
    { value: "2", label: "AAC" },
    { value: "3", label: "G.723.1" },
    { value: "4", label: "G.729" },
    { value: "5", label: "G.722.1" },
  ],
  videoAngle: [
    { value: "0", label: "关闭" },
    { value: "1", label: "开启" },
  ],
  audioSamplingRat: [
    { value: "1", label: "8kHz" },
    { value: "2", label: "14kHz" },
    { value: "3", label: "16kHz" },
    { value: "4", label: "32kHz" },
  ],
};

function createDefaultForm() {
  return {
    videoFormat: "2",
    darkMode: "0",
    lightMode: "2",
    videoControl: "0",
    videoBitRateOpt: "2048",
    videoResolution: "2560x1440",
    videoFPS: "25",
    videoIFG: "50",
    audioFormat: "1",
    audioSamplingRat: "1",
    videoAngle: "0",
  };
}

export default {
  name: "CompCameraConfig",
  props: {
    videoId: {
      type: [String, Number],
      default: "",
    },
  },
  data() {
    return {
      fetching: false,
      saving: false,
      form: createDefaultForm(),
      nightModeOptions: FALLBACK_OPTIONS.darkMode,
      fillLightOptions: FALLBACK_OPTIONS.lightMode,
      encodeFormatOptions: FALLBACK_OPTIONS.videoFormat,
      resolutionOptions: FALLBACK_OPTIONS.videoResolution,
      audioFormatOptions: FALLBACK_OPTIONS.audioFormat,
      bitrateControlOptions: FALLBACK_OPTIONS.videoControl,
      videoAngleOptions: FALLBACK_OPTIONS.videoAngle,
      audioSamplingOptions: FALLBACK_OPTIONS.audioSamplingRat,
      bitRateRange: { min: 0, max: 8192, defaultValue: "2048" },
      fpsRange: { min: 1, max: 100, defaultValue: "25" },
      ifgRange: { min: 1, max: 500, defaultValue: "50" },
    };
  },
  computed: {
    nightModeIndex() {
      return this.getOptionsIndex(this.nightModeOptions, this.form.darkMode);
    },
    fillLightIndex() {
      return this.getOptionsIndex(this.fillLightOptions, this.form.lightMode);
    },
    encodeFormatIndex() {
      return this.getOptionsIndex(this.encodeFormatOptions, this.form.videoFormat);
    },
    resolutionIndex() {
      return this.getOptionsIndex(this.resolutionOptions, this.form.videoResolution);
    },
    bitrateControlIndex() {
      return this.getOptionsIndex(this.bitrateControlOptions, this.form.videoControl);
    },
    audioFormatIndex() {
      return this.getOptionsIndex(this.audioFormatOptions, this.form.audioFormat);
    },
    videoAngleIndex() {
      return this.getOptionsIndex(this.videoAngleOptions, this.form.videoAngle);
    },
    audioSamplingIndex() {
      return this.getOptionsIndex(this.audioSamplingOptions, this.form.audioSamplingRat);
    },
    stepperInputStyle() {
      return { width: "100%", height: "56rpx", fontSize: "24rpx", textAlign: "center", background: "transparent" };
    },
    primaryBtnStyle() {
      return {
        height: "80rpx",
        fontSize: "28rpx",
        background: "#436FFF",
        borderColor: "#436FFF",
        borderRadius: "12rpx",
      };
    },
    plainBtnStyle() {
      return {
        height: "80rpx",
        fontSize: "28rpx",
        color: "#436FFF",
        borderColor: "#436FFF",
        background: "#ffffff",
        borderRadius: "12rpx",
      };
    },
  },
  mounted() {
    this.init();
  },
  methods: {
    optionLabel(options, index) {
      const item = options && options[index];
      return item && item.label ? item.label : "-";
    },
    /**
     * 根据 value 获取选项下标，匹配失败兜底第一项
     */
    getOptionsIndex(options, value) {
      const index = (options || []).findIndex((o) => String(o.value) === String(value));
      return index > -1 ? index : 0;
    },
    pickOptions(list, fallback) {
      return Array.isArray(list) && list.length ? list : fallback;
    },
    pickRange(range, fallback) {
      if (!range || typeof range !== "object") return { ...fallback };
      const min = Number(range.min);
      const max = Number(range.max);
      return {
        min: Number.isFinite(min) ? min : fallback.min,
        max: Number.isFinite(max) ? max : fallback.max,
        defaultValue: range.defaultValue == null ? fallback.defaultValue : String(range.defaultValue),
      };
    },
    applyDict(dict = {}) {
      this.nightModeOptions = this.pickOptions(dict.darkMode, FALLBACK_OPTIONS.darkMode);
      this.fillLightOptions = this.pickOptions(dict.lightMode, FALLBACK_OPTIONS.lightMode);
      this.encodeFormatOptions = this.pickOptions(dict.videoFormat, FALLBACK_OPTIONS.videoFormat);
      this.bitrateControlOptions = this.pickOptions(dict.videoControl, FALLBACK_OPTIONS.videoControl);
      this.resolutionOptions = this.pickOptions(dict.videoResolution, FALLBACK_OPTIONS.videoResolution);
      this.audioFormatOptions = this.pickOptions(dict.audioFormat, FALLBACK_OPTIONS.audioFormat);
      this.videoAngleOptions = this.pickOptions(dict.videoAngle, FALLBACK_OPTIONS.videoAngle);
      this.audioSamplingOptions = this.pickOptions(dict.audioSamplingRat, FALLBACK_OPTIONS.audioSamplingRat);
      this.bitRateRange = this.pickRange(dict.videoBitRate, { min: 0, max: 8192, defaultValue: "2048" });
      this.fpsRange = this.pickRange(dict.videoFPS, { min: 1, max: 25, defaultValue: "25" });
      this.ifgRange = this.pickRange(dict.videoIFG, { min: 1, max: 500, defaultValue: "50" });
    },
    applyConfig(data = {}) {
      this.form = {
        ...createDefaultForm(),
        videoFormat: data.videoFormat != null ? String(data.videoFormat) : "2",
        darkMode: data.darkMode != null ? String(data.darkMode) : "0",
        lightMode: data.lightMode != null ? String(data.lightMode) : "2",
        videoControl: data.videoControl != null ? String(data.videoControl) : "0",
        videoBitRateOpt: data.videoBitRateOpt != null ? String(data.videoBitRateOpt) : this.bitRateRange.defaultValue,
        videoResolution: data.videoResolution != null ? String(data.videoResolution) : "2560x1440",
        videoFPS: data.videoFPS != null ? String(data.videoFPS) : this.fpsRange.defaultValue,
        videoIFG: data.videoIFG != null ? String(data.videoIFG) : this.ifgRange.defaultValue,
        audioFormat: data.audioFormat != null ? String(data.audioFormat) : "1",
        audioSamplingRat: data.audioSamplingRat != null ? String(data.audioSamplingRat) : "1",
        videoAngle: data.videoAngle != null ? String(data.videoAngle) : "0",
      };
    },
    async init() {
      if (this.fetching) return;
      this.fetching = true;
      loading("加载中...");
      try {
        try {
          const dictRes = await getAvConfigDict();
          this.applyDict(dictRes && dictRes.data);
        } catch (e) {
          // 字典失败时使用本地兜底选项
        }
        if (this.videoId) {
          const configRes = await getAvConfig({ id: this.videoId });
          this.applyConfig(configRes && configRes.data);
        }
      } catch (e) {
        // code 500 已由 request toast；505 静默，表单保留默认值
      } finally {
        this.fetching = false;
        closeLoading();
      }
    },
    onNightModeChange(e) {
      const item = this.nightModeOptions[e.detail.value];
      if (item) this.form.darkMode = String(item.value);
    },
    onFillLightChange(e) {
      const item = this.fillLightOptions[e.detail.value];
      if (item) this.form.lightMode = String(item.value);
    },
    onEncodeFormatChange(e) {
      const item = this.encodeFormatOptions[e.detail.value];
      if (item) this.form.videoFormat = String(item.value);
    },
    onResolutionChange(e) {
      const item = this.resolutionOptions[e.detail.value];
      if (item) this.form.videoResolution = String(item.value);
    },
    onBitrateControlChange(e) {
      const item = this.bitrateControlOptions[e.detail.value];
      if (item) this.form.videoControl = String(item.value);
    },
    onBitrateSlider(e) {
      this.form.videoBitRateOpt = String(e.detail.value);
    },
    onFpsSlider(e) {
      this.form.videoFPS = String(e.detail.value);
    },
    onFrameIntervalSlider(e) {
      this.form.videoIFG = String(e.detail.value);
    },
    /**
     * 手动输入后修正范围
     */
    clampField(field, min, max) {
      let v = Number(this.form[field]);
      if (Number.isNaN(v)) v = min;
      v = Math.round(v);
      this.form[field] = String(Math.min(max, Math.max(min, v)));
    },
    onAudioFormatChange(e) {
      const item = this.audioFormatOptions[e.detail.value];
      if (item) this.form.audioFormat = String(item.value);
    },
    onAudioSamplingChange(e) {
      const item = this.audioSamplingOptions[e.detail.value];
      if (item) this.form.audioSamplingRat = String(item.value);
    },
    onVideoAngleChange(e) {
      const item = this.videoAngleOptions[e.detail.value];
      if (item) this.form.videoAngle = String(item.value);
    },
    buildPayload() {
      return {
        id: this.videoId,
        darkMode: String(this.form.darkMode),
        lightMode: String(this.form.lightMode),
        videoFormat: String(this.form.videoFormat),
        videoControl: String(this.form.videoControl),
        videoBitRateOpt: String(this.form.videoBitRateOpt),
        videoResolution: String(this.form.videoResolution),
        videoFPS: String(this.form.videoFPS),
        videoIFG: String(this.form.videoIFG),
        audioFormat: String(this.form.audioFormat),
        audioSamplingRat: String(this.form.audioSamplingRat),
        videoAngle: String(this.form.videoAngle),
      };
    },
    async handleSave() {
      if (this.saving || this.fetching) return;
      if (!this.videoId) {
        toast("无法定位设备");
        return;
      }
      this.clampField("videoBitRateOpt", this.bitRateRange.min, this.bitRateRange.max);
      this.clampField("videoFPS", this.fpsRange.min, this.fpsRange.max);
      this.clampField("videoIFG", this.ifgRange.min, this.ifgRange.max);

      this.saving = true;
      loading("保存中...");
      try {
        const res = await saveAvConfig(this.buildPayload());
        const message = (res && res.message) || "";
        if (message === "配置未变化，无需重启") {
          toast(message);
        } else if (message === "操作成功，设备正在重启") {
          toast("设备正在重启，配置稍后生效");
        } else {
          toast(message || "保存成功");
        }
        this.$emit("saved");
      } catch (e) {
        // code 500 已由 request toast；505 仅表单侧提示
        if (e === 505) {
          toast("参数错误");
        }
      } finally {
        this.saving = false;
        closeLoading();
      }
    },
    handleReset() {
      this.form = {
        ...createDefaultForm(),
        videoBitRateOpt: this.bitRateRange.defaultValue,
        videoFPS: this.fpsRange.defaultValue,
        videoIFG: this.ifgRange.defaultValue,
      };
    },
  },
};
</script>

<style scoped lang="scss">
.camera-config {
  width: 100%;
  padding: 10px;
  box-sizing: border-box;

  &__subtitle {
    font-weight: 400;
    font-size: 24rpx;
    color: #222222;
    opacity: 0.6;
    height: 68rpx;
    display: flex;
    align-items: center;
    margin-top: 20rpx;
  }

  &__card {
    background: #ffffff;
    padding: 8rpx 28rpx;
    border-radius: 12rpx;
    margin-bottom: 20rpx;
  }

  &__cell {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 96rpx;
    border-bottom: 1rpx solid #f5f7fb;

    &--last {
      border-bottom: none;
    }

    &--column {
      flex-direction: column;
      align-items: stretch;
      justify-content: center;
      gap: 12rpx;
      height: auto;
      padding: 24rpx 0;
    }

    &-label {
      font-weight: 500;
      font-size: 28rpx;
      color: #222222;
      flex-shrink: 0;
    }

    &-value {
      display: flex;
      align-items: center;
      font-weight: 400;
      font-size: 28rpx;
      color: #222222;

      text {
        margin-right: 12rpx;
      }
    }
  }

  &__slider-row {
    display: flex;
    align-items: center;
    gap: 16rpx;
  }

  &__slider {
    flex: 1;
    margin: 0;
  }

  &__stepper {
    width: 140rpx;
    height: 64rpx;
    border: 2rpx solid #e8e8e8;
    border-radius: 8rpx;
    background: #fafafa;
    display: flex;
    align-items: center;
    justify-content: center;
    overflow: hidden;
    flex-shrink: 0;
  }

  &__range {
    display: flex;
    justify-content: space-between;
    font-size: 22rpx;
    color: #909399;
  }

  &__footer {
    padding: 8rpx 0 24rpx;
    display: flex;
    flex-direction: column;
    gap: 20rpx;
  }
}
</style>
