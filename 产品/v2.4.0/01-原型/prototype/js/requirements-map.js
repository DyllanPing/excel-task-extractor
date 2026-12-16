/* AI商企视界 V2.4.0 —— 需求面板数据源（与《AI商企视界V2.4.0功能清单》行级对齐）
 * 本版为 2.3.0 的增量小版本，新增「总部账号」角色，并承接原 2.3.0 视频设备算法配置调整；面板只列本版增量条目。
 * 一级模块 = 产品顶部导航模块；二级模块 = 功能清单业务域；功能点 = 具体功能。
 */
(function () {
    "use strict";

    window.REQUIREMENTS_MAP = {
        version: "2.4.0",
        updated: "2026-12-16",

        roleLabels: { platform: "平台", city: "地市", supervisor: "总部", enterprise: "企业" },

        topLabels: { home: "首页", video: "视频设备", warn: "智能预警", resource: "视频资源包", analysis: "统计分析", patrol: "巡店管家", account: "账号管理" },

        /* 需求树专用：页面名 → 原型文件 + 目录归属（l1/l2）+ 角色可见性判断依据
         * top/side 对应 js/site.js 的 PC_ROLES；APP 页面用 roles 显式声明可见角色 */
        pageFiles: {
            "首页": { file: "index.html", top: "home", l1: "首页", l2: "总部账号" },
            "账号管理": { file: "account-management.html", top: "account", l1: "账号管理", l2: "总部账号" },
            "视频设备": { file: "video-device.html", top: "video", l1: "视频设备", l2: "总部视图" },
            "视频资源包": { file: "resource-package.html", top: "resource", l1: "视频资源包", l2: "总部视图" },
            "巡店管家": { file: "report-overview.html", top: "patrol", side: "overview", l1: "巡店管家", l2: "经营报表" },
            "点检配置": { file: "inspection-config.html", top: "patrol", side: "inspection", l1: "巡店管家", l2: "点检配置" },
            "门店管理": { file: "store-management.html", top: "patrol", side: "storemgmt", l1: "巡店管家", l2: "门店管理" },
            "用户列表": { file: "roles.html", top: "patrol", side: "users", l1: "巡店管家", l2: "用户列表" },
            "报表总览": { file: "report-overview.html", top: "patrol", side: "overview", l1: "巡店管家", l2: "经营报表" },
            "日报表": { file: "report-period.html", period: "day", top: "patrol", side: "day", l1: "巡店管家", l2: "经营报表" },
            "周报表": { file: "report-period.html", period: "week", top: "patrol", side: "week", l1: "巡店管家", l2: "经营报表" },
            "月报表": { file: "report-period.html", period: "month", top: "patrol", side: "month", l1: "巡店管家", l2: "经营报表" },
            "年报表": { file: "report-period.html", period: "year", top: "patrol", side: "year", l1: "巡店管家", l2: "经营报表" },
            "店铺对比": { file: "report-store-compare.html", top: "patrol", side: "storecmp", l1: "巡店管家", l2: "经营报表" },
            "区域对比": { file: "report-area-compare.html", top: "patrol", side: "areacmp", l1: "巡店管家", l2: "经营报表" },
            "节假日报表": { file: "report-holiday.html", top: "patrol", side: "holiday", l1: "巡店管家", l2: "经营报表" },
            "APP 添加设备": { file: "camera-list.html", platform: "app", roles: ["enterprise"], demoOnly: true, l1: "视频设备", l2: "设备接入" },
            "APP 巡店首页": { file: "inspection-home.html", platform: "app", roles: ["enterprise"], l1: "巡店管家", l2: "巡店首页" },
            "APP 巡店记录": { file: "history-list.html", platform: "app", roles: ["enterprise"], l1: "巡店管家", l2: "巡店记录" },
            "APP 创建工单": { file: "order-create.html", platform: "app", roles: ["enterprise"], l1: "巡店管家", l2: "工单管理" },
            "APP 待办单": { file: "order-list.html", platform: "app", roles: ["enterprise"], l1: "巡店管家", l2: "工单管理" },
            "APP 工单详情": { file: "order-detail.html", platform: "app", roles: ["enterprise"], l1: "巡店管家", l2: "工单管理" }
        },

        reqs: [
            {
                no: 1, platform: "后端", tops: ["account"],
                l1: ["账号管理"], l2: "账号与权限", l3: "账号类型", point: "总部账号类型标识",
                kind: "新增", proto: "无原型（纯后端）", roles: ["platform"],
                pages: [],
                desc: "账号体系新增「总部账号」类型，平台可在账号管理中创建、编辑、停用；存量平台/企业账号类型与行为不变。"
            },
            {
                no: 2, platform: "后端", tops: ["account"],
                l1: ["账号管理"], l2: "总部账号", l3: "数据范围", point: "绑定企业并集",
                kind: "新增", proto: "无原型（纯后端）", roles: ["supervisor"],
                pages: [],
                desc: "总部账号自身不配置区划，可见数据 = 已绑定企业的并集；无绑定企业时视频设备、经营报表、门店管理均为空态，不报错。",
                note: "范围只做数据过滤，不做跨企业汇总"
            },
            {
                no: 3, platform: "后端", tops: ["account"],
                l1: ["账号管理"], l2: "总部账号", l3: "绑定关系", point: "总部账号-企业关系",
                kind: "新增", proto: "无原型（纯后端）", roles: ["platform", "supervisor"],
                pages: [],
                desc: "建立总部账号与企业的多对多绑定关系，由平台在账号管理中维护；支持批量绑定与解绑，停用账号不删除绑定关系。",
                note: "绑定的企业候选池仅平台可见，总部账号不可自行申请"
            },
            {
                no: 4, platform: "后端", tops: ["account"],
                l1: ["账号管理"], l2: "总部账号", l3: "登录与路由", point: "登录识别账号类型",
                kind: "新增", proto: "后端+前端（原型已完成）", roles: ["platform", "supervisor"],
                pages: ["首页"],
                desc: "登录后可识别总部账号并进入对应工作台；总部账号访问平台专有模块时按角色拦截，避免越权。",
                note: "APP 登录提示总部账号请使用 PC"
            },
            {
                no: 5, platform: "PC", tops: ["account"],
                l1: ["账号管理"], l2: "总部账号", l3: "账号列表", point: "总部账号列表",
                kind: "新增", proto: "PC原型（已完成）", roles: ["platform"],
                pages: ["账号管理"],
                desc: "账号管理页在现有管理员账号列表中融合总部账号，通过账号类型列区分，总部记录展示绑定企业数与状态，支持按姓名/手机号搜索与状态筛选；不混入企业账号，选择具体区划时仅展示该区划下的管理员账号。",
                note: "平台管理员专属入口"
            },
            {
                no: 6, platform: "PC", tops: ["account"],
                l1: ["账号管理"], l2: "总部账号", l3: "绑定企业", point: "绑定企业弹窗",
                kind: "新增", proto: "PC原型（已完成）", roles: ["platform"],
                pages: ["账号管理"],
                desc: "列表操作列打开「绑定企业」弹窗，多选企业并保存；已绑定企业可解绑，保存后即时生效，进行中的轮巡中断。",
                note: "弹窗内提供搜索、全选、清空"
            },
            {
                no: 7, platform: "PC", tops: ["account"],
                l1: ["账号管理"], l2: "导航", l3: "模块入口", point: "平台顶栏账号管理",
                kind: "新增", proto: "PC原型（已完成）", roles: ["platform"],
                pages: ["账号管理"],
                desc: "平台管理员顶栏账号管理入口保留现有页面结构，管理员账号与总部账号在同一列表融合展示；企业账号与总部账号不展示该入口。",
                note: ""
            },
            {
                no: 8, platform: "PC", tops: ["home"],
                l1: ["首页"], l2: "总部账号", l3: "工作台", point: "首页沿用默认内容",
                kind: "新增", proto: "PC原型（已完成）", roles: ["supervisor"],
                pages: ["首页"],
                desc: "总部账号首页沿用原项目默认首页与常用功能卡片，不做角色化快捷方式裁剪；账号管理卡片仅平台管理员可见。",
                note: "页面样式与 2.3.0 一致"
            },
            {
                no: 9, platform: "后端", tops: ["video"],
                l1: ["视频设备"], l2: "总部视图", l3: "设备范围", point: "跨企业设备聚合",
                kind: "新增", proto: "无原型（纯后端）", roles: ["supervisor"],
                pages: [],
                desc: "总部账号视频设备列表、宫格与轮巡按绑定企业并集展示设备；每台设备附带企业简称、门店与设备名，供画面标签展示。",
                note: ""
            },
            {
                no: 10, platform: "PC", tops: ["video"],
                l1: ["视频设备"], l2: "总部视图", l3: "组织树", point: "企业→门店树",
                kind: "新增", proto: "PC原型（已完成）", roles: ["supervisor"],
                pages: ["视频设备"],
                desc: "左侧提供「全部企业 + 企业→门店」树，点击企业或门店过滤设备；顶部标题回显当前范围，可切换单企业查看。",
                note: "企业节点展示设备数，默认展开前两家"
            },
            {
                no: 11, platform: "PC", tops: ["video"],
                l1: ["视频设备"], l2: "总部视图", l3: "宫格", point: "全部企业合并宫格",
                kind: "新增", proto: "PC原型（已完成）", roles: ["supervisor"],
                pages: ["视频设备"],
                desc: "宫格合并展示绑定企业设备，画面标签格式为「企业简称·门店·设备名」；支持单画面、四画面、九画面切换。",
                note: "跨企业顺序与树中企业顺序一致"
            },
            {
                no: 12, platform: "PC", tops: ["video"],
                l1: ["视频设备"], l2: "总部视图", l3: "轮巡", point: "跨企业轮巡",
                kind: "新增", proto: "PC原型（已完成）", roles: ["supervisor"],
                pages: ["视频设备"],
                desc: "轮巡开启后按合并设备顺序自动翻页，跨越企业边界循环播放；单画面查看时停止轮巡并提示，返回宫格后可继续。",
                note: "轮巡为查看行为，不属于写操作"
            },
            {
                no: 13, platform: "PC", tops: ["video"],
                l1: ["视频设备"], l2: "总部视图", l3: "查询", point: "设备列表查询",
                kind: "新增", proto: "PC原型（已完成）", roles: ["supervisor"],
                pages: ["视频设备"],
                desc: "总部账号在视频设备列表提供企业、门店、设备名称（模糊）、设备编号、在线状态查询条件，支持查询与重置；查询属只读能力，不被只读策略隐藏。",
                note: "企业、门店下拉与左侧树双向联动"
            },
            {
                no: 14, platform: "PC", tops: ["video"],
                l1: ["视频设备"], l2: "总部视图", l3: "只读", point: "写操作入口隐藏",
                kind: "新增", proto: "PC原型（已完成）", roles: ["supervisor"],
                pages: ["视频设备"],
                desc: "总部账号隐藏平台推送、算法配置、设备编辑/删除、保存配置等写入口，保留播放、查询、切换画面与轮巡查看。",
                note: "后端同步拦截总部账号的写操作"
            },
            {
                no: 15, platform: "PC", tops: ["home", "video", "warn", "resource", "analysis", "patrol"],
                l1: ["导航"], l2: "总部账号", l3: "顶栏", point: "页签对齐地市管理员",
                kind: "新增", proto: "PC原型（已完成）", roles: ["city", "supervisor"],
                pages: ["首页", "视频设备", "视频资源包", "巡店管家"],
                desc: "总部账号顶栏与地市管理员一致：首页、视频设备、智能预警、视频资源包、统计分析、巡店管家共 6 个页签；账号管理仍为平台专属，总部不可见。",
                note: "智能预警与统计分析在 2.4.0 为占位入口，2.5.0 接入告警只读"
            },
            {
                no: 16, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家"], l2: "总部账号", l3: "二级菜单", point: "菜单对齐地市管理员",
                kind: "新增", proto: "PC原型（已完成）", roles: ["city", "supervisor"],
                pages: ["点检配置", "门店管理", "用户列表", "报表总览", "日报表", "周报表", "月报表", "年报表", "店铺对比", "区域对比", "节假日报表"],
                desc: "巡店管家左侧菜单补齐点检配置、门店管理、用户列表与 8 张报表，与地市管理员结构一致；所有写操作只读。",
                note: ""
            },
            {
                no: 17, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家"], l2: "经营报表", l3: "只读", point: "报表只读与单企业口径",
                kind: "新增", proto: "PC原型（已完成）", roles: ["supervisor"],
                pages: ["报表总览", "日报表", "周报表", "月报表", "年报表", "店铺对比", "区域对比", "节假日报表"],
                desc: "经营报表只读：默认落到首个绑定企业，始终单企业口径，不做跨企业汇总；页头展示当前企业与只读标识，无绑定企业时整模块空态。",
                note: "企业切换器仅总部 / 平台可见"
            },
            {
                no: 18, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家"], l2: "门店管理", l3: "只读", point: "门店只读与企业维度",
                kind: "新增", proto: "PC原型（已完成）", roles: ["supervisor"],
                pages: ["门店管理"],
                desc: "总部账号可只读查看绑定企业门店及关联摄像头，按企业筛选并在卡片展示所属企业；隐藏新建、编辑、删除、关联摄像头入口。",
                note: "查询与搜索保留"
            },
            {
                no: 19, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家"], l2: "点检配置", l3: "只读", point: "点检配置查看",
                kind: "新增", proto: "PC原型（已完成）", roles: ["supervisor"],
                pages: ["点检配置"],
                desc: "总部账号可查看各企业点检模板、分类与点检项，模板卡片展示所属企业；隐藏新建模板、设为当前、编辑、删除、新建分类与点检项维护入口。",
                note: "只读查看，不修改模板"
            },
            {
                no: 20, platform: "PC", tops: ["patrol"],
                l1: ["巡店管家"], l2: "用户列表", l3: "只读", point: "用户只读与企业维度",
                kind: "新增", proto: "PC原型（已完成）", roles: ["supervisor"],
                pages: ["用户列表"],
                desc: "总部账号可查看各企业巡检员与现场员工账号，列表增加企业列并支持企业筛选；隐藏新建、编辑、重置密码、关联门店、删除入口。",
                note: "搜索与角色筛选保留"
            },
            {
                no: 21, platform: "PC", tops: ["resource"],
                l1: ["视频资源包"], l2: "总部视图", l3: "只读", point: "资源包只读与企业维度",
                kind: "新增", proto: "PC原型（已完成）", roles: ["supervisor"],
                pages: ["视频资源包"],
                desc: "总部账号可查询绑定企业的视频资源包，列表增加企业列并支持企业筛选；隐藏「下发资源包」等写操作，查询与重置保留。",
                note: "数据范围按绑定企业并集过滤"
            },
            {
                no: 22, platform: "后端", tops: ["account"],
                l1: ["账号管理"], l2: "总部账号", l3: "即时失效", point: "停用 / 解绑即时生效",
                kind: "新增", proto: "无原型（纯后端）", roles: ["platform", "supervisor"],
                pages: [],
                desc: "停用总部账号或解绑企业后即时收窄数据范围：进行中的轮巡中断并提示「数据范围已变更」，被解绑企业数据立即不可见。",
                note: "不依赖重新登录"
            },
            {
                no: 23, platform: "后端", tops: ["account"],
                l1: ["账号管理", "视频设备", "巡店管家"], l2: "数据支撑", l3: "2.4.0", point: "数据支撑与存量兼容",
                kind: "新增", proto: "无原型（纯后端）", roles: ["platform"],
                pages: [],
                desc: "账号体系支持「总部账号」类型；支持维护总部账号与企业的绑定关系；设备、门店、报表等数据可按绑定企业范围查询与过滤，保障总部账号数据范围与停用/解绑即时生效；升级后存量账号的类型与行为不变。",
                note: "随版本升级交付，不改变存量账号行为"
            },
            {
                no: 24, platform: "APP", tops: ["video"],
                l1: ["视频设备"], l2: "设备接入", l3: "国标接入", point: "添加失败回填配置信息",
                kind: "新增", proto: "无原型（交互规则）", roles: ["platform", "enterprise"],
                pages: [],
                desc: "移动端「添加设备」选择「国标接入」进入配置信息页面，点击「确认添加」失败时回到配置信息页面，并回填此前填写的配置信息，用户修改后可直接重试。",
                note: "仅移动端交互，无新增原型"
            },
            {
                no: 25, platform: "PC", tops: ["video"],
                l1: ["视频设备"], l2: "设备列表", l3: "设备操作", point: "删除设备",
                kind: "新增", proto: "PC原型（已完成）", roles: ["platform", "city", "enterprise"],
                pages: ["视频设备"],
                desc: "视频设备列表与设备详情提供「删除」入口，二次确认后移除设备并同步释放资源包关联；删除后刷新列表与企业设备树。总部账号只读，不展示删除入口。",
                note: "原 2.5.0 需求迁移至本版"
            },
            {
                no: 26, platform: "PC", tops: ["video"],
                l1: ["视频设备"], l2: "摄像头算法配置", l3: "资源包绑定", point: "算法配置资源包筛选与行内绑定",
                kind: "调整", proto: "PC原型（已完成）", roles: ["platform", "city", "enterprise"],
                pages: ["视频设备"],
                desc: "摄像头「算法配置」抽屉顶部提供「资源包筛选」，默认「全部」，支持按资源包名称 / ID 搜索，选中后仅展示当前绑定到该资源包的算法，触发器实时显示已绑定算法数，切包后算法即时移出当前筛选；资源包范围为同账号下支持当前算法的 AI 资源包，允许跨套包选择，不要求设备预先整包绑定；算法列表改为单个算法占一整行，算法名不再展示业务副标签，每行新增「资源包」字段（浅灰胶囊选择器，完整展示资源包名称），点击可就地切换，下拉列出支持当前算法的资源包并完整展示资源包名称与资源包 ID；资源包下拉仅展示当前可绑定的资源包（同账号、有效期内、支持当前算法且有余量），已过期或已撤单资源包由后端自动解绑，不进入切换列表；无有效绑定时按默认规则展示（设备默认算法包优先，其次第一个支持该算法的资源包，否则显示「未绑定资源包」）；切换资源包不再关闭算法，开关状态与已配规则保留；移除抽屉底部「保存」按钮，算法开关与资源包切换即时保存，操作结果以抽屉底部局部轻提示精简反馈，关闭重开状态保持。总部账号只读，不展示算法配置入口。",
                note: "自 2.3.0 移入本版；替代 2.3.0「算法配置前置选择资源包」口径，原「资源包未包含」禁用规则作废；同账号允许跨套包选择算法包；资源包过期由后端自动解绑，抽屉仅展示可绑定资源包"
            },
            {
                no: 27, platform: "后端", tops: ["video"],
                l1: ["视频设备"], l2: "资源包生命周期", l3: "套包联动", point: "套包内资源包联动",
                kind: "新增", proto: "无原型（纯后端）", roles: ["platform", "city", "enterprise"],
                pages: [],
                desc: "同一套包内的云存包、算法包、推送包有效期统一；场景 / 云存天数 / 数量变更、续订、撤单、到期、解绑按套包统一联动；设备跨套包使用算法包 / 推送包时，生命周期跟随实际所选包所属套包；资源包额度按云存设备数、算法「设备 × 算法」绑定数、推送「设备 × 渠道」绑定数统一统计，切换资源包不超卖。",
                note: "纯后端能力，无原型；与 #26 配套"
            },
            {
                no: 28, platform: "APP", tops: ["patrol"],
                l1: ["巡店管家"], l2: "巡店首页", l3: "页面结构", point: "巡店首页对齐项目代码",
                kind: "调整", proto: "APP原型（已完成）", roles: ["enterprise"],
                pages: ["APP 巡店首页"],
                desc: "移动端巡店首页按项目代码还原：页头标题「计划巡店」与副标题「标准化巡检，提升门店运营质量」，标题旁展示身份胶囊，点击弹出「切换角色」底部 Sheet（企业管理员 / 被邀请身份两组，当前身份带勾选）；主体为三列图标入口栅格。远程巡店、现场巡店、创建工单仅巡店管理员与巡检员可见，门店员工仅展示待办单、巡店记录、图片中心。",
                note: "以现有 APP 巡店首页为唯一事实来源"
            },
            {
                no: 29, platform: "APP", tops: ["patrol"],
                l1: ["巡店管家"], l2: "巡店记录", l3: "导出", point: "导出工单表格 Excel 与保存分享",
                kind: "新增", proto: "APP原型（已完成）", roles: ["enterprise"],
                pages: ["APP 巡店记录"],
                desc: "移动端巡店记录页右上角新增「导出」入口（P0）：导出弹层内可编辑时间范围（今日 / 本周 / 本月 / 全部 / 自定义起止日期）、门店（全部门店或指定门店）与导出内容（9 个字段可勾选），并实时显示当前条件下的工单条数；导出字段包含工单编号、门店、问题分类、严重程度、整改内容、整改要求、责任人、工单状态、创建时间，一条工单含多条整改内容时在整改内容列以分号分隔展示；生成成功后提供「保存到本地」与「分享」，当前条件无工单或未勾选导出列时禁用生成并给出提示。",
                note: "弹层初始值取巡店记录页当前时间范围与门店，进入后仍可自由修改"
            },
            {
                no: 30, platform: "APP", tops: ["patrol"],
                l1: ["巡店管家"], l2: "工单管理", l3: "创建工单", point: "创建工单入口并列与一条工单多条整改内容",
                kind: "新增", proto: "APP原型（已完成）", roles: ["enterprise"],
                pages: ["APP 巡店首页", "APP 创建工单", "APP 待办单", "APP 工单详情"],
                desc: "巡店首页新增「创建工单」入口，与「远程巡店」「现场巡店」并列展示（仅巡店管理员 / 巡检员可见），点击直达创建工单页；创建工单支持一条工单添加多条整改内容，每条整改内容独立填写问题分类、严重程度、问题描述、整改要求与照片，门店、责任人与处理时限由整张工单共用，至少保留一条整改内容；工单列表展示「N 项整改内容」标识与首条描述，工单详情按整改内容逐项展示分类、严重程度、描述、整改要求与照片；从巡店详情创建工单同样进入多整改内容表单并预填当前问题。",
                note: "一条工单可包含多条整改内容；从巡店详情创建工单复用同一创建页"
            },
            {
                no: 31, platform: "APP", tops: ["patrol"],
                l1: ["巡店管家"], l2: "工单管理", l3: "工单筛选", point: "工单管理两级筛选（待处理 / 已处理 / 全部 + 状态）",
                kind: "新增", proto: "APP原型（已完成）", roles: ["enterprise"],
                pages: ["APP 待办单"],
                desc: "工单管理列表新增两级筛选：一级为分段控件「待处理 / 已处理 / 全部」，默认「待处理」（待指派、待处理、处理中、待验收、已退回归入待处理；已关闭归入已处理），各段显示工单数量；二级为状态胶囊，仅在待处理 / 已处理下展示该分组内角色可见且有数据的状态（含「全部」与各状态数量），横向可滑动，切换一级时二级重置为全部；列表与空态文案随筛选联动，无工单时按分组提示「暂无待处理工单 / 暂无已处理工单」。",
                note: "默认待处理；二级状态按角色可见范围与数据条数自动收敛"
            }
        ]
    };
})();
