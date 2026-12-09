<template>
  <div class="monitor-multiplayer" id="monitorMultiplayer">
    <!-- 播放区域 --->
    <div class="player-grid" 
        :style="{
            'grid-template-columns': `repeat(${getCol}, 1fr)`,
            'grid-template-rows': `repeat(${getRow}, 1fr)`,
        }">
      <div
        class="player-content"
        v-for="(item, index) in curPlayFacts"
        :key="item.id + index"
        @dragover.prevent="onDragover($event, index)"
        @dragleave.prevent="onDragleave(index)"
        @drop="onDrop($event, index)"
      >
        <!-- 播放器 --->
        <div class="player-content-play">
          <vbw-player
            :id="item.online != 1 ? '' :item.id"
            :isControl="!isFullscreen"
            :name="item.name"
            :isLarge="item.isLarge"
            :isEmpty="item.isEmpty"
          />
        </div>
        <!-- 设备信息 --->
        <div
          class="player-content-info"
          v-if="item.id"
        >
          <vbw-tag
            background
            :text="bindDeviceState(item)"
          />
          <span class="player-content-info-name">{{ item.name }}</span>
        </div>
      </div>
    </div>
    <!---分页区域--->
    <div class="player-page">
      <el-pagination
        background
        layout="prev, slot, next"
        :page-size="pageInfo.pageSize"
        :total="pageInfo.total"
        :current-page="pageInfo.currentPage"
        @current-change="onPageChange"
      >
        <span class="page-slot">{{ pageInfo.currentPage }}/{{ Math.ceil(pageInfo.total / pageInfo.pageSize) }}</span>
      </el-pagination>
    </div>
  </div>
</template>

