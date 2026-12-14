<template>
  <!--分组设置-->
  <view class="setting">
    <!--头部标题-->
    <vba-navbar text="分组设置" />
    <!--分组内容-->
    <view class="setting-content">
      <!--分组名称-->
      <view
        class="setting-content-box"
        @click="onShowEdit"
      >
        <text class="label">分组名称</text>
        <view class="value">
          <text class="value-text">{{ groupName }}</text>
          <image
            src="/static/images/mine/group/icon_arrow.png"
            class="icon"
          />
        </view>
      </view>
      <!--分组成员-->
      <text class="setting-content-subtitle">分组成员</text>
      <!--成员列表-->
      <view class="setting-content-list">
        <view
          v-for="(item, index) in memberList"
          :key="index"
          class="item"
        >
          <!--头像-->
          <image
            :src="item.profilePic ? item.profilePic : '/static/images/mine/group/icon_default_avatar.png'"
            class="item-icon"
            @click="onToDetail(item)"
          />
          <!--用户名-->
          <text class="item-name">{{ maskPhone(item.username) }}</text>
        </view>
        <!--添加成员-->
        <view
          class="item"
          @click="showAddModal = true"
        >
          <image
            src="/static/images/mine/group/icon_add.png"
            class="item-icon"
          />
        </view>
        <!--移除成员-->
        <view
          class="item"
          @click="onToRemove"
        >
          <image
            src="/static/images/mine/group/icon_reduce.png"
            class="item-icon"
          />
        </view>
      </view>
      <!--分组设备-->
      <view
        class="setting-content-box"
        @click="onToDevice"
      >
        <text class="label">分组设备</text>
        <view class="value">
          <text class="value-text">{{ deviceCount }}个设备</text>
          <image
            src="/static/images/mine/group/icon_arrow.png"
            class="icon"
          />
        </view>
      </view>
    </view>
    <!--删除分组-->
    <view class="setting-operate">
      <vba-button
        text="删除分组"
        :disabled="isDefault"
        @click="showDeleteModal = true"
      />
    </view>
    <!--删除分组对话框-->
    <vba-modal
      title="删除分组"
      :show-modal="showDeleteModal"
      @cancel="showDeleteModal = false"
      @confirm="onDelete"
    >
      <text>确认删除该分组吗？</text>
    </vba-modal>
    <!--修改分组对话框-->
    <vba-modal
      title="修改分组名称"
      :show-modal="showEditModal"
      @cancel="onEditCancel"
      @confirm="onEditConfirm"
    >
      <u-input
        v-model="updateName"
        placeholder="设置分组名称"
        clearable
        :maxlength="20"
      />
    </vba-modal>
    <!--添加分组对话框-->
    <vba-modal
      title="添加成员"
      :show-modal="showAddModal"
      @cancel="showAddModal = false"
      @confirm="onAddConfirm"
    >
      <text>新成员将共享分组下所有设备，是否继续添加？</text>
    </vba-modal>
  </view>
</template>

<script>
import { deleteGroup, updateGroup, getGroupDetail } from "@/api/mine/group";
import { toast } from "@/plugins/message";
import { regEx } from "@/utils/constant";
import { maskPhone } from "@/utils/common";

