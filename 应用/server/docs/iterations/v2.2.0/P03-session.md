# P03 最小调整：现场按门店、远程 sessionId 分组

状态：已实现待审查；验收待验证。2026-10-16 用户要求收回过度设计，采用现有提交接口增加分组字段。

## 当前范围

- 无会话表、start/preview/page/detail 新接口、开始时冻结模板或会话状态机。
- 现有 POST /inspection/remote/submit 和 /inspection/onsite/submit 保持原响应结构，增加 sessionId。
- 客户端生成正 Long 分组ID，用字符串传输；一次远程巡店每台摄像头调用一次原提交接口，共用 sessionId。同企业同一分组限制同人、同门店、同类型，重复摄像头拒绝。每台提交沿用原事务；已成功摄像头不因后续摄像头失败而回滚，不提供整批原子性。
- 现场无需且不接受 equipmentId，使用企业当前完整有效模板；签到照片、总结、两签名、签退照片必填。照片的设备来源为空，工单继续追溯原记录/点检项/门店。
- 上次检查状态按门店现场/摄像头远程，跨操作人；摄像头历史只看远程。未填合格、不适用排除得分与满分，沿用原计分。
- 月次数与首页今日次数按分组去重；旧空 sessionId 记录暂按独立记录计次，避免开发数据未清理时漏计。月得分仍为总得分/总满分加权。
- 时长继续存秒，界面显示 X分X秒；未检查提示由 totalCount-checkedCount 得出。水印/GPS/全屏列表及确认页提示属于前端行为，本仓库未实现前端，不能声称已验收。

## 用例（预期来自用户确认规则）

示例企业10、操作者7、门店20、摄像头30/31，均非真实测试数据。

| ID | 角色、前置与操作 | 预期 | 状态/证据 |
|---|---|---|---|
| M01 | 管理员/巡检员，相同 sessionId 分别提交同店30/31 | 两条明细共享分组、独立计分 | 通过（单元）groupsTwoCamerasWithoutSessionLifecycle；API未执行 |
| M02 | 无设备门店现场提交完整确认资料、items=[] | 全模板合格，设备来源为空，不读摄像头 | 通过（单元）onsiteUsesFullTemplateWithoutReadingCamera；API未执行 |
| M03 | 现场缺签到/总结/店长签名/巡检人签名/签退任一 | 拒绝且不写入 | 通过（单元）validatesSessionCameraRoleAndOnsiteConfirmationBeforeWriting；API未执行 |
| M04 | 缺失/非正sessionId、远程缺设备、现场带设备、入口类型冲突 | 拒绝且不写入 | 通过（单元）同M03；API未执行 |
| M05 | 同企业分组更换门店/操作者/类型，重复摄像头 | 拒绝且不重复写入 | 通过（单元）rejectsReusingSessionAcrossOwnerStoreTypeAndDuplicateCamera；API未执行 |
| M06 | 现场/远程未填、减分、不适用、伪造999分 | 依模板计分，未填合格、全不适用0/0，照片关联明细 | 通过（单元）computesScoresAndSavesPhotosAfterItemId/omittedItemsScoreFullWithoutIncreasingCheckedCount/allNotApplicableIsZeroOverZero（两类型各一次）；API未执行 |
| M07 | 未知项、重复项、非法状态、空模板、无提交权限 | 拒绝且不写入 | 通过（单元）rejectsInvalidItemsAndTypeBeforeWriting/rejectsEmptySnapshot（各两类型）及M03/InspectionAccessTest；API未执行 |
| M08 | 两种类型跨操作者读取上次状态 | 场所+类型隔离，不按操作者过滤 | 通过（单元）lastQualifiedUsesPlaceAndTypeAcrossInspectors（两类型）；API未执行 |
| M09 | 摄像头历史查询 | 仅远程；门店历史保留两种类型 | 通过（单元）InspectionMonthlyTest.historyFiltersCameraWithoutLosingSnapshot；门店两类型分支已审查，真实API未执行 |
| M10 | 同分组两摄像头及另一次现场，月统计/今日统计 | 次数2；月评分按合计满分加权 | 通过（单元/SQL构造检查）InspectionMonthlyTest.homeCountsTwoCamerasAsOneInspection/scoresWithoutRoundingComponentsAndCapsCoverage/sqlFiltersBeforeAggregationAndUsesExistsForAssignedRecords；真实统计未执行 |
| M11 | 照片保存异常、越权工单/照片访问 | 异常传播，保留原事务/权限边界 | 通过（单元）photoFailurePropagatesForTransactionRollback及InspectionWorkOrderPhotoTest三类型照片来源；真实回滚/越权工单照片API未执行 |

## 调用顺序

使用专用账号按既有登录/身份切换接口获取 authToken；不在文档保存凭证。以下ID均需替换为该账号可访问的数据。

1. GET /inspection/remote/template?storeId=S&equipmentId=E1，取得有效项I1；E2同理。
2. POST /inspection/remote/submit，Content-Type: application/json，认证使用既有 authToken 请求头。

```json
{"sessionId":"202610160001","storeId":"S","equipmentId":"E1","type":"remote","duration":61,"items":[]}
```

3. 保持 sessionId/storeId，equipmentId 改为 E2，再调用同接口。响应必须业务码200，data.sessionId相同，data.equipmentId分别E1/E2。items=[]表示全部未填合格；显式结果结构为 {"itemId":"I1","status":"unqualified","photoUrls":[]}。
4. GET /inspection/onsite/template?storeId=S：完整企业模板；新生成另一个 sessionId，通过 POST /inspection/onsite/submit：

