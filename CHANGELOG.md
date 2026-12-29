# CourseSchedule 更新日志

## v2.5.1 (2026-12-29)

- 长按日历日期，在日期旁的快捷菜单中添加考试、临时加课或调课。临时加课可直接选择本学期已结课、未排课的课程，无需查找原课日期。
- 「加课」或「调课 / 补课」移至当日安排标题旁，与「周课表」并排。选课列表沿用弹窗底色，消除深色模式下的黑色矩形，保留圆角点击反馈。
- 点周课表顶部的周数可按日期范围跳周。课程设置新增「周课表简称」，只用于网格和列表，今日页、详情、考试和 Excel 保留全名。
- 今日页提示下一节课是否需要换教室、节次是否重叠。点课程详情中的「本次教室」可复制当次上课地点。
- 删除考试、时段、课程或学期，以及清除所有课程信息后，可在底部提示消失前撤销最近一次删除。关联的考试和调课记录一并恢复。
- 设置中的「导入、导出与备份」默认折叠，操作说明集中到右上角「？」。JSON 备份可保存课程简称，并兼容旧备份。
- 改善大字号下的今日卡片、周课表、日历和底部导航排版。系统关闭动画时省略翻周缩放、淡出和月历滑动结束时的过渡。

## v2.5.0 (2026-12-27)

- 字体大小新增「跟随系统」。原来使用标准字号的用户默认跟随系统，其他用户保留自定义百分比。手动调节时可预览，松手后全局生效。
- 关闭壁纸取色后，浅色和深色主题使用中性背景和卡片，按钮和选中状态保留绿色。
- 学期课程总览中，每门课可通过「设置」修改名称、教师、上课时段、周次和考试，也可按日期加课。在这里移除最后一个时段会保留课程和考试。
- Excel 中有课程名但没有上课时间的课程会登记为「未排课」，可在学期课程总览查看。增加总览列表底部留白。
- 简化 Excel 导入预览，集中显示目标学期和导入结果，折叠明细。默认跳过冲突，主按钮随所选时段和变更更新。保存失败后可返回预览。
- 学期管理新增课程总览，列出本学期已排课和未排课的课程。实践课程可单独登记，也可从总览为已有课程按指定日期加一堂课。
- 在日历的当日安排中点「调课 / 补课」，选课后可改期、加一堂或停课，也可撤销已有调整。周课表中保留课程详情和调整状态。
- 添加课程时可点「添加其他时段」，确认后保存当前时段，再用已填写的课程名、教师、教室、星期、周次和节次继续排课。

- 修复同一门课连续两堂使用不同教室时，周课表错误合并时段的问题。

从 v2.18.2 升级时，请从 GitHub Release 下载 APK 覆盖安装。

## v2.4.3 (2026-12-03)

- 周课表顶部的周数和日期范围固定在原位，翻周停稳后更新，只有周数数字短暂滚动切换。「本周」按钮位于右箭头左侧，右箭头位置固定。
- 减少周课表加载相邻周的重复计算，保留网格翻页的缩放和淡出。列表视图高亮今天的日期标题。
- 日历用小圆点标记有考试或单次课程调整的日期。仅有普通课程的日期省略标记，今天的圆点更淡。
- 加粗日历日期和底部周次提示。点选日期后用不同颜色显示对应周次，学期外的选中日期显示「假期」。
- 日历的考试展开入口改称「查看已开考记录」。
- 设置页右上角新增「？」使用指南，集中说明日历圆点、Excel 导入导出和 JSON 备份恢复。

从 v2.18.2 升级时，请下载 GitHub Release 的 APK 并覆盖安装。该版本的应用内更新按版本号比较，无法提示升级到 v2.4.3。

## v2.4.2 (2026-11-25)

- 点击日期即可在日历下方查看当日课程、考试和调课安排。点「查看周课表」可打开对应的一周。
- 在「设置 → 导入、导出与备份」可导入 Excel、下载模板、导出当前学期的周期课表和管理 JSON 备份。
- Excel 导入能自动识别工作表和表头。存在多张候选表时，可按名称选择。
- 重导课表时可预览教师与教室的变化，默认保留本机数据，勾选后才应用变化。
- JSON 备份文件名带日期。恢复前可查看备份日期和记录数量，覆盖前自动保存本机快照，支持撤销上一次恢复。

从 v2.18.2 升级请下载本次 GitHub Release 的 APK 并覆盖安装。旧版应用内更新按版本号比较，无法提示升级到 v2.4.2。

## v2.4.1 (2026-11-20)

本次更新加入单次调课和本地备份，改进 Excel 导入预览、今日课程与考试时间线。周课表可在「设置 → 外观 → 周课表视图」切换网格和列表，应用会记住选择。

从 v2.18.2 升级时，请从本次 GitHub Release 下载 APK 并覆盖安装。旧版应用内更新按版本号比较，不会提示升级到 v2.4.1。

- 更新检查拒绝无法完整解析的版本标签。

