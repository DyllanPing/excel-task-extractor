<!--
 - 视频监控-上淘宝闪购（入口按钮 + 绑定/解绑弹窗，复用 comp-push-taobao）
-->
<template>
  <div class="monitor-taobao-wrap">
    <div
      v-if="showTaobao"
      class="up-taobao-icon"
      :class="{ 'is-bound': resolvedIsTaobaoBinded }"
      @click="onTaobaoClick"
    >
      {{ entryButtonLabel }}
    </div>
    <comp-push-taobao
      ref="compPushTaobao"
      @taobaoBind="taobaoBind"
      @taobaoUnbind="taobaoUnbind"
    />
  </div>
</template>

<script>
import CompPushTaobao from "@/views/admin/device/components/comp-push-taobao/index.vue";

export default {
  name: "MonitorTaobao",
  components: { CompPushTaobao },
  props: {
    deviceId: {
      type: String,
      default: "",
    },
    /** 管理端代操作时的目标用户 ID */
    userId: {
      type: [String, Number],
      default: "",
    },
    showTaobao: {
      type: Boolean,
      default: false,
    },
    isTaobaoBinded: {
      type: Boolean,
      default: false,
    },
  },
  data() {
    return {
      localIsTaobaoBinded: this.isTaobaoBinded,
    };
  },
  computed: {
    resolvedIsTaobaoBinded() {
      return this.localIsTaobaoBinded;
    },
    entryButtonLabel() {
      return this.resolvedIsTaobaoBinded ? "已绑定" : "上淘宝闪购";
    },
  },
  watch: {
    isTaobaoBinded(val) {
      this.localIsTaobaoBinded = val;
    },
  },
  methods: {
    onTaobaoClick() {
      if (!this.deviceId) {
        this.$message.warning("缺少设备标识");
        return;
      }
      this.$refs.compPushTaobao.open({
        id: this.deviceId,
        userId: this.userId,
      });
    },
    taobaoBind() {
      this.localIsTaobaoBinded = true;
      this.$emit("update:isTaobaoBinded", true);
    },
    taobaoUnbind() {
      this.localIsTaobaoBinded = false;
      this.$emit("update:isTaobaoBinded", false);
    },
  },
};
</script>

<style scoped lang="scss">
.monitor-taobao-wrap {
  display: inline-flex;
  align-items: center;
}
.up-taobao-icon {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 8px 16px;
  background: #ffffff;
  border: 1px solid #d9d9d9;
  border-radius: 2px;
  cursor: pointer;
  font-size: 14px;
  &::before {
    content: "";
    display: inline-block;
    width: 20px;
    height: 20px;
    margin-right: 4px;
    background-image: url("~@/assets/images/monitor/up-taobao.png");
    background-size: contain;
  }
  &.is-bound {
    color: #52c41a;
    border-color: #b7eb8f;
    background: #f6ffed;
  }
}

</style>
