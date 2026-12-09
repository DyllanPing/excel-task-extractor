<template>
  <!-- 市监局弹窗 -->
  <u-popup
    :show="popupVisible"
    mode="bottom"
    height="1000rpx"
    border-radius="20"
    @click="handleCancel"
  >
    <view class="market-popup">
      <view class="popup-header">
        <text class="popup-title">{{ isDetail ? '推送详情' : '市监局绑定' }}</text>
        <u-icon
          name="close"
          @click="handleCancel"
          class="close-icon"
        ></u-icon>
      </view>

      <view class="popup-content">
        <u-form
          :model="form"
          :rules="formRules"
          ref="uForm"
          labelWidth="200"
          labelPosition="top"
          :labelStyle="{ marginBottom: '16rpx ', color: '#666', fontSize: '28rpx' }"
        >  
          <!-- 经营许可证号（推送/详情均可编辑） -->
          <u-form-item
            label="经营许可证号"
            prop="licenseNo"
            required
            class="custom-form-item"
          >
            <view class="input-with-btn">
              <u-input
                v-model="form.licenseNo"
                placeholder="请输入经营许可证号"
                border="surround"
                customStyle="padding: 20rpx; background: #fff;"
                :formatter="removeSpaces"
              ></u-input>
              <u-button
                size="small"
                text="校验"
                icon="checkmark-circle"
                customStyle="width: 140rpx; height: 80rpx; margin-left: 20rpx; background-color: #2D68F6; color: #fff; border-radius: 8rpx;"
                iconColor="#fff"
                @click="handleVerify"
                :loading="verifying"
              ></u-button>
            </view>
          </u-form-item>

          <!-- 企业名称 -->
          <u-form-item
            label="企业名称"
            prop="operName"
            class="custom-form-item"
          >
            <u-input
              v-model="form.operName"
              placeholder="回填，不可修改填写"
              :disabled="true"
              disabledColor="#f5f7fa"
              border="surround"
              customStyle="padding: 20rpx;"
            ></u-input>
          </u-form-item>

          <!-- 社会信用代码 -->
          <u-form-item
            label="社会信用代码"
            prop="unisCID"
            class="custom-form-item"
          >
            <u-input
              v-model="form.unisCID"
              placeholder="回填，不可修改填写"
              :disabled="true"
              disabledColor="#f5f7fa"
              border="surround"
              customStyle="padding: 20rpx;"
            ></u-input>
          </u-form-item>

          <!-- 负责人姓名（推送/详情均可编辑） -->
          <u-form-item
            label="负责人姓名"
            prop="etpsPerson"
            required
            class="custom-form-item"
          >
            <u-input
              v-model="form.etpsPerson"
              placeholder="请输入负责人姓名"
              border="surround"
              customStyle="padding: 20rpx;"
              maxlength="10"
            ></u-input>
          </u-form-item>

          <!-- 监控环节（推送/详情均可选择） -->
          <u-form-item
            label="监控环节"
            prop="monitorLink"
            required
            class="custom-form-item"
            @click="handleMonitorLinkClick"
          >
            <u-input
              v-model="form.monitorLink"
              placeholder="请选择监控环节"
              disabled
              disabledColor="#ffffff"
              border="surround"
              customStyle="padding: 20rpx;"
              suffixIcon="arrow-right"
            ></u-input>
          </u-form-item>

          <!-- 选择平台推送资源包 / 已绑定展示 -->
          <u-form-item
            v-if="!isDetail"
            label="选择平台推送资源包"
            prop="currentSourceId"
            required
            class="custom-form-item"
            @click="handleSourceBagClick"
          >
            <u-input
              v-model="form.currentSourceName"
              placeholder="请选择资源包"
              disabled
              disabledColor="#ffffff"
              border="surround"
              customStyle="padding: 20rpx;"
              suffixIcon="arrow-right"
            ></u-input>
          </u-form-item>
          <u-form-item
            v-else
            label="平台推送资源包（已绑定）"
            class="custom-form-item"
          >
            <view v-if="detailResource" class="detail-resource-wrap">
              <resource-package-card
                :key="detailResource.id"
                :title="detailResource.name"
                balance-label="可用余量"
                :balance-value="detailResource.status"
                :id="detailResource.id"
                :validate="detailResource.validate"
                :selected="false"
                :orderSource="detailResource.orderSource"
                :serialNumber="detailResource.serialNumber"
                @click="() => {}"
              />
            </view>
          </u-form-item>
        </u-form>
      </view>

      <view class="popup-footer">
        <view
          class="confirm-btn"
          :class="{ 'is-disabled': loading }"
          @click="showConfirm"
        >
          {{ loading ? '提交中...' : (isDetail ? '重新推送' : '立即推送') }}
        </view>
      </view>
    </view>

    <u-modal
      :show="confirmVisible"
      :content="isDetail ? '确定要重新推送至市监局吗？' : '确定要绑定市监局吗？'"
      title="提示"
      showCancelButton
      @confirm="handleConfirm"
      @cancel="confirmVisible = false"
    ></u-modal>

    <!-- 监控环节选择器 -->
    <u-picker
      :show="showMonitorLinkPicker"
      :columns="monitorLinkColumns"
      ref="uPicker"
      keyName="label"
      @change="onMonitorLinkChange"
      @confirm="onMonitorLinkConfirm"
      @cancel="showMonitorLinkPicker = false"
    ></u-picker>

    <!-- 资源包选择（表单内点击后弹出；提高层级以叠在市监局弹窗之上） -->
    <u-popup
      :show="showResourcePicker"
      mode="bottom"
      height="1000rpx"
      round="20"
      :closeOnClickOverlay="true"
      @close="showResourcePicker = false"
    >
      <view class="resource-picker-sheet" @click.stop>
        <view class="resource-picker-header">
          <text class="resource-picker-title">选择资源包</text>
          <u-icon
            name="close"
            class="resource-picker-close"
            @click="showResourcePicker = false"
          ></u-icon>
        </view>
        <scroll-view scroll-y class="resource-picker-scroll">
          <view class="resource-picker-body">
            <resource-package-card
              v-for="item in sourceBags"
              :key="item.id"
              :title="item.name"
              balance-label="可用余量"
              :balance-value="item.status"
              :id="item.id"
              :validate="item.validate"
              :orderSource="item.orderSource"
              :serialNumber="item.serialNumber"
              :selected="String(currentSourceId) === String(item.id)"
              @click="onPickResourcePackage(item)"
            />
            <view v-if="sourceBags.length === 0" class="resource-picker-empty">
              暂无可用资源包
            </view>
          </view>
        </scroll-view>
      </view>
    </u-popup>
  </u-popup>