- 在后台读取和解析 XLSX 课表，准备导入预览时显示处理状态。
- XLSX 导入在单个数据库事务中保存，结果按实际新增时段统计。
- 导入预览可展开查看未识别或跳过的内容及其 Excel 行号。
- 保存前显示目标学期、可新增时段和重复数量，列出超出学期范围的排课。
- 导入预览按实际单双周交集检查冲突，并检查文件内不同排课的时间重叠。
- 跳过冲突时只略过冲突时段，可按 Excel 原始行号查看完整冲突明细。
- 支持没有共享字符串表的 XLSX 文件，并限制导入时的解压大小和单元格数量。
- 空课表可直接导入 Excel 或手动排课，保存时显示进度状态并写入预览确认的学期。
- 新增单次调课记录的数据表与旧版迁移，原有按周排课继续保留。
- 今日页按实际日期读取调课记录，显示调整后的节次与教室。
- 周课表显示调课后的实际位置与教室，五天制在当周有周末调课时显示周末列。
- 周课表课程详情可调整本次排课，保存前检查目标日期的节次冲突。
- 调课日期通过日历选择，节次输入使用数字键盘。
- 手动排课的冲突检查纳入单次停课、改期和补课。
- 编辑周期排课时会保留仍在新周次范围内的单次调整。
- 修改周期排课的教室只更新当前排课，其他课程保留各自的教室。
- 今日页课程详情也可调整本次，周课表可从本周停课记录撤销之前的调整。
- 日历用圆点标记课程调整涉及的日期，点击日期仍可直达周课表。
- 日历下方显示当天或上次点选日期的课程、考试和调课摘要。
- 设置页可导出本地备份，恢复前预览学期和记录数量并确认替换。
- 可在设置的外观区切换周课表网格或按日分组的列表，保留当前周并记住视图选择。
- 跨多周定位直接跳转，周课表仅用本周相关的调课记录计算实际安排。
- 学期管理可新建学期并沿用节次时间，切换历史学期可查看原课表和保留的考试记录。
- 底栏上移 4 dp，点击直接定位目标页面，连续点击时优先响应最后一次选择。
- 恢复考试提醒后补排尚未开始且未发送的提醒，日历页提示系统通知关闭状态。
- 点击考试提醒通知可直达对应考试详情。
- 日历优先显示即将考试，可展开历史考试记录。
- 今日页突出当前或下一节课，区分空课表和课程已结束，并可展开查看已结束课程。
- 今日页展示当天考试，可直接进入考试详情。当天已开始的考试保留到次日。
- 今日页将待上课程和当天考试按时间合并显示。
- 同时有多门课正在上课时，今日页保留所有课程卡片。

## v2.18.2 (2026-11-03)

> 本版同时包含此前未发布的 v2.18、v2.18.1 全部改动，详见对应章节。

### 显示与外观
- 周课表的「现在」标记改版：去掉横贯整表的红色实线，改为左侧节次列点亮当前所在节次——节号与起止时间转为主色加粗，格子铺淡色底、描边变主色，左缘加一根短竖条；课程区当前行再铺一层极淡主色底纹，横向也能定位「现在」而不遮挡课程块
- 「现在」只在当前周、且处于某节课的时间区间内显示，课间与放学后不显示，仍每 30 秒刷新

## v2.18.1 (2026-11-03)

### Bug 修复
- 修复 v2.18 将「使用壁纸取色」默认关闭，导致 Android 12+ 设备上界面主色（顶栏、按钮、底栏、悬浮按钮）从壁纸色变成应用绿色的问题：默认恢复为跟随壁纸，与 v2.17 表现一致；仍可在 设置 → 外观 关闭开关，改用应用自带的绿色主题

## v2.18 (2026-11-02)

### Bug 修复
- 冲突检测改为按实际选中的周次和节次实时计算，添加/编辑课程时均会提示冲突，不再使用打开弹窗时的旧范围
- 冲突结果按课程与节次去重，避免多周段排课重复列出同一冲突
- 课程详情页的“编辑”会定位到实际点选的排课时段，不再固定编辑第一段
- 修复导入课表时冲突列表排序引用错误字段的问题

### 显示与外观
- 课程详情页的周次与时间安排按周次、星期、节次排序显示
- 添加/编辑课程弹窗标题同步显示当前节次范围（如“第5-6节”）
- 课程块配色重做：改为按课程名哈希取色，同一门课在今日页与周课表颜色一致；不再因为增删课程导致整张课表重新染色
- 课程块文字由白色改为深色同色系，浅色底上的对比度从 1.7~2.6:1 提升到 6:1 以上
- 新增深色配色（Android 8 起全部可用）与「外观」设置卡片：跟随系统 / 浅色 / 深色；「使用壁纸取色」改为可选开关且默认关闭，保留 App 自己的绿色主色
- 冷启动窗口背景跟随深浅色，深色模式下不再白闪
- 周课表新增「当前时间」红线（每 30 秒更新，仅当前周显示）
- 查看非当前周时，不再把今天的星期几和日期错误高亮

### 交互改进
- 周课表右下角新增「+」按钮；今日页空态新增「去添加课程」按钮，点击后跳到周课表并直接弹出添加弹窗
- 添加课程弹窗新增「星期」选择器，从「+」按钮进入时也能直接指定星期
- 今日 / 周课表 / 日历三个页面的设置齿轮统一打开全局设置；学期管理与 xlsx 导入统一收进设置页，导入入口不再只能从周课表进入
- 日历页标题由「课程表」改为「日历」，并新增「回到今天」按钮
- 今日页的日期文案改由定时刷新驱动，应用跨零点常驻时会自动更新到当天
- 考试倒计时每 30 秒刷新，不再停留在打开详情时的数字

## v2.17 (2026-10-23)

### 交互改进
- 添加课程改为 1~20 周小方块选择：点按切换、拖动批量选中/取消；保存时自动合并为连续周或单双周，不连续周会拆分为多个排课时段
- 周选择网格改为 5 列大方块并支持任意方向拖动，新增全周/单周/双周快捷选择与取消
- 编辑课程同步使用周方块选择器，多周段课程按同一时间段整体更新/删除
- 新增课程默认占用两节连堂：点第 5 节时默认填入 5-6 节；若为最后一节则只占本节
- 课程详情页周次改为汇总显示所有周段，避免多段排课只显示第一段

### Bug 修复
- 一并包含 v2.16 的日历点击日期跳转对应周、应用内更新下载/安装兜底修复

## v2.16 (2026-10-02)

