<template>
  <div class="inspection-configuration">
    <vbw-box>
      <div class="template-header">
        <vbw-title title="点检配置" />
        <el-button
          type="primary"
          @click="openTemplateDialog()"
          class="add-btn"
        >
          + 新建模板
        </el-button>
      </div>
      <div class="template-list">
        <div
          v-for="template in templateList"
          :key="template.id"
          class="template-card"
          :class="{ active: selectedTemplate?.id === template.id }"
          @click="onSelectTemplate(template)"
        >
          <div class="template-card__header">
            <span class="template-card__name">{{ template.name }}</span>
            <el-tag
              v-if="template.isCurrent"
              type="success"
              size="mini"
            >
              当前使用
            </el-tag>
          </div>
          <div class="template-card__info">
            <div class="info-item">
              <span class="label">适用行业：</span>
              <span class="value">{{ template.industry }}</span>
            </div>
            <div class="info-item">
              <span class="label">点检项：</span>
              <span class="value">共{{ template.totalItems }}项</span>
            </div>
            <div class="info-item">
              <span class="label">分类：</span>
              <span class="value">{{ template.categories.join('、') }}</span>
            </div>
          </div>
          <div class="template-card__actions">
            <el-button
              type="primary"
              @click.stop="onSetCurrent(template)"
            >
              设为当前
            </el-button>
            <el-button
              @click.stop="openTemplateDialog(template)"
            >
              编辑
            </el-button>
            <el-button
              @click.stop="onDeleteTemplate(template)"
            >
              删除
            </el-button>
          </div>
        </div>
      </div>
    </vbw-box>

    <vbw-box is-margin v-if="selectedTemplate">
      <div class="category-section">
        <div class="category-header">
          <vbw-title :title="'分类列表-' + selectedTemplate.name" />
          <el-button
            type="primary"
            @click="openCategoryDialog()"
            class="add-btn"
          >
            + 新建分类
          </el-button>
        </div>

        <div
          v-for="category in categoryList"
          :key="category.id"
          class="category-block"
        >
          <div class="category-block__header">
            <span class="category-block__name">{{ category.name }}</span>
            <span class="category-block__count">（共{{ category.items.length }}项）</span>
            <div class="category-block__actions">
              <el-button
                @click="openCategoryDialog(category)"
              >
                编辑
              </el-button>
              <el-button
                @click="onDeleteCategory(category)"
              >
                删除
              </el-button>
              <el-button
                type="primary"
                @click="openItemDialog(category.id)"
              >
                添加点检项
              </el-button>
            </div>
          </div>

          <el-table
            :data="category.items"
            border
            class="item-table"
          >
            <el-table-column
              prop="name"
              label="点检项名称"
              min-width="180"
            />
            <el-table-column
              prop="standard"
              label="检查标准"
              min-width="300"
              show-overflow-tooltip
            />
            <el-table-column
              label="操作"
              width="150"
              fixed="right"
            >
              <template #default="scope">
                <el-button
                  type="text"
                  size="small"
                  @click="openItemDialog(category.id, scope.row)"
                >
                  编辑
                </el-button>
                <el-button
                  type="text"
                  size="small"
                  @click="onDeleteItem(category.id, scope.row)"
                >
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="category-block__footer">
           
          </div>
        </div>
      </div>
    </vbw-box>

    <vbw-empty v-else />
    <!-- 模板弹窗 -->
    <template-dialog
      ref="templateDialogRef"
      @save="onSaveTemplate"
    />
    <!-- 分类弹窗 -->
    <category-dialog
      ref="categoryDialogRef"
      @save="onSaveCategory"
    />
    <!-- 点检项弹窗 -->
    <item-dialog
      ref="itemDialogRef"
      @save="onSaveItem"
    />
  </div>
</template>

<script>
import TemplateDialog from "./components/template-dialog.vue";
import CategoryDialog from "./components/category-dialog.vue";
import ItemDialog from "./components/item-dialog.vue";
import { debounce } from "@/utils/common";
import {
  getTemplateList,
  addTemplate,
  updateTemplate,
  deleteTemplate,
  setCurrentTemplate,
  addCategory,
  updateCategory,
  deleteCategory,
  addItem,
  updateItem,
  deleteItem,
} from "@/api/user/inspection-configuration";

