# API 自测用例 —— 摄像头音视频配置功能（v2.1）

> 用例范围：`/video/avConfigDict`、`/video/avConfig`、`/video/saveAvConfig` 三个新增接口
> 鉴权方式：与既有管理端接口一致（Shiro 会话），需登录后调用
> 约定：`errorNoAlert` 静默错误；`ServiceException` 统一由全局异常处理器包装

---

## 一、接口 1：GET /video/avConfigDict（配置字典）

| 编号 | 用例名称 | 前置条件 | 请求 | 预期结果 |
| --- | --- | --- | --- | --- |
| D-01 | 正常获取字典 | 已登录 | `GET /video/avConfigDict` | code=200；返回 darkMode/lightMode/videoFormat/videoControl/videoResolution/audioFormat/audioSamplingRat/videoAngle 共 8 组 Option 列表 |
| D-02 | 字典取值正确性 | 同上 | 同上 | darkMode 选项为 0:自动转换/1:彩色模式/2:黑白模式/3:定时转换；lightMode 为 0:关闭/1:开启/2:自动；videoFormat 为 1:H.264/2:H.265；audioSamplingRat 为 1:8kHz/2:14kHz/3:16kHz/4:32kHz；videoAngle 为 0:关闭/1:开启 |
| D-03 | 分辨率 value/label 分隔符 | 同上 | 同上 | videoResolution 选项 value=`2560x1440`（x 分隔）、label=`2560*1440`（* 显示），共 4 档 |
| D-04 | 数值范围正确性 | 同上 | 同上 | videoBitRate min=0/max=8192/default=2048；videoFPS min=1/max=25/default=25；videoIFG min=1/max=500/default=50 |
| D-05 | 未登录调用 | 未登录 | 同上 | 被鉴权拦截，返回未授权 |

---

## 二、接口 2：GET /video/avConfig（配置回显）

### 2.1 定位参数

| 编号 | 用例名称 | 前置条件 | 请求 | 预期结果 |
| --- | --- | --- | --- | --- |
| Q-01 | 按 id 定位 | 摄像头 id=100 存在且当前用户有权限 | `GET /video/avConfig?id=100` | code=200，返回 CameraAvConfigVO |
| Q-02 | id 无权限 | 摄像头存在但无当前用户权限（非本人机构/门店） | `GET /video/avConfig?id=100` | 抛 `ServiceException`（与 flip 的 checkCameraPermission 行为一致） |
| Q-03 | id 不存在 | id=99999 不存在 | `GET /video/avConfig?id=99999` | error，"设备不存在" |
| Q-04 | 按 deviceId+channelId 定位 | 设备存在 | `GET /video/avConfig?deviceId=34020000001320000001&channelId=34020000001310000001` | code=200，返回 VO |
| Q-05 | 只有 deviceId 缺 channelId | — | `GET /video/avConfig?deviceId=34020000001320000001` | errorNoAlert，"参数错误：请传入id或deviceId+channelId或MAC地址" |
| Q-06 | 按 macAddress 兜底 | 设备存在且 mac 唯一 | `GET /video/avConfig?macAddress=AA:BB:CC:DD:EE:FF` | code=200，返回 VO |
| Q-07 | 全部参数为空 | — | `GET /video/avConfig` | errorNoAlert，"参数错误：请传入id或deviceId+channelId或MAC地址" |
| Q-08 | 参数传齐但设备不存在 | deviceId/channelId 组合无记录 | `GET /video/avConfig?deviceId=x&channelId=y` | error，"设备不存在" |

### 2.2 回显数据

| 编号 | 用例名称 | 前置条件 | 请求 | 预期结果 |
| --- | --- | --- | --- | --- |
| Q-11 | 已有配置记录回显 | id=100 在 `equipment_camera_av_config` 有记录 | `GET /video/avConfig?id=100` | 各字段与 DB 记录一致；videoFormat/videoAngle 取自 `equipment_camera` |
| Q-12 | 无配置记录默认值回显 | id=101 无 av_config 记录 | `GET /video/avConfig?id=101` | darkMode=2、lightMode=2、videoControl=0、videoBitRateOpt=2048、videoResolution=2560x1440、videoFPS=25、videoIFG=50、audioFormat=1、audioSamplingRat=1 |
| Q-13 | videoFormat/videoAngle 兜底 | id=101 的 video_format 为空、video_angle 为 null | 同上 | videoFormat=1、videoAngle=0 |
| Q-14 | 回显值与下发报文一致 | Q-11 保存后 | 保存配置后调用 `POST /openApi/getGB28181`（HMAC） | 下发 AVConfig 各字段与 `/video/avConfig` 回显一致（含 videoAngle、audioSamplingRat） |