### Bug 修复
- 修复日历点击日期不跳转到对应周：外层 Pager 只保留当前页后周课表页会在每次进入时重建，其初始页回调会覆盖日历刚设定的目标周；现跳过首次初始页写回，日历跳转与手势翻页均正常
- 修复应用内更新下载后安装闪退/失败：补齐 `REQUEST_INSTALL_PACKAGES` 权限（Android 8+ 应用内安装 APK 必需，缺失时系统"安装未知应用"页无法为本应用授权）；并为授权页跳转与 FileProvider 取 URI 增加兜底，避免部分 ROM 解析不到设置页时崩溃

## v2.15 (2026-09-16)

### 性能与内存
- 底部三页 Pager 与周课表周 Pager 的 `beyondViewportPageCount` 由 1 改为 0：只组合当前可见页，降低启动与切 Tab 时的组合/渲染开销
- 周课表各周页共享同一竖向滚动状态，仅当前页响应竖向手势，避免同一 ScrollState 挂多个滚动容器
- `WeekPageData` 精简为仅保留 UI 消费的 `roomMap`/`weekRange`，各周时段过滤改由页面按周局部计算，减少重组时的数据拷贝
- 日历页当前浏览月份改用 `rememberSaveable`：Pager 只保留当前页后，切 Tab 回来仍保留月份

### 周课表显示
- 7 天制收窄节次列（40→32dp）、课程块间距（4→2dp）与文字内边距（2→1dp），课程名显示更多字符（字号保持 10sp 不变）
- 课程块文字行数由固定 3 行改为按方块可用高度自适应（最多 8 行），连堂块与 5 天制同样受益

### 日历高亮
- 当前周高亮由 7 个独立圆点改为一条连续圆角条，仅整段首尾外侧圆角、中间直角拼接成整体
- 今日高亮由圆形改为圆角正方形，并与当前周高亮条等高对齐

### 交互修复
- 设置页按系统返回键返回上一页，不再直接退出应用

### 工程
- 新增 `:baselineprofile` 模块（`com.android.test` + `androidx.baselineprofile` 1.3.4）与启动基线 Profile 采集测试
- `app` 引入 `profileinstaller 1.3.1`：API 24–30 首次启动后台安装基线 Profile，减少冷启动 JIT 开销

## v2.14 (2026-09-07)

### Bug 修复
- 修复今日页显示的上下课时间与学期设置不一致：课程卡片时间改为读取学期配置（数据库 `semesters.periodTimesJson`），删除 `DateUtils` 中重复硬编码的默认时间表，仅在没有学期数据时才回退内置默认值

### 数据一致性
- 节次时间统一以数据库为唯一来源：今日页、周课表、课程详情等展示均通过 `Semester.getPeriodTimes()` 读取，不再存在与数据库脱节的第二份时间数据

### 数据与导入
- 课程导入幂等：学期内同名课程复用、相同排课时段跳过，重复导入同一 xlsx 不再产生重复课程/时段；导入时校验并丢弃越界或颠倒的节次/周次
- 清空教室、删除时段或改教室后自动回收不再被引用的教室；教室插入以唯一索引兜底，避免并发重复
- 数据库 v9：为 `schedules.roomId`、`exams.examDate` 增加查询索引（无数据变更，迁移安全）

### 提醒修复
- 关闭提醒开关后重启 App 不再重新排定任务，Worker 执行前二次校验开关
- Android 13+ 首次进入日历页主动申请通知权限，避免提醒被静默丢弃
- 提醒时间已过的考试在启动重排时跳过，不再每次启动重复通知

### 性能与体验
- 修复今日页课程卡片全部同色（单名称取色的色相恒为 0）
- 切换底部标签不再丢失日历月份状态（Pager 保留相邻页）
- 课程详情一次读取教室映射，消除逐时段查询的 N+1；考试列表课程名改为 map 查找

### 工程
- 新增 push/PR CI：编译 + 单元测试；补充 DateUtils/VersionChecker 单元测试
- 文档修正：移除未实现的"保存学期预设"描述与不存在的 CourseReminderWorker 条目

## v2.13 (2026-09-07)

### 应用内更新
- "检查更新"发现新版后可直接在应用内下载并安装，无需再跳转 GitHub 手动下载；首次安装按系统引导开启"允许安装未知应用"即可

### 周课表滑动优化
- 换用官方 HorizontalPager：每周一页，左右拖动时相邻两周并排显示、滑动全程可见，消除单页滑动方案翻页间隙的整屏黑屏闪烁；手势惯性甩动/动画打断/边界处理由系统接管

### Bug 修复
- 修复删除某一时段的课程会连带删除该课程其他时段的问题：编辑弹窗的删除只移除当前时段，课程无剩余时段时才一并移除课程记录

## v2.12 (2026-09-06)

### 工程与发布
- 新增 GitHub Actions 自动发版流程：推送 `v*` tag 后自动校验版本号、构建 release APK 并发布 GitHub Release，无需手动上传安装包

## v2.11 (2026-09-05)

### 周课表滑动流畅性重构
- 左右滑动改全程跟手：拖动位移由普通状态同步驱动 `graphicsLayer.translationX`（GPU 合成层变换），不再每帧启动协程 + 弹簧 snapTo，拖动过程零协程分配、零重组
- 换页动画重做：松手翻页 = 旧页沿手势方向滑出屏外 → 屏外切换数据 → 新页从手势来源侧滑入（单一 X 位移动画，方向与手势一致）；删除原先"弹回 + 淡出 + 换数据 + 淡入"两套动画叠加，消除松手后的停顿与内容突现
- 换页动画进行中再次下压可打断并直接跟手；按钮连点/手势连续滑动自动衔接连续翻页（修复此前连点"下周/上周"偶发吞点击）
- 翻页触发改用滑动窗口速度估算（替代单事件速度），阈值重调：慢速平移浏览不再误翻页；首/末周边界阻尼与弹簧回弹保留

