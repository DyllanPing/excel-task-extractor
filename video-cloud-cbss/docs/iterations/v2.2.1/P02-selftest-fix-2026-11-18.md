# P02 修复及继续自测（2026-11-18）

结论：已修复首次自测发现的代码阻塞，真实分享生命周期及匿名拒绝链路通过；续测已补齐浏览器真实画面、成功计数、20次并发及重开保留非零次数验证。前端生成分享链接和二维码的新契约也已完成浏览器实测，见文末“前端生成链接后的实测”。多账号权限矩阵、并发生命周期竞争、故障注入及手机扫码仍未完整验证，不作整包验收通过结论。

## 授权与修改

延续上一对话用户明确授权：“测试有问题修复然后继续测试啊，前后端代码你都能改”。本轮只修复分享测试所需问题，没有实施其他任务包、提交、部署或执行数据库迁移。

| 范围 | 修改及原因 |
|---|---|
| `unicom_common/.../ResponseResult.java` | 两参数构造方法改为初始化当前对象，恢复匿名响应的 code/message/timestamp |
| `unicom_common/.../BaseExceptionHandler.java` | 缺少参数、参数类型错误及错误请求方式返回明确提示，保留现有 code=500 契约 |
| `role_right_shiro/.../CustomerTokenFilter.java` | 认证拒绝响应显式编码为 UTF-8，修复 Windows 默认 GBK 导致的中文乱码；没有放宽认证 |
| `video_server/src/main/resources/application-local.yml` | 新增本地联调配置，分享页面基址为 `http://localhost:9009/#`，可通过 `DEVICE_SHARE_H5_BASE_URL` 覆盖；仅启用 local profile 时生效 |
| 前端 `src/views/public-play/index.vue`、路由和路由守卫 | 补齐 `/#/publicPlay?equipmentId=...&token=...` 访客页面；仅调用已有匿名分享预览接口，使用现有 Jessibuca HLS 播放器；无效链接、播放失败明确提示，清理播放器并忽略过期请求结果；访客页面不读取后台身份 |
| 前端设备详情组件 | SIP 密码为空时显示空值，避免解密异常使整个详情页无法渲染、阻塞二维码入口 |
| 前端 `vue.config.js` | 开发代理日志对分享 token 脱敏 |
| 回归测试 | 新增 ResponseResultTest、CustomerTokenFilterTest、前端 scripts/check-p02-share.cjs；复用原有测试依赖 |

前端工作区：`D:/workapp/Trae CN/workSpace/cbss-video/video-business-web`。原有未跟踪的 `scripts/check-p07-device.cjs` 未修改。

## 已执行验证

| 检查 | 结果 |
|---|---|
| Maven 全模块编译及选定测试 | `-pl video_server -am test` 成功：ResponseResultTest 2、DeviceShareServiceTest 18、DeviceQueryEnhancementTest 4、ResourceRegionTest 6，共 30 项通过 |
| UTF-8 认证回归 | 以 `-DargLine=-Dfile.encoding=GBK` 执行 `-pl role_right_shiro -am test`，ResponseResultTest 2 和 CustomerTokenFilterTest 1 通过；验证修复不依赖 JVM 默认编码。两轮共 31 项不同的后端测试通过 |
| 前端回归脚本 | 通过：空 SIP 密码、无效链接、过期响应保护、播放器启动、销毁及访客路由不读取后台身份 |
| ESLint | 所有本轮修改的前端 JS/Vue 文件通过 |
| 9 项匿名真实请求 | 伪造/非法凭证、缺少设备ID、缺少token、设备ID格式错误、POST错误方法均明确拒绝；匿名生成/撤销/读取二维码均返回完整401及正确中文提示 |
| 真实生成 | 两台测试设备生成二维码和指向实际访客页面的链接成功 |
| 重复生成 | 关闭二维码弹窗后重开，再通过“复制链接”触发生成接口，链接与原链接相同，分享记录未重复、计数未重置 |
| 撤销与重开 | 撤销后旧链接页面显示“分享已取消或无效”；重开产生新链接，旧链接继续拒绝；仍使用同一分享记录，次数保留 |
| 跨设备凭证 | D2 已开启分享时，将 D1 凭证用于 D2，返回“分享已取消或无效” |
| 失败预览计数 | 离线设备及中台拒绝的在线标记设备均不增加观看次数，数据库复核为0 |
| 最终恢复 | 两台设备均恢复 share_status=0、token=NULL，分享记录软删除，view_number=0；保留测试产生的分享历史记录，未硬删除 |

