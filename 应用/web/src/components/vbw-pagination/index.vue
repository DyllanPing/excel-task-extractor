<!--
 - @author likj36
 - @time 2024/8/14
 - @description 分页器
-->
<template>
  <div class="vbw-pagination">
    <!-- 总页数 -->
    <div class="total">
      <span>共</span>
      <span class="number">{{ total }}</span>
      <span>条</span>
    </div>
    <div class="right">

      <!-- el-pagination组件 -->
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        :current-page="vbwPageNum"
        :page-size="vbwPageSize"
        @current-change="onCurrentChange"
      />
      <!-- 下拉选择器 -->
      <div
        v-if="showPageSizes"
        class="select"
        style="margin-right: 16px;"
      >
        <span>每页</span>
        <el-select
          v-model="vbwPageSize"
          @change="onSizeChange"
        >
          <el-option
            v-for="(item, index) in pageSizes"
            :key="index"
            :label="item"
            :value="item"
          />
        </el-select>
        <span>条</span>
      </div>
      <!-- 跳转x页 -->
      <div class="jump">
        <span>跳至</span>
        <el-input-number
          :controls="false"
          v-model="vbwPageNum"
          :step="1"
          step-strictly
          :precision="0"
          :min="1"
          :max="maxPageNum"
          @change="onJumpChange"
        />
        <span>页</span>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: "VbwPagination",
  props: {
    // 总条数
    total: {
      type: Number,
      default: 0,
    },
    // 当前页码
    pageNum: {
      type: Number,
      default: 1,
    },
    // 分页大小 如果传none或者其他字符串则不展示
    pageSizes: {
      type: [String, Array],
      default: () => [10, 30, 50],
    },
    // 每页条数
    pageSize: {
      type: Number,
      default: 10,
    },
  },
  computed: {
    // 是否展示页码选择器
    showPageSizes() {
      return Array.isArray(this.pageSizes);
    },
    // 当前页码
    vbwPageNum: {
      get() {
        return this.pageNum;
      },
      set(val) {
        this.$emit("update:pageNum", val);
      },
    },
    // 当前页大小
    vbwPageSize: {
      get() {
        return this.pageSize;
      },
      set(val) {
        this.$emit("update:pageSize", val);
      },
    },
    // 最大页数
    maxPageNum() {
      return Math.ceil(this.total / this.vbwPageSize);
    },
  },
  methods: {
    /**
     * 每页条数改变
     * @param val
     */
    onSizeChange(val) {
      // 如果改变了每页大小，则回到第一页
      this.change(1, val);
    },
    /**
     * 当前页码改变
     * @param val
     */
    onCurrentChange(val) {
      this.change(val);
    },
    /**
     * 跳转页码改变
     * @param currentValue
     */
    onJumpChange(currentValue) {
      this.change(currentValue);
    },
    /**
     * 改变页码
     * @param pageNum 当前页码
     * @param pageSize 每页条数
     */
    change(pageNum, pageSize = this.vbwPageSize) {
      /**
       * 为什么没有设置vbwPageSize
       * 因为el-select组件已经双向绑定了，所以不需要设置
       */
      this.vbwPageNum = pageNum || -1;
      this.$emit("change", {
        pageNum: pageNum || 1,
        pageSize,
      });
    },
  },
};
</script>

<style scoped lang="scss">
$primary-color: #2d68f6;
$text-color: #000000d9;

.vbw-pagination-flex__item {
  display: flex;
  align-items: center;
}
.vbw-pagination {
  @extend .vbw-pagination-flex__item;
  justify-content: space-between;
  .total {
    font-weight: 400;
    font-size: 14px;
    color: $text-color;
    .number {
      margin: 0 4px;
    }
  }
  .right {
    @extend .vbw-pagination-flex__item;
    .select,
    .jump {
      @extend .vbw-pagination-flex__item;
    }
    .select {
      > span {
        font-weight: 400;
        font-size: 14px;
        color: $text-color;
        line-height: 22px;
      }
      ::v-deep {
        .el-select {
          margin: 0 6px;
          width: 60px;
          user-select: none;
          caret-color: transparent;
          .el-input {
            width: 100%;
            .el-input__inner {
              padding-left: 8px;
              padding-right: 0;
              width: 100%;
            }
          }
        }
      }
    }
    ::v-deep {
      .el-pagination {
        display: flex;
        padding: 0 16px;
        &.is-background .btn-next,
        &.is-background .btn-prev,
        &.is-background .el-pager li {
          height: 32px;
          background: #ffffff;
          border: 1px solid #d9d9d9;
          border-radius: 2px;
          padding: 0 12px;
          &:not(.disabled, .active, [disabled]):hover {
            color: $primary-color;
          }
        }
        .el-pager {
          display: flex;
          li.number {
            @extend .vbw-pagination-flex__item;
            justify-content: center;
          }
          li.active {
            height: 32px;
            background: $primary-color;
            border-radius: 2px;
            border: none;
            padding: 0 12px;
            box-sizing: border-box;
          }
        }
      }
    }
    .jump {
      > span {
        font-weight: 400;
        font-size: 14px;
        color: $text-color;
      }
      ::v-deep {
        .el-input-number {
          margin: 0 8px;
          width: 48px;
          .el-input {
            width: 100%;
            .el-input__inner {
              width: 100%;
              padding-left: 12px;
              text-align: left;
            }
          }
        }
      }
    }
  }
}
</style>
