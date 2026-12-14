import Vue from "vue";
import VueRouter from "vue-router";
Vue.use(VueRouter);

// 常规路由
export const constantRoutes = [
  // 登录
  {
    path: "/login",
    name: "login",
    component: () => import("@/views/login"),
    hidden: true,
  },
  // app下载页
  {
    path: "/download",
    name: "download",
    component: () => import("@/views/download"),
    meta: {
      isScale: false,
    },
    hidden: true,
  },
  // 隐私政策
  {
    path: "/login/privacy",
    name: "loginPrivacy",
    component: () => import("@/views/login/privacy"),
    meta: {
      isScale: false,
    },
    hidden: true,
  },
  // 用户协议
  {
    path: "/login/agreement",
    name: "loginAgreement",
    component: () => import("@/views/login/agreement"),
    meta: {
      isScale: false,
    },
    hidden: true,
  },
  // 误报数据收集页面（collection）
  {
    path: "/collection",
    name: "collection",
    component: () => import("@/views/collection"),
    hidden: true,
  },
  {
    path: "/404",
    component: () => import("@/views/error/404"),
    hidden: true,
  },
];

// 用户路由
export const userRoutes = [
  // 首页
  {
    path: "",
    component: () => import("@/layout"),
    redirect: "user/home",
    children: [
      {
        path: "/user/home",
        component: () => import("@/views/user/home"),
        meta: {
          title: "首页",
          isScreen: true,
        },
      },
    ],
  },
  // 视频设备
  {
    path: "",
    component: () => import("@/layout"),
    redirect: "user/monitor",
    children: [
      {
        path: "/user/monitor",
        component: () => import("@/views/user/monitor"),
        meta: {
          title: "视频设备",
        },
      },
    ],
  },
  // 智能预警
  {
    path: "",
    component: () => import("@/layout"),
    redirect: "user/warning",
    children: [
      {
        path: "/user/warning",
        component: () => import("@/views/user/warning"),
        meta: {
          title: "智能预警",
        },
      },
    ],
  },
  // 视频资源包
  {
    path: "",
    component: () => import("@/layout"),
    redirect: "user/resource",
    children: [
      {
        path: "/user/resource",
        component: () => import("@/views/user/resource"),
        meta: {
          title: "视频资源包",
        },
      },
    ],
  },
  // 统计分析
  {
    path: "",
    component: () => import("@/layout"),
    redirect: "user/statistics",
    children: [
      {
        path: "/user/statistics",
        component: () => import("@/views/user/statistics"),
        meta: {
          title: "统计分析",
        },
      },
    ],
  },
  // 巡店管家（点检配置 / 门店管理 / 用户列表）
  {
    path: "",
    component: () => import("@/layout"),
    redirect: "user/store-manager",
    children: [
      {
        path: "/user/store-manager",
        component: () => import("@/views/user/store-manager"),
        redirect: "/user/store-manager/report/overview",
        meta: {
          title: "巡店管家",
        },
        children: [
          // 点检配置（巡检管理员）
          {
            path: "Inspection-configuration",
            component: () => import("@/views/user/Inspection-configuration"),
            meta: {
              title: "点检配置",
            },
          },
          // 巡检管理员的门店管理
          {
            path: "shop-management",
            component: () => import("@/views/user/shop-management"),
            meta: {
              title: "门店管理",
            },
          },
          // 巡检管理员的用户列表
          {
            path: "user-list",
            component: () => import("@/views/user/user-list"),
            meta: {
              title: "用户列表",
            },
          },
          // 经营报表（左侧二级菜单分组）
          {
            path: "report",
            redirect: "/user/store-manager/report/overview",
          },
          {
            path: "report/overview",
            component: () => import("@/views/user/report/overview"),
            meta: { title: "报表总览" },
          },
          {
            path: "report/day",
            component: () => import("@/views/user/report/period"),
            meta: { title: "日报表", period: "day" },
          },
          {
            path: "report/week",
            component: () => import("@/views/user/report/period"),
            meta: { title: "周报表", period: "week" },
          },
          {
            path: "report/month",
            component: () => import("@/views/user/report/period"),
            meta: { title: "月报表", period: "month" },
          },
          {
            path: "report/year",
            component: () => import("@/views/user/report/period"),
            meta: { title: "年报表", period: "year" },
          },
          {
            path: "report/store-compare",
            component: () => import("@/views/user/report/store-compare"),
            meta: { title: "店铺对比" },
          },
          {
            path: "report/area-compare",
            component: () => import("@/views/user/report/area-compare"),
            meta: { title: "区域对比" },
          },
          {
            path: "report/holiday",
            component: () => import("@/views/user/report/holiday"),
            meta: { title: "节假日报表" },
          },
        ],
      },
    ],
  },
];

