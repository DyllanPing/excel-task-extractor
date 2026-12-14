<template>
  <!-- 上美团弹窗 -->
  <u-popup
    :show="popupVisible"
    mode="bottom"
    height="1000rpx"
    border-radius="20"
    @click="handleCancel"
  >
    <view class="meituan-popup">
      <view class="popup-header">
        <text class="popup-title">{{ isMeituanBinded ? '美团解绑' : '美团绑定' }}</text>
        <u-icon
          name="close"
          @click="handleCancel"
          class="close-icon"
        ></u-icon>
      </view>

      <view class="popup-content">
        <u-form
          :model="meituanForm"
          :rules="meituanRules"
          ref="meituanForm"
          labelWidth="200"
          labelPosition="top"
          :labelStyle="{ marginBottom: '16rpx ', color: '#666', fontSize: '28rpx' }"
        >
          <u-form-item
            label="统一社会信用代码"
            prop="creditCode"
            required
            class="custom-form-item"
          >
            <u-input
              v-model="meituanForm.creditCode"
              :disabled="isMeituanBinded || isOverTime"
              disabledColor="#f5f7fa"
              placeholder="请输入统一社会信用代码"
              border="surround"
              customStyle="padding: 20rpx;"
            />
          </u-form-item>

          <u-form-item
            label="设备名称"
            prop="deviceDesc"
            required
            class="custom-form-item"
          >
            <u-input
              v-model="meituanForm.deviceDesc"
              :disabled="isMeituanBinded || isOverTime"
              maxlength="50"
              placeholder="请输入设备名称"
              type="textarea"
              :auto-height="true"
              border="surround"
              customStyle="padding: 20rpx;"
            />
          </u-form-item>

          <!-- 绑定美团时选择推送资源包（与市监局 push-market 同源接口） -->
          <u-form-item
            v-if="!isMeituanBinded"
            label="选择资源包"
            prop="currentSourceId"
            required
            class="custom-form-item"
            @click="handleSourceBagClick"
          >
            <u-input
              v-model="meituanForm.currentSourceName"
              placeholder="请选择资源包"
              disabled
              disabledColor="#ffffff"
              border="surround"
              customStyle="padding: 20rpx;"
              suffixIcon="arrow-right"
            />
          </u-form-item>
          <view v-else class="custom-form-item">
            <resource-package-card
              :key="deviceResource.id"
              :title="'推送资源包'"
              balance-label="可用余量"
              :balance-value="'-'"
              :id="deviceResource.id"
              :validate="deviceResource.validate"
              :selected="false"
              :orderSource="deviceResource.orderSource"
              :serialNumber="deviceResource.serialNumber"
              @click="() => {}"
            />
          </view>
        </u-form>
      </view>

      <view class="popup-footer">
        <view
          v-if="!isOverTime"
          class="confirm-btn"
          @click="showConfirm"
        >
          {{ isMeituanBinded ? '解除绑定' : '立即绑定' }}
        </view>
      </view>
    </view>
    <!-- 上美团确认弹窗 -->
    <u-modal
      :show="confirmVisible"
      :content="isMeituanBinded ? '确定要解绑美团吗？' : '确定要绑定美团吗？'"
      title="提示"
      showCancelButton
      @confirm="handleConfirm"
      @cancel="confirmVisible = false"
    ></u-modal>

    <!-- 资源包列表（底层逻辑同 comp-push-market：getAvailablePushResource type:3） -->
    <u-popup
      :show="showResourcePicker"
      mode="bottom"
      height="1000rpx"
      round="20"
      :z-index="10090"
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
              :id="item.id"
              :validate="item.validate"
              :balance-value="item.status"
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
import { getDeviceInfo, postSyncBind, postSyncUnbind, getAvailablePushResource, getResourceById } from '@/api/device/monitor';
import ResourcePackageCard from '@/pages/device/monitor/components/resource-package-card';
import { toast } from '@/plugins/message';