```json
{"sessionId":"202610160002","storeId":"S","type":"onsite","duration":61,"summary":"专用测试巡店","signInPhotoUrl":"https://example.test/in","signOutPhotoUrl":"https://example.test/out","storeManagerSignUrl":"https://example.test/manager","inspectorSignUrl":"https://example.test/inspector","items":[]}
```

5. GET /inspectionRecord/pageStoreMonthly?month=2026-10&storeId=S&pageNum=1&pageSize=10；GET /inspectionRecord/homeStats；GET /inspectionRecord/page?pageNum=1&pageSize=10&storeId=S&equipmentId=E1。对照初始状态验证增量次数、加权分值和远程历史过滤。
6. 删除步骤4任一确认字段、替换越权门店/摄像头、复用分组改变操作人或重复摄像头，检查业务失败以及限定sessionId的数据库前后数量不变。

数据库只读核验：先查 information_schema.columns 确认 session_id 存在；按 enterprise_id/session_id 限定查询 inspection_record 的 id、store_id、equipment_id、inspector_id、type、score、total_score、checked_count、total_count，再通过 record_id 查询 inspection_record_item、inspection_photo。不执行迁移或数据清理。

## 验证和审查

本轮最终清理后构建及38项相关单元测试全部通过，0失败/0错误/0跳过；此前40项测试针对已撤销设计，不作为当前实现证据。SQL仅交付 docs/sql/v2.2.0_inspection_session.sql（一个字段和普通索引）；此前创建会话表和重置脚本作废。本轮未执行DDL/DML。

本包基线 HEAD 1a2868a59105e4234fc24eb3f4b12f7a3a29cc13，起始源码备份 cbss-session-baseline-20261016150210/src。P10.md、AnnouncementServiceImpl、AnnouncementApiAcceptance、AnnouncementServiceTest为原有修改，排除本包范围。收缩前源码另备份 cbss-session-before-simplify-20261016/src，不自动提交。


### 本轮只读环境核对

2026-10-16，仓库配置对应测试库 ai_video：information_schema.columns 查询 inspection_record.session_id 结果为0；equipment_id、equipment_name 均为可空。没有连接其他数据库，没有执行DDL或DML。SQL脚本必须由用户执行后，才能用新版运行服务验证提交及分组统计。旧运行服务不能作为本轮新代码的验收对象。

### 审查范围与未覆盖项

- 审查本次增量：原提交事务/调用方、现场模板来源和设备空值、照片/工单设备快照、分组归属/重复限制、月次数SQL和首页次数。复用既有企业锁和摄像头锁，无新增锁机制。撤销的会话设计不计作交付。
- 后续P04/P05已修改月统计、工单责任人校验；本轮只更新月次数去重及相应测试，工单测试补齐当前责任人/门店/角色前置，业务实现不改。
- 单元测试只证明受测逻辑和异常传播，不能证明真实数据库回滚、并发互斥或真实角色授权。真实API、落库前后核验、并发竞争、跨日/跨月多次提交分组的计次口径、水印/GPS内容验证均未执行；月/今日时间筛选沿用原记录create_time，同一session跨月提交会分别进入各月，不将其描述为已解决。
- 未新增整批原子提交、结束巡店状态或整组幂等；重复摄像头返回失败，调用方应保留已成功记录，仅重试失败摄像头。同一分组内模板变更时按各摄像头提交时当前模板校验，不冻结开始模板。
- 无历史数据重置，旧现场记录尚未改成门店记录；本轮只保证新现场记录设备为空。没有擅自清理工单或测试数据。
- 原有四处未提交改动不计入本包；源码与收缩前备份校验保持不变。用户审查仍未完成，真实接口验收仍待验证。


### 最终执行证据

- 2026-10-16 15:32:36（上海时间），JDK 1.8.0_281：`mvn -o -pl video_server -am clean test -Dtest=InspectionSubmissionTest,InspectionMonthlyTest,InspectionTemplateTest,InspectionAccessTest,InspectionCameraTest,InspectionWorkOrderPhotoTest -Dsurefire.failIfNoSpecifiedTests=false -Dmaven.test.dependency.excludes=org.springframework:spring-test`，BUILD SUCCESS。
- InspectionAccessTest 3、InspectionCameraTest 5、InspectionMonthlyTest 6、InspectionSubmissionTest 17、InspectionTemplateTest 4、InspectionWorkOrderPhotoTest 3，共38项通过。证据：`video_server/target/surefire-reports/TEST-com.unicom.video_server.service.*.xml`；完整日志：`video_server/target/inspection-minimal-final-tests.log`。
- 已clean后重新编译，target中不存在撤销的InspectionSession类。git diff --check通过；原有P10及三处Announcement文件字节校验不变。
- 本轮真实HTTP请求：0；新字段数据库核验：缺失；因此真实API与落库验收结论为未执行/待验证，不能标记全部验收通过。每条用例表内单列真实API状态。
- 代码增量审查未发现单元覆盖范围内的阻塞问题；跨月分次提交计次和前端流程仍有上述边界，不将38项单元通过扩大为全量业务通过。没有启动/停止用户现有服务，没有提交代码或执行数据库变更。
- 可复查增量：`P03-session.patch`，只含本包文件，不含P10/Announcement既有改动。用户审查状态为待审查。
