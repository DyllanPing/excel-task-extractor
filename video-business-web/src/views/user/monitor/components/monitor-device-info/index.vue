<!--
 - @description 视频监控-设备信息
-->
<template>
  <div class="monitor-device-info">
    <el-button
      v-if="showTrigger"
      size="medium"
      @click="onOpen"
    >
      设备信息
    </el-button>
    <el-drawer
      :visible.sync="visible"
      direction="rtl"
      size="480px"
      :with-header="false"
      append-to-body
      :wrapper-closable="false"
      custom-class="device-info-drawer"
      @close="onCloseQr"
    >
      <div class="device-info">
        <div class="device-info__header">
          <div class="device-info__heading">
            <div class="device-info__title">设备详情</div>
            <div class="device-info__subtitle">{{ deviceSubtitle }}</div>
          </div>
          <i
            class="el-icon-close device-info__close"
            @click="onCancel"
          />
        </div>
        <div
          v-loading="loading"
          class="device-info__body"
        >
          <el-form
            ref="formRef"
            :model="form"
            :rules="formRules"
            label-width="110px"
            @submit.native.prevent
          >
            <el-form-item
              label="设备名称"
              prop="name"
            >
              <el-input
                v-model="form.name"
                :maxlength="DEVICE_NAME_MAX_LENGTH"
                placeholder="请输入设备名称"
              />
            </el-form-item>
            <el-form-item label="设备编号">
              <el-input
                :value="form.deviceId"
                disabled
              />
            </el-form-item>
            <el-form-item label="设备状态">
              <el-input
                :value="form.status"
                disabled
                :class="statusClass"
              />
            </el-form-item>
            <el-form-item label="资源包信息">
              <el-input
                :value="form.sourceDesc"
                disabled
              />
            </el-form-item>
            <el-form-item label="通道编号">
              <el-input
                :value="form.channelId"
                disabled
              />
            </el-form-item>
            <el-form-item label="SIP服务器IP">
              <el-input
                :value="form.sipConfig.sipIp"
                disabled
              />
            </el-form-item>
            <el-form-item label="SIP服务器ID">
              <el-input
                :value="form.sipConfig.sipId"
                disabled
              />
            </el-form-item>
            <el-form-item label="SIP服务器域">
              <el-input
                :value="form.sipConfig.sipDomain"
                disabled
              />
            </el-form-item>
            <el-form-item label="SIP服务器端口">
              <el-input
                :value="form.sipConfig.localPort"
                disabled
              />
            </el-form-item>
            <el-form-item label="SIP服务器密码">
              <el-input
                :value="decrypt(form.sipConfig.accountPwd)"
                disabled
              />
            </el-form-item>
          </el-form>
        </div>
        <div class="device-info__footer">
          <el-button
            size="medium"
            :disabled="loading"
            @click="onShowQr"
          >
            分享二维码
          </el-button>
          <div class="device-info__footer-actions">
            <el-button
              size="medium"
              @click="onCancel"
            >
              取消
            </el-button>
            <el-button
              type="primary"
              size="medium"
              @click="onConfirm"
            >
              确定
            </el-button>
          </div>
        </div>
      </div>
    </el-drawer>
    <vbw-dialog
      :visible="qrVisible"
      title="分享二维码"
      width="420px"
      append-to-body
      :modal-append-to-body="true"
      cancel-text=""
      confirm-text=""
      @cancel="onCloseQr"
    >
      <div
        v-loading="qrLoading"
        class="device-qr"
      >
        <template v-if="form.shareStatus === 1">
          <img
            v-if="qrUrl"
            :src="qrUrl"
            alt="设备二维码"
          />
          <div class="device-qr__name">{{ form.name || "-" }}</div>
          <div class="device-qr__id">设备编号：{{ form.deviceId || "-" }}</div>
          <div class="device-qr__actions">
            <el-button
              :disabled="!qrUrl || qrActing"
              @click="onPrintQr"
            >
              打印
            </el-button>
            <el-button
              :loading="qrActing"
              @click="onCopyShare"
            >
              复制链接
            </el-button>
            <el-button
              :disabled="qrActing"
              @click="onCancelShare"
            >
              取消分享
            </el-button>
          </div>
        </template>
        <template v-else-if="!qrLoading">
          <div class="device-qr__empty">当前设备未开启分享</div>
          <el-button
            type="primary"
            :loading="qrActing"
            @click="onEnableShare"
          >
            开启分享
          </el-button>
        </template>
      </div>
    </vbw-dialog>
  </div>