// 管理员路由
export const adminRoutes = [
  // 首页
  {
    path: "",
    component: () => import("@/layout"),
    redirect: "admin/home",
    children: [
      {
        path: "/admin/home",
        component: () => import("@/views/admin/home"),
        meta: {
          title: "首页",
          isScreen: true,
        },
      },
    ],
  },
  // 视频设备
  {
    path: "",
    component: () => import("@/layout"),
    redirect: "admin/device",
    children: [
      {
        path: "/admin/device",
        component: () => import("@/views/admin/device"),
        meta: {
          title: "视频设备",
        },
      },
    ],
  },
  // 视频资源包
  {
    path: "",
    component: () => import("@/layout"),
    redirect: "admin/resource",
    children: [
      {
        path: "/admin/resource",
        component: () => import("@/views/admin/resource"),
        meta: {
          title: "视频资源包",
        },
      },
    ],
  },
  // 推送方式配置
  // {
  //   path: "",
  //   component: () => import("@/layout"),
  //   children: [
  //     {
  //       path: "/admin/push-config",
  //       component: () => import("@/views/admin/push-config"),
  //       meta: {
  //         title: "推送方式配置",
  //       },
  //     },
  //   ],
  // },
  // 账号管理
  {
    path: "",
    component: () => import("@/layout"),
    children: [
      {
        path: "/admin/account-management",
        component: () => import("@/views/admin/account-management"),
        meta: {
          title: "账号管理",
        },
      },
    ],
  },
  // AI告警
  // {
  //   path: "",
  //   component: () => import("@/layout"),
  //   children: [
  //     {
  //       path: "/admin/ai-warning",
  //       component: () => import("@/views/admin/ai-warning"),
  //       meta: {
  //         title: "AI告警",
  //       },
  //     },
  //   ],
  // },
  // AI检测
  {
      path: "",
      component: () => import("@/layout"),
      children: [
        {
          path: "/admin/ai-detection",
          component: () => import("@/views/admin/ai-detection"),
          meta: {
            title: "AI检测",
          },
        },
      ],
    },
];

// 地市路由
export const cityRoutes = [
  // 首页
  {
    path: "",
    component: () => import("@/layout"),
    redirect: "city/home",
    children: [
      {
        path: "/city/home",
        component: () => import("@/views/city/home"),
        meta: {
          title: "首页",
          isScreen: true,
        },
      },
    ],
  },
  // 视频设备
  {
    path: "",
    component: () => import("@/layout"),
    redirect: "city/device",
    children: [
      {
        path: "/city/device",
        component: () => import("@/views/admin/device"),
        meta: {
          title: "视频设备",
        },
      },
    ],
  },
  // 视频资源包
  {
    path: "",
    component: () => import("@/layout"),
    redirect: "admin/resource",
    children: [
      {
        path: "/admin/resource",
        component: () => import("@/views/admin/resource"),
        meta: {
          title: "视频资源包",
        },
      },
    ],
  },
  // AI告警
  // {
  //   path: "",
  //   component: () => import("@/layout"),
  //   children: [
  //     {
  //       path: "/admin/ai-warning",
  //       component: () => import("@/views/admin/ai-warning"),
  //       meta: {
  //         title: "AI告警",
  //       },
  //     },
  //   ],
  // },
  // 账号管理
  {
    path: "",
    component: () => import("@/layout"),
    children: [
      {
        path: "/admin/account-management",
        component: () => import("@/views/admin/account-management"),
        meta: {
          title: "账号管理",
        },
      },
    ],
  },
  // // AI告警
  // {
  //   path: "",
  //   component: () => import("@/layout"),
  //   children: [
  //     {
  //       path: "/admin/ai-warning",
  //       component: () => import("@/views/admin/ai-warning"),
  //       meta: {
  //         title: "AI告警",
  //       },
  //     },
  //   ],
  // },
  // AI检测
  {
      path: "",
      component: () => import("@/layout"),
      children: [
        {
          path: "/admin/ai-detection",
          component: () => import("@/views/admin/ai-detection"),
          meta: {
            title: "AI检测",
          },
        },
      ],
    },
];



// 地市路由
export const countyRoutes = [
  // 视频设备
  {
    path: "",
    component: () => import("@/layout"),
    redirect: "city/device",
    children: [
      {
        path: "/city/device",
        component: () => import("@/views/admin/device"),
        meta: {
          title: "视频设备",
        },
      },
    ],
  },
  {
      path: "",
      component: () => import("@/layout"),
      children: [
        {
          path: "/admin/ai-detection",
          component: () => import("@/views/city/ai-detection"),
          meta: {
            title: "AI检测",
          },
        },
      ],
    },
];

const router = new VueRouter({
  routes: constantRoutes,
  mode: "hash",
});

export default router;
