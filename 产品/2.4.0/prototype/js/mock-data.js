// ===================== Mock Data - AI商企视界 2.0.0 巡店模块 =====================
// 整合版功能清单对应的数据结构

const MockData = {
  // ===================== 1. 用户与角色 =====================
  currentUser: {
    id: 'u001',
    name: '孙长慧',
    role: 'inspector',
    roleName: '巡检员',
    parentAdminId: 'u003', // 归属于巡店管理员 u003
    avatar: '',
    phone: '13800138001'
  },

  users: [
    { id: 'u001', name: '孙长慧', role: 'inspector', roleName: '巡检员', parentAdminId: 'u003', phone: '13800138001' },
    { id: 'u002', name: '李员工', role: 'store_manager', roleName: '现场员工', parentAdminId: 'u003', storeId: 's001', defaultStoreId: 's001', phone: '13800138002' },
    { id: 'u003', name: '王巡店', role: 'store_admin', roleName: '巡店管理员', phone: '13800138003' },
    { id: 'u004', name: '陈巡店', role: 'store_admin', roleName: '巡店管理员', phone: '13800138004' },
    { id: 'u005', name: '宁松松', role: 'inspector', roleName: '巡检员', parentAdminId: 'u003', phone: '13800138005' },
    { id: 'u006', name: '赵员工', role: 'store_manager', roleName: '现场员工', parentAdminId: 'u004', storeId: 's006', defaultStoreId: 's006', phone: '13800138006' },
    { id: 'u009', name: '周员工', role: 'store_manager', roleName: '现场员工', parentAdminId: 'u003', storeId: 's001', defaultStoreId: null, phone: '13800138009' },
    { id: 'u007', name: '钱巡检', role: 'inspector', roleName: '巡检员', parentAdminId: 'u004', phone: '13800138007' },
    { id: 'u008', name: '管理员', role: 'admin', roleName: '管理员', phone: '13800138000' }
  ],

  roles: [
    {
      id: 'inspector',
      name: '巡检员',
      permissions: {
        remote_patrol: true,
        onsite_patrol: true,
        create_order: true,
        process_order: false,
        accept_order: true,
        assign_order: true,
        config_template: false,
        manage_user: false,
        data_scope: 'parent_admin'
      }
    },
    {
      id: 'store_manager',
      name: '现场员工',
      permissions: {
        remote_patrol: false,
        onsite_patrol: false,
        create_order: false,
        process_order: 'self',
        accept_order: false,
        assign_order: false,
        config_template: false,
        manage_user: false,
        data_scope: 'parent_admin'
      }
    },
    {
      id: 'store_admin',
      name: '巡店管理员',
      permissions: {
        remote_patrol: true,
        onsite_patrol: true,
        create_order: true,
        process_order: 'self',
        accept_order: true,
        assign_order: true,
        config_template: true,     // 可配置本账号下点检模板
        manage_user: true,          // 可管理本账号下用户
        data_scope: 'own_account'   // 数据范围：本账号
      }
    },
    {
      id: 'admin',
      name: '管理员',
      permissions: {
        remote_patrol: true,
        onsite_patrol: true,
        create_order: true,
        process_order: true,
        accept_order: true,
        assign_order: true,
        config_template: true,
        manage_user: true,
        data_scope: 'all'
      }
    }
  ],

  // ===================== 2. 摄像头设备池（按巡店管理员账号隔离）====================
  // 摄像头按巡店管理员账号隔离，巡店管理员只能看到和关联自己账号下的摄像头。一个摄像头同一时间只能关联一个门店。
  cameras: [
    { id: 'd001', name: '大厅摄像头', type: 'ptz', status: 'online', ownerAdminId: 'u003', presetPositions: [
      { id: 'p001', name: '00大厅' },
      { id: 'p002', name: '收银台' },
      { id: 'p003', name: '文具区' },
      { id: 'p004', name: '中岛1' },
      { id: 'p005', name: '中岛2' },
      { id: 'p006', name: '时间拼图区' },
      { id: 'p007', name: '饰品区' },
      { id: 'p008', name: '花艺区' }
    ]},
    { id: 'd002', name: '仓库摄像头', type: 'fixed', status: 'online', ownerAdminId: 'u003', presetPositions: [] },
    { id: 'd003', name: '门口摄像头', type: 'fixed', status: 'offline', ownerAdminId: 'u003', presetPositions: [] },
    { id: 'd004', name: '成都-大厅摄像头', type: 'ptz', status: 'online', ownerAdminId: 'u003', presetPositions: [
      { id: 'p009', name: '00大厅' },
      { id: 'p010', name: '收银台' },
      { id: 'p011', name: '货架区' }
    ]},
    { id: 'd005', name: '苏州-大厅摄像头', type: 'ptz', status: 'online', ownerAdminId: 'u003', presetPositions: [
      { id: 'p012', name: '00大厅' },
      { id: 'p013', name: '收银台' },
      { id: 'p014', name: '入口' }
    ]},
    { id: 'd006', name: '备用摄像头', type: 'fixed', status: 'online', ownerAdminId: 'u003', presetPositions: [] },
    { id: 'd007', name: '南京-大厅摄像头', type: 'ptz', status: 'online', ownerAdminId: 'u004', presetPositions: [
      { id: 'p015', name: '00大厅' },
      { id: 'p016', name: '收银台' }
    ]},
    { id: 'd008', name: '南京-仓库摄像头', type: 'fixed', status: 'online', ownerAdminId: 'u004', presetPositions: [] }
  ],

  // ===================== 3. 门店（按巡店管理员隔离）====================
  // 门店归属巡店管理员，通过 deviceIds 关联摄像头（一个摄像头同一时间只能属于一个门店）
  // province/city/district 用于APP端现场巡店GPS定位匹配
  stores: [
    {
      id: 's001',
      name: '长沙果多美',
      province: '湖南省',
      city: '长沙市',
      district: '天心区',
      address: '坡子街128号',
      fullAddress: '湖南省长沙市天心区坡子街128号',
      region: '华中区',
      industry: '零食行业',
      ownerAdminId: 'u003',
      deviceIds: ['d001', 'd002', 'd003']
    },
    {
      id: 's002',
      name: '成都果多美',
      province: '四川省',
      city: '成都市',
      district: '锦江区',
      address: '春熙路88号',
      fullAddress: '四川省成都市锦江区春熙路88号',
      region: '西南区',
      industry: '零食行业',
      ownerAdminId: 'u003',
      deviceIds: ['d004']
    },
    {
      id: 's003',
      name: '苏州吴中果多美',
      province: '江苏省',
      city: '苏州市',
      district: '吴中区',
      address: '木渎镇金枫南路173号枫华紫园',
      fullAddress: '江苏省苏州市吴中区木渎镇金枫南路173号枫华紫园',
      region: '华东区',
      industry: '零食行业',
      ownerAdminId: 'u003',
      deviceIds: ['d005']
    },
    {
      id: 's004',
      name: '杭州果多美',
      province: '浙江省',
      city: '杭州市',
      district: '西湖区',
      address: '文三路478号',
      fullAddress: '浙江省杭州市西湖区文三路478号',
      region: '华东区',
      industry: '零食行业',
      ownerAdminId: 'u003',
      deviceIds: []
    },
    {
      id: 's005',
      name: '合肥果多美',
      province: '安徽省',
      city: '合肥市',
      district: '蜀山区',
      address: '长江西路299号',
      fullAddress: '安徽省合肥市蜀山区长江西路299号',
      region: '华东区',
      industry: '零食行业',
      ownerAdminId: 'u003',
      deviceIds: []
    },
    // 巡店管理员 u004（陈巡店）的门店
    {
      id: 's006',
      name: '陈巡店-南京店',
      province: '江苏省',
      city: '南京市',
      district: '鼓楼区',
      address: '中山北路30号',
      fullAddress: '江苏省南京市鼓楼区中山北路30号',
      region: '华东区',
      industry: '零食行业',
      ownerAdminId: 'u004',
      deviceIds: []
    }
  ],

  // ===================== 3. 点检模板与配置 =====================
  inspectionTemplates: [
    {
      id: 't001',
      name: '默认模板',
      industry: '零食行业',
      totalScore: 88,
      itemCount: 20,
      enabled: true,
      isDefault: true, // 默认模板：每个企业注册后自动生成，可直接使用或在此基础上增删改
      ownerAdminId: 'u003', // 归属于巡店管理员 u003（王巡店）
      categories: [
        {
          id: 'c001',
          name: '环境卫生',
          icon: 'broom',
          totalScore: 100, // 分类总分默认100分，由系统自动分配给各点检项
          items: [
            { id: 'i001', name: '门头灯箱干净无灰尘', score: 4, penalty: 0, standard: '门头灯箱，干净无灰尘，门头灯按时开启关闭（8:00-17:00关闭状态）', lastUnqualified: false },
            { id: 'i002', name: '地面整洁无垃圾', score: 4, penalty: 0, standard: '地面无污渍、无杂物、无积水', lastUnqualified: true },
            { id: 'i003', name: '垃圾篓无溢出', score: 4, penalty: 0, standard: '垃圾篓内垃圾不超过2/3，周围地面无垃圾', lastUnqualified: false },
            { id: 'i004', name: '货架无灰尘', score: 4, penalty: 0, standard: '货架表面、商品表面无明显灰尘', lastUnqualified: false },
            { id: 'i005', name: '门口整洁度', score: 4, penalty: 0, standard: '门口无杂物、无污渍、无积水', lastUnqualified: false },
            { id: 'i006', name: '店内照明正常', score: 4, penalty: 0, standard: '所有照明灯正常开启，无损坏', lastUnqualified: false },
            { id: 'i007', name: '温度舒适度', score: 4, penalty: 0, standard: '空调温度适宜（夏季24-26℃，冬季18-22℃）', lastUnqualified: false },
            { id: 'i008', name: '通风良好无异味', score: 4, penalty: 0, standard: '店内空气清新，无异味', lastUnqualified: false }
          ]
        },
        {
          id: 'c002',
          name: '店铺环境',
          icon: 'store',
          totalScore: 100,
          items: [
            { id: 'i009', name: '货架整齐度', score: 4, penalty: 0, standard: '货架商品摆放整齐，正面朝外，丰满度达标', lastUnqualified: false },
            { id: 'i010', name: '价格标签完整', score: 4, penalty: 0, standard: '所有商品均有价格标签，标签清晰无破损', lastUnqualified: false },
            { id: 'i011', name: '促销物料规范', score: 4, penalty: 0, standard: '活动海报张贴规范整齐符合公司张贴标准，要求无污染、无褪色、无破损', lastUnqualified: false },
            { id: 'i012', name: '收银台整齐规范', score: 4, penalty: 0, standard: '收银台整齐规范摆放，不得随意张贴小纸条及非公司下发的物料，收银台下方线路整齐', lastUnqualified: true }
          ]
        },
        {
          id: 'c003',
          name: '服务接待',
          icon: 'service',
          totalScore: 100,
          items: [
            { id: 'i013', name: '营业员形象要求', score: 4, penalty: 0, standard: '头发标准：不染夸张颜色，不留奇异发型，不披头散发；着装标准：穿配应季工服，不穿拖鞋上班；站姿标准：站立有序，不手插口袋，不双手抱胸，不倚靠货架', lastUnqualified: false },
            { id: 'i014', name: '服务用语规范', score: 4, penalty: 0, standard: '顾客进离店必须使用服务用语：欢迎语、目光友善、语调适中；欢迎语：欢迎光临XXXX', lastUnqualified: false },
            { id: 'i015', name: '员工仪容仪表', score: 4, penalty: 0, standard: '员工着装整洁，佩戴工牌，精神面貌良好', lastUnqualified: false },
            { id: 'i016', name: '服务态度', score: 4, penalty: 0, standard: '主动问候顾客，耐心解答问题，无冷漠/不耐烦行为', lastUnqualified: false }
          ]
        },
        {
          id: 'c004',
          name: '安全管理',
          icon: 'shield',
          totalScore: 100,
          items: [
            { id: 'i017', name: '消防通道畅通', score: 4, penalty: 0, standard: '消防通道无堵塞，消防标识清晰可见', lastUnqualified: false },
            { id: 'i018', name: '监控设备正常', score: 4, penalty: 0, standard: '店内监控设备正常运行，画面清晰', lastUnqualified: false },
            { id: 'i019', name: '用电安全', score: 4, penalty: 0, standard: '电线无裸露、无乱拉乱接，配电箱关闭', lastUnqualified: false },
            { id: 'i020', name: '灭火器检查', score: 4, penalty: 0, standard: '灭火器在有效期内，压力正常，摆放位置正确', lastUnqualified: false }
          ]
        }
      ]
    }
  ],

  // ===================== 4. 巡店记录 =====================
  inspectionRecords: [
    {
      id: 'r001',
      type: 'remote',
      storeId: 's001',
      storeName: '长沙果多美',
      inspectorId: 'u001',
      inspectorName: '孙长慧',
      deviceId: 'd001',
      deviceName: '大厅摄像头',
      startTime: '2022-04-25 09:38:32',
      endTime: '2022-04-25 09:40:53',
      duration: '2分22秒',
      score: 80,
      totalScore: 88,
      scorePercent: 90.9,
      penaltyAmount: 0,
      qualifiedCount: 18,
      unqualifiedCount: 2,
      notApplicableCount: 0,
      summary: '整体表现不错，比上次好很多，继续努力',
      ccUsers: ['宁松松'],
      categoryScores: [
        { categoryId: 'c001', name: '环境卫生', score: 24, totalScore: 32, percent: 75 },
        { categoryId: 'c002', name: '店铺环境', score: 32, totalScore: 32, percent: 100 },
        { categoryId: 'c003', name: '服务接待', score: 24, totalScore: 24, percent: 100 },
        { categoryId: 'c004', name: '安全管理', score: 0, totalScore: 0, percent: 0 }
      ],
      itemResults: [
        { itemId: 'i001', name: '门头灯箱干净无灰尘', score: 4, status: 'qualified', photo: '', remark: '' },
        { itemId: 'i002', name: '地面整洁无垃圾', score: 0, status: 'unqualified', photo: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2Y1ZjVmNSIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiM5OTkiPueUqOaIt+WkjeWKoOiHquWumuS5ie+8jOS9nOWbvjwvdGV4dD48L3N2Zz4=', remark: '地面不够整洁，请拖地', workOrderId: 'WO20250708001' },
        { itemId: 'i003', name: '垃圾篓无溢出', score: 4, status: 'qualified', photo: '', remark: '' },
        { itemId: 'i012', name: '收银台整齐规范', score: 0, status: 'unqualified', photo: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2Y1ZjVmNSIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiM5OTkiPueUqOaIt+WkjeWKoOiHquWumuS5ie+8jOS9nOWbvjwvdGV4dD48L3N2Zz4=', remark: '收银台有和工作无关的私人物品，不要放在桌面上', workOrderId: 'WO20250708002' }
      ]
    },
    {
      id: 'r002',
      type: 'onsite',
      storeId: 's003',
      storeName: '苏州吴中果多美',
      inspectorId: 'u001',
      inspectorName: '孙长慧',
      deviceId: '',
      deviceName: '',
      startTime: '2022-04-25 16:41:38',
      endTime: '2022-04-25 16:45:16',
      duration: '3分39秒',
      score: 80,
      totalScore: 88,
      scorePercent: 90.9,
      penaltyAmount: 0,
      qualifiedCount: 18,
      unqualifiedCount: 2,
      notApplicableCount: 0,
      summary: '整体表现不错，上次的问题已经改过，但还要注意门店卫生问题',
      ccUsers: ['宁松松'],
      signStoreManager: '李店长',
      signInspector: '孙长慧',
      signOutPhoto: '',
      categoryScores: [
        { categoryId: 'c001', name: '环境卫生', score: 24, totalScore: 32, percent: 75 },
        { categoryId: 'c002', name: '店铺环境', score: 32, totalScore: 32, percent: 100 },
        { categoryId: 'c003', name: '服务接待', score: 24, totalScore: 24, percent: 100 },
        { categoryId: 'c004', name: '安全管理', score: 0, totalScore: 0, percent: 0 }
      ],
      itemResults: [
        { itemId: 'i001', name: '门头灯箱干净无灰尘', score: 4, status: 'qualified', photo: '', remark: '' },
        { itemId: 'i002', name: '地面整洁无垃圾', score: 0, status: 'unqualified', photo: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2ZmZjJmMCIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiNmZjRkNGYi5Y2R6ICM6KeG5YiZ6IOM5YqoPC90ZXh0Pjwvc3ZnPg==', remark: '收银台有杂物', workOrderId: 'WO20250706001' }
      ]
    },
    {
      id: 'r003',
      type: 'remote',
      storeId: 's002',
      storeName: '上海浦东果多美',
      inspectorId: 'u001',
      inspectorName: '孙长慧',
      deviceId: 'd002',
      deviceName: '收银台摄像头',
      startTime: '2022-04-26 10:15:00',
      endTime: '2022-04-26 10:18:30',
      duration: '3分30秒',
      score: 72,
      totalScore: 88,
      scorePercent: 81.8,
      penaltyAmount: 0,
      qualifiedCount: 16,
      unqualifiedCount: 4,
      notApplicableCount: 0,
      summary: '发现多处卫生和陈列问题，需要整改',
      ccUsers: ['宁松松'],
      categoryScores: [
        { categoryId: 'c001', name: '环境卫生', score: 16, totalScore: 32, percent: 50 },
        { categoryId: 'c002', name: '店铺环境', score: 28, totalScore: 32, percent: 87.5 },
        { categoryId: 'c003', name: '服务接待', score: 20, totalScore: 24, percent: 83.3 },
        { categoryId: 'c004', name: '安全管理', score: 8, totalScore: 0, percent: 0 }
      ],
      itemResults: [
        { itemId: 'i001', name: '门头灯箱干净无灰尘', score: 4, status: 'qualified', photo: '', remark: '' },
        { itemId: 'i002', name: '地面整洁无垃圾', score: 0, status: 'unqualified', photo: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2ZmZjJmMCIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiNmZjRkNGYiPuWbvueJh+WKoOiHquWKqOaVmeS7o+abtw==PC90ZXh0Pjwvc3ZnPg==', remark: '地面有纸屑和杂物，需要及时清扫' },
        { itemId: 'i003', name: '垃圾篓无溢出', score: 0, status: 'unqualified', photo: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2ZmZjJmMCIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiNmZjRkNGYiPuWwhuWfuuWcsOi0ueeUqOaIt+abpTWVj+WwveWZqDwvdGV4dD48L3N2Zz4=', remark: '垃圾篓已满，有溢出' },
        { itemId: 'i006', name: '货架商品陈列整齐', score: 0, status: 'unqualified', photo: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2ZmZjJmMCIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiNmZjRkNGYiPuiuoSYuV/lpJnnmoTmtYHmta/lnLrlnLDlp4rmnaXotLkgPC90ZXh0Pjwvc3ZnPg==', remark: '部分商品摆放不整齐，缺货未及时补充' },
        { itemId: 'i012', name: '收银台整齐规范', score: 0, status: 'unqualified', photo: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2ZmZjJmMCIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiNmZjRkNGYi5pys5pyJ5aSW55qE6ICM6KeG5YiZPC90ZXh0Pjwvc3ZnPg==', remark: '收银台有私人物品堆放' },
        { itemId: 'i015', name: '店员着装规范', score: 4, status: 'qualified', photo: '', remark: '' },
        { itemId: 'i018', name: '消防通道畅通', score: 4, status: 'qualified', photo: '', remark: '' }
      ]
    },
    // ===== 2.2.0 演示数据：一次提交（巡店会话）覆盖多个摄像头，sessionId 相同 =====
    {
      id: 'r101', sessionId: 'ses1015', type: 'remote',
      storeId: 's001', storeName: '长沙果多美',
      inspectorId: 'u001', inspectorName: '孙长慧',
      deviceId: 'd001', deviceName: '大厅摄像头',
      startTime: '2026-10-15 09:30:05', endTime: '2026-10-15 09:38:20', duration: '8分15秒',
      score: 84, totalScore: 88, scorePercent: 95.5, penaltyAmount: 0,
      qualifiedCount: 19, unqualifiedCount: 1, notApplicableCount: 0,
      summary: '大厅整体良好，地面有少量纸屑', ccUsers: ['宁松松'],
      categoryScores: [
        { categoryId: 'c001', name: '环境卫生', score: 28, totalScore: 32, percent: 87.5 },
        { categoryId: 'c002', name: '店铺环境', score: 32, totalScore: 32, percent: 100 },
        { categoryId: 'c003', name: '服务接待', score: 24, totalScore: 24, percent: 100 }
      ],
      itemResults: [
        { itemId: 'i002', name: '地面整洁无垃圾', score: 0, status: 'unqualified', photo: '', remark: '地面有少量纸屑' },
        { itemId: 'i001', name: '门头灯箱干净无灰尘', score: 4, status: 'qualified', photo: '', remark: '' }
      ]
    },
    {
      id: 'r102', sessionId: 'ses1015', type: 'remote',
      storeId: 's001', storeName: '长沙果多美',
      inspectorId: 'u001', inspectorName: '孙长慧',
      deviceId: 'd002', deviceName: '仓库摄像头',
      startTime: '2026-10-15 09:38:30', endTime: '2026-10-15 09:42:10', duration: '3分40秒',
      score: 88, totalScore: 88, scorePercent: 100, penaltyAmount: 0,
      qualifiedCount: 20, unqualifiedCount: 0, notApplicableCount: 0,
      summary: '仓库整洁规范', ccUsers: ['宁松松'],
      categoryScores: [
        { categoryId: 'c001', name: '环境卫生', score: 32, totalScore: 32, percent: 100 },
        { categoryId: 'c002', name: '店铺环境', score: 32, totalScore: 32, percent: 100 },
        { categoryId: 'c003', name: '服务接待', score: 24, totalScore: 24, percent: 100 }
      ],
      itemResults: [
        { itemId: 'i018', name: '消防通道畅通', score: 4, status: 'qualified', photo: '', remark: '' }
      ]
    },
    {
      id: 'r103', sessionId: 'ses1015', type: 'remote',
      storeId: 's001', storeName: '长沙果多美',
      inspectorId: 'u001', inspectorName: '孙长慧',
      deviceId: 'd003', deviceName: '门口摄像头',
      startTime: '2026-10-15 09:42:20', endTime: '2026-10-15 09:47:00', duration: '4分40秒',
      score: 80, totalScore: 88, scorePercent: 90.9, penaltyAmount: 0,
      qualifiedCount: 18, unqualifiedCount: 2, notApplicableCount: 0,
      summary: '门口海报有卷边，迎宾垫需清洁', ccUsers: ['宁松松'],
      categoryScores: [
        { categoryId: 'c001', name: '环境卫生', score: 24, totalScore: 32, percent: 75 },
        { categoryId: 'c002', name: '店铺环境', score: 32, totalScore: 32, percent: 100 },
        { categoryId: 'c003', name: '服务接待', score: 24, totalScore: 24, percent: 100 }
      ],
      itemResults: [
        { itemId: 'i001', name: '门头灯箱干净无灰尘', score: 0, status: 'unqualified', photo: '', remark: '门口海报卷边' }
      ]
    },
    {
      id: 'r104', sessionId: 'ses1012', type: 'remote',
      storeId: 's001', storeName: '长沙果多美',
      inspectorId: 'u001', inspectorName: '孙长慧',
      deviceId: 'd001', deviceName: '大厅摄像头',
      startTime: '2026-10-12 14:10:00', endTime: '2026-10-12 14:16:30', duration: '6分30秒',
      score: 88, totalScore: 88, scorePercent: 100, penaltyAmount: 0,
      qualifiedCount: 20, unqualifiedCount: 0, notApplicableCount: 0,
      summary: '本次巡店全部合格', ccUsers: ['宁松松'],
      categoryScores: [
        { categoryId: 'c001', name: '环境卫生', score: 32, totalScore: 32, percent: 100 },
        { categoryId: 'c002', name: '店铺环境', score: 32, totalScore: 32, percent: 100 },
        { categoryId: 'c003', name: '服务接待', score: 24, totalScore: 24, percent: 100 }
      ],
      itemResults: [
        { itemId: 'i001', name: '门头灯箱干净无灰尘', score: 4, status: 'qualified', photo: '', remark: '' }
      ]
    },
    {
      id: 'r107', sessionId: 'ses1010', type: 'onsite',
      storeId: 's001', storeName: '长沙果多美',
      inspectorId: 'u001', inspectorName: '孙长慧',
      deviceId: '', deviceName: '',
      startTime: '2026-10-10 16:00:00', endTime: '2026-10-10 16:08:00', duration: '8分00秒',
      score: 86, totalScore: 88, scorePercent: 97.7, penaltyAmount: 0,
      qualifiedCount: 19, unqualifiedCount: 1, notApplicableCount: 0,
      summary: '现场巡查，后场杂物已要求当场整理', ccUsers: ['宁松松'],
      signStoreManager: '李店长', signInspector: '孙长慧', signOutPhoto: '',
      categoryScores: [
        { categoryId: 'c001', name: '环境卫生', score: 30, totalScore: 32, percent: 93.8 },
        { categoryId: 'c002', name: '店铺环境', score: 32, totalScore: 32, percent: 100 },
        { categoryId: 'c003', name: '服务接待', score: 24, totalScore: 24, percent: 100 }
      ],
      itemResults: [
        { itemId: 'i018', name: '消防通道畅通', score: 2, status: 'minus', photo: '', remark: '后场有临时堆放，已当场清理' }
      ]
    },
    {
      id: 'r105', sessionId: 'ses1008', type: 'remote',
      storeId: 's001', storeName: '长沙果多美',
      inspectorId: 'u001', inspectorName: '孙长慧',
      deviceId: 'd003', deviceName: '门口摄像头',
      startTime: '2026-10-08 10:05:00', endTime: '2026-10-08 10:11:10', duration: '6分10秒',
      score: 76, totalScore: 88, scorePercent: 86.4, penaltyAmount: 0,
      qualifiedCount: 17, unqualifiedCount: 3, notApplicableCount: 0,
      summary: '门口区域问题较多，需重点整改', ccUsers: ['宁松松'],
      categoryScores: [
        { categoryId: 'c001', name: '环境卫生', score: 20, totalScore: 32, percent: 62.5 },
        { categoryId: 'c002', name: '店铺环境', score: 32, totalScore: 32, percent: 100 },
        { categoryId: 'c003', name: '服务接待', score: 24, totalScore: 24, percent: 100 }
      ],
      itemResults: [
        { itemId: 'i001', name: '门头灯箱干净无灰尘', score: 0, status: 'unqualified', photo: '', remark: '灯箱积灰明显' }
      ]
    },
    {
      id: 'r106', sessionId: 'ses1008', type: 'remote',
      storeId: 's001', storeName: '长沙果多美',
      inspectorId: 'u001', inspectorName: '孙长慧',
      deviceId: 'd002', deviceName: '仓库摄像头',
      startTime: '2026-10-08 10:11:20', endTime: '2026-10-08 10:15:50', duration: '4分30秒',
      score: 84, totalScore: 88, scorePercent: 95.5, penaltyAmount: 0,
      qualifiedCount: 19, unqualifiedCount: 1, notApplicableCount: 0,
      summary: '仓库货架顶层有灰尘', ccUsers: ['宁松松'],
      categoryScores: [
        { categoryId: 'c001', name: '环境卫生', score: 28, totalScore: 32, percent: 87.5 },
        { categoryId: 'c002', name: '店铺环境', score: 32, totalScore: 32, percent: 100 },
        { categoryId: 'c003', name: '服务接待', score: 24, totalScore: 24, percent: 100 }
      ],
      itemResults: [
        { itemId: 'i003', name: '垃圾篓无溢出', score: 0, status: 'unqualified', photo: '', remark: '货架顶层积灰' }
      ]
    },
    {
      id: 'r108', sessionId: 'ses1005', type: 'remote',
      storeId: 's001', storeName: '长沙果多美',
      inspectorId: 'u001', inspectorName: '孙长慧',
      deviceId: 'd001', deviceName: '大厅摄像头',
      startTime: '2026-10-05 09:00:00', endTime: '2026-10-05 09:07:00', duration: '7分00秒',
      score: 88, totalScore: 88, scorePercent: 100, penaltyAmount: 0,
      qualifiedCount: 20, unqualifiedCount: 0, notApplicableCount: 0,
      summary: '国庆后开业检查，全部合格', ccUsers: ['宁松松'],
      categoryScores: [
        { categoryId: 'c001', name: '环境卫生', score: 32, totalScore: 32, percent: 100 },
        { categoryId: 'c002', name: '店铺环境', score: 32, totalScore: 32, percent: 100 },
        { categoryId: 'c003', name: '服务接待', score: 24, totalScore: 24, percent: 100 }
      ],
      itemResults: [
        { itemId: 'i001', name: '门头灯箱干净无灰尘', score: 4, status: 'qualified', photo: '', remark: '' }
      ]
    }
  ],

  // ===================== 5. 工单（完整状态流转）====================
  workOrders: [
    {
      id: 'WO20250708001',
      storeId: 's001',
      storeName: '长沙果多美',
      deviceId: 'd001',
      deviceName: '大厅摄像头',
      category: '卫生',
      severity: '一般',
      description: '地面不够整洁，请拖地',
      deadline: 48,
      deadlineTime: '2026-07-10 10:30:00',
      status: 'assigned',
      statusName: '待处理',
      creatorId: 'u001',
      creatorName: '孙长慧',
      assigneeId: 'u002',
      assigneeName: '李员工',
      createTime: '2026-07-08 10:30:00',
      photos: ['data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2Y1ZjVmNSIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiM5OTkiPueUqOaIt+WkjeWKoOiHquWumuS5ie+8jOS9nOWbvjwvdGV4dD48L3N2Zz4='],
      relatedRecordId: 'r001',
      relatedItemId: 'i002',
      isOverdue: false,
      processLog: [
        { time: '2026-07-08 10:30:00', action: '创建工单', operator: '孙长慧', remark: '' }
      ]
    },
    {
      id: 'WO20250708002',
      storeId: 's001',
      storeName: '长沙果多美',
      deviceId: 'd001',
      deviceName: '大厅摄像头',
      category: '陈列',
      severity: '一般',
      description: '收银台有和工作无关的私人物品',
      deadline: 48,
      deadlineTime: '2026-07-10 10:35:00',
      status: 'processing',
      statusName: '处理中',
      creatorId: 'u001',
      creatorName: '孙长慧',
      assigneeId: 'u002',
      assigneeName: '李员工',
      createTime: '2026-07-08 10:35:00',
      photos: ['data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2Y1ZjVmNSIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiM5OTkiPueUqOaIt+WkjeWKoOiHquWumuS5ie+8jOS9nOWbvjwvdGV4dD48L3N2Zz4='],
      relatedRecordId: 'r001',
      relatedItemId: 'i012',
      isOverdue: false,
      processLog: [
        { time: '2026-07-08 10:35:00', action: '创建工单', operator: '孙长慧', remark: '' },
        { time: '2026-07-08 14:20:00', action: '指派责任人', operator: '王督导', remark: '指派给李员工' },
        { time: '2026-07-08 15:00:00', action: '开始处理', operator: '李员工', remark: '' }
      ]
    },
    {
      id: 'WO20250707001',
      storeId: 's002',
      storeName: '成都果多美',
      deviceId: 'd004',
      deviceName: '大厅摄像头',
      category: '安全',
      severity: '严重',
      description: '消防通道有杂物堆放',
      deadline: 24,
      deadlineTime: '2026-07-08 09:00:00',
      status: 'pending_accept',
      statusName: '待验收',
      creatorId: 'u001',
      creatorName: '孙长慧',
      assigneeId: 'u002',
      assigneeName: '李员工',
      createTime: '2026-07-07 09:00:00',
      photos: ['data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2Y1ZjVmNSIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiM5OTkiPueUqOaIt+WkjeWKoOiHquWumuS5ie+8jOS9nOWbvjwvdGV4dD48L3N2Zz4='],
      relatedRecordId: '',
      relatedItemId: '',
      isOverdue: true,
      processLog: [
        { time: '2026-07-07 09:00:00', action: '创建工单', operator: '孙长慧', remark: '' },
        { time: '2026-07-07 09:05:00', action: '指派责任人', operator: '王督导', remark: '指派给李员工' },
        { time: '2026-07-07 10:00:00', action: '开始处理', operator: '李员工', remark: '' },
        { time: '2026-07-07 16:00:00', action: '提交整改', operator: '李员工', remark: '已清理消防通道杂物，请验收' }
      ],
      processResult: {
        startTime: '2026-07-07 10:00:00',
        completeTime: '2026-07-07 16:00:00',
        description: '已清理消防通道所有杂物，通道已恢复畅通',
        afterPhotos: ['data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2U4ZjVlOSIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiM0Y2FmNTAiPuWHpueJh+mihOiniOWHuuWumuS5ieWkjeWKoDwvdGV4dD48L3N2Zz4=']
      }
    },
    {
      id: 'WO20250706001',
      storeId: 's003',
      storeName: '苏州吴中果多美',
      deviceId: '',
      deviceName: '',
      category: '卫生',
      severity: '轻微',
      description: '收银台有杂物',
      deadline: 72,
      deadlineTime: '2026-07-09 11:00:00',
      status: 'closed',
      statusName: '已关闭',
      creatorId: 'u001',
      creatorName: '孙长慧',
      assigneeId: 'u002',
      assigneeName: '李员工',
      createTime: '2026-07-06 11:00:00',
      photos: ['data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2Y1ZjVmNSIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiM5OTkiPueUqOaIt+WkjeWKoOiHquWumuS5ie+8jOS9nOWbvjwvdGV4dD48L3N2Zz4='],
      relatedRecordId: 'r002',
      relatedItemId: 'i002',
      isOverdue: false,
      processLog: [
        { time: '2026-07-06 11:00:00', action: '创建工单', operator: '孙长慧', remark: '' },
        { time: '2026-07-06 11:05:00', action: '指派责任人', operator: '王督导', remark: '指派给李员工' },
        { time: '2026-07-06 13:00:00', action: '开始处理', operator: '李员工', remark: '' },
        { time: '2026-07-06 15:00:00', action: '提交整改', operator: '李员工', remark: '已整理收银台' },
        { time: '2026-07-06 16:00:00', action: '验收通过', operator: '孙长慧', remark: '整改合格' }
      ],
      processResult: {
        startTime: '2026-07-06 13:00:00',
        completeTime: '2026-07-06 15:00:00',
        description: '已清理收银台杂物，保持整洁',
        afterPhotos: ['data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2U4ZjVlOSIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiIGZpbGw9IiM0Y2FmNTAiPuWHpueJh+mihOiniOWHuuWumuS5ieWkjeWKoDwvdGV4dD48L3N2Zz4=']
      }
    },
    {
      id: 'WO20250705001',
      storeId: 's001',
      storeName: '长沙果多美',
      deviceId: 'd001',
      deviceName: '大厅摄像头',
      category: '服务',
      severity: '一般',
      description: '员工服务态度不佳',
      deadline: 48,
      deadlineTime: '2026-07-07 10:00:00',
      status: 'rejected',
      statusName: '已退回',
      creatorId: 'u001',
      creatorName: '孙长慧',
      assigneeId: 'u002',
      assigneeName: '李员工',
      createTime: '2026-07-05 10:00:00',
      photos: [],
      relatedRecordId: '',
      relatedItemId: '',
      isOverdue: true,
      processLog: [
        { time: '2026-07-05 10:00:00', action: '创建工单', operator: '孙长慧', remark: '' },
        { time: '2026-07-05 10:05:00', action: '指派责任人', operator: '王督导', remark: '指派给李员工' },
        { time: '2026-07-05 11:00:00', action: '开始处理', operator: '李员工', remark: '' },
        { time: '2026-07-05 14:00:00', action: '提交整改', operator: '李员工', remark: '已对员工进行培训' },
        { time: '2026-07-05 15:00:00', action: '验收退回', operator: '孙长慧', remark: '培训记录不完整，请补充' }
      ],
      processResult: {
        startTime: '2026-07-05 11:00:00',
        completeTime: '2026-07-05 14:00:00',
        description: '已对员工进行服务态度培训',
        afterPhotos: []
      }
    }
  ],

  // ===================== 6. 图片中心 =====================
  images: [
    { id: 'img001', url: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjQwIiBoZWlnaHQ9IjE2MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjQwIiBoZWlnaHQ9IjE2MCIgZmlsbD0iI2U4ZjBmZiIvPjx0ZXh0IHg9IjEyMCIgeT0iODUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTUiIGZpbGw9IiMzYjZmZTAiPuetvuWIsOeFp+eJhzwvdGV4dD48L3N2Zz4=', storeId: 's001', storeName: '长沙果多美', storeKey: 's1', session: '4', photoType: 'sign_in', source: 'record', equipmentName: '', recordId: 'r003', time: '2025-12-02 09:12' },
    { id: 'img002', url: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjQwIiBoZWlnaHQ9IjE2MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjQwIiBoZWlnaHQ9IjE2MCIgZmlsbD0iI2ZmZjJlOCIvPjx0ZXh0IHg9IjEyMCIgeT0iODUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTUiIGZpbGw9IiNlODc3MmUiPumXrumimOeFp+eJhzwvdGV4dD48L3N2Zz4=', storeId: 's001', storeName: '长沙果多美', storeKey: 's1', session: '4', photoType: 'problem', source: 'point', equipmentName: '大厅摄像头', recordId: 'r001', time: '2025-12-02 10:26' },
    { id: 'img003', url: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjQwIiBoZWlnaHQ9IjE2MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjQwIiBoZWlnaHQ9IjE2MCIgZmlsbD0iI2VhZjdlYSIvPjx0ZXh0IHg9IjEyMCIgeT0iODUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTUiIGZpbGw9IiMzZjlmNGEiPuaVtOaUueeFp+eJhzwvdGV4dD48L3N2Zz4=', storeId: 's001', storeName: '长沙果多美', storeKey: 's1', session: '4', photoType: 'rectification', source: 'record', equipmentName: '仓库摄像头', recordId: 'r002', time: '2025-12-02 11:08' },
    { id: 'img004', url: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjQwIiBoZWlnaHQ9IjE2MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjQwIiBoZWlnaHQ9IjE2MCIgZmlsbD0iI2U2ZjdmNCIvPjx0ZXh0IHg9IjEyMCIgeT0iODUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTUiIGZpbGw9IiMwZjlkOGYiPuetvumAgOeFp+eJhzwvdGV4dD48L3N2Zz4=', storeId: 's002', storeName: '成都果多美', storeKey: 's2', session: '3', photoType: 'sign_out', source: 'record', equipmentName: '', recordId: 'r004', time: '2025-12-02 17:40' },
    { id: 'img005', url: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjQwIiBoZWlnaHQ9IjE2MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjQwIiBoZWlnaHQ9IjE2MCIgZmlsbD0iI2VlZjJmNiIvPjx0ZXh0IHg9IjEyMCIgeT0iODUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTUiIGZpbGw9IiM1YjZiN2YiPumXqOW6l+eOr+WigzwvdGV4dD48L3N2Zz4=', storeId: 's002', storeName: '成都果多美', storeKey: 's2', session: '3', photoType: 'problem', source: 'point', equipmentName: '收银台摄像头', recordId: 'r002', time: '2025-12-01 15:22' },
    { id: 'img006', url: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjQwIiBoZWlnaHQ9IjE2MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjQwIiBoZWlnaHQ9IjE2MCIgZmlsbD0iI2YzZWRmZiIvPjx0ZXh0IHg9IjEyMCIgeT0iODUiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTUiIGZpbGw9IiM3YTVhZjgiPuW3oeW6l+eVmeahozwvdGV4dD48L3N2Zz4=', storeId: 's001', storeName: '长沙果多美', storeKey: 's1', session: '2', photoType: 'rectification', source: 'record', equipmentName: '', recordId: 'r001', time: '2025-12-01 09:05' }
  ],

  // ===================== 7. 通知公告 =====================
  // 轮播和弹窗独立控制：每条公告可单独配置是否启用轮播、是否启用弹窗
  // type: 'release'(发版公告) | 'system'(系统公告) | 'activity'(活动公告)
  // carouselEnabled: 是否在首页轮播展示
  // popupEnabled: 是否在首页弹窗展示（首次进入时弹出一次）
  announcements: [
    {
      id: 'a001',
      type: 'release',
      typeLabel: '发版公告',
      title: 'AI商企视界 V2.1.0 新版本发布',
      summary: '本次更新优化了巡店流程，新增通知公告、摄像头管理等功能',
      content: '尊敬的用户：\n\nAI商企视界 V2.1.0 已发布，本次更新内容如下：\n1. 新增通知公告功能（支持轮播与弹窗分开控制）\n2. 新增摄像头列表页与点检类型关联\n3. 巡店记录列表增加摄像头名称展示\n4. 工单列表增加新工单横幅提示\n5. 工单详情增加角色化提示横幅\n6. 图片中心增加摄像头名称\n\n请及时体验新功能，如有问题请联系客服。',
      publishTime: '2026-08-20 09:00:00',
      carouselEnabled: true,
      popupEnabled: true,
      sort: 100,
      link: ''
    },
    {
      id: 'a002',
      type: 'system',
      typeLabel: '系统公告',
      title: '系统维护通知',
      summary: '本周日凌晨2:00-4:00系统将进行例行维护，期间部分功能不可用',
      content: '尊敬的用户：\n\n为提供更稳定的服务，系统将于本周日（2026-08-24）凌晨 2:00-4:00 进行例行维护升级，维护期间以下功能将暂时不可用：\n1. 远程巡店\n2. 现场巡店\n3. 工单创建与处理\n\n其他功能不受影响，维护完成后将自动恢复。给您带来的不便，敬请谅解。',
      publishTime: '2026-08-19 18:00:00',
      carouselEnabled: true,
      popupEnabled: false,
      sort: 90,
      link: ''
    },
    {
      id: 'a003',
      type: 'activity',
      typeLabel: '活动公告',
      title: '夏季巡店竞赛活动开启',
      summary: '即日起至8月31日，累计巡店积分top3的巡检员将获得专属奖励',
      content: '亲爱的巡检员：\n\n夏季巡店竞赛活动正式开启！\n活动时间：2026-08-15 至 2026-08-31\n参与方式：活动期间完成的每一次有效巡店均计积分\n奖励规则：\n- 第1名：奖金2000元\n- 第2名：奖金1500元\n- 第3名：奖金1000元\n\n快来参与吧，丰厚奖励等你来拿！',
      publishTime: '2026-08-15 10:00:00',
      carouselEnabled: true,
      popupEnabled: false,
      sort: 80,
      link: ''
    },
    {
      id: 'a004',
      type: 'system',
      typeLabel: '系统公告',
      title: '节假日值班安排',
      summary: '中秋节期间客服值班时间为9:00-18:00，紧急问题请拨打400热线',
      content: '尊敬的用户：\n\n2026年中秋节假期（9月12日-9月14日）期间，客服值班时间调整为每日 9:00-18:00。\n如遇紧急问题，请拨打400-888-XXXX 紧急热线。\n\n祝您中秋快乐！',
      publishTime: '2026-08-18 14:00:00',
      carouselEnabled: false,
      popupEnabled: true,
      sort: 70,
      link: ''
    }
  ],

  // 通知公告全局配置
  announcementConfig: {
    carouselEnabled: true,   // 轮播总开关
    popupEnabled: true,       // 弹窗总开关
    carouselInterval: 4000,   // 轮播切换间隔（毫秒）
    popupOncePerSession: true // 弹窗每个会话仅弹出一次
  }
};

// 原型演示：合并本地提交产生的巡店记录（一次远程提交会写入同一会话的多条摄像头明细）
(function mergeLocalRecords() {
  try {
    const local = JSON.parse(localStorage.getItem('inspectionRecords') || 'null');
    if (Array.isArray(local) && local.length) MockData.inspectionRecords = local;
  } catch (e) {}
})();

// ===================== 工具函数 =====================

// 根据当前用户获取可见的点检模板
// 巡店管理员：仅看自己账号下的；管理员：看全部；其他角色：通过 parentAdminId 找到所属巡店管理员的模板
function getTemplatesByUser(user) {
  if (!user) return [];
  if (user.role === 'admin') return MockData.inspectionTemplates;
  if (user.role === 'store_admin') {
    return MockData.inspectionTemplates.filter(t => t.ownerAdminId === user.id);
  }
  // 线上巡检员/现场员工：通过 parentAdminId 找到所属巡店管理员的模板
  const parentAdmin = MockData.users.find(u => u.id === user.parentAdminId);
  if (!parentAdmin) return [];
  return MockData.inspectionTemplates.filter(t => t.ownerAdminId === parentAdmin.id);
}

// 获取当前用户账号下管理的用户（巡店管理员专用）
function getUsersByAdmin(adminId) {
  return MockData.users.filter(u => u.parentAdminId === adminId);
}

// ===================== 门店与摄像头工具函数 =====================

// 获取门店详情（包含摄像头对象）
function getStoreById(id) {
  const store = MockData.stores.find(s => s.id === id);
  if (!store) return null;
  // 将 deviceIds 转换为摄像头对象数组
  const devices = (store.deviceIds || []).map(did => MockData.cameras.find(c => c.id === did)).filter(Boolean);
  return { ...store, devices };
}

// 获取当前用户可见的门店列表
function getStoresByUser(user) {
  if (!user) return [];
  if (user.role === 'admin') return MockData.stores;
  if (user.role === 'store_admin') {
    return MockData.stores.filter(s => s.ownerAdminId === user.id);
  }
  // 线上巡检员/现场员工：通过 parentAdminId 找到所属巡店管理员的门店
  return MockData.stores.filter(s => s.ownerAdminId === user.parentAdminId);
}

function getStoresByRegion(region, user) {
  let list = getStoresByUser(user);
  if (!region || region === 'all') return list;
  return list.filter(s => s.region === region);
}

// 摄像头全局共享，不按账号隔离
function getCamerasByUser(user) {
  return MockData.cameras || [];
}

// 获取所有未被门店占用的摄像头（用于新建/编辑门店时关联摄像头）
function getAvailableCameras() {
  // 找出已被门店关联的摄像头ID
  const usedCameraIds = new Set();
  MockData.stores.forEach(s => {
    (s.deviceIds || []).forEach(did => usedCameraIds.add(did));
  });
  return MockData.cameras.map(c => ({ ...c, isUsed: usedCameraIds.has(c.id), usedByStore: getStoreByCameraId(c.id) }));
}

// 查询某个摄像头被哪个门店关联
function getStoreByCameraId(cameraId) {
  const store = MockData.stores.find(s => (s.deviceIds || []).includes(cameraId));
  return store ? store.name : null;
}

// 获取门店的摄像头对象列表
function getStoreCameras(storeId) {
  const store = MockData.stores.find(s => s.id === storeId);
  if (!store || !store.deviceIds) return [];
  return store.deviceIds.map(did => MockData.cameras.find(c => c.id === did)).filter(Boolean);
}

function getDeviceById(storeId, deviceId) {
  const cameras = getStoreCameras(storeId);
  return cameras.find(d => d.id === deviceId) || null;
}

function getTemplateByIndustry(industry, user) {
  const list = user ? getTemplatesByUser(user) : MockData.inspectionTemplates;
  return list.find(t => t.industry === industry);
}

function getWorkOrderById(id) {
  return MockData.workOrders.find(o => o.id === id);
}

function getWorkOrders(filters = {}) {
  let orders = [...MockData.workOrders];
  if (filters.status) orders = orders.filter(o => o.status === filters.status);
  if (filters.storeId) orders = orders.filter(o => o.storeId === filters.storeId);
  if (filters.assigneeId) orders = orders.filter(o => o.assigneeId === filters.assigneeId);
  if (filters.creatorId) orders = orders.filter(o => o.creatorId === filters.creatorId);
  return orders;
}

function getInspectionRecords(filters = {}) {
  let records = [...MockData.inspectionRecords];
  if (filters.type) records = records.filter(r => r.type === filters.type);
  if (filters.storeId) records = records.filter(r => r.storeId === filters.storeId);
  return records;
}

function getRecordById(id) {
  return MockData.inspectionRecords.find(r => r.id === id);
}

function getImages(filters = {}) {
  let imgs = [...MockData.images];
  if (filters.storeId) imgs = imgs.filter(i => i.storeId === filters.storeId);
  if (filters.type) imgs = imgs.filter(i => i.type === filters.type);
  return imgs;
}

// 工单状态流转
const ORDER_STATUS_FLOW = {
  created: { name: '待指派', next: 'assigned', action: '指派', color: '#ff9800' },
  assigned: { name: '待处理', next: 'processing', action: '开始处理', color: '#2196f3' },
  processing: { name: '处理中', next: 'pending_accept', action: '提交整改', color: '#9c27b0' },
  pending_accept: { name: '待验收', next: 'closed', action: '验收通过', reject: 'assigned', rejectAction: '退回重改', color: '#ff5722' },
  closed: { name: '已关闭', next: null, action: null, color: '#4caf50' },
  rejected: { name: '已退回', next: 'processing', action: '重新处理', color: '#f44336' }
};

function getStatusInfo(status) {
  return ORDER_STATUS_FLOW[status] || { name: status, color: '#999' };
}

// 计算倒计时
function getCountdown(deadlineTime) {
  const now = new Date('2026-07-08 12:00:00'); // mock当前时间
  const deadline = new Date(deadlineTime);
  const diff = deadline - now;
  if (diff <= 0) return '已超时';
  const hours = Math.floor(diff / (1000 * 60 * 60));
  const minutes = Math.floor((diff % (1000 * 60 * 60)) / (1000 * 60));
  return `剩余 ${hours}小时${minutes}分`;
}

// 格式化时间
function formatTime(dateStr) {
  const d = new Date(dateStr);
  return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')} ${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}`;
}

// 计算巡店得分
function calculateScore(itemResults) {
  const scored = itemResults.filter(r => r.status !== 'not_applicable');
  if (scored.length === 0) return 0;
  const total = scored.reduce((sum, r) => sum + r.score, 0);
  const maxTotal = scored.reduce((sum, r) => {
    const template = getTemplateByIndustry('零食行业');
    const item = template.categories.flatMap(c => c.items).find(i => i.id === r.itemId);
    return sum + (item ? item.score : 4);
  }, 0);
  return maxTotal > 0 ? Math.round((total / maxTotal) * 100) : 0;
}

// 导出
if (typeof module !== 'undefined' && module.exports) {
  module.exports = { MockData, getStoreById, getDeviceById, getWorkOrderById, getWorkOrders, getInspectionRecords, getRecordById, getStatusInfo, getCountdown, formatTime, calculateScore };
}
