/**
 * 设备列表：分组、绑定设备、快照、展示模式
 */
import { getSnap } from '@/api/device/monitor';
import { getAllGroupList, getBindingDevice } from '@/api/mine/group';
import { refreshDeviceStatus } from '@/api/device';
import { toast } from '@/plugins/message';

export default {
  data() {
    return {
      videoList: [],
      groupList: [],
      currentGroupInfo: {},
      videoListIsLoading: false,
    };
  },
  methods: {
    getGroupList() {
      getAllGroupList().then((res) => {
        this.groupList = res.data;
        this.currentGroupInfo =
          this.groupList.find((item) => item.deviceCount) || this.groupList[0];
        this.getBindingDevice();
      });
    },
    getBindingDevice() {
      this.videoListIsLoading = true;
      getBindingDevice({ groupId: this.currentGroupInfo.id })
        .then((res) => {
          const showModel = uni.getStorageSync('showModel');
          let expand = true;
          if (showModel && showModel == 'multiple') {
            expand = false;
          }
          res.data.forEach((item, index) => {
            item.expand = expand;
            if (!item.snapshot && item.online == 1) {
              this.getSnapshot(item.ecId, index);
            }
          });
          this.videoList = res.data;
          this.videoListIsLoading = false;
        })
        .finally(() => {
          uni.stopPullDownRefresh();
        });
    },
    getSnapshot(id, index) {
      getSnap({ id }).then((res) => {
        if (res.data != '快照失败') {
          this.videoList[index].snapshot = 'data:image/jpg;base64,' + res.data;
        }
      });
    },
    onChangeModel(model) {
      this.videoList.forEach((item) => {
        item.expand = model == 'single';
      });
      uni.setStorage({
        key: 'showModel',
        data: model,
        success: () => {},
        fail: (err) => {
          console.error('保存失败', err);
        },
      });
    },
    toggleExpand(index) {
      this.videoList[index].expand = !this.videoList[index].expand;
    },
    async onRefreshDeviceStatus(item, index) {
      try {
        const res = await refreshDeviceStatus(item.ecId);
        if (res.data) {
          this.$set(
            this.videoList[index],
            'online',
            !isNaN(parseFloat(res.data.online)) && isFinite(res.data.online)
              ? Number(res.data.online)
              : 0
          );
          toast('状态已更新');
        }
      } catch (err) {
        console.error('刷新设备状态失败:', err);
        toast('刷新失败，请稍后重试');
      }
    },
    onChangeGroup(group) {
      this.currentGroupInfo = { ...group };
      this.getBindingDevice();
    },
    updateDeviceShareStatus({ equipmentId, status }) {
      const index = this.videoList.findIndex(
        (item) => String(item.ecId) === String(equipmentId)
      );
      if (index >= 0) {
        this.$set(this.videoList[index], 'shareStatus', status);
      }
    },
  },
};
