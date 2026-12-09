# Project Analysis v2.1 —— 摄像头音视频参数配置功能扫描报告

> 本次迭代（v2.1：摄像头相关功能字段配置）开发前对项目实际状态的扫描结果。
> 仅列出与本次任务实际相关的内容，其他维度从简。
> 如与实际代码冲突，以实际代码为最终事实来源。

---

## 1. 技术栈（与本次任务相关）

| 类别 | 技术 | 版本 |
|---|---|---|
| 运行时 | Java | 1.8 |
| 框架 | Spring Boot | 2.2.0.RELEASE |
| ORM | MyBatis-Plus | 3.3.1 |
| API 文档 | Springfox + Knife4j / swagger-annotations v3 | 3.0.x |
| 安全 | Apache Shiro（`role_right_shiro`） | 1.5.3 |

## 2. 模块结构

```
ai_video (父 POM)
├── unicom_common        公共工具/配置/枚举/异常
├── role_right_shiro     认证授权（SessionUserUtils / UserService）
└── video_server         核心业务（本次变更所在模块）
```

## 3. 数据库（已验证实际 DDL，本迭代无需变更表结构）

### 3.1 `equipment_camera_av_config`（已存在，DESCRIBE 已验证）

| 字段 | 类型 | 默认值 | 说明（现有实体注释） |
|---|---|---|---|
| `equipment_id` | bigint PK | - | 关联 `equipment_camera.id`，`IdType.INPUT` |
| `dark_mode` | varchar(10) NOT NULL | `2` | 夜间模式 |
| `light_mode` | varchar(10) NOT NULL | `2` | 补光灯模式 |
| `video_control` | varchar(10) NOT NULL | `0` | 码流控制（0固定/1可变） |
| `video_bit_rate_opt` | varchar(10) NOT NULL | `2048` | 视频码率(Kbps) |
| `video_resolution` | varchar(20) NOT NULL | `2560x1440` | 视频分辨率（`WxH` 格式） |
| `video_fps` | varchar(10) NOT NULL | `25` | 视频帧率 |
| `video_ifg` | varchar(10) NOT NULL | `50` | I帧间隔 |
| `audio_format` | varchar(10) NOT NULL | `1` | 音频编码格式 |
| `audio_sampling_rat` | varchar(10) NOT NULL | `1` | 音频采样率 |

### 3.2 `equipment_camera`（相关字段，已存在）

| 字段 | 类型 | 说明 |
|---|---|---|
| `video_format` | varchar | 视频编码格式（1:H.264 / 2:H.265） |
| `video_angle` | int | 图像上下翻转（0关闭/1开启）—— 已开发到页面（`/video/flip`） |
| `mac_address` | varchar | MAC 地址 |
| `device_id` / `channel_id` | varchar | 设备编码 / 通道编码 |

对应实体：[EquipmentCameraAvConfigEntity.java](../video_server/src/main/java/com/unicom/video_server/entity/EquipmentCameraAvConfigEntity.java)、[EquipmentCameraEntity.java](../video_server/src/main/java/com/unicom/video_server/entity/EquipmentCameraEntity.java)
已有 Service：`EquipmentCameraAvConfigService extends IService<...>`（空实现，仅 CRUD 能力）。

## 4. 配置下发链路（关键机制，已验证代码）

1. 设备侧通过 `POST /openApi/getGB28181`（HMAC 签名鉴权）拉取国标+音视频配置：[OpenApiController.java L105-163](../video_server/src/main/java/com/unicom/video_server/controller/OpenApiController.java)。
   - `avConfig.videoFormat` 取自 `equipment_camera.video_format`（默认 "1"）
   - 其余字段取自 `equipment_camera_av_config`（空记录时使用默认值）
   - `videoAngle` 取自 `equipment_camera.video_angle`（默认 "0"）
   - **分辨率下发格式为 `2560x1440`（x 分隔）**，非 `*`
2. 修改配置后需调用 `videoPlatformComponent.getTeleboot(deviceId)`（`GET {中台}/api/device/control/teleboot/{deviceId}`）远程重启设备，设备重启后重新拉取 GB28181 配置生效。参考 `/video/flip` 实现：[EquipmentCameraController.java L1662-1700](../video_server/src/main/java/com/unicom/video_server/controller/EquipmentCameraController.java)。
3. flip 的三参数定位模式（`id` → `deviceId+channelId` → `macAddress` 兜底）+ `checkCameraPermission(id)` 权限校验。

## 5. API 风格（现状，新增接口需保持一致）

- Controller 返回统一 `ResponseResult<T>`（`success` / `error` / `errorNoAlert`）
- URL：camelCase 动词式（`/video/updateDevice`、`/video/flip`、`/video/saveScreenConfig`）
- Swagger：类上 `@Api`，方法上混用 `@ApiOperation`（旧）与 `@Operation`（新），参数 `@Parameter`
- 设备定位三参数模式：`id` / `deviceId+channelId` / `macAddress`
- 字典模式已有先例：[InspectionUserController.java L58-62](../video_server/src/main/java/com/unicom/video_server/controller/InspectionUserController.java) `GET /dict` 返回 `List<Map<String,String>>`；`DictDTO{dictCode, dictValue}`

## 6. 现状缺口（本次迭代要开发的内容）

| 能力 | 现状 |
|---|---|
| 配置查询接口（管理端） | **无** |
| 配置保存接口（管理端） | **无** |
| 摄像头功能字段字典接口 | **无** |
| 数据表/字段 | 已存在，无 DDL 变更 |
| 设备拉取配置链路 | 已存在（`/openApi/getGB28181`） |
| 远程重启能力 | 已存在（`getTeleboot`） |
| 图像上下翻转（video_angle） | 已开发到页面（`/video/flip`） |

## 7. 风险与语义差异（需用户确认）

1. **夜间模式语义变化**：现有 DB 默认 `2`（旧注释：0关闭/1开启/2自动；OpenAPI 下发默认 "2"）。新需求为 0:自动转换/1:彩色/2:黑白/3:定时转换，默认 0。**值语义完全不同**，若设备固件按旧语义解析，将导致行为错乱。
2. **补光灯模式语义变化**：旧注释（0:红外/1:白光/2:智能补光）→ 新需求（0:关闭/1:开启/2:自动，默认 2）。默认值 2 恰好仍表示"自动/智能"，兼容性较好，但 0/1 含义变化。
3. **分辨率分隔符**：需求文档写 `2560*1440`，现有数据与下发格式为 `2560x1440`。[AI推断] `*` 仅为 UI 显示格式，落库与下发保持 `x` 分隔。
4. 设备重启（teleboot）会造成画面短暂中断，属既有 flip 相同行为。

## 8. 测试现状

- 存在 [EquipmentCameraControllerTest.java](../video_server/src/test/java/com/unicom/video_server/controller/EquipmentCameraControllerTest.java)、[EquipmentCameraServiceImplTest.java](../video_server/src/test/java/com/unicom/video_server/service/impl/EquipmentCameraServiceImplTest.java)，本次验证以编译 + 接口自测用例为主。
