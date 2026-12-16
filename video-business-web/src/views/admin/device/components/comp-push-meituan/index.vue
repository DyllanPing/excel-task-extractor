<!--
 - 视频监控-上美团（入口按钮 + 绑定/解绑弹窗）
-->
<template>
  <vbw-dialog
    :visible="meituanDialogVisible"
    :title="isMeituanBinded ? '美团解绑' : '美团绑定'"
    width="560px"
    :append-to-body="true"
    :modal-append-to-body="true"
    :confirmText="confirmText"
    :disabled="actionSubmitting"
    @open="handleDialogOpen"
    @cancel="handleMeituanCancel"
    @confirm="onMeituanDialogConfirm"
  >
    <el-form
      :disabled="isOverTime || isMeituanBinded"
      :model="meituanForm"
      :rules="meituanRules"
      ref="meituanForm"
      label-width="140px"
      class="meituan-form"
    >
      <el-form-item label="统一社会信用代码" prop="creditCode">
        <el-input
          v-model="meituanForm.creditCode"
          placeholder="请输入统一社会信用代码"
          @input="onCreditCodeInput"
        />
      </el-form-item>
      <el-form-item label="设备名称" prop="deviceDesc">
        <el-input
          v-model="meituanForm.deviceDesc"
          maxlength="50"
          show-word-limit
          placeholder="请输入设备名称"
        />
      </el-form-item>
    </el-form>

    <!-- 选择平台推送资源包（与推送市监局同一资源池，resourceType=3） -->
    <comp-push-resource-section
      v-model="selectedPushResource"
      :list="pushResourceList"
      :loading="pushResourceLoading"
      :title="isMeituanBinded ? '平台推送资源包（已绑定）' : '选择平台推送资源包'"
      :readonly="isMeituanBinded"
      :bound-fallback-id="String(meituanResourceId || '')"
    />

  </vbw-dialog>
</template>

<script>
import { getDeviceInfo, postSyncBind, postSyncUnbind, listAvailablePushResource , getResourceById } from "@/api/user/monitor";
import CompPushResourceSection from "../comp-push-resource-section/index.vue";

