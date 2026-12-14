import Vue from "vue";
import * as echarts from "echarts/core";
import { BarChart, LineChart, MapChart, PieChart } from "echarts/charts";
import {
  DataZoomComponent,
  GeoComponent,
  GridComponent,
  LegendComponent,
  TooltipComponent,
  VisualMapComponent,
} from "echarts/components";
// import { LabelLayout, UniversalTransition } from "echarts/features";
import { CanvasRenderer } from "echarts/renderers";

echarts.use([
    BarChart,
    LineChart,
    MapChart,
    PieChart,
    GridComponent,
    TooltipComponent,
    LegendComponent,
    VisualMapComponent,
    GeoComponent,
    DataZoomComponent,
    CanvasRenderer,
]);

Vue.prototype.$echarts = echarts;
