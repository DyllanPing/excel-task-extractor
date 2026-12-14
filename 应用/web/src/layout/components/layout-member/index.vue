<template>
  <!--添加成员对话框-->
  <vbw-dialog
    title="添加成员"
    width="316px"
    :visible="visible"
    @cancel="onCancel"
    @confirm="onConfirm"
  >
    <!--主体内容-->
    <div class="member">
      <!--提示-->
      <div class="member-remind">对方在登录后即可访问你的设备数据，不存在的用户将会为其创建账号。</div>
      <!--表单-->
      <el-form
        ref="form"
        :model="formInline"
        :rules="rules"
        label-width="80px"
        label-position="top"
      >
        <el-form-item
          label="用户账号"
          prop="userNames"
        >
          <el-input
            v-model="formInline.userNames"
            type="textarea"
            :rows="5"
            placeholder="添加多个用户时，通过换行进行区分"
          />
        </el-form-item>
        <el-form-item
          label="用户权限"
          prop="permissionLevel"
        >
          <el-select
            v-model="formInline.permissionLevel"
            placeholder="请选择用户权限"
            clearable
            :popper-append-to-body="false"
          >
            <el-option
              v-for="(item, index) in permissionList"
              :key="index"
              :label="item.dictValue"
              :value="item.dictCode"
            />
          </el-select>
        </el-form-item>
        <el-form-item
          label="所属分组"
          prop="groupId"
        >
          <el-select
            v-model="formInline.groupId"
            placeholder="请选择所属分组"
            clearable
            :popper-append-to-body="false"
          >
            <el-option
              v-for="(item, index) in groupList"
              :key="index"
              :label="item.groupName"
              :value="item.id"
              :disabled="!!item.createdByOther"
            />
          </el-select>
        </el-form-item>
      </el-form>
    </div>
  </vbw-dialog>
</template>

<script>
import { addGroupMember } from "@/api/common";
import { STATIC } from "@/utils/constant";

export default {
  name: "LayoutMember",
  data() {
    // 自定义用户账号校验规则
    const userNamesRule = (rule, value, callback) => {
      if (!value) return callback(new Error("请输入用户账号"));
      const userNames = value.split("\n").filter(Boolean);
      if (userNames.some((item) => item.length > STATIC.ACCOUNT_MAX_LENGTH)) {
        return callback(new Error(`用户账号长度不能超过${STATIC.ACCOUNT_MAX_LENGTH}`));
      }
      return callback();
    };
    return {
      // 是否显示
      visible: false,
      // 表单
      formInline: {
        userNames: "",
        permissionLevel: "",
        groupId: "",
      },
      // 校验规则
      rules: {
        userNames: [
          {
            required: true,
            validator: userNamesRule,
            trigger: ["blur", "change"],
          },
        ],
        permissionLevel: [
          {
            required: true,
            message: "请选择用户权限",
            trigger: ["blur", "change"],
          },
        ],
        groupId: [
          {
            required: true,
            message: "请选择所属分组",
            trigger: ["blur", "change"],
          },
        ],
      },
      // 分组列表
      groupList: [],
    };
  },
  computed: {
    // 用户权限列表
    permissionList() {
      return this.$store.getters.permissionList.filter((item) => item.dictCode !== "0");
    },
  },
  methods: {
    /**
     * 打开对话框
     * @param groupList 分组列表
     */
    onOpen(groupList) {
      this.visible = true;
      this.groupList = groupList;
    },
    /**
     * 确定
     */
    onConfirm() {
      this.$refs.form.validate((valid) => {
        if (valid) {
          const data = {
            ...this.formInline,
            userNames: this.formInline.userNames.split("\n").filter(Boolean),
          };
          addGroupMember(data).then((res) => {
            this.$message.success(res.data);
            this.$emit("add");
            this.onCancel();
          });
        }
      });
    },
    /**
     * 取消
     */
    onCancel() {
      this.formInline = { ...this.$options.data.formInline };
      this.$refs.form.resetFields();
      this.visible = false;
    },
  },
};
</script>

<style scoped lang="scss">
.member {
  &-remind {
    font-weight: 400;
    font-size: 12px;
    color: #00000073;
    line-height: 22px;
    margin-bottom: 15px;
  }
  ::v-deep .el-form {
    &-item {
      margin-bottom: 16px;
      &__label {
        color: #000000;
      }
      &:last-child {
        margin-bottom: 0;
      }
    }
  }
  ::v-deep .el-select {
    width: 100%;
    &-dropdown {
      position: absolute !important;
      top: 32px !important;
      left: 0 !important;
    }
  }
  ::v-deep .el-input--small {
    width: 100%;
    .el-input__inner {
      width: 100%;
    }
  }
}
</style>