<script>
import screenfull from "screenfull";
import { mapGetters } from 'vuex';
import {
  getPollingList
} from "@/api/user/monitor";
export default {
  computed: {
    ...mapGetters(["allUserMonitors"]),
    // 宫格列数  防止后续添加其他布局
    getCol() {
       switch (this.gridMode) {
          case 4:
            return 2
          case 9:
            return 3
          default:
            return 2
        }
    },
    // 宫格行数
    getRow() {
       switch (this.gridMode) {
          case 4:
            return 2
          case 9:
            return 3
          default:
            return 2
        }
    },
  },
  props: {
    //所有设备列表
    totalPlayFacts: {
      type: Array,
      default: () => [],
    },
    // 宫格模式
    gridMode: {
      type: Number,
      default: 4,
    },
    // 为 true 时轮巡当前传入的设备，而不是用户端的全部监控
    pollFromGiven: {
      type: Boolean,
      default: false,
    },
  },
  data() {
    return {
      // 过滤后的设备列表
      totalPlayFactsCopy: [],
      //当前播放设备
      curPlayFacts: [],
      // 分页信息
      pageInfo: {
        currentPage: 1,
        pageSize: 0,
        total: 0,
      },

      isPolling: false,
      timeoutTimer: null,
      pollInterval: 30,

      isFullscreen: false,
    };
  },
  watch: {
    totalPlayFacts: {
      handler(newVal) {
        this.totalPlayFactsCopy = [
          ...newVal
        ]
        //获取设备总数
        this.pageInfo.total = newVal.length;
        // 重置当前页码
        this.pageInfo.currentPage = 1;
        //重置当前播放设备数组
        this.curPlayFacts = new Array(this.gridMode).fill(null).map(() => ({ ...this.STATIC_VIDEO }));
        for (let i = 0; i < newVal.length; i++) {
          if (i < this.gridMode) {
            this.curPlayFacts.splice(i, 1, {
              ...this.STATIC_VIDEO,
              id: newVal[i].id,
              name: newVal[i].name,
              isEmpty: false,
              online: newVal[i].online,
            });
          } else break;
        }
      },
      deep: true,
      immediate: true,
    },
    gridMode: {
      handler(newVal) {
        console.log(" 宫格模式发生变化 ");
        // 初始化分页信息
        this.pageInfo.currentPage = 1;
        // 初始化分页大小
        this.pageInfo.pageSize = newVal;
        // 后续切换时 从第一个页从头计算
        this.onPageChange(1);
      },
    },
  },
  beforeCreate() {
    //初始化STATIC_VIDEO对象
    this.STATIC_VIDEO = {
      name: "",
      id: "",
      isLarge: false,
      isEmpty: true,
      online: 0,
      isHover: false,
    };
  },
  created() {
    // 初始化分页信息
    this.pageInfo.pageSize = this.gridMode;
  },
  mounted() {

    // 总线监听
    this.$eventBus.$on("user::monitor::header::pollSwitchChange", (data) => {
      this.isPolling = data;
      if(data){
        this.openPolling();
      }else{
        this.closePolling();
      }
    })

    // 全屏切换
    this.$eventBus.$on("user::monitor::header::fullscreenChange", (data) => {
      const dom = document.getElementById("monitorMultiplayer");
      if (data) {
        dom.requestFullscreen();
      } else {
        document.exitFullscreen();
      }
    })
    // 监听页面全屏事件
    window.addEventListener("fullscreenchange", this.onFullScreenChange, false);
  },
    beforeDestroy() {
      if (this.timeoutTimer) {
        clearTimeout(this.timeoutTimer);
        clearInterval(this.timeoutTimer);
        this.timeoutTimer = null;
      }
      // 总线监听
      this.$eventBus.$off("user::monitor::header::pollSwitchChange");
      this.$eventBus.$off("user::monitor::header::fullscreenChange");
    // 移除页面全屏监听
    window.removeEventListener("fullscreenchange", this.onFullScreenChange, false);

  },

  methods: {
    /**
    * 监听页面全屏事件
    */
    onFullScreenChange() {
      this.isFullscreen = screenfull.isFullscreen;
      console.log("this.isFullscreen", this.isFullscreen);
    },
    /**
     * 分页切换
     * @param val
     */
    onPageChange(val) {

      if (this.timeoutTimer) {
        console.log(" 分页切换清除定时器 " , val);
        clearInterval(this.timeoutTimer);
      }
      const totalPage = Math.ceil(this.pageInfo.total / this.pageInfo.pageSize);
      this.pageInfo.currentPage = val = (val % totalPage) || totalPage;
       
      //重置当前播放设备数组
      this.curPlayFacts = new Array(this.gridMode).fill(null).map(() => ({ ...this.STATIC_VIDEO }));
      let i = (val - 1) * this.pageInfo.pageSize;
      for (i; i < val * this.pageInfo.pageSize; i++) {
        // 判断是否越界
        if (i < this.totalPlayFactsCopy.length) {
          let item = this.totalPlayFactsCopy[i];
          this.curPlayFacts.splice(i % this.pageInfo.pageSize, 1, {
            ...this.STATIC_VIDEO,
            id: item.id,
            name: item.name,
            isEmpty: false,
            online: item.online,
          });
        }
      }
      if ( this.isPolling ){
        this.$nextTick(() => {
          this.startPolling();
        })
      }
    },
    /**
     * 拖拽到目标位置
     * @param e 事件
     * @param index 目标位置序号
     */
    onDragover(e, index) {
      console.log(" 拖拽到目标位置 " , index);
      e.dataTransfer.dropEffect = "move";
      this.curPlayFacts[index].isHover = true;
    },
    /**
     * 拖拽离开目标位置
     * @param index 目标位置序号
     */
    onDragleave(index) {
      this.curPlayFacts[index].isHover = false;
    },
    /**
     * 在目标位置放置
     * @param e 事件
     * @param index 目标位置序号
     */
    onDrop(e, index) {
      const data = JSON.parse(e.dataTransfer.getData("text"));
      this.curPlayFacts.splice(index, 1, {
        id: data.id,
        name: data.name,
        isEmpty: false,
        isLarge: false,
        online: data.online,
        isHover: false,
      });
    },
    /**
     * 获取设备状态描述
     * @param device 设备信息
     */
    bindDeviceState(device) {
      return this.$store.getters.dict.onlineStatus[device.online];
    },

    /**
    * 开启轮巡
    */
    async openPolling(){
      console.log(" --------- 开启轮巡 --------- ");
      if (this.timeoutTimer) {
        clearTimeout(this.timeoutTimer);
        clearInterval(this.timeoutTimer);
        this.timeoutTimer = null;
      }

      try{
        let res = await getPollingList()

        this.isPolling = true;
        const source = this.pollFromGiven ? this.totalPlayFacts : this.allUserMonitors;
        const cameraIds = (res.data && res.data.cameraId) || [];
        if (cameraIds.length) {
          this.totalPlayFactsCopy = source.filter((item) => cameraIds.includes(item.channelId));
        } else {
          this.totalPlayFactsCopy = [...source];
        }
        
        this.pollInterval = (res.data && res.data.pollingTime) || 30;

        this.pageInfo.total = this.totalPlayFactsCopy.length;
        this.onPageChange(1);
      }catch(err){
       console.log("err" , err);
      }

    },

    closePolling(){
      console.log('关闭轮巡');
      this.isPolling = false;
      this.stopPolling();
    },

    /**
     * 执行轮巡
     */
    startPolling() {
      this.timeoutTimer = setTimeout(() => {
        this.onPageChange( this.pageInfo.currentPage + 1 );
      }, this.pollInterval * 1000);
    },
    /**
     * 停止轮巡
     */
    stopPolling() {
      console.log('停止轮巡');
      if (this.timeoutTimer) {
        clearTimeout(this.timeoutTimer);
        clearInterval(this.timeoutTimer);
        this.timeoutTimer = null;
      }
      this.totalPlayFactsCopy = [...this.totalPlayFacts]
      this.pageInfo.total = this.totalPlayFactsCopy.length;
      this.onPageChange(1);
    },

  },
};
</script>

<style scoped lang="scss">
.monitor-multiplayer {
  width: 100%;
  height: 100%;
  background: #fff;
  .player-grid {
    height: calc(100% - 48px);
    display: grid;
    grid-gap: 24px;
    margin: 8px 0;
    .player-content {
      height: 100%;
      background: #f2f5f9;
      box-sizing: border-box;
      position: relative;
      .vbw-player{
        border-radius: 0px;
      }
      &-play {
        width: 100%;
        height: 100%;
      }
      &-info {
        position: absolute;
        bottom: 4%;
        left: 2%;
        width: calc(100% - 4%);
        height: 32px;
        display: flex;
        gap: 16px;
        align-items: center;
        font-weight: 500;
        font-size: 18px;
        // color: #000000d9;
        color: #bbb;
        margin-top: 8px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
        /* 避免盖住播放器底部声音/截图/全屏按钮 */
        pointer-events: none;
        z-index: 1;
      }
      &-info-name {
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
      &__hover {
        box-shadow: 0 0 10px 0 rgba(0, 0, 0, 0.1);
      }
    }
  }
  .player-page {
    height: 32px;
    float: right;
    .page-slot {
      text-align: center;
    }
  }
}
</style>