export default {
  name: "InspectionConfiguration",
  components: {
    TemplateDialog,
    CategoryDialog,
    ItemDialog,
  },
  data() {
    return {
      templateList: [],
      categoryList: [],
      selectedTemplate: null,
    };
  },
  created() {
    this.onSaveTemplate = debounce(this._onSaveTemplate.bind(this), 500);
    this.onSaveCategory = debounce(this._onSaveCategory.bind(this), 500);
    this.onSaveItem = debounce(this._onSaveItem.bind(this), 500);
  },
  mounted() {
    this.loadTemplateList();
  },
  watch: {
    // 监听身份切换，重新请求数据
    "$store.state.user.selectedOwnerId"() {
      // 先清空旧企业数据，避免空数据时仍显示旧内容
      this.templateList = [];
      this.selectedTemplate = null;
      this.categoryList = [];
      this.loadTemplateList();
    },
  },
  methods: {
    loadTemplateList() {
      const currentSelectedId = this.selectedTemplate?.id;
      return getTemplateList()
        .then((res) => {
          if (res && (res.code === 0 || res.code === 200 || res.success)) {
            const data = res.data || [];
            this.templateList = data.map((template) => {
              const categories = template.categories || [];
              return {
                id: template.id,
                name: template.name,
                industry: template.industry,
                categoryCount: categories.length,
                totalItems: categories.reduce((sum, cat) => sum + (cat.items?.length || 0), 0),
                categories: categories.map((cat) => cat.name),
                isCurrent: template.isCurrent,
                categoriesData: template.categories,
              };
            });
            let templateToSelect = null;
            if (currentSelectedId) {
              templateToSelect = this.templateList.find((t) => t.id === currentSelectedId);
            }
            if (!templateToSelect) {
              templateToSelect = this.templateList.find((t) => t.isCurrent);
            }
            if (!templateToSelect && this.templateList.length > 0) {
              templateToSelect = this.templateList[0];
            }
            if (templateToSelect) {
              this.selectedTemplate = templateToSelect;
              this.loadCategoryData(templateToSelect.id);
            } else {
              // 列表为空时清空选中状态，避免残留旧企业数据
              this.selectedTemplate = null;
              this.categoryList = [];
            }
          }
        })
        .catch((error) => {
          console.error("加载模板列表失败:", error);
        });
    },
    /**
     * @description: 加载分类数据
     * @param {*} templateId
     * @return {*}
     */    
    loadCategoryData(templateId) {
      const template = this.templateList.find((t) => t.id === templateId);
      if (template) {
        this.categoryList = template.categoriesData || [];
      } else {
        this.categoryList = [];
      }
    },

    onSelectTemplate(template) {
      this.selectedTemplate = template;
      this.loadCategoryData(template.id);
    },

    openTemplateDialog(template = null) {
      this.$refs.templateDialogRef.open(template);
    },

    _onSaveTemplate(data) {
      const requestData = { ...data };
      delete requestData.isEdit;

      let apiFn;
      if (data.isEdit) {
        apiFn = updateTemplate(requestData);
      } else {
        apiFn = addTemplate(requestData);
      }

      apiFn
        .then((res) => {
          if (res && (res.code === 0 || res.code === 200 || res.success)) {
            this.$message.success(data.isEdit ? "修改成功" : "新建成功");
            this.$refs.templateDialogRef.dialogVisible = false;
            this.loadTemplateList();
          } else {
            this.$message.error(res.message || "操作失败");
          }
        })
        .catch(() => {
          this.$message.error("操作失败");
        });
    },

    onSetCurrent(template) {
      setCurrentTemplate({ id: template.id })
        .then((res) => {
          if (res && (res.code === 0 || res.code === 200 || res.success)) {
            this.$message.success("设置成功");
            this.loadTemplateList();
          } else {
            this.$message.error(res.message || "操作失败");
          }
        })
        .catch(() => {
          this.$message.error("操作失败");
        });
    },

    onDeleteTemplate(template) {
      if (template.isCurrent) {
        this.$message.error("当前使用模板无法删除，请先切换其他模板为当前");
        return;
      }
      this.$confirm("确定删除该模板吗？分类和点检项也会被删除", "提示", {
        type: "warning",
      })
        .then(() => {
          return deleteTemplate({ id: template.id });
        })
        .then((res) => {
          if (res && (res.code === 0 || res.code === 200 || res.success)) {
            this.$message.success("删除成功");
            this.loadTemplateList();
          } else {
            this.$message.error(res.message || "删除失败");
          }
        })
        .catch((res) => {
          this.$message.error(res.message);
        });
    },

    openCategoryDialog(category = null) {
      this.$refs.categoryDialogRef.open(category, this.selectedTemplate.id);
    },

    _onSaveCategory(data) {
      const requestData = { ...data, templateId: this.selectedTemplate.id };
      delete requestData.isEdit;

      let apiFn;
      if (data.isEdit) {
        apiFn = updateCategory(requestData);
      } else {
        apiFn = addCategory(requestData);
      }

      apiFn
        .then((res) => {
          if (res && (res.code === 0 || res.code === 200 || res.success)) {
            this.$message.success(data.isEdit ? "修改成功" : "新建成功");
            this.$refs.categoryDialogRef.dialogVisible = false;
            const currentId = this.selectedTemplate.id;
            this.loadTemplateList().then(() => {
              const template = this.templateList.find((t) => t.id === currentId);
              if (template) {
                this.selectedTemplate = template;
                this.loadCategoryData(currentId);
              }
            });
          } else {
            this.$message.error(res.message || "操作失败");
          }
        })
        .catch(() => {
          this.$message.error("操作失败");
        });
    },

    onDeleteCategory(category) {
      this.$confirm("确定删除该分类吗？分类下的点检项也会被删除", "提示", {
        type: "warning",
      })
        .then(() => {
          return deleteCategory({ id: category.id });
        })
        .then((res) => {
          if (res && (res.code === 0 || res.code === 200 || res.success)) {
            this.$message.success("删除成功");
            this.loadTemplateList();
          } else {
            this.$message.error(res.message || "删除失败");
          }
        })
        .catch(() => {});
    },

    openItemDialog(categoryId, item = null) {
      this.$refs.itemDialogRef.open(categoryId, item);
    },

    _onSaveItem(data) {
      const requestData = { ...data };
      delete requestData.isEdit;

      let apiFn;
      if (data.isEdit) {
        apiFn = updateItem(requestData);
      } else {
        apiFn = addItem(requestData);
      }

      apiFn
        .then((res) => {
          if (res && (res.code === 0 || res.code === 200 || res.success)) {
            this.$message.success(data.isEdit ? "修改成功" : "新建成功");
            this.$refs.itemDialogRef.dialogVisible = false;
            const currentId = this.selectedTemplate.id;
            this.loadTemplateList().then(() => {
              const template = this.templateList.find((t) => t.id === currentId);
              if (template) {
                this.selectedTemplate = template;
                this.loadCategoryData(currentId);
              }
            });
          } else {
            this.$message.error(res.message || "操作失败");
          }
        })
        .catch(() => {
          this.$message.error("操作失败");
        });
    },

    onDeleteItem(categoryId, item) {
      this.$confirm("确定删除该点检项吗？", "提示", {
        type: "warning",
      })
        .then(() => {
          return deleteItem({ id: item.id });
        })
        .then((res) => {
          if (res && (res.code === 0 || res.code === 200 || res.success)) {
            this.$message.success("删除成功");
            this.loadTemplateList();
          } else {
            this.$message.error(res.message || "删除失败");
          }
        })
        .catch(() => {});
    },
  },
};
</script>

