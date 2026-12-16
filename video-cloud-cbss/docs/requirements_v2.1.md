# Requirements v2.1 —— 摄像头音视频参数配置

> 来源：用户提供的产品功能清单（摄像头相关功能字段）。
> 参考实现：`/video/flip`（[EquipmentCameraController.java L1662-1700](../video_server/src/main/java/com/unicom/video_server/controller/EquipmentCameraController.java)）。
> 补充需求：用户确认音频采样率（`audio_sampling_rat`）与图像上下翻转（`video_angle`）一并纳入本次配置范围。

---

## 1. 背景

摄像头管理页面需新增「摄像头相关功能」参数配置能力，包括夜间模式、补光灯模式、视频编码格式、码流控制、码率、分辨率、帧率、I帧间隔、音频编码格式、音频采样率、图像上下翻转。

图像上下翻转已有独立接口 `/video/flip`（字段 `equipment_camera.video_angle`），音频采样率字段 `equipment_camera_av_config.audio_sampling_rat` 已存在但此前无管理端配置入口，两者按补充需求纳入本次统一配置表单。

设备侧已有配置拉取链路（`/openApi/getGB28181`）与远程重启能力（`getTeleboot`），本次仅需开发管理端查询/保存/字典接口，复用既有链路生效。

## 2. 功能清单

### F1 摄像头功能参数字典接口

后端提供字典接口，返回各字段的可选项（供前端下拉渲染）：

| 字段 | 取值与含义 | 默认值 |
|---|---|---|
| darkMode 夜间模式 | 0:自动转换 / 1:彩色模式 / 2:黑白模式 / 3:定时转换 | 维持存量 `2`（新语义下=黑白模式；用户决策：默认值不改、不做数据迁移） |
| lightMode 补光灯模式 | 0:关闭 / 1:开启 / 2:自动 | 2（自动） |
| videoControl 码流控制 | 0:固定码流 / 1:可变码流 | 0 |
| videoFormat 视频编码格式 | 1:H.264 / 2:H.265 | 1 |
| videoBitRateOpt 视频码率(Kbps) | 数值 0-8192 | 2048 |
| videoResolution 视频分辨率 | 固定下拉：2560x1440 / 1920x1080 / 1280x720 / 720x576 | 2560x1440 |
| videoFPS 视频帧率 | 1-25 | 25 |
| videoIFG I帧间隔 | 1-500 | 50 |
| audioFormat 音频编码格式 | 1:G.711 / 2:AAC / 3:G.723.1 / 4:G.729 / 5:G.722.1 | 1 |
| audioSamplingRat 音频采样率 | 1:8kHz / 2:14kHz / 3:16kHz / 4:32kHz | 1（8kHz） |
| videoAngle 图像上下翻转 | 0:关闭 / 1:开启 | 0（与 `/video/flip` 共用同一字段） |

### F2 摄像头功能参数查询接口

按设备查询当前配置（管理端回显）：

- 设备定位方式与 `/video/flip` 一致：`id` / `deviceId+channelId` / `macAddress` 三参数兜底
- 返回上述全部字段当前值；无 `equipment_camera_av_config` 记录时返回默认值
- 权限：`id` 方式走 `checkCameraPermission`

### F3 摄像头功能参数保存接口

保存配置并使设备生效：

- 入参：设备定位参数 + 上述全部可编辑字段（含 audioSamplingRat、videoAngle）
- 校验：取值合法性（枚举值/数值范围/分辨率固定选项）
- 落库：`equipment_camera.video_format`（编码格式）+ `equipment_camera.video_angle`（图像上下翻转，按绝对值更新）+ `equipment_camera_av_config`（其余字段，不存在则插入）
- 生效：参考 flip 逻辑调用 `getTeleboot` 远程重启设备；返回"操作成功，设备正在重启"语义
- 兼容：不修改 `/openApi/getGB28181` 现有响应结构

## 3. 用户故事

- 作为运营/商户用户，我在摄像头设置页可以选择夜间模式、补光灯、编码格式、码流、码率、分辨率、帧率、I帧间隔、音频编码、音频采样率、图像上下翻转，保存后设备重启并以新参数工作。
- 作为前端，我通过字典接口渲染各字段下拉选项，无需硬编码。
- 作为前端，我通过查询接口回显设备当前配置。

## 4. 验收标准

1. `GET` 字典接口返回 F1 表全部字段的可选项与默认值。
2. 查询接口：三种设备定位方式均可返回当前配置；无配置记录时返回默认值而非报错。
3. 保存接口：
   - 合法参数保存成功，`equipment_camera_av_config` 记录 upsert 正确，`video_format` / `video_angle` 更新正确；
   - 非法参数（越界码率/未知枚举/未知分辨率）返回明确错误信息且不落库；
   - 保存后触发 teleboot，返回成功提示；teleboot 调用异常时仍返回成功（与 flip 行为一致）并记录日志。
4. `/openApi/getGB28181` 行为不变（存量设备不受影响）。
5. 编译零错误。

## 5. 非目标（Out of Scope）

- 不开发页面（前端另做）
- 不改变 `/video/flip` 既有接口行为（与保存接口共用 `video_angle` 字段，两个入口均可写）
- 不做定时转换（夜间模式=3）的具体时间段配置（需求未给出）
