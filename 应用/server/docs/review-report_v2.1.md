# 代码审查报告 —— 摄像头音视频配置功能（v2.1）

> 审查时间：2026-09-11
> 审查范围：本次新增/修改的全部代码文件
> 审查方式：逐文件人工复核 + 与 flip/OpenAPI 链路对照 + 编译验证

---

## 一、审查文件清单

| 文件 | 变更类型 | 结论 |
| --- | --- | --- |
| [CameraAvConfigDictEnum.java](../video_server/src/main/java/com/unicom/video_server/enums/CameraAvConfigDictEnum.java) | 新增 | 通过 |
| [CameraAvConfigDictVO.java](../video_server/src/main/java/com/unicom/video_server/vo/CameraAvConfigDictVO.java) | 新增 | 通过 |
| [CameraAvConfigVO.java](../video_server/src/main/java/com/unicom/video_server/vo/CameraAvConfigVO.java) | 新增 | 通过 |
| [CameraAvConfigSaveDTO.java](../video_server/src/main/java/com/unicom/video_server/dto/CameraAvConfigSaveDTO.java) | 新增 | 通过 |
| [EquipmentCameraAvConfigService.java](../video_server/src/main/java/com/unicom/video_server/service/EquipmentCameraAvConfigService.java) | 重写 | 通过 |
| [EquipmentCameraAvConfigServiceImpl.java](../video_server/src/main/java/com/unicom/video_server/service/impl/EquipmentCameraAvConfigServiceImpl.java) | 重写 | 通过（已补事务注解） |
| [EquipmentCameraAvConfigEntity.java](../video_server/src/main/java/com/unicom/video_server/entity/EquipmentCameraAvConfigEntity.java) | 注释修改 | 通过 |
| [GB28181VO.java](../video_server/src/main/java/com/unicom/video_server/vo/GB28181VO.java) | 注释/Schema 修改 | 通过 |
| [EquipmentCameraController.java](../video_server/src/main/java/com/unicom/video_server/controller/EquipmentCameraController.java) | 新增三接口 | 通过 |

---

## 二、审查要点与结论

### 2.1 设备定位三参数兜底（与 flip 一致性）

`/video/avConfig` 与 `/video/saveAvConfig` 的定位逻辑与 `/video/flip`（L1667-1705）逐行比对：

- `id` 优先：`equipmentCameraService.checkCameraPermission(id)`（含权限校验，无权限抛 `ServiceException`）✅
- `deviceId+channelId`：`findByDeviceIdChannlId` ✅
- `macAddress` 兜底：`StringUtils.isNotEmpty(macAddress)` → `getByMacAddress` ✅
- 全空返回 `errorNoAlert("参数错误：请传入id或deviceId+channelId或MAC地址")` ✅
- 找不到返回 `error("设备不存在")` ✅

### 2.2 留空=保持原值语义

- `validate()`：6 个字典字段空值跳过校验，非法值抛 `ServiceException("xx取值非法")`；3 个数值字段空值跳过，非整数/越界抛明确错误信息 ✅
- `applyIfChanged()`：新值空或与现值相同返回 false（跳过），否则应用变更 ✅
- 无配置记录时以枚举兜底默认值构造现值参与对比，与 OpenAPI 下发链路兜底语义完全一致，保证「保存后再查下发」一致 ✅

### 2.3 videoFormat 独立存储不覆盖其他字段

- videoFormat 落 `equipment_camera` 表，用「只 set id + videoFormat」的部分字段 `updateById`，不会整行覆盖（`MyBatis-Plus` 仅更新非 null 字段）✅
- 其余 8 字段落 `equipment_camera_av_config` 表，upsert（`IdType.INPUT` 主键 + `saveOrUpdate`）✅
- 现值对比以入参 `camera`（Controller 查出的实体）与 DB 中 config 记录为准，无缓存陈旧问题 ✅

### 2.4 值无变化跳过重启

- `saveAvConfig` 返回 `avChanged || formatChanged`；Controller 中 `false` → `success("配置未变化，无需重启")`，不触发 teleboot ✅
- `true` → `videoPlatformComponent.getTeleboot(deviceId)`，try/catch 与 flip 一致（异常仅记日志），统一返回 `success("操作成功，设备正在重启")` ✅

### 2.5 兼容性承诺验证

| 承诺项 | 验证结果 |
| --- | --- |
| `/openApi/getGB28181` 零改动 | ✅ OpenApiController L105-163 逐行核对，无任何修改；兜底默认值（videoFormat=1 / videoControl=0 / 2048 / 2560x1440 / 25 / 50 / audioFormat=1 / sampling=1 / darkMode=2 / lightMode=2 / angle=0）与枚举常量一致 |
| `GB28181VO` 两处 `defaultValue="2"` 未变 | ✅ darkMode/lightMode 仅更新 description/allowableValues 注释，defaultValue 保持 "2" |
| `/video/flip` 及其他既有接口不动 | ✅ flip 逻辑未触碰；新增接口追加在文件末尾 |
| 无 DDL、无数据迁移 | ✅ 无 SQL/迁移脚本变更，存量 176 条数据不动 |
| 无配置记录行为不变 | ✅ 下发链路仍按原兜底默认值 |

