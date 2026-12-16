<template>
  <!--移除成员-->
  <view class="remove">
    <!--头部标题-->
    <vba-navbar text="移除成员" />
    <!--成员列表-->
    <u-checkbox-group v-model="checkMemberIds">
      <view class="remove-list">
        <view
          v-for="(item, index) in memberList"
          :key="index"
          class="remove-list-item"
          @click="onCheck(item)"
        >
          <!--多选框-->
          <u-checkbox
            :name="item.userGroupId"
            shape="circle"
            size="12"
            iconSize="10"
            activeColor="#436fff"
            :disabled="bindJudgeDisabled(item)"
          />
          <!--头像-->
          <image
            :src="item.profilePic ? item.profilePic : '/static/images/mine/group/icon_default_avatar.png'"
            class="icon"
          />
          <!--用户名-->
          <text class="name">{{ maskPhone(item.username) }}</text>
        </view>
      </view>
    </u-checkbox-group>
    <!--删除-->
    <view class="remove-operate">
      <vba-button
        text="删除"
        :disabled="!checkMemberIds.length"
        @click="showModal = true"
      />
    </view>
    <!--移除成员对话框-->
    <vba-modal
      title="移除成员"
      :show-modal="showModal"
      confirmColor="#F01243"
      @cancel="showModal = false"
      @confirm="onConfirmDelete"
    >
      <text>点击确认后，所选成员将无法访问分组，确定移除成员？</text>
    </vba-modal>
  </view>
</template>

<script>
import { getGroupDetail, deleteBatchGroupMember } from "@/api/mine/group";
import { toast } from "@/plugins/message";
import { maskPhone } from "@/utils/common";

export default {
  name: "GroupMemberRemove",
  data() {
    return {
      // 成员列表
      memberList: [],
      // 选择成员编号
      checkMemberIds: [],
      // 是否显示移除成员对话框
      showModal: false,
      // 是否等待中
      isWaiting: false,
    };
  },
  onLoad(option) {
    this.groupId = option.groupId;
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
        this.memberList = res.data.userInfoList;
      });
    },
    /**
     * 成员选择
     * @param member 成员信息
     */
    onCheck(member) {
      // 判断是否为管理员
      if (this.bindJudgeDisabled(member)) return;
      if (this.checkMemberIds.includes(member.userGroupId)) {
        this.checkMemberIds = this.checkMemberIds.filter((item) => item !== member.userGroupId);
      } else {
        this.checkMemberIds.push(member.userGroupId);
      }
    },
    /**
     * 判断是否禁止删除
     * @param member 成员信息
     */
    bindJudgeDisabled(member) {
      return member.permissionLevel === "0";
    },
    /**
     * 删除成员
     */
    onConfirmDelete() {
      if (this.isWaiting) {
        toast("请求处理中，请勿频繁提交");
        return;
      }
      this.isWaiting = true;
      deleteBatchGroupMember({ ids: this.checkMemberIds.join(",") })
        .then((res) => {
          toast(res.data);
          this.showModal = false;
          this.checkMemberIds = [];
          this.getDetail();
        })
        .finally(() => {
          this.isWaiting = false;
        });
    },
  },
};
</script>

<style scoped lang="scss">
.remove {
  width: 100%;
  height: 100%;
  position: relative;
  ::v-deep .u-checkbox-group {
    width: 100%;
    height: calc(100% - 240rpx - var(--status-bar-height));
    margin-top: 16rpx;
  }
  &-list {
    width: 100%;
    height: 100%;
    background-color: #ffffff;
    overflow: auto;
    &-item {
      width: 100%;
      height: 113rpx;
      display: flex;
      align-items: center;
      padding: 24rpx 40rpx;
      box-sizing: border-box;
      border-bottom: 1rpx solid rgba(34, 34, 34, 0.1);
      .icon {
        width: 64rpx;
        height: 64rpx;
        border-radius: 8rpx;
        margin: 0 24rpx 0 8rpx;
      }
      .name {
        font-size: 32rpx;
        color: rgba(34, 34, 34, 0.8);
      }
      &:last-child {
        border-bottom: none;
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
}
</style>
