<template>
  <div class="warning">
    <vbw-box
      is-form
      class="warn-search"
    >
      <el-form
        :model="form"
        ref="form"
        inline
        label-suffix=":"
      >
        <el-form-item
          label="设备名称"
          prop="equipmentName"
          class="form-item"
        >
          <el-input
            maxlength="20"
            placeholder="请输入设备名称"
            v-model="form.equipmentName"
            :clearable="true"
          />
        </el-form-item>
        <el-form-item
          label="预警类型"
          prop="algorithmId"
          class="form-item"
        >
          <el-select
            placeholder="请选择预警类型"
            v-model="form.algorithmId"
            clearable
          >
            <el-option
              v-for="item in deviceTypeList"
              :label="item.algorithmName"
              :value="item.id"
              :key="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item
          label="预警日期"
          prop="warnTime"
          class="form-item"
        >
          <el-date-picker
            v-model="form.warnTime"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="yyyy-MM-dd"
            :picker-options="pickerOptions"
            clearable
          />
        </el-form-item>
        <el-form-item class="form-item-button">
          <el-button @click="onReset">重置</el-button>
          <el-button
            type="primary"
            @click="onSearch"
          >
            查询
          </el-button>
        </el-form-item>
      </el-form>
    </vbw-box>
    <vbw-box
      is-margin
      class="warn-box"
    >
      <div class="warn-title">
        <vbw-title title="告警消息" />
        <div class="warn-title-button">
          <el-button @click="onSelect">{{ selectAll ? "取消全选" : "全选" }}</el-button>
          <el-tooltip
            effect="dark"
            content="预警信息仅可在平台保存半年，可导出到本地保存"
            placement="bottom"
          >
            <el-button
              type="primary"
              @click="onExport"
              :disabled="isExport"
            >
              导出
              <img
                src="@/assets/images/user/warning/note.png"
                alt="note"
                class="note"
              />
            </el-button>
          </el-tooltip>
        </div>
      </div>
      <div class="warn-content">
        <div
          class="warn-card"
          v-for="(item, index) in warnList"
          :key="index"
        >
          <img
            :src="item.choice ? IMAGE_CHOICE : IMAGE_UN_CHOICE"
            class="warn-card-choice"
            @click="onChoice(index)"
            alt="choice"
          />
          <img
            :src="item.imageUrl"
            alt="choice"
            class="warn-card-img"
            @click="onDetail(item)"
          />
          <div class="warn-card-text">
            <div class="warn-card-text-title">{{ item.algorithmName }}</div>
            <div class="warn-card-text-content">{{ item.alarmTime }}</div>
          </div>
          <div class="warn-card-name">
            {{ item.equipmentName }}
          </div>
        </div>
      </div>
      <vbw-pagination
        :page-size.sync="page.pageSize"
        :page-num.sync="page.pageNum"
        pageSizes=""
        :total="total"
        @change="onPaginationChange"
        class="pagination"
      />
    </vbw-box>
    <vbw-dialog
      :visible="detailDialog"
      title="详情"
      @cancel="onCancel"
      confirmText=""
    >
      <div class="detail-content">
        <el-form>
          <el-form-item
            label="预警名称"
            class="form-item"
          >
            <el-input
              v-model="detailForm.algorithmName"
              disabled
            />
          </el-form-item>
          <el-form-item
            label="设备名称"
            class="form-item"
          >
            <el-input
              v-model="detailForm.equipmentName"
              disabled
            />
          </el-form-item>
          <el-form-item
            label="预警图片"
            class="form-item"
          >
            <el-image
              :src="detailForm.imageUrl"
              :preview-src-list="[detailForm.imageUrl]"
              class="detail-img"
            />
          </el-form-item>
        </el-form>
        <div class="warn-button">
          <el-popconfirm
            title="您确定要上报吗？"
            @confirm="onReport(detailForm.id)"
          >
            <template #reference>
              <el-tooltip
                effect="dark"
                content="点击上报识别有误数据"
                placement="bottom"
              >
                <el-button type="text">
                  <div class="warn-button-text">
                    <img
                      src="@/assets/images/user/warning/tips.png"
                      alt="icon"
                      class="warn-button-img"
                    />
                    识别有误
                  </div>
                </el-button>
              </el-tooltip>
            </template>
          </el-popconfirm>
        </div>
      </div>
    </vbw-dialog>
  </div>