全模块命令（JDK 1.8，项目根目录）：

```powershell
mvn -o -pl video_server -am test '-Dtest=ResponseResultTest,DeviceShareServiceTest,DeviceQueryEnhancementTest,ResourceRegionTest' '-Dsurefire.failIfNoSpecifiedTests=false' '-Dmaven.test.dependency.excludes=org.springframework:spring-test' '-Dfile.encoding=UTF-8'
mvn -o -pl role_right_shiro -am test '-Dtest=ResponseResultTest,CustomerTokenFilterTest' '-Dsurefire.failIfNoSpecifiedTests=false' '-DargLine=-Dfile.encoding=GBK' '-Dmaven.test.dependency.excludes=org.springframework:spring-test'
```

UTF-8 过滤器修复后重新编译其所在模块及公共模块并通过测试；没有在此后再次执行未改动的 video_server 全模块测试。初次单独运行过滤器测试使用了本地 Maven 缓存中的旧 common JAR，曾复现旧构造缺陷；最终通过上述 reactor 命令使用当前公共模块源码，测试成功。

前端命令（前端根目录）：

```powershell
node scripts/check-p02-share.cjs
node node_modules/eslint/bin/eslint.js --no-fix vue.config.js src/router/index.js src/router/permission/index.js src/views/public-play/index.vue src/views/user/monitor/components/monitor-device-info/index.vue scripts/check-p02-share.cjs
```

## 真实播放阻塞及后续

- D1：`1940310444878987265`，“注册中的设备”，数据库状态离线。
- D2：`2041336019919245314`，“0407”，数据库和列表显示在线；实际匿名预览仍失败。通过现有 VideoPlatformComponent 单独核查相同设备/通道的取流响应：HTTP 200、中台业务码100、data为空，消息包含“设备不存在”；没有返回HLS地址。核查仅输出状态和布尔分类，不记录中台凭证、完整响应或流地址。
- 因没有取流成功，未执行20次并发成功计数，未确认浏览器真实画面、手机扫码、成功计数以及重开保留非零历史计数。页面和播放器的隔离测试不替代真实视频验收。
- 未执行真实多账号、跨企业/跨辖区权限矩阵、真实数据库故障注入或设备归属变更；现有隔离测试覆盖部分对应逻辑。
- 用户回复“我找一下好了和你说”。取得有分享管理权限且可播放的设备后，继续成功预览、浏览器画面、20次并发计数、撤销重开及次数保留验证；不重复申请当前范围的编码授权。

## 本地服务与证据

前端仍为 localhost:9009。后端已启动，PID=37244，端口9900，启用 local profile。启动时使用当前三个模块的 target/classes，第三方JAR从 target/lib读取，排除 role_right_shiro/unicom_common 内部模块JAR，避免Mapper重复加载。实际classpath保存在 `video_server/target/p02-runtime-classpath.txt`，启动参数为 `-Dfile.encoding=UTF-8 -cp <classpath> com.unicom.Application --spring.profiles.active=local`。

localhost 分享基址仅用于本机联调；手机扫码或部署验收需配置手机可访问的前端基址（当前前端为 hash 路由，基址包含 `/#`），不得把本机链接当成已可跨设备访问的部署结果。

