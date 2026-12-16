# Tasks v2.1 —— 摄像头音视频参数配置

> 前置确认结论（用户已确认）：
> 1. 设备固件已升级，夜间模式/补光灯按**新语义**解析（dark: 0自动转换/1彩色/2黑白/3定时；light: 0关闭/1开启/2自动），旧注释一并更新
> 2. 分辨率**落库/下发用 `x` 分隔**（如 `2560x1440`），字典附显示名（`2560*1440`）
> 3. 保存接口采用**全量保存**（一次保存全部可编辑字段，保存即生效）
> 4. **值无变化则跳过 teleboot 重启**；有变化才重启，重启调用失败/异常仍返回成功（与 flip 行为一致）
> 5. **默认值不变，映射按新的**：DB 列默认值 `'2'`、OpenAPI 兜底默认 `"2"`、GB28181VO `defaultValue="2"`、存量 176 条 `dark_mode='2'` 数据**全部不改、不做迁移**（新语义下按"黑白模式"解释，用户已知悉接受）

---

## T1 数据库（无 DDL，仅可选数据迁移项）

**T1.1 [可选，待用户决策] 存量 dark_mode 数据迁移**

现状：`equipment_camera_av_config` 共 176 条，全部 `dark_mode='2'`（旧语义=自动；新语义=黑白）。
若需将存量"旧自动"迁移为新语义"0 自动转换"，执行（**未获明确授权不执行**）：

```sql
UPDATE equipment_camera_av_config SET dark_mode = '0' WHERE dark_mode = '2';
```

> 说明：旧语义 0(关闭)/1(开启) 与新语义无一一对应关系，无法机械映射；仅 '2'(旧自动→新自动) 存在明确映射。存量 0/1 值（当前无）保持不动。

**T1.2 [可选] 字段默认值对齐**：`dark_mode` 列默认值 `'2'` → `'0'`（新语义默认自动转换）。代码侧已保证显式写入，此项优先级低。

## T2 后端-字典枚举与 VO/DTO（video_server）

**T2.1** 新增 `enums/CameraAvConfigDictEnum.java`：单文件嵌套枚举字典（darkMode/lightMode/videoFormat/videoControl/videoResolution/audioFormat/audioSamplingRat/videoAngle 的 value+label）+ 数值范围常量（码率 0-8192 默认 2048；帧率 1-25 默认 25；I帧间隔 1-500 默认 50）。提供 value→label 与合法性校验辅助方法，供字典接口与保存校验复用。

**T2.2** 新增 `vo/CameraAvConfigDictVO.java`：各字段选项列表（`List<Option{value,label}>`）+ 数值字段范围（min/max/default）。

**T2.3** 新增 `vo/CameraAvConfigVO.java`：配置回显 VO（String 类型，字段与 `GB28181VO.AVConfig` 对齐，另含 `videoAngle`、`videoFormat`）。

**T2.4** 新增 `dto/CameraAvConfigSaveDTO.java`：设备定位参数（id/deviceId/channelId/macAddress）+ 11 个可编辑字段（String，含 audioSamplingRat、videoAngle）。字段留空=保持原值。

## T3 后端-Service

**T3.1** `EquipmentCameraAvConfigService` 新增方法（impl 实现）：

| 方法 | 职责 |
|---|---|
| `getAvConfigDict()` | 构建字典 VO（枚举转选项，分辨率附显示名） |
| `getAvConfigVO(EquipmentCameraEntity camera)` | 读 `equipment_camera_av_config`（无记录用默认值）+ `equipment_camera.video_format/video_angle` 组装回显 VO |
| `boolean saveAvConfig(EquipmentCameraEntity camera, CameraAvConfigSaveDTO dto)` | ① 枚举/范围/分辨率合法性校验（非法抛 `ServiceException`，面向用户文案）② 与现值对比（含空值=保留原值）③ 无变化返回 false；有变化 upsert `equipment_camera_av_config`（主键 `equipment_id`）+ 变更时更新 `equipment_camera.video_format` / `equipment_camera.video_angle`，返回 true |

**T3.2** 更新以下两处 `darkMode`/`lightMode` 的 `@Schema` 注释为新语义（不改字段/表结构/报文结构）：
- [EquipmentCameraAvConfigEntity.java](../video_server/src/main/java/com/unicom/video_server/entity/EquipmentCameraAvConfigEntity.java)
- [GB28181VO.java](../video_server/src/main/java/com/unicom/video_server/vo/GB28181VO.java)（下发设备报文 VO，L78-L84；`defaultValue="2"` 保持不变，仅注释/allowableValues 按新语义更新）

## T4 后端-Controller（EquipmentCameraController，参考 flip 模式）

**T4.1** `GET /video/avConfigDict` —— 返回 `ResponseResult<CameraAvConfigDictVO>`。

**T4.2** `GET /video/avConfig` —— 入参 `id` / `deviceId+channelId` / `macAddress`（三参数兜底定位，与 flip 完全一致；id 方式走 `checkCameraPermission`），返回 `ResponseResult<CameraAvConfigVO>`；设备不存在返回 `error("设备不存在")`。

**T4.3** `POST /video/saveAvConfig`（`@RequestBody` DTO）—— 定位设备同上 → `saveAvConfig` → `false`：`success("配置未变化，无需重启")`；`true`：调 `videoPlatformComponent.getTeleboot(deviceId)`，try/catch 与 flip 一致（异常仅记日志），返回 `success("操作成功，设备正在重启")`。

**T4.4 [已取消]** ~~OpenAPI 兜底默认值 `"2"` → `"0"`~~：用户决策"默认值不变"，[OpenApiController.java](../video_server/src/main/java/com/unicom/video_server/controller/OpenApiController.java) `getGB28181` 下发逻辑**零改动**。

## T5 验证

- T5.1 每完成 T2/T3/T4 即编译检查（`mvn -pl video_server -am compile -q` 或 IDE 诊断），零错误进入下一任务
- T5.2 代码审查（输出 `review-report_v2.1.md`）
- T5.3 生成 API 自测用例（输出 `api-test-case_v2.1.md`）

## 顺序与依赖

```
T2(枚举/VO/DTO) → T3(Service) → T4(Controller+OpenAPI) → T5(编译/审查/用例) → 收尾
T1(可选数据迁移) 独立，由用户决策是否执行
```

## 不改动清单（兼容性承诺）

- 不修改 `/openApi/getGB28181` 响应结构与下发逻辑（兜底默认值全部保持现状）
- 不修改 `/video/flip` 及其他既有接口（`video_angle` 由 flip 与保存接口共用，flip 行为不变）
- 不修改表结构、不新增表（`audio_sampling_rat`、`video_angle` 均为已有字段，本次仅开放配置入口）
