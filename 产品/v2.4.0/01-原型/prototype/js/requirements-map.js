/* AI商企视界 V2.4.0 —— 需求面板数据源（与《AI商企视界V2.4.0功能清单》行级对齐）
 * 本版只保留「告警转工单」、总部账号告警 / 工单只读增量与告警配置（门店维度算法配置）改造。
 * 2.3.1 已交付的总部账号创建、绑定企业、视频合并宫格、报表/门店只读不在本版重复。
 */
(function () {
    "use strict";

    window.REQUIREMENTS_MAP = {
        version: "2.4.0",
        updated: "2026-12-10",

        roleLabels: { platform: "平台", city: "地市", supervisor: "总部", enterprise: "企业" },

        topLabels: { home: "首页", video: "视频设备", resource: "视频资源包", patrol: "巡店管家", account: "账号管理" },

        /* 需求树专用：页面名 → 原型文件 + 目录归属（l1/l2）+ 角色可见性判断依据
         * top/side 对应 js/site.js 的 PC_ROLES；APP 页面用 roles 显式声明可见角色 */
        pageFiles: {
            "AI 告警列表": { file: "alarm-list.html", top: "patrol", side: "alarmlist", l1: "巡店管家", l2: "告警与工单" },
            "工单详情": { file: "work-order-detail.html", top: "patrol", side: "workorders", l1: "巡店管家", l2: "工单管理" },
            "工单列表": { file: "work-orders.html", top: "patrol", side: "workorders", l1: "巡店管家", l2: "工单管理" },
            "用户列表": { file: "roles.html", top: "patrol", side: "users", l1: "巡店管家", l2: "巡店配置" },
            "视频设备": { file: "video-device.html", top: "video", l1: "视频设备", l2: "视频监控" },
            "告警配置": { file: "alarm-work-order-config.html", top: "patrol", side: "autoconfig", l1: "巡店管家", l2: "告警与工单" },
            "告警转工单确认页": { file: "alarm-to-order.html", platform: "app", roles: ["enterprise"], l1: "告警转工单", l2: "告警详情" },
            "待办工单详情": { file: "order-detail.html", platform: "app", roles: ["enterprise"], l1: "工单", l2: "工单详情" },
            "无独立页面（登录提示）": { file: "login.html", platform: "app", roles: ["enterprise", "supervisor"], l1: "账号", l2: "登录拦截" }
        },

        reqs: [
            {
                no: 1, platform: "后端", tops: ["patrol"],
                l1: ["巡店管家"], l2: "告警与工单", l3: "工单来源", point: "来源字段与关联",
                kind: "新增", proto: "无原型（纯后端）", roles: ["enterprise", "platform", "supervisor"],
                pages: [],
                desc: "工单增加来源标识（巡店 / 告警 / 手工）与来源告警；支持多告警合并一单，工单与告警建立关联关系；存量工单默认按历史来源展示。",
                note: ""
            },
            {
                no: 2, platform: "后端", tops: ["patrol"],
                l1: ["巡店管家"], l2: "告警与工单", l3: "告警状态", point: "告警处理状态",
                kind: "新增", proto: "无原型（纯后端）", roles: ["enterprise", "platform", "supervisor"],
                pages: [],
                desc: "告警增加关联工单与处理状态（待处置 / 已转单 / 已处理）；工单关闭时关联告警置为已处理，不改写误报标记。",
                note: "推送、误报字段口径不变"
            },
            {
                no: 3, platform: "后端", tops: ["patrol"],
                l1: ["巡店管家"], l2: "告警与工单", l3: "建单与合并", point: "人工下发与自动建单",
                kind: "新增", proto: "后端+前端（原型已完成）", roles: ["enterprise", "platform"],
                pages: ["AI 告警列表", "告警配置"],
                desc: "告警详情可手工下发工单；开启算法即产生告警，该算法单独开启「自动建单」（默认关闭）后由告警回调自动触发。同设备 + 同算法在固定 30 分钟窗口内合并至同一工单。",
                note: "合并窗口固定 30 分钟，不提供配置入口；不做企业级自动建单总开关"
            },
            {
                no: 4, platform: "后端", tops: ["patrol"],
                l1: ["巡店管家"], l2: "告警与工单", l3: "门店定位", point: "告警反查门店",
                kind: "新增", proto: "无原型（纯后端）", roles: ["enterprise", "platform"],
                pages: [],
                desc: "按设备反查当前有效门店绑定；可唯一确定时生成工单，存在多条有效绑定或无法定位时不自动建单，转人工处理。",
                note: "设备换店遗留绑定需排除"
            },
            {
                no: 5, platform: "后端", tops: ["patrol"],
                l1: ["巡店管家"], l2: "告警与工单", l3: "指派与回写", point: "承接人与状态回写",
                kind: "新增", proto: "后端+前端（原型已完成）", roles: ["enterprise", "platform", "supervisor"],
                pages: ["工单详情"],
                desc: "工单下发时默认指派该门店的默认负责人（门店员工），可改选门店其他员工或保持待指派；该店未设置默认负责人时默认待指派；处理、审核、关闭全流程写操作日志；关闭时回写告警已处理。",
                note: "每个门店最多 1 名默认负责人"
            },
            {
                no: 6, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家", "告警配置"], l2: "告警与工单", l3: "算法配置", point: "门店维度算法订阅与自动建单",
                kind: "改造", proto: "PC原型（已完成）", roles: ["enterprise", "platform", "supervisor"],
                pages: ["告警配置"],
                desc: "「巡店管家 → 告警与工单 → 告警配置」作为门店维度算法配置入口：按企业 → 算法 → 门店逐层展示，按算法开启「自动建单」（滑块，默认关闭）；门店可单独关闭参与，操作列「门店详情」进入该算法全部门店（检测规则 + 参与开关）。统一算法库（10 个算法，本页只展示 8 个告警算法；排队 / 区域仅统计不产生告警）；合并窗口固定 30 分钟（前端不展示）；门店级资源包门禁（门店未开通 / 到期时该门店不参与检测与自动建单，补包自动恢复）；规则覆盖与告警状态分列展示：参与门店均未配置规则时标注不产生告警。",
                note: "视频设备保留原有算法配置入口；总部账号只读"
            },
            {
                no: 7, platform: "数据库", tops: ["patrol"],
                l1: ["巡店管家"], l2: "数据变更", l3: "表结构", point: "2.4.0 DDL",
                kind: "新增", proto: "无原型（纯后端）", roles: [],
                pages: [],
                desc: "工单表增加来源与主告警；新建工单-告警关联表；告警表增加关联工单与处理状态；补齐查询索引。账号类型与总部-企业绑定表沿用 2.3.1，不重复变更。",
                note: "一次冻结，存量数据走默认值"
            },
            {
                no: 8, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家"], l2: "工单管理", l3: "工单详情", point: "告警来源工单详情",
                kind: "新增", proto: "PC原型（已完成）", roles: ["enterprise", "platform", "supervisor"],
                pages: ["工单详情"],
                desc: "工单详情展示基本信息、来源告警（抓拍图、算法、设备、告警时间、关联告警数）、问题描述与整改要求、处理记录时间线；PC 端为只读视图，不展示指派 / 改派 / 审核 / 驳回按钮，写操作统一在 APP 端工单详情完成；总部账号同样只读。",
                note: ""
            },
            {
                no: 9, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家"], l2: "工单管理", l3: "工单列表", point: "工单列表",
                kind: "新增", proto: "PC原型（已完成）", roles: ["enterprise", "platform", "supervisor"],
                pages: ["工单列表"],
                desc: "按状态、来源、门店筛选工单；列表展示来源标识（巡店 / 告警 / 手工）、状态、承接人、超时标记；支持进入详情；平台 / 总部增加「全部企业」跨企业模式，展示企业列并按绑定企业范围汇总。",
                note: "全部企业模式只读"
            },
            {
                no: 10, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家"], l2: "告警与工单", l3: "告警列表", point: "手工下发工单入口",
                kind: "改造", proto: "PC原型（已完成）", roles: ["enterprise", "platform"],
                pages: ["AI 告警列表"],
                desc: "告警列表与告警详情增加「手工下发工单」；列表新增「建单方式」列（AI 自动 / 人工），取告警产生时的自动建单配置快照，待处置 + AI 自动时标注「未生效」提示；已转单告警展示关联工单，避免重复下发；总部账号不展示该入口。",
                note: ""
            },
            {
                no: 11, platform: "APP", tops: [],
                l1: ["告警转工单"], l2: "告警详情", l3: "", point: "告警转工单确认页",
                kind: "新增", proto: "APP原型（已完成）", roles: ["enterprise"],
                pages: ["告警转工单确认页"],
                desc: "告警详情进入转工单页，预填门店、分类、严重程度、问题描述、整改要求与处理时限；提示同设备同算法 30 分钟内 N 条告警将合并；确认后生成工单并跳转工单详情。",
                note: ""
            },
            {
                no: 12, platform: "APP", tops: [],
                l1: ["工单"], l2: "工单详情", l3: "", point: "工单来源告警标识",
                kind: "改造", proto: "APP原型（已完成）", roles: ["enterprise"],
                pages: ["待办工单详情"],
                desc: "工单详情在基本信息中展示来源标识（巡店 / 告警 / 手工）；来源为告警时增加「告警来源」区块，展示算法、设备、告警时间与抓拍图。",
                note: "基本信息已增加「来源」行"
            },
            {
                no: 13, platform: "APP", tops: [],
                l1: ["账号"], l2: "登录拦截", l3: "", point: "总部账号 APP 拦截",
                kind: "改造", proto: "APP原型（登录页提示）", roles: ["supervisor"],
                pages: ["无独立页面（登录提示）"],
                desc: "总部账号登录 APP 时提示「请使用 PC 端」，不做角色兜底进入巡店流程。",
                note: "登录页已按总部手机号拦截并提示"
            },
            {
                no: 14, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家"], l2: "总部账号", l3: "告警与工单", point: "告警 / 工单只读增量",
                kind: "新增", proto: "PC原型（已完成）", roles: ["supervisor"],
                pages: ["AI 告警列表", "工单列表", "工单详情"],
                desc: "总部账号在 AI 告警列表、工单列表、工单详情只读查看绑定企业范围数据；工单列表支持「全部企业」并展示企业列；不展示下发、指派、改派、审核、驳回等写入口。视频设备保留原有算法配置（总部只读），告警配置页总部只读、无写入口。",
                note: "账号创建、绑定企业、视频合并宫格、报表/门店只读已在 2.3.1 交付，本版不重复"
            },
            {
                no: 15, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家"], l2: "巡店配置", l3: "用户列表", point: "门店默认负责人",
                kind: "新增", proto: "PC原型（已完成）", roles: ["enterprise"],
                pages: ["用户列表", "AI 告警列表", "工单列表", "工单详情"],
                desc: "门店员工仅绑定 1 家门店，同店可多人；用户列表门店为第一列，搜索栏支持按门店筛选；列表提供「默认负责人」滑块，即时保存，每个门店最多 1 人，开启时自动关闭同店其他员工；调店、删除或取消绑定自动清除默认负责人，不自动转移。自动建单与人工下发默认指派该负责人，未设置时转待指派；修改不影响历史工单。",
                note: "系统无「店长」角色，统一为门店员工 + 默认负责人"
            },
            {
                no: 16, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家", "告警配置"], l2: "告警与工单", l3: "环境事件算法", point: "算法开放",
                kind: "新增", proto: "PC原型（已完成）", roles: ["platform", "enterprise"],
                pages: ["告警配置"],
                desc: "环境事件智能下的遗留检测、移动侦测、徘徊检测、整洁检测从「后续版本」放开为可配置；新增门店合规智能（未佩戴口罩 / 垃圾桶满溢 / 人员离岗 / 地面湿滑），统一使用 js/algo-library.js 算法库；在告警配置按算法开启自动建单并由门店参与，合并窗口固定 30 分钟、门店资源包不可用时该门店不参与检测；检测规则以门店摄像头配置为准，未配置规则的门店不产生告警。",
                note: "总部账号只读，不展示写操作入口"
            },
            {
                no: 17, platform: "PC", tops: ["video"],
                l1: ["视频设备"], l2: "视频监控", l3: "算法配置", point: "资源包算法授权",
                kind: "新增", proto: "PC原型（已完成）", roles: ["platform", "city", "enterprise", "supervisor"],
                pages: ["视频设备"],
                desc: "摄像头算法配置抽屉默认带出该摄像头已绑定的资源包，并展示全部算法：属于当前资源包的算法可正常开关；不属于当前资源包的算法置灰不可操作，标记「当前资源包未包含该算法」，点击提示「当前资源包未包含该算法，请更换资源包」；切换资源包后，包外已开启的算法自动关闭；摄像头未绑定资源包时提示先选择资源包。总部账号只读，不展示保存入口。",
                note: "2.3.1 原型已具备交互，本版需开发补齐；总部账号只读"
            }
        ]
    };
})();