</template>

<script>
import { Drawer } from "element-ui";
import QRCode from "qrcode";
import {
  getDeviceInfo,
  updateDeviceName,
  generateDeviceShare,
  readDeviceShareQr,
  cancelDeviceShare,
} from "@/api/user/monitor";
import { regEx, STATIC } from "@/utils/constant";
import { aes } from "@/utils/cryption";

const EMPTY_SIP = () => ({
  sipIp: "",
  sipId: "",
  sipDomain: "",
  localPort: "",
  accountPwd: "",
});

export default {
  name: "MonitorDeviceInfo",
  components: {
    ElDrawer: Drawer,
  },
  props: {
    // 当前播放设备 id（视频 id）
    videoId: {
      type: [String, Number],
      default: "",
    },
    // 是否允许查看和修改设备信息
    editable: {
      type: Boolean,
      default: true,
    },
    // 为 false 时不渲染按钮，由外部调用 onOpen
    showTrigger: {
      type: Boolean,
      default: true,
    },
  },
  data() {
    return {
      DEVICE_NAME_MAX_LENGTH: STATIC.DEVICE_NAME_MAX_LENGTH,
      visible: false,
      loading: false,
      qrVisible: false,
      qrLoading: false,
      qrActing: false,
      qrSeq: 0,
      qrUrl: "",
      shareUrl: "",
      loadedId: "",
      loadedData: null,
      pending: null,
      pendingId: "",
      loadSeq: 0,
      form: {
        name: "",
        id: "",
        deviceId: "",
        status: "",
        sourceDesc: "",
        channelId: "",
        shareStatus: null,
        sipConfig: EMPTY_SIP(),
      },
      formRules: {
        name: [
          {
            required: true,
            message: "请输入设备名称",
            trigger: ["blur", "change"],
          },
          {
            pattern: regEx.deviceName,
            message: "请输入中文/英文数字组合",
            trigger: ["blur", "change"],
          },
        ],
      },
    };
  },
  computed: {
    deviceSubtitle() {
      const name = this.form.name || "-";
      const deviceId = this.form.deviceId || "-";
      return `${name} · ${deviceId}`;
    },
    statusClass() {
      if (this.form.status === "在线") return "is-online";
      if (this.form.status === "离线") return "is-offline";
      return "";
    },
  },
  watch: {
    videoId: {
      immediate: true,
      handler(id) {
        this.onCloseQr();
        if (id) {
          this.load(id);
        }
      },
    },
  },
  methods: {
    decrypt(encryptedData) {
      return encryptedData ? aes.de(encryptedData, "e80e3bb91fa0aa158a0320ff5dcf6f93") : "";
    },
    /**
     * 拉取设备详情。同一 id 在请求未结束或已有结果时不重复请求。
     * @param videoId
     * @returns {Promise<object|null>}
     */
    load(videoId) {
      const id = videoId || this.videoId;
      if (!id) return Promise.resolve(null);
      if (this.loadedId === String(id) && this.loadedData) {
        this.$emit("loaded", this.loadedData);
        return Promise.resolve(this.loadedData);
      }
      if (this.pending && this.pendingId === String(id)) {
        return this.pending;
      }
      const seq = ++this.loadSeq;
      this.pendingId = String(id);
      this.loading = true;
      this.pending = getDeviceInfo(id)
        .then((res) => {
          const data = res.data || {};
          if (seq !== this.loadSeq) return data;
          this.loadedId = String(id);
          this.loadedData = data;
          this.fillForm(data);
          this.$emit("loaded", data);
          return data;
        })
        .finally(() => {
          if (this.pendingId === String(id)) {
            this.pending = null;
            this.loading = false;
          }
        });
      return this.pending;
    },
    fillForm(data) {
      this.form.name = data.name || "";
      this.form.id = data.id == null || data.id === "" ? "" : String(data.id);
      this.form.deviceId = data.deviceId || "";
      this.form.channelId = data.channelId || "";
      this.applyShareStatus(data.shareStatus);
      this.form.sipConfig = data.sipConfig || EMPTY_SIP();
      this.form.status = this.$store.getters.dict.onlineStatus[data.online] || "";
      this.form.sourceDesc =
        "云存储" +
        data.cloudRecordSaveDays +
        "天" +
        (data.algorithmSceneName ? "," + data.algorithmSceneName : "");
    },
    onOpen() {
      if (!this.editable) {
        this.$message.error(STATIC.NO_AUTH_TIP);
        return;
      }
      if (!this.videoId) {
        this.$message.warning("缺少设备标识");
        return;
      }
      this.visible = true;
      if (this.loadedId === String(this.videoId) && this.loadedData) {
        this.fillForm(this.loadedData);
        this.$nextTick(() => {
          this.$refs.formRef && this.$refs.formRef.clearValidate();
        });
        return;
      }
      this.load(this.videoId);
    },
    onCancel() {
      this.visible = false;
    },
    applyShareStatus(status) {
      if (status === 0 || status === "0") {
        this.form.shareStatus = 0;
        return;
      }
      if (status === 1 || status === "1") {
        this.form.shareStatus = 1;
        return;
      }
      this.form.shareStatus = null;
    },
    patchLoadedShare(status) {
      if (this.loadedData) {
        this.loadedData.shareStatus = status;
      }
    },
    equipmentId() {
      const id = this.form.id || this.videoId;
      if (id == null || id === "") return "";
      return String(id);
    },
    isStaleQr(seq, equipmentId) {
      return seq !== this.qrSeq || !this.qrVisible || this.equipmentId() !== equipmentId;
    },
    showRequestError(err, fallback) {
      if (err === 401 || err === 404 || err === 500) return;
      this.$message.error(fallback);
    },
    onShowQr() {
      const equipmentId = this.equipmentId();
      if (!equipmentId) {
        this.$message.warning("缺少设备标识");
        return;
      }
      this.qrVisible = true;
      this.qrUrl = "";
      this.shareUrl = "";
      const seq = ++this.qrSeq;
      if (this.form.shareStatus == null) {
        this.refreshShareStatus(equipmentId, seq).then(() => {
          if (this.isStaleQr(seq, equipmentId)) return;
          if (this.form.shareStatus === 1) {
            this.loadQrImage(equipmentId, seq);
          }
        });
        return;
      }
      if (this.form.shareStatus === 1) {
        this.loadQrImage(equipmentId, seq);
      }
    },
    refreshShareStatus(equipmentId, seq) {
      this.qrLoading = true;
      return getDeviceInfo(equipmentId)
        .then((res) => {
          if (this.isStaleQr(seq, equipmentId)) return;
          const data = res.data || {};
          this.applyShareStatus(data.shareStatus);
          this.patchLoadedShare(data.shareStatus);
        })
        .catch((err) => {
          if (!this.isStaleQr(seq, equipmentId)) {
            this.showRequestError(err, "加载失败");
          }
        })
        .finally(() => {
          if (seq === this.qrSeq) this.qrLoading = false;
        });
    },
    loadQrImage(equipmentId, seq) {
      this.qrLoading = true;
      readDeviceShareQr(equipmentId)
        .then((res) => {
          if (this.isStaleQr(seq, equipmentId)) return;
          return this.applyShare(res.data, equipmentId, seq);
        })
        .catch((err) => {
          if (this.isStaleQr(seq, equipmentId)) return;
          this.qrUrl = "";
          this.showRequestError(err, "二维码加载失败");
          return this.refreshShareStatus(equipmentId, seq);
        })
        .finally(() => {
          if (seq === this.qrSeq) this.qrLoading = false;
        });
    },
    buildShareUrl(equipmentId, token) {
      const base = String(process.env.VUE_APP_H5_BASE_URL || "").trim().replace(/\/$/, "");
      if (!base) {
        throw new Error("未配置分享播放地址");
      }
      const query = new URLSearchParams({
        equipmentId: String(equipmentId),
        token: String(token),
      }).toString();
      return `${base}/#/pages/public-play/index?${query}`;
    },
    async applyShare(data, equipmentId, seq) {
      if (!data || data.equipmentId !== String(equipmentId) ||
          typeof data.token !== "string" || !/^[A-Za-z0-9_-]{43}$/.test(data.token)) {
        throw new Error("分享凭证无效，请重新加载");
      }
      const shareUrl = this.buildShareUrl(data.equipmentId, data.token);
      const qrUrl = await QRCode.toDataURL(shareUrl, { width: 220, margin: 2 });
      if (this.isStaleQr(seq, equipmentId)) return;
      this.qrUrl = qrUrl;
      this.shareUrl = shareUrl;
    },
    onEnableShare() {
      if (this.qrActing) return;
      const equipmentId = this.equipmentId();
      if (!equipmentId) {
        this.$message.warning("缺少设备标识");
        return;
      }
      const seq = this.qrSeq;
      this.qrActing = true;
      generateDeviceShare(equipmentId)
        .then((res) => {
          if (this.isStaleQr(seq, equipmentId)) return;
          const data = res.data || {};
          this.form.shareStatus = 1;
          this.patchLoadedShare(1);
          return this.applyShare(data, equipmentId, seq);
        })
        .catch((err) => {
          if (this.isStaleQr(seq, equipmentId)) return;
          this.showRequestError(err, "二维码生成失败");
          this.refreshShareStatus(equipmentId, seq);
        })
        .finally(() => {
          if (seq === this.qrSeq) this.qrActing = false;
        });
    },
    onCopyShare() {
      if (this.qrActing) return;
      const equipmentId = this.equipmentId();
      const seq = this.qrSeq;
      const copy = (url) => {
        if (!url || this.isStaleQr(seq, equipmentId)) return;
        this.writeClipboard(url);
      };
      if (this.shareUrl) {
        copy(this.shareUrl);
        return;
      }
      this.qrActing = true;
      readDeviceShareQr(equipmentId)
        .then(async (res) => {
          if (this.isStaleQr(seq, equipmentId)) return;
          const data = res.data || {};
          this.form.shareStatus = 1;
          this.patchLoadedShare(1);
          await this.applyShare(data, equipmentId, seq);
          copy(this.shareUrl);
        })
        .catch((err) => {
          if (this.isStaleQr(seq, equipmentId)) return;
          this.showRequestError(err, "复制链接失败");
          this.refreshShareStatus(equipmentId, seq);
        })
        .finally(() => {
          if (seq === this.qrSeq) this.qrActing = false;
        });
    },
    writeClipboard(text) {
      const done = () => this.$message.success("链接已复制");
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).then(done).catch(() => this.fallbackCopy(text, done));
        return;
      }
      this.fallbackCopy(text, done);
    },
    fallbackCopy(text, done) {
      const textarea = document.createElement("textarea");
      textarea.value = text;
      textarea.style.position = "fixed";
      textarea.style.opacity = "0";
      document.body.appendChild(textarea);
      textarea.select();
      try {
        document.execCommand("copy");
        done();
      } catch (err) {
        this.$message.error("复制失败");
      }
      document.body.removeChild(textarea);
    },
    onPrintQr() {
      if (!this.qrUrl || this.qrUrl.indexOf("data:image/") !== 0) return;
      const frame = document.createElement("iframe");
      frame.setAttribute("aria-hidden", "true");
      frame.style.position = "fixed";
      frame.style.right = "0";
      frame.style.bottom = "0";
      frame.style.width = "0";
      frame.style.height = "0";
      frame.style.border = "0";
      document.body.appendChild(frame);
      const doc = frame.contentWindow.document;
      const name = this.escapeHtml(this.form.name || "");
      doc.open();
      doc.write(
        `<!DOCTYPE html><html><head><title>设备二维码</title></head><body style="margin:0;text-align:center;font-family:sans-serif;"><img src="${this.qrUrl}" style="width:240px;height:240px;margin-top:24px;" /><p>${name}</p></body></html>`
      );
      doc.close();
      const printAndRemove = () => {
        frame.contentWindow.focus();
        frame.contentWindow.print();
        setTimeout(() => {
          if (frame.parentNode) frame.parentNode.removeChild(frame);
        }, 500);
      };
      setTimeout(printAndRemove, 200);
    },
    escapeHtml(text) {
      return String(text)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
    },
    onCancelShare() {
      if (this.qrActing) return;
      const equipmentId = this.equipmentId();
      if (!equipmentId) return;
      this.$confirm("确定取消该设备的分享吗？取消后，原分享链接将不能继续预览。", "提示", {
        type: "warning",
      })
        .then(() => {
          const seq = this.qrSeq;
          this.qrActing = true;
          cancelDeviceShare(equipmentId)
            .then(() => {
              if (this.isStaleQr(seq, equipmentId)) return;
              this.form.shareStatus = 0;
              this.patchLoadedShare(0);
              this.qrUrl = "";
              this.shareUrl = "";
              this.$message.success("已取消分享");
            })
            .catch((err) => {
              if (this.isStaleQr(seq, equipmentId)) return;
              this.showRequestError(err, "取消分享失败");
              this.refreshShareStatus(equipmentId, seq);
            })
            .finally(() => {
              if (seq === this.qrSeq) this.qrActing = false;
            });
        })
        .catch(() => {});
    },
    onCloseQr() {
      this.qrSeq += 1;
      this.qrVisible = false;
      this.qrLoading = false;
      this.qrActing = false;
      this.qrUrl = "";
      this.shareUrl = "";
    },
    onConfirm() {
      this.$refs.formRef.validate((valid) => {
        if (!valid) return;
        const params = {
          videoId: this.form.id,
          name: this.form.name,
        };
        updateDeviceName(params).then(() => {
          if (this.loadedData) {
            this.loadedData.name = params.name;
          }
          this.visible = false;
          this.$emit("rename", params.name, params.videoId);
        });
      });
    },
  },
};
</script>

