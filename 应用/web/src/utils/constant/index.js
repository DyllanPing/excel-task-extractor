/**
 * 静态变量，可以存放一些常量
 * 比如本地仓库存储的键值、正在表达式、提示信息等
 */
// 静态变量
const STATIC = {
  // 特殊管理员账号
  ADMIN: "admin",
  // 登录页存本地存放账号信息的的键值
  ACCOUNT_KEY: "accountInfo",
  // 发送手机验证码最大长度
  PHONE_CODE_LENGTH: 6,
  // 密码最大长度为20位
  PASSWORD_MAX_LENGTH: 20,
  // 账号最大长度（登录、管理员账号、用户账号）
  ACCOUNT_MAX_LENGTH: 50,
  // 人流算法code
  AI_CROWD_CODE: "people_counting",
  // 无权限提示语
  NO_AUTH_TIP: "很抱歉，您当前账号权限不足，请联系管理员协助",
  // 设备名称最大长度
  DEVICE_NAME_MAX_LENGTH: 50,
  // 地市账号
  CITY_ACCOUNT: [
    "changsha",      // 长沙
    "zhuzhou",       // 株洲
    "xiangtan",      // 湘潭
    "hengyang",      // 衡阳
    "shaoyang",      // 邵阳
    "yueyang",       // 岳阳
    "changde",       // 常德
    "zhangjiajie",   // 张家界
    "yiyang",        // 益阳
    "chenzhou",      // 郴州
    "yongzhou",      // 永州
    "huaihua",       // 怀化
    "loudi",         // 娄底
    "xiangxi"        // 湘西（湘西土家族苗族自治州）
  ],
};

// 正则表达式
const regEx = {
  // 手机号
  phone: /^1(3\d|4[01456879]|5[0-35-9]|6[2567]|7[0-8]|8\d|9[0-35-9])\d{8}$/,
  // 手机号验证码
  phoneCode: /^\d{6}$/,
  // 密码
  password: /^(?=.*[A-Z])(?=.*[a-z])(?=.*\d)(?=.*[!@#$%^&*()\-_=+{};:,<.>])[A-Za-z\d!@#$%^&*()\-_=+{};:,<.>]{8,20}$/,
  // 账号（字母+数字，最长 50 位）
  account: /^[a-zA-Z0-9]{4,50}$/,
  // 设备名称
  deviceName: /^[A-Za-z0-9一-龥]+$/,
  // 分组名称
  groupName: /^[\u4e00-\u9fa5A-Za-z0-9!@#$%^&*()\-_=+{};:,<.>]+$/,
};

// 手机号登录账号校验规则
const phoneUsernameRules = [
  { required: true, message: "请输入手机号", trigger: ["blur", "change"] },
  { pattern: regEx.phone, message: "请输入正确的手机号", trigger: ["blur", "change"] },
];

// 账号密码登录 / 账号管理新增校验规则
const accountUsernameRules = [
  { required: true, message: "请输入手机号/账号", trigger: ["blur", "change"] },
  { pattern: regEx.account, message: "手机号/账号需4-50位字母或数字", trigger: ["blur", "change"] },
];

// 管理员账号新增：不允许纯数字账号
const adminAccountUsernameRules = [
  ...accountUsernameRules,
  {
    validator: (rule, value, callback) => {
      if (value && /^\d+$/.test(value)) {
        callback(new Error("账号不能为纯数字"));
      } else {
        callback();
      }
    },
    trigger: ["blur", "change"],
  },
];

export { accountUsernameRules, adminAccountUsernameRules, phoneUsernameRules, regEx, STATIC };
