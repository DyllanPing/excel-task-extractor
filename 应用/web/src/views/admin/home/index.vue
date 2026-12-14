<!--
 - @author changzhu
 - @time 2024/8/27
 - @description 首页admin页面
-->
<template>
  <div
    class="home"
    :class="{ 'is-big-screen': isBigScreenHome }"
  >
    <!-- 大屏模式隐藏通知公告条；退出大屏后恢复 -->
    <vbw-announcement-bar v-if="!isBigScreenHome" />
    <!--    统计数据   -->
    <StatisticData class="statistic-data"/>
    <!--    图标数据   -->
    <div class="data-screen">
      <!--   地市数据    -->
      <CityData class="city-data" />
      <div class="data-trend">
        <!--   今日告警数据  -->
        <ResourceAlarm class="today-alarm-data" />
        <!--   数据变换趋势  -->
        <DataChangeTrend class="data-change-trend" />
      </div>
    </div>
    <vbw-announcement-dialog v-if="!isBigScreenHome" />
  </div>
</template>

<script>
import StatisticData from "./components/statistic-data"
import CityData from "./components/city-data"
import ResourceAlarm from "./components/resource-alarm"
import DataChangeTrend  from "./components/data-change-trend";
export default {
  name: "AdminHome",
  components: {
    CityData,
    ResourceAlarm,
    DataChangeTrend,
    StatisticData
  },
  data() {
    return {
      // 头部菜单是否展开（false = 大屏模式）
      isDownMenu: true,
    };
  },
  computed: {
    // 大屏首页且处于大屏模式时隐藏公告条
    isBigScreenHome() {
      return !!this.$route.meta.isScreen && !this.isDownMenu;
    },
  },
  mounted() {
    this.$eventBus.$on("layout::header::isDownMenu", this.onDownMenuChange);
  },
  beforeDestroy() {
    this.$eventBus.$off("layout::header::isDownMenu", this.onDownMenuChange);
  },
  methods: {
    onDownMenuChange(val) {
      this.isDownMenu = val;
    },
  },
}
</script>

<style scoped lang="scss">
.home {
  width: 100%;
  height: 100%;
  position: relative;
  padding-top: 45px;
  &.is-big-screen {
    padding-top: 0;
  }
  .statistic-data{
    height: 100px;
    width: 100%;
    margin-bottom: 16px;
  }
  .data-screen{
    display:flex;
    justify-content: space-between;
    width: 100%;
    height: calc(100% - 116px);
    .city-data{
      height: 100%;
      width: 1022px;
    }
    .data-trend{
      width: 834px;
      height: 100%;
      .today-alarm-data{
        width: 100%;
        height: 340px;
        margin-bottom: 16px;
      }
      .data-change-trend{
        height: calc(100% - 356px);
        width: 100%;
      }
    }
  }
}
</style>
