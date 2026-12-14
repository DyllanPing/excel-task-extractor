<template>
  <el-dialog
    :title="dialogTitle"
    :visible.sync="dialogVisible"
    width="500px"
    :before-close="handleClose"
    append-to-body
    custom-class="push-market-dialog"
    @open="handleOpen"
  >
    <!-- 选择平台推送资源包模块 -->
    <el-form
      ref="form"
      :model="formData"
      :rules="rules"
      label-width="110px"
      class="push-market-form"
    >

      <el-form-item label="经营许可证号" prop="licenseNo">
        <div class="input-with-button">
          <el-input
            v-model="formData.licenseNo"
            placeholder="请输入经营许可证号"
            @input="onLicenseNoInput"
          >
          </el-input>
          <el-button
            type="primary"
            class="verify-btn"
            :loading="validateLoading"
            icon="el-icon-success"
            @click="handleVerify"
          >
            校验
          </el-button>
        </div>
      </el-form-item>

      <el-form-item label="企业名称" prop="operName">
        <el-input
          v-model="formData.operName"
          placeholder="校验回填，不可修改填写"
          disabled
        ></el-input>
      </el-form-item>

      <el-form-item label="社会信用代码" prop="unisCID">
        <el-input
          v-model="formData.unisCID"
          placeholder="校验回填，不可修改填写"
          disabled
        ></el-input>
      </el-form-item>

      <el-form-item label="负责人姓名" prop="etpsPerson">
        <el-input
          v-model="formData.etpsPerson"
          placeholder="请输入负责人姓名"
          maxlength="10"
          show-word-limit
        ></el-input>
      </el-form-item>

      <el-form-item label="监控环节" prop="monitorLink" class="is-required">  
        <el-cascader
          v-model="formData.monitorLink"
          :options="options"
          :show-all-levels="false"
          :props="{ emitPath: false }"
          placeholder="请选择监控环节"
          popper-class="monitor-cascader"
          style="width: 100% ; "
          ref="monitorLinkCascader"
        ></el-cascader>
      </el-form-item>
    </el-form>

    <comp-push-resource-section
      v-model="selectedPushResource"
      :list="pushResourceList"
      :loading="pushResourceLoading"
      :title="isUpdate ? '平台推送资源包（已绑定）' : '选择平台推送资源包'"
      :readonly="isUpdate"
      :bound-fallback-id="boundPushResourceId"
    />
    
    <div slot="footer" class="dialog-footer">
      <el-button type="primary" :loading="submitLoading" @click="handleSubmit">{{ submitButtonText }}</el-button>
    </div>
  </el-dialog>
</template>

<script>
import {
  getMonitorLinkList,
  getValidateBusinessLicense,
  postPushDeviceDataBatch,
  listAvailablePushResource,
  getPushDeviceDetail,
  getResourceById
} from '@/api/user/monitor';
import CompPushResourceSection from '../comp-push-resource-section/index.vue';

