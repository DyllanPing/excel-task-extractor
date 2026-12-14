/**
 * 静态变量，可以存放一些常量
 * 比如本地仓库存储的键值、正在表达式、提示信息等
 */

// local store 本地仓库存储本地的键值
const vuexStore = {
  profilePic: "vuex_profile_pic",
  username: "vuex_username",
  roles: "vuex_roles",
  permissions: "vuex_permissions",
  isYunwangxiaowei: "vuex_is_yunwangxiaowei",
};

// 正则表达式
const regEx = {
  // 手机号
  phone: /^1(3\d|4[01456879]|5[0-35-9]|6[2567]|7[0-8]|8\d|9[0-35-9])\d{8}$/,
  // 手机号验证码
  phoneCode: /^\d{6}$/,
  // 密码
  password: /^(?=.*[A-Z])(?=.*[a-z])(?=.*\d)(?=.*[!@#$%^&*()\-_=+{};:,<.>])[A-Za-z\d!@#$%^&*()\-_=+{};:,<.>]{8,20}$/,
  // 设备名称
  deviceName: /^[A-Za-z0-9一-龥]+$/,
  // SN码或MAC地址
  sn: /^[A-Za-z0-9]{10,}$/,
  // 华为 sn 校验
  huaweiSn: /^21024.*/,
  // 分组名称
  groupName: /^[\u4e00-\u9fa5A-Za-z0-9!@#$%^&*()\-_=+{};:,<.>]+$/,
};

// 播放器依赖文件地址
const dependencyFile = {
  src: "https://obs-hncs.cucloud.cn/paperless/jessibuca-pro/jessibuca-pro-demo.js",
  decoder: "https://obs-hncs.cucloud.cn/paperless/jessibuca-pro/decoder-pro.js",
};

// 静态变量
const STATIC = {
  // 发送手机验证码最大长度
  PHONE_CODE_LENGTH: 6,
  // 密码最大长度
  PASSWORD_MAX_LENGTH: 20,
  // 账号最大长度（登录、管理员账号、用户账号）
  ACCOUNT_MAX_LENGTH: 50,
  // 设备名称最大长度
  DEVICE_NAME_MAX_LENGTH: 50,
  // 视频链接为空符号
  VIDEO_LINK_EMPTY_SYMBOL: "空",
  // 特殊处理算法编码
  SPECIAL_TREATMENT_CODES: ["people_counting"],
  // 所属行业选项
  INDUSTRY_LIST: [
    {
      value: 90,
      text: "食品生产企业",
    },
    {
      value: 91,
      text: "社会餐饮",
    },
    {
      value: 92,
      text: "学校食堂",
    },
    {
      value: 93,
      text: "单位食堂",
    },
    {
      value: 94,
      text: "校外供餐单位",
    },
    {
      value: 95,
      text: "特殊食品",
    },
    {
      value: 96,
      text: "电梯",
    },
    {
      value: 97,
      text: "气站",
    },
    {
      value: 98,
      text: "药店",
    },
    {
      value: 99,
      text: "其他",
    },
  ],
  // 无权限提示语
  NO_AUTH_TIP: "很抱歉，您当前账号权限不足，请联系管理员协助",
};

export { vuexStore, regEx, dependencyFile, STATIC };