</template>

<script>
import JSZip from "jszip";
import FileSaver from "file-saver";
import { getWarnList, getWarnTypeList, misReport } from "@/api/user/warning";
import axios from "axios";
import { formatTime } from "@/utils/common";
export default {
  name: "UserWarning",
  data() {
    return {
      form: {
        equipmentName: "",
        algorithmId: "",
        warnTime: [],
      },
      // 搜索表单数据
      searchForm: {},
      // 分页数据
      page: {
        pageNum: 1,
        pageSize: 15,
      },
      deviceTypeList: [],
      // 来电时间选择器配置
      pickerOptions: {
        disabledDate(time) {
          let now = new Date();
          now.setMonth(now.getMonth() - 6);

          return time.getTime() > Date.now() || time.getTime() < now.getTime();
        },
      },
      // 告警列表
      warnList: [],
      // 告警总数
      total: 0,
      // 详情弹窗
      detailDialog: false,
      // 详情弹窗数据
      detailForm: {},
      // 图片数据
      imgDataUrl: [],
      // 选择图标
      IMAGE_CHOICE: require("@/assets/images/user/warning/choice.png"),
      IMAGE_UN_CHOICE: require("@/assets/images/user/warning/un_choice.png"),
    };
  },
  created() {
    // 获取预警类型列表
    this.getWarnTypeList();
    // 获取告警列表
    this.getList();
  },
  computed: {
    // 全选状态
    selectAll() {
      return this.warnList.every((item) => item.choice);
    },

    // 导出按钮是否禁用
    isExport() {
      return !this.warnList.some((item) => item.choice);
    },
  },
  methods: {
    /**
     * 重置
     */
    onReset() {
      // 表单重置
      this.$refs.form.resetFields();
      // 重新获取列表
      this.onSearch();
    },
    /**
     * 搜索
     */
    onSearch() {
      this.page.pageNum = 1;
      this.searchForm = { ...this.form };
      this.getList();
    },
    /**
     * 获取预警类型列表
     */
    getWarnTypeList() {
      getWarnTypeList().then((res) => {
        this.deviceTypeList = res.data;
      });
    },
    /**
     * 获取列表
     */
    getList() {
      const params = {
        ...this.page,
        ...this.searchForm,
      };
      // 预警类型不选择时，赋值0，表示全部类型
      if (!params.algorithmId) {
        params.algorithmId = 0;
      }
      if (!params.equipmentName) {
        delete params.equipmentName;
      }
      const { warnTime } = params;
      if (warnTime && warnTime.length === 2) {
        params.startTime = warnTime[0] + " 00:00:00";
        params.endTime = warnTime[1] + " 23:59:59";
      }
      delete params.warnTime;
      // 获取预警列表
      getWarnList(params).then((res) => {
        this.warnList = res.data.records.map((item) => {
          return {
            ...item,
            choice: false,
          };
        });
        this.total = res.data.total;
      });
    },
    /**
     * 选择按钮
     */
    onChoice(index) {
      this.warnList[index].choice = !this.warnList[index].choice;
    },
    /**
     * 全选
     */
    onSelect() {
      // 因为selectAll是计算属性，所以不能直接修改warnList，只能通过先取值，再循环取反
      const selectAll = this.selectAll;
      this.warnList.forEach((item) => {
        item.choice = !selectAll;
      });
    },
    /**
     * 详情
     */
    onDetail(item) {
      this.detailDialog = true;
      this.detailForm = item;
    },
    /**
     * 取消
     */
    onCancel() {
      this.detailDialog = false;
      this.detailForm = {};
    },
    /**
     * 上报错误信息
     */
    onReport(id) {
      misReport({ aiAlarmInfoId: id }).then(() => {
        this.$message.success("上报成功");
        // 关闭详情弹窗
        this.detailDialog = false;
        // 重新获取列表
        this.getList();
      });
    },
    /**
     * 通过url 转为blob格式的数据
     */
    getImgArrayBuffer(url) {
      return new Promise((resolve, reject) => {
        axios({
          url: url,
          method: "get",
          responseType: "blob",
        })
          .then((res) => {
            resolve(res);
          })
          .catch((err) => {
            reject(err);
          });
      });
    },
    /**
     * 批量下载
     */
    batchDownload() {
      const zip = new JSZip();
      const promise = this.imgDataUrl.map((item) => {
        return this.getImgArrayBuffer(item.path).then((res) => {
          // 下载文件, 并存成ArrayBuffer对象(blob) 逐个添加文件
          zip.file(item.name, res.data, { binary: true });
        });
      });

      Promise.all(promise).then(() => {
        zip.generateAsync({ type: "blob" }).then((content) => {
          // 生成二进制流 利用file-saver保存文件  自定义文件名
          FileSaver.saveAs(content, formatTime(new Date(), "yyyyMMddHHmmss"));
        });
      });
    },

    /**
     * 导出
     */
    onExport() {
      this.imgDataUrl = this.warnList
        .filter((item) => item.choice)
        .map((item) => {
          return {
            name: `${item.algorithmName}-${item.equipmentName}-${this.getFormatTime(item.alarmTime)}.jpg`,
            path: item.imageUrl,
          };
        });
      this.batchDownload();
    },
    /**
     * 时间格式化
     */
    getFormatTime(time) {
      return formatTime(time, "yyyyMMddHHmmss");
    },
    /**
     * 分页改变
     */
    onPaginationChange() {
      this.getList();
    },
  },
};
</script>

