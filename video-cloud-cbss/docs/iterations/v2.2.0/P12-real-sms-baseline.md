# P12 告警真实短信接入基线（2026-10-28）

- 起始提交：`d6ac62e02ffa7cc7be9c33baacef91b8eee79361`；开始时 `git status --short --untracked-files=all` 为空。已有内容均可由此提交复查，本轮新增文件起始不存在；不暂存、不提交、不部署或迁移。
- 授权：用户本轮“把这个告警短信逻辑加到告警里面”，接续已确认模板 `SQSJ-yichangqingkuang` 及单条真实短信测试。仅扩大P12为有效告警自动发送；不启用Kafka或发送额外测试短信。
- 已核实调用链：`KafkaClient.run -> createAlarm -> aiAlarmInfoService.save`；全项目仅此生产调用模拟Service。短信通道已有 `MessageUtils.sendAndRecord` 与 `SmsSendEvent`，业务层独立事务写 `sms_send_log`，优先复用，不能绕过发送记录。
- 范围：将模拟Service/测试替换为真实告警短信Service/测试；复用公共短信报文封装、通道、发送记录及 `taskSecondExecutor`；更新Kafka保存后调用、开关和P12/C08记录。无新短信通道、线程池、队列、表或HTTP接口。
- 方案：保存成功且未过滤才异步发送，接收人为设备所属有效账号的加密username解密手机号；固定模板三变量分别为设备名、持久化告警时间、算法名。跳过缺失数据、误报和已删告警；失败局部捕获并脱敏记录，不回滚告警。不做自动重试，以免超时后重复短信。
- 差异材料：`P12-real-sms.patch`，从起始提交提取本轮全部增量，排除patch自身；保留到用户审查完成。历史模拟/单条测试记录保留，不冒充本轮端到端验收。
