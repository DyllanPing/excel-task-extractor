<!--
  平台推送资源包选择区（市监局/美团/淘宝等弹窗复用）
-->
<template>
  <div class="push-resource-section">
    <div v-if="title" class="section-title">
      {{ title }}
    </div>
    <div v-if="loading" class="push-resource-loading">
    </div>
    <div v-else>
      <div
        v-if="!list.length && !(readonly && boundFallbackId)"
        class="no-resource"
      >
        暂无可用资源包
      </div>
      <div v-else class="resource-card-list">
        <div
          v-for="item in list"
          :key="item.id"
          :class="[
            'resource-card',
            {
              'is-active': isItemSelected(item),
              'is-readonly': readonly,
            },
          ]"
          @click="onCardClick(item)"
        >
          <div class="card-main">
            <div class="card-content">
              <div class="card-title">
                <span style="font-size: 16px">平台推送资源包</span>
                <span v-if="!readonly" >可用余量 <span class="remaincount">{{ item.usingStatus }}  </span></span>
              </div>
              <div class="card-line">资源包ID：{{ item.id }}</div>
              <div class="card-line">宽带账号/接入号：{{ item.serialNumber || "—" }}</div>
              <div class="card-line">下单来源：{{ formatOrderSource(item.orderSource) }}</div>
              <div class="card-line">有效期：{{ item.startDate }} - {{ item.endDate }}</div>
              <span
                v-if="!readonly"
                class="select-circle"
                :class="{ 'is-selected': isItemSelected(item) }"
              >
                <i v-if="isItemSelected(item)" class="el-icon-check" />
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: "CompPushResourceSection",
  model: {
    prop: "value",
    event: "input",
  },
  props: {
    value: {
      type: Object,
      default: null,
    },
    list: {
      type: Array,
      default: () => [],
    },
    loading: {
      type: Boolean,
      default: false,
    },
    /** 区块标题，如「选择平台推送资源包」 / 「平台推送资源包（已绑定）」 */
    title: {
      type: String,
      default: "选择平台推送资源包",
    },
    /** 为 true 时不允许切换选中（如已绑定态） */
    readonly: {
      type: Boolean,
      default: false,
    },
    /**
     * 已绑定但列表中未拉取到对应资源时，显示设备上保存的绑定资源包 ID
     */
    boundFallbackId: {
      type: String,
      default: "",
    },
  },
  methods: {
    isItemSelected(item) {
      return this.value && this.value.id === item.id;
    },
    onCardClick(item) {
      if (this.readonly) return;
      this.$emit("input", item);
    },
    /**
     * 下单来源：1=普通CBSS，2=云网小微
     */
    formatOrderSource(orderSource) {
      const orderSourceMap = {
        1: "普通CBSS",
        2: "云网小微",
      };
      if (!orderSource) return "—";
      return orderSourceMap[orderSource] || orderSource;
    },
  },
};
</script>

<style scoped lang="scss">
.bound-resource-fallback {
  padding: 12px 16px;
  margin-bottom: 12px;
  font-size: 13px;
  color: #595959;
  background: #fff;
  border-radius: 8px;
  border: 1px dashed #d9d9d9;
}

.push-resource-section {
  margin-bottom: 16px;
  padding: 16px 20px;
  background: #f5f7ff;
  border-radius: 8px;

  .section-title {
    font-size: 14px;
    color: #262626;
    margin-bottom: 12px;
    font-weight: 500;
  }

  .push-resource-loading {
    height: 200px;
    padding: 12px 0;
  }

  .no-resource {
    padding: 24px 16px;
    text-align: center;
    color: #999;
    font-size: 14px;
  }

  .resource-card-list {
    display: flex;
    flex-direction: column;
    gap: 12px;
    max-height: 220px;
    overflow-y: auto;
    padding-right: 4px;

    &::-webkit-scrollbar {
      width: 6px;
    }

    &::-webkit-scrollbar-thumb {
      background-color: rgba(0, 0, 0, 0.15);
      border-radius: 3px;
    }
  }

  .resource-card {
    border-radius: 10px;
    border: 1px solid #d3ddff;
    background: #ffffff;
    padding: 12px 16px;
    cursor: pointer;
    transition: all 0.2s;

    &.is-readonly {
      cursor: default;
      &:hover {
        box-shadow: none;
      }
    }

    &:hover:not(.is-readonly) {
      box-shadow: 0 4px 12px rgba(17, 79, 254, 0.12);
    }

    &.is-active {
      border-color: #0052d9;
      box-shadow: 0 4px 12px rgba(17, 79, 254, 0.2);
    }

    .card-main {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 16px;
    }

    .card-content {
      flex: 1;
      position: relative;
      padding-right: 28px;

      .card-title {
        font-size: 14px;
        font-weight: 600;
        color: #262626;
        margin-bottom: 12px;
        display: flex;
        flex-direction: row;
        justify-content: space-between;
        .remaincount {
          margin-left: 8px;
          min-width: 53px;
          height: 24px;
          font-weight: 600;
          font-size: 20px;
          color: #0052d9;
          text-align: right;
          font-style: italic;
        }
      }

      .card-line {
        font-weight: 500;
        font-size: 14px;
        color: #4c505c;
      }
    }

    .select-circle {
      position: absolute;
      right: 0;
      top: 50%;
      transform: translateY(-50%);
      width: 16px;
      height: 16px;
      border-radius: 50%;
      border: 2px solid #d9d9d9;
      display: flex;
      align-items: center;
      justify-content: center;
      color: #ffffff;
      font-size: 12px;
      transition: all 0.2s;

      &.is-selected {
        border-color: #2d68f6;
        background: #2d68f6;
      }
    }
  }
}
</style>
