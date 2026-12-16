<template>
  <view class="page">
    <view class="page-header">
      <view class="header">
        <image
          class="header-back"
          src="/static/images/components/navbar_back.png"
          @click="onBack"
        />
        <text class="header-title">{{ pageTitle }}</text>
      </view>

      <view class="header-create" @click="onRecords">
        <text>巡店记录</text>
      </view>
    </view>

    <view class="container">
      <view class="search">
        <image
          src="/static/images/mine/group/icon_search.png"
          class="search__icon"
        />
        <input
          v-model="keyword"
          class="search__input"
          type="text"
          maxlength="30"
          placeholder="搜索店铺名称"
          confirm-type="search"
          placeholder-class="search__placeholder"
        />
        <u-icon
          v-if="keyword"
          name="close-circle-fill"
          size="16"
          color="#cccccc"
          @click="keyword = ''"
        />
      </view>

      <scroll-view v-if="groupedList.length" scroll-y class="list">
        <view
          v-for="group in groupedList"
          :key="group.letter"
          class="list-group"
        >
          <view class="list-group__letter">{{ group.letter }}</view>
          <view
            v-for="item in group.stores"
            :key="item.id"
            class="store-card"
            @click="onStoreClick(item)"
          >
            <image
              class="store-card__image"
              :src="item.image || defaultImage"
              mode="aspectFill"
            />
            <view class="store-card__info">
              <text class="store-card__name">{{ item.name }}</text>
              <text class="store-card__address">{{ item.address }}</text>
            </view>
          </view>
        </view>
      </scroll-view>

      <view v-else class="empty" @click="onEmptyClick">
        <text class="empty__text">{{ emptyText }}</text>
      </view>
    </view>
  </view>
</template>

<script>
import PatrolNavbar from "@/pages/patrol/components/patrol-navbar/index.vue";
import { getRemoteStores } from "@/api/patrol";
import { loading, closeLoading } from "@/plugins/message";

const TYPE_TITLE_MAP = {
  remote: "远程巡店",
  onsite: "现场巡店",
};

const DETAIL_PATH_MAP = {
  remote: "/pages/patrol/patrol-remote-detail/index",
  onsite: "/pages/patrol/patrol-onsite-detail/index",
};

export default {
  name: "PatrolStoreList",
  components: {
    PatrolNavbar,
  },
  data() {
    return {
      pageTitle: "远程巡店",
      // remote | onsite
      patrolType: "remote",
      keyword: "",
      defaultImage: "/static/images/patrol/shop.webp",
      storeList: [],
      // idle | loading | success | fail
      status: "idle",
      fetching: false,
    };
  },
  computed: {
    filteredList() {
      const keyword = (this.keyword || "").trim().toLowerCase();
      if (!keyword) return this.storeList;
      return this.storeList.filter((item) => {
        return (
          (item.name || "").toLowerCase().includes(keyword) ||
          (item.fullAddress || "").toLowerCase().includes(keyword) ||
          (item.city || "").toLowerCase().includes(keyword)
        );
      });
    },
    groupedList() {
      const map = {};
      this.filteredList.forEach((item) => {
        const letter = (item.letter || "#").toUpperCase();
        if (!map[letter]) map[letter] = [];
        map[letter].push(item);
      });

      return Object.keys(map)
        .sort((a, b) => {
          if (a === "#") return 1;
          if (b === "#") return -1;
          return a.localeCompare(b);
        })
        .map((letter) => ({
          letter,
          stores: map[letter].sort((a, b) =>
            (a.name || "").localeCompare(b.name || "", "zh-CN"),
          ),
        }));
    },
    emptyText() {
      if (this.status === "loading") return "正在加载门店...";
      if (this.status === "fail") return "门店加载失败，点击重试";
      return "暂无店铺";
    },
  },
  onLoad(query = {}) {
    this.initFromQuery(query);
    this.fetchStoreList();
  },
  methods: {
    onBack() {
      this.$tab.navigateBack();
    },
    onRecords() {
      this.$tab.navigateTo("/pages/patrol/patrol-records/index");
    },
    initFromQuery(query = {}) {
      const type = query.type ? decodeURIComponent(query.type) : "remote";
      this.patrolType = DETAIL_PATH_MAP[type] ? type : "remote";

      if (query.title) {
        this.pageTitle = decodeURIComponent(query.title);
      } else {
        this.pageTitle = TYPE_TITLE_MAP[this.patrolType] || "远程巡店";
      }
    },

    async fetchStoreList() {
      if (this.fetching) return;
      this.fetching = true;
      this.status = "loading";
      loading("加载门店...");
      try {
        const res = await getRemoteStores();
        const list = Array.isArray(res?.data)
          ? res.data
          : Array.isArray(res?.data?.list)
          ? res.data.list
          : [];
        this.storeList = list.map((item) => this.normalizeStore(item));
        this.status = "success";
      } catch (e) {
        this.storeList = [];
        this.status = "fail";
      } finally {
        this.fetching = false;
        closeLoading();
      }
    },

    normalizeStore(item = {}) {
      const name = item.name || item.storeName || item.shopName || "";
      const first = (name || "").trim().charAt(0).toUpperCase();
      const letter = item.letter || (/[A-Z]/.test(first) ? first : "#");
      return {
        id: item.id || item.storeId || item.shopId,
        name,
        address: item.fullAddress || item.address || "",
        city: item.city || "",
        image: item.storeImage || "",
        letter,
        raw: item,
      };
    },

    onEmptyClick() {
      if (this.status === "fail") {
        this.fetchStoreList();
      }
    },

    onStoreClick(item) {
      const storeId = item?.id || "";
      if (!storeId) return;
      const storeName = encodeURIComponent(item.name || "");
      const storeAddress = encodeURIComponent(item.address || "");
      const detailPath =
        DETAIL_PATH_MAP[this.patrolType] || DETAIL_PATH_MAP.remote;
      this.$tab.navigateTo(
        `${detailPath}?storeId=${storeId}&storeName=${storeName}&storeAddress=${storeAddress}`,
      );
    },
  },
};
</script>

