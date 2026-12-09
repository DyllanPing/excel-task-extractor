# 前端对接变更说明 —— 摄像头音视频配置（新增 2 个可编辑字段）

> 日期：2026-09-15
> 变更范围：在已交付的「摄像头音视频配置」接口（`/video/avConfigDict`、`/video/avConfig`、`/video/saveAvConfig`）基础上，**新增开放 2 个可编辑字段**。
> 本文档**仅含本次变更部分**，未变更内容（接口路径、定位参数、留空语义、8 个原有字段等）一律不改，按已交付文档执行。

---

## 1. 变更概览

| 接口 | 变更内容 |
| --- | --- |
| `GET /video/avConfigDict` | **新增** `audioSamplingRat` 选项数组；`videoAngle` 选项数组此前已有，取值不变 |
| `GET /video/avConfig` | 返回字段不变（两字段本就返回）；**语义变更**：`audioSamplingRat`、`videoAngle` 由「仅展示」改为「**可编辑**」 |
| `POST /video/saveAvConfig` | 请求体**新增** `audioSamplingRat`、`videoAngle` 两个可提交字段 |

> 可编辑字段总数：9 → **11**。

---

## 2. 详细变更

### 2.1 GET /video/avConfigDict —— 字典新增项

响应 data 中**新增** `audioSamplingRat`（`videoAngle` 已有，此处一并列出便于对照）：

```json
{
  "audioSamplingRat": [
    { "value": "1", "label": "8kHz" },
    { "value": "2", "label": "14kHz" },
    { "value": "3", "label": "16kHz" },
    { "value": "4", "label": "32kHz" }
  ],
  "videoAngle": [
    { "value": "0", "label": "关闭" },
    { "value": "1", "label": "开启" }
  ]
}
```

其余字典项（darkMode / lightMode / videoFormat / videoControl / videoResolution / audioFormat / videoBitRate / videoFPS / videoIFG）**完全不变**。

### 2.2 GET /video/avConfig —— 字段由「仅展示」改为「可编辑」

响应 JSON 结构不变，以下两个字段此前已在返回中，本次在**表单中增加可编辑控件**：

| 字段 | 取值 | 表单控件建议 | 变更 |
| --- | --- | --- | --- |
| audioSamplingRat | 1:8kHz / 2:14kHz / 3:16kHz / 4:32kHz | 下拉 | 由「仅展示」→ **可编辑** |
| videoAngle | 0:关闭 / 1:开启 | 下拉（或开关） | 由「仅展示」→ **可编辑** |

> 摄像头无配置记录时后端已按默认值兜底返回（`audioSamplingRat` 默认 `1`、`videoAngle` 默认 `0`），前端无需处理 null。

### 2.3 POST /video/saveAvConfig —— 请求体新增 2 个字段

```json
{
  "audioSamplingRat": "3",
  "videoAngle": "1"
}
```

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| audioSamplingRat | String | 否 | 1:8kHz / 2:14kHz / 3:16kHz / 4:32kHz；留空 = 保持原值 |
| videoAngle | String | 否 | 0:关闭 / 1:开启（**绝对值，非翻转**）；留空 = 保持原值 |

其余字段与响应提示（`配置未变化，无需重启` / `操作成功，设备正在重启`，均为 code=200）**均不变**。

---

## 3. 校验与错误（新增部分）

两字段均为字典字段，传非法值返回 code=500，message 直接展示：

| message | 触发场景 |
| --- | --- |
| 音频采样率取值非法 | `audioSamplingRat` 传了非 1/2/3/4 的值 |
| 图像上下翻转取值非法 | `videoAngle` 传了非 0/1 的值 |

---

## 4. 前端注意事项

1. **`videoAngle` 与 `/video/flip` 共用同一字段**：本表单是**绝对值**提交（0 关闭 / 1 开启），翻转按钮是**取反**操作。若页面同时保留翻转按钮，建议翻转成功后重新调用 `/video/avConfig` 刷新表单，避免表单值滞后于实际值。
2. **留空 = 保持原值**：全量提交时直接回传「回显值 + 修改值」即可，不会清空数据。
3. **有变更才重启**：提交后若两个字段均无实际变化且其他字段也没变，仍返回 `配置未变化，无需重启`，不触发设备重启。

---

## 5. 联调要点

| 场景 | 预期 |
| --- | --- |
| 字典接口 | 返回 `audioSamplingRat`（4 项）、`videoAngle`（2 项）选项 |
| 打开弹窗 | 两字段可见且**可编辑**，默认值为 `audioSamplingRat=1`、`videoAngle=0` |
| 提交 `audioSamplingRat=3`、`videoAngle=1` | code=200，message="操作成功，设备正在重启" |
| 提交 `audioSamplingRat=5` | code=500，"音频采样率取值非法" |
| 提交 `videoAngle=2` | code=500，"图像上下翻转取值非法" |
| 两个字段均传空 | 保持原值，不报错 |