- 构建及测试：`video_server/target/p02-fix-reactor-tests.log`、`p02-filter-reactor-utf8-test.log`。
- 匿名接口结果：`video_server/target/p02-fix-api-results.json`（9项全部passed=true）。
- 在线标记设备失败结果：`video_server/target/p02-online-preview-result.json`。
- 最终只读状态：`video_server/target/p02-fix-final-state.txt`；D1 shareId=9、D2 shareId=11，均软删除、次数0、设备token清空。
- 运行日志：`video_server/target/backend-p02-utf8.out.log`、`.err.log`。
- 截图：`video_server/target/p02-fix-revoked.jpg`，访客页显示“分享已取消或无效”。
- 只读探针：`video_server/target/P02StateProbe.java`、`P02StreamProbe.java`，数据库只读连接、显式事务、最终rollback。

临时保存真实分享链接的两个文件已删除。证据位于被忽略的target目录，不随代码自动提交。已保留登录页面供下次继续测试。

## 可播放设备续测（2026-11-18 16:40–16:48）

用户在上一对话最后补充“默认分组里面的能播放设备可以播放了”，本对话要求继续。沿用原有测试及必要修复授权，仅补验原先受设备状态阻塞的项目；本轮没有新增业务代码或修改配置，没有提交、部署、迁移或直接SQL写入。

测试设备为默认分组“能播放设备”，equipmentId=`1940351302936428547`。只读探针确认初始share_status=0、token为空、无分享行。前后端分别运行于localhost:9009及9900。首次进入后台遇到Redis连接被远端关闭导致500；日志确认客户端自动重连成功，页面重载后恢复，未为该瞬时故障修改代码。

| 检查 | 真实结果 |
|---|---|
| 生成及匿名浏览器播放 | 管理页面开启分享成功；访客页显示设备名称和真实视频画面，观看次数1；只读核验shareId=12、view_number=1 |
| 20次并发成功预览 | 使用单个HttpClient同时发出20个GetAsync请求，不带后台身份；全部HTTP 200、业务code=200、有播放地址；返回计数排序后完整等于2–21，断言通过；数据库view_number=21 |
| 重复生成 | 点击“复制链接”触发已有生成接口，取得链接与原链接一致；随后撤销后数据库次数仍为21，无额外计数或清零 |
| 撤销及失效 | 通过管理页面撤销，访客页面重载显示“分享已取消或无效”；只读核验设备share_status=0、token为空、shareId=12软删除、view_number=21 |
| 重开及累计次数 | 重开签发不同凭证；原链接仍被拒绝；只读核验沿用shareId=12、恢复有效、次数仍为21；新链接显示真实画面和观看次数22，数据库同为22 |
| 最终恢复 | 再次撤销，新链接也失效；只读核验share_status=0、token为空、shareId=12软删除、view_number=22；保留测试产生的历史累计次数，未清零或硬删除 |
| 其他测试设备 | 复核之前D1、D2仍为关闭分享、token为空、分享行软删除、次数0 |

并发检查使用现有.NET HttpClient和Task.WhenAll，无新增依赖；断言20个响应全部成功、有播放地址，计数无重复或缺口。SQL核验继续复用`P02StateProbe`的只读连接和rollback，没有直接修改业务表。并发结果只证明本次20个成功请求未丢增量，不替代负载测试或生成/撤销竞争测试。访客页未手动清除浏览器后台会话；匿名请求由已有`previewDeviceShare`无后台身份请求实现，命令行并发请求也不传后台身份。

证据均位于`video_server/target/`：

- `p02-concurrent-success-results.json`：20个并发请求的HTTP状态、业务码、是否含播放地址及计数，不保存流地址或凭证。
- `p02-success-count-state.txt`、`p02-success-revoked-state.txt`、`p02-success-reopened-state.txt`、`p02-success-new-preview-state.txt`、`p02-success-final-state.txt`：对应数据库状态。
- `p02-success-play.jpg`、`p02-success-reopened.jpg`：真实播放及次数1/22的页面截图；`p02-success-final-revoked.jpg`：最终失效页面截图。
- 临时分享链接文件`p02-current-share.json`、`p02-reopened-share.json`已删除；访客页已关闭，保留后台页供用户检查。