<style lang="scss" scoped>
.page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: transparent url("~@/static/images/serve/background.png")
    center/100% 100%;
  overflow: hidden;
}

.page-header {
  position: sticky;
  top: 0;
  z-index: 10;
  flex-shrink: 0;
}

.header {
  position: relative;
  width: 100%;
  height: calc(96rpx + var(--status-bar-height));
  padding: calc(26rpx + var(--status-bar-height)) 112rpx 26rpx;
  box-sizing: border-box;
  background: transparent;
  text-align: center;
}

.header-back {
  position: absolute;
  left: 40rpx;
  width: 48rpx;
  height: 48rpx;
}

.header-title {
  width: 100%;
  height: 44rpx;
  line-height: 44rpx;
  font-size: 32rpx;
  color: #1e2128;
  text-align: center;
}

.header-create {
  position: absolute;
  right: 32rpx;
  top: calc(26rpx + var(--status-bar-height));
  height: 44rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28rpx;
  color: #436fff;
  line-height: 1;
}

.container {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}

.search {
  margin: 24rpx 24rpx 0;
  padding: 0 24rpx;
  height: 80rpx;
  background: #ffffff;
  border-radius: 40rpx;
  display: flex;
  align-items: center;
  box-sizing: border-box;

  &__icon {
    width: 36rpx;
    height: 36rpx;
    flex-shrink: 0;
    margin-right: 16rpx;
  }

  &__input {
    flex: 1;
    height: 80rpx;
    font-size: 28rpx;
    color: #1e2128;
  }

  &__placeholder {
    color: #9aa0aa;
  }
}

.list {
  flex: 1;
  height: 0;
  margin-top: 16rpx;
  padding: 0 24rpx 24rpx;
  box-sizing: border-box;
}

.list-group {
  &__letter {
    padding: 16rpx 8rpx;
    font-size: 24rpx;
    color: #9aa0aa;
    line-height: 34rpx;
  }
}

.store-card {
  display: flex;
  align-items: center;
  padding: 24rpx;
  margin-bottom: 16rpx;
  background: #ffffff;
  border-radius: 16rpx;

  &__image {
    width: 112rpx;
    height: 112rpx;
    border-radius: 12rpx;
    flex-shrink: 0;
    background: #eef0f4;
  }

  &__info {
    flex: 1;
    margin-left: 24rpx;
    min-width: 0;
    display: flex;
    flex-direction: column;
  }

  &__name {
    font-size: 30rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 42rpx;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__address {
    margin-top: 8rpx;
    font-size: 24rpx;
    color: #9aa0aa;
    line-height: 34rpx;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }
}

.empty {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;

  &__text {
    font-size: 28rpx;
    color: #9aa0aa;
  }
}
</style>