export default {
  name: 'CompUpMeituan',
  components: {
    ResourcePackageCard,
  },
  props: {
    // 控制弹窗显示
    visible: {
      type: Boolean,
      default: false,
    },
    // 设备视频ID
    videoId: {
      type: String,
      required: true,
    },
    // 绑定是否过期
    isOverTime: {
      type: Boolean,
      default: false,
    },
  },
  data() {
    return {
      // 内部状态
      popupVisible: false,
      confirmVisible: false,
      loading: false,
      isMeituanBinded: false,
      deviceInfo: {},
      deviceResourceId: '',
      deviceResource:{
        id:'',
        name:'',
        validate:'',
        status:'',
        usedCount:'',
        totalCount:'',
        orderSource:'',
        serialNumber:'',
      },

      sourceBags: [],
      currentSourceId: '',
      showResourcePicker: false,


      // 表单数据
      meituanForm: {
        creditCode: '',
        deviceDesc: '',
        currentSourceId: '',
        currentSourceName: '',
      },

      // 表单验证规则
      meituanRules: {
        creditCode: [
          { required: true, message: '请输入统一社会信用代码', trigger: 'blur' },
          // { pattern: /^[A-Z0-9]{18}$/, message: '18位大写字母或数字', trigger: 'blur' },
        ],
        deviceDesc: [
          { required: true, message: '请输入设备名称', trigger: 'blur' },
          { max: 50, message: '最多50字符', trigger: 'blur' },
        ],
        currentSourceId: [
          { required: true, message: '请选择资源包', trigger: 'change' },
        ],
      },
    };
  },
  watch: {
    // 监听父组件传递的visible变化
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

    // 监听内部popupVisible变化，同步给父组件
    popupVisible(newVal) {
      if (!newVal && this.visible) {
        this.$emit('update:visible', false);
      }
    },
  },
  methods: {
    /**
     * 打开弹窗
     */
    async openPopup() {
      if (this.loading) return;

      this.loading = true;

      try {
        const res = await getDeviceInfo({ videoId: this.videoId });

        // 保存设备信息
        this.deviceInfo = {
          deviceId: res.data.deviceId,
          channelId: res.data.channelId,
        };
        this.deviceResourceId = res.data.meituanResourceId || '';

        const isMeituanBinded = Boolean(res.data.isMeituan);
        this.isMeituanBinded = isMeituanBinded;

        // 根据绑定状态设置表单数据
        this.meituanForm.creditCode = res.data.creditCode || '';
        this.meituanForm.deviceDesc = res.data.deviceDesc || res.data.name || '';
        this.meituanForm.currentSourceId = '';
        this.meituanForm.currentSourceName = '';
        this.currentSourceId = '' ;

        await this.fetchSourceBags();

        if (!this.sourceBags.length && !isMeituanBinded) {
          toast('暂无可用推送资源包，不支持该功能。');
          this.$emit('update:visible', false);
          return;
        }

        // 绑定流程：默认选中设备当前资源包或首个有余量的包
        if (!isMeituanBinded) {
          const preferredId = this.deviceResourceId;
          let picked = null;
          if (preferredId) {
            picked = this.sourceBags.find((i) => String(i.id) === String(preferredId));
          }
          if (!picked) {
            picked = this.sourceBags.find((item) => item.usedCount < item.totalCount);
          }
          if (picked) {
            this.onSelectedSourceBag(picked);
          }
          if (!this.currentSourceId) {
            toast('暂无可用的推送资源包余量');
            this.$emit('update:visible', false);
            return;
          }
        } else {
          const match = this.deviceResourceId
            ? this.sourceBags.find((i) => String(i.id) === String(this.deviceResourceId))
            : null;
          if (match) {
            this.onSelectedSourceBag(match);
          }
        }

        this.$refs.meituanForm?.clearValidate();

        this.popupVisible = true;
      } catch (err) {
        toast('无法加载设备信息');
        this.$emit('update:visible', false);
      } finally {
        this.loading = false;
      }
    },

    /**
     * 取消操作
     */
    handleCancel() {
      this.showResourcePicker = false;
      this.popupVisible = false;
      this.$emit('update:visible', false);
      this.$emit('cancel');
    },

    /**
     * 与 comp-push-market 一致：可推送资源包列表
     */
    async fetchSourceBags() {
      try{
      if(this.isMeituanBinded){
        const res = await getResourceById({ resourceId: this.deviceResourceId });
        this.deviceResource = {
          id: res.data.id,
          name: res.data.name,
          validate: res.data.startDate + '-' + res.data.endDate,
          status: res.data.usingStatus ,
          usedCount: res.data.usedCount ,
          totalCount:res.data.totalCount ,
          orderSource: res.data.orderSource,
          serialNumber: res.data.serialNumber,
        };
      }else{
        const res = await getAvailablePushResource({ type: 3 });
        if (!res.data || res.data.length === 0) {
          this.sourceBags = [];
          return;
        }
        this.sourceBags = res.data.map((item) => {
          const displayName = '推送资源包';
          return {
            ...item,
            id: item.id,
            name: displayName,
            validate: item.startDate + '-' + item.endDate,
            status: item.usingStatus ,
            usedCount: item.usedCount ,
            totalCount:item.totalCount ,
            isSelected: false,
          };
        });
      }
      }catch(err){
          console.error('获取资源包失败', err);
      }
    },

    onSelectedSourceBag(selectItem) {
      console.log(" selectItem ", selectItem);
      
      this.currentSourceId = selectItem.id;
      this.meituanForm.currentSourceId = selectItem.id;
      this.meituanForm.currentSourceName = selectItem.name + selectItem.id || '';
      this.sourceBags.forEach((item) => {
        item.isSelected = selectItem.id === item.id;
      });
    },

    handleSourceBagClick() {
      if (!this.sourceBags.length) {
        toast('暂无可用资源包');
        return;
      }
      this.showResourcePicker = true;
    },

    onPickResourcePackage(item) {
      this.onSelectedSourceBag(item);
      this.showResourcePicker = false;
    },

    /**
     * 显示确认弹窗
     */
    showConfirm() {
      if (!this.isMeituanBinded) {
        // 绑定前需要验证表单
        this.$refs.meituanForm
          .validate()
          .then((valid) => {
            if (valid) {
              if (!this.currentSourceId) {
                toast('请选择资源包');
                return;
              }
              this.confirmVisible = true;
            }
          })
          .catch(() => {});
      } else {
        this.confirmVisible = true;
      }
    },

    /**
     * 确认操作
     */
    handleConfirm() {
      this.confirmVisible = false;
      if (this.isMeituanBinded) {
        this.unbindMeituan();
      } else {
        this.bindMeituan();
      }
    },

    /**
     * 绑定美团
     */
    async bindMeituan() {
      try {
        this.loading = true;
        const res = await postSyncBind({
          syncMode: 2,
          sociallyUniformNum: this.meituanForm.creditCode,
          deviceCode: this.deviceInfo.deviceId,
          channelNo: this.deviceInfo.channelId,
          deviceDesc: this.meituanForm.deviceDesc,
        }, this.currentSourceId );

        if (res.code == 200) {
          toast(res.data);
          this.isMeituanBinded = true;
          this.popupVisible = false;
          this.$emit('update:visible', false);
          this.$emit('bind-success', {
            creditCode: this.meituanForm.creditCode,
            deviceDesc: this.meituanForm.deviceDesc,
          });
        } else {
          toast('绑定失败：' + (res.message || '未知错误'));
        }
      } catch (err) {
        toast(err.message)
      } finally {
        this.loading = false;
      }
    },

    /**
     * 解绑美团
     */
    async unbindMeituan() {
      try {
        this.loading = true;
        const res = await postSyncUnbind({
          syncMode: 2,
          sociallyUniformNum: this.meituanForm.creditCode,
          deviceCode: this.deviceInfo.deviceId,
          channelNo: this.deviceInfo.channelId,
          deviceDesc: this.meituanForm.deviceDesc,
        }, this.deviceResourceId);

        if (res.code == 200) {
          toast(res.data);
          this.isMeituanBinded = false;
          this.popupVisible = false;
          this.$emit('update:visible', false);
          this.$emit('unbind-success');
        } else {
          toast('解绑失败：' + (res.message || '未知错误'));
        }
      } catch (err) {
        toast('解绑失败');
      } finally {
        this.loading = false;
      }
    },
  },
};
</script>

<style scoped lang="scss">
.meituan-popup {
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
    }
  }
}

.confirm-content {
  text-align: center;
  font-size: 28rpx;
  color: #333;
  padding: 20rpx 0;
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