### 2.6 取值语义映射（新语义）

- 夜间模式：0 自动转换 / 1 彩色模式 / 2 黑白模式 / 3 定时转换 ✅
- 补光灯模式：0 关闭 / 1 开启 / 2 自动 ✅
- 分辨率 value 用 `x` 分隔（如 `2560x1440`），label 用 `*` 显示（如 `2560*1440`）✅
- 字典接口提供全部下拉选项与数值范围（0-8192 默认 2048 / 1-25 默认 25 / 1-500 默认 50）✅

---

## 三、发现的问题与修复

### 问题 1（已修复）：双表写入缺事务

- **现象**：`saveAvConfig` 涉及两次落库（av_config upsert + equipment_camera 更新），无事务保护。若第二次更新失败，第一次已提交，产生部分成功的不一致状态。
- **依据**：项目 Service 实现惯例为 `@Transactional(rollbackFor = Exception.class)`（9 个既有实现类均如此）。
- **修复**：`saveAvConfig` 增加 `@Transactional(rollbackFor = Exception.class)`。

### 问题 2（已修复）：tasks_v2.1.md 过期描述

- **现象**：「不改动清单」中残留「仅调整 darkMode 兜底默认值」表述，与 T4.4「零改动」的最终用户决策矛盾。
- **修复**：更正为「不修改 `/openApi/getGB28181` 响应结构与下发逻辑（兜底默认值全部保持现状）」。

### 已知取舍（不修改，属既有链路现状）

- teleboot 非 200 / 异常时接口仍返回「操作成功，设备正在重启」——与 `/video/flip` 行为保持一致，属既定设计决策。
- 字典字段不做 trim（传带空格值视为非法），数值字段做 trim——宽松与严格并存，数值宽松处理利于容错，不影响安全。

---

## 四、修复后编译验证

```
mvn -pl video_server -am compile -DskipTests
BUILD SUCCESS（MVN_EXIT=0，476 个源文件全量编译通过）
```

---

## 五、审查结论

**通过**。本次改动共 9 个文件（6 新增/重写、3 修改），核心逻辑（定位兜底、留空保持原值、值无变化跳过重启、双表存储边界）均与既定设计和 flip/OpenAPI 现状一致，兼容性承诺全部兑现。发现的 2 处问题已修复并重新编译验证。

---

## 六、补充变更审查（2026-09-15）

**背景**：用户确认「音频采样率」「图像上下翻转」由只读展示改为开放配置（补充需求）。

**变更文件**：

| 文件 | 变更内容 |
| --- | --- |
| CameraAvConfigDictEnum.java | 新增 `AudioSamplingRatEnum`（1:8kHz/2:14kHz/3:16kHz/4:32kHz） |
| CameraAvConfigDictVO.java | 新增 `audioSamplingRat` 选项列表；`videoAngle` 描述去掉"仅作展示参考" |
| CameraAvConfigSaveDTO.java | 新增可编辑字段 `audioSamplingRat`、`videoAngle`（共 11 个） |
| EquipmentCameraAvConfigServiceImpl.java | 字典补 `audioSamplingRat` 选项；保存补 `audioSamplingRat` 变更对比；新增 `videoAngle` 绝对值更新逻辑（`equipment_camera` 部分字段更新）；`validate` 补两项枚举校验；返回值加 `angleChanged` |

**审查结论**：

1. **audioSamplingRat**：沿用 av_config 表既有流程（校验 → 变更对比 → upsert），`AUDIO_SAMPLING_DEFAULT` 兜底与 OpenAPI 下发链路 `"1"` 一致 ✅
2. **videoAngle**：与 `/video/flip` 共用 `equipment_camera.video_angle`。本接口按**绝对值**写入（0/1），flip 按**取反**写入，两者互不冲突；`String → Integer` 转换前已经过 `VideoAngleEnum` 校验，无 `NumberFormatException` 风险 ✅
3. **兼容性**：`/video/flip` 与 `/openApi/getGB28181` 代码零改动；`OpenApiController` 读 `camera.getVideoAngle()` 逻辑不受影响 ✅
4. **无变化跳过重启**：`videoAngle` 为 null 时视为 `0` 参与对比，与回显/下发兜底语义一致，不产生误判 ✅
5. **事务性**：`videoAngle` 新增一次 `equipment_camera` 部分更新，仍在 `saveAvConfig` 的 `@Transactional` 范围内 ✅

**编译验证**：`mvn -pl video_server -am compile -DskipTests` → BUILD SUCCESS（MVN_EXIT=0）。

**遗留提示（不属代码缺陷）**：设备端是否支持 `audio_sampling_rat` 与 `video_angle` 按新值生效，需设备侧确认；若设备端不识别，接口保存成功但设备行为可能不变。

