<template>
  <!--成员信息-->
  <view class="detail">
    <!--头部标题-->
    <vba-navbar text="成员信息" />
    <!--头像-->
    <view class="detail-avatar">
      <image
        :src="memberInfo.profilePic ? memberInfo.profilePic : '/static/images/mine/group/icon_default_avatar.png'"
        class="detail-avatar-icon"
      />
    </view>
    <!--信息列表-->
    <view class="detail-list">
      <!--用户名-->
      <view class="detail-list-item">
        <text class="label">用户名</text>
        <text class="value">{{ maskPhone(memberInfo.username) }}</text>
      </view>
      <!--用户权限-->
      <view
        class="detail-list-item"
        @click="onPicker"
      >
        <text class="label">用户权限</text>
        <view class="value">
          <text
            class="value-text"
            :class="{ 'value-text__disabled': isDisabled }"
          >
            {{ permissionName }}
          </text>
          <image
            src="/static/images/mine/group/icon_arrow.png"
            class="value-icon"
          />
        </view>
      </view>
    </view>
    <!--删除成员-->
    <view class="detail-operate">
      <vba-button
        text="删除成员"
        :disabled="isDisabled"
        @click="onRemoveMember"
      />
    </view>
    <!--用户权限选择器-->
    <permission-picker
      ref="permissionPicker"
      @confirm="onConfirmPermission"
    />
    <!--移除成员对话框-->
    <vba-modal
      title="移除成员"
      :show-modal="showModal"
      confirmColor="#F01243"
      @cancel="showModal = false"
      @confirm="onConfirmDelete"
    >
      <text>点击确认后，成员将无法访问分组，确定移除成员？</text>
    </vba-modal>
  </view>
</template>

<script>
import PermissionPicker from "@/pages/mine/group/member/components/permission-picker/index.vue";
import { maskPhone } from "@/utils/common";
import { toast } from "@/plugins/message";
import { updateGroupMember, deleteGroupMember } from "@/api/mine/group";

export default {
  name: "GroupMemberDetail",
  components: { PermissionPicker },
  data() {
    return {
      // 成员信息
      memberInfo: {},
      // 权限名称
      permissionName: "",
      // 是否等待中
      isWaiting: false,
      // 是否显示移除成员对话框
      showModal: false,
    };
  },
  computed: {
    // 选项
    options() {
      return this.$store.getters.permissionList;
    },
    // 是否禁用
    isDisabled() {
      return this.memberInfo.permissionLevel === "0";
    },
  },
  onLoad(options) {
    this.memberInfo = JSON.parse(decodeURIComponent(options.member));
    this.permissionName = this.options.find((item) => item.dictCode === this.memberInfo.permissionLevel).dictValue;
  },
  methods: {
    maskPhone,
    /**
     * 权限选择
     */
    onPicker() {
      if (this.isDisabled) return;
      this.$refs.permissionPicker.open();
    },
    /**
     * 选择用户权限
     * @param level 权限等级
     */
    onConfirmPermission(level) {
      this.memberInfo.permissionLevel = level.dictCode;
      this.permissionName = level.dictValue;
      this.updateGroupMember();
    },
    /**
     * 修改成员
     */
    updateGroupMember() {
      updateGroupMember(this.memberInfo).then((res) => {
        toast(res.data);
      });
    },
    /**
     * 删除成员
     */
    onRemoveMember() {
      this.showModal = true;
    },
    /**
     * 确定删除成员
     */
    onConfirmDelete() {
      if (this.isWaiting) {
        toast("请求处理中，请勿频繁提交");
        return;
      }
      this.isWaiting = true;
      deleteGroupMember({ id: this.memberInfo.userGroupId })
        .then(() => {
          this.$tab.navigateBack(1);
        })
        .finally(() => {
          this.isWaiting = false;
        });
    },
  },
};
</script>

<style scoped lang="scss">
.detail {
  width: 100%;
  height: 100%;
  position: relative;
  &-avatar {
    width: 100%;
    height: 128rpx;
    margin-top: 48rpx;
    margin-bottom: 40rpx;
    display: flex;
    justify-content: center;
    &-icon {
      width: 128rpx;
      height: 128rpx;
      border-radius: 50%;
      border: 2rpx solid #ffffff;
    }
  }
  &-list {
    width: calc(100% - 80rpx);
    height: 200rpx;
    background: #ffffff;
    margin: 0 40rpx;
    border-radius: 4rpx;
    padding: 0 30rpx;
    box-sizing: border-box;
    &-item {
      width: 100%;
      height: 100rpx;
      display: flex;
      align-items: center;
      justify-content: space-between;
      border-bottom: 1rpx solid rgba(34, 34, 34, 0.1);
      .label {
        font-size: 32rpx;
        color: #222222;
        font-weight: 600;
      }
      .value {
        font-size: 32rpx;
        color: rgba(34, 34, 34, 0.5);
        height: 44rpx;
        display: flex;
        align-items: center;
        &-text {
          color: rgba(34, 34, 34, 0.8);
          &__disabled {
            color: rgba(34, 34, 34, 0.5);
          }
        }
        &-icon {
          width: 12rpx;
          height: 20rpx;
          margin-left: 8rpx;
        }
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