本轮只增加真实补验证据，没有重跑未改动源码的Maven/ESLint。仍未执行手机跨设备扫码、真实多账号/跨企业/跨辖区完整权限矩阵、设备归属失效、生成/撤销/预览并发竞争及数据库故障注入。既有已接受风险仍见P02.md“安全复审与本次提交授权”；本次成功播放不改变风险结论。

## 前端生成链接后的实测（2026-11-18）

用户要求实际自测，并在本对话右侧浏览器亲自完成登录。前端为localhost:9009；后端为9900。验证的是当前`{equipmentId,token}`契约及前端本地二维码生成，本节替代旧契约的页面验收证据。

开始时，“能播放设备”（1940351302936428547）已开启分享、shareId=12、累计23次；“注册中的设备”（1940310444878987265）为关闭分享、shareId=9软删除、次数0。前者用于读取和真实播放，后者用于开启、撤销和重开；本次没有撤销前者的已有分享。

| 检查 | 结果 |
|---|---|
| 二维码弹窗 | 正常显示前端生成的PNG，无分享链接输入框，打印/复制/取消分享按钮保留；未实际打印 |
| 二维码与复制链接 | 链接使用当前http协议、localhost域名和9009端口，包含正确设备ID及43位token；用现有ZXing实际解码页面PNG，与复制结果逐字符一致 |
| 重复打开弹窗 | 关闭重开再复制，链接相同；数据库仍为23次，未因读取二维码计数 |
| 不带后台身份的真实请求 | 命令行GET预览成功，code=200、有播放地址，次数24；未传登录身份或浏览器会话 |
| 浏览器播放 | 分享页成功显示真实画面，次数25；浏览器要求播放手势时点击播放后出画面 |
| 开启/撤销/重开 | 第二台设备可开启并复制当前站点链接；撤销后旧链接显示“分享已取消或无效”；重开链接变化，旧链接仍无效；新链接通过分享校验后因离线显示“视频暂时无法播放” |
| 最终恢复 | 第二台设备再次撤销，新链接也显示失效；share_status=0、token为空、shareId=9软删除、次数0；可播放设备保留原分享，shareId=12有效、次数25；0407设备仍关闭、次数0 |
| 匿名/跨设备拒绝 | 跨设备token、缺少token返回code=500；匿名读取凭证、开启分享和撤销分享均code=401，响应无凭证数据；5项断言通过 |

首次播放遇到“服务器繁忙”，日志为VideoResultDTO的NoClassDefFoundError；实查运行目录仅剩35个class文件。已恢复全模块编译，将三个内部模块classes复制到系统临时目录，保留原启动参数并替换这些类目录后重启，后续真实预览成功。第三方JAR仍使用原路径；运行副本目录和classpath分别记录在target的`p02-current-origin-runtime-root.txt`及`p02-current-origin-runtime-classpath.txt`。此次仅修复联调运行环境，未修改业务代码，也未覆盖工作区已有的ApiAuthServiceImpl修改。

新证据均在video_server/target：`p02-current-origin-qr.jpg`、`p02-current-origin-qr.png`、`p02-current-origin-play.jpg`、`p02-current-origin-revoked.jpg`；`p02-current-origin-initial-state.txt`、`p02-current-origin-before-play-state.txt`、`p02-current-origin-final-state.txt`；`p02-current-origin-anonymous-result.json`、`p02-current-origin-anonymous-checks.json`；`p02-current-origin-restore-compile.log`。二维码解码检查为P02QrDecodeCheck，比较内容时不输出凭证；数据库核验仍为只读连接、显式事务和rollback。临时明文链接文件及包含详情背景的原始截图已清理，仅保留二维码弹窗裁剪图和播放/失效页证据。

没有提交、推送、部署、迁移或直接SQL写入。新增两次成功预览计入真实累计次数，23增至25；没有清零历史计数。本轮未重复20次并发测试、手机扫码、多账号权限矩阵、故障注入或实际打印；这些限制继续保留。