</template>

<script>
import { getMonitorLinkList, getValidateBusinessLicense, postPushDeviceDataBatch, getAvailablePushResource, getPushDeviceDetail, getResourceById } from '@/api/device/monitor';
import ResourcePackageCard from '@/pages/device/monitor/components/resource-package-card';
import { toast } from '@/plugins/message';

export default {
  name: 'CompPushMarket',
  components: {
    ResourcePackageCard
  },
  props: {
    // 控制弹窗显示
    visible: {
      type: Boolean,
      default: false,
    },
    
    devicePushMarket: {
      type: Object,
      default: () => ({
        id: '',
        name: ''
      })
    },
    openMode: {
      type: String,
      default: 'push', //  push: 推送市监局；detail: 推送详情（可编辑后重新推送）
    }
  },
  data() {
    return {
      popupVisible: false,
      confirmVisible: false,
      loading: false,
      verifying: false,
      /** 校验通过后才允许推送/重新推送 */
      isVerified: false,
      /** 已绑定的平台推送资源包 id，详情态用于重新推送 */
      detailResourceId: '',
      /** 详情页资源卡片数据（只读回显） */
      detailResource: null,
      /** 详情回显的监控环节，未重新选择时提交用 */
      detailMonitorName: '',
      detailMonitorId: '',
      /** 忽略许可证号回填触发的 watch */
      ignoreLicenseWatch: false,
      /** 校验接口返回的业态字段，供 monitoring-tree 使用 */
      licenseVerifyData: null,

      showMonitorLinkPicker: false,
      showResourcePicker: false,
      
      deviceInfo: {},
      
      form: {
        licenseNo: '',
        operName: '',
        unisCID: '',
        etpsPerson: '',
        monitorLink: '',
        currentSourceId:'',
        currentSourceName:'',

      },
      
      // 监控环节选项
      monitorLinkColumns: [],
      monitorLinkTree: [],
      selectedMonitorNode: null,

      // 资源包相关
      sourceBags: [],
      currentSourceId: '',
      
      rules: {
        licenseNo: [
          { required: true, message: '请输入经营许可证号', trigger: 'blur' }
        ],
        monitorLink: [
          { required: true, message: '请选择监控环节', trigger: 'change' }
        ],
        etpsPerson: [
          { required: true, message: '请输入负责人姓名', trigger: 'blur' },
          { max: 10, message: '负责人姓名不能超过10个字符', trigger: 'blur' }
        ],
        currentSourceId: [
        { required: true, message: '请选择资源包', trigger: 'blur' }
        ],
      },
    };
  },
  computed: {
    isDetail() {
      return this.openMode === 'detail';
    },
    formRules() {
      if (!this.isDetail) return this.rules;
      return {
        licenseNo: this.rules.licenseNo,
        monitorLink: this.rules.monitorLink,
        etpsPerson: this.rules.etpsPerson,
      };
    },
  },
  watch: {
    visible: {
      handler(newVal) {
        if (newVal) {
          this.openPopup();
        } else {
          this.popupVisible = false;
        }
      },
      immediate: true,
    },
    popupVisible(newVal) {
      if (!newVal && this.visible) {
        this.$emit('update:visible', false);
      }
    },
    'form.licenseNo'() {
      if (this.ignoreLicenseWatch) return;
      this.isVerified = false;
      this.licenseVerifyData = null;
      this.form.operName = '';
      this.form.unisCID = '';
      this.form.monitorLink = '';
      this.selectedMonitorNode = null;
      this.detailMonitorName = '';
      this.detailMonitorId = '';
      this.monitorLinkTree = [];
      this.monitorLinkColumns = [];
    },
  },
  methods: {
    /** 经营许可证号禁止空格 */
    removeSpaces(value) {
      return String(value || '').replace(/\s+/g, '');
    },

    /**
     * 打开弹窗：push 拉可推送资源；detail 回显并可编辑后重新推送
     */
    async openPopup() {
      this.resetForm();
      this.monitorLinkColumns = [];
      this.popupVisible = true;
      if (this.isDetail) {
        await this.loadPushDeviceDetail();
      } else {
        this.getSourceBags();
      }
    },

    async loadPushDeviceDetail() {
      this.loading = true;
      this.detailResource = null;
      try {
        const res = await getPushDeviceDetail({ equipmentId: this.devicePushMarket.id });
        if (res.code !== 200 || !res.data) {
          toast(res.msg || '获取推送详情失败');
          this.popupVisible = false;
          this.$emit('update:visible', false);
          return;
        }
        const d = res.data;
        this.ignoreLicenseWatch = true;
        this.form.licenseNo = this.removeSpaces(d.licNo || '');
        this.form.operName = d.enterpriseName || '';
        this.form.unisCID = d.unisCid || d.unisCID || '';
        this.form.etpsPerson = d.enterprisePerson || '';
        // 与 Web 约定一致：monitorName=环节编码(如50)，monitorId=中文名(如售卖区域)
        this.detailMonitorName = d.monitorName != null ? String(d.monitorName) : '';
        this.detailMonitorId = d.monitorId != null ? String(d.monitorId) : '';
        // 展示优先中文名，避免把编码 50 直接回显到输入框
        this.form.monitorLink = this.detailMonitorId || this.detailMonitorName;
        this.detailResourceId = d.pushResourceId || '';
        // 详情已有推送数据，视为已校验，可直接改负责人/监控环节后重推；改许可证需重新校验
        this.isVerified = Boolean(this.form.licenseNo && this.form.operName && this.form.unisCID);
        this.$nextTick(() => {
          this.ignoreLicenseWatch = false;
        });

        if (!this.detailResourceId) {
          toast('未找到绑定的资源包信息');
          this.popupVisible = false;
          this.$emit('update:visible', false);
          return;
        }
        const res2 = await getResourceById({ resourceId: this.detailResourceId });
        if (res2.code !== 200 || !res2.data) {
          toast(res2.msg || '获取资源包信息失败');
          this.popupVisible = false;
          this.$emit('update:visible', false);
          return;
        }
        const r = res2.data;

        this.detailResource = {
          id: r.id,
          name: r.name || '推送资源包',
          validate: (r.startDate || '') + '-' + (r.endDate || ''),
          status: r.usingStatus,
          orderSource: r.orderSource,
          serialNumber: r.serialNumber,
        };

        // 详情态需用许可证再校验，拿到 entCategoryAllLevel/entClassify 后再拉监控环节
        if (this.form.licenseNo) {
          await this.prefetchMonitorLinksByLicense(this.form.licenseNo);
        }
      } catch (e) {
        toast('获取推送详情失败');
        this.detailResource = null;
      } finally {
        this.loading = false;
        this.$nextTick(() => {
          this.$refs.uForm?.clearValidate();
        });
      }
    },

    /**
     * 获取资源包列表
     */
    getSourceBags() {
      // 假设 type: 3 是平台推送资源包，参考 mine/resource/index.vue
      getAvailablePushResource({ type: 3 }).then((res) => {
        if (!res.data || res.data.length === 0) {
          this.sourceBags = [];
          return;
        }
        this.sourceBags = res.data.map((item) => {
          return {
            ...item,
            id: item.id,
            name: '推送资源包',
            validate: item.startDate + '-' + item.endDate,
            status: item.usingStatus,
            usedCount: item.usedCount,
            totalCount:item.totalCount,
            isSelected: false
          };
        });

        console.log('this.sourceBags', this.sourceBags);
        
        
        // 默认选中第一个可用资源包
        const available = this.sourceBags.find(item => {
           const { usedCount, totalCount } = item;
           return usedCount < totalCount;
        });
        if (available) {
           this.onSelectedSourceBag(available);
        }
      }).catch(err => {
        console.error("获取资源包失败", err);
        // toast("获取资源包失败");
      });
    },

    /**
     * 选中资源包
     */
    onSelectedSourceBag(selectItem) {
      this.currentSourceId = selectItem.id;
      this.form.currentSourceId = selectItem.id;
      this.form.currentSourceName = selectItem.name + selectItem.id || '';
      this.sourceBags.forEach((item) => {
        item.isSelected = selectItem.id === item.id;
      });
    },

    handleSourceBagClick() {
      if (this.isDetail) return;
      if (!this.sourceBags.length) {
        toast('暂无可用资源包');
        return;
      }
      this.showResourcePicker = true;
    },

    /**
     * 在弹窗中点选资源包卡片
     */
    onPickResourcePackage(item) {
      this.onSelectedSourceBag(item);
      this.showResourcePicker = false;
    },

    /**
     * 从校验结果中解析 monitoring-tree 必填参数
     */
    pickMonitorTreeParams(data = {}) {
      const entCategoryAllLevel =
        data.entCategoryAllLevel || data.entCategoryAlllevel || '';
      const entClassify = data.entClassify || '';
      return { entCategoryAllLevel, entClassify };
    },

    /**
     * 详情态：按许可证号重新校验并预拉监控环节（与 Web fillMonitorOptions 一致）
     */
    async prefetchMonitorLinksByLicense(licNo) {
      const licenseNo = this.removeSpaces(licNo);
      if (!licenseNo) return;
      try {
        const res = await getValidateBusinessLicense({ licNo: licenseNo });
        if (!res?.data) return;
        this.licenseVerifyData = res.data;
        if (!this.form.operName) this.form.operName = res.data.operName || '';
        if (!this.form.unisCID) this.form.unisCID = res.data.unisCID || '';
        this.isVerified = true;
        await this.getMonitorLinks(res.data);
        this.resolveMonitorDisplayFromTree();
      } catch (e) {
        // 详情回显失败不打断主流程，用户可手动点校验
        console.error('预拉监控环节失败', e);
      }
    },

    /**
     * 在监控环节树中按编码/中文名找回节点，回显中文并缓存选中项
     * 树节点约定：label=中文名，value=环节编码
     */
    resolveMonitorDisplayFromTree() {
      const code = this.detailMonitorName;
      const name = this.detailMonitorId;
      if (!this.monitorLinkTree.length) {
        this.form.monitorLink = name || code || this.form.monitorLink;
        return;
      }
      let matched = null;
      const walk = (nodes) => {
        for (const node of nodes || []) {
          const children = node.children || [];
          if (!children.length) {
            const nodeValue = node.value != null ? String(node.value) : '';
            const nodeLabel = node.label != null ? String(node.label) : '';
            if (code && nodeValue === code) {
              matched = node;
              return true;
            }
            if (name && nodeLabel === name) {
              matched = node;
              return true;
            }
          } else if (walk(children)) {
            return true;
          }
        }
        return false;
      };
      walk(this.monitorLinkTree);
      if (matched) {
        this.selectedMonitorNode = matched;
        this.form.monitorLink = matched.label || name || code;
        this.detailMonitorName = matched.value != null ? String(matched.value) : this.detailMonitorName;
        this.detailMonitorId = matched.label != null ? String(matched.label) : this.detailMonitorId;
      } else {
        this.form.monitorLink = name || code || this.form.monitorLink;
      }
    },

    /**
     * 校验经营许可证（推送/详情均可）
     */
    async handleVerify() {
      this.form.licenseNo = this.removeSpaces(this.form.licenseNo);
      if (!this.form.licenseNo) {
        return toast('请输入经营许可证号');
      }
      
      this.verifying = true;
      try {
        const res = await getValidateBusinessLicense({ licNo: this.form.licenseNo });
        this.form.operName = res.data.operName;
        this.form.unisCID = res.data.unisCID;
        this.licenseVerifyData = res.data;
        this.isVerified = true;
        this.form.monitorLink = '';
        this.selectedMonitorNode = null;
        this.detailMonitorName = '';
        this.detailMonitorId = '';
        toast('校验成功');
        await this.getMonitorLinks(res.data);
      } catch (err) {
        this.isVerified = false;
        this.licenseVerifyData = null;
        toast('校验服务异常：' + (err.message || err?.message || ''));
      } finally {
        this.verifying = false;
      }
    },

    /**
     * 获取监控环节列表（仅传 entCategoryAllLevel + entClassify）
     */
    async getMonitorLinks(data) {
      const source = data || this.licenseVerifyData || {};
      const { entCategoryAllLevel, entClassify } = this.pickMonitorTreeParams(source);
      if (!entCategoryAllLevel || !entClassify) {
        toast('缺少主体业态信息，请重新校验经营许可证号');
        this.monitorLinkTree = [];
        this.monitorLinkColumns = [[], []];
        return;
      }
      try {
        const response = await getMonitorLinkList({
          entCategoryAllLevel,
          entClassify,
        });
        this.monitorLinkTree = response.data || [];
        
        if (this.monitorLinkTree.length > 0) {
          const firstChildren = this.monitorLinkTree[0].children || [];
          this.monitorLinkColumns = [this.monitorLinkTree, firstChildren];
        } else {
          this.monitorLinkColumns = [[], []];
        }
      } catch (error) {
        toast('获取监控环节列表失败：' + (error.message || ''));
      }
    },
    
    /**
     * 处理监控环节点击事件（推送/详情均可）
     */
    handleMonitorLinkClick() {
      if (!this.isVerified) {
        toast('请先校验经营许可证号');
        return;
      }
      if (!this.monitorLinkTree.length) {
        toast('请先获取监控环节列表');
        return;
      }
      this.showMonitorLinkPicker = true;
    },
    
    /**
     * 监控环节列变化
     */
    onMonitorLinkChange(e) {
      const { columnIndex, index } = e;
      if (columnIndex === 0) {
        // 第一列变化，更新第二列
        const children = this.monitorLinkTree[index]?.children || [];
        // 使用$set确保视图更新（虽然uView可能内部处理了，但安全起见）
        // 注意：uPicker的columns属性如果是直接修改数组元素可能不触发响应式，最好替换整个数组或者使用$set
        // 这里直接修改 monitorLinkColumns[1]
        // this.$set(this.monitorLinkColumns, 1, children);
        this.$refs.uPicker.setColumn(1, children);
      }
    },

    /**
     * 确认选择监控环节
     * 树节点：label=中文名（展示），value=环节编码（提交 monitorName）
     */
    onMonitorLinkConfirm(e) {
      // e.value 是选中项的对象数组 (因为使用了 keyName="label")
      const selectedChild = e.value[1] || e.value[0];
      if (!selectedChild) {
        this.showMonitorLinkPicker = false;
        return;
      }
      this.form.monitorLink = selectedChild.label || '';
      this.selectedMonitorNode = selectedChild;
      this.detailMonitorName = selectedChild.value != null ? String(selectedChild.value) : '';
      this.detailMonitorId = selectedChild.label != null ? String(selectedChild.label) : '';
      this.showMonitorLinkPicker = false;
    },

    showConfirm() {
      if (this.loading) return;
      this.form.licenseNo = this.removeSpaces(this.form.licenseNo);
      if (!this.isVerified) {
        return toast('请先校验经营许可证号');
      }
      if (this.isDetail) {
        if (!this.detailResourceId) {
          return toast('未找到资源包，无法重新推送');
        }
      } else if (!this.currentSourceId) {
        return toast('请选择平台推送资源包');
      }
      if (!this.form.monitorLink && !this.selectedMonitorNode) {
        return toast('请选择监控环节');
      }
      this.$refs.uForm
        .validate()
        .then(() => {
          this.confirmVisible = true;
        })
        .catch(() => {});
    },

    handleConfirm() {
      this.confirmVisible = false;
      this.handleSubmit();
    },

    /**
     * 提交推送 / 重新推送
     * 详情态资源包只读，使用 detailResourceId；可改许可证号、负责人、监控环节
     */
    async handleSubmit() {
      if (this.loading) return;
      this.form.licenseNo = this.removeSpaces(this.form.licenseNo);
      if (!this.isVerified) {
        return toast('请先校验经营许可证号');
      }
      const resourceId = this.isDetail ? this.detailResourceId : this.currentSourceId;
      if (!resourceId) {
        return toast(this.isDetail ? '未找到资源包，无法重新推送' : '请选择平台推送资源包');
      }
      try {
        await this.$refs.uForm.validate();
      } catch (e) {
        return;
      }
      const node = this.selectedMonitorNode;
      // 与 Web 一致：monitorName=环节编码(value)，monitorId=中文名(label)
      const monitorName = node
        ? String(node.value != null ? node.value : '')
        : (this.detailMonitorName || '');
      const monitorId = node
        ? String(node.label != null ? node.label : '')
        : (this.detailMonitorId || this.form.monitorLink || '');

      if (!monitorName && !monitorId) {
        return toast('请选择监控环节');
      }

      try {
        this.loading = true;
        const params = {
          unisCID: this.form.unisCID,
          licNo: this.form.licenseNo,
          etpsPerson: this.form.etpsPerson,
          etpsName: this.form.operName,
          resourceId,
          data: [
            {
              id: this.devicePushMarket.id,
              deviceName: this.devicePushMarket.name,
              monitorName,
              monitorId,
            },
          ],
        };
        const res = await postPushDeviceDataBatch(params);
        if (res.code === 200) {
          toast('监控设备推送至市监局平台的请求已提交，预计将在5分钟内自动完成同步，请耐心等待。');
          this.$emit('bind-success');
          this.handleCancel();
        } else {
          toast(res.msg || '推送失败');
        }
      } catch (error) {
        toast('推送失败：' + (error.message || ''));
      } finally {
        this.loading = false;
      }
    },

    /**
     * 取消/关闭
     */
    handleCancel() {
      this.resetForm();
      this.popupVisible = false;
      this.$emit('update:visible', false);
      this.$emit('cancel');
    },

    resetForm() {
      this.ignoreLicenseWatch = true;
      this.isVerified = false;
      this.licenseVerifyData = null;
      this.detailResourceId = '';
      this.detailResource = null;
      this.detailMonitorName = '';
      this.detailMonitorId = '';
      this.form = {
        licenseNo: '',
        operName: '',
        unisCID: '',
        etpsPerson: '',
        monitorLink: '',
        currentSourceId: '',
        currentSourceName: '',
      };
      this.currentSourceId = '';
      this.sourceBags = [];
      this.showResourcePicker = false;
      this.showMonitorLinkPicker = false;
      this.selectedMonitorNode = null;
      this.monitorLinkTree = [];
      this.monitorLinkColumns = [];
      this.$nextTick(() => {
        this.ignoreLicenseWatch = false;
        this.$refs.uForm?.resetFields();
      });
    }
  },
};
</script>