<style scoped lang="scss">
.warning {
  width: 100%;
  height: 100%;

  .warn-search {
    .el-form {
      overflow: hidden;
      .el-form-item:not(:last-child) {
        margin-right: 22px;
      }
      > :last-child {
        float: right;
        margin-right: 0;
      }
    }
  }

  .warn-box {
    height: 904px;
    position: relative;
    .warn-title {
      display: flex;
      &-button {
        margin-left: auto;
        margin-right: 8px;
        .note {
          width: 12px;
          height: 12px;
        }
      }
    }

    .warn-content {
      display: flex;
      flex-wrap: wrap;
      padding-top: 16px;
      width: 100%;
      .warn-card {
        width: 352px;
        height: 240px;
        background: #f2f5f9;
        border-radius: 3.6px;
        margin-bottom: 16px;
        position: relative;
        margin-right: calc((100% - 352px * 5) / 4);
        &-choice {
          width: 26px;
          height: 26px;
          position: absolute;
          top: 24px;
          right: 24px;
          cursor: pointer;
        }
        &-img {
          width: 328px;
          height: 156px;
          border-radius: 3.6px;
          margin: 12px 12px 0 12px;
        }
        &-text {
          display: flex;
          justify-content: space-between;
          margin: 0 10px;
          &-title {
            font-family: PingFangSC-Medium;
            font-weight: 500;
            font-size: 16px;
            color: #2d68f6;
          }
          &-content {
            font-weight: 400;
            font-size: 16px;
            color: #000000d9;
          }
        }
        &-name {
          margin: 8px 10px;
          font-weight: 400;
          font-size: 16px;
          color: #000000d9;
        }
      }
      // 每行最后一个元素不加右边距
      > :nth-child(5n) {
        margin-right: 0;
      }
    }
    .vbw-pagination {
      position: absolute;
      bottom: 28px;
      left: 16px;
      right: 16px;
    }
  }
  .detail-content {
    width: 438px;
    ::v-deep .el-input__inner {
      width: 348px;
    }
    .detail-img {
      width: 348px;
      height: 187px;
    }
    .warn-button {
      display: flex;
      justify-content: right;
      margin-right: 24px;
      &-text {
        display: flex;
        align-items: center;
        font-weight: 400;
        font-size: 14px;
        color: #0043e2;
      }
      &-img {
        width: 16px;
        height: 16px;
        margin-right: 4px;
      }
    }
  }
}
</style>
