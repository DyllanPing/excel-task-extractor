<template>
  <div class="account_recharge">
    <el-form :inline="true" :model="data" class="demo-form-inline" size="small">
      <el-form-item label="客户账号">
        <el-input v-model="data.user" placeholder="账号" clearable></el-input>
      </el-form-item>
      <el-form-item label="关键词">
        <Select
          style="width:100px"
          :select_config="select_config"
          :select_option.sync="data.select_option"
        ></Select>
      </el-form-item>
      <el-form-item label>
        <el-input v-model="data.select_item" placeholder="请输入搜索的关键词" clearable></el-input>
      </el-form-item>
      <el-form-item label="活动时间">
        <DatePicker :date_picker.sync="data.date_picker"></DatePicker>
      </el-form-item>
      <el-form-item>
        <el-button type @click="onSubmit()">查询</el-button>
      </el-form-item>
      <el-form-item>
        <el-button type="success" @click="handleOperation()">新建</el-button>
      </el-form-item>
    </el-form>

    <MyTable ref="my_table" :table_config.sync="table_config">
      <template #status="slot_data">
        <el-switch
          @change="handlerSwitch(slot_data.data)"
          v-model="slot_data.data.status"
          active-value="1"
          inactive-value="2"
          active-color="#13ce66"
          inactive-color="#ff4949"
        ></el-switch>
      </template>
      <template #operation="slot_data">
        <el-button size="mini" @click="handlerSet(slot_data.data)">详情</el-button>
        <el-button size="mini" type="success" @click="handleOperation(slot_data.data)">编辑</el-button>
        <el-button size="mini" type="danger" @click="handlerDel([slot_data.data])">删除</el-button>
      </template>
      <template #del_all="del_all">
        <el-button size="mini" @click="handlerDel(del_all.del_list)">批量删除</el-button>
      </template>
    </MyTable>
  </div>
</template>
<script>
//组件挂载
import DatePicker from "@/components/my_date_picker/date_picker.vue";
import Select from "@/components/my_select/select.vue";
import MyTable from "@/components/my_table/table.vue";
//数据请求
import { getDelete } from "@/api/account_recharge.js";
//表单方法

export default {
  name: "account_recharge",
  components: { DatePicker, Select, MyTable },
  data() {
    return {
      select_config: {
        init: ["name", "phone", "id"]
      },
      table_config: {
        //table 配置
        t_head: [
          { label: "SPID", field: "id" },
          { label: "手机号", field: "phone" },
          { label: "客户账号", field: "username" },
          { label: "角色", field: "role" },
          {
            label: "禁启用状态",
            field: "status",
            column_type: "slot",
            slot_name: "status"
          },
          {
            label: "操作",
            column_type: "slot",
            slot_name: "operation",
            width: 210
          }
        ],
        // 请求接口
        request_data: {
          url: "getUserList",
          data: {
            pageNumber: 1,
            pageSize: 10
          }
        }
      },
      data: {
        // input
        user: "",
        //select
        select_option: "",
        //date_picker
        date_picker: []
      }
    };
  },

  methods: {
    //查询
    onSubmit() {
      let sub_data = {
        username: this.data.user,
        [this.data.select_option]: this.data.select_item
      };
      this.$refs.my_table.updata_table(sub_data);
    },
    //switch
    handlerSwitch() {},
    //添加&编辑
    handleOperation(val) {
      this.$router.push({ name: "account_index" });
      this.$store.commit("handle_data", val);
    },
    //详情
    handlerSet() {},

    //删除
    handlerDel(val) {
      let ids = this.getAttrs(val, "id");
      if (!ids || ids.length === 0) {
        this.$notify.error({
          title: "错误",
          message: "删除项不能为空"
        });
        return;
      }
      this.$confirm("确认删除所选内容？", "提示", {
        confirmButtonText: "确认",
        cancelButtonText: "取消",
        type: "warning"
      })
        .then(() => {
          getDelete({ id: ids })
            .then(res => {
              this.$refs.my_table.updata_table();
              this.$notify.success({
                title: "删除成功",
                message: "所选内容已被删除"
              });
            })
            .catch(err => {});
        })
        .catch(() => {});
    }
  }
};
</script>
