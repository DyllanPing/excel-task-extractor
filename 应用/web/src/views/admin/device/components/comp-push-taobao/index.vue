<!--
 - 视频监控-淘宝闪购绑定（仅弹窗，由列表页 open(row) 打开）
-->
<template>
  <div class="monitor-taobao-wrap">
    <vbw-dialog
      :visible="taobaoDialogVisible"
      :title="isTaobaoBinded ? '淘宝解绑' : '淘宝绑定'"
      width="560px"
      :append-to-body="true"
      :modal-append-to-body="true"
      :confirmText="confirmText"
      :disabled="actionSubmitting"
      @open="handleDialogOpen"
      @cancel="handleTaobaoCancel"
      @confirm="onTaobaoDialogConfirm"
    >

      <el-form
        :disabled="isTaobaoBinded"
        :model="taobaoForm"
        :rules="taobaoRules"
        ref="taobaoForm"
        label-width="150px"
        class="taobao-form"
      >
        <el-form-item label="统一社会信用代码" prop="creditCode">
          <el-input
            v-model="taobaoForm.creditCode"
            placeholder="请输入统一社会信用代码"
            @input="onCreditCodeInput"
          />
        </el-form-item>
        <div class="taobao-hint-between-row">
          <div class="taobao-hint-label-gutter" aria-hidden="true" />
          <div class="tooltip">
            <i class="el-icon-info tooltip-icon" aria-hidden="true" />
            <span class="tooltip-text">{{ storeIdFieldHint }}</span>
          </div>
        </div>
        <el-form-item label="门店ID" prop="storeId">
          <el-input v-model="taobaoForm.storeId" placeholder="选填，从商家端门店信息获取" />
        </el-form-item>
        <el-form-item label="设备点位" prop="devicePoint">
          <el-select v-model="taobaoForm.devicePoint" placeholder="请选择设备点位" style="width: 100%">
            <el-option
              v-for="opt in devicePointOptions"
              :key="opt.value"
              :label="opt.label"
              :value="opt.value"
            />
          </el-select>
        </el-form-item>
      </el-form>

      <comp-push-resource-section
        v-model="selectedPushResource"
        :list="pushResourceList"
        :loading="pushResourceLoading"
        :title="isTaobaoBinded ? '平台推送资源包（已绑定）' : '选择平台推送资源包'"
        :readonly="isTaobaoBinded"
        :bound-fallback-id="String(taobaoResourceId || '')"
      />
    </vbw-dialog>
  </div>
</template>

<script>
import {
  getDeviceInfo, // 获取设备信息
  getValidateShopVideoStatus, // 校验淘宝的社会信用代码
  postSyncShopVideoDevices, // 推送与提交
  getElemePushDetail, // 回显的数据
  listAvailablePushResource, // 资源包列表
  getResourceById, // 已绑定资源包详情
} from "@/api/user/monitor";


import CompPushResourceSection from "../comp-push-resource-section/index.vue";


export default {
  name: "PushTaobao",
  components: { CompPushResourceSection },
  data() {
    return {
      currentDeviceId: "",
      userId:'',

      taobaoLoading: false,
      taobaoDialogVisible: false,
      isTaobaoBinded: false,
      taobaoResourceId: "",
      taobaoBindDetail: {},
      pushResourceLoading: false,
      pushResourceList: [],
      selectedPushResource: null,
      actionSubmitting: false,
      devicePointOptions: [
        { value: '15', label: "加工制作区域" },
        { value: '14', label: "餐具洗消区域" },
        { value: '13', label: "专间区域" },
        { value: '12', label: "烹饪制作区域" },
        { value: '11', label: "粗加工区域" },
        { value: '2', label: "前厅" },
        { value: '0', label: "其他区域" },
      ],
      taobaoForm: {
        creditCode: "",
        storeId: "",
        devicePoint: "",
      },
      taobaoRules: {
        creditCode: [
          { required: true, message: "请输入统一社会信用代码", trigger: "blur" },
        ],
        devicePoint: [
          { required: true, message: "请选择设备点位", trigger: "change" },
        ],
      },
      /** 夹在「社会信用代码」与「门店ID」输入框之间的单行说明 */
      storeIdFieldHint:
        "门店ID怎么查询？登陆商家版app-我的-门店设置-门店ID",
    };
  },
  computed: {
    resolvedDeviceId() {
      return this.currentDeviceId  || "";
    },
    confirmText() {
      return this.isTaobaoBinded ? "解除绑定" : "立即绑定";
    },
  },
  methods: {
    /**
     * 统一社会信用代码禁止输入空格（含首尾与中间），粘贴内容同样实时去除
     */
    onCreditCodeInput(value) {
      const sanitized = (value || "").replace(/\s/g, "");
      if (sanitized !== value) {
        this.taobaoForm.creditCode = sanitized;
      }
    },
    /**
     * 由列表页传入设备行打开弹窗（绑定 / 已绑定仅提示）
     * @param {object} row 表格行，需含 deviceId 或 id
     */
    open(row) {
      if (!row) return;
      const deviceId = row.id;
      this.userId = row.userId || "";
      if (!deviceId) {
        this.$message.warning("缺少设备标识");
        return;
      }
      this.onTaobaoOpen(deviceId);
    },
    async syncBindStatusFromServer() {
      const id = this.resolvedDeviceId;
      if (!id) return;
      try {
        const res = await getDeviceInfo(id);
        if (res.data) {
          this.isTaobaoBinded = Boolean(res.data.isTbShanGou || res.data.isTaobaoFlashBuy);
        }
      } catch (_) {
        /* 入口角标失败不阻塞操作 */
      }
    },
    handleDialogOpen() {
      this.fetchPushResourceList();
    },
    async fetchPushResourceList() {
      this.pushResourceLoading = true;
      try {
        const params = {
          pageNum: 1,
          pageSize: 50,
          resourceType: "3",
          userId: this.userId,
        };
        let res = null;
        if (this.isTaobaoBinded && this.taobaoResourceId) {
          res = await getResourceById({ resourceId: this.taobaoResourceId });
          res.data = res.data ? [res.data] : [];
        } else {
          res = await listAvailablePushResource(params);
        }
        const list = res.data || [];
        list.forEach((item) => {
          
          const used = item.usedCount || 0;
          const total = item.totalCount || 0;
          item.availableCount = total - used;
        });
        this.pushResourceList = list;
        this.applyResourceSelectionAfterFetch();
      } catch (_) {
        this.pushResourceList = [];
        this.selectedPushResource = null;
      } finally {
        this.pushResourceLoading = false;
      }
    },
    applyResourceSelectionAfterFetch() {
      if (!this.pushResourceList.length) {
        this.selectedPushResource = null;
        return;
      }
      if (this.isTaobaoBinded && this.taobaoResourceId) {
        const found = this.pushResourceList.find(
          (r) => String(r.id) === String(this.taobaoResourceId)
        );
        this.selectedPushResource = found || null;
      } else if (!this.isTaobaoBinded) {
        this.selectedPushResource = this.pushResourceList[0];
      }
    },
    handleTaobaoCancel() {
      this.taobaoDialogVisible = false;
    },
    async onTaobaoDialogConfirm() {
      if (this.isTaobaoBinded) {
        try {
          await this.$confirm("确定要解除该设备的淘宝闪购绑定吗？");
        } catch {
          return;
        }
        await this.onTaobaoUnbind();
        return;
      }
      const valid = await this.$refs.taobaoForm.validate().catch(() => false);
      if (!valid) return;
      if (!this.selectedPushResource || !this.selectedPushResource.id) {
        this.$message.warning("请选择平台推送资源包");
        return;
      }
      try {
        await this.$confirm("确定要立即绑定该设备到淘宝闪购平台吗？");
      } catch {
        return;
      }
      await this.onTaobaoBind();
    },
    async onTaobaoOpen(deviceId) {
      if (this.taobaoLoading) return;
      this.currentDeviceId = deviceId;
      this.taobaoLoading = true;
      this.$refs.taobaoForm?.clearValidate();
      try {
        const res = await getDeviceInfo(deviceId);
        const d = res.data;
        d.taobao = d.pushMclz || false;
        if(!d.taobao){  // 语义不同是正常的 
          this.$message.error("该设备不支持推送淘宝");
          return
        }

        this.isTaobaoBinded = d.taobaoFlashResourceId ? true : false; // 语义不同是正常的
        this.taobaoResourceId = d.taobaoFlashResourceId ;

        this.taobaoForm.creditCode =   d.taobaoCreditCode || "";
        this.taobaoForm.storeId = d.shopId || "";
        this.taobaoForm.devicePoint = d.devicePoint || "0";

        if (this.isTaobaoBinded) {
          await this.fetchTaobaoBindDetail(deviceId);
        }

        this.taobaoDialogVisible = true;
      } catch (err) {
        this.$message.error("无法加载设备信息");
      } finally {
        this.taobaoLoading = false;
      }
    },
    async fetchTaobaoBindDetail(deviceId) {
      try {
        const res = await getElemePushDetail({ equipmentId: deviceId });
        const detail = res && res.data ? res.data : {};
        this.taobaoBindDetail = {
          ...this.taobaoBindDetail,
          ...detail,
        };
        this.taobaoResourceId = detail.resourceId ;
        this.taobaoForm.creditCode = this.taobaoForm.creditCode || detail.licenseNo || "";
        this.taobaoForm.storeId = this.taobaoForm.storeId || detail.shopId || "";
        this.taobaoForm.devicePoint = String(detail.subType) || '0' ;
      } catch (_) {
        this.taobaoBindDetail = {};
      }
    },
    buildSyncPayload(operateType) {
      const parsedDevicePoint = this.taobaoForm.devicePoint;
      const resolvedResourceId =
        operateType === "1"
          ? this.selectedPushResource && this.selectedPushResource.id
          : this.taobaoResourceId ||
            ( this.selectedPushResource && this.selectedPushResource.id ) ||
            this.taobaoBindDetail.resourceId;

      return {
        licenseNo: (this.taobaoForm.creditCode || "").replace(/\s/g, ""),
        operateType,
        shopId: this.taobaoForm.storeId || this.taobaoBindDetail.shopId || '',
        resourceId: resolvedResourceId,
        equipmentCameraId: this.currentDeviceId,
        subType: parsedDevicePoint || '' ,
      };
    },
    async onTaobaoBind() {
      let payload = this.buildSyncPayload("1");
      
      this.actionSubmitting = true;
      try {
        const verifyRes = await getValidateShopVideoStatus({
          licenseNo: (this.taobaoForm.creditCode || "").replace(/\s/g, ""),
        });
        if (!verifyRes.data) {
          this.$message.error("该证照未在淘宝闪购资质审核通过");
          return;
        }

        const syncRes = await postSyncShopVideoDevices(payload);
        if (syncRes.data.result) {
          const msg = syncRes.data.error ? syncRes.data.error.message : "绑定成功";
          this.$message.success(msg);
          this.taobaoDialogVisible = false;
          this.isTaobaoBinded = true;
          this.taobaoResourceId = String(this.selectedPushResource.id);
          this.$emit("taobaoBind");
        } else {
           this.$message.error(syncRes.data.error?.message||"绑定失败，请稍后重试");
        }
      } catch (err) {

        console.log("err", err);
        this.$message.error("绑定失败，请稍后重试");

      } finally {
        this.actionSubmitting = false;
      }
    },
    async onTaobaoUnbind() {
      this.actionSubmitting = true;
      try {
        const payload = this.buildSyncPayload("3");
        if (!payload.resourceId) {
          this.$message.error("缺少资源包信息，无法解绑");
          return;
        }
        const syncRes = await postSyncShopVideoDevices(payload);
        if (syncRes.code === 200) {
          this.$message.success("解绑成功");
          this.taobaoDialogVisible = false;
          this.isTaobaoBinded = false;
          this.taobaoResourceId = "";
          this.taobaoBindDetail = {};
          this.selectedPushResource = null;
          this.$emit("taobaoUnbind");
        } else {
          this.$message.error("解绑失败：" + (syncRes.message || syncRes.msg || "未知错误"));
        }
      } catch (err) {
        console.log("err", err);        
        this.$message.error( "解绑失败，请稍后重试");
      } finally {
        this.actionSubmitting = false;
      }
    },
  },
};
</script>

