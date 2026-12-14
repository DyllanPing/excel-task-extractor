<template>
  <!--分组管理-->
  <view class="group">
    <!--头部标题-->
    <vba-navbar text="分组管理" />
    <!--分组列表-->
    <u-list
      class="group-list"
      @scrolltolower="onScrollToLower"
    >
      <u-list-item
        v-for="(item, index) in groupList"
        :key="index"
      >
        <view
          class="group-list-item"
          :style="{ marginBottom: `${index === groupList.length - 1 ? 0 : 20}rpx` }"
          @click="onToSetting(item)"
        >
          <!--分组名称-->
          <view class="name">
            <text class="name-value">{{ item.groupName }}</text>
            <view
              class="name-source"
              v-if="item.createdByOther"
            >
              来自其他用户
            </view>
          </view>
          <!--分组信息-->
          <view class="info">{{ item.deviceCount }}个设备 | {{ item.userCount }}个成员</view>
          <!--箭头-->
          <image
            src="/static/images/mine/icon_arrow_right.png"
            class="right"
            v-if="!item.createdByOther"
          />
        </view>
      </u-list-item>
    </u-list>
    <!--新增分组-->
    <view class="group-operate">
      <vba-button
        text="新增分组"
        @click="onShowModal"
      />
    </view>
    <!--新增分组对话框-->
    <vba-modal
      title="新增分组名称"
      :show-modal="showModal"
      @cancel="onCancel"
      @confirm="onConfirm"
    >
      <u-input
        placeholder="设置分组名称"
        v-model="groupName"
        clearable
        :maxlength="20"
      />
    </vba-modal>
  </view>
</template>

<script>
import { getGroupList, addGroup } from "@/api/mine/group";
import { toast } from "@/plugins/message";
import { regEx } from "@/utils/constant";

export default {
  name: "Group",
  data() {
    return {
      // 分组列表
      groupList: [],
      // 是否显示新增分组对话框
      showModal: false,
      // 查询表单
      searchForm: {
        pageNum: 1,
        pageSize: 10,
      },
      // 分组名称
      groupName: "",
      // 数据总数
      total: 0,
    };
  },
  onShow() {
    this.getRetrieveGroupList();
  },
  methods: {
    /**
     * 重新获取分组列表
     */
    getRetrieveGroupList() {
      this.groupList = [];
      this.searchForm.pageNum = 1;
      this.getGroupList();
    },
    /**
     * 显示新增分组对话框
     */
    onShowModal() {
      this.showModal = true;
    },
    /**
     * 跳转至分组设置页面
     * @param group 分组信息
     */
    onToSetting(group) {
      !group.createdByOther &&
        this.$tab.navigateTo(`/pages/mine/group/setting/index?groupId=${group.id}&isDefault=${group.isDefault}`);
    },
    /**
     * 获取分组列表
     */
    getGroupList() {
      getGroupList(this.searchForm).then((res) => {
        this.groupList.push(...res.data.records);
        this.total = res.data.total;
      });
    },
    /**
     * 取消
     */
    onCancel() {
      this.groupName = "";
      this.showModal = false;
    },
    /**
     * 确认
     */
    onConfirm() {
      // 判断是否为空
      if (!this.groupName) {
        toast("请输入分组名称");
        return;
      }
      // 判断格式是否正确
      if (!regEx.groupName.test(this.groupName)) {
        toast("分组名称格式错误");
        return;
      }
      addGroup({ groupName: this.groupName }).then((res) => {
        toast(res.data);
        this.onCancel();
        this.getRetrieveGroupList();
      });
    },
    /**
     * 滑动到底部
     */
    onScrollToLower() {
      if (this.total > this.groupList.length) {
        this.searchForm.pageNum++;
        this.getGroupList();
      }
    },
  },
};
</script>

<style scoped lang="scss">
.group {
  width: 100%;
  height: 100%;
  position: relative;
  &-list {
    width: 100%;
    height: calc(100% - 224rpx - var(--status-bar-height)) !important;
    padding: 32rpx 40rpx;
    box-sizing: border-box;
    &-item {
      width: 100%;
      min-height: 164rpx;
      background: #ffffff;
      border: 2rpx solid #ffffff;
      border-radius: 16rpx;
      padding: 32rpx 34rpx 38rpx;
      box-sizing: border-box;
      position: relative;
      flex-shrink: 0;
      margin-bottom: 20rpx;
      .name {
        min-height: 44rpx;
        margin-bottom: 18rpx;
        display: flex;
        align-items: center;
        &-value {
          font-size: 32rpx;
          color: #222222;
          font-weight: 600;
          max-width: calc(100% - 222rpx);
        }
        &-source {
          width: 168rpx;
          height: 38rpx;
          background-color: rgba(76, 80, 92, 0.1);
          border-radius: 8rpx;
          font-size: 24rpx;
          color: rgba(76, 80, 92, 0.5);
          text-align: center;
          line-height: 38rpx;
          margin-left: 24rpx;
        }
      }
      .info {
        height: 32rpx;
        font-size: 24rpx;
        color: rgba(34, 34, 34, 0.5);
        line-height: 32rpx;
      }
      .right {
        width: 20rpx;
        height: 28rpx;
        position: absolute;
        right: 32rpx;
        top: 50%;
        transform: translateY(-50%);
      }
    }
  }
  &-operate {
    width: 100%;
    height: 128rpx;
    padding: 16rpx 40rpx;
    box-sizing: border-box;
    background: #ffffff;
    box-shadow: 0 0 10rpx 0 #0000000a;
    position: absolute;
    bottom: 0;
  }
  ::v-deep .u-input {
    height: 86rpx;
    background: #2222220f;
    border: 4rpx solid #222222 !important;
    border-radius: 16rpx;
    .uni-input-placeholder {
      font-size: 28rpx;
      color: rgba(34, 34, 34, 0.35) !important;
    }
    &__content__field-wrapper__field {
      font-size: 28rpx !important;
      color: #222222 !important;
    }
  }
}
</style>
