<!--
 - @author changzhu
 - @time 2024/8/27
 - @description 数据地图预览、地市数据分布
-->
<template>
  <div class="city-data">
    <vbw-title title="数据地图总览" />
    <!-- 地图 -->
    <div class="map">
      <img
        v-if="!isHunanMap && !isCityAccount"
        @click="onBackHunan"
        class="back-icon"
        src="@/assets/images/admin/home/map_back.png"
        alt="地图返回"
      />
      <div id="centerMap" ref="centerMap" />
    </div>
    <!-- 地市信息 -->
    <vbw-title title="地市数据分布" />
    <!-- 地市echarts -->
    <div id="barMap" ref="barMap" />
  </div>
</template>

<script>
import { mapGetters } from "vuex";
import { getRegionCount, getCountryCount } from "@/api/admin/home";

// 湖南省地市与 map json 的对应（用于根据 regionId 默认显示本地市）
const CITY_LIST = [
  { name: "长沙", value: "changsha" },
  { name: "株洲", value: "zhuzhou" },
  { name: "湘潭", value: "xiangtan" },
  { name: "衡阳", value: "hengyang" },
  { name: "邵阳", value: "shaoyang" },
  { name: "岳阳", value: "yueyang" },
  { name: "常德", value: "changde" },
  { name: "张家界", value: "zhangjiajie" },
  { name: "益阳", value: "yiyang" },
  { name: "郴州", value: "chenzhou" },
  { name: "永州", value: "yongzhou" },
  { name: "怀化", value: "huaihua" },
  { name: "娄底", value: "loudi" },
  { name: "湘西", value: "xiangxi" },
];