### 日历页滑动优化
- 月历左右拖动实时跟手（graphicsLayer 平移），松手过阈值甩出当前月并让新月滑入，未过阈值弹簧回弹；月份内容切换仅保留淡入淡出，不再叠加两套位移

### 渲染与全局性能
- 周课表课程块/占用格缓存 key 由 hashCode 改为对象引用：消除哈希碰撞风险与每次重组 O(n) 重算
- 设置页字体大小滑条：拖动仅本页局部 Density 预览，松手才一次性提交全局，避免每帧写全局 Density 触发全 App 重排

---

## v2.10 (2026-09-01)

### 教室改为时段级（同课程不同时段可不同教室）
- 数据模型：教室从课程级（courses.roomId）迁移到时段级（schedules.roomId），同一课程在不同时间段可有不同上课地点
- 数据库 v7→v8 迁移：schedules 新增 roomId 列，并自动把原课程教室回填到该课程全部时段（老数据不丢）
- 周课表课程方块：每个方块显示自己时段对应的教室（此前整门课程共用一个教室）
- 课程详情页：教室按时段对应展示（时间安排行显示"周X a-b节 @教室"），编辑回显取对应时段教室
- 今日课程卡片：显示当天该时段教室
- xlsx 导入：每个时段独立解析并写入各自教室（此前仅首个时段教室落库，其余丢弃）

### 界面修复
- 周课表当日高亮适配 8dp 圆角（表头行与日期行不再为方形高亮）
- 周课表表头行（周一~周日）与节次列去掉灰底，仅保留边框文字

---

## v2.9 (2026-09-01)

### 提醒/今日/日历逻辑重构
- 课程不再系统通知提醒，仅考试保留系统通知（移除 CourseReminderWorker 与课程通知渠道）
- 今日页以"当天"为准判断课程：未开学（学期开始前）与学期已结束不显示任何课程
- 今日页空状态区分三种文案：还没开学 / 学期已结束 / 今天没有课程

### 课表导入改进
- 导入表头匹配改为按别名优先级（如"教师姓名"优先于"任课教师"），避免多别名列同时存在时选到含工号/职称的脏数据列

### 界面调整
- 周课表课程方块圆角加大（2dp → 8dp）
- 字体大小调节改为全局生效：覆盖今日/周课表/日历/设置页及弹窗（原仅设置页内预览）

---

## v2.8 (2026-08-16)

### 通用设置页面
- 日历页右上角新增设置入口，点击进入独立设置页面（非底部导航 tab）
- 字体大小调节：滑条 80%~140%，全局实时生效（LocalDensity.fontScale 覆盖，持久化到 SettingsPrefs）
- 学期管理：设置页一键进入学期设置（开学日期/总周数/节数/时间/预设）
- 清除所有课程信息：删除全部课程/课表/考试/教室（保留学期设置），含二次确认，同时取消全部提醒
- 检查更新：查询 GitHub Releases 最新版本，自动对比当前版本提示是否有新版本
- 版本号显示（BuildConfig.VERSION_NAME）

### 页面调整
- 今日页移除学期设置按钮（showSettings=false），保留周课表设置入口
- 今日页清理 SemesterSetupDialog 相关死代码

### 数据层
- DAO 新增 deleteAll（courses/schedules/exams/rooms），Repository 新增 clearAllCourseData 事务
- WeekViewModel 注入 ApplicationContext，新增 clearAllCourseData

---

## v2.7 (2026-08-14)

### 周课表课程块间距
- WeekGrid: 课程块上下左右各留 2dp 间隙，课程之间不再紧贴；连堂块只在整块首尾留间隙，内部节间保持连续

### 内容区网格线去除
- WeekGrid: 移除内容区（右侧课程区域）Canvas 网格线，仅保留节次列边框与表头；课程块以间隙+颜色区分

---

## v2.6.2 (2026-08-14)

### 课程编辑修复
- CourseDetailSheet "编辑"按钮：之前仅跳转周课表，现在直接弹出编辑课程对话框
- CourseDetailViewModel 补充 semester 数据，编辑对话框正确回显总周数/节数/每周天数
- 编辑保存/删除复用 WeekViewModel 逻辑，与周课表长按编辑行为一致

---

## v2.6.1 (2026-08-14)

### 数据迁移修复（教室丢失回归）
- 修复 v2.6 的 MIGRATION_6_7 缺陷：rooms.name 去重时直接删除重复行，导致引用被删行的课程教室丢失（显示"待分配"）
- 迁移改为先将被删行的课程引用重定向到同名保留行，再删除重复教室，最后建唯一索引
- docs/verify_migration.py 新增悬空引用断言，三条升级路径（v1/v2/v6→v7）验证均无悬空引用
- 已升级用户的手动恢复：编辑课程重新填写教室名即可（insertRoom 会自动复用同名教室）

---

## v2.6 (2026-08-14)

### 崩溃修复 (P0)
- TodayScreen: LazyColumn key 从 `course.id*1000+startPeriod` 改为唯一 `schedule.id`，修复同一课程同节重复 Schedule 导致列表崩溃
- 数据库: 补齐 MIGRATION_1_2（v1 老用户此前升级直接闪退）
- 数据库: MIGRATION_2_3 的 reminderHours 从硬编码 48 改为 `COALESCE(reminderDays,2)*24`，保留 v1/v2 用户的提醒配置

