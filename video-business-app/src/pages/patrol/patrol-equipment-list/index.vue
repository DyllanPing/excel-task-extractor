<template>
  <view class="page">
    <view class="page-header">
      <view class="header">
        <image
          class="header-back"
          src="/static/images/components/navbar_back.png"
          @click="onBack"
        />
        <text class="header-title">{{ pageTitle }}·摄像头列表</text>
      </view>

      <view class="header-create" @click="onRecords">
        <text>巡店记录</text>
      </view>
    </view>

    <view class="container">
      <view class="search" @click="onOpenStorePicker">
        <image
          src="/static/images/mine/group/icon_search.png"
          class="search__icon"
        />
        <text class="search__text">{{ selectedStoreName || "全部门店" }}</text>
        <view
          v-if="selectedStoreId"
          class="search__clear"
          @click.stop="onClearStore"
        >
          <u-icon name="close-circle-fill" size="16" color="#cccccc" />
        </view>
        <u-icon v-else name="arrow-down" size="14" color="#9aa0aa" />
      </view>

      <scroll-view scroll-y class="list" @scrolltolower="onLoadMore">
        <template v-if="groupedList.length">
          <view
            v-for="group in groupedList"
            :key="group._key"
            class="store-group"
          >
            <view class="store-group__head">
              <image
                class="store-group__logo"
                src="/static/images/mine/icon_patrol.png"
                mode="aspectFit"
              />
              <text class="store-group__name">{{ group.storeName }}</text>
              <text class="store-group__count"
                >{{ group.cameras.length }}个摄像头</text
              >
            </view>

            <view v-if="!group.cameras.length" class="camera-empty">
              <text class="camera-empty__text">该门店暂未关联摄像头</text>
            </view>

            <view v-else class="camera-grid">
              <view
                v-for="camera in group.cameras"
                :key="camera._key"
                class="camera-card"
              >
                <view class="camera-card__preview">
                  <!-- <u-icon name="camera" size="32" color="#8d95a8" /> -->
                  <text
                    class="camera-card__status"
                    :class="
                      camera.online === 1
                        ? 'camera-card__status--online'
                        : 'camera-card__status--offline'
                    "
                  >
                    {{ camera.online === 1 ? "在线" : "离线" }}
                  </text>
                </view>
                <text class="camera-card__name">{{
                  camera.equipmentName
                }}</text>
                <text class="camera-card__link">{{ linkText(camera) }}</text>
                <view class="camera-card__actions">
                  <view
                    class="camera-card__btn camera-card__btn--link"
                    @click="onOpenLink(camera)"
                  >
                    <text>关联点检类型</text>
                  </view>
                  <view
                    class="camera-card__btn"
                    :class="
                      canStart(camera)
                        ? 'camera-card__btn--start'
                        : 'camera-card__btn--offline'
                    "
                    @click="onStartPatrol(camera)"
                  >
                    <text>{{ startText(camera) }}</text>
                  </view>
                </view>
              </view>
            </view>
          </view>
        </template>
        <view v-else class="empty" @click="onEmptyClick">
          <text class="empty__text">{{ emptyText }}</text>
        </view>
        <view v-if="listFooterText" class="list-footer">
          <text class="list-footer__text">{{ listFooterText }}</text>
        </view>
        <store-picker
          :show="storePickerVisible"
          :selected-id="selectedStoreId"
          @close="storePickerVisible = false"
          @select="onSelectStore"
        />

        <link-items-popup
          :show="linkPopupVisible"
          :store-id="linkCamera.storeId"
          :equipment-id="linkCamera.equipmentId"
          :equipment-name="linkCamera.equipmentName"
          @close="linkPopupVisible = false"
          @saved="onLinkSaved"
        />
      </scroll-view>
    </view>
  </view>
</template>

<script>
import StorePicker from "./components/store-picker/index.vue";
import LinkItemsPopup from "./components/link-items-popup/index.vue";
import { getInspectionCameras, getRemoteStores } from "@/api/patrol";
import { loading, closeLoading } from "@/plugins/message";

const REMOTE_DETAIL_PATH = "/pages/patrol/patrol-remote-detail/index";
const ONSITE_LOCATION_PATH = "/pages/patrol/patrol-onsite-detail/index";