<style scoped lang="scss">
.market-popup {
  position: relative;
  overflow-y: auto;
  height: 1000rpx;
  display: flex;
  flex-direction: column;

  .popup-header {
    display: flex;
    justify-content: center;
    align-items: center;
    padding: 30rpx 40rpx;
    position: relative;
    border-bottom: 1rpx solid #eee;
    
    .popup-title {
      font-size: 34rpx;
      font-weight: 600;
      color: #333;
    }

    .close-icon {
      position: absolute;
      top: 50%;
      right: 40rpx;
      transform: translateY(-50%);
      font-size: 32rpx;
      color: #999;
    }
  }

    .popup-content {
    flex: 1;
    padding: 30rpx 40rpx;
    overflow-y: auto;

    .custom-form-item {
      margin-bottom: 20rpx;
    }
    
    .input-with-btn {
      display: flex;
      align-items: center;
      width: 100%;
    }
  }

  .popup-footer {
    padding: 20rpx 48rpx;
    padding-bottom: calc(20rpx + constant(safe-area-inset-bottom));
    padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
    background: #fff;
    box-shadow: 0 -2rpx 10rpx rgba(0, 0, 0, 0.05);

    .confirm-btn {
      height: 88rpx;
      line-height: 88rpx;
      text-align: center;
      background: #436fff;
      border-radius: 12rpx;
      color: #fff;
      font-size: 30rpx;
      font-weight: 500;
      
      &:active {
        opacity: 0.9;
      }

      &.is-disabled {
        pointer-events: none;
        opacity: 0.65;
      }
    }
  }
}

.detail-resource-wrap {
  width: 100%;
}

.resource-picker-sheet {
  height: 1000rpx;
  padding-bottom: constant(safe-area-inset-bottom);
  padding-bottom: env(safe-area-inset-bottom);
  background: #fff;
}

.resource-picker-header {
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  padding: 28rpx 40rpx;
  border-bottom: 1rpx solid #eee;
}

.resource-picker-title {
  font-size: 32rpx;
  font-weight: 600;
  color: #333;
}

.resource-picker-close {
  position: absolute;
  right: 40rpx;
  top: 50%;
  transform: translateY(-50%);
  font-size: 36rpx;
  color: #999;
}

.resource-picker-scroll {
  max-height: 65vh;
}

.resource-picker-body {
  padding: 32rpx 40rpx 48rpx;
}

.resource-picker-empty {
  padding: 80rpx 0;
  text-align: center;
  color: #999;
  font-size: 28rpx;
}
</style>