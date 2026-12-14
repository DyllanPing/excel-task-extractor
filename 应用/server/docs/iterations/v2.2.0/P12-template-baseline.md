# P12 短信模板调整基线（2026-10-23）

- 用户本轮调用 back-task P12 并给出模板，随后回复“继续”；仅调整已实现 P12 的模拟文案、对应回归和交付记录。
- 起始提交：`5b656dfa6a51a9bc148b3f331671675ad9d23506`。本轮相关 Service、测试、P12.md、plan.md 起始均无差异，起始内容保留于该提交；新增文件起始不存在。
- 起始已有修改（不属于本包，不覆盖、不暂存、不提交）：`role_right_shiro/src/main/java/com/unicom/role_right_shiro/service/impl/UserServiceImpl.java`、`role_right_shiro/src/main/java/com/unicom/role_right_shiro/shiro/realm/UserRealm.java`、`video_server/src/main/java/com/unicom/video_server/controller/OpenApiController.java`。检查包括未跟踪文件，起始无未跟踪文件。
- 复查路径：`KafkaClient.createAlarm` 保存成功且有效时调用 `AlarmSmsSimulationService.simulate`，全项目仅此生产调用方；模拟门禁、账号归属、脱敏与异常隔离均复用已有实现。
- 文案契约依据用户原文：`【联通湖南产业互联】(AI商企视界) ${arg1}于${arg2}识别到${arg3}异常情况，请悉知！`。arg1=设备名称，arg2=告警发生时间，arg3=算法名称。保留半角括号、括号后一个空格及中文感叹号。
- Java 日期格式沿用 `yyyy-MM-dd HH:mm:ss` 表示日历年（不能改为代表周所属年的 `YYYY`）；不引入模板引擎或新增模板配置。
- 预计修改：模拟 Service 文案、已有测试精确断言、C08 文案及 P12 实施记录；通过聚焦 Maven 测试、增量审查和配置静态检查验证。无新 API、数据库变更、真实短信、Kafka消费或部署。
- 本轮差异保存在 `P12-template.patch`，从上述提交提取并排除既有三个文件的修改；基线保留至用户审查完成。