---

## 三、接口 3：POST /video/saveAvConfig（配置保存）

### 3.1 定位参数

| 编号 | 用例名称 | 请求体定位段 | 预期结果 |
| --- | --- | --- | --- |
| S-01 | id 定位成功 | `{"id":100,...}` | 正常保存流程 |
| S-02 | id 无权限 | `{"id":100,...}`（无权限） | 抛 `ServiceException`（同 flip） |
| S-03 | deviceId+channelId 定位 | `{"deviceId":"...","channelId":"...",...}` | 正常保存流程 |
| S-04 | macAddress 兜底定位 | `{"macAddress":"AA:BB:CC:DD:EE:FF",...}` | 正常保存流程 |
| S-05 | 全空定位 | `{}` | errorNoAlert，"参数错误：请传入id或deviceId+channelId或MAC地址" |
| S-06 | 定位参数无匹配 | `{"deviceId":"not_exist","channelId":"not_exist",...}` | error，"设备不存在" |

### 3.2 校验逻辑

| 编号 | 用例名称 | 请求体关键字段 | 预期结果 |
| --- | --- | --- | --- |
| S-11 | 夜间模式合法值 | `"darkMode":"3"` | 保存成功，DB darkMode=3 |
| S-12 | 夜间模式非法值 | `"darkMode":"9"` | 抛"夜间模式取值非法"，DB 不变 |
| S-13 | 补光灯模式合法值 | `"lightMode":"2"` | 保存成功（新语义：2=自动） |
| S-14 | 补光灯模式非法值 | `"lightMode":"5"` | 抛"补光灯模式取值非法" |
| S-15 | 视频编码格式非法值 | `"videoFormat":"3"` | 抛"视频编码格式取值非法" |
| S-16 | 分辨率非法值（* 分隔） | `"videoResolution":"2560*1440"` | 抛"视频分辨率取值非法"（落库必须 x 分隔） |
| S-17 | 音频编码格式非法值 | `"audioFormat":"6"` | 抛"音频编码格式取值非法" |
| S-18 | 码率边界值 | `"videoBitRateOpt":"0"` / `"8192"` | 均保存成功 |
| S-19 | 码率越界 | `"videoBitRateOpt":"8193"` | 抛"视频码率取值范围：0-8192" |
| S-20 | 码率非整数 | `"videoBitRateOpt":"20.5"` | 抛"视频码率必须为整数" |
| S-21 | 帧率边界/越界 | `"videoFPS":"25"` 成功；`"videoFPS":"0"` / `"26"` 抛"视频帧率取值范围：1-25" | 边界含端点 |
| S-22 | I帧间隔边界/越界 | `"videoIFG":"500"` 成功；`"videoIFG":"501"` / `"0"` 抛"I帧间隔取值范围：1-500" | 边界含端点 |
| S-23 | 码率带空格 | `"videoBitRateOpt":" 2048 "` | trim 后保存成功，DB 值为 `2048` |
| S-24 | 音频采样率合法/非法 | `"audioSamplingRat":"4"` 成功；`"audioSamplingRat":"5"` 抛"音频采样率取值非法" | DB audio_sampling_rat=4 |
| S-25 | 图像上下翻转合法/非法 | `"videoAngle":"1"` 成功；`"videoAngle":"2"` 抛"图像上下翻转取值非法" | DB video_angle=1 |

### 3.3 留空=保持原值