### 提醒系统重构
- CourseReminderWorker: uniqueName 加入 scheduleId，修复同名同节不同天提醒互相覆盖
- 课程提醒: 从"打开今日页后固定 5 分钟"改为按 `上课时间-5分钟` 精确调度，早开 App 不再提前 6 小时收到通知
- 通知开关: 状态持久化到 SharedPreferences（NotificationPrefs）；关闭时取消全部已排提醒，重新开启后自动恢复
- 删除考试: 同步取消对应 WorkManager 任务，已删除考试的提醒不再弹出
- NotificationHelper: 通知 ID 从名称 hashCode 改为 scheduleId/examId，同名课程通知不再互相覆盖

### 今日页与周课表
- TodayViewModel: 新增 30s ticker，todayMillis/dayOfWeek 实时计算，跨午夜自动刷新"今日"课程
- TodayViewModel: 合并 ticker 进 combine，当前课程状态（即将开始/进行中/已结束）实时转换
- WeekSwitcherState: 硬编码 20 周改为传入 totalWeeks，超过 20 周不再回跳；pendingSwipes 计数修正
- WeekGrid: 重叠课程块半宽并排显示，不再完全遮罩
- 编辑课程: 教室名从数据库 roomId 正确回填，不再永远为空

### 交互与详情
- MainActivity: 接线课程点击 → CourseDetailSheet（课程详情：教室/教师/周数/时间安排）
- 新增 CourseDetailViewModel 加载课程详情数据
- SemesterSetupDialog: 删除学期预设增加确认对话框
- SemesterSetupDialog: 年份选择从硬编码 2024..2030 改为动态范围（当前年-2 ~ +8）
- WeekScreen/TodayScreen: 实现 onLoadPreset，加载预设配置应用到当前学期
- BottomNavBar: 横滑切页从单帧增量阈值改为累计拖动距离，滑动切换恢复可用

### 输入校验与边界
- AddCourseDialog/EditCourseDialog: 周数范围(1~totalWeeks)与起周≤止周校验，阻止产生永不可见课程
- DateUtils: getWeekNumber 学期开始前返回 0 的问题修复为至少 1
- AddExamDialog: SnapWheel 居中滚动偏移统一为 px 计算，高密度设备选中项正常居中
- WeekGrid: weekDays 非法值(6)时表头列数对齐修复

### 数据层与清理
- Room: rooms.name 添加 UNIQUE 约束（v7 迁移，先合并重复行再建唯一索引）
- insertRoom/updateRoom: 查重复用已有教室，避免 UNIQUE 冲突崩溃
- 数据库: exportSchema=true + ksp schemaLocation，迁移变更可自动化校验（app/schemas/）
- 清理死代码: BottomPageIndicator、getFlowByCourse、countWeekendSchedules、getAllSync、deleteById、getExpired、getCount、weeklyCourseCount

---

## v2.5 (2026-08-14)

### 迁移崩溃修复
- 数据库: v5→v6，MIGRATION_5_6 修复早期 v5 构建遗留的错误索引名 (idx_*)，重建正确的 Room 索引
- 修复索引名不匹配导致的启动闪退

### 自定义 App 图标
- 基于设计源 PNG 生成 5 套密度图标（ic_launcher + ic_launcher_round）

### 考试提醒修复
- ExamReminderWorker: delayMillis<=0 立即触发；传 exam_millis 运行时重算剩余时间
- Worker 内检查通知权限，无权限静默跳过

---

## v2.4 (2026-07-23)

### 性能优化
- WeekViewModel: SimpleDateFormat → DateTimeFormatter，修复 companion object 线程安全 bug
- WeekViewModel: checkConflict 改为读取 uiState.value，消除 3 次冗余数据库查询
- CalendarViewModel: schedules 从 .first() 阻塞调用改为 combine 第四个 Flow，响应式更新
- CalendarViewModel: weeklyCourseCount 从 hardcoded (1..5) 改为动态 (1..semester.weekDays)
- TodayViewModel: getPeriodTimes() JSON 解析提升到 map 开头，单次解析替代每 schedule 2 次
- WeekGrid: startTimes/endTimes 用 remember(semester) 缓存，消除每次重组的 JSON 解析
- WeekGrid: occupied remember key 从 colBlocks.map{size} 改为 schedulesKey+coursesKey
- WeekGrid: fallback 颜色提取为顶层常量，避免每次创建新 Color 对象
- CourseCard: 颜色计算从 buildCourseColorMap 改为 getCourseColorByName，省去 Map 构建
- MainActivity: navigateTo 从 local fun 改为 remember lambda，减少重组时的函数对象分配
- Room 索引: Course.semesterId、Schedule.courseId、Exam.courseId 添加索引，消除子查询全表扫描
- DAO 优化: ScheduleDao/ExamDao 的 IN 子查询改为 INNER JOIN
- 数据库: 版本 v4→v5，MIGRATION_4_5 创建三个索引

---

## v2.3 (2026-07-08)

### 构建修复
- AndroidManifest: 添加 tools 命名空间，移除默认 WorkManagerInitializer 以适配 on-demand 初始化，修复 release lint 报错

### 底部导航栏滑动切换
- BottomNavBar: 在导航栏外层添加 pointerInput 拖拽手势检测，水平拖动超过 50dp 即切换页面
- BottomNavBar: 恢复各 tab 的 clickable，点击切换正常；拖拽手势仅在水平移动超过 30dp 阈值后才消费事件，不影响点击

### 课程颜色系统重做
- Color: 删除固定调色板 CourseColors，新增 buildCourseColorMap 函数，对课程名排序后在 HSL 色相环均匀分配色相（饱和度 0.45，亮度 0.72），自动跳过黄色系
- 规则保证：同名课程同色，不同名课程不同色，课程数量不限
- WeekGrid: 用 buildCourseColorMap 替代旧的按 courseId 分配颜色

