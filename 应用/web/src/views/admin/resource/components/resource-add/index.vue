<template>
  <div>
    <vbw-dialog
      title="下发资源包"
      :visible="visible"
      @cancel="visible = false"
      @confirm="onCheckUsername"
      width="940px"
    >
      <el-form
        :model="form"
        :rules="formRules"
        ref="formRef"
        label-position="top"
      >
        <el-form-item
          label="手机号码"
          prop="username"
        >
          <el-input
            v-model.trim="form.username"
            placeholder="请输入接收企业手机号码"
            maxlength="11"
            clearable
          />
        </el-form-item>
        <!-- 下发资源包 -->
        <el-table
          :cellStyle="{ padding: '0 8px' }"
          :header-cell-style="{ background: '#E4E4E4' }"
          :data="form.resources"
          height="304px"
          border
        >
          <el-table-column
            type="index"
            label="序号"
            width="60"
            align="center"
          />
          <el-table-column
            prop="resourceType"
            align="center"
            label="类型"
            width="142"
          >
            <template #default="{ row, $index, column }">
              <el-form-item
                :prop="'resources.' + $index + '.' + column.property"
                :rules="{
                  required: true,
                  message: '请选择类型',
                  trigger: ['blur', 'change'],
                }"
              >
                <el-select
                  v-model="row[column.property]"
                  placeholder="类型"
                  @change="onResourceTypeChange(row)"
                >
                  <el-option
                    v-for="(item, index) in resourceType"
                    :key="index"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </el-form-item>
            </template>
          </el-table-column>
          <el-table-column
            prop="recordDays"
            align="center"
            label="云存周期/场景"
            width="200"
          >
            <template #default="{ row, $index }">
              <el-form-item
                :prop="getResourceProp($index, row)"
                :rules="getResourceRules(row)"
              >
                <template v-if="row.resourceType === '1'">
                  <el-select
                    v-model="row.recordDays"
                    placeholder="云存周期"
                  >
                    <el-option
                      v-for="(item, index) in commonInfo.cloudDays"
                      :key="index"
                      :label="`${item}天`"
                      :value="item"
                    />
                  </el-select>
                </template>
                <template v-else-if="row.resourceType === '2'">
                  <el-select
                    v-model="row.typeValue"
                    placeholder="算法场景"
                  >
                    <el-option
                      v-for="item in filterScenes"
                      :key="item.id"
                      :label="item.name"
                      :value="item.id"
                    />
                  </el-select>
                </template>
                <template v-else>
                  -
                </template>
              </el-form-item>
            </template>
          </el-table-column>
          <el-table-column
            prop="num"
            label="数量"
            width="124"
            align="center"
          >
            <template #default="{ row, $index, column }">
              <el-form-item
                :prop="'resources.' + $index + '.' + column.property"
                :rules="{
                  required: true,
                  message: '请输入数量',
                  trigger: ['blur', 'change'],
                }"
              >
                <el-input-number
                  controls-position="right"
                  v-model="row[column.property]"
                  :min="1"
                  :max="9999"
                  :precision="0"
                  step-strictly
                  :step="1"
                />
              </el-form-item>
            </template>
          </el-table-column>
          <el-table-column
            prop="date"
            label="生效日期"
            align="center"
            width="280"
          >
            <template #default="{ row, $index, column }">
              <div class="date-cell">
                <el-form-item
                  :prop="'resources.' + $index + '.' + column.property"
                  :rules="{
                    required: true,
                    message: '请选择生效日期',
                    trigger: ['blur', 'change'],
                  }"
                >
                  <el-date-picker
                    v-model="row[column.property]"
                    range-separator="至"
                    start-placeholder="开始日期"
                    end-placeholder="结束日期"
                    type="daterange"
                    placeholder="选择日期"
                    value-format="yyyy-MM-dd"
                    :clearable="false"
                  />
                </el-form-item>
                <el-button
                  v-if="$index > 0"
                  type="text"
                  @click="copyPrevDate($index)"
                >
                  同上
                </el-button>
              </div>
            </template>
          </el-table-column>
          <el-table-column
            label="操作"
            width="80"
            align="center"
          >
            <template #default="{ $index }">
              <el-button
                type="text"
                :disabled="form.resources.length <= 1"
                @click="form.resources.splice($index, 1)"
              >
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-form-item style="text-align: center; margin-top: 20px;">
          <el-button
            type="primary"
            @click="onAdd"
          >
            新增资源包
          </el-button>
        </el-form-item>
      </el-form>
    </vbw-dialog>
    <vbw-dialog
      title="提示"
      :visible="isAgainVisible"
      @cancel="isAgainVisible = false"
      @confirm="onConfirm"
    >
      该账号未注册，确认下发资源包后自动开通账号。
    </vbw-dialog>
  </div>
</template>

<script>
import { regEx } from "@/utils/constant";
import { deepClone } from "@/utils/common";
import { addResourcePackage, getResourceInfoDict, judgeUserExist } from "@/api/admin/resource";

