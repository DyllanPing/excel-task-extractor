# P04 / P07 / P12 实施基线

- 日期：2026-10-15；用户明确授权三个包一起执行，仍按包分别交付。
- 起始提交：`29aaa5d14185d5b068b023a6a4a33ad9308d4bbf`；起始 `git status --short` 为空，包含未跟踪文件检查。
- 通过此提交可恢复所有已有文件起始内容；新增文件在合并差异 `P04-P07-P12.patch` 中完整保留，各包记录归属。不暂存、不提交、不部署、不迁移。
- 前置：P03、P06 已实现，用户审查与真实环境验收仍有待完成项，不将其视为全部验收通过。
- P07 复用 P06 的账号辖区校验，设备读入口叠加设备区域和所属账号区域；不扩展资源写授权。
- 起始本地9900已有进程，未提供测试身份；后续用户提供本地测试账号，实际环境和运行版本见下文。

## 环境与执行方法

- 用户随后提供本地9009页面和三个测试账号，授权使用内部浏览器及识别本地登录验证码。凭证仅用于进程环境和登录表单，不写入文件。内部浏览器成功登录超管。
- 保留用户9900进程，使用已有 `InspectionApiReadOnlyLauncher` 的可选端口参数在127.0.0.1:9901启动本轮target/classes。定时任务禁用，Kafka/Canal强制关闭，业务SQL日志关闭。正常登录和身份切换会更新会话及既有登录审计；不执行业务DML/DDL。
- 只读数据库连接复用已有 `AnnouncementDatabaseProbe.openReadOnlyConnection()`，配置库为ai_video；连接readOnly，事务性探测结束rollback。不读取或打印密码、Token、解密用户名。
- 临时进程启动时既有硬件TCP监听器报端口占用；HTTP正常启动，无需启用该无关监听器。此项不归本次包处理。
- 验收客户端为 `DeviceMonthlyApiAcceptance`（main，不作为自动单测）。`captcha` 参数获取验证码至被忽略的target目录；人工识别后将账号、密码和验证码分别注入API_TEST_USER/API_TEST_PASSWORD/API_TEST_CAPTCHA，再无参数执行。仅输出业务码、行数、角色和数据ID，不输出凭证。
- 客户端固定访问9901；只调用登录、身份列表/切换、月评分、历史只读查询和设备分页/导出。不触发告警、不建立Kafka连接。

构建/回归命令（仅命令进程切换完整JDK8，沿用P06的测试classpath兼容措施，未修改依赖/POM）：

```powershell
$env:JAVA_HOME='C:/Program Files/Java/jdk1.8.0_281'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
mvn -pl video_server -am test '-Dtest=InspectionMonthlyTest,DeviceQueryEnhancementTest,AlarmSmsSimulationTest,ResourceRegionTest,AdminPageControllerTest,InspectionSubmissionTest,InspectionAccessTest' '-Dsurefire.failIfNoSpecifiedTests=false' '-Dmaven.test.dependency.excludes=org.springframework:spring-test'
```

初轮两处局部变量重名导致生产编译失败，已修复；随后测试数据中的算法ID类型错误导致测试编译失败，已修复；42项首次运行有1项测试替身空门店ID预期不一致，显式返回null后通过。以上失败不计为通过。

增加摄像头历史回归及综合分临界值检查后，2026-10-15 10:29:48 构建成功，43项通过。模拟实现归入Service后的最终复验另记录于各包，不能把此前结果冒充后续结果。

最终业务增量包含导出完全重复行去重；2026-10-15 10:43:27 重新执行上述命令，BUILD SUCCESS，43项、零失败/错误/跳过。完整证据 `video_server/target/P04-P07-P12-final-tests.log`，各类surefire报告位于同一target目录。target证据不纳入patch，保留可重复运行的测试源码。

真实验收最终使用同一业务代码重启9901。超管90台/地市10台分页导出一致，产品[1,2]命中5/1台；地市外市过滤返回0。企业管理员25家门店当前月零记录、另一身份无门店，逐条SQL及记录合计前后核验通过。各包列明未覆盖项，整体不宣称真实验收全部通过。

完整回归后仅调整手工客户端的产品取样为正ID（历史目录含0），使用JDK8 javac独立编译并实际运行通过，未再改生产代码。验收结束已停止自己启动的9901进程25080（前一轮14620也已停止）；保留用户9900进程18488。未执行索引迁移、提交或部署。
