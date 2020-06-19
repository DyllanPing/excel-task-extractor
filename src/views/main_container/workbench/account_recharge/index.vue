<template>
  <div class="ac_index">
    <el-link :underline="false" class="el-icon-d-arrow-left" @click="out()">返回上级</el-link>
    <el-divider></el-divider>
    <el-form label-position="left" label-width="80px" :model="formLabelAlign" size="small">
      <el-form-item label="邮箱">
        <el-input v-model="formLabelAlign.username"></el-input>
      </el-form-item>
      <el-form-item v-if="this.pass" label="密码">
        <el-input v-model="formLabelAlign.password"></el-input>
      </el-form-item>
      <el-form-item label="手机号">
        <el-input v-model="formLabelAlign.phone"></el-input>
      </el-form-item>
      <el-form-item label="禁启用状态">
        <el-radio-group v-model="formLabelAlign.status">
          <el-radio label="1">启用</el-radio>
          <el-radio label="2">禁用</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="角色类型">
        <!-- formLabelAlign.role -->
        <el-checkbox-group v-model="formLabelAlign.role">
          <el-checkbox label="info" value="a"></el-checkbox>
          <el-checkbox label="user"></el-checkbox>
          <el-checkbox label="admin"></el-checkbox>
        </el-checkbox-group>
      </el-form-item>
      <el-form-item>
        <el-button @click="operation()">提交</el-button>
        <el-button @click="out()">取消</el-button>
      </el-form-item>
    </el-form>
  </div>
</template>
<script>
import { mapState } from "vuex";
import { getAdd, getEdit } from "@/api/account_recharge.js";
export default {
  name: "account_index",
  data() {
    return {
      pass: true, //密码框是否显示
      formLabelAlign: {
        username: "",
        password: "",
        phone: "",
        status: "",
        role: []
      }
    };
  },
  beforeMount() {
    if (this.val == "" || this.val == undefined) return;
    else {
      let form_data = this.val;
      form_data.role = form_data.role.split(",");
      for (let i in form_data) {
        this.formLabelAlign[i] = form_data[i];
      }
      this.pass = false;
      delete this.formLabelAlign.password;
    }
  },
  //vuex传值
  computed: {
    ...mapState({
      val: state => state.val
    })
  },
  methods: {
    //跳转
    out() {
      this.$router.push({ name: "account_recharge" });
    },
    operation() {
      let arr = JSON.parse(JSON.stringify(this.formLabelAlign));
      arr.role = arr.role.join(",");
      arr.phone = Number(arr.phone);
      //新增
      if (this.pass == true) {
        getAdd(arr)
          .then(res => {
            if (res.data.resCode == 0) {
              this.$notify.success({
                title: "成功",
                message: "内容已成功添加"
              });
              this.out();
            } else {
              this.$notify.error({
                title: "错误",
                message: res.data.message
              });
            }
          })
          .catch(err => {});
      }
      //编辑
      else {
        console.log(arr);
        getEdit(arr)
          .then(res => {
            if (res.data.resCode == 0) {
              this.$notify.success({
                title: "成功",
                message: "内容已成功修改"
              });
              this.out();
            } else {
              this.$notify.error({
                title: "错误",
                message: res.data.message
              });
            }
          })
          .catch(err => {});
      }
    }
  }
};
</script>
<style lang="scss" scoped >
.ac_index {
  .el-form {
    padding: 20px;
  }
}
</style>