<style scoped lang="scss">
.inspection-configuration {
  height: 100%;
  // padding: 24px;
  // background: #f5f7fa;
}

.template-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.add-btn {
  margin-right: 0;
}

.template-list {
  display: flex;
  flex-wrap: wrap;
  gap: 24px;
}

.template-card {
  width: calc(25% - 18px);
  padding: 20px;
  padding-top: 32px;
  transition: all 0.3s;
  background-image: linear-gradient(180deg, #E6EFF3 0%, #FFFFFF 34%);
  border: 1.5px solid #E5EEF3;
  border-radius: 8.59px;
  position: relative;

  &::before {
    content: "";
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 12px;
    background: #CFDEE5;
    border-radius: 8.59px 8.59px 0 0;
  }

  &:hover {
    background-image: linear-gradient(180deg, #E4EEFF 0%, #FFFFFF 34%);
    border: 1.5px solid #BBC8F3;
    border-radius: 8.59px;
    box-shadow: 0 2px 8px rgba(45, 104, 246, 0.15);
  }

  &.active {
    background-image: linear-gradient(180deg, #E4EEFF 0%, #FFFFFF 34%);
    border: 1.5px solid #BBC8F3;
    border-radius: 8.59px;
    &::before {
      content: "";
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      height: 12px;
      background: #114FFE;
  }
  }

  &__header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;
  }

  &__name {
    font-size: 16px;
    font-weight: 600;
    color: #000000d9;
  }

  &__info {
    margin-bottom: 16px;
  }

  .info-item {
    display: flex;
    margin-bottom: 8px;
    font-family: PingFangSC-Regular;
    font-weight: 400;
    font-size: 14px;
    color: #000000d9;
    line-height: 22px;
    .label {
      min-width: 80px;
    }

    .value {
      flex: 1;
    }
  }

  &__actions {
    display: flex;
    gap: 8px;
    justify-content: flex-start;
  }
}

.category-section {
  &__header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 24px;
  }
}

.category-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.category-block {
  background: #fafbfc;
  border-radius: 8px;
  padding: 20px;
  margin-bottom: 24px;

  &__header {
    display: flex;
    align-items: center;
    margin-bottom: 16px;
    padding-bottom: 12px;
    border-bottom: 1px solid #e7eaf1;
  }

  &__name {
    font-family: PingFangSC-Regular;
    font-weight: 400;
    font-size: 24px;
    color: #000000d9;
    line-height: 32px;
  }

  &__count {
    font-size: 13px;
    color: #6b778c;
    margin-left: 8px;
  }

  &__actions {
    margin-left: auto;
    display: flex;
    gap: 8px;
  }
}

.item-table {
  width: 100%;
  margin-top: 12px;
}

.vbw-empty {
  height: calc(100% - 90px);
  margin-top: 10px;
}
::v-deep .template-card .el-tag--success {
  background: #00c8001a;
  border-radius: 4px;
  width: 72px;
  height: 24px;
  text-align: center;
  line-height: 24px;
  font-family: PingFangSC-Regular;
  color: #00C800;
  font-size: 12px;
}
</style>