export default {
  name: "CityData",
  data() {
    return {
      // 存储地图echarts实例
      myChart: null,
      // 存储地市数据echarts实例
      barChart: null,
      // 市级图标
      IMAGE_CITY: require("@/assets/images/admin/home/city_icon.png"),
      // 市级小图标
      IMAGE_CITY_POSITION: require("@/assets/images/admin/home/city_position.png"),
      // 区县级小图标
      IMAGE_COUNTY_POSITION: require("@/assets/images/admin/home/county_position.png"),
      // 区级图标
      IMAGE_COUNTY: require("@/assets/images/admin/home/county_icon.png"),
      // 存储地图数据
      mapData: [],
      // 默认区域
      cityName: "hunan",
      // 是否为湖南省地图
      isHunanMap: true,
      // 存储地图数据
      cityDate: [],
    };
  },
  computed: {
    ...mapGetters(["regionId", "isCityAccount"]),
  },
  mounted() {
    // 获取地图数据
    this.getMapCount();
  },
  methods: {
    /**
     * 获取地图数据
     */
    getMapCount() {
      getRegionCount().then((res) => {
        this.cityDate = this.appMenu = res.data.map((item) => ({
          ...item,
          name: item.region,
          value: item.userRate + item.resourceRate,
          icon: this.IMAGE_CITY_POSITION,
        }));
        this.hunanDate = this.cityDate;
        // 根据登录用户 regionId（六位）默认显示本地市：取前四位与地市 regionCode 匹配
        const localCity = this.getLocalCityByRegionId();
        if (localCity) {
          this.cityName = localCity.value;
          this.isHunanMap = false;
          getCountryCount({ regionCode: localCity.regionCode }).then((countyRes) => {
            this.cityDate = countyRes.data.map((item) => ({
              ...item,
              name: item.region,
              value: item.userRate + item.resourceRate,
              icon: this.IMAGE_COUNTY_POSITION,
            }));
            this.getEcharts();
            this.getBarEcharts();
          });
        } else {
          this.getEcharts();
          this.getBarEcharts();
        }
      });
    },
    /**
     * 根据用户 regionId 解析出默认本地市（与 getEcharts 中 city 列表一致）
     * regionId 为六位字符串，前四位为地市编码
     */
    getLocalCityByRegionId() {
      if (!this.regionId || typeof this.regionId !== "string") return null;
      const code4 = this.regionId.slice(0, 4);
      const item = (this.hunanDate || this.cityDate || []).find(
        (d) => String(d.regionCode || "").slice(0, 4) === code4 || String(d.regionCode) === code4
      );
      if (!item) return null;
      const city = CITY_LIST.find((c) => c.name === item.region || c.name === item.name);
      return city ? { ...city, regionCode: item.regionCode } : null;
    },
    /**
     * 绘制echarts-地图
     */
    getEcharts() {
      // 清除画布
      this.myChart?.dispose();
      const city = CITY_LIST;
      // 地图json
      const mapJson = require("@/views/admin/home/json/" + this.cityName + ".json");
      this.myChart = this.$echarts.init(this.$refs.centerMap);
      this.$echarts.registerMap("map", mapJson);
      // 图表的配置项和数据
      const option = {
        name: "map",
        // 提示框
        tooltip: {
          trigger: "item",
        },
        // 地图坐标系
        geo: [
          {
            map: "map",
            // 当前缩放比例
            zoom: 1.2,
            // 长宽比
            aspectScale: 1,
            // 取消高亮状态
            emphasis: {
              disabled: true,
            },
            // 选中状态
            selectedMode: false,
            // 地图区域样式
            itemStyle: {
              // 线宽
              borderWidth: 3,
              // 变宽颜色
              borderColor: "#FFFFFF",
              // 区域颜色
              areaColor: "#BFF1FD",
            },
            // 文本标签
            label: {
              // 内容
              formatter: (params) => {
                if (city.find((item) => item.name === params.name)) {
                  return "{cityIcon|}{cValue|" + params.name + "}";
                } else {
                  return "{countyIcon|}{cValue|" + params.name + "}";
                }
              },
              // 样式
              rich: {
                cityIcon: {
                  height: 12,
                  width: 12,
                  backgroundColor: {
                    image: this.IMAGE_CITY,
                  },
                },
                countyIcon: {
                  height: 12,
                  width: 12,
                  backgroundColor: {
                    image: this.IMAGE_COUNTY,
                  },
                },
                cValue: {
                  padding: [0, 0, 0, 6],
                  fontFamily: "PingFangSC-Medium",
                  fontWeight: 500,
                  fontSize: 12,
                  color: "#1A3C8D",
                },
              },
              show: true,
            },
            // 提示框
            tooltip: {
              show: true,
              trigger: "item",
              // 鼠标悬浮触发
              triggerOn: "mousemove",
              // 是否永远显示提示框内容
              alwaysShowContent: true,
              // 背景颜色
              backgroundColor: "#FFFFFF",
              // 内边距
              padding: [16, 16, 16, 16],
              // 位置
              position: [730, 16],
              // 变宽颜色
              borderColor: "transparent",
              // 文本内容
              formatter: function (params) {
                return `<div class="map-info">
                          <div class="title">
                            <img class="title-img" src=${params.data.icon} alt="地区图标"/>
                            <div class="title-name">
                              ${params.name}
                            </div>
                          </div>
                          <div class="info">
                            <div class="info-title">
                              <div class="info-title-img"></div>
                              <span class="info-title-name"> 用户量 </span>
                            </div>
                            <div class="info-count">
                              <span class="info-count-num">
                                ${params.data.userCount}
                              <span>
                              <span class="info-count-unit">个</span>
                              <span class="info-count-rate">
                                ${(params.data.userRate * 100).toFixed(0)}%
                              </span>
                            </div>
                          </div>
                          <div class="info resource">
                            <div class="info-title">
                              <div class="info-title-img red"></div>
                              <span class="info-title-name"> 资源包量 </span>
                            </div>
                            <div class="info-count">
                              <span class="info-count-num">
                                ${params.data.resourceCount}
                              <span>
                              <span class="info-count-unit">个</span>
                              <span class="info-count-rate">
                                ${(params.data.resourceRate * 100).toFixed(0)}%
                              </span>
                            </div>
                          </div>
                        </div>`;
              },
            },
          },
        ],
        // 地图色值范围
        visualMap: {
          type: "continuous",
          min: 0,
          max: 1,
          show: false,
          // 大小范围
          range: [0, 1],
          // 颜色
          inRange: {
            color: ["#BFF1FD", "#ADD2FF", "#7F9AD1"],
          },
        },
        series: [
          {
            type: "map",
            map: mapJson,
            geoIndex: 0,
            // 取消高亮状态
            emphasis: {
              disabled: true,
            },
            // 选中状态
            selectedMode: false,
            // 地图数据
            data: this.cityDate.map((item) => {
              return item;
            }),
          },
        ],
      };
      this.myChart.setOption(option);
      // 地图鼠标点击
      this.myChart.on("click", (params) => {
        // 地市账号仅允许查看本地市地图，不允许切换到其他地市
        if (this.isCityAccount) return;
        const isCity = city.find((item) => item.name === params.name);
        this.cityName = isCity ? isCity.value : "";
        // 当点击市级时
        if (isCity) {
          this.isHunanMap = false;
          // 获取区县级数据
          getCountryCount({ regionCode: params.data.regionCode }).then(
            (res) => {
              this.cityDate = res.data.map((item) => ({
                ...item,
                name: item.region,
                value: item.userRate + item.resourceRate,
                icon: this.IMAGE_COUNTY_POSITION,
              }));
              this.getEcharts();
              this.getBarEcharts();
            }
          );
        }
      });
    },
    /**
     * 绘制echarts-柱形图
     */
    getBarEcharts() {
      this.barChart = this.$echarts.init(this.$refs.barMap);
      const barOption = {
        // echarts位置
        grid: {
          left: "0",
          right: "0",
          bottom: "3%",
          top: "10%",
          // 是否包含坐标轴的刻度标签
          containLabel: true,
        },
        // 提示框
        tooltip: {
          trigger: "axis",
          // 指示器
          axisPointer: {
            type: "line",
            // 线样式
            lineStyle: {
              color: "#2D68F6",
              width: 1,
            },
          },
          padding: [12, 11, 19, 12],
          formatter: (params) => {
            return params
              .map((item, index) => {
                let re = "";
                if (index === 0) re += `<div class="name">${item.name}</div>`;
                re += ` <div class="data">
                          <div class="circle" style="background:${item.color.colorStops[0].color};"></div>
                          <div class="title">${item.seriesName}</div>
                          <div class="num">${item.value}个</div>
                          </br>
                      </div>  `;
                return re;
              })
              .join("");
          },
        },
        legend: {
          right: 0,
          top: -4,
          itemWidth: 12,
          itemHeight: 12,
          data: ["用户量", "资源包量"],
        },
        xAxis: [
          {
            type: "category",
            data: this.cityDate.map((item) => {
              return item.name;
            }),
            axisTick: {
              show: false,
            },
            axisLabel: {
              fontWeight: 400,
              fontSize: 12,
              color: "#000000a6",
            },
            axisLine: {
              lineStyle: {
                color: "#0000001a",
                width: 1,
                type: "solid",
              },
            },
          },
        ],
        yAxis: [
          {
            type: "value",
            splitLine: {
              // Y轴-分隔线
              show: true,
              lineStyle: {
                color: "#0000001a",
                type: [10, 5],
                dashOffset: 5,
              },
            },
            min: 0,
            minInterval: 1,
            axisLabel: {
              fontWeight: 400,
              fontSize: 12,
              color: "#00000073",
            },
          },
        ],
        series: [
          {
            type: "bar",
            name: "用户量",
            data: this.cityDate.map((item) => {
              return item.userCount;
            }),
            barWidth: 16,
            itemStyle: {
              color: new this.$echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 1, color: "#2D68F6" },
                { offset: 0, color: "#9FBCFF" },
              ]),
            },
          },
          {
            type: "bar",
            name: "资源包量",
            data: this.cityDate.map((item) => {
              return item.resourceCount;
            }),
            barWidth: 16,
            itemStyle: {
              color: new this.$echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 1, color: "#FF4E4E" },
                { offset: 0, color: "#FFA3A3" },
              ]),
            },
          },
        ],
      };
      this.barChart.setOption(barOption);
    },
    /**
     * 地图返回
     */
    onBackHunan() {
      // 地市账号不允许返回到湖南省地图
      if (this.isCityAccount) return;
      this.isHunanMap = true;
      this.cityName = "hunan";
      this.cityDate = this.hunanDate;
      this.getEcharts();
      this.getBarEcharts();
    },
  },
};
</script>