### 考试提醒修复
- ExamReminderWorker: delayMillis <= 0 时不再静默跳过，改为 coerceAtLeast(0) 立即触发
- ExamReminderWorker: input data 改为传递 exam_millis（考试时间戳），worker 运行时重新计算剩余小时数，避免调度时预计算导致通知内容过时
- ExamReminderWorker: worker 运行时检查通知权限，无权限时静默跳过而非崩溃
- CourseCard: 同样用 buildCourseColorMap 按课程名取色
- WeekViewModel: 新建课程时 color 字段设为占位值，实际颜色由渲染时按名称动态计算
- WeekGrid: 移除 colColorIndices 相邻块颜色避让逻辑，HSL 方案天然保证不同名不同色

---

## v2.2 (2026-06-19)

### 周课表日期行
- WeekGrid: 新增日期行，显示当前周每天的实际日期（如 16、17、18...），浅色分割线分隔
- WeekGrid: 节次列表头显示当前周所在月份（如"6月"）
- WeekGrid: 今天日期用 primary 色高亮显示
- WeekScreen: 传递 selectedWeek 给 WeekGrid

### 周课表布局优化
- WeekGrid: 格子高度 44dp → 80dp，显示更多课程信息
- WeekGrid: 节次列宽度固定 40dp，与其他列等宽
- WeekGrid: 日期行字号增大到 12sp
- WeekGrid: 课程名 maxLines 2→3，lineHeight 增大
- WeekGrid: 节次/时间字号增大

### 课程颜色统一
- Color: 新增 getCourseColorByName 函数，基于课程名 hashCode 分配颜色
- WeekGrid/CourseCard: 同名课程使用相同颜色

## v2.1 (2026-07-02)

### 防止误触外层滚动
- SemesterSetupDialog: 移除 ScrollNumberPicker 的 nestedScroll，消除与 ModalBottomSheet 的滚动冲突导致的抽搐
- SemesterSetupDialog: Column 保留 verticalScroll，选择器区域滑动时页面会微微跟随，但滚动流畅无抖动

### 周末课程防误切
- SemesterSetupDialog: 当周六/日有课程时，5天制 FilterChip 禁用并显示红色警告提示
- WeekViewModel/TodayViewModel: 新增 hasWeekendCourses 状态，基于 schedules 的 dayOfWeek>5 判断
- ScheduleDao: 新增 countWeekendSchedules 查询（备用）
- WeekUiState/TodayUiState: 新增 hasWeekendCourses 字段

### 编辑课程数据不刷新修复
- WeekGrid: coursesKey 从 courses.keys.hashCode() 改为 courses.hashCode()，确保课程名/教师等字段变更后网格重新渲染

### 消息提示模式
- NotificationHelper: 添加 PendingIntent，点击考试通知可直接打开 App
- NotificationHelper: 添加运行时权限检查，Android 13+ 自动检测 POST_NOTIFICATIONS 权限
- NotificationHelper: 考试通知添加 BigTextStyle，显示完整提醒内容
- CalendarScreen: 顶部栏添加通知开关图标（铃铛），可一键开启/关闭考试提醒
- CalendarScreen: 考试列表标题旁显示当前提醒状态标签（已开启/已关闭）
- CalendarViewModel: 注入 ApplicationContext，管理通知开关状态
- CalendarViewModel: addExam/updateExam 自动根据开关状态调度/取消 WorkManager 任务
- CalendarViewModel: setNotificationsEnabled 开启时自动重新调度所有未过期考试提醒
- ExamReminderWorker: rescheduleAll 改为 suspend 函数，启动时重新注册所有考试通知
- CourseScheduleApp: 启动时调用 rescheduleAll 恢复所有考试提醒
- CourseScheduleApp: 移除未使用的 daily_summary 通知渠道
- ExamDao: 新增 getAllPending 查询未来考试
- Android 13+: 通知开关点击时自动请求 POST_NOTIFICATIONS 运行时权限

---

## v2.0 (2026-06-19)

### 5/7天每周课表切换
- Semester 实体新增 weekDays 字段（默认5天），支持5天制（周一至周五）或7天制（周一至周日）
- Room 数据库升级 v3→v4，ALTER TABLE 添加 weekDays 列
- WeekGrid 支持动态列数：根据 semester.weekDays 渲染5列或7列
- WeekGrid 网格线、触摸区域、课程色块全部适配动态列数
- SemesterSetupDialog 新增"每周课表天数"切换（FilterChip: 5天/7天）
- DateUtils 新增 DAY_NAMES_7 常量（周一至周日）
- AddCourseDialog/EditCourseDialog 新增 weekDays 参数，星期下拉菜单支持7天
- WeekViewModel/TodayViewModel saveSemester 签名更新，透传 weekDays
- CourseRepository.saveSemesterCurrent 签名更新，支持 weekDays

---

## v1.8 (2026-06-19)

### 安装修复
- build.gradle.kts: 添加显式 debug 签名配置，修复直接安装 APK 时 -15 (INSTALL_FAILED_VERIFICATION_FAILURE) 错误
- release 构建类型也使用 debug 签名配置

### 代码质量修复
- CourseRepository: 提取 saveSemesterCurrent() 方法，消除 WeekViewModel/TodayViewModel 中 saveSemester 的重复逻辑
- AddExamDialog: courses[selectedCourseIndex] 添加 getOrNull 和 coerceIn 防止 IndexOutOfBoundsException
- AddCourseDialog: startWeek/endWeek 提交时 coerceAtLeast(1)，防止输入 "0" 导致 week-0 课程持久化到数据库
- EditCourseDialog: 同上，startWeek/endWeek coerceAtLeast(1) 校验
- WeekViewModel: 移除重复的 viewModelScope import

---

## v1.7 (2026-06-13)

