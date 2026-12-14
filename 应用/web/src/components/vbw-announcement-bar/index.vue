<template>
  <div
    v-if="list.length"
    class="announcement-bar"
  >
    <svg
      class="announcement-bar__icon"
      viewBox="0 0 16 16"
      aria-hidden="true"
    >
      <path
        fill="#ff4d4f"
        d="M1.5 6.2h2.1L7.2 3.4v9.2L3.6 9.8H1.5A1 1 0 0 1 .5 8.8V7.2a1 1 0 0 1 1-1zm7.55-1.55a.7.7 0 0 1 .99.08 3.6 3.6 0 0 1 0 4.94.7.7 0 1 1-1.02-.96 2.2 2.2 0 0 0 0-3.02.7.7 0 0 1 .03-.99zm1.85-1.7a.7.7 0 0 1 .99.05 6 6 0 0 1 0 8.4.7.7 0 1 1-1-.98 4.6 4.6 0 0 0 0-6.44.7.7 0 0 1 .01-.99z"
      />
    </svg>
    <span class="announcement-bar__label">通知公告</span>

    <div class="announcement-bar__viewport">
      <el-carousel
        v-if="list.length > 1"
        height="40px"
        direction="vertical"
        arrow="never"
        indicator-position="none"
        :interval="3000"
        @change="onSlideChange"
      >
        <el-carousel-item
          v-for="item in list"
          :key="item.id"
        >
          <div class="announcement-bar__slide">
            <span
              class="announcement-bar__tag"
              :style="{ background: tagColor(item.tag) }"
            >{{ item.tag }}</span>
            <span class="announcement-bar__text">{{ item.title }}</span>
          </div>
        </el-carousel-item>
      </el-carousel>
      <div
        v-else
        class="announcement-bar__slide"
      >
        <span
          class="announcement-bar__tag"
          :style="{ background: tagColor(list[0].tag) }"
        >{{ list[0].tag }}</span>
        <span class="announcement-bar__text">{{ list[0].title }}</span>
      </div>
    </div>

    <span class="announcement-bar__date">{{ activeDate }}</span>
    <span
      class="announcement-bar__more"
      @click="dialogVisible = true"
    >
      查看全部
      <i class="el-icon-arrow-right" />
    </span>

    <el-dialog
      :visible.sync="dialogVisible"
      title="通知公告"
      width="640px"
      append-to-body
      custom-class="announcement-list-dialog"
    >
      <div
        v-for="item in list"
        :key="item.id"
        class="announcement-list-dialog__item"
        @click="onOpenDetail(item)"
      >
        <div class="announcement-list-dialog__head">
          <span
            class="announcement-list-dialog__tag"
            :style="{ background: tagColor(item.tag) }"
          >{{ item.tag }}</span>
          <span class="announcement-list-dialog__name">{{ item.title }}</span>
        </div>
        <div
          v-if="item.summary"
          class="announcement-list-dialog__summary"
        >
          {{ item.summary }}
        </div>
        <div
          v-if="item.time"
          class="announcement-list-dialog__time"
        >
          {{ item.time }}
        </div>
      </div>
    </el-dialog>

    <vbw-announcement-detail
      :visible.sync="detailVisible"
      :tag="detail.tag"
      :title="detail.title"
      :release-time="detail.time"
      :content="detail.content"
      :loading="detailLoading"
    />
  </div>
</template>

<script>
import { getAnnouncementById, getAnnouncementPage } from "@/api/announcement";

const TAG_COLOR = {
  发版公告: "#2d68f6",
  系统公告: "#409eff",
  活动公告: "#52c41a",
};

const TAG_LABEL = {
  1: "发版公告",
  2: "系统公告",
  3: "活动公告",
  release: "发版公告",
  system: "系统公告",
  activity: "活动公告",
};