<style scoped lang="scss">
.monitor-taobao-wrap {
  display: inline-flex;
  align-items: center;
}
::v-deep .taobao-form {
  .el-input,
  .el-input .el-input__inner,
  .el-select,
  .el-cascader {
    width: 100%;
  }
}
.taobao-device-info {
  margin-bottom: 16px;
  padding: 12px 16px;
  background: #fafafa;
  border-radius: 8px;
  border: 1px solid #f0f0f0;
}
.taobao-info-row {
  display: flex;
  align-items: flex-start;
  font-size: 14px;
  line-height: 22px;
  & + & {
    margin-top: 8px;
  }
}
.taobao-info-label {
  flex: 0 0 120px;
  color: #8c8c8c;
}
.taobao-info-value {
  flex: 1;
  color: #262626;
  word-break: break-all;
}

.taobao-form ::v-deep .el-input__inner,
.taobao-form ::v-deep .el-select {
  width: 100%;
}

.taobao-hint-between-row {
  display: flex;
  align-items: stretch;
  margin: 6px 0 14px;
}
.taobao-hint-label-gutter {
  flex: 0 0 150px;
}
.taobao-form .tooltip {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 8px 12px;
  border-radius: 8px;
  border: 1px solid #e8ecf4;
  background: linear-gradient(98deg, #f6f9ff 0%, #fafbfd 48%, #ffffff 100%);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.9);
}
.taobao-form .tooltip .tooltip-icon {
  flex-shrink: 0;
  margin-top: 2px;
  font-size: 14px;
  color: #2d68f6;
}
.taobao-form .tooltip .tooltip-text {
  flex: 1;
  min-width: 0;
  font-size: 12px;
  line-height: 1.55;
  color: #5c6169;
  letter-spacing: 0.01em;
  word-break: break-all;
}
</style>