### 周课表性能优化
- WeekGrid: 空格子 Box 替换为 Canvas 绘制网格线，组合数从 ~72 降至 ~12
- WeekGrid: 空格子触摸用单一 pointerInput + 坐标计算替代 ~60 个 combinedClickable
- WeekGrid: 课程区域网格线用 Canvas drawLine 一次性绘制
- WeekGrid: 节次列 Box 加回 border 确保分隔线可见
- WeekGrid: MergedBlock data class 移到 composable 外部，避免每次重组创建新类实例

### 底部导航栏修复
- BottomNavBar: 添加 padding(horizontal=2.dp) 防止选中 tab 放大后遮挡邻居
- BottomNavBar: 分离 Float 和 Color 的 AnimationSpec 类型，修复编译错误

### 页面切换优化
- HorizontalPager: beyondViewportPageCount 1→0，避免同时渲染两个重页面
- 跨页切换（1↔3）: 用 scrollToPage + scale/alpha crossfade 替代 animateScrollToPage，避免中间页闪烁
- 相邻页切换（1↔2, 2↔3）: 保持 animateScrollToPage 正常滑动
- 跨页动画: 当前页 scale 1.0→0.92 + alpha→0 瞬移新页 + scale 1.08→1.0 + alpha→1

### 手势修复
- WeekScreen: 恢复速度检测（lastDragDelta/lastDragTime），速度阈值 400px/s
- WeekScreen: 速度 OR 距离任一满足即触发翻页

### 日历高亮修复
- WeekViewModel: consumeNavigationState 先设置 _highlightDayOfWeek 再设置 _selectedWeek，确保 combine 读到正确值
- WeekViewModel: _highlightDayOfWeek 改为 MutableStateFlow<Int>，作为 combine 源 Flow
- WeekScreen: LaunchedEffect(navTargetWeek, navTargetDay) 响应式消费 NavigationState

### 代码优化
- TodayScreen: remember(state) 改为预计算 nextInfoList，消除每项重组时重复字符串拼接
- DateUtils: 提取 DAY_NAMES/WEEK_TYPES 共享常量，AddCourseDialog/EditCourseDialog 消除重复定义
- SemesterSetupDialog: derivedStateOf 改为普通变量（editingPeriodIndex/periodCount 非 State）
- CalendarScreen: 考试列表 items 内 System.currentTimeMillis() 改用 state.todayMillis
- CalendarViewModel: 嵌套 launch+collect 协程泄漏改为 flatMapLatest+combine，旧 semester 切换时自动取消
- CalendarViewModel: CalendarUiState 添加 @Immutable，Compose 可跳过不变字段重组
- WeekViewModel: buildWeekPage 内 SimpleDateFormat 提取到 companion object 缓存
- CalendarScreen: exam detail dialog 内 dayOfWeekNames 加 remember

---

## v1.6 (2026-06-12)

### 动画优化
- WeekGrid: 添加 @Immutable 注解到所有数据类，减少不必要的重组
- BottomNavBar: tween 替换为 spring(dampingRatio=0.85, stiffness=400) 弹性动画
- CalendarPicker: 月份切换 tween 替换为 spring，增加 partial offset 初始偏移
- CalendarPicker: MonthGrid 整月数据 remember 预计算，避免每帧重建 Calendar
- CalendarPicker: 底部周范围文本 SimpleDateFormat remember 缓存
- CalendarScreen: 考试列表 items 内 SimpleDateFormat/Calendar 提取为 remember
- SemesterSetupDialog: isEditing/sectionHeight 改用 derivedStateOf 减少重组
- HorizontalPager: beyondViewportPageCount 0→1，相邻页面保持组合状态

### 周课表重构
- 提取 WeekSwitcherState 类封装动画+手势逻辑，消除 WeekScreen 内联复杂度
- 提取 WeekNavigationBar 独立组件，消除导航栏内联代码
- 所有切换方式（箭头、滑动、本周按钮、日历跳转）统一走 animateSwitch 路径
- 切换动画改为中心缩放渐变：当前页 alpha→0 + scale→0.85，新页 alpha→1 + scale→1.15→1.0
- 拖拽回弹：未达阈值时 offset.animateTo(0f) 自动弹回，不再卡在一半
- 滑动累积：动画进行中再滑时 pendingSwipes += delta，结束后自动连续切换
- pointerInput key 改为 stable key，避免切周时手势处理器重启

### 节次边界控制
- 节次滑块动态下限：已有课程排到第N节时无法减少到更低
- 拖动低于已排课节次时回弹并显示红色提示
- 起节/正节输入框添加 isError + supportingText 边界校验
- 起节 > 正节时显示"起节不能大于正节"错误文字
- 确定按钮在节次非法时禁用提交

### 日历高亮
- 日历点击日期跳转周课表时，短暂橙色高亮对应列（2秒后自动消失）
- 查看当前周时高亮今天所在列，查看其他周时不高亮
- NavigationState 新增 targetDayOfWeek 传递点击日期的星期
- WeekGrid 新增 highlightDayOfWeek 参数支持指定高亮列

### 逻辑修复
- ExamReminderWorker: 绕过 Hilt 直接创建 Room 实例改为注入 ExamDao
- ExamReminderWorker: enqueue 改为 enqueueUniqueWork 避免重复调度
- TodayScreen: LaunchedEffect 课程提醒去重，同课程同节次只调度一次
- TodayViewModel: 顺序 .first() 调用改为 combine 并行查询
- EditCourseDialog: 空名称添加 nameError 状态 + isError 视觉提示
- SemesterSetupDialog: 增加节数时用 defaultPeriodTimes 填充新增节次
- DateUtils: toMonday/getStartOfWeek 使用 Locale.US 固定 locale