<style lang="scss">
.device-info-drawer .el-drawer__body {
  padding: 0;
  overflow: hidden;
}
</style>

<style scoped lang="scss">
.monitor-device-info {
  display: inline-flex;
}
.device-info {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #ffffff;

  &__header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    padding: 16px 24px;
    border-bottom: 1px solid #e5e6eb;
  }

  &__heading {
    min-width: 0;
    padding-right: 16px;
  }

  &__title {
    font-weight: 500;
    font-size: 16px;
    line-height: 24px;
    color: #1d2129;
  }

  &__subtitle {
    margin-top: 4px;
    overflow: hidden;
    font-size: 13px;
    line-height: 20px;
    color: #86909c;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__close {
    margin-top: 3px;
    font-size: 18px;
    color: #86909c;
    cursor: pointer;
    &:hover {
      color: #1d2129;
    }
  }

  &__body {
    flex: 1;
    padding: 20px 24px 8px;
    overflow-y: auto;

    ::v-deep .el-form-item {
      margin-bottom: 16px;
    }

    ::v-deep .el-form-item__label {
      color: #4e5969;
    }

    ::v-deep .el-input {
      width: 100%;
    }

    ::v-deep .is-offline.is-disabled .el-input__inner {
      color: #ff4e4e;
      -webkit-text-fill-color: #ff4e4e;
    }

    ::v-deep .is-online.is-disabled .el-input__inner {
      color: #00c852;
      -webkit-text-fill-color: #00c852;
    }
  }

  &__footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px 24px;
    border-top: 1px solid #e5e6eb;
  }

  &__footer-actions {
    display: flex;
    gap: 12px;
  }
}
.device-qr {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-height: 180px;
  img {
    width: 220px;
    height: 220px;
  }
  &__name {
    margin-top: 12px;
    font-size: 14px;
    line-height: 22px;
    color: #1d2129;
  }
  &__id {
    margin-top: 4px;
    font-size: 13px;
    line-height: 20px;
    color: #86909c;
  }
  &__actions {
    display: flex;
    justify-content: center;
    margin-top: 16px;
  }
  &__empty {
    margin: 24px 0;
    font-size: 14px;
    line-height: 22px;
    color: #86909c;
  }
}
</style>
