<template>
  <div class="my_table">
    <el-table
      size="small"
      ref="multipleTable"
      :data="packData.slice((current_page-1)*page_size,current_page*page_size)"
      style="width: 100%"
      @selection-change="select_change"
      :row-key="getRowKeys"
    >
      <!-- :data="packData.slice((current_page-1)*page_size,current_page*page_size)" -->
      <el-table-column :reserve-selection="true" type="selection" width="55"></el-table-column>
      <el-table-column prop="id" label="SPID"></el-table-column>
      <el-table-column prop="date" label="创建日期"></el-table-column>
      <el-table-column prop="address" label="内容报备"></el-table-column>
      <el-table-column prop="name" label="审批人"></el-table-column>
      <el-table-column fixed="right" label="操作" width="150">
        <template slot-scope="scope">
          <el-button size="mini" icon="el-icon-search" circle></el-button>
          <el-button size="mini" type="primary" icon="el-icon-edit" circle></el-button>
          <el-button
            size="mini"
            type="danger"
            icon="el-icon-delete"
            circle
            @click="handleDelete(scope.$index, packData)"
          ></el-button>
        </template>
      </el-table-column>
    </el-table>
    <div>
      <el-dialog title="提示" :visible.sync="delVisible" width="300px" center>
        <div class="del-dialog-cnt" style="text-align: center;">删除不可恢复，是否确定删除？</div>
        <span slot="footer" class="dialog-footer">
          <el-button size="mini" @click="delVisible = false">取 消</el-button>
          <el-button size="mini" type="primary" @click="deleteRow">确 定</el-button>
        </span>
      </el-dialog>
      <el-button type="primary" size="mini" @click="removeBatch(multipleSelection)">批量修改</el-button>
      <el-button type="danger" size="mini" @click="removeBatch(multipleSelection)">批量删除</el-button>
      <el-pagination
        small
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        :current-page="current_page"
        :page-sizes="[page, page*2,page*5, page*10]"
        :page-size="page_size"
        layout="total, sizes, prev, pager, next, jumper"
        :total="packData.length"
      ></el-pagination>
    </div>
  </div>
</template>
<script>
import { getSms, getDelet } from "@/api/account_recharge.js";
export default {
  name: "my_table",
  props: {},
  data() {
    return {
      //服务端数据
      current_pageData: 1,
      page_sizeData: 10,
      tableData: [
        {
          id: 1,
          date: "1591718400000",
          name: "王小虎",
          address: "上海市普陀区金沙江路 1518 弄"
        },
        {
          id: 2,
          date: "1593964800000",
          name: "王小虎",
          address: "上海市普陀区金沙江路 1518 弄"
        },
        {
          id: 3,
          date: "1592236800000",
          name: "王小虎",
          address: "上海市普陀区金沙江路 1518 弄"
        },
        {
          id: 4,
          date: "1593014400000",
          name: "王小虎",
          address: "上海市普陀区金沙江路 1518 弄"
        },
        {
          id: 5,
          date: "1595520000000",
          name: "王小虎",
          address: "上海市普陀区金沙江路 1518 弄"
        },
        {
          id: 6,
          date: "1594828800000",
          name: "王小虎",
          address: "上海市普陀区金沙江路 1518 弄"
        },
        {
          id: 7,
          date: "1596556800000",
          name: "王小虎",
          address: "上海市普陀区金沙江路 1518 弄"
        }
      ],
      current_page: 1, //当前页
      page_size: 2, //每页的数据
      page: 0,
      packData: [],
      delVisible: false, //删除提示弹框的状态
      msg: "", //记录每一条的信息，便于取id
      delarr: [], //存放删除的数据
      multipleSelection: [] //多选的数据
    };
  },
  mounted() {
    this.getList_data();
    this.page = this.page_size;
  },
  methods: {
    //
    getRowKeys(row) {
      return row.id;
    },
    //列表请求
    getList_data() {
      this.packData = this.tableData;
      getSms().then(res => {});
    },
    //单行删除
    handleDelete(index, rows) {
      this.msg = rows[index]; //每一条数据的记录
      this.delarr.push(this.msg.id); //把单行删除的每条数据的id添加进放删除数据的数组
      this.delVisible = true;
      console.log(this.delarr);
    },
    // 多选方法
    select_change(sels) {
      this.multipleSelection = sels;
    },

    //批量删除方法
    removeBatch(rows) {
      if (rows.length == 0) {
        this.$message.info("请选择删除项");
        return;
      }
      this.delVisible = true; //显示删除弹框
      rows.forEach(element => {
        this.delarr.push(element.id);
      });
      setTimeout(() => {
        this.rowMultipleChecked();
      }, 500);
      console.log(this.delarr);
    },
    handleSelectionChange(val) {
      this.multipleSelection = val;
    },

    // 弹窗确定删除
    deleteRow() {
      let delet_data = "";
      getDelet(delet_data)
        .then(res => {
          if (res.data == "删除成功") {
            this.getSms(); //刷新列表
            this.$message.success("删除成功");
          }
        })
        .catch(error => {
          this.$message.error("删除失败");
        });

      this.delVisible = false; //关闭删除提示模态框
      this.delarr = [];
    },

    //分页
    handleSizeChange(size) {
      this.page_size = size;
    },
    handleCurrentChange(page) {
      this.current_page = page;
    },
    //分页回显
    rowMultipleChecked() {
      if (this.tableData.id != null && this.tableData.id.length != 0) {
        //这里我先判断从后台查的与会人员id的集合有没有 不然下面length属性会报错。
        for (let j = 0; j < this.tableData.id.length; j++) {
          //这里我用到了双重for循环 this.pageUser这是所有人员信息
          for (let i = 0; i < this.packData.length; i++) {
            if (this.tableData.id[j] == this.packData[i].id) {
              if (this.$refs.multipleTable != undefined) {
                //解决下面用bkUserTable不报错 bkUserTable我是在table ref定义的
                this.$refs.multipleTable.toggleRowSelection(
                  this.packData[i],
                  true
                ); //这个就是回显的核心
              }
            }
          }
        }
      }
    }
  }
};
</script>
<style lang="scss">
</style>