<style scoped lang="scss">
.city-data {
  width: 100%;
  height: 100%;
  border-radius: 8px;
  background-color: #ffffff;
  padding: 16px;
  .map {
    margin: 12px 0;
    width: 990px;
    height: 440px;
    border-radius: 8px;
    background-image: url("~@/assets/images/admin/home/map_background.png");
    background-size: 100% 100%;
    position: relative;
    .back-icon {
      cursor: pointer;
      position: absolute;
      width: 32px;
      height: 32px;
      left: 16px;
      top: 16px;
      z-index: 99;
    }
    #centerMap {
      width: 100%;
      height: 100%;
      ::v-deep .map-info {
        width: 210px;
        .title {
          display: flex;
          align-items: center;
          margin-bottom: 17px;
          &-img {
            width: 12px;
            height: 12px;
          }
          &-name {
            margin-left: 13px;
            font-family: PingFangSC-Medium;
            font-weight: 500;
            font-size: 16px;
            color: #000000d9;
          }
        }
        .info {
          display: flex;
          align-items: center;
          margin-bottom: 12px;
          justify-content: space-between;
          &-title {
            display: flex;
            align-items: center;
            &-img {
              width: 12px;
              height: 12px;
              background: #2d68f6;
              border-radius: 2px;
            }
            &-img.red {
              background: #ff4e4e;
            }
            &-img.blue {
              background: #2d68f6;
            }
            &-name {
              font-weight: 400;
              font-size: 16px;
              color: #000000a6;
              margin-left: 12px;
            }
          }
          &-count {
            display: flex;
            align-items: center;
            &-num {
              font-family: DINAlternate-Bold;
              font-weight: 700;
              font-size: 20px;
              color: #000000d9;
            }
            &-unit {
              font-weight: 400;
              font-size: 16px;
              color: #000000a6;
              margin-right: 12px;
            }
            &-rate {
              width: 56px;
              height: 24px;
              background: #f2f5f9;
              border-radius: 3px;
              font-family: PingFangSC-Medium;
              font-weight: 500;
              font-size: 14px;
              color: #1848b9a6;
              padding: 4px 8px;
            }
          }
        }
        .info.resource {
          margin-bottom: 0;
        }
      }
    }
  }
  #barMap {
    width: 990px;
    height: calc(100% - 494px);
    ::v-deep .name {
      font-weight: 400;
      font-size: 12px;
      color: rgba(0, 0, 0, 0.65);
      margin-bottom: 12px;
    }
    ::v-deep .data {
      margin-top: 0;
      display: flex;
      align-items: center;
      .circle {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        display: inline-block;
        margin-right: 8px;
      }
      .title {
        font-weight: 400;
        font-size: 12px;
        color: #000000a6;
        width: 48px;
        margin-right: 35px;
      }
      .num {
        font-family: PingFangSC-Medium;
        font-weight: 500;
        font-size: 12px;
        color: #000000a6;
      }
    }
  }
}
</style>