export default {
  name: 'PushMarket',
  components: { CompPushResourceSection },
  data() {
    return {
      openMode: 'push',  // push: 首次推送；update: 更改已推送数据
      echoing: false,
      dialogVisible: false,
      validateLoading: false,
      submitLoading: false,
      isVerified: false,
      devicePushMarket: {
        id: '',
        name: ''
      },
      userId: '',
      // 平台推送资源包
      pushResourceLoading: false,
      pushResourceList: [],
      selectedPushResource: null,
      boundPushResourceId: '',
      formData: {
        licenseNo: '',
        operName: '',
        unisCID: '',
        etpsPerson: '',
        monitorLink: ''
      },
      rules: {
        licenseNo: [
          { required: true, message: '请输入经营许可证号', trigger: 'blur' }
        ],
        etpsPerson: [
          { required: true, message: '请输入负责人姓名', trigger: 'blur' },
          { max: 10, message: '最多10个字符', trigger: 'blur' }
        ],
        monitorLink: [
          { required: true, message: '请选择监控环节', trigger: 'change' }
        ]
      },
      options: []
    };
  },
  computed: {
    isUpdate() {
      return this.openMode === 'update';
    },
    dialogTitle() {
      return '推送市监局';
    },
    submitButtonText() {
      return this.isUpdate ? '更改推送' : '立即推送';
    }
  },
  watch: {
    'formData.licenseNo': function() {
      if (this.echoing) {
        return;
      }
      // 许可证号变更时，重置校验状态和回填信息
      this.isVerified = false;
      this.formData.operName = '';
      this.formData.unisCID = '';
      this.formData.monitorLink = '';
      this.options = [];
    }
  },
  methods: {
    open(row, mode = 'push') {
      this.openMode = mode === 'detail' ? 'update' : mode;
      this.devicePushMarket = {
        id: row.id,
        name: row.name
      };
      this.userId = row.userId || "";
      this.dialogVisible = true;
    },
    // 首次推送拉资源列表；已推送则回显原数据，提交接口不变
    async handleOpen() {
      this.echoing = true;
      this.isVerified = false;
      this.formData = {
        licenseNo: '',
        operName: '',
        unisCID: '',
        etpsPerson: '',
        monitorLink: ''
      };
      this.options = [];
      this.pushResourceList = [];
      this.selectedPushResource = null;
      this.boundPushResourceId = '';
      await this.$nextTick();
      if (this.$refs.form) {
        this.$refs.form.clearValidate();
      }
      this.echoing = false;
      if (this.isUpdate) {
        await this.loadAndEchoPushDetail();
      } else {
        await this.fetchPushResourceList();
      }
    },
    handleClose(done) {
      this.openMode = 'push';
      this.echoing = false;
      this.isVerified = false;
      this.options = [];
      this.pushResourceList = [];
      this.selectedPushResource = null;
      this.boundPushResourceId = '';
      this.$nextTick(() => {
        if (this.$refs.form) {
          this.$refs.form.resetFields();
        }
      });
      if (typeof done === 'function') {
        done();
      } else {
        this.dialogVisible = false;
      }
    },
    async loadAndEchoPushDetail() {
      this.echoing = true;
      try {
        const res = await getPushDeviceDetail({ equipmentId: this.devicePushMarket.id });
        if (res.code !== 200 || !res.data) {
          this.$message.error(res.msg || '获取推送信息失败');
          await this.fetchPushResourceList();
          return;
        }
        const d = res.data;
        this.formData.licenseNo = d.licNo || '';
        this.formData.operName = d.enterpriseName || '';
        this.formData.unisCID = d.unisCid || '';
        this.formData.etpsPerson = d.enterprisePerson || '';
        this.isVerified = !!(this.formData.licenseNo && (this.formData.operName || this.formData.unisCID));
        await Promise.all([
          this.fetchPushResourceList(d.pushResourceId || ''),
          this.fillMonitorOptions({
            values: [d.monitorName, d.monitorLink],
            labels: [d.monitorId]
          })
        ]);
      } catch (e) {
        this.$message.error('获取推送信息失败');
      } finally {
        await this.$nextTick();
        this.echoing = false;
      }
    },
    /**
     * 在监控环节树中找回上次提交的值，优先匹配环节编码，再匹配环节名称
     */
    findMonitorValue(options, saved) {
      const values = (saved.values || [])
        .filter((item) => item !== '' && item != null)
        .map((item) => String(item));
      const labels = (saved.labels || [])
        .filter((item) => item !== '' && item != null)
        .map((item) => String(item));
      let labelMatch = '';
      const walk = (nodes) => {
        for (const node of nodes || []) {
          const nodeValue = node.value != null ? String(node.value) : '';
          const nodeLabel = node.label != null ? String(node.label) : '';
          const children = node.children || [];
          if (nodeValue && values.includes(nodeValue)) return node.value;
          if (!children.length && nodeLabel && labels.includes(nodeLabel)) {
            labelMatch = node.value;
          }
          if (children.length) {
            const found = walk(children);
            if (found !== '' && found != null) return found;
          }
        }
        return '';
      };
      return walk(options) || labelMatch;
    },
    async fillMonitorOptions(saved) {
      const licenseNo = (this.formData.licenseNo || '').replace(/\s/g, '');
      if (!licenseNo) return;
      try {
        const response = await getValidateBusinessLicense({ licNo: licenseNo });
        if (response && response.data) {
          if (!this.formData.operName) this.formData.operName = response.data.operName || '';
          if (!this.formData.unisCID) this.formData.unisCID = response.data.unisCID || '';
          this.isVerified = true;
          await this.getMonitorLinks(response.data);
        }
        await this.$nextTick();
        const value = this.findMonitorValue(this.options, saved);
        if (value !== '' && value != null) {
          this.formData.monitorLink = value;
        }
      } catch (error) {
        this.$message.error('回显监控环节失败，请重新校验经营许可证号');
      }
    },
    normalizeResourceListItems(list) {
      list.forEach((item) => {
        const parts = (item.usingStatus || '0/1').split('/');
        const used = parseInt(parts[0], 10) || 0;
        const total = parseInt(parts[1], 10) || 0;
        item.availableCount = total - used;
        item.totalCount = total;
      });
    },
    async fetchPushResourceList(preferredId) {
      this.pushResourceLoading = true;
      try {
        // 更改推送只回显已绑定资源包，不允许改选
        if (this.isUpdate) {
          this.boundPushResourceId = preferredId ? String(preferredId) : '';
          const list = [];
          const bound = preferredId ? await this.fetchBoundResource(preferredId, list) : null;
          this.pushResourceList = list;
          this.selectedPushResource = bound;
          return;
        }
        const params = {
          pageNum: 1,
          pageSize: 50,
          resourceType: '3', // 平台推送资源包
          userId: this.userId,
        };
        const res = await listAvailablePushResource(params);
        const list = res.data || [];
        list.forEach((item) => {
          const used = item.usedCount || 0;
          const total = item.totalCount || 0;
          item.availableCount = total - used;
        });
        this.normalizeResourceListItems(list);
        this.pushResourceList = list;
        this.selectedPushResource = list.length ? list[0] : null;
      } catch (error) {
        this.pushResourceList = [];
        this.selectedPushResource = null;
      } finally {
        this.pushResourceLoading = false;
      }
    },
    async fetchBoundResource(resourceId, list) {
      try {
        const res = await getResourceById({ resourceId });
        if (res.code !== 200 || !res.data) return null;
        this.normalizeResourceListItems([res.data]);
        list.unshift(res.data);
        return res.data;
      } catch (error) {
        return null;
      }
    },
    /**
     * 经营许可证号禁止输入空格（含首尾与中间），粘贴内容同样实时去除
     */
    onLicenseNoInput(value) {
      const sanitized = (value || '').replace(/\s/g, '');
      if (sanitized !== value) {
        this.formData.licenseNo = sanitized;
      }
    },
    /**
     * 校验经营许可证号 & 获取监控环节数据
     */
    async handleVerify() {
      // 提交前再次去除空格，防止粘贴场景遗漏
      this.formData.licenseNo = (this.formData.licenseNo || '').replace(/\s/g, '');
      if (!this.formData.licenseNo) {
        this.$message.warning('请输入经营许可证号');
        return;
      }

      // 调用校验接口
      try {
        this.validateLoading = true;
        const response = await getValidateBusinessLicense({ licNo: this.formData.licenseNo });
        // 校验成功，回填企业名称和社会信用代码
        this.formData.operName = response.data.operName;
        this.formData.unisCID = response.data.unisCID;
        this.isVerified = true;
        this.$message.success('校验成功');
        // 校验成功后获取监控环节列表，用于设备监控环节选择
        await this.getMonitorLinks(response.data);
      } catch (error) {
        this.$message.error('校验失败');
      } finally {
        this.validateLoading = false;
      }
    },
    /**
     * 获取监控环节列表
     * @param data 校验成功后返回的企业信息
     */
    async getMonitorLinks(data) {
      try {
        const response = await getMonitorLinkList(data);
        this.options = response.data;
      } catch(error) {
        this.$message.error('获取监控环节列表失败：' + error.message);
      }
    },
    /**
     * 提交推送请求
     */
    async handleSubmit() {
      // 提交前再次去除空格，防止粘贴场景遗漏
      this.formData.licenseNo = (this.formData.licenseNo || '').replace(/\s/g, '');
      const valid = await this.$refs.form.validate();
      if (!valid) {
        return false;
      }
      
      if (!this.isVerified) {
        this.$message.warning('请先校验经营许可证号');
        return;
      }

      if (!this.selectedPushResource || !this.selectedPushResource.id) {
        this.$message.warning('请选择平台推送资源包');
        return;
      }

      const checkedNodes = this.$refs.monitorLinkCascader.getCheckedNodes();
      if (!checkedNodes || !checkedNodes[0]) {
        this.$message.warning('请选择监控环节');
        return;
      }

      try {
        const confirmText = this.isUpdate
          ? '确定要更改该设备的市监局推送信息吗？'
          : '确定要将该设备推送至市监局平台吗？';
        await this.$confirm(confirmText);
      } catch {
        return;
      }

      try {
        this.submitLoading = true;
      
        const monitorId = checkedNodes[0].label;
        // 提交逻辑
        let params = {
          unisCID: this.formData.unisCID,
          licNo: this.formData.licenseNo,
          etpsPerson: this.formData.etpsPerson,
          etpsName: this.formData.operName,
          resourceId: this.selectedPushResource.id,
          data:[
            {
              id: this.devicePushMarket.id,
              deviceName: this.devicePushMarket.name,
              monitorName: this.formData.monitorLink,
              monitorId,
            }
          ]
        }
        console.log(params);
        const res = await postPushDeviceDataBatch(params);
        if(res.code === 200){
            this.$message({
              type: 'success',
              message: '监控设备推送至市监局平台的请求已提交，预计将在5分钟内自动完成同步，请耐心等待。',
              duration: 5000,
            });
            this.$emit('marketBind');
            this.handleClose();
        }else{
            this.$message.error(res.msg || '推送失败');
        }
      } catch (error) {
        this.$message.error('推送失败：' + error.message);  
      } finally {
        this.submitLoading = false;
      }
    }
  }
};
</script>

<style lang="scss" scoped>
::v-deep .push-market-form {
  .el-input,
  .el-input .el-input__inner,
  .el-select,
  .el-cascader {
    width: 100%;
  }
}

.input-with-button {
  display: flex;
  gap: 4px;
  align-items: center;

  ::v-deep .el-input {
    flex: 1;
    width: auto;
  }

  .verify-btn {
    background-color: #2d68f6;
    border-color: #409eff;
    color: white;
    flex-shrink: 0;
  }
}

.dialog-footer {
  text-align: right;
}
</style>
<style lang="scss">
.monitor-cascader {
  .el-cascader-panel {
    height: 300px;
  }
}
</style>