const PAGE_SIZE = 100;
const PAGE_GUARD = 20;

export default {
  name: "PatrolEquipmentList",
  components: {
    StorePicker,
    LinkItemsPopup,
  },
  data() {
    return {
      pageTitle: "远程巡店",
      selectedStoreId: "",
      selectedStoreName: "",
      storePickerVisible: false,
      linkPopupVisible: false,
      linkCamera: {
        storeId: "",
        equipmentId: "",
        equipmentName: "",
      },
      cameraList: [],
      storeList: [],
      seenKeyMap: {},
      pageNum: 1,
      rawCount: 0,
      finished: false,
      fetching: false,
      fetchToken: 0,
      ready: false,
      // idle | loading | success | fail
      status: "idle",
    };
  },
  computed: {
    groupedList() {
      const groups = [];
      const map = {};
      const ensureGroup = (storeId, storeName) => {
        const storeKey = storeId || "unknown";
        if (!map[storeKey]) {
          const group = {
            _key: storeKey,
            storeId,
            storeName: storeName || "未命名门店",
            cameras: [],
          };
          map[storeKey] = group;
          groups.push(group);
        }
        return map[storeKey];
      };

      const stores = this.selectedStoreId
        ? this.storeList.filter(
            (store) => store.id === String(this.selectedStoreId),
          )
        : this.storeList;
      stores.forEach((store) => ensureGroup(store.id, store.name));
      if (this.selectedStoreId && !stores.length) {
        ensureGroup(String(this.selectedStoreId), this.selectedStoreName);
      }

      this.cameraList.forEach((camera) => {
        ensureGroup(camera.storeId, camera.storeName).cameras.push(camera);
      });
      return groups;
    },
    emptyText() {
      if (
        this.status === "loading" ||
        (this.fetching && !this.cameraList.length)
      ) {
        return "正在加载摄像头...";
      }
      if (this.status === "fail") return "摄像头加载失败，点击重试";
      if (this.selectedStoreId) return "该门店暂无摄像头";
      return "暂无摄像头";
    },
    listFooterText() {
      if (this.fetching && this.cameraList.length) return "加载中...";
      if (this.finished && this.cameraList.length) return "没有更多了";
      if (this.cameraList.length) return "上拉加载更多";
      return "";
    },
  },
  onLoad(query = {}) {
    const type = query.type ? decodeURIComponent(query.type) : "";
    if (type === "onsite") {
      this.$tab.redirectTo(ONSITE_LOCATION_PATH);
      return;
    }
    this.initFromQuery(query);
    this.ready = true;
  },
  onShow() {
    if (!this.ready) return;
    this.fetchCameras(true);
  },
  methods: {
    onBack() {
      this.$tab.navigateBack();
    },
    onRecords() {
      this.$tab.navigateTo("/pages/patrol/patrol-records/index");
    },
    initFromQuery(query = {}) {
      this.pageTitle = query.title
        ? decodeURIComponent(query.title)
        : "远程巡店";
    },
    onOpenStorePicker() {
      this.storePickerVisible = true;
    },
    onClearStore() {
      if (!this.selectedStoreId) return;
      this.selectedStoreId = "";
      this.selectedStoreName = "";
      this.fetchCameras(true);
    },
    onSelectStore(store) {
      this.storePickerVisible = false;
      const nextId = store?.id ? String(store.id) : "";
      const nextName = store?.name || "";
      if (nextId === String(this.selectedStoreId || "")) return;
      this.selectedStoreId = nextId;
      this.selectedStoreName = nextName;
      this.fetchCameras(true);
    },
    onEmptyClick() {
      if (this.status === "fail") this.fetchCameras(true);
    },
    onLoadMore() {
      if (this.fetching || this.finished || this.status !== "success") return;
      this.fetchCameras(false);
    },
    canStart(camera = {}) {
      return camera.online === 1;
    },
    startText(camera = {}) {
      return this.canStart(camera) ? "开始巡店" : "离线";
    },
    linkText(camera = {}) {
      const count = Number(camera.linkCount) || 0;
      if (!count) return "未关联（展示全部）";
      return `已关联${count}项`;
    },
    onOpenLink(camera = {}) {
      if (!camera.storeId || !camera.equipmentId) return;
      this.linkCamera = {
        storeId: camera.storeId,
        equipmentId: camera.equipmentId,
        equipmentName: camera.equipmentName || "",
      };
      this.linkPopupVisible = true;
    },
    onLinkSaved(payload = {}) {
      const camera = this.cameraList.find(
        (item) =>
          item.storeId === String(payload.storeId || "") &&
          item.equipmentId === String(payload.equipmentId || ""),
      );
      if (!camera) return;
      const itemIds = Array.isArray(payload.itemIds) ? payload.itemIds : [];
      camera.linkCount = itemIds.length;
    },
    onStartPatrol(camera = {}) {
      if (!this.canStart(camera)) return;
      const storeId = camera.storeId || "";
      const equipmentId = camera.equipmentId || "";
      if (!storeId || !equipmentId) return;
      const storeName = encodeURIComponent(camera.storeName || "");
      const equipmentName = encodeURIComponent(camera.equipmentName || "");
      this.$tab.navigateTo(
        `${REMOTE_DETAIL_PATH}?storeId=${storeId}&storeName=${storeName}&equipmentId=${equipmentId}&equipmentName=${equipmentName}`,
      );
    },
    pickPage(res) {
      const data = res?.data;
      if (Array.isArray(data)) {
        return { records: data, total: data.length, knownTotal: true };
      }
      const records = Array.isArray(data?.records)
        ? data.records
        : Array.isArray(data?.list)
        ? data.list
        : [];
      const knownTotal = data && data.total != null && data.total !== "";
      return {
        records,
        total: knownTotal ? Number(data.total) : 0,
        knownTotal,
      };
    },
    normalizeCamera(item = {}) {
      const storeId =
        item.storeId != null && item.storeId !== "" ? String(item.storeId) : "";
      const equipmentId =
        item.equipmentId != null && item.equipmentId !== ""
          ? String(item.equipmentId)
          : "";
      return {
        _key: `${storeId || "unknown"}-${equipmentId}`,
        storeId,
        storeName: item.storeName || item.name || "未命名门店",
        equipmentId,
        equipmentName: item.equipmentName || "未命名摄像头",
        online: Number(item.online) === 1 ? 1 : 0,
        linkCount: Number(item.itemCount) || 0,
      };
    },
    appendCameras(cameras) {
      cameras.forEach((camera) => {
        if (!camera.equipmentId || this.seenKeyMap[camera._key]) return;
        this.$set(this.seenKeyMap, camera._key, true);
        this.cameraList.push(camera);
      });
    },
    async fetchStores(token) {
      try {
        const res = await getRemoteStores();
        if (token !== this.fetchToken) return;
        const data = res?.data;
        const list = Array.isArray(data)
          ? data
          : Array.isArray(data?.list)
            ? data.list
            : [];
        this.storeList = list
          .map((item) => ({
            id:
              item.id != null && item.id !== ""
                ? String(item.id)
                : item.storeId != null && item.storeId !== ""
                  ? String(item.storeId)
                  : "",
            name: item.name || item.storeName || item.shopName || "",
          }))
          .filter((item) => item.id);
      } catch (e) {
        if (token !== this.fetchToken) return;
        this.storeList = [];
      }
    },
    async fetchCameras(reset) {
      if (this.fetching && !reset) return;
      const token = ++this.fetchToken;
      if (reset) {
        this.pageNum = 1;
        this.finished = false;
        this.rawCount = 0;
        if (!this.cameraList.length) this.status = "loading";
        loading("加载摄像头...");
      }
      this.fetching = true;
      try {
        if (reset) await this.fetchStores(token);
        let guard = 0;
        while (!this.finished && guard < PAGE_GUARD) {
          guard += 1;
          const params = {
            pageNum: this.pageNum,
            pageSize: PAGE_SIZE,
          };
          if (this.selectedStoreId) params.storeId = this.selectedStoreId;
          const res = await getInspectionCameras(params);
          if (token !== this.fetchToken) return;
          const page = this.pickPage(res);
          const cameras = page.records
            .map((item) => this.normalizeCamera(item))
            .filter((item) => item.equipmentId);
          if (reset && guard === 1) {
            this.cameraList = [];
            this.seenKeyMap = {};
          }
          this.appendCameras(cameras);
          this.rawCount += page.records.length;
          const reachedEnd =
            page.records.length < PAGE_SIZE ||
            (page.knownTotal && this.rawCount >= page.total);
          if (reachedEnd) {
            this.finished = true;
          } else {
            this.pageNum += 1;
          }
          this.status = "success";
          if (reset && guard === 1) closeLoading();
        }
      } catch (e) {
        if (token !== this.fetchToken) return;
        if (!this.cameraList.length) {
          this.cameraList = [];
          this.storeList = [];
          this.status = "fail";
        }
      } finally {
        if (token === this.fetchToken) {
          this.fetching = false;
          closeLoading();
        }
      }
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
  top: calc(24rpx + var(--status-bar-height));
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

  &__text {
    flex: 1;
    min-width: 0;
    font-size: 28rpx;
    color: #1e2128;
    line-height: 40rpx;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__clear {
    width: 48rpx;
    height: 48rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }
}

.list {
  flex: 1;
  height: 0;
  margin-top: 8rpx;
  padding: 0 24rpx 24rpx;
  box-sizing: border-box;
}

.store-group {
  &__head {
    display: flex;
    align-items: center;
    min-height: 72rpx;
    padding: 16rpx 4rpx 12rpx;
  }

  &__logo {
    width: 44rpx;
    height: 44rpx;
    margin-right: 12rpx;
    flex-shrink: 0;
  }

  &__name {
    max-width: 420rpx;
    font-size: 32rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 44rpx;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__count {
    margin-left: 12rpx;
    padding: 4rpx 16rpx;
    border-radius: 20rpx;
    background: rgba(255, 255, 255, 0.86);
    font-size: 22rpx;
    color: #8a9099;
    line-height: 32rpx;
    flex-shrink: 0;
  }
}

.camera-empty {
  width: 50%;
  padding: 40rpx 0;
  background: #ffffff;
  border-radius: 20rpx;
  text-align: center;

  &__text {
    font-size: 26rpx;
    color: #9aa0aa;
    line-height: 36rpx;
  }
}

.camera-grid {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
}

.camera-card {
  width: 48.5%;
  margin-bottom: 16rpx;
  padding: 16rpx 16rpx 20rpx;
  box-sizing: border-box;
  background: #ffffff;
  border-radius: 20rpx;
  box-shadow: 0 4rpx 12rpx rgba(30, 33, 40, 0.06);

  &__preview {
    position: relative;
    height: 160rpx;
    border-radius: 16rpx;
    // background: #171b2e;
    background-image: url("~@/static/images/device-new/icon_device.png");
    background-size: 100% 100%;
    object-fit: contain;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  &__status {
    position: absolute;
    top: 12rpx;
    right: 12rpx;
    padding: 2rpx 14rpx;
    border-radius: 8rpx;
    font-size: 22rpx;
    color: #ffffff;
    line-height: 32rpx;

    &--online {
      background: #21c45a;
    }

    &--offline {
      background: #b7bec8;
    }
  }

  &__name {
    display: block;
    margin-top: 16rpx;
    font-size: 28rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 40rpx;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__link {
    display: block;
    margin-top: 6rpx;
    font-size: 22rpx;
    color: #9aa0aa;
    line-height: 32rpx;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__actions {
    display: flex;
    margin-top: 16rpx;
  }

  &__btn {
    flex: 1;
    height: 52rpx;
    border-radius: 10rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 22rpx;
    line-height: 1;
    box-sizing: border-box;

    & + & {
      margin-left: 12rpx;
    }

    &--link {
      color: #436fff;
      background: #ffffff;
      border: 2rpx solid #436fff;
    }

    &--start {
      color: #ffffff;
      background: #436fff;
    }

    &--offline {
      color: #b0b6c0;
      background: #e8eaee;
    }
  }
}

.list-footer {
  padding: 8rpx 0 24rpx;
  text-align: center;

  &__text {
    font-size: 24rpx;
    color: #9aa0aa;
    line-height: 34rpx;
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