| 编号 | 用例名称 | 请求体关键字段 | 预期结果 |
| --- | --- | --- | --- |
| S-31 | 全留空 | `{"id":100}`（无任何配置字段） | 返回"配置未变化，无需重启"，DB 不变，不触发重启 |
| S-32 | 部分留空 | `{"id":100,"darkMode":"1"}`（其余空，DB darkMode=2） | 仅 darkMode 更新为 1，其余字段不变；触发重启 |
| S-33 | 值与现值相同 | `{"id":100,"darkMode":"2",...}`（全部与 DB 现值一致） | 返回"配置未变化，无需重启"，不触发 teleboot |
| S-34 | 无配置记录首次保存 | id=101 无 av_config 记录，`{"id":101,"darkMode":"2"}`（与默认值相同） | 视为无变化，返回"配置未变化，无需重启"（不插入记录） |
| S-35 | 无配置记录首改 | id=101，`{"id":101,"videoFPS":"20"}` | 插入 av_config 记录，darkMode 等未改字段按默认值落库，触发重启 |

### 3.4 设备表字段独立存储（videoFormat / videoAngle）

| 编号 | 用例名称 | 请求体关键字段 | 预期结果 |
| --- | --- | --- | --- |
| S-41 | 仅改编码格式 | `{"id":100,"videoFormat":"2"}` | `equipment_camera.video_format`=2，av_config 表不动；触发重启 |
| S-42 | 编码格式不变+其他字段变 | `{"id":100,"videoFormat":"1",...}`（现值 1） | 仅其他字段更新；videoFormat 不触发 UPDATE 语句 |
| S-43 | videoFormat 留空 | `{"id":100,"videoFPS":"20"}` | `equipment_camera` 表不动，仅 av_config 更新 |
| S-44 | 仅改图像上下翻转 | `{"id":100,"videoAngle":"1"}`（现值 0） | `equipment_camera.video_angle`=1，av_config 表不动；触发重启 |
| S-45 | 翻转值不变+其他字段变 | `{"id":100,"videoAngle":"0",...}`（现值 0） | 仅其他字段更新；video_angle 不触发 UPDATE 语句 |
| S-46 | videoAngle 留空 | `{"id":100,"videoFPS":"20"}` | `equipment_camera` 表不动，仅 av_config 更新 |

### 3.5 重启行为

| 编号 | 用例名称 | 前置条件 | 预期结果 |
| --- | --- | --- | --- |
| S-51 | 有变化触发重启 | 配置有实际变化，中台 teleboot 可达 | 返回"操作成功，设备正在重启"（code=200 时 response 关闭） |
| S-52 | teleboot 异常不打断保存 | 配置有变化，中台不可达/抛异常 | 仍返回"操作成功，设备正在重启"，日志记录"保存音视频配置后重启设备出错"（与 flip 行为一致） |
| S-53 | 保存后设备拉取新配置 | S-51 完成后设备重启 | 设备 `POST /openApi/getGB28181` 返回更新后的 AVConfig |

---

## 四、联动回归用例

| 编号 | 用例名称 | 步骤 | 预期结果 |
| --- | --- | --- | --- |
| R-01 | flip 回归 | 通过保存接口设置 videoAngle=0 后调用 `GET /video/flip?id=100` | 行为与改动前一致：videoAngle 翻转为 1 并重启；随后 `/video/avConfig` 回显 videoAngle=1 |
| R-02 | OpenAPI 回归 | 未保存过配置的设备调用 `POST /openApi/getGB28181` | 下发兜底默认值不变（darkMode=2/lightMode=2 等），存量 176 条数据不受影响 |
| R-03 | 字典-回显-保存闭环 | 字典取一个合法值 → 保存 → 回显 | 回显值等于保存值 |
| R-04 | 保存-下发闭环 | 保存 → 设备拉取 getGB28181 | 下发值等于保存值（videoFormat/videoControl 等全字段） |

---

## 五、测试数据准备

- 至少 2 台有权限摄像头：一台已有 av_config 记录（如 id=100），一台无记录（如 id=101）
- 1 台无权限摄像头（用于 S-02/Q-02）
- macAddress 唯一的设备（用于 Q-06/S-04）
- OpenAPI HMAC 签名工具（appKey/secret，用于 Q-14/R-02/R-04）

## 六、执行说明

- 预期结果中「触发重启」可通过中台 teleboot 日志或设备重启现象确认；联调环境若无中台，S-51 以「接口返回成功 + 异常日志」判定（S-52 同理）
- 涉及 DB 断言的用例（S-11/S-13/S-18/S-21/S-22/S-23/S-24/S-25/S-32/S-35/S-41/S-44）通过查询 `equipment_camera_av_config` / `equipment_camera` 表核对