### 版本号更新
- versionCode: 1→5, versionName: 1.0→1.5
- README/CHANGELOG 同步更新

---

## v1.5 (2026-06-11)

### 性能优化
- WeekGrid: 使用 remember(schedules.hashCode()) 避免 List 引用变化导致不必要重算
- WeekGrid: 空单元格渲染优化，减少过度绘制
- WeekViewModel: 拆分 combine 为按需查询，减少不必要的 Flow 订阅
- TodayScreen: 课程提醒使用 enqueueUniqueWork 避免重复调度
- WeekScreen: 屏幕宽度计算移至 LaunchedEffect

### 架构优化
- CourseRepository: 添加 @Transaction 注解保护多步数据库操作
- NavigationState: 移除静态可变状态，改用 SavedStateHandle

### 代码复用
- 提取 CommonTopBar 组件，消除 TodayScreen/WeekScreen 重复代码
- 提取 CourseColors 工具函数，统一颜色映射逻辑

### 功能增强
- 新增课程冲突检测，添加时自动提示时间重叠
- 新增数据导出/备份功能（JSON 格式）
- 新增桌面 Widget 支持（显示今日课程）
- 深色模式主题适配（Material3 Dynamic Color）

### Bug 修复
- 修复 DateUtils.toMonday 在不同 locale 下的行为差异
- 修复 WorkManager 重复提醒问题

---

## v1.4 (2026-06-10)

### 考试提醒功能
- 新增考试实体（Exam），支持考试科目、日期、时间、地点、提前x小时提醒
- 新增考试提醒 Worker（ExamReminderWorker），到达提醒时间自动推送通知
- 长按日历日期直接弹出添加考试/提醒弹窗
- 日历页显示考试卡片，点击查看详情，长按进入编辑
- 详情页支持编辑和删除考试
- 考试时间过去后自动删除提醒

### 考试时间选择器
- 滚轮式时间选择器，精确到15分钟
- 支持选择考试日期、起止时间、提醒提前时间

### 考试数据层
- ExamDao 新增查询方法
- DatabaseModule 添加 fallbackToDestructiveMigration
- 数据库版本升级至 v3

### 今日课程优化
- 课程下课后立即从当日课表中消失（基于实际下课时间判断，不再仅依赖节次编号）
- 当前课程精确判定：仅在上课时间段内显示为"当前"

### UI 动画优化
- 周课表左右切换 spring 动画优化
- 日历月份滑动动画优化
- BottomNavBar spring 缩放

### Bug 修复
- 修复 CalendarPicker 动画参数类型不匹配
- 修复 BottomNavBar 弹簧参数缺失
- 修复 SemesterSetupDialog AnimatedVisibility 上下文问题
- 修复 WeekGrid FontWeight、TextOverflow、TextAlign 缺失导入
- 修复周课表格子空格显示、连堂课断裂问题
- 修复考试时间滚轮偏移选择错误

---

## v1.3 (2026-06-07)

### 周课表滑动切换优化
- 使用 detectHorizontalDragGestures 替代手写 awaitPointerEventScope 循环，彻底解决垂直滚动卡顿问题
- 速度判定：松手时检测拖拽速度，>800px/s 即切换
- 距离判定：拖拽超过屏幕 30% 即切换（速度 OR 距离任一满足）
- 5% 屏幕宽度死区：前 5% 拖拽不产生视觉位移
- 边界橡皮筋：拖到第 1 周/最后一周时偏移衰减 25%
- 弹回弹簧：DampingRatioLowBouncy + StiffnessLow，弹性柔和
- 修复松手后内容卡在屏幕外的问题（切换前重置 visualOffset）

### 动画优化
- Spring 物理动画替代 tween：HorizontalPager、BottomNavBar、CalendarPicker、TodayScreen、SemesterSetupDialog 全部切换
- 周课表切换：fade + scale (0→0.95→1.0) 弹性过渡
- TodayScreen 课程卡片交错入场动画
- 日历月份切换 spring 滑动动画
- 底部导航栏 spring 缩放

### 依赖更新
- 新增 androidx.compose.foundation:foundation 依赖

---

## v1.2 (2026-06-05)

### 学期设置
- 支持自定义节数、上课时间、总周数、开学日期
- 滚动选择器设置开学日期和总周数
- 保存 2-3 个自定义学期预设
- 上课时间可逐节编辑（展开/收起动画）

### 周课表增强
- 连堂课合并显示为一个色块
- 长按已添加课程进入编辑/删除界面
- 课程详情显示"课程名@上课地点"
- 左侧节次栏显示上下课时间（两行）
- 切换到非本周时周数标红 + "本周"快捷按钮

### 课程添加/编辑
- 课程名必填，教师和教室非必填
- 修复编辑课程导致课程消失的 bug
- 修复添加课程对话框参数不匹配的编译错误

### 日历功能
- 日历选择日期自动跳转对应周课表
- 月份切换加入滑动边界控制（1-20周）
- 从周一开始计算当前周

### 修复
- 修复 DateUtils 编译错误
- 修复 WeekViewModel suspend 函数调用问题
- 修复 WeekGrid 未定义的 Unresolved reference
- 修复 CourseReminderWorker 调度问题
- 修复安装失败 (-15) 问题
- 修复 KSP MissingType 和 DAO 注解缺失

---

## v1.0-pre (2026-06-03)

### 初始版本
- 三页架构：今日课程 / 周课表 / 日历（HorizontalPager）
- 底部导航栏（日/周/日历三按钮）
- 每日视图：显示当天课程，按上课时间排序，已过课程自动隐藏
- 周课表视图：1-12节 x 周一~周五 网格
- 日历总览：月份网格，标注当前周数
- Room 数据库持久化课程数据
- Hilt 依赖注入
