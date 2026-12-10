/* AI商企视界 V2.4.0 —— 需求面板数据源（与《AI商企视界V2.4.0功能清单》行级对齐）
 * 本版只保留「告警转工单」、总部账号告警 / 工单只读增量与 AI巡检配置改造。
 * 2.3.1 已交付的总部账号创建、绑定企业、视频合并宫格、报表/门店只读不在本版重复。
 */
(function () {
    "use strict";

    window.REQUIREMENTS_MAP = {
        version: "2.4.0",
        updated: "2026-12-07",

        roleLabels: { platform: "平台", city: "地市", supervisor: "总部", enterprise: "企业" },

        topLabels: { home: "首页", video: "视频设备", resource: "视频资源包", patrol: "巡店管家", account: "账号管理" },

        /* 需求树专用：页面名 → 原型文件 + 目录归属（l1/l2）+ 角色可见性判断依据
         * top/side 对应 js/site.js 的 PC_ROLES；APP 页面用 roles 显式声明可见角色 */
        pageFiles: {
            "告警查询": { file: "alarm-list.html", top: "patrol", side: "alarmlist", l1: "巡店管家", l2: "告警与工单" },
            "AI巡检配置": { file: "alarm-work-order-config.html", top: "patrol", side: "autoconfig", l1: "巡店管家", l2: "告警与工单" },
            "工单详情": { file: "work-order-detail.html", top: "patrol", side: "workorders", l1: "巡店管家", l2: "工单管理" },
            "工单管理": { file: "work-orders.html", top: "patrol", side: "workorders", l1: "巡店管家", l2: "工单管理" },
            "用户列表": { file: "roles.html", top: "patrol", side: "users", l1: "巡店管家", l2: "巡店配置" },
            "视频设备": { file: "video-device.html", top: "video", l1: "视频设备", l2: "算法配置" },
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
                desc: "告警增加关联工单与处理状态（未处理 / 已转单 / 已处理）；工单关闭时关联告警置为已处理，不改写误报标记。",
                note: "推送、误报字段口径不变"
            },
            {
                no: 3, platform: "后端", tops: ["patrol"],
                l1: ["巡店管家"], l2: "告警与工单", l3: "建单与合并", point: "人工下发与自动建单",
                kind: "新增", proto: "后端+前端（原型已完成）", roles: ["enterprise", "platform"],
                pages: ["告警查询", "AI巡检配置"],
                desc: "告警详情可人工下发工单；开启自动建单后由告警回调自动触发。同设备 + 同算法在 30 分钟窗口内合并至同一工单。",
                note: "合并窗口可按企业 / 算法配置"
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
                no: 6, platform: "后端", tops: ["patrol"],
                l1: ["巡店管家"], l2: "告警与工单", l3: "AI巡检配置", point: "多企业 / 算法 / 门店继承与批量配置",
                kind: "新增", proto: "PC原型（已完成）", roles: ["enterprise", "platform", "supervisor"],
                pages: ["AI巡检配置"],
                desc: "平台与总部以「企业列表 → 企业详情」配置：平台覆盖全部企业，总部仅绑定企业且可写；企业账号直达本企业详情。企业内按「总开关 → 算法 → 门店例外」三层继承，合并窗口支持企业默认 + 门店覆盖（单向覆盖：企业关闭算法后门店不能单独开启）。平台/总部可多选本页企业，执行「批量启用算法 / 批量停用算法 / 批量设置合并窗口」，批量仅作用于本页选中企业，不覆盖已有门店例外；开关即时保存并支持撤销，窗口数值显式保存；列表顶部展示企业总数与数据范围，筛选含企业 / 状态 / 算法与重置筛选，表格提供操作列「配置」，支持页码分页，展示门店数、启用算法、例外门店与最近变更。",
                note: "总部账号告警 / 工单业务操作仍只读；AI巡检配置为总部可写例外，范围限绑定企业"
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
                l1: ["巡店管家"], l2: "工单管理", l3: "工单列表", point: "工单管理列表",
                kind: "新增", proto: "PC原型（已完成）", roles: ["enterprise", "platform", "supervisor"],
                pages: ["工单管理"],
                desc: "按状态、来源、门店筛选工单；列表展示来源标识（巡店 / 告警 / 手工）、状态、承接人、超时标记；支持进入详情；平台 / 总部增加「全部企业」跨企业模式，展示企业列并按绑定企业范围汇总。",
                note: "全部企业模式只读"
            },
            {
                no: 10, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家"], l2: "告警与工单", l3: "告警列表", point: "下发工单入口",
                kind: "改造", proto: "PC原型（已完成）", roles: ["enterprise", "platform"],
                pages: ["告警查询"],
                desc: "告警列表与告警详情增加「下发工单」；已转单告警展示关联工单，避免重复下发；总部账号不展示该入口。",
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
                pages: ["告警查询", "工单管理", "工单详情"],
                desc: "总部账号在告警查询、工单管理、工单详情只读查看绑定企业范围数据；工单列表支持「全部企业」并展示企业列；不展示下发、指派、改派、审核、驳回等写入口。AI巡检配置按 #6 对总部开放，范围限绑定企业。",
                note: "账号创建、绑定企业、视频合并宫格、报表/门店只读已在 2.3.1 交付，本版不重复"
            },
            {
                no: 15, platform: "PC", tops: ["video"],
                l1: ["视频设备"], l2: "设备列表", l3: "删除设备", point: "全角色删除入口",
                kind: "改造", proto: "无原型（纯前端）", roles: ["platform", "city", "enterprise"],
                pages: [],
                desc: "视频设备列表为平台、地市、企业账号增加「删除设备」按钮（企业账号已有该功能，本次统一入口与交互）；删除前二次确认，删除后设备移出列表并同步释放资源包关联。总部账号维持只读，不展示删除入口。",
                note: "总部账号按只读规则不开放删除"
            },
            {
                no: 16, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家"], l2: "巡店配置", l3: "用户列表", point: "门店默认负责人",
                kind: "新增", proto: "PC原型（已完成）", roles: ["enterprise"],
                pages: ["用户列表", "告警查询", "AI巡检配置", "工单管理", "工单详情"],
                desc: "门店员工仅绑定 1 家门店，同店可多人；用户列表门店为第一列，搜索栏支持按门店筛选；列表提供「默认负责人」滑块，即时保存，每个门店最多 1 人，开启时自动关闭同店其他员工；调店、删除或取消绑定自动清除默认负责人，不自动转移。自动建单与人工下发默认指派该负责人，未设置时转待指派；修改不影响历史工单。",
                note: "系统无「店长」角色，统一为门店员工 + 默认负责人"
            },
            {
                no: 17, platform: "PC", tops: ["video"],
                l1: ["视频设备"], l2: "算法配置", l3: "环境事件算法", point: "算法开放",
                kind: "新增", proto: "PC原型（已完成）", roles: ["platform", "city", "enterprise"],
                pages: ["视频设备"],
                desc: "环境事件智能下的遗留检测、移动侦测、徘徊检测、整洁检测从「后续版本」放开为可配置；支持算法启停、检测区域/检测线、生效时间、持续时长与资源包约束；华为相机侧由系统后台自动对接。",
                note: "总部账号只读，不展示算法配置入口"
            }
        ]
    };
})();