export default {
  name: "AdminResourceAdd",
  data() {
    return {
      // 弹窗是否显示
      visible: false,
      // 二次确认是否显示
      isAgainVisible: false,
      // form表单
      form: {
        username: "",
        // 避免必填字段报错
        outResource: "-",
        resources: [
          {
            // 类型，默认云存储
            resourceType: "1",
            // 云存周期
            recordDays: "",
            // 场景
            typeValue: "",
            // 数量
            num: 0,
            // 开始日期
            startDate: "",
            // 结束日期
            endDate: "",
          },
        ],
      },
      // 字典信息
      commonInfo: {
        cloudDays: [],
        scenes: [],        
      },
      resourceType:[
        {
          label: '云存储',
          value: '1'
        },
        {
          label: 'AI算法',
          value: '2'
        },
        {
          label: '平台推送',
          value: '3'
        }
      ],
      // 表单验证
      formRules: {
        username: [
          { required: true, message: "请输入用户账号", trigger: ["blur", "change"] },
          {
            pattern: regEx.phone,
            message: "请输入正确的手机号",
            trigger: ["blur", "change"],
          },
        ],
        outResource: [{ required: true }],
        num: [{ required: true, message: "请输入资源包数量", trigger: ["blur", "change"] }],
        effectiveDate: [{ required: true, message: "请选择资源包生效日期", trigger: ["blur", "change"] }],
      },

      // 新增资源包
      addResourcePackageLoading: false,
    };
  },
  computed: {
    filterScenes() {
      return (this.commonInfo.scenes || []).filter(item => item.name !== '无');
    }
  },
  methods: {
    /**
     * 获取资源包信息
     */
    getResourceInfoDict() {
      getResourceInfoDict().then((res) => {
        this.commonInfo = res.data;
      });
    },
    /**
     * 打开弹窗，供外调用
     */
    openDialog() {
      this.visible = true;
      this.getResourceInfoDict();
    },
    /**
     * 校验手机号或者用户名是否存在
     */
    onCheckUsername() {
      if (this.addResourcePackageLoading) {
        this.$message.warning("正在添加资源包");
        return;
      }

      this.$refs.formRef.validate((valid) => {
        if (valid) {
          this.addResourcePackageLoading = true;
          judgeUserExist(this.form.username)
            .then((res) => {
              if (res.data) {
                this.onConfirm();
              } else {
                this.isAgainVisible = true;
                this.addResourcePackageLoading = false;
              }
            })
            .catch((e) => {
              this.addResourcePackageLoading = false;
              console.log(e);
            });
        }
      });
    },
    /**
     * 确认
     */
    onConfirm() {
      this.$refs.formRef.validate((valid) => {
        if (valid) {
          const submitData = deepClone(this.form);
          delete submitData.outResource;
          // 对时间进行处理 date -> startDate与endDate
          submitData.resources?.forEach((item) => {
            if (item.date?.length) {
              item.startDate = item.date[0];
              item.endDate = item.date[1];
            }
            delete item.date;
            if (item.resourceType === "1") {
              const noneScene = this.commonInfo.scenes.find(
                (scene) => scene.name === "无"
              );
              if (noneScene) {
                item.typeValue = noneScene.id;
              }
            } else if (item.resourceType === "2") {
              item.recordDays = "0";
            }
          });

          addResourcePackage(submitData)
            .then((res) => {
              this.isAgainVisible = false;
              this.visible = false;
              this.$emit("confirm");
              this.$message.success(res.data);
            })
            .finally(() => {
              this.addResourcePackageLoading = false;
            });
        }
      });
    },
    /**
     * 添加
     */
    onAdd() {
      const resourcesItem = this.$options.data().form.resources[0];
      this.form.resources.push(resourcesItem);
    },
    onResourceTypeChange(row) {
      if (row.resourceType === "1") {
        row.typeValue = "";
      } else if (row.resourceType === "2") {
        row.recordDays = "";
      } else {
        row.recordDays = "";
        row.typeValue = "";
      }
    },
    getResourceProp(index, row) {
      if (row.resourceType === "1") {
        return `resources.${index}.recordDays`;
      }
      if (row.resourceType === "2") {
        return `resources.${index}.typeValue`;
      }
      return "";
    },
    getResourceRules(row) {
      if (row.resourceType === "1") {
        return {
          required: true,
          message: "请选择云存周期",
          trigger: ["blur", "change"],
        };
      }
      if (row.resourceType === "2") {
        return {
          required: true,
          message: "请选择算法场景",
          trigger: ["blur", "change"],
        };
      }
      return [];
    },
    copyPrevDate(index) {
      const prev = this.form.resources[index - 1];
      const curr = this.form.resources[index];
      if (prev && prev.date && prev.date.length) {
        this.$set(curr, "date", [...prev.date]);
      }
    },
  },
  watch: {
    visible: {
      handler() {
        this.form = this.$options.data().form;
        this.$nextTick(() => {
          this.$refs.formRef.clearValidate();
        });
      },
    },
  },
  created() {},
};
</script>
<style scoped lang="scss">
::v-deep {
  .el-form {
    &-item {
      width: 100%;
      &__content {
        .el-input-number,
        .el-input,
        .el-input__inner {
          width: 100%;
        }
      }
    }
    .el-table {
      .el-table__header {
        .el-table__cell {
          .cell {
            display: flex;
            align-items: center;
            justify-content: center;
            color: #000000d9;
            &:after {
              content: "*";
              display: table;
              color: red;
            }
          }
        }
      }
      .el-table__body {
        .cell {
          padding: 16px 0;
        }
        .date-cell {
          display: flex;
          align-items: center;
          justify-content: center;
        }
      }
      .el-form-item {
        margin-bottom: 0;
        .el-input-number {
          .el-input__inner {
            text-align: left;
          }
        }
      }
    }
  }
}
</style>