export default {
  name: "VbwAnnouncementBar",

  data() {
    return {
      list: [],
      activeIndex: 0,
      dialogVisible: false,
      detailVisible: false,
      detailLoading: false,
      detailToken: 0,
      detail: {
        tag: "",
        title: "",
        time: "",
        content: "",
      },
    };
  },

  computed: {
    activeDate() {
      const current = this.list[this.activeIndex] || this.list[0];
      return (current && current.date) || "";
    },
  },

  created() {
    this.fetchList();
  },

  methods: {
    /**
     * 只取公告分页前五条。缩略字段为 summary。
     */
    async fetchList() {
      try {
        const pageRes = await getAnnouncementPage({ pageNum: 1, pageSize: 5 });
        const records = (pageRes && pageRes.data && pageRes.data.records) || [];
        const published = records.filter(
          (item) => !item.publishStatus || item.publishStatus === "published"
        );
        this.list = published.slice(0, 5).map((item) => this.mapAnnouncement(item));
        this.activeIndex = 0;
      } catch (error) {
        this.list = [];
      }
    },
    mapAnnouncement(item) {
      const version = item.version || "";
      const appTitle = process.env.VUE_APP_TITLE || "";
      const title = item.title || item.noticeTitle || "";
      return {
        id: item.id != null ? String(item.id) : version,
        tag: this.resolveTag(item),
        title: title || (version ? `${appTitle} V${version} 新版本发布` : `${appTitle} 新版本发布`),
        summary: item.summary || "",
        content: item.content || "",
        date: item.releaseDate || "",
        time: item.previewStartTime || item.releaseDate || "",
      };
    },
    resolveTag(item) {
      const raw = item.typeName || item.announcementTypeName || item.tagName || item.type || item.announcementType || "";
      if (raw === "" || raw == null) {
        return "发版公告";
      }
      const key = String(raw);
      return TAG_LABEL[key] || key;
    },
    tagColor(tag) {
      return TAG_COLOR[tag] || "#2d68f6";
    },
    /**
     * 打开详情。列表无正文时再按 id 取完整内容，类型沿用列表上的标签。
     */
    async onOpenDetail(item) {
      const token = this.detailToken + 1;
      this.detailToken = token;
      this.detail = {
        tag: item.tag,
        title: item.title,
        time: item.time,
        content: item.content || item.summary || "",
      };
      this.detailVisible = true;
      if (!item.id) {
        return;
      }
      this.detailLoading = true;
      try {
        const res = await getAnnouncementById({ id: item.id });
        if (token !== this.detailToken || !this.detailVisible) {
          return;
        }
        const data = res && res.data;
        if (!data) {
          return;
        }
        const mapped = this.mapAnnouncement(data);
        this.detail = {
          tag: mapped.tag,
          title: mapped.title,
          time: mapped.time,
          content: data.content || mapped.summary || this.detail.content,
        };
      } catch (error) {
        // 详情失败时保留列表中的缩略内容
      } finally {
        if (token === this.detailToken) {
          this.detailLoading = false;
        }
      }
    },
    onSlideChange(index) {
      this.activeIndex = index;
    },
  },
};
</script>

<style scoped lang="scss">
.announcement-bar {
  position: absolute;
  top: 0;
  right: 0;
  left: 0;
  z-index: 2;
  display: flex;
  align-items: center;
  height: 40px;
  padding: 0 16px;
  background: rgba(255, 255, 255, 0.96);
  border-radius: 4px;
  box-sizing: border-box;

  &__icon {
    flex-shrink: 0;
    width: 16px;
    height: 16px;
  }

  &__label {
    flex-shrink: 0;
    margin-left: 8px;
    color: #2d68f6;
    font-size: 14px;
    font-weight: 500;
    line-height: 22px;
  }

  &__viewport {
    flex: 1;
    min-width: 0;
    height: 40px;
    margin: 0 16px;

    ::v-deep .el-carousel__container {
      height: 40px;
    }
  }

  &__slide {
    display: flex;
    align-items: center;
    height: 40px;
    min-width: 0;
  }

  &__tag {
    flex-shrink: 0;
    height: 20px;
    margin-right: 8px;
    padding: 0 6px;
    border-radius: 2px;
    background: #2d68f6;
    color: #ffffff;
    font-size: 12px;
    line-height: 20px;
  }

  &__text {
    overflow: hidden;
    color: rgba(0, 0, 0, 0.85);
    font-size: 14px;
    line-height: 22px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__date {
    flex-shrink: 0;
    color: rgba(0, 0, 0, 0.45);
    font-size: 14px;
    line-height: 22px;
  }

  &__more {
    flex-shrink: 0;
    margin-left: 16px;
    color: #2d68f6;
    font-size: 14px;
    line-height: 22px;
    cursor: pointer;

    &:hover {
      opacity: 0.85;
    }
  }
}
</style>

<style lang="scss">
.announcement-list-dialog {
  border-radius: 8px;

  .el-dialog__header {
    padding: 16px 20px;
    border-bottom: 1px solid #f0f0f0;
  }

  .el-dialog__title {
    color: rgba(0, 0, 0, 0.85);
    font-size: 16px;
    font-weight: 500;
    line-height: 24px;
  }

  .el-dialog__headerbtn {
    top: 18px;
    right: 16px;
  }

  .el-dialog__body {
    max-height: 480px;
    padding: 8px 16px 16px;
    overflow-y: auto;
  }

  &__item {
    padding: 16px 12px;
    border-bottom: 1px solid #f0f0f0;
    cursor: pointer;

    &:hover {
      background: #f7f8fa;
    }

    &:first-child {
      background: #f7f8fa;
      border-bottom: none;
      border-radius: 4px;
    }

    &:last-child {
      border-bottom: none;
    }
  }

  &__head {
    display: flex;
    align-items: center;
    min-width: 0;
  }

  &__tag {
    flex-shrink: 0;
    height: 22px;
    margin-right: 8px;
    padding: 0 8px;
    border-radius: 2px;
    background: #2d68f6;
    color: #ffffff;
    font-size: 12px;
    line-height: 22px;
  }

  &__name {
    overflow: hidden;
    color: rgba(0, 0, 0, 0.85);
    font-size: 14px;
    font-weight: 500;
    line-height: 22px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__summary {
    margin-top: 8px;
    color: rgba(0, 0, 0, 0.65);
    font-size: 14px;
    line-height: 22px;
    word-break: break-word;
    white-space: pre-wrap;
  }

  &__time {
    margin-top: 8px;
    color: rgba(0, 0, 0, 0.45);
    font-size: 12px;
    line-height: 20px;
  }
}
</style>
