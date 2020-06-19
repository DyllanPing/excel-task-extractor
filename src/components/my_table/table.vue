<template>
  <div class="tables">
    <template>
      <el-table
        v-loading="loading"
        border
        size="small"
        ref="multipleTable"
        :data="tableData"
        @selection-change="handleSelectionChange"
      >
        <!--多选框-->
        <el-table-column v-if="t_config.selection" type="selection"></el-table-column>
        <!--v-slot-->
        <template v-for="item in t_config.t_head">
          <el-table-column
            v-if="item.column_type === 'slot'"
            :key="item.field"
            :prop="item.field"
            :label="item.label"
            :width="item.width"
          >
            <!-- 插槽内容 -->
            <template slot-scope="scope">
              <slot :name="item.slot_name" :data="scope.row"></slot>
            </template>
          </el-table-column>
          <!--文本数据渲染-->
          <el-table-column
            v-else
            :key="item.field"
            :prop="item.field"
            :label="item.label"
            :width="item.width"
          ></el-table-column>
        </template>
      </el-table>
      <div class="boot">
        <slot name="del_all" :del_list="del_list"></slot>
        <el-pagination
          v-if="t_config.pagination_config.paginationShow"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
          :current-page="t_config.pagination_config.currentPage"
          :page-sizes="[
        t_config.pagination_config.pageSizes,
        t_config.pagination_config.pageSizes*2,
        t_config.pagination_config.pageSizes*5,
        t_config.pagination_config.pageSizes*10
        ]"
          :page-size="t_config.pagination_config.pageSize"
          :layout="t_config.pagination_config.paginationLayout"
          :total="total"
        ></el-pagination>
      </div>
    </template>
  </div>
</template>
<script>
import pagination from "./pagiNation.js";
import tableLoadData from "./tableLoadData.js";
export default {
  mixins: [tableLoadData, pagination],
  props: {
    table_config: {
      type: Object,
      default: () => {}
    }
  },

  data() {
    return {
      del_list: []
    };
  },
  methods: {
    updata_table(sub_data) {
      this.tableLoadData(sub_data);
    },
    initTableConfig() {
      let keys = Object.keys(this.t_config);
      for (let key in this.table_config) {
        if (keys.includes(key)) this.t_config[key] = this.table_config[key];
      }
    },
    handleSelectionChange(val) {
      this.del_list = val;
    }
  },
  watch: {
    table_config: {
      handler(newValue, oldValue) {
        this.initTableConfig();
      },
      immediate: true // 组件初始化时，马上对config监听。
    }
  }
};
</script>
<style lang="scss"  scoped>
.boot {
  display: flex;
  justify-content: space-between;
  padding: 10px 0;
}
</style>