export default {
  name: "GroupSetting",
  data() {
    return {
      // 成员列表
      memberList: [],
      // 是否显示删除分组对话框
      showDeleteModal: false,
      // 是否显示编辑分组对话框
      showEditModal: false,
      // 是否显示添加成员对话框
      showAddModal: false,
      // 分组名称
      groupName: "",
      // 分组编号
      groupId: "",
      // 绑定设备树
      deviceCount: 0,
      // 编辑分组名称
      updateName: "",
      // 是否默认分组
      isDefault: false,
    };
  },
  onLoad(option) {
    this.groupId = option.groupId;
    this.isDefault = !!Number(option.isDefault);
  },
  onShow() {
    this.getDetail();
  },
  methods: {
    maskPhone,
    /**
     *  获取分组详情
     */
    getDetail() {
      getGroupDetail({ id: this.groupId }).then((res) => {
        this.groupName = res.data.groupName;
        this.memberList = res.data.userInfoList;
        this.deviceCount = res.data.deviceCount;
      });
    },
    /**
     * 跳转至移除成员页面
     */
    onToRemove() {
      this.$tab.navigateTo(`/pages/mine/group/member/remove/index?groupId=${this.groupId}`);
    },
    /**
     * 确定添加成员
     */
    onAddConfirm() {
      this.$tab.navigateTo(`/pages/mine/group/member/add/index?groupId=${this.groupId}`);
      this.showAddModal = false;
    },
    /**
     * 跳转至成员详情页面
     * @param member 成员信息
     */
    onToDetail(member) {
      this.$tab.navigateTo(
        `/pages/mine/group/member/detail/index?member=${encodeURIComponent(JSON.stringify(member))}`
      );
    },
    /**
     * 跳转至分组设备页面
     */
    onToDevice() {
      this.$tab.navigateTo(`/pages/mine/group/device/index?groupId=${this.groupId}&isDefault=${this.isDefault}`);
    },
    /**
     * 删除分组
     */
    onDelete() {
      deleteGroup({ id: this.groupId }).then(() => {
        this.$tab.navigateBack();
      });
    },
    /**
     * 显示修改分组对话框
     */
    onShowEdit() {
      this.updateName = this.groupName;
      this.showEditModal = true;
    },
    /**
     * 取消编辑
     */
    onEditCancel() {
      this.updateName = "";
      this.showEditModal = false;
    },
    /**
     * 确认编辑
     */
    onEditConfirm() {
      // 判断是否为空
      if (!this.updateName) {
        toast("请输入分组名称");
        return;
      }
      // 判断格式是否正确
      if (!regEx.groupName.test(this.updateName)) {
        toast("分组名称格式错误");
        return;
      }
      const params = {
        id: this.groupId,
        groupName: this.updateName,
      };
      updateGroup(params).then((res) => {
        toast(res.data);
        this.groupName = this.updateName;
        this.onEditCancel();
      });
    },
  },
};
</script>

<style scoped lang="scss">
.setting {
  width: 100%;
  height: 100%;
  position: relative;
  &-content {
    width: 100%;
    height: calc(100% - 224rpx - var(--status-bar-height));
    padding: 32rpx 38rpx;
    box-sizing: border-box;
    overflow: auto;
    &-box {
      width: 100%;
      height: 100rpx;
      background: #ffffff;
      border-radius: 8rpx;
      padding: 28rpx 32rpx;
      box-sizing: border-box;
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 16rpx;
      .label {
        width: 128rpx;
        height: 44rpx;
        font-size: 32rpx;
        color: #222222;
        font-weight: 600;
      }
      .value {
        max-width: calc(100% - 144rpx);
        height: 44rpx;
        display: flex;
        align-items: center;
        &-text {
          max-width: calc(100% - 20rpx);
          font-size: 32rpx;
          color: rgba(34, 34, 34, 0.8);
          line-height: 44rpx;
          overflow: hidden;
          white-space: nowrap;
          text-overflow: ellipsis;
        }
        .icon {
          width: 12rpx;
          height: 20rpx;
          margin-left: 8rpx;
        }
      }
    }
    &-subtitle {
      height: 36rpx;
      font-size: 24rpx;
      color: rgba(34, 34, 34, 0.6);
      line-height: 36rpx;
      margin-bottom: 16rpx;
      display: inline-block;
    }
    &-list {
      width: 100%;
      display: flex;
      flex-wrap: wrap;
      gap: 28rpx;
      margin-bottom: 24rpx;
      .item {
        width: 112rpx;
        display: flex;
        flex-direction: column;
        &-icon {
          width: 112rpx;
          height: 112rpx;
        }
        &-name {
          width: 100%;
          height: 34rpx;
          font-size: 24rpx;
          color: rgba(34, 34, 34, 0.8);
          overflow: hidden;
          white-space: nowrap;
          text-overflow: ellipsis;
          margin-top: 16rpx;
        }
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