export default {
  name: "UpMeituan",
  components: { CompPushResourceSection },
  data() {
    return {
      isOverTime:false,
      meituanLoading: false,
      meituanDialogVisible: false,
      deviceInfoUpMeituan: {},
      isMeituanBinded: false,
      userId:'',

      meituanResourceId: "",
      pushResourceLoading: false,
      pushResourceList: [],
      selectedPushResource: null,
      actionSubmitting: false,
      meituanForm: {
        creditCode: "",
        deviceDesc: "",
      },
      meituanRules: {
        creditCode: [
          { required: true, message: "请输入统一社会信用代码", trigger: "blur" },
        ],
        deviceDesc: [
          { required: true, message: "请输入设备名称", trigger: "blur" },
          { max: 50, message: "最多50个字符", trigger: "blur" },
        ],
      },
    };
  },
  computed: {
    confirmText() {
      if (this.isOverTime && this.isMeituanBinded ) {
        return false;
      }
      return this.isMeituanBinded ? "解除绑定" : "立即绑定";
    },
  },
  methods: {
    /**
     * 统一社会信用代码禁止输入空格（含首尾与中间），粘贴内容同样实时去除
     */
    onCreditCodeInput(value) {
      const sanitized = (value || "").replace(/\s/g, "");
      if (sanitized !== value) {
        this.meituanForm.creditCode = sanitized;
      }
    },
    handleDialogOpen() {
      this.fetchPushResourceList();
    },
    async fetchPushResourceList() {
      this.pushResourceLoading = true;
      try {
        let params = {
          pageNum: 1,
          pageSize: 50,
          resourceType: "3",
          userId: this.userId,
        };

        let res = null;
        if(this.isMeituanBinded) {
           res = await getResourceById({resourceId: this.meituanResourceId }); 
           res.data = [res.data]
        }else{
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
      if (this.isMeituanBinded && this.meituanResourceId) {
        const found = this.pushResourceList.find(
          (r) => String(r.id) === String(this.meituanResourceId)
        );
        this.selectedPushResource = found || null;
      } else if (!this.isMeituanBinded) {
        this.selectedPushResource = this.pushResourceList[0];
      }
    },
    handleMeituanCancel() {
      this.meituanDialogVisible = false;
    },
    async onMeituanDialogConfirm() {
      if (this.isMeituanBinded) {
        try {
          await this.$confirm("确定要解除该设备的美团绑定吗？");
        } catch {
          return;
        }
        await this.onMeituanUnbind();
        return;
      }
      const valid = await this.$refs.meituanForm.validate().catch(() => false);
      if (!valid) return;
      if (!this.selectedPushResource || !this.selectedPushResource.id) {
        this.$message.warning("请选择平台推送资源包");
        return;
      }
      try {
        await this.$confirm("确定要立即绑定该设备到美团平台吗？");
      } catch {
        return;
      }
      await this.onMeituanBind();
    },
    /**
     * 由列表页传入设备行数据打开弹窗（绑定 / 解绑）
     * @param {object} row 表格行，需含 deviceId 或 id
     */
    open(row) {
      if (!row) return;
      const deviceId =  row.id;
      this.userId = row.userId || '';
      if (!deviceId) {
        this.$message.warning("缺少设备标识");
        return;
      }
      this.openWithdeviceId(deviceId);
    },
    async openWithdeviceId(deviceId) {
      if (this.meituanLoading) return;
      this.meituanLoading = true;
      this.$refs.meituanForm?.clearValidate();
      try {
        const res = await getDeviceInfo(deviceId);
        const d = res.data;
        if(!d.meiTuan){
          this.$message.error("该设备不支持推送美团");
          return
        }
        this.deviceInfoUpMeituan.deviceId = d.deviceId;
        this.deviceInfoUpMeituan.channelId = d.channelId;

        this.isMeituanBinded = Boolean(d.isMeituan);

        this.isOverTime = d.isOverTime
        this.meituanResourceId = d.meituanResourceId || '';

        this.meituanForm.creditCode = d.creditCode || "";
        this.meituanForm.deviceDesc = d.deviceDesc || d.name || "";

        this.meituanDialogVisible = true; // 打开弹窗
      } catch (err) {
        this.$message.error("无法加载设备信息");
      } finally {
        this.meituanLoading = false;
      }
    },
    async onMeituanBind() {
      if(this.isOverTime){
          this.$message.error("设备已过操作期限！");
          return
      }
      this.actionSubmitting = true;
      try {
        const res = await postSyncBind({
          syncMode: 2,
          sociallyUniformNum: (this.meituanForm.creditCode || "").replace(/\s/g, ""),
          deviceCode: this.deviceInfoUpMeituan.deviceId,
          channelNo: this.deviceInfoUpMeituan.channelId,
          deviceDesc: this.meituanForm.deviceDesc,
        }, this.selectedPushResource.id);
        if (res.code == 200) {
          const msg = typeof res.data === "string" ? res.data : "绑定成功";
          this.$message.success(msg);
          this.meituanDialogVisible = false;
          this.isMeituanBinded = true;
          this.meituanResourceId = String(this.selectedPushResource.id);
          this.$emit('meituanBind');
        } else {
          this.$message.error("绑定失败：" + (res.message || "未知错误"));
        }
      } catch (err) {
        return;
      } finally {
        this.actionSubmitting = false;
      }
    },
    async onMeituanUnbind() {
      if(this.isOverTime){
          this.$message.error("设备已过操作期限！");
          return
      }
      this.actionSubmitting = true;
      try {
        const res = await postSyncUnbind({
          syncMode: 2,
          sociallyUniformNum: (this.meituanForm.creditCode || "").replace(/\s/g, ""),
          deviceCode: this.deviceInfoUpMeituan.deviceId,
          channelNo: this.deviceInfoUpMeituan.channelId,
          deviceDesc: this.meituanForm.deviceDesc,
        }, this.meituanResourceId || this.selectedPushResource?.id,);

        if (res.code == 200) {
          this.$message.success("解绑成功");
          this.meituanDialogVisible = false;
          this.isMeituanBinded = false;
          this.meituanResourceId = "";
          this.$emit('meituanUnbind');
        } else {
          this.$message.error("解绑失败：" + (res.msg || "未知错误"));
        }
      } catch (err) {
        return;
      } finally {
        this.actionSubmitting = false;
      }
    },
  },
};
</script>

<style scoped lang="scss">
.monitor-meituan-wrap {
  display: inline-flex;
  align-items: center;
}
.up-meituan-icon {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 8px 16px;
  background: #ffffff;
  border: 1px solid #d9d9d9;
  border-radius: 2px;
  cursor: pointer;
  &::before {
    content: "";
    display: inline-block;
    width: 20px;
    height: 20px;
    margin-right: 4px;
    background-image: url("~@/assets/images/monitor/up-meituan.png");
    background-size: contain;
  }
  &.is-bound {
    color: #52c41a;
    border-color: #b7eb8f;
    background: #f6ffed;
  }
}

.meituan-device-info {
  margin-bottom: 16px;
  padding: 12px 16px;
  background: #fafafa;
  border-radius: 8px;
  border: 1px solid #f0f0f0;
}
.meituan-info-row {
  display: flex;
  align-items: flex-start;
  font-size: 14px;
  line-height: 22px;
  & + & {
    margin-top: 8px;
  }
}
.meituan-info-label {
  flex: 0 0 120px;
  color: #8c8c8c;
}
.meituan-info-value {
  flex: 1;
  color: #262626;
  word-break: break-all;
}

.meituan-form ::v-deep .el-input__inner {
  width: 100%;
}
</style>
