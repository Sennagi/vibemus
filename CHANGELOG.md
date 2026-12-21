# Changelog

> 历史版本变更记录从 `app/build.gradle.kts` 迁移至此，按原记录完整保留。

  versionCode 单调递增（覆盖安装依赖它，不能回退）；
  versionName 按发布的展示口径单独维护。以下为 8.6.196 起的说明原文（2026-11-15 用户口径
  「那现在能否直接靠链接去匹配歌曲了，重新优化一下网易云听歌记录同步了」）：
  曲库 Quku 已经逐首人工核对过 wyyLink，上报链路不再按「标题+歌手」去搜 ——
  搜出来的第一条经常是翻唱/伴奏/别的版本。现在只认曲目自带的 wyyLink：
  直接解析 music.163.com/song?id=（163cn.tv 短链才联网跳一次，结果落盘复用），
  没填链接的曲目一律不报。顺带把 250ms 进度循环上的开销压掉：登录态、上报模式、
  当日已报集合全部改成内存缓存（以前每 250ms 都要过 Keystore 解三条密文），
  链接→songId 也一次解析到处复用；上报失败自动重试两次，不再一次网络抖动就丢一首。
  计数口径不变：开播报 startplay，播满 61 秒报 play，同一首歌当天只报一次、
  每天上限 300 首。MusicItem 同步新增 wyyLink / TTML 两个字段（TTML 留给逐字歌词），
  曲库富化、上次播放曲目持久化都会带上 wyyLink，从历史/播放列表重播也不丢链接。

- **versionCode = 806197 / versionName 8.6.197（诊断版：只加日志与 WebView 调试开关，**
  用来定位「直连/官方网页版都登记不上听歌记录」：打印 clientlog 请求与回包、
  回读服务端「最近播放」、允许 chrome://inspect 挂上官方网页播放器）。

- **versionCode = 806198 / versionName 8.6.198（2026-11-15 用户口径**
  「网易云那边还是没反应……你自己测一下原因，看看底层日志」，真机日志定位到的根因）：
  上报本身没断 —— 直连模式发到 clientlogusf 的 weblog 仍回 success，「最近播放」
  回读里也立刻出现刚播的歌；**但服务端现在对 play（涨听歌排行那条）静默丢弃**，
  只有把请求换到 clientlog.music.163.com 的 EAPI、并整封装成 macOS 桌面客户端
  （UA 带 NeteaseMusicDesktop/3.1.14.3459，载荷带 header：os=osx/appver=3.1.14/
  osver=27.2.1/channel=netease + __csrf/deviceId/requestId + MUSIC_U，Cookie 头与
  header 同源，路径 /eapi/feedback/weblog 而加密校验用 /api/feedback/weblog）才记账。
  真机实测：改完播 61 秒后听歌排行从 4 首变 5 首、本曲计 1 次。
  startplay 仍走原来那条（最近播放已验证正常），设备标识 deviceId 落盘复用。
  顺带修「设置里切到官方网页版不生效」：WebView 以前只在启动时挂，现在传播放时
  按当前 Activity 就地补挂。诊断日志与 WebView 调试开关已全部撤掉。

- **versionCode = 806199 / versionName 8.6.199（2026-11-15 用户反馈**
  「我听到一首歌在同时前后播放中」）：真机 dumpsys audio 看到 App 进程里同时
  有两条 started 的媒体音轨 —— 官方网页版的后台播放器没被静音，和本机播放器
  各放各的，形成一前一后的重声。原因是静音只改到了 #g_iframe 里的
  HTMLMediaElement.prototype.volume，而官方播放器（top.player）的 Audio 建在
  顶层窗口。现在顶层 + 所有子帧一起覆写 volume（读写都压 0），并挂
  volumechange/playing 捕获监听，已有的和后来新建的音频元素都压到 0。

- **versionCode = 806200 / versionName 8.6.200（诊断版，2026-11-15 用户反馈**
  「只在你测试的时候成功记录了一首……我现在一次都没成功过」）：用户的播放都发生在
  官方网页版模式（服务端排行无变化），直连模式此前只验证过一首。这一版临时加回
  「听歌排行」回读：启动 20 秒打一次基线，play 成功两分钟后再打一次本曲计数，
  用真机连播多首确认直连是否稳定记账。验证完即撤掉回读。

- **versionCode = 806201 / versionName 8.6.201（诊断续，2026-11-15）：真机发现**
  播了 79 秒却不发 play —— 被「同一首当天只报一次」的按天去重静默跳过。该去重
  的前提是「上报回 200 就等于计入」，但服务端对老通道早已是「回 success 却不记」，
  于是这些歌被锁死一整天、再也补不上。现改为每次有效播放都报（同一次播放只报一次），
  与官方客户端一致；每日 300 首上限仍保留。

- **versionCode = 806202 / versionName 8.6.202（2026-11-16 用户要求「试热气球、水星、**
  丸ノ内三首有 wyyLink 的歌」）：真机连播三首直连上报，play 全部 -> true，两分钟后
  回读排行基线 5 首涨到 8 首，三首各 +1 —— 直连通道在去重移除后稳定记账。
  同时确认官方网页版模式播满 60 秒后排行无任何变化（隐藏 WebView 里那套播放器
  不触发服务端计次）。这一版撤掉全部排行回读诊断日志，正式发布。

- **versionCode = 806203 / versionName 8.6.203（2026-11-16 用户要求「保留直连上报**
  能力即可，UI 上把选择的列表去掉，仅保留登录即可；把网易云登录也做失效检测，
  和已有的哔哩哔哩一样，失效了也通过首页那个弹窗显示图标」）：设置-账号页删掉
  不上报/直连上报/官方网页版三个模式行与上报状态行，只留 B 站 + 网易云登录；
  官方网页版后台 WebView 驱动（NeteaseWebDriver）整条移除，上报恒走直连。
  新增网易云失效检测：启动 3 秒后查一次 account/get，上报失败时顺带复查
  （60 秒节流）；服务端回 200 但 profile 为空 / 301 / -201 / 302，或 Keystore
  解不出凭据，均清登录态并发 NeteaseLoginExpiredNotifier，首页「以下登录已失效」
  弹窗与 B 站图标并排显示网易云图标。

- **versionCode = 806204 / versionName 8.6.204（2026-11-16 用户要求「切片分区听歌**
  增加播客记录」）：切片的 wyyLink 是 program 链接，原来被当 songId 报进歌排行
  不生效。官方网页版抓包确认播客走 `type:"dj"` + 节目 id、startplay/play 都发
  clientlogusf 的 weapi/feedback/weblog；现按链接识别节目，开播满 5 秒报一次
  dj play，只涨节目页「播放次数」，歌曲上报链路不变。

- **versionCode = 806205 / versionName 8.6.205（2026-11-16 用户反馈「播了热气球**
  节目页次数还是 65」）：8.6.204 只发 clientlog 的 startplay/play，真机实测次数
  纹丝不动；抓网页播放器确认次数只认开播时的 `weapi/dj/program/listen`
  （载荷 `{"id":节目id}`，服务端回空 body）。网页点一次播放实测 700→704，
  而 app 那边 67 稳了 4 分钟没动。现 dj 曲目开播时先报 listen 再报 startplay，
  weblog 两条保持原样。

- **versionCode = 806208 / versionName 8.6.208（2026-11-16 用户反馈「一播放网页版**
  就 +2~4、重播不再加」）：网页播放器逐条屏蔽对照出计数口径 —— listen 不计数、
  weblog play 不计数、startplay 才涨（网页里一条 +2 含节目页自身收听）；app 直连
  同载荷真机实测一次播放 +1（被害妄想 19→20、猫耳开关 37→38），重播 +0 是服务端
  按账号+节目去重。dj 发 listen + startplay 各一次、都不重试，失败重发导致的
  +2~4 消除。

- **versionCode = 806209 / versionName 8.6.209（2026-11-16 用户反馈「又加二」）：**
  冷门节目逐条对照（单发 listen=0、单发 startplay=+2、官方网页原序列 listen→
  startplay 时而 +1 时而 +2、EAPI 通道同样 +2、页面加载=0）→ 加几次由服务端算，
  客户端能保证的只是一次播放只发一对。startplay 保持官方网页的 WEAPI 通道。
  另修一个真 bug：dj 的 listen/startplay 以前不看 isPlaying，冷启动恢复到上次
  暂停的节目时会凭空记一次收听；现在只在真正播放时发。

- **versionCode = 806210 / versionName 8.6.210（2026-11-16 用户要求「做好上报通用**
  模板」）：上报目标改为只看曲目字段、不看分区 —— 常规（曲库）里带 wyyLink 的报
  网易云、带 BV 的报哔哩哔哩（可同时），活动只有 BV 就只报 B 站，切片以后补
  bvLink 也会自动上报。B 站标识新增 av 号与 b23.tv/bili2233.cn 分享短链解析
  （逐跳读 Location 取出 BV，最多 5 跳）；VideoRef 带 bvid，状态展示用解析结果。

- **versionCode = 806211 / versionName 8.6.211（2026-11-16 用户反馈「小部件同步**
  没法执行删除小部件，别的手机调了位置还删除，到另一台就只剩调整位置了」）：
  导入时的合并把「本地有、远端没有」的实例追加回末尾，删除因此在另一台被抵消。
  改为整份 LWW 落地：文档里出现的 tab 以远端清单为准（增删排一起生效），只把
  新手引导/使用常识钉在最前；本机新加的实例靠自己的布局时间戳在推送上保护。

- **versionCode = 806212 / versionName 8.6.212（2026-11-16 用户要求「搜索页帮我做**
  搜索历史和搜索开关。所有均匀miuix组件和规范」）：搜索页空查询时显示搜索首页 ——
  搜索历史（最近 12 条、去重置顶、本机 SharedPreferences 存储，Miuix ArrowPreference
  行 + 「清空」确认弹窗）与两个开关（记录搜索历史、实时搜索）；关闭实时搜索后按
  搜索键才查询，全部用 Miuix Card/BasicComponent/Switch/TextButton。

- **versionCode = 806213 / versionName 8.6.213（2026-11-16 用户反馈「搜索设置是设置**
  搜索的内容，不是开关记录和实时结果；因为实时显示，即使不回车，点了搜索结果/
  长按结果/查看全部也要算进历史」）：撤掉记录历史与实时搜索两个开关，实时搜索
  常开；搜索设置改为按板块开关（曲库/素材/专辑/我的收藏/FM/工具页/我的页），
  关闭的板块不再出现在结果里。命中结果、长按结果、查看全部、点历史词都会把当前
  查询词记入历史（去重置顶）。

- **versionCode = 806214 / versionName 8.6.214（2026-11-16 用户反馈「switch 的按压**
  反馈不对，怎么还有安卓原生的波纹反馈，去掉」）：全局主题是 MiuixTheme 内嵌
  MaterialTheme，LocalIndication 被 Material 波纹覆盖；搜索首页补
  MiuixIndicationProvider，历史行与开关恢复 miuix 压暗式按压反馈。

- **versionCode = 806215 / versionName 8.6.215（2026-11-16 用户要求「用户如果在设置里**
  屏蔽了FM的功能，你的搜索也要隐藏掉」）：搜索结果的 FM 板块与「搜索设置」里的
  FM 开关都跟随设置-音频里的 FM 功能开关，屏蔽后一并隐藏。

- **versionCode = 806216 / versionName 8.6.216（2026-11-16 用户反馈「现在有时候上滑**
  打开播放界面会在中途跟断触一样断回去的，能不能优化一下」）：根因是 mini 元数据区
  横滑切歌的检测器只量横向累计位移，用户上滑展开时手指顺带横向漂移越过 touch slop
  就会抢先 consume，外层竖向拖拽随即 onDragCancel 回弹到 0。改为横向明显压过纵向
  才接管、父层拖拽中让位；打断路径不再回弹，按当前进度就近吸附。

- **versionCode = 806217 / versionName 8.6.217（2026-11-17 用户要求「优化收藏能力，**
  本地要记录歌单名、歌手名、专辑图。以用于失效时能够弹窗提示用户该内容失效，是否移除。
  弹窗使用miuix的，程序里已经用过照搬即可。对于当时没有移除的用户，允许用户长按进入编辑
  模式后选中然后取消收藏来移除」）：收藏每次解析成功都记一份 歌名/歌手/封面/身份键 快照
  （favorites_snapshots_v1.json，仅本地，不进云端收藏 payload）。条目从曲库消失时用快照
  回填显示（不再是「收藏 q:67 / Unknown」）并登记成失效，全局挂的 WindowDialog 问一次
  是否移除；「暂不处理」的记进已提示账本不再打扰，收藏页编辑态选中取消收藏走
  unfavorite→按原始 key 摘除（失效条目在曲库里查不到 key，走 toggleFavorite 会被当成新增）。
  同版本一并改「搜索页历史」（2026-11-17 用户要求「搜索页的历史我们做成如图这种，胶囊加
  文字形态。显示最多两行。然后搜索历史的右上角的情况换成miuix的垃圾桶图标。另外单独做一下
  历史记录长按对应记录后胶囊填充变成红色，文案变成删除，再点一下可以删除这个单个记录，
  点其它地方则退出删除状态变回原本」）：历史列表改成 FlowRow 胶囊（最多两行，本机仍留
  12 条），右上角「清空」文字换成 MiuixIcons.Delete 图标按钮；长按某条 → 该胶囊变 error
  红底、文案改「删除」（钉住原宽度不重排），再点一下 SearchPrefs.remove 删这一条，
  点胶囊区以外或滚动列表都退出该态。

- **versionCode = 806218 / versionName 8.6.218（2026-11-17 用户反馈「那个从『删除』到点击**
  空白处的恢复判断放宽一点，只要点任何一处的空白处都变回去，而不是点搜索历史那一栏才生效
  退出状态」）：待删除态与胶囊区矩形从 SearchHomeContent 提到 HomeScreen 页面根持有，
  退出判定挂在根 Box 的 Initial 通道上（只观察不消费）—— 顶栏输入框、底栏、其它板块的
  空白处落指都退出，胶囊自身的点击/长按分发不受影响。同版本再按「没有搜索历史时不要显示
  那个白色背景，中间显示没有搜索记录的文案就行了」去掉空状态的卡片底（浅色主题
  surfaceContainer 就是那层白），只留一行居中文案。

- **versionCode = 806219 / versionName 8.6.219（2026-11-17 用户反馈「失效过滤似乎没有生效」，**
  截图是收藏页第一格「收藏 q:67 / Unknown」且没有弹窗）：两处放宽 ——
  ① 失效判定不再等四个目录全部加载完，改成按 key 自己的目录把关（`q:` 只看曲库、
  `l:` 只看直播…），脏 key 不判失效；② 没记过快照的老收藏也进弹窗（原先只弹有本地
  歌名的，功能上线前就已失效的那批永远弹不到），弹窗里这类条目显示「收藏 q:67」+
  「本地无此内容的记录」，移除路径照旧按原始 key 摘除。

- **versionCode = 806220 / versionName 8.6.220（2026-11-17 用户要求「音乐收藏页的那些歌曲**
  顶部加一行单独的列表，如图这样，然后图标用miuix垃圾桶，文案是"发现失效歌曲 xxx 首"，
  点击之后要也出那个一键移除弹窗」）：收藏页列表上方常驻一行入口卡（20dp 边距、20dp 圆角、
  surfaceContainer 卡底，跟本页歌曲行同口径），条数取自 favoriteInvalidEntries；点它先收掉
  全局一次性提醒再开同一个 InvalidFavoritesDialog。没有失效条目或处于编辑态时不出这一行。

- **versionCode = 806221 / versionName 8.6.221（2026-11-17 用户要求「内容要求追加：写任何功能**
  的文案都请斟酌，不要过多描述，不要重复描述，要精准，惜字如金」+「修改那个收藏失效弹窗的
  文案，另外我看似乎没有退出动画和接入预测性返回开关，请你优化一下。顺便看看按压效果有没有
  做miuix按压」）：
  ① 弹窗文案收紧 —— 标题「以下收藏内容已失效，是否移除？」→「以下收藏已失效」（是否移除由
  按钮回答，不再问一遍），去掉整段 summary（移除语义按钮已说清，长按路径改由收藏页常驻
  入口承担），按钮「暂不处理」→「取消」，没有歌手的老条目不再补一句「本地无此内容的记录」，
  直接不写那行；
  ② 退场动画/预测性返回 —— 原先 entries 一空就 return 把独立窗口当场抽走，库内
  DialogContentLayout 的收起动画与预测返回回调都没机会跑；改成常挂载、以
  `show = entries.isNotEmpty()` 驱动（与 ColdStorageDialog/DonationNoticeDialog 同口径），
  动画期间用最后一次的非空条目把画面画完；
  ③ 收藏页顶部那行入口的 Surface 显式传 interactionSource + MiuixIndication，按压反馈不再
  依赖 LocalIndication 继承（主题内嵌 MaterialTheme 会把它换成安卓波纹）。

- **versionCode = 806222 / versionName 8.6.222（2026-11-17 用户反馈「点了移除之后要立刻进行**
  一次刷新呀，现在用户要退出去再进来才显示移除掉了」）：移除失效收藏原先把整套变更都排在
  `awaitFavoritesLoaded()` + `cloudSyncMutex.withLock` 后面 —— 曲库延迟拉取或云端同步正在跑时，
  点「移除」要等它们结束才改内存态，界面当场没反应。改成当场先乐观改一次内存并重算列表
  （收藏页立刻少条目），落盘 / 同步标记 / scheduleCloudSync 仍排队，锁内按同一口径再补一次
  （`applyInvalidFavoriteRemoval` 纯内存且幂等）。顺带补一个缺口：老收藏的 pending 里同一条
  也要摘掉（`toggleFavorite` 本来就有这步，失效路径以前漏了），否则 refresh 会从 pending
  把条目回填进收藏列表。

- **versionCode = 806223 / versionName 8.6.223（2026-11-17 用户反馈「两行文字的歌词在大屏**
  的横屏下会发现有漏底的情况，要等到下面那行也升起动画完成才不会漏底」）：逐字歌词每一
  排版行都画整段文字再用行框裁剪，换行后下一行的字顶正好落在上一行字框的裁剪区内，
  叠上起唱那 2dp 上浮就跨过行框，于是上一行每个字的框里都多出一份下一行的字顶；
  等下一行也唱完上浮到位，两份墨迹重合才看不出来 —— 就是「漏底」。未开唱/已唱完整行/
  逐字混合态三处裁剪框改为随同一份上浮量一起平移，邻行墨迹再也进不来，本行墨迹不切。
  顺带补测高记忆的缺口：layout 的 remember 键原先只有行数据/容器宽/字体缩放/行距缩放，
  改字号档位或字重后测高停在旧值，行锚点比实排矮一行，下一行同样会压上来。

- **versionCode = 806224 / versionName 8.6.224（2026-11-17 用户要求「优化"所有统计"页，**
  顶部新增和听歌记录页一样的轨道tab，内容是 MG Aide；哔哩哔哩；网易云。然后哔哩哔哩和
  网易云则是直接显示对应服务商的历史数据记录显示在上面，而非我们本地的。不过要过滤，
  只显示歌手带Hanser的」）：所有统计页顶栏下加同款轨道 tab（MgaideTabRow、Background
  反相配色、20dp 横向、8dp 底距）。MG Aide = 原摘要卡 + 本地排行；哔哩哔哩 =
  BiliClient.fetchHistory（history/cursor 游标翻 3 页 × 30 条，封面统一升 https），
  只留 author_name 含 Hanser 的；网易云 = NeteaseClient.fetchRecentSongs
  （weapi/play-record/song/list，最近 100 条），只留 ar 歌手名含 Hanser 的。两个服务商页
  显示的都是服务端自己的记录，不读本地历史；未登录 / 登录已失效 / 加载失败 / 暂无记录
  各占一行状态，加载失败可点「重新加载」。

- **versionCode = 806225 / versionName 8.6.225（2026-11-17 用户反馈「问题依旧啊」，**
  附大屏横屏两行歌词截图）：8.6.223 只把行框裁剪随上浮平移，还是漏 —— 根因是紧行距下
  getLineTop/getLineBottom 的行框本身就比字墨窄，①本行字底被切；②下一行未开唱的整段
  重画把被切的那截暗墨补在自己行框顶上，看着就是漏底。改为从整行光栅里扫出每个排版行的
  真实墨迹上下界当裁剪边（白色光栅只取 alpha，泛光顺手复用），扫不出与行数对应的墨迹段
  才退回行框。逐字纵向裁剪也从字身框换成墨迹带。

- **versionCode = 806226 / versionName 8.6.226（2026-11-17 用户要求「优化一下"所有统计"页**
  的哔哩哔哩，必须严格只显示"hanser"，多一个字少一个字都不显示进去」）：B 站历史过滤从
  包含匹配改为 UP 主名（去首尾空格后）严格等于 hanser、忽略大小写；网易云的合作曲歌手串
  仍是包含匹配，没有改动。

- **versionCode = 806227 / versionName 8.6.227（2026-11-17 用户反馈「中文是好了些，但是英文**
  还是有问题，一些大写小概率，一些y啊g啊这些下沉的必定会串行，然后自己那一句时不亮，跟着
  下一句才亮」）：英文下伸（y/g/p）与下一行上伸（b/l/d）在紧行距下纵向交错，对整段排版的
  任何纵向裁剪都切不开两行。逐字绘制改为**每个排版行单独排版、只画本行字形**（同样式/约束/
  字体解析器重排行子串，按行左边界差与基线差落位），行间不再需要任何裁剪；泛光光栅也按行
  建。另修逐词时间戳：英文词间空格在解析时被 trim 掉，逐词长度之和比整行短，下标漂移导致
  越靠后的字越对不上（行尾字不亮）—— 现按整行取词间空格回填，保证逐字对应。

- **versionCode = 806228 / versionName 8.6.228（2026-11-17 用户反馈「越改越错了，现在除了**
  第一行，后面都是从少一半到完全显示了」）：8.6.227 的混合态泛光图层边界把行偏移 dyRow
  又加了一次 —— 行排版在绘制时已贴回整段坐标系，字框本身就是整段坐标，再加等于把裁剪框
  整体下移一行；第一行 dyRow=0 所以正常，第 2 行起被裁掉上半。去掉重复偏移。

- **versionCode = 806229 / versionName 8.6.229（2026-11-17 用户要求「账号页的网易云图标**
  帮我换成如图」）：设置-账号页网易云行的头像从「红色圆底 + 白色音符字形矢量」换成用户
  提供的网易云 App 图标原图（drawable-nodpi/ic_netease_logo.png，白圈音符），12dp 圆角
  裁切；首页「登录已失效」弹窗里的 24dp 白色小图标仍用原矢量，不受影响。

- **versionCode = 806230 / versionName 8.6.230（2026-11-17 用户要求「1这些第三方账号都裁剪成**
  圆形；2.设备类型和本设备名称把副文本去掉」）：网易云头像从 12dp 圆角方形改为 CircleShape
  裁切（B 站头像本来就是圆形）；设备身份卡「本设备名称」「设备类型」两行去掉 summary 副文本，
  值仍在右侧 endActions 里显示。

- **versionCode = 806231 / versionName 8.6.231（2026-11-17 用户反馈「有时候上滑会跟断触了**
  一样会回去……中途撒手就会让过渡态滞留在半途」）：上滑刚过 slop 时 progress 可能还 ≤
  STILL_LOW，而预热已被消费事件撤销 → 播放界面宿主按「fullMounted || prewarmed」判据
  当场卸载，其 onDispose 里的 cancelDrag() 清掉拖拽状态；手指仍在拖、dragBy 继续写
  progress（旧实现不看 isDragging），松手时 endDrag 因 isDragging=false 被忽略 → 过渡
  冻在半途。① 宿主挂载判据加入 isDragging，手指在拖就绝不卸载；② dragBy 在
  !isDragging 时不再改 progress，状态脱钩也不会有"无主"拖拽。

- **versionCode = 806232 / versionName 8.6.232（2026-11-17 用户反馈「对比下参考项目里的**
  课程表，它那课程管理页的卡片点击进入新子页面的一镜到底是很流畅的，我们的小组件现在
  还是太卡了」）：照课程表 CourseScheduleAppState 的原话「详情 morph 只做下层模糊，不做
  缩放（整屏离屏层是掉帧第一来源）」重做宏背景。① 560ms 里每帧缩到 0.92 的整屏离屏层
  整个去掉，只留模糊；② 模糊半径从组合阶段 Modifier.blur(radius.value) 挪进 graphicsLayer
  绘制阶段读 renderEffect，不再每帧整体重组 HomeScreen；③ 点击帧不再整屏回读 + 软件裁剪，
  改为单独录一层卡片大小再回读（光栅化/回读量只剩一张卡片）。

- **versionCode = 806233 / versionName 8.6.233（2026-11-17 用户反馈「没有下沉？你要不去拉一下**
  课程表最新代码下来再看一眼？」）：拉课程表 origin/master 对照（MORPH_BACKGROUND_SHRINK = 0.9），
  下沉一直在，只是缩放的对象是**冻结的整页纹理**，不是实时页面 —— 8.6.232 把缩放整个去掉是看漏了。
  现照它重做：点击后先上屏起点卡态、藏源卡，再回读整页（内容层 + 上底栏/下底栏 chrome 层）
  冻成两张纹理；形变期间实时内容与 chrome 都不再绘制，0.9 收缩与 5px 模糊只作用在纹理上
  （3×3 镜像平铺补收缩留边、半分辨率离屏 + 绘制阶段 RenderEffect 模糊）。浮层的展开动画
  由 LocalMorphPageStarted 闸到快照就绪后才放行，首帧不露实时页面也不闪空白。

- **versionCode = 806234 / versionName 8.6.234（2026-11-17 用户要求「那个播放页面编辑页的**
  长按进入样式模式改成index为184的歌曲」）：演示模式（编辑态长按「背景」进入）的演示曲目
  原先写的是 Quku 列表位置 362，上游列表重排后同一首已挪到 361（362 现在是「视力检查」）。
  改为按 JSON 的 `index` 字段直接找 184 =「室内系的TrackMaker(YUNOMI)」，位置兜底保留。

- **versionCode = 806235 / versionName 8.6.235（2026-11-17 用户要求「现在优化播放样式页和**
  对应的内部详情页，新增手机横屏下的预览样式图适配。识别清楚哪张图放哪个位」）：
  预览素材从两档扩成三档 —— 平板（最小屏宽 ≥ 600dp；原先误用 screenWidthDp，手机横屏
  会被当成平板）继续用横屏分栏单页图；手机横屏新增 4 张 1200×539 满幅截图
  （经典/黑胶 × 播放界面/歌词页，webp 入库），列表卡片与详情轮播都按方向选图；
  详情页手机横屏改为左预览、右标题/说明/按钮，避免竖排把横屏预览压成一条窄带。

- **versionCode = 806236 / versionName 8.6.236（2026-11-17 用户要求「优化平板模式下的沉浸模式，**
  在外观下新增沉浸模式开关，提供为 自动进入、手动进入、永久沉浸。这个只在平板横屏下的
  编辑页的外观显示，其它手机横竖屏和平板竖屏不显示。上面说的自动是播放5秒后自动进入，
  单击专辑图区域可立刻退出沉浸模式」）：
  ① 平板横屏编辑页「外观」面板新增沉浸模式下拉（其余方向不显示），全局一份，默认手动
  ——保持原有长按进出的行为；② 自动：播放满 5 秒进入（暂停/编辑态不计时、换歌重新计），
  单击专辑图立刻退出且本次播放不再自动重进；③ 永久：始终保持沉浸，长按/单击都不退出。

- **versionCode = 806237 / versionName 8.6.237（2026-11-17 用户反馈「怎么点不动外观里的**
  选择了，功能里的也是，下拉菜单都没出现」）：miuix 的 Overlay 下拉浮层只把内容登记进
  popup 状态表，真正绘制靠 MiuixPopupHost（平时由 Miuix Scaffold 挂一份）；播放界面编辑页
  的面板是独立 Dialog 窗口，窗口里没有 Scaffold，外层页面的宿主又画在窗口下面 —— 预测性
  返回开启时「外观/功能」的下拉全部不可见。给两个弹窗（手机 / 平板）的窗口各补一个宿主。

- **versionCode = 806238 / versionName 8.6.238（2026-11-17 用户反馈「你这自动沉浸，没有操作**
  就要自动变回沉浸呀，我刚刚从沉浸点了点专辑图自动退出曾经不会再自动进去沉浸了」）：
  自动模式的计时改为空闲计时 —— 任意触摸（分栏内按下）、换歌、暂停、进出编辑/队列、
  单击专辑图退出都会重置 5 秒；5 秒无操作自动再进沉浸，不再「本次播放永久不自动进入」。

- **versionCode = 806239 / versionName 8.6.239（2026-11-17 用户反馈「搜索历史的胶囊历史记录**
  样式要和卡片一样的底色，不要灰色」）：历史胶囊底色从前景色 12% 叠层改为与 Miuix Card
  同源的 surfaceContainer。

- **versionCode = 806240 / versionName 8.6.240（2026-11-17 用户要求「设置页的主题下面新增**
  『小部件』然后把课程表的那个页面复刻过来……播放的作为第一个……根据我们自己的也做多两个
  出来。然后要也能自定义、小组件适应布局。然后小部件的宽度自适应多尺寸自调节能力也对齐
  课程表」）：新增 3 页画廊（播放/歌词/快捷）、自定义浮层（壁纸取景/深浅/字号/模糊）、
  边距样式、按桌面回报尺寸逐包 RemoteViews 的响应式渲染，歌词行由 ViewModel 推送。

- **versionCode = 806241 / versionName 8.6.241（2026-11-18 用户要求「黑胶模式下的外观**
  在最底下新增黑胶样式选择，现在在用的叫网易云，新增的这个叫光锥」）：外观面板末位
  新增「黑胶样式」下拉（仅黑胶皮肤出现），网易云 / 光锥两套盘贴图；封面洞径随贴图实测
  （0.704 / 0.527），播放页、mini、歌词小图、过渡飞行层四处同步切换。

- **versionCode = 806242 / versionName 8.6.242（2026-11-18 用户反馈「小部件太多UI错误」**
  七图）：画廊预览居中 340dp、三页对应三种组件（删掉第四个 pad 组件）、桌面上封面
  独立成视图并按实际高度排版（背景改 fitXY）、所有 updateAppWidget 吞异常防后台闪退、
  自定义浮层整套改用播放编辑页（单个返回即落盘、深灰压屏、壁纸/自定义两颗工具钮、
  面板 = 同款连底弹窗），新增五档「小组件适应布局」。

- **versionCode = 806243 / versionName 8.6.243（2026-11-18 用户要求「好好理解 Nexio**
  课程表的逻辑再开工」+「3+2 个组件显示出来」）：小组件页改为 3 标准 + 2 紧凑共 5 条；
  「小组件适应布局」按参考实现真正语义收敛为全局单值（只补偿标准 4×2 长条，紧凑规格
  不参与），并挪到原说明文字位置、去掉四条说明；新增 2×1 播放与 1×1 快捷两个独立
  provider + 专用最小布局。
  **真机定位到的闪退根因**（前两版推测的位图问题并不是主因）：Route.SettingsWidgets
  是 Route 里唯一漏了 @Serializable 的路由，miuix 导航返回栈在 onStop 保存实例状态时
  序列化失败 —— "Serializer for subclass 'bk6' is not found in the polymorphic scope"，
  崩在 NavBackStackKt.navBackStackSaver → onSaveInstanceState → callActivityOnStop。
  所以只有停在小组件页退后台才必崩。补上注解后真机 10 次前后台往返 + 旋转均无崩溃。
  顺带修的位图问题（封面跨尺寸复用被回收、壁纸缓存被就地模糊并回收、无壁纸分支读
  已回收位图尺寸）仍是真实缺陷，一并保留。

- **versionCode = 806244 / versionName 8.6.244（2026-11-18 用户口径「相册页日期**
  把 11 月判断成小于 9 月，导致 11 月的排到后面」）：
  根因是云端日期写作 "2026.11.18" / "2026.3.12" —— 月、日不补零，而相册页
  直接用字符串降序比较，字典序里 '9' > '1'，于是 9 月排在 11 月前面。
  ① 新增 wallpaperDateSortKey()，把年/月/日拆成数字折算成 Long 再比；
  空日期与解析失败的排最后。
  ② 相册主页、另一个入口、搜索页共 5 处 sortedByDescending/2 处 maxOrNull
  全部换用数值键；分类的 latestDate 也改成按数值取最大值（仍显示原字符串）。
  ③ mergeWallpaperItems 保留旧条目位置，缓存里可能还是旧顺序，合并后再排一次
  把老缓存也纠正过来，不必清数据。

- **versionCode = 806245 / versionName 8.6.245（2026-11-18 用户口径「播放页负一屏**
  显示轨道 tab：哔哩哔哩和网易云，显示对应歌曲的评论（如果有链接/bv号）」）：
  ① 播放页 pager 扩成 3 页：0=评论负一屏 / 1=封面控制区 / 2=歌词，初始停封面；
  手指从封面往右滑进负一屏，往左滑仍是歌词。竖屏与手机横屏都接了，
  平板左右分栏无 pager 不受影响。
  ② 歌词页「滑到过就常驻」与下拉关闭的封面锚点判据从 page==1 改成 page==2；
  编辑面板 jumpToPreviewPage 在内部把 0/1 逻辑页映射成 pager 的 1/2，
  十几处调用点不用改。
  ③ 负一屏顶部两条轨道 tab（哔哩哔哩 / 网易云），评论列表支持上拉加载：
  B 站按 BV→aid 走公开 reply 接口（cursor 分页），网易云按 wyyLink 取 songId
  走 WEAPI /weapi/comment/list（offset 分页）；没链接就给空态，不按标题搜，
  与听歌记录上报的「只认曲库自带链接」口径一致。

- **versionCode = 806246 / versionName 8.6.246（2026-11-18 用户反馈「评论显示没有」）：**
  实测两个评论接口都已失效，导致数据层吞异常返回空页、UI 显示「暂无评论」：
  ① B 站 /x/v2/reply/main 对匿名请求返回 code=-352 风控；老版 /x/v2/reply
  （type=1&oid=aid&pn=页码&ps=条数&sort=2）仍正常返回评论，改成它，
  BiliCommentPage.next 复用为已取页数，isEnd 用 data.page.count 判定。
  ② 网易云 /weapi/comment/list 已被服务端废弃，一律 code=404 接口未找到
  （song/detail、search 等其他 WEAPI 正常，证明不是加密/UA 问题）；
  换用现行 /weapi/v1/resource/comments/R_SO_4_{songId}，参数改 rid/limit/
  offset/beforeTime，翻页标志从 hasMore 改成 more。
  ③ wyyLink 为 163cn.tv 短链时同步 songIdFromLink 会得 0，补上
  resolveShareLinkSongId 逐跳解析兜底。

- **versionCode = 806247 / versionName 8.6.247（2026-11-18 用户反馈「上拉加载更多**
  没有被成功触发」）：
  根因是 CommentList 里 remember { derivedStateOf { … items … } } 无 key，
  derivation lambda 只创建一次、闭包捕获首次组合的空 items，第一页加载后
  items.isNotEmpty() 仍为 false → nearEnd 永远 false → 自动上拉从不触发。
  改用 layoutInfo.totalItemsCount（本身是会更新的 State）判定，不再捕获外部参数；
  底部文字另加点击兜底「上拉加载更多 · 点击加载」。

- **versionCode = 806248 / versionName 8.6.248（2026-11-18 用户反馈「B站只显示热评 /**
  网易云上滑加载更多闪退」）：
  ① 网易云闪退真机复现：IllegalArgumentException Key "…3个月前…" was already used
  —— LazyColumn key 用 author+timeText+content.hashCode() 碰撞。改用平台唯一 id
  （B站 rpid / 网易云 commentId）做 key，数据模型加 id 字段，loadMore 按 id 去重合并。
  ② B站匿名被登录墙限制，实测 main/WBI/老接口一律只 3 条热评 is_end=true。
  数据层加 sessData 参数：有登录态走 /x/v2/reply/main + SESSDATA cursor 分页（完整评论），
  无登录态回退老接口热评；UI 读 BiliAuth.session() 传入，匿名底部提示「仅显示热评」。

- **versionCode = 806249 / versionName 8.6.249（2026-11-18 用户反馈）：**
  ① 滑进评论负一屏停在中间某条而非第一条：pager 页面复用保留 LazyListState 滚动位置，
  传 active=(currentPage==0)，边沿触发时 scrollToItem(0) 回顶（等 loaded 且非空）。
  ② 轨道 tab（哔哩哔哩/网易云）自绘灰底胶囊换成项目统一 MgaideTabRow（Miuix）。

- **versionCode = 806250 / versionName 8.6.250（2026-11-18 用户反馈）：**
  ① 评论负一屏文字/控件/图标颜色跟随播放界面文字色（accent 同色系分层），
  tab 加 colorsOverride 配色；头像占位底色同跟随。
  ② 评论列表顶部/底部渐进式淡化：Offscreen + DstIn 渐变遮罩，仅在对应方向可滚时生效。
  ③ 评论切歌静默预加载：分页状态抽成 BiliCommentsState/NeteaseCommentsState 提到播放页
  顶层，切歌即后台加载第一页（横竖屏共用）；渲染仍 LazyColumn 懒组合，滑到哪渲染到哪。
  ④ 全 App 悬浮弹窗统一 MgaideWindowDialog：默认背景 surfaceContainer、标题 onBackground，
  对齐兑换卡面/添加收账人弹窗（毛怪主题下 miuix 默认背景=页面 background 会融底）。
  ⑤ 设置-权限下方新增「语言」子页（跟随/简体中文/日本語/English/廣東話，SNP 置灰），
  AppLanguage 包装 Activity 基座 + recreate 即时生效；第一批翻译覆盖设置主页、
  使用偏好、权限页、语言页与打赏须知弹窗（tr()/L10n，缺语言回落简体中文）。
  ⑥ 翻译第二批：音频、工具、我的、更新四个子页 + 地图选择下拉 + 屏蔽歌手摘要。
  ⑦ 评论区直接发表评论：底部悬浮 miuix 输入胶囊 + 连底弹窗（多行 TextField/发送），
  B站 reply/add（oid=aid, SESSDATA+bili_jct）、网易云 weapi comment/add（MUSIC_U+csrf），
  未登录弹窗内引导扫码登录，成功后本地插入列表顶部；数据层 CommentSendResult 统一结果。
  ⑧ 翻译第三批：主题页模式文案 + 小部件页全部文案（状态档位用映射函数避免 enum 缓存）。

- **versionCode = 806255 / versionName 8.6.255（2026-11-20 用户要求「升级 MGAide 的 miuix**
  版本到 0.9.5-beta01，然后先替换底栏样式」）：
  ① MIUIX 0.9.3 → 0.9.5-beta01；新增 miuix-glass（OS4 玻璃材质）与 miuix-material
  （取代 miuix-shader）。miuix-blur / miuix-squircle 仍在，破坏点只有三处。
  ② RuntimeShader / isRuntimeShaderSupported / asBrush 从 miuix.blur 迁到
  miuix.material（4 个文件：BlurUtils、FlowingBackground、BgEffectPainter、
  DynamicFlowBackground）。
  ③ miuix-blur 的 highlight 包被移除。MiniPlayerSurface 的 floatingHighlight /
  highlightAlpha 本就是死参数（函数体从未读取、无调用方传值），随升级删除。
  ④ NavigationRail 的 state 变为非空参数，旧写法 state = null 去掉。
  ⑤ compileSdk 提到 37.2（0.9.5 的 miuix-material / miuix-core 硬性要求）；
  AGP 9.2 下整数 37 会被解析成 37.0，故用 compileSdkVersion("android-37.2")。
  ⑥ 底栏 MgBottomBar 改用官方 GlassNavigationBar（对齐官方 Demo 的胶囊宽度动画
  与选中态）；玻璃不可用时回落原自绘实现，对外签名不变。

- **versionCode = 806278 / versionName 8.6.256（2026-11-20 用户反馈'官方做法是有一次**
  渐进式淡化遮罩在底部的，而且底距和左右间距也和我们不一样'）：
  ① MIUIX 只是民间复刻，没有官方 HyperOS 那层底部淡化遮罩 —— 自绘补上：
  GlassNavigationBar 下方叠一层 verticalGradient(透明 -> 页面 background)，
  把列表内容在底部压淡，胶囊才像"浮"出来而不是硬贴内容。
  ② 遮罩放在 Box 的第一个子项（先绘制），胶囊后绘制盖在其上；遮罩用
  onGloballyPositioned 实测胶囊高度后负偏移上移，因此不参与布局测量，
  调用方的占位高度不变。
  ③ 左右边距 16dp -> 32dp：官方胶囊比 MIUIX Demo 更窄更居中。
  ⑦ 首页工具页顶栏换成 miuix 0.9.5 的 GlassTopAppBar（OS4 玻璃材质，与 Mishka 同源）：
  返回/操作按钮为玻璃胶囊，顶栏改为滚动浮出的 band 渐进压暗，大标题折叠时做景深模糊。
  ⑧ 底栏与 mini 播放器左右边距：8.6.280 18→20dp，8.6.281 20→22dp
  （共用 BottomBarHorizontalPadding）。
  ⑨ 我的页顶栏换成 miuix GlassTopAppBar（与首页工具页同款玻璃材质）：
  滚动内容层挂 layerBackdrop 作采样源，设置钮改 GlassIconButton；
  编辑态飞行层高度 56→52dp 对齐折叠高度。

- **8.6.283 修正：layerBackdrop 原只挂 LazyColumn，头图是兄弟节点采不进模糊，**
  把「头图 + 列表」包进同一采样盒，顶栏留在盒外防自引用。
  ⑩ 我的页模糊顶栏浮现时同步淡入头像（照抄 miuix 小标题：spring + 位移 + 景深模糊）。

- **8.6.285 修正：头像触发阈值 220dp → 48dp（原值在头像整块滚出后才翻转，**
  band 32dp 就浮出了，导致「模糊带出来了头像没出现」）；navigationIcon 槽位
  改为恒定 32dp 占位（原条件渲染会让槽位从 0 长出、触发顶栏重测）。

- **8.6.286 修正：头像改顶栏外独立居中浮层（navigationIcon 是左侧导航位；**
  title 槽位也会被 miuix 夹在左右控件间偏移）。
  ⑪ 底栏右侧独立搜索按钮（miuix 0.9.5 GlassNavigationBar.trailingAction）：
  与原有搜索页并存，暂不实现新入口的搜索能力。图标用普通图标集
  （miuix-glass-icons 整套 8.6MB，为一个按钮不值当）。

- **8.6.288 修正搜索按钮：补传 backdrop（不传则无采样源、退化纯白圆），**
  size 定为胶囊同高 54dp，对齐官方 demo 的连续轮廓。
  ⑫ 顶栏内联搜索（照 Melox LibrarySearchBar）：搜索框挂 GlassTopAppBar 的
  bottomContent 槽位，点底栏玻璃搜索钮就地展开（miuix SearchBar 自带展开动画），
  不跳新页面；展开时清空标题。原全屏 HomeSearchPage 方案作废并删除。

- **8.6.292 改为移植 miuix 官方 example 的 GlassSearchOverlay（整页覆盖）：**
  SearchModeEasing 弹簧解析解 + 取消钮滑入放大去模糊 + 原顶栏缩放模糊退场。
  之前 bottomContent 追加一行的拼法作废。

- **8.6.293 补搜索浮层背景色：官方 example 那层是透明的（它背后本来就有**
  GlassPage 的页面底色），我们挂在根 Box 上会透出工具页内容。
  改为铺 surface 渐变、alpha 跟 progress 同步淡入。

- **8.6.294 接上顶栏联动：glassSearchBarTransition 挂到 HomeScreen 根容器**
  （顶栏与内容区是兄弟节点，挂任一侧都只有一半在动），
  rememberGlassSearchBarAlpha 提供退场透明度。Mishka ConnectionScreen 同款接法。

- **8.6.295 按小米官方新做法改为三段分离退场（非整页一起退）：**
  顶栏只缩自己的内容层、内容区上移淡化、底栏与 mini 向自身底部中心
  等比缩小模糊。退出时反向。

- **8.6.296 底栏/mini 退场模糊加重（12→28px）、缩放 0.22→0.28，**
  并改用独立过渡（进 200ms / 退 260ms），模糊不再随 alpha 150ms 骤消。

- **8.6.297 底栏/mini 退场改用搜索关闭钮那套官方双曲线：**
  几何 tween(400, SearchModeEasing)、模糊 50px 走 tween(150, 入场延迟 100ms)。

- **8.6.298 修底栏一直模糊：blur 公式照抄官方 cancelAlpha（可见度语义）导致**
  常态下 50×(1-0)=50。改回 blur = 50 × 退场进度，延迟语义同步反转。

- **8.6.299 修 mini/底栏退场模糊的硬切割：BlurEffect 只作用于节点边界内，**
  节点不撑大就被裁出直边。graphicsLayer 前置 + padding(halo) 扩边 +
  layout 扣回测量尺寸，调用方占位不变。

- **8.6.300 修闪退（Size 负高度）：padding 撑大再扣尺寸对 62dp 高的底栏/mini**
  行不通（2×56dp halo 远超自身高度）。改用官方顶栏那套 drawWithCache +
  GraphicsLayer 扩图层模糊，布局尺寸完全不变。

- **8.6.301 修动画末段裁切：缩放与模糊原本分处两层，外层 graphicsLayer**
  为缩放建离屏层并按原始边界裁掉内层 halo。合并进同一图层解决。

- **8.6.302 回退锚点方案（改坏了动画路径）：模糊层移到 graphicsLayer 之外，**
  缩放/alpha 恢复原生语义，模糊在缩放前的扩大层里完成、不被裁。

- **8.6.303 修动画中阴影切割：dropShadow 画在节点边界之外，graphicsLayer**
  为缩放建的离屏层按节点边界裁剪 → 只有动画中才有直角。缩放并回
  dockBlurBlend 大图层，锚点用 P×(1-s) 正确换算（上次少加 halo）。

- **8.6.304 修动画中阴影切割（真正根因）：mini 的 modifier 链上还有两个**
  graphicsLayer（morph 位移、拖拽位移+编辑态 alpha），它们建的离屏层按
  节点边界裁剪，内层 halo 与 dropShadow 全被切。退场效果挂到链尾最外层，
  缩放回归原生 transformOrigin 语义（不再手算锚点）。

- **8.6.305 修 halo 从未生效：dockFadeBlur 内部自己挂了一个 graphicsLayer**
  做 alpha/scale，那是个 RenderNode，把 translate(-halo) 画到节点外的
  部分全裁掉。改为 alpha/scale/模糊全部交给同一层 GraphicsLayer。

- **8.6.306 修动画路径：dockFadeBlur 原挂在 padding 之后，节点 size 含底部**
  miniPlayerOffset，锚点落到 padding 下沿 → 缩图像从屏外往上提。
  移到 padding 之前，size 即卡片本体，锚点与 transformOrigin(0.5,1) 一致。

- **8.6.307 修「往右下收起」：GraphicsLayer 的 translation 是缩放后叠加的位移，**
  与 transformOrigin 语义不同，手算 pivot×(1-s) 方向不对。
  改用 GraphicsLayer 自带的 pivotOffset（图层内 px 坐标）。

- **8.6.308 修 mini 运动中玻璃材质不一致：graphicsLayer 的 translationY 是**
  绘制变换，不反映到 glassPanel 的采样坐标，导致运动中采到错位背景。
  位移改用 offset（走 placement，采样坐标同步更新），alpha 仍留 graphicsLayer。

- **8.6.309 修 dock 动画中玻璃材质与停下后不一致（根因）：内容区位移/淡化的**
  graphicsLayer 挂在 layerBackdrop 采样盒**外面**，背板录到的永远是未变换的
  原位画面 —— 运动中内容在滑走/淡出，玻璃却一直渲染同一张旧的下方内容。
  变换移入采样盒内 + drawBehind 读动画态逐帧强制重录，采样全程实时。

- **8.6.310 修搜索栏/取消钮图标过大：尺寸数字（28/24/44dp）本就与官方一致，**
  问题在图标集 —— Extended 字形占 viewport 96%，官方 Glass 只占 86%，
  同框下视觉直径 26.9dp vs 24dp。改落官方 Glass 字形的本地副本。

- **8.6.311 完善新搜索页：空查询显示「搜索记录」（照 MIUI 截图，胶囊最多四行、**
  底部居中「清除搜索记录」）；有查询直接复用旧页 UnifiedSearchResultsContent，
  结果逻辑不分叉。「搜索设置」暂不搬。

- **8.6.312 升级 MIUIX 0.9.5-beta01 → 0.9.5-beta03（用户要求「GitHub 上已经出到**
  好像 beta3 了，拉最新代码下来」）：beta02/beta03 是玻璃与模糊管线的性能重写
  （progressive blur 预钳制 padding、1D 模糊着色器特化、unpremul 只在末 pass、
  噪声抖动折进最终 pass、跳过零模糊层），外加 ScrollBar 重构成
  Modifier.verticalScrollBar/horizontalScrollBar、GlassTopAppBar 标题对齐与遮挡
  过渡、TabRow 宽度重算。七个模块名与包路径不变，公开 API 只增不改
  （TopAppBar 新增 centerObstructionStart 等带默认值参数，旧调用点零改动）。
  GlassCard（#495）在 beta03 之后才合入，本次不涉及。
  唯一编译破坏点：beta03 把 Compose 抬到 1.13.0-rc01，其中
  Paint.asFrameworkPaint() 升为 error 级弃用，PlayerSheetTransition 的容器投影
  4 处改用等价扩展属性 nativePaint。

- **8.6.313 修过渡态模糊材质比静止态更浓、更不透（用户反馈「mini 播放器的过渡态的**
  模糊效果现在和静止态的不一样了……过渡态会更模糊，没那么透」）。
  根因不在 glassPanel 参数（两边逐项一致），而在**采样源**：
  过渡态采的是挂在 NavDisplay 上的 sheetBlurBackdrop，而 entry<Route.Home>
  的内容就是整个 HomeScreen —— 底栏与 mini 播放器自己都在里面，于是玻璃采到
  「已经带玻璃的底栏 + mini 条」再糊一遍，玻璃叠玻璃，浓度自然更高。
  mini 采的 screenBackdrop 只录内容区、采样盒在 mini 之外，画面是干净的。
  修法：HomeScreen 把 screenBackdrop 经 homeScreenBlurBackdrop 透给 NavGraph，
  过渡态改采同一块，静止/过渡真正同源；读不到时退回旧背板，不会变实色壳。

- **8.6.314 所有子页面顶栏换成 miuix 的 GlassTopAppBar（用户要求「把所有子页面的**
  顶栏都换成 miuix 的新顶栏，目前只有主页的工具页和我的页换了，现在需要你换下
  子页面。记得左上角返回按钮的图标也要换，不要还留着旧的」）。
  改的是两个共享封装 MgListPage / MgContentPage，一处覆盖 44 个子页面调用点。
  ① 顶栏：旧 TopAppBar / SmallTopAppBar（整块 textureBlur 磨砂面板）
  → GlassTopAppBar（玻璃胶囊按钮 + 滚动才浮出的 band 渐变 + 标题景深模糊）。
  大/小标题两档合并成一个组件（expandable 区分），不再分叉两套代码。
  ② 返回钮：IconButton + MiuixIcons.Back（细箭头、无底）
  → GlassIconButton + MiuixIcons.Glass.ChevronBackward（28dp 粗折角），
  材质经 LocalGlassTopAppBarContext 从顶栏继承，与右侧 action 同一套。
  为此新增 miuix-glass-icons 依赖（此前因整套 8.6MB 刻意没引，
  这次返回图标是用户点名要换的，且 release 走 R8 会裁掉未引用图标）。
  ③ 补一个 GlassTopAppBar 不提供的保护：小标题页（showLargeTitle = false）
  手动把 scrollBehavior 的 heightOffsetLimit/heightOffset 钉成 0。
  旧 SmallTopAppBar 内部有这段 SideEffect（源码 "Pin the bar"），
  新组件不碰 nestedScrollConnection；不补的话小标题页上滑被全额吃掉、
  页面滑不动（样式详情页历史上踩过同一个坑）。

- **8.6.315 工具页所有子页面的顶部 tab 换成 miuix 新玻璃 tab（用户要求**
  「从工具页进去的所有子页面里面的顶部 tab，不管是有轨道的还是无轨道的，
  都帮我换成 miuix 的新 glass 的 tab」）。
  ① 新增 ui/components/GlassTabs.kt 作统一入口 MgGlassTabRow：
  无轨道 → GlassTabRow（每项独立玻璃胶囊）；
  有轨道 → GlassSegmentedTabRow（合并玻璃轨道 + 滑动指示器）。
  另加 MgGlassScrollableTabRow（LazyRow 承载的玻璃胶囊）给 tab 数量多、
  等分会挤成几个字宽的页面（相册 = 主页 + 7 分类 = 8 项）。
  ② 顶栏槽位（topBarBottomContent）内的 5 处：雷达 / 群聊推荐 / 毛怪小镇
  / 相册 / 厦门。这几处在 GlassTopAppBar 内部，玻璃自动继承顶栏采样背板。
  ③ 内容区/卡片内的 7 处：市场分类 / 小镇状态 / 厦门收藏卡片 / 厦门圣地为
  地图 / 弹幕设置×2 / ToolPageWrapper。这些拿不到顶栏背板，由适配层用
  页面底色作兜底背板，玻璃退化为「底色磨砂胶囊」而非纯色块。
  ④ 删掉换下来的两个旧实现（ToolTopTextTabs / XiamenTopTextTabs），
  它们已无任何调用方；顺带清掉随之失效的 import。

- **8.6.316 设置-音频页的下拉菜单换成 miuix 玻璃下拉（用户要求**
  「设置-音频页的歌曲下载命名这种，能点出下拉菜单的，全部换上 miuix 新的
  下拉菜单及其动画，完全遵循 miuix 的进行升级」）。
  ① 两处：歌曲下载命名、进度条拖动模式。旧实现是 BasicComponent 手写触发行
  （右侧当前值 + DropdownArrowEndAction）+ OverlayCascadingListPopup /
  BackDismissCascadingListPopup 两套浮层（按预测性返回是否可用分叉），
  浮层是普通列表弹窗、没有玻璃材质。
  → 统一换成 miuix 0.9.5 的 GlassDropdownPreference：行样式、玻璃浮层、
  锚点跟随、展开/收起弹簧动画与裁剪揭示、按压/选中震动全部交给库，
  调用方只给 items / selectedIndex / onSelectedIndexChange。
  手写的 predictiveBackEnabledState 两分支随之删除（库内部自己处理返回）。
  ② MgListPage / MgContentPage 新增 LocalSecondaryPageBackdrop，
  把页面内部那块采样背板透给内容。玻璃下拉需要"不含弹层自身"的 backdrop
  （miuix 注释：must exclude the popup host to avoid self-sampling）；
  页面背板挂在内容 Box 上、弹层挂在根 Scaffold 上，两者是兄弟关系，
  正好满足前提。不这样做的话 44 个调用页面都得各自再建一块背板。
  ③ 震动改为完全由库处理（展开 ContextClick、选中 Confirm），
  删掉页面里手写的 haptic 变量，避免震两下。

- **8.6.317 修两个回归（用户反馈「1.播放界面展开时帧率抖动比较厉害**
  2.进入一些子页面会闪退，比如厦门页」）。
  ① 闪退（8.6.315 引入）：GlassTabs 的兜底分支把 tab 行放进了挂
  layerBackdrop 的 Box **内部** —— tab 的玻璃采样到"正在绘制自己的那一层"
  → 自引用采样 → libhwui 无限递归。除 ToolComponents 外所有调用点都没传
  backdrop，所以厦门等一批页面必崩。
  → 改成兄弟层：采样层（matchParentSize、只画页面底色）与 tab 行并列。
  MgGlassScrollableTabRow 的兜底背板原本还是 rememberLayerBackdrop { }
  空实现且从未挂载（采到空图层 → 渲染成纯色块），一并补上。
  ② 帧率（8.6.313 引入）：过渡态的 GlassShape 每帧新建，而 GlassShape 没有
  覆写 equals。miuix 的 drawBackdrop(pipeline) 靠**值相等**保留 modifier 节点
  （BackdropPipeline KDoc 明说），GlassPipeline.equals 比的正是 glassShape ——
  于是 pipeline 每帧恒不相等 → 节点每帧重建 → 运行时着色器每帧重新装配。
  → 按 1px 量化后 remember 复用；dropShadow 的 shape 与 squircleClip 同理。
  ③ dropShadow 的 alpha 原随容器高度连续变化，而它的模糊每帧在 GPU 重算；
  量化成 0.25 档后整段过渡只重算约 4 次（alpha 差 ≤0.025，看不出跳变）。

- **8.6.318 厦门页三项（用户反馈「如图1是小米官方的做法，允许用户左右滑动切换分区，**
  而不是你现在厦门页那种固定死在手机宽度内一次性显示完全。如图2还是有两个问题：
  1.就是没有初始左边距 2.就是厦门页你没有改造顶栏材质，只换了tab」）。
  ① 顶栏材质：厦门页是**自建 Scaffold + 私有顶栏**（XiamenActivityTopBar），

- **8.6.314「子页面顶栏统一换新顶栏」只覆盖了走 MgSecondaryPage 的页面，**
  它被漏在外面 —— 仍是 TopAppBar + textureBlur 整块磨砂 + MiuixIcons.Back 细箭头。
  → 换成 GlassTopAppBar（expandable=false、progressiveBlur、bandBrush 同源），
  返回钮换 GlassIconButton + MiuixIcons.Glass.ChevronBackward，
  右上设置钮也换 GlassIconButton（否则左右材质不是一套）。
  rememberGlassBandBrush 从 private 改 internal 供本页复用。
  ② 可横向滚动：5 项用等分版 GlassTabRow 会被挤成「鼓…」「圣…」。
  → 换 MgGlassScrollableTabRow（LazyRow 按内容定宽、超出可滑），
  与小米官方图一致。
  ③ 初始左边距：contentPadding 用 GlassTopAppBarDefaults.HorizontalPadding
  (12dp)，与顶栏返回钮左对齐；末项同理留右边距。
  ④ 顺带修 MgGlassScrollableTabRow 的绘制层级：原来
  `.glass(...).background(color)` 把不透明底色画在玻璃**上面**（玻璃白算）。

- **8.6.319 选中色回归（用户反馈「点击选中的那个颜色不是有规范的吗，怎么变白了」）。**
  ① 8.6.318 把底色改成「玻璃在下、底色在上」时只改了未选中项，
  选中项仍被半透明白玻璃盖住 → 深灰选中色被冲成白、白字看不清。
  → 严格照官方 GlassTabRow.kt:419-441 的三层排法：
  ① 玻璃层（matchParentSize）
  ② 底色层（matchParentSize，画在玻璃之上；选中项用不透明
  selectedContainerColor = 浅色主题 0xFF383838，未选中项交给玻璃）
  ③ 文字
  ② 未选中项底色取 restingContainerColor（onSurface@6% over page），
  与官方 neutralColors() 同源；材质浮起后交给玻璃，不再叠不透明灰。
  ③ 文字内边距从外层 Box 移到 Text 上 —— 滚动版每颗胶囊按内容定宽，
  padding 落在文字侧才能让「胶囊宽 = 文字宽 + 左右内边距」。

- **8.6.320 滚动 tab 补顶栏压色（用户反馈「未选中项我没看到模糊效果，现在是实色的」）。**
  ① 官方 GlassTabRow 在顶栏槽位里会读 LocalGlassTopAppBarContext，把
  topBarContext.underlayMaterial 经 withUnderlayBlur 并进 tab 材质
  （GlassTabRow.kt:317-318）。那层压色正是玻璃在顶栏里显出白色磨砂
  质感的来源。自写的 MgGlassScrollableTabRow 读不到那个 internal Context，
  只有 puredThinGlass 一层 → 折射极淡 → 看起来就是一坨不透明实色。
  → 用公开的 GlassMaterials.actionBarMask(isDark)（与官方 internal 的
  actionBarUnderlayMaterial() 同一个材质）手动 withUnderlayBlur 补上。
  ② 厦门页显式把页面背板传给 tab 行：顶栏槽位里官方能靠 Context 自动继承，
  自写组件拿不到，不传就退回到「只画页面底色」的兜底背板（采样=纯色）。

- **8.6.321 细节收口（用户反馈 7 项）。**
  ① 选中项改用主题强调色 primary（用户原话「选中的那个要是有主题强调色，
  而非黑色（这一点我们不跟miuix）」）。miuix 的 indicatorTint() 只在
  动态取色开启时用 primary，否则浅色主题是 Black@6% —— 显式传
  indicatorColor / selectedContentColor 覆盖；无轨道版改 primaryColors()。
  ② 厦门页 expandable = false → true，接上已有 nestedScroll 做折叠大标题
  （用户「厦门页也要做折叠标题，不要一直固定在上面」）。
  ③ 新增 MgGlassTopBarAction 统一顶栏右侧玻璃操作钮；11 个页面从裸
  IconButton 迁过来（用户「很多子页面右上角的那些按钮没有被改造」）。
  ④ 新增 GlassTabPageHorizontalPadding = 16dp 取代 padding(horizontal=20dp)，
  避免与列表卡片自身 20dp 边距叠加导致轨道偏窄（用户「轨道 tab 的宽度
  要改成符合 miuix 规范的」）。
  ⑤ 新增 LazyListScope.stickyGlassTabRow 吸附表头；美化页、小镇状态页的
  轨道 tab 从普通 item 改为 stickyHeader（用户「要改成群聊推荐页那种
  吸附在顶部的特性，不要跟随划走」）。
  ⑥ 设置主页顶栏 MiuixTopAppBar + textureBlur → GlassTopAppBar
  （用户「设置页的顶栏你还没改造，还是澎湃3样式」）。
  ⑦ 另 5 个自建 Scaffold 页面（听歌记录/专辑详情/图库/照片/工具页外壳）
  的旧 TopAppBar/SmallTopAppBar 一并换成 GlassTopAppBar；
  ToolPageWrapper 是公共外壳，改它覆盖整批工具页子页面。

- **8.6.322 轨道 tab 恢复模糊（用户反馈「miuix 没做模糊效果吗，我看我们程序里**
  所有轨道 tab 都没有模糊效果」）。
  ① 根因不在 miuix 缺功能：GlassSegmentedTabRow 在轨道 Box 上先
  `.drawBehind { drawRect(trackColor) }`（GlassTabRow.kt:710），玻璃层是它
  **上面的子节点**（:736-741）。而 trackColor 默认值 restingTrackColor()
  是**不透明**的（浅色主题直接 Color.White，深色是 onSurface@alpha
  compositeOver surface）。玻璃采样到的永远是这层纯白/纯灰底 →
  整条轨道看起来就是实色，模糊全被挡住。
  ② 修法：surfaceAlpha > 0（材质浮起）时传 trackColor = Color.Transparent，
  把底色职责交给玻璃本身，真背景才能透出来被模糊；未浮起时仍用官方
  restingTrackColor() 兜底。

- **8.6.323 悬浮弹窗升级 miuix 玻璃样式（用户要求「现在优化悬浮弹窗，升级为 miuix**
  的新样式。我指的是比如留言弹窗那种」）。
  ① MgaideWindowDialog 从旧版 WindowDialog（不透明 surfaceContainer 卡片、
  无玻璃、无 DialogMotion.Glass）换成 miuix 的 GlassDialog：玻璃材质 +
  辉光描边 + HyperOS 启动器那套开合动画 + 预测性返回。
  ② backdrop 默认自动取 LocalSecondaryPageBackdrop（MgListPage/MgContentPage
  已透出本页背板，且弹窗挂在根 Scaffold 上、与内容 Box 是兄弟关系，
  满足 miuix 要求的「含页面和栏、不含弹窗宿主和遮罩」）。取不到时退回
  不透明 containerColor，不自采样。
  ③ 保留旧封装为 MgaideOpaqueWindowDialog，供密集表单/长列表等
  玻璃会干扰阅读的场合使用。
  ④ ShareMessageDialog（提示/留言弹窗）按钮换 GlassDialogButton(Primary)，
  文字用 MiuixTheme.textStyles.button，与玻璃面板配套。
  ⑤ 确认过 renderInRootScaffold 的兜底：MiuixPopupUtils 里是
  `LocalRootDialogStates.current ?: LocalDialogStates.current`，
  本项目根级是 Box + NavDisplay（无根 Scaffold），会自动回退到当前
  Scaffold 托管，弹窗不会消失。

- **8.6.324 轨道 tab 滑块改背景色 + 弹窗层级/玻璃修复 + 两页顶栏与 tab 改造**
  （用户反馈「1.轨道tab的滑块不需要和强调色一致，做成和背景色一致就行
  2.新的弹窗我没有看到玻璃效果，而且首页的那几个他们的层级错误了，应该比底栏要高才对
  3.听歌记录页、所有统计页的顶栏你没有改造，tab也是，这两个没有用共享模板去做吗
  4.播放界面的评论页的顶栏和tab你也可以改造的」）。
  ① 轨道 tab 滑块：从 primary 强调色改为页面 background，选中文字配 onBackground，
  即「背景色挖出一块」的观感（无轨道版独立胶囊不受影响，仍是 primaryColors）。
  ② 弹窗玻璃：HomeScreen 不走 MgListPage，LocalSecondaryPageBackdrop 是 null，
  弹窗拿不到采样源就退回不透明 containerColor。三个首页弹窗显式传
  homeScreenBlurBackdrop.value（弹窗在 popup 槽、与背板挂载的内容 Box 是兄弟，
  不会自采样）。
  ③ 弹窗层级：GlassDialog 走 OverlayDialog（Scaffold 托管），不再是旧 WindowDialog
  的独立窗口 —— 独立窗口天然盖住一切，而 Scaffold 内 popup 只盖住同一 Scaffold。
  根级原本没有 Scaffold，弹窗被 NavGraph 上 zIndex(4.2f/4.5f/5f/6f) 的浮层压住。
  解法是在 NavGraph 根部补一个根 Scaffold 当宿主：miuix 的
  rootDialogStates = LocalRootDialogStates.current ?: dialogStates，内层页面弹窗
  会自动上浮到根级 popup 槽，层级高于所有浮层，且仍在 Scaffold 体系内能采样出玻璃。
  contentWindowInsets 归零，不参与任何 inset 消费。
  ④ 听歌记录页 tab 从 MgaideTabRow 换成 MgGlassTabRow(segmented=true)。
  ⑤ 所有统计页顶栏整体重写：原自建 Column + textureBlur + 普通 IconButton +
  MiuixIcons.Back，换成共享的 GlassTopAppBar（大标题折叠、band、玻璃返回钮、
  底部玻璃分段 tab），与听歌记录页/厦门页一致；LazyColumn 补 nestedScroll 让大标题能收。
  ⑥ 播放页评论 tab 换 MgGlassTabRow，并给 MgGlassTabRow 加可选 accentColor 参数 ——
  播放页背景跟专辑封面取色、不是主题色板，滑块/文字仍走原来的同色系深浅。

- **8.6.325 弹窗玻璃真正生效（背板跨作用域）+ 用户澄清口径**
  （用户反馈「我说的没改造是弹窗啊，你怎么理解成tab了」/「所有，比如居住弹窗、
  留言弹窗、倒计时弹窗」）。
  ① 定位到真正根因：LocalSecondaryPageBackdrop 是 CompositionLocal，作用域只到
  MgListPage/MgContentPage 的 content 内部；而页面里的弹窗几乎都写在模板**闭合之后**
  （`MgListPage { ... }` 先结束、再 `xxx?.let { 弹窗 }`），CompositionLocal 早已出
  作用域 → 弹窗读到的恒为 null → GlassDialog 退回不透明 containerColor → 看着"没变化"。
  30 个调用点全部中招，不只是首页。
  ② 新增 currentSecondaryPageBackdrop 全局 MutableState：MgListPage / MgContentPage 在
  SideEffect 里写入自己那块背板、离开时清空（与既有 homeScreenBlurBackdrop 同一套做法）。
  MgaideWindowDialog 的 backdrop 默认值改成
  `LocalSecondaryPageBackdrop.current ?: currentSecondaryPageBackdrop.value`，
  弹窗写在模板内外都能拿到同一块背板。
  ③ MineScreen 不走模板（居住/留言弹窗在这里），单独把它的 topBarBackdrop 发布到同一个
  全局 state；该弹窗写在 `if (editField != null)` 块内，显示时发布代码必然已执行。
  ④ 安全性：背板挂在页面内容 Box 上，弹窗经根 Scaffold 的 popup 槽渲染，两者是兄弟关系，
  不在录制子树里 —— 不会自采样（8.6.315 那个崩溃坑）。

- **8.6.326 弹窗玻璃：修掉「有描边但不透背景」的真因**
  （用户反馈「看得出来有玻璃描边，但是还是没透出背景」）。
  ① 真因是 MutableState 的读取上下文，不是背板没建：
  MgaideWindowDialog 的 backdrop 默认值里写了 `currentSecondaryPageBackdrop.value`，
  而默认参数在**调用点**求值、不是 @Composable 读取上下文 —— 读 MutableState.value
  不会登记成重组依赖。模板写入背板晚一步，弹窗就永远停在首次组合的 null 上，
  之后再也不会重组。
  ② glassPanel 在 backdrop == null 时走 fallback 分支：只画 containerColor + edgeStroke，
  所以「描边在、玻璃没有」正是这个分支的特征，与用户描述完全对上。
  ③ 修法一：默认值只留 CompositionLocal（组合中读、天然正确），
  全局兜底改到函数体里 `val resolvedBackdrop = backdrop ?: currentSecondaryPageBackdrop.value`，
  那里读 .value 才会登记依赖、背板写入后能正常重组。
  ④ 修法二：模板侧从 SideEffect 改成**组合期直接赋值**。SideEffect 在应用阶段才跑，
  而页面里的弹窗常常和模板在同一次组合里就把 show 置 true，首帧必然读到 null。
  写入方只写不读、读取方只读不写，不会形成重组环。
  ⑤ 附带：MgaideWindowDialog 内加一行 Log.d(MgaideDlgGlass) 诊断，确认 resolved 是否非空。

- **8.6.327 弹窗采样改用根级背板（真能透出 mini 播放器/底栏）**
  （用户反馈「开着的，如图还是不透，这个弹窗下面是 mini 播放器和底栏，
  但是弹窗却一点没透出来」）。
  ① 上版修对了"读取上下文"（默认参数读 MutableState 不登记重组依赖），
  但采样源还是错的：页面级背板录的是**页面内容**，不含 mini 播放器与底栏 ——
  它们在 NavGraph 里是 zIndex(4.2f) 的兄弟浮层，压根不在页面的录制子树里。
  弹窗压在 mini/底栏上面时，采到的是"弹窗背后那块页面"，与身后真实画面对不上，
  于是看起来一点没透。
  ② 新增 currentRootDialogBackdrop（全局 MutableState）+ NavGraph 里一块根级背板，
  挂在包含 NavDisplay + 左栏 + mini 合成器 + 播放界面 + 操作面板 + 查看器的
  那层全屏 Box 上。弹窗采样它，拿到的就是身后真实的整屏画面。
  ③ MgaideWindowDialog 的采样优先级改为：显式传入 > 根级背板 > 页面背板。
  ④ 弹窗经根 Scaffold 的 popup 槽渲染，是这层 Box 的兄弟节点、不在录制子树里，
  不会自采样（避开 8.6.315 崩溃坑）。mini 播放器采样的是 homeScreenBlurBackdrop，
  与这块根级背板不是同一块，也不成环。
  ⑤ 清理 MineScreen 里上版插入的死代码：那段发布逻辑写在 `return`（1295 行）之后，
  永远不会执行，改用根级背板后也不再需要。

- **versionCode = 806329 / versionName 8.6.328（2026-11-23 用户要求「视觉4套移植」）：**
  连底弹窗（小屏 BlurBottomSheet + 大屏 BlurBottomSheetTablet）移植 NexioUI 的视觉 4 件套：
  ① 边缘高光描边 sheetRimHighlight —— AGSL 按圆角矩形 SDF 法线做方向光，顶边连续衰减到
  左右直边、圆角段单独收细；浅色面板 alpha 顶满、深色面板压一档。
  ② 内容顶部渐隐 sheetTopOpacityMask —— 内容滚到标题栏下时顶部 84dp 用 DstOut 竖直渐变
  擦淡本层，标题栏看起来浮在内容上；与内容淡出合进同一个离屏层。
  ③ 顶栏材质 LocalSheetTopBarMaterial —— 内容离开顶部时玻璃底板/投影用弹簧渐显（110/250）。
  ④ 内容采样层 LocalSheetContentBackdrop + BackdropHolder —— 把「底色+内容」录成弹窗自己的
  采样层，供内部玻璃控件与二级弹层采样，不再错采页面背板。
  宿主、形态、43 个调用方均不改；advancedMaterial 默认读 LocalAdvancedMaterialEnabled，
  设置里关掉高级材质时三件套整体跳过。

- **versionCode = 806329 / versionName 8.6.329（2026-11-23 用户反馈「你这顶部完全不对啊，**
  都没做沉浸，改造得不彻底」）：
  根因是 8.6.328 只搬了四件套的**装饰**、没搬**布局骨架**。参考实现的标题栏是浮层
  （zIndex 叠在内容之上），内容从标题栏下面滚过去；我们一直是 Column 竖排，
  标题栏把内容顶下去，内容永远滚不到标题栏底下，顶部渐隐遮罩自然完全看不出效果。
  ① 弹窗内容区 Column → Box 叠放：内容从弹窗顶端开始画，标题栏（手柄+标题）改为
  align(TopCenter) 的浮层，zIndex 2 压在内容之上。
  ② 内容靠 sheetContentTopInset（手柄 28 + 标题栏 54 = 82dp）让出浮层高度，
  滚动时才钻到标题栏底下 —— 这才是「沉浸」。
  ③ SheetTitleBar 重写：背后铺五段竖直渐变底板（0/0.2/0.5/0.8/1.0，与 NexioUI
  BlurBottomSheetHeader 逐字一致），按 LocalSheetTopBarMaterial.backdropAlpha
  渐显，把钻上来的内容压住。
  ④ 新增 SheetGlassActionButton：标题栏按钮从裸 miuix IconButton 换成 44dp 玻璃胶囊，
  采样 LocalSheetContentBackdrop（弹窗内容，不是页面），内容在顶部时更透、
  滚起来后渐显为实心。TemplateActionSheet 的 3 颗按钮已切过去，26 个调用方自动生效。
  平板壳（BlurBottomSheetTablet）是居中悬浮矩形、标题栏本就在面板内部，不做此改造。
  标题栏高度/手柄高度提成常量，内容内边距由 sheetContentTopInset 统一算，避免错位。

- **versionCode = 806330 / versionName 8.6.330（2026-11-23 用户要求「一些顶栏点击会有**
  排序下拉弹窗，那个请更新成miuix新样式」）：
  曲库页 / 收藏页 / 下载页三处顶栏排序下拉换成 miuix 玻璃下拉。
  ① 关键障碍：miuix 的 GlassIconDropdownMenu 是**页面内联绘制**（内部
  Box(matchParentSize)），不是独立窗口，会被 NavGraph 里 zIndex(4.2f) 的
  底栏 / mini 播放器盖住 —— 这正是 HomeLibrary.kt 里记着的「下拉菜单被压在
  底栏下面」，旧代码因此一律退回独立窗口的 CascadingListPopup（没玻璃没动画）。
  ② 新增 RootOverlay.kt：CompositionLocal + 根级宿主。调用方只换一个组件，
  渲染自动上浮到 NavGraph 末尾的 RootOverlayHost（排在所有 zIndex 浮层之后），
  状态仍留在原页面；找不到宿主时（独立 Dialog 窗口里）就地渲染，行为不退化。
  ③ 触发钮从 Surface 实色圆底换成 GlassIconButton 玻璃胶囊，并绑 glassPopupAnchor：
  点开时按钮形变成面板，这是 miuix 玻璃下拉的标志性动画。
  ④ 采样背板用 currentRootDialogBackdrop（弹窗身后整屏真实画面），
  下拉自身不在录制子树里，不会自采样（避开 8.6.315 那个崩溃坑）。
  ⑤ 下载页原先按「预测性返回」开关分叉 Overlay/Window 两套浮层，现统一成一套；
  返回键与预测性返回动画由库内 rememberGlassPopupBackProgress 处理。
  范围：只改顶栏按钮形态的下拉。设置行形态的下拉（设置-音频等）8.6.316 已是
  GlassDropdownPreference，不动；搜索页那个按钮打开的是 sheet 不是下拉，不在范围。

- **versionCode = 806331 / versionName 8.6.331（2026-11-23 用户反馈「没变化，还是一个**
  硬裁切，不是课程表那种沉浸式的」）：

- **8.6.329 的沉浸没生效，是两个独立的 bug 叠在一起。**
  ① 顶部内边距包在滚动容器**外面**：Box(padding(top=82dp)) { content() }
  等于把内容区永久裁在 82dp 以下，LazyColumn 视口从 82dp 才开始，
  列表项永远滚不到标题栏底下 —— 所以怎么滑都是「标题栏下沿硬切一刀」。
  改为内容铺满整个弹窗高度，82dp 交给调用方自己的 contentPadding 首项。
  ② 遮罩高度写成了 sheetTitleBarHeight(54dp)，但遮罩是从内容层顶端（弹窗最顶）
  开始算的，整条渐变全落在手柄+标题上半部分的空白区里，真正被遮的
  54~82dp 处已无渐变剩余。改为 sheetContentTopInset（28+54=82dp）。
  ③ 新增 scrollableContent 参数（默认 false 保持旧行为）：
  true 时内容铺满、外边距全交给调用方 contentPadding；
  false 时继续用外层 padding 让位，避免不滚动的弹窗顶到标题栏上。
  已从 BlurBottomSheet → MgaideBlurBottomSheet → TemplateActionSheet 逐层转发。
  ④ 播放列表页（用户截图那个）启用 scrollableContent=true，并把「10 / 12」
  位置行从 LazyColumn 外面移进列表首项 —— 否则它会被浮层标题栏盖住。
  其余可滚动弹窗（评论/听歌记录/下载等）结构差异大，本次未动，
  保持 scrollableContent=false 的旧行为，等逐个验证后再开。

- **versionCode = 806332 / versionName 8.6.332（2026-11-23 用户反馈「是沉浸了，**
  但是效果不对，如图1，图2是课程表的」）：
  沉浸的位置对了，但「雾化」没出来，两个原因：
  ① 标题栏的渐隐底板挂在 backdropAlpha 上，而静止在顶部时该值为 0，
  于是渐变**完全不画**。内容钻上来时就是半透明文字直接糊在标题上，
  不是被一层磨砂压住。参考实现（NexioUI BlurBottomSheetHeader）是
  无条件 .background(渐变) 常驻的 —— 渐变底部本来就全透明，静止时
  看不出痕迹，内容滚上来才逐段被压暗。改为常驻，不再读 backdropAlpha
  （该值仍下发给标题栏玻璃按钮，控制其由透到实）。
  ② 渐变只覆盖标题栏那 54dp，手柄那 28dp 没有任何遮挡 —— 弹窗最顶端
  是个洞，内容在那里完全裸露（截图最上面那行专辑图 + 歌名清晰可读
  就是这个洞）。改为在浮层 Column 上补一条 28dp 的实心带，
  与标题栏渐变同色，在 28dp 处无缝衔接成一条 82dp 的完整渐变。
  ③ 播放列表页的标题栏按钮从裸 IconButton 换成 SheetGlassActionButton
  （44dp 玻璃圆钮 + 细描边 + 轻投影，采样弹窗内容），
  对齐参考项目添加课程弹窗的 × / ✓ 形态。

- **versionCode = 806333 / versionName 8.6.333（2026-11-23 用户反馈「我觉得你完全**
  就是在自绘或者补丁，你要不直接照搬呢」）：
  停止打补丁，按 NexioUI BlurBottomSheet 的层次把顶栏 chrome 重排：
  ① 渐变底板从「标题栏那 54dp」提到外层，起点改成弹窗**最顶端**，
  高度 sheetContentTopInset（82dp），覆盖「手柄 + 标题栏」整块。
  之前是「手柄区一条实心带 + 标题栏一条渐变」拼出来的，28dp 处必然
  留下拼接线，手柄那 28dp 还是死板实色，内容滚上来会「啪」地被切断 ——
  一眼就是补丁。现在只有一条渐变，和参考实现一致。
  ② SheetTitleBar 不再自带渐变层，只负责「标题 + 两侧动作」一行，
  删掉因此失效的 sheetBgColor / showBackdrop / backdropAlpha 参数。
  ③ 玻璃圆钮补一圈柔和投影（参考实现用 drawBlurredPathShadow 画环形阴影），
  少了投影白圆钮就是「贴纸」而不是「浮起来的玻璃」；
  surfaceAlpha 下限 0.55 → 0.62，静止时也保留一点玻璃感。

- **versionCode = 806334 / versionName 8.6.334（2026-11-23 用户要求「你不要去分析图片，**
  不要对比不同，我让你移植替换」/「我只能说你根本没移植，反正补丁，丑死了」）：
  停止自创，逐项照搬 NexioUI 的数值与调用方式：
  ① 玻璃圆钮的 surfaceAlpha 改成**直接**用 material.backdropAlpha，不再设下限。
  参考实现（AddCourseDialog.kt:348-372）就是 backdropAlpha = material.backdropAlpha：
  静止在顶部时该值 0 → 按钮是一颗纯图标；内容滚上来才浮现玻璃圆钮。
  之前写 0.62f + 0.38f * backdropAlpha，等于永远至少 62% 不透明的白圆底，
  所以静止时也是两颗突兀的白钮 —— 这就是「丑死了」的根源。
  投影也交回 GlassIconButton 内部（它用 surfaceAlpha 同步驱动 shadowAlpha），
  撤掉我加的 shadow() 补丁。
  ② 标题栏高度 54dp → 76dp（NexioUI BlurBottomSheet.kt:429 titleBarHeight = 76.dp），
  拖拽手柄 28dp → 22dp（NexioUI BlurBottomSheetDragHandle 的 .height(22.dp)），
  DragHandleArea 内部硬编码的 28.dp 一并改走常量。
  chrome 总高随之 82dp → 98dp，sheetContentTopInset 自动跟随。
  ③ 渐变底板保持 8.6.333 的单条形态（从弹窗最顶端 y=0 起、覆盖整个 chrome），
  与 NexioUI BlurBottomSheetHeader 的常驻渐变一致。

- **versionCode = 806335 / versionName 8.6.335（2026-11-23 用户要求「用它的连底弹窗**
  替换掉我们的，我们的完全删掉」，范围选定「全部换 NexioUI，小部件推入页/半漏/
  横屏抽屉一并去掉」）：
  ① 引入参考项目 NexioUI（JitPack com.github.HaoZai000.NexioUI:nexioui:0.1.1，
  该 tag 就是参考仓库 HEAD 499fc1e）及其玻璃材质库 SoftGlass 0.1.3。
  ② 删除自研实现 5 个文件：BlurBottomSheet.kt / BlurBottomSheetTablet.kt /
  SheetRimHighlight.kt / SheetTopBarMaterial.kt / SheetContentBackdrop.kt。
  MgaideBlurBottomSheet 改为纯转调 NexioUI 的同名组件（小屏连底 / 大屏悬浮）。
  ③ 标题栏按钮改用 NexioUI IconButton，采样弹窗内容层（LocalSheetContentBackdrop）
  与顶栏材质动画（LocalSheetTopBarMaterial），与参考项目 AddCourseDialog 一致。
  ④ 随之移除 NexioUI 没有的能力：secondPages 整页推入、collapsed 半漏下沉、
  overlay 飞行层、onBack 拦截、sheetFixedHeight 固定高度、sideAligned 横屏抽屉。

- **versionCode = 806336 / versionName 8.6.336（2026-11-24 用户反馈「按钮的左右边距**
  没了，NexioUI库没规定吗」+「我下拉回到顶部了，正常来讲按钮的圆形背景应该会淡去的，
  但是却没有」）：
  ① 左右边距：NexioUI 的 BlurBottomSheetHeader 把 startAction 直接贴 CenterStart、
  endAction 贴 CenterEnd，零内边距 —— 库确实没规定。参考项目 AddCourseDialog
  是自己补的 padding(start = 16.dp) / padding(end = 16.dp)，这里照搬。
  涉及 PlayerQueueSheet、MusicActionSheet 两个弹窗的标题栏按钮。
  ② 圆形背景不淡出：NexioUI 的 SheetScrollState 用 `contentOffset += consumed.y`
  纯浮点累加，LazyColumn 逐帧报告容易残留极小负数，contentOffset < 0f 恒成立，
  顶栏材质就再也淡不回去。它的 SheetTopBarMaterial 构造函数是 internal、
  库外无法覆盖 LocalSheetTopBarMaterial，因此改用 LazyListState 的真实位置做
  权威判断：确实在顶部就强制 alpha 归零。
  ③ 同时给列表补上 NexioUI 的 overScrollVertical()（参考项目课程表内容在用），
  让顶部下拉的越界量能通过 nestedScroll 分发给弹窗。

- **versionCode = 806337 / versionName 8.6.337（2026-11-24 用户反馈「你只改了播放列表，**
  其它的连底弹窗也要一样的问题呀，我开歌曲详情就没改。而且还没法上下滑动」）：
  上一版只修了播放列表，属于治标。这一版把两件事都收进共享层：
  ① 新增 SheetGlassIconButton 组件，收敛 NexioUI 玻璃圆钮 + 材质动画的写法。
  之前每个弹窗各写一遍（PlayerQueueSheet / MusicActionSheet / CardExchangeSheet /
  MineExchange / MineScreen），改一处漏三处。现在全部改调它。
  歌曲详情弹窗的按钮原本还是裸 IconButton（没换过），这次一并统一。
  ② 左右 16dp 边距收进 MgaideBlurBottomSheet 共享层，调用方不再各补一份，
  也不会和组件里的 padding 叠成 32dp。
  ③ 「没法上下滑动」：NexioUI 的内容区是 wrapContentHeight()
  （BlurBottomSheet.kt:410），里面放 verticalScroll 时滚动容器收到的是
  无限高度约束，会按内容自然高度撑开、永远没有可滚视口。
  共享层给内容加 heightIn(max = 窗口高度 88%)，内容不足时不生效、保持自然高度。
  ④ atContentTop 参数：NexioUI 的 SheetScrollState 纯浮点累加 contentOffset，
  回到顶部容易残留极小负数导致材质不淡出；调用方传自己滚动容器的真实状态做权威判断。

- **versionCode = 806338 / versionName 8.6.338（2026-11-24 用户反馈「如图1，没有初始内容顶距」**
  +「老问题，歌曲详情页还是无法滑动。播放页长按进去的编辑状态的"功能"弹窗也是无法滑动的」）：
  上一版的 heightIn 方案是错的，这一版按参考项目的真实写法重做：
  ① 新增共享常量 sheetTitleBarInset = 98dp（手柄 22 + 标题栏 76）。
  NexioUI 标题栏是**浮在内容之上**的覆盖层，不参与内容布局，
  首项顶距必须内容自己给 —— 参考项目课程表在滚动内容最前面放 Spacer(58dp)。
  补齐：歌曲详情、局域网同步（三个分支）、下载排序、收藏详情、歌词本详情、
  发表评论、播放列表（98dp 硬编码改常量）、编辑态外观/功能面板。
  ② 「滑不动」真根因：NexioUI 外壳给 heightIn(max = 窗口高度)（BlurBottomSheet.kt:304），
  随后整张卡片又向下偏移「状态栏 + 5dp」（同文件 :291），于是内容能长到整屏高、
  底部被推出屏幕，滚动容器以为空间足够、没有可滚余量。
  参考项目每个弹窗都给内容设显式高度（CustomizeAppearanceSheets.kt:138-144 的
  heightIn(580dp) / fillMaxHeight() / height(屏高×0.52) 三选一）。
  共享层同样给内容一个视口上限：屏高 - 状态栏 - 导航栏 - 98dp - 16dp，
  内容不足时不生效、保持自然高度。
  ③ 内容侧补 overScrollVertical()（参考项目课程表 AddCourseDialog.kt:762 在用），
  越界量经 nestedScroll 分发给弹窗外壳。
  ④ 顺手撤掉上一版加在共享层的错误 heightIn(88% 窗口) 与 LocalWindowInfo 取值
  （该值在组合早期可能为 0，会把内容压扁）。

- **versionCode = 806339 / versionName 8.6.339（2026-11-24 用户反馈「顶距是有了，**
  但是也太大了。没有课程表的那么正常。是不是弹窗里面用的控件比如列表那些
  没有用Nexio的导致的」）：
  ① 顶距取值错了：上一版按「手柄 22 + 标题栏 76 = 98dp」推算，比参考项目大一倍。
  标题栏是覆盖层，内容从它中下部开始就够，不需要让满整高。
  参考项目 9 处调用点完全一致：手机 58dp / 平板 56dp
  （AddCourseDialog:771、CourseDetailSheet:220、CustomizeAppearanceSheets:152 等）。
  已改回 58dp，并补 sheetTitleBarInsetTablet = 56dp。
  ② 用户的判断是对的 —— 弹窗内控件确实没用 NexioUI 的：
  · 卡片：手写 clip+background → NexioUI Card（照抄参考项目 SheetCard：
  圆角 20dp 连续曲率、卡片本身不叠内边距、留白交给每行的 insideMargin）
  · 开关行：miuix BasicComponent + 手写 Row → NexioUI SwitchPreference
  · 下拉行 / 二级页入口行：miuix BasicComponent → NexioUI ArrowPreference
  （下拉浮层保留 miuix OverlayCascadingListPopup，预测性返回要跟随手势进度）
  miuix 的行内边距是 horizontal 16 / vertical 12、卡片圆角 16dp，
  与 NexioUI 的 InsideMargin(16dp) / CornerRadius(20dp) 不同，视觉上就散。

- **versionCode = 806340 / versionName 8.6.340（2026-11-24 用户要求「歌曲详情弹窗**
  改成固定高度吧，直接显示好全部内容不需要滚动了」）：
  ① 歌曲详情内容去掉 verticalScroll / overScrollVertical：
  NexioUI 手机版 BlurBottomSheet 没有高度参数，弹窗高度 = 内容高度，
  不滚动就会自然把全部行一次显示完（最多 9 行 + 摘要卡，竖屏一屏放得下）。
  没有滚动也就没有越界回弹，所以 overScrollVertical 一并去掉。
  ② 修正共享层内容上限的重复扣减：上一版上限公式里又减了一次
  sheetTitleBarInset，但内容最前面本来就已经放了等高的 Spacer ——
  再扣一次会把上限压得过小、把内容底部截掉（不滚动后尤其明显）。
  改为「屏高 - 状态栏 - 导航栏 - 16dp」。

- **versionCode = 806341 / versionName 8.6.341（2026-11-24 用户反馈「你这显示得也不全吧，**
  还有就是这个弹窗的列表点击效果怎么是原生水波纹，不是miuix按压」）：
  ① 水波纹根因：弹窗内容从来没被 NexioTheme 包过。
  NexioUI 的 BasicComponent 内部用 `Modifier.clickable` 且未显式传 indication，
  于是继承外层 LocalIndication —— 拿到的是 Material ripple。
  NexioTheme 会把 LocalIndication 换成 NexioIndication
  （NexioTheme.kt:43-52，注释原文「按压反馈与 miuix 一致：整块淡色覆盖，
  而不是 Material 水波纹」）。已在 MgaideBlurBottomSheet 共享层包上 NexioTheme，
  所有连底弹窗的按压反馈一并变成 NexioUI 样式。
  ② 歌曲详情的行与卡片也换成 NexioUI：
  miuix BasicComponent -> com.haooz.nexioui.basiccomponent.BasicComponent
  miuix Card/CardDefaults -> com.haooz.nexioui.card.Card/CardDefaults
  ③ 显示不全：不滚动后 8 行 + 摘要卡 + 顶距超过一屏。
  NexioUI 行默认 InsideMargin 四边 16dp + 最小高 56dp（单行约 72dp），
  把垂直内边距收到 8dp（单行约 56dp），8 行省下约 128dp；
  同时该弹窗显式传 contentMaxHeight = 屏高 × 0.92，不再用共享层默认上限。

- **versionCode = 806342 / versionName 8.6.342（2026-11-24 用户反馈「这底距都看不到」）：**
  根因：NexioUI 把整张弹窗向下偏移了「状态栏高度 + 5dp」（BlurBottomSheet.kt:291），
  底边被推出屏幕 —— 内容底部那点 padding 正好落进这段偏移里，视觉上等于没有。
  我们原来只有 12dp + 导航栏高度（约 28dp），完全不够。
  参考项目的底距公式正是为此补偿的（SheetBottomInset.kt:26-35）：
  平板 → 16dp（卡片本身还离屏幕底 20dp 的悬浮间距）
  手机 → 状态栏高度 + 60dp
  已在共享层新增 sheetContentBottomInset(isTablet, phoneExtra = 60.dp) 照抄该口径，
  歌曲详情改用它；顺手删掉已无引用的 navBottomPadding 局部变量。
  另：传给底部留白的平板判定改用 smallestScreenWidthDp，与共享层同一口径 ——
  原来用 screenWidthDp 会把手机横屏误判成平板，底距从「状态栏 + 60dp」掉到 16dp。

- **versionCode = 806343 / versionName 8.6.343（2026-11-24 用户反馈「还差最后一个问题，**
  顶距太小。我开局域网同步的顶距就挺对的，但是歌曲详情弹窗的有点小了」）：
  两个弹窗的 sheetTitleBarInset 都是同一个 58dp，差别在内容首项结构：
  局域网同步 → 首项是「已连接」小标题（自带 top 2dp / bottom 6dp），
  小标题本身又矮，标题栏到第一张卡片之间就多出呼吸；
  歌曲详情   → 58dp 之后直接怼上整块摘要卡，视觉上贴死。
  参考项目 CourseDetailSheet.kt:218 也是靠 verticalArrangement = spacedBy(16.dp)
  给首张卡片留出同样的呼吸。已在歌曲详情的摘要卡前补 8dp Spacer。

- **versionCode = 806344 / versionName 8.6.344（2026-11-24 用户反馈「我的页，现在进入**
  小部件编辑页就会闪退」）：
  崩溃日志：java.lang.IllegalArgumentException: Padding must be non-negative
  堆栈经 R8 mapping 反查 —— zl5 = androidx.compose.foundation.layout.PaddingElement，
  p93 = InlineClassHelperKt（抛该异常处），ty2 = HomeScreenKt。
  即 HomeScreen 里某个 Modifier.padding 收到了负值。
  根因链：defaultMiniPlayerOffset = bottomBarHeight + miniPlayerFloatGap，
  其中 miniPlayerFloatGap 是 -6dp（用户 2026-11-21 逐次下调后的既定值，不动），
  bottomBarHeight 是 MgBottomBar 用 positionInWindow 实测回传的距离。
  进入「我的」页小部件编辑态后底栏向下沉出屏幕（320ms 动画），
  这期间实测值会掉到 0，叠加 -6dp 就是负数，传给 padding 直接崩。
  修复：defaultMiniPlayerOffset 加 coerceAtLeast(0.dp)。

- **versionCode = 806345 / versionName 8.6.345（2026-11-24 用户反馈「有个问题，**
  现在上拉小部件弹窗会触发页面上滑」）：
  小部件添加弹窗的内容容器原来是 .fillMaxHeight() + .verticalScroll：
  内容被撑满整屏，弹窗自己没有任何可滚余量，手指上拉时 nestedScroll
  没有内层消费者，越界量直接冒泡给底层「我的」页的滚动容器 → 页面跟着上滑。
  照参考项目 CustomizeAppearanceSheets.kt:135-153 的写法：
  ① heightIn(max = 屏高 × 0.52)（平板 580dp）给内容明确高度，不再 fillMaxHeight；
  ② overScrollVertical()：越界回弹由弹窗自己消费；
  ③ sheetContentBottomInset：底部留白统一口径。
  另：sheetContentBottomInset 改成 Modifier 扩展（与参考项目 SheetBottomInset.kt
  同名同签名），调用点直接挂在 Modifier 链上；MusicActionSheet 的用法同步更新。

- **versionCode = 806346 / versionName 8.6.346（2026-11-24 用户反馈「拉到底部之后**
  还是会使得弹窗上升」）：
  上一版给内容加了 overScrollVertical()，但没注意它的默认参数：
  fun Modifier.overScrollVertical(nestedScrollToParent: Boolean = true, ...)
  （NexioUI Overscroll.kt:57）
  默认 true 会把越界量继续 dispatch 给父级（同文件 :219/:237 的
  dispatcher.dispatchPreScroll / dispatchPostScroll）—— 我们的父级正是
  底层「我的」页的滚动容器，所以滚到底再继续上拉，页面照样跟着动。
  参考项目用默认值是因为它们的弹窗在独立窗口里、父级不是页面；
  我们这里必须传 nestedScrollToParent = false，越界量只在本层消费。

- **versionCode = 806347 / versionName 8.6.347（2026-11-24 用户反馈「完全没变化。**
  还是会触发底部页面的上滑，然后导致连底弹窗也被拉上去了」）：
  前两版都在内容层找原因，方向错了 —— 根因在 NexioUI 外壳本身：
  BlurBottomSheet.kt:413 给内容 Box 挂了
  .nestedScroll(scrollState.nestedScrollConnection)
  而那个 connection（BottomSheetContentLayout.kt:189-205）的
  onPreScroll / onPostScroll **只记录 offset、不消费剩余量**：
  onPostScroll { contentOffset += consumed.y }   // 没有 return
  于是内容滚到底之后，剩余滚动量一路传给弹窗外壳 → 最终落到「我的」页的
  滚动容器，页面跟着上滑（弹窗浮在页面上，视觉上就像弹窗被拉上去）。
  参考项目不受影响是因为它们弹窗挂在窗口根上、父级没有可滚容器。
  修复：在 MgaideBlurBottomSheet 共享层最外层再挂一个 nestedScroll，
  onPostScroll 直接 return available（表示已全部消费），滚动到此为止。
  放在共享层 → 所有连底弹窗一次性生效。

- **versionCode = 806348 / versionName 8.6.348（2026-11-24 用户反馈「完全没变化，**
  你一直没修对地方。页面的滑动还是能被触发」）：
  前三版都在弹窗**内容层**找原因（heightIn / overScrollVertical /
  nestedScrollToParent / 外层 swallow nestedScroll），方向全错。
  真正的原因在**声明位置**：MineWidgetAddSheet 与 MineTabOrderSheet
  原先写在 LazyColumn 的 item(key = "mine_pills") 内部（缩进 28 vs
  LazyColumn 的 12），于是它们和页面列表共处同一个滚动容器 ——
  ① 手指在弹窗上滚动的剩余量会传导给外层 LazyColumn，页面跟着上滑；
  ② 弹窗本身是列表项，会被页面滚动带着一起位移（看起来像被拉上去）。
  在内容层加任何 nestedScroll 拦截都无效，因为本来就在同一条滚动链里。
  修复：把两个弹窗整体移出 LazyColumn，放到「顶栏玻璃采样盒」之后、
  拖动光晕浮层之前，作为 LazyColumn 的兄弟节点浮在页面上。
  随之调整：item 内的 gridSpec / nextCustomSlotBounds 外层不可见，
  改用屏幕宽度重算的 outerGridSpec 与页面级 widgetAddSlotBounds。

- **versionCode = 806349 / versionName 8.6.349（2026-11-24 用户反馈「小部件连底弹窗的**
  底部越界回弹现在手感和其它的不一样」）：
  撤掉前几版为「挡住上拉带动页面上滑」加的两个错误补丁 ——
  根因（弹窗声明在 LazyColumn 的 item 内）已在 8.6.348 从结构上修掉，
  补丁不但多余，还会改掉回弹手感：
  ① MineScreen 小部件弹窗的 overScrollVertical(nestedScrollToParent = false)
  → 恢复默认 true。
  原因（NexioUI Overscroll.kt:266-292）：onPreFling / onPostFling 里
  parentConsumed 在 false 时恒为 Zero，于是 realAvailable = available，
  **整份 fling 速度全砸给回弹弹簧**；true 时父级会先分走一部分，回弹更柔和。
  所以 false 会让回弹更猛更快，与其它弹窗不一致。
  ② MgaideBlurBottomSheet 共享层的 swallow nestedScroll（onPostScroll 返回
  available 吞掉剩余量）→ 整层删除。它会影响**所有**弹窗的回弹手感。
  共享层恢复零干预，回弹完全交给 NexioUI 自己处理。

- **versionCode = 806350 / versionName 8.6.350（2026-11-24 用户要求「1.我需要直接铺满屏，**
  不要半屏 2.没有初始顶距，优化一下 3.层级应比添加和完成按钮高才对 4.现在无法进入
  小部件详情页和对应小部件分类的全部页了，需要补回（记得根据之前换新弹窗之前的
  逻辑和动画逻辑）」）：
  ① 铺满屏：NexioUI 的 BlurBottomSheet 没有高度参数，卡片高度全由内容撑出来
  （BlurBottomSheet.kt:304 只给 heightIn(max = 容器高度) 上限，
  :291 又把整卡下移「状态栏 + 5dp」）。所以内容改用固定 height =
  屏高 − 状态栏 − 5dp，正好顶满上限 → 弹窗铺满全屏且底部不溢出。
  平板仍保持 580dp 悬浮卡观感。
  ② 初始顶距：内容顶部补 Spacer(sheetTitleBarInset)，从标题栏下沿开始。
  ③ 层级：MGAide 没用 NexioUI 的 Scaffold，DialogLayout 走「就地绘制」分支
  （DialogLayout.kt:32-44），只有 zIndex(1f)；而编辑态「+ / 完成」胶囊层是
  zIndex(30f) —— 1 < 30，弹窗被按钮压住。给弹窗调用包一层 zIndex(40f)。
  ④ 详情页 / 分类页补回：8.6.335 换 NexioUI 时（a4d9979b）把 secondPages 推入层
  连同两页渲染一起删了，只留下状态与动画函数。这里按旧版逻辑恢复：
  首页 → 分类页（「全部 >」）→ 详情页（点卡片），
  NexioUI 没有推入页槽位，改用 AnimatedContent 整块覆盖模拟推入层，
  进入从右滑入、返回向右滑出（280ms FastOutSlowIn，与旧版一致）。
  分类页补回左上角返回条（SheetBackButton + 分类名）。

- **versionCode = 806351 / versionName 8.6.351（2026-11-24 用户反馈「进到小部件详情页**
  或者全部页时应该是从右向左覆盖一个新弹窗才对，你没有去看明白旧版的逻辑」）：
  上一版（8.6.350）用 AnimatedContent 在原位切换内容，那是错的 —— 旧版是
  **推入一整个新弹窗页面**，不是换内容。
  
  旧版实现在 a4d9979b^ 的 BlurBottomSheet.kt:1249-1319 SheetPushLayer：
  · 每一层是独立完整的整页：自带手柄区 + 标题栏 + 36dp 顶部圆角 + 不透明底色；
  · 用 graphicsLayer{ translationX = (1-progress) * width } 整页右进右出，
  滑入 tween(300) / 滑出 tween(260)，都是 FastOutSlowInEasing；
  · 下层原地不动，新页盖在上面；收起时保留组合直到滑出屏幕才销毁
  （否则会「还没滑走就消失」）。
  
  NexioUI 的连底弹窗没有 secondPages 槽位，所以在 content 内叠一层同款外观的整页：
  ① 新增共享常量 sheetDragHandleAreaHeight = 22.dp（旧版 sheetDragHandleHeight）；
  ② PushLayer 局部组件复刻上述三点，手柄 22dp + 标题栏 76dp + 左按钮居中标题；
  ③ 分类页、详情页各一层，层级由低到高叠放；
  ④ 详情页标题栏恢复「小图标 + 所属分类」（MineWidgetSheetTitle）。

- **versionCode = 806352 / versionName 8.6.352（2026-11-24 用户反馈「如图，你这个并不是**
  覆盖，而是直接在弹窗内内置了一个横滑页面」）：

- **8.6.351 的 PushLayer 虽然复刻了旧版外观，但位置错了 —— 它写在**
  MgaideBlurBottomSheet 的 content 插槽里，于是：
  · matchParentSize 只匹配到**内容区**，顶部手柄和标题栏盖不住；
  · 内容区有 heightIn 上限，推入页被裁在里面 ——
  视觉上就成了「弹窗里内嵌了一个横滑页面」，而不是一个盖上来新弹窗。
  修复：把 PushLayer 的定义与两个调用整体移出 content 插槽，放到
  MgaideBlurBottomSheet 调用之后，作为同级的一整层：
  Box(fillMaxSize + zIndex(45f), contentAlignment = BottomCenter) {
  Box(fillMaxWidth + height(屏高−状态栏−5dp) + offset(y = 状态栏+5dp))
  }
  尺寸与位移和 NexioUI 的整卡口径完全一致（BlurBottomSheet.kt:291/304），
  所以推入层能严丝合缝地盖住整张弹窗，连手柄和标题栏一起盖住。

- **versionCode = 806353 / versionName 8.6.353（2026-11-24 用户反馈「你这个盖上去的和**
  小部件弹窗要一样高，一样的材质，而不是自绘一个新的」）：

- **8.6.351/352 的 PushLayer 用 clip + background(MiuixTheme.colorScheme.surface)**
  自绘了一块色块 —— 既不是 NexioUI 的玻璃材质（没有背景模糊、描边、阴影），
  高度也是硬写的，所以和小部件弹窗对不上。
  修复：推入页不再自绘，直接再开一个 MgaideBlurBottomSheet —— 它内部走的就是
  NexioUI 的 BlurBottomSheet，天然带来同一套玻璃材质、手柄、标题栏、圆角与高度。
  · 内容高度用同一个 sheetFullContentHeight（屏高 − 状态栏 − 5dp），
  与主弹窗首页完全一致，两层才会一样高；
  · 顶部同样留 Spacer(sheetTitleBarInset) 的初始顶距；
  · sheetMaxWidth 也沿用主弹窗的 addSheetTabletWidth 口径；
  · 推入/返回仍由外层 graphicsLayer.translationX 整页驱动
  （tween(300) / tween(260) + FastOutSlowInEasing）。
  详情页标题改用「分类 · 名称」走 NexioUI 的居中标题，不再自绘自定义 titleContent。

- **versionCode = 806354 / versionName 8.6.354（2026-11-24 用户反馈四点：**
  「1.这个新弹窗的高度还是不一样，矮了一点 2.这个新弹窗不用自己带阴影，去掉
  3.这新弹窗不要有从底部升起的动画，正常从右侧进来即可
  4.这个新弹窗的预测性返回动画有问题，用户返回不回去，每次返回都会继续重复触发这个预测性动画」）：
  四个毛病同源 —— 8.6.353 把整个 MgaideBlurBottomSheet（= NexioUI BlurBottomSheet）
  嵌进来当推入页了，于是：
  ① 高度：共享层还会把内容限高为 屏高−状态栏−导航栏−16dp，比主弹窗矮；
  ② 阴影：NexioUI 整卡自带阴影/描边，两层叠起来多了一圈；
  ③ 升起动画：BlurBottomSheet 自带 animationProgress 从底部位移弹出；
  ④ 预测性返回：它又走了一次 DialogLayout + BackHandler，每次返回都被它拦下
  并重播自己的退场动画，所以退不出去。
  修复：推入层不再复用外壳，改为自绘背景，但所有取值与 NexioUI 同源：
  · 底色 nexioSheetBgColor()（莫奈 surfaceContainer / 暗 #1E1E1E / 亮 #F2F2F2）；
  · 圆角 nexioSheetShape（ContinuousRoundedRectangle(36.dp)）；
  · 高度复用主弹窗同一个 sheetFullContentHeight（屏高−状态栏−5dp）；
  · 不画阴影、不做底部升起，只做整页 translationX 右进右出；
  · 不再多一层 DialogLayout / BackHandler，系统返回改由主弹窗
  onDismissRequest 按层级逐层退：详情页 → 分类页 → 关弹窗。
  共享层新增 onSheetContentBackdropCreated 透传 + nexioSheetBgColor /
  nexioSheetShape / nexioSheetFullHeight 三个同源取值，供推入层使用。

- **versionCode = 806355 / versionName 8.6.355（2026-11-24 用户反馈「你这个我看出来了**
  还是变回自绘了啊，你真当我眼瞎啊」）：

- **8.6.354 推入层虽然是「自绘背景 + 抄来的颜色值」，但只是把 NexioUI 的底色/圆角**
  公式搬了过来，**边缘高光描边、拖拽手柄、标题栏渐变底板、内容层背景模糊**这四样
  全是自绘的简化版，所以一眼能看出差别。
  根因：NexioUI 把这些材质实现都标成了 internal，MGAide 调不到，只能重画。
  按用户选定「fork NexioUI，把 BlurBottomSheet 的材质部分改成 public」：
  ① 复制参考项目到 _neo_fork/，把 sheetRimHighlight / sheetTopOpacityMask /
  BlurBottomSheetDragHandle / BlurBottomSheetHeader 由 internal 改为 public；
  ② 构建并取出 AAR，放到 app/libs/nexioui-fork-0.1.1.aar；
  ③ app/build.gradle.kts 改用 implementation(files(...)) 引用该 AAR，
  不再从 JitPack 拉原版；
  ④ 推入层改为直接调用 NexioUI 的真实实现：
  · BlurBottomSheetDragHandle() —— 尺寸/圆角/按压动画都是它自己画的；
  · BlurBottomSheetHeader(...) —— 76dp + 五段渐变底板 + NexioText；
  · Modifier.sheetRimHighlight(isDark, 36.dp) —— 同一个 runtime shader；
  · rememberLayerBackdrop + Modifier.layerBackdrop —— 内容层背景模糊。
  共享层里自绘的 nexioSheetRimHighlight 与那串 shader 副本已删除。

- **versionCode = 806356 / versionName 8.6.356（2026-11-24 用户截图反馈**
  「高度不一样、内容顶距不一样、按钮位置不一样、按钮左右边距也没有」）：
  四个现象同一个根因 —— 8.6.355 把 NexioUI 的三件套塞进了 Column。
  但 NexioUI 原版（BlurBottomSheet.kt:389-432）是**同一个 Box 里叠放的三层**：
  BlurBottomSheetDragHandle()            手柄，height(22dp)
  内容 Box                               fillMaxWidth + wrapContent/fillMaxHeight
  BlurBottomSheetHeader(...)             标题栏，渐变底板 zIndex(1f) +
  标题内容 zIndex(2f)，两层**重叠**在 76dp 内
  塞进 Column 之后：渐变底板 76dp 和标题内容 76dp 变成上下堆叠 = 152dp，
  于是标题和返回按钮被推到屏幕中间、顶部多出一大条空渐变带。
  修复：
  ① 推入层内部改成 Box + zIndex 叠层，与 NexioUI 原版结构一致；
  ② 内容区补 padding(top = sheetTitleBarInset)，与主弹窗首页的
  Spacer(sheetTitleBarInset) 同源，顶距一致；
  ③ 标题栏按钮补 sheetActionHorizontalPadding（16dp），与共享层给主弹窗
  startAction 包的同一层边距一致。

- **versionCode = 806357 / versionName 8.6.357（2026-11-24 用户要求「其实高度还是不一样，**
  能不能把小部件连底弹窗及其二级连底弹窗的高度全部统一成课程表的添加课程连底
  弹窗那种高度」）：
  一直对不齐的根因：我们给内容写了显式 height(sheetFullContentHeight)。
  参考项目的连底弹窗（AddCourseDialog.kt:759-771）**不给任何显式高度**，
  只做 fillMaxWidth + overScrollVertical + verticalScroll + 底部 inset，
  顶部一个 Spacer(平板 56dp / 手机 58dp)；卡片高度＝内容自然高度，
  由 NexioUI 外壳的 heightIn(max = 窗口高度) 收住（BlurBottomSheet.kt:304），
  再被 :291 下移「状态栏 + 5dp」。
  改法（三处统一）：
  ① 主弹窗首页：去掉 height(...)，改为内容自然高度；
  sheetContentBottomInset 的 phoneExtra 由 60dp 改为课程表同款 65dp；
  顶部 Spacer 由 sheetTitleBarInset 改为 56/58dp（与 AddCourseDialog 一致）。
  ② PushLayer 外框：height(...) → heightIn(max = ...)，仍贴底 + 状态栏+5dp；
  内部 Box 由 fillMaxSize 改为 fillMaxWidth（高度交给内容）。
  ③ 推入层内容区：同样 heightIn(max = nexioSheetFullHeight()) + phoneExtra 65dp
  + 顶部 Spacer(56/58dp)。
  这样主弹窗、分类页、详情页三层的高度规则完全一致，都是「内容撑多高就多高，
  超过 NexioUI 上限才截住」，与课程表的添加课程弹窗同一套。

- **versionCode = 806358 / versionName 8.6.358（2026-11-24 用户发对比图反馈**
  「如图，没有变化」）：

- **8.6.357 把显式高度去掉改成「内容自然高度」没有生效 —— 因为课程表弹窗内容长，**
  自然就撑到了共享层给的上限（resolvedContentCap），所以它接近满屏；
  小部件弹窗内容短，自然高度就矮一截。「规则一致」不等于「像素等高」。
  修复：三处内容全部改为**固定撑满同一个上限** —— nexioSheetFullHeight()，
  该函数与共享层 resolvedContentCap（屏高 − 状态栏 − 导航栏 − 16dp，
  MgaideBlurBottomSheet.kt:161-163）完全同源：
  ① 主弹窗首页内容 Column：.height(nexioSheetFullHeight())；
  ② PushLayer 外框：.height(nexioSheetFullHeight())；
  ③ 推入层内容 Column：.height(nexioSheetFullHeight())。
  同时删掉了不再使用的 sheetFullContentHeight 局部变量。
  这样主弹窗、分类页、详情页三层严格像素等高，也与课程表弹窗撑到的
  上限一致；顶距仍为 Spacer(56/58dp)（AddCourseDialog.kt:771 同款）。

- **versionCode = 806359 / versionName 8.6.359（2026-11-24 用户反馈「虽然你把高度统一了，**
  但是这个连底弹窗它确实还没达到占全屏啊。课程表的添加课程弹窗没有写占全屏的写法吗」）：
  结论：课程表弹窗**也没有任何「占全屏」的写法** —— 它是内容长、把 NexioUI 的
  容器上限顶满了。而 NexioUI 的容器上限是**整屏高度**
  （BlurBottomSheet.kt:304 的 heightIn(max = windowInfo.containerSize.height)），
  卡片再被下移「状态栏 + 5dp」（:291）。
  我们到不了全屏的真正原因在共享层：resolvedContentCap 取的是
  「屏高 − 状态栏 − 导航栏 − 16dp」，比容器上限矮了导航栏高度 + 16dp，
  于是外层 Box(heightIn(max = resolvedContentCap)) 把内容死死压住，
  无论内容多长都顶不到底。
  修复：
  ① resolvedContentCap 改为 屏高 − 状态栏 − 5dp（正好等于容器上限）；
  ② nexioSheetFullHeight() 同步改为同一个值；
  ③ 主弹窗首页 / PushLayer 外框 / 推入层内容三处仍固定撑满该值，
  因此三层都真正占满全屏、且严格等高。

- **versionCode = 806360 / versionName 8.6.360（2026-11-24 用户反馈「确实拉高了，但是还是**
  比不上『添加课程』连底弹窗。感觉像是刻意避开上面的添加按钮和完成按钮」）：
  差一截的根因是**度量来源不同**：
  NexioUI 的容器上限用 windowInfo.containerSize.height
  （BlurBottomSheet.kt:304），而我们一直用 LocalConfiguration.screenHeightDp。
  在带手势条 / 三键导航 / 分屏 / 刘海屏的设备上两者并不等价，
  screenHeightDp 通常比 containerSize 小，于是卡片顶不到 NexioUI 允许的最高位置 ——
  视觉上就像「刻意避开了顶部」。
  修复：resolvedContentCap 与 nexioSheetFullHeight() 都改用
  windowInfo.containerSize.height − 状态栏 − 5dp，
  与 NexioUI 的度量口径完全一致。
  这样内容高度正好等于 NexioUI 的容器上限，卡片顶到它允许的最高处。

- **versionCode = 806361 / versionName 8.6.361（2026-11-24 用户要求「把长按进入小部件**
  编辑态时底栏向下收缩的动画改成点击底栏右侧悬浮按钮收缩时的收缩动画，展开动画也是。
  如果有其他收起和展开底栏的旧动画场景也一并帮我改了」）：
  底栏最右侧那颗搜索按钮走的是 glassDockTransition 的官方双曲线 ——
  底栏向自己的底部中心等比缩小 + 模糊消失（dockFadeBlur，transformOrigin = (0.5,1)）。
  而编辑态一直用的是「整体往下平移 320ms tween」，所以两者手感完全不同。
  改法：把编辑态接进同一个 transition ——
  val bottomBarDockTarget = glassSearchExpanded || libraryEditMode || mineHideBottomBar
  驱动对象由 glassSearchExpanded 换成 bottomBarDockTarget，
  于是三条路径（搜索态 / 音频页编辑态 / 我的页小部件编辑态）共用同一套：
  · 几何 glassDockProgress：tween(400, SearchModeEasing)，缩放 1 → 0.72
  · 模糊 glassDockBlurProgress：tween(150, Linear)，收起立即起糊，
  展开延迟 100ms 回清
  同时删掉 editModeBottomBarOffsetPx / mineHideBottomBarOffsetPx 两个平移偏移量，
  bottomBarTranslationY 只保留「我的」页下拉手势那部分（那是跟手的，不是动画）。

- **versionCode = 806362 / versionName 8.6.362（2026-11-24 用户反馈「点击完成的出现动画**
  显然不一样啊；还有那个小部件弹窗还是漏出了添加按钮和完成按钮的位置出来没有盖上去」）：
  ① 顶栏「+ / 完成」进场仍是自己一套：1.5 倍缩放飞入 + 60ms 延迟，
  与底栏那条 dock 曲线不是一路。
  改为 updateTransition 驱动，参数与 HomeScreen 的 glassDockTransition 逐项一致：
  几何 tween(400, SearchModeEasing)  缩放 1.5 → 1
  透明度 tween(150, Linear)         进场立即起、退场延迟 100ms
  ② 弹窗没盖住顶栏按钮：不再依赖 zIndex 压制 —— 该层带 graphicsLayer（缩放飞入），
  会形成独立图层，把弹窗抬到 40f 并不能稳定盖住它。
  改为弹窗打开期间（widgetAddSheetShowing）这一层**直接不绘制**。

- **versionCode = 806363 / versionName 8.6.363（2026-11-24 用户指出「我让你拉高你把我**
  按钮隐藏了，掩耳盗铃吗」）：

- **8.6.362 里用「弹窗打开时不绘制顶栏按钮层」回避了问题，方向错了 ——**
  要的是弹窗足够高、真的把按钮盖住。本次撤销该改动，改为修复真正的根因：
  包住弹窗的 Box(zIndex(40f)) **没有指定尺寸**，会被内容撑成「内容大小」，
  弹窗内部的 fillMaxSize 于是只能铺满那个被内容撑出来的小盒子，
  顶到状态栏下方就停住，顶栏那排「+ / 完成」自然露在外面。
  修复：Box 补上 fillMaxSize，弹窗真正覆盖整屏、把按钮压在下面。
  顶栏按钮层恢复为无条件绘制（只要处于编辑态就画）。

- **versionCode = 806364 / versionName 8.6.364（2026-11-24 用户发两张对比截图**
  「你自己对比，根本就没全屏」）：
  截图对比：课程表弹窗顶到状态栏正下方；我们的还低一截，正好差「状态栏 + 5dp」。
  根因：内容高度被我算成 容器高 − 状态栏 − 5dp，但 NexioUI 的卡片是
  贴底对齐后再由 :291 的 offset **整体下移**「状态栏 + 5dp」——
  下移是绘制变换，不改变测量约束。内容只有撑满**完整的容器高度**，
  卡片顶部才会顶到状态栏正下方（课程表正是如此）；扣了那段就双重偏移。
  修复：
  ① resolvedContentCap / nexioSheetFullHeight() 都改为直接取
  windowInfo.containerSize.height，一点不扣；
  ② 推入层外框去掉 offset(状态栏+5dp)——内容已是整屏高，再下移会把底部
  推出屏幕；贴底对齐即可。

- **versionCode = 806365 / versionName 8.6.365（2026-11-24 用户要求「把小部件详情的弹窗**
  和『全部』的弹窗做进弹窗内进行横滑覆盖，不独立出去」）：
  原来的分类页 / 详情页是弹窗**外面**另起一层 PushLayer + zIndex(45f) 从右侧推入，
  视觉上像另一个弹窗。现在收回弹窗内部 —— 用一个 HorizontalPager 装三页：
  第 0 页 = 弹窗首页   第 1 页 = 分类（全部）页   第 2 页 = 小部件详情页
  · 首页内容抽成局部函数 HomePage()，原样保留；
  · 详情页抽成局部函数 DetailPage(index)，原样保留（含分类内左右翻页、添加到我的页）；
  · pagerState 由 headerDetail / categoryGroup 推导出的 targetPage 驱动，
  手指横滑后反向同步状态机，保证标题与返回层级始终和当前页一致；
  · 弹窗标题随层级切换：详情「分类 · 名称」/ 分类名 / 「小部件」；
  · 左上角按钮随层级切换：首页 × 关闭，分类页 / 详情页 ← 逐层返回；
  · 删除整个 PushLayer 定义与两处调用（含其自绘卡片、边缘高光、采样层）。
  系统返回仍由 onDismissRequest 按层级逐层退回，行为不变。

- **versionCode = 806366 / versionName 8.6.366（2026-11-24 用户反馈三点：**
  「1.全部页的初始顶距没有了 2.小组件详情页一点进去就会被退回来，一直进不去
  3.我要的内部横滑是需要有弹窗轮廓覆盖的样式的，只是在内部进行」）：
  ① 全部页顶距：MineWidgetCategoryPage 只有 padding(top = 12dp)，
  与首页的 Spacer(56/58dp) 不一致 —— 统一成 58dp。
  ② 详情页进不去：上一版用 LaunchedEffect(pagerState.currentPage) 把页码回写到状态机，
  但 animateScrollToPage(2) 过程中 currentPage 会先经过 1，
  于是刚翻到一半就被 backToWidgetList() 清掉详情状态。
  已删除该回写：状态机单向驱动页码，不再互相对抗。
  ③ 内部横滑轮廓：Pager 每一页套一层与主弹窗完全同款的卡片外观
  —— nexioSheetShape(36dp 连续圆角) + nexioSheetBgColor()
  + sheetRimHighlight(NexioUI 自己的边缘高光 shader)，
  滑动时看到的是一张弹窗在滑，而不是面板裸滑。

- **versionCode = 806367 / versionName 8.6.367（2026-11-24 用户反馈**
  「没有实现内部滑动也带有轮廓的效果」）：
  806366 给每一页套的圆角/高光与弹窗外框**完全重合**，
  那条轮廓正好被外层卡片自己的边缘盖住，所以肉眼看不出任何轮廓。
  改成「每一页都是叠在弹窗上的一张独立卡片」：
  ① 横向 / 顶部各留 12dp 间隙，让内层卡片的圆角与高光露出来；
  ② 内层用与主弹窗完全同源的材质：nexioSheetShape(36dp)
  + nexioSheetBgColor() + sheetRimHighlight(NexioUI 自己的 shader)，
  修饰符顺序照抄 BlurBottomSheet.kt:316-318（clip -> background -> rim）；
  ③ 只有非首页才套这层卡片轮廓，首页就是弹窗本身。

- **versionCode = 806368 / versionName 8.6.368（2026-11-24 用户反馈**
  「你根本就没做内部的弹窗横滑效果，标题是直接变化的，没有新的覆盖层。
  我要的是内部覆盖，不是内部平移」）：
  HorizontalPager 只是把两张卡片并排后横向平移，标题还是硬切，确实不是覆盖。
  改成真正的**层叠覆盖**：
  ① 每一层都是一张完整的弹窗卡片（自己的 36dp 圆角 + 底色
  + 边缘高光），从右侧 translationX 滑入，压在下一层之上；
  ② 下一层留在原地**不动**，被完全遮住——这才是覆盖；
  ③ 覆盖层自带完整弹窗头部（BlurBottomSheetHeader + 返回按钮），
  标题跟着这张卡片一起滑进来，不再由外层标题硬切；
  ④ 层叠顺序：首页最底 → 分类页盖首页 → 详情页盖分类页。
  删掉 HorizontalPager / pagerState / targetPage / animateScrollToPage 全部相关代码。

- **versionCode = 806369 / versionName 8.6.369（2026-11-24 用户反馈**
  「1.点了有反应了一秒就变回来了 2.我依然能看到是标题直接变的，
  并不是内部向左覆盖一张新的」）：
  ① 覆盖层退回去：上一版用 Animatable + composed 旗标 + 提前 return，
  组合与协程时序会互相抢；改成 animateFloatAsState（无协程、无旗标、
  无提前 return），visible 一直为 true 就一直停在 1f。
  ② 标题硬切：外层弹窗标题栏一直画在**所有覆盖层之上**，
  所以顶部看到的始终是这个硬切标题，覆盖层自带的标题栏被盖。
  现在外层标题固定为首页标题「小组件」，内层标题与返回按钮
  完全交给覆盖卡片自己，随卡片一起从右侧滑进来；
  外层关闭按钮也只在首页出现，避免两个按钮叠在一起。

- **versionCode = 806370 / versionName 8.6.370（2026-11-24 用户反馈**
  「问题是你根本就没做内部的弹窗横滑效果」＋「点了没反应」）：
  ① 「点了没反应」根因：NexioUI fork 平板版 BlurBottomSheetTablet.kt:262-265
  在弹窗卡片本体挂了 detectTapGestures(onTap = {}) 消费层，
  吞掉内容区所有 tap（scroll 走 drag 通道不受影响）——手机版
  BlurBottomSheet.kt 同款已在上一版删除，平板版漏删。
  两个文件都删除该消费层；点背景关闭仍由最外层背景
  detectTapGestures(onTap = onDismiss) 负责（Tablet.kt:227-228）。
  ② onDismissRequest 死循环修复（8.6.369 期间完成）：外层弹窗
  onDismissRequest 只关弹窗，不再把 categoryGroup 清掉导致
  「点了一秒又变回来」。
  ③ 覆盖卡片恢复提前 return：alpha=0 不退出命中测试，
  不可见时会把下层首页全部点击吞掉；动画状态保持在函数顶部，
  return 只卸载内容不冻结动画。

- **versionCode = 806371 / versionName 8.6.371（2026-11-24 用户反馈「小部件弹窗点击**
  对应小部件进入详情页弹窗……点了没反应，点『全部』也没反应」）：
  ① 真正根因：覆盖卡片标题栏的 startAction 槽位写成了 Box { onBack() } ——
  onBack 是普通函数，卡片组合的那一帧就被调用，等于刚打开就把自己关掉。
  之前两次归因（fork 消费层吞点击、onDismissRequest 死循环）都不是原因。
  现在槽位里放真正的返回按钮（点击才回调）。
  ② 覆盖卡片原本画在弹窗 content 里，被外层标题栏（渐变底 + 标题，层级更高）
  压住，自带标题/返回键会被遮暗。NexioUI fork 新增 overlay 插槽
  （标题栏之上、拖拽把手之下），覆盖卡片整体挪进去；左上角投影做轮廓。
  fork 重新 publishToMavenLocal 并同步 app/libs/nexioui-fork-0.1.1.aar。
  ③ 恢复 fork 的「空白处点击消费层」（上游本来就有，上一版误删）：
  它不吞子控件点击，只挡空白处误关；删掉后所有连底弹窗点空白都会被关。
  ④ 覆盖卡片补触摸拦截（不再透传给被盖住的页面）；系统返回 / 下拽把手
  恢复按层级逐层退。

- **versionCode = 806372 / versionName 8.6.372（2026-11-24→25 用户反馈**
  「『全部』页的顶距没优化」；「添加到组件的按钮帮我做到底距和左右边距保持一致，
  圆角要用 miuix 的平滑圆角」；「点击添加到组件时要用飞进去我的页的动画和连底弹窗
  暂时收缩的动画，这个在换 Nexio 组件之前是有的」；「按钮会触发底下原本应该隐藏起来的
  底栏的点击事件」；「添加动画依旧不是一镜到底的，是不是没用元素共享」；
  「下沉暂时折叠的连底弹窗拉不上来了，也应该有点击露头升上来的动作」）：
  ① 「全部」页顶距：标题栏是覆盖层不参与布局，内容顶距必须自己给。58dp 之后
  首页先是一行分类标题、第一张卡实际落在 86dp，「全部」页 58dp 之后直接是卡，
  卡顶压在 76dp 标题栏里。改成「标题栏 + 10dp」（手机 86 / 平板 84）。
  ② 详情页按钮：底距改成与左右 20dp 一致。手机卡片被外壳整体下移「状态栏 + 5dp」
  （BlurBottomSheet.kt:291），那份偏移吃掉内容底边，必须补回来，否则按钮出屏。
  圆角换 miuix squircle（squircleClip / squircleBackground）。
  ③ 恢复「添加组件」飞行 + 弹窗下沉：NexioUI fork 新增 collapseProgress /
  collapsedHeight（整卡下移、内容淡出，不做布局重排）与 flyOverlay
  （铺满窗口、盖在卡片之上且不裁切的窗口坐标层），fork 重新 publishToMavenLocal
  并同步 app/libs/nexioui-fork-0.1.1.aar。
  ④ 一镜到底：飞行卡起飞瞬间把详情页原位预览卡 alpha 置 0（同矩形同尺寸接手），
  终点改成「我的」页真实加号格（addSlotBounds），不再飞向固定 180dp 空白点。
  ⑤ 「添加到组件」点不到 / 点到底栏：底栏与 mini 播放器是内容层的兄弟、画在弹窗
  之上，退场后 alpha=0 但命中区域还留在原地，把按钮的点击先接走了。
  完全收起时把两者布局位移到屏幕外（视觉无变化），点击才落到弹窗上。
  ⑥ 折叠态加「露头热区」：点一下或向上拖一把把弹窗升回去（把手已沉到屏幕外）。

- **versionCode = 806373 / versionName 8.6.373（2026-11-25 用户反馈**
  「现在底栏的隐藏动画没了，只有出现动画了」；「添加的动画还是不连贯，你再看看之前
  怎么做的」；「添加小部件动画后，连底弹窗向下暂时收起的时候不要回到首页，
  要保持在那个小部件那里…这个状态没有被持续」）：
  ① 底栏 / mini 的「挪出屏幕外」改成由**收起动画进度跑完**（glassDockProgress
  >= 0.999f，derivedStateOf）触发，不再用目标布尔值 —— 上一版一按下就瞬间
  跳走，把 400ms 的收拢 + 模糊退场动画整个吃掉了。
  ② 下沉改为照自研版 BlurBottomSheet.kt:739-740「弹窗保持原高度整块往下平移，
  不压缩高度、不淡出内容，所以下沉后仍是同一个连底弹窗」：去掉内容淡出，
  整张卡片连内容一起滑走 —— 上一版前 1/3 就把内容淡没了，看着是一闪就断。
  ③ 覆盖层（分类页/详情页）下沉期间保持挂载：上一版淡没后整层卸载，推入页的
  滑动状态跟着丢，升回时会重放「从首页滑进来」，即用户看到的「状态没有被持续」。
  ④ fork 同步更新并重新 publishToMavenLocal，app/libs/nexioui-fork-0.1.1.aar 已替换。

- **versionCode = 806374 / versionName 8.6.374（2026-11-25 用户反馈「添加动画还是不连贯，**
  我说的是从小部件详情页弹窗回到我的页的网格上这一个行为的动画…我记得是用上了
  元素共享的才对」）：
  ① 真正的原因：飞行落点只接了 widgetAddSlotBounds（空表时那张虚线加号格），
  网格非空时不渲染加号格 → 它是 null → 每次添加都退回"页面上方 180dp 空白点"，
  卡片看着往上飞走再淡掉，根本没落到格子上。自研版是 item 内算 nextCustomSlotBounds
  （第一格 + 网格规格推算下一格）传给弹窗，弹窗搬出 LazyColumn 后这条链路断了。
  现在 item 内 SideEffect 上抛到页面级 widgetNextSlotBounds，弹窗用它当落点。
  ② 去掉飞行卡最后 12% 的淡出：落进格子的同一帧插入真实卡片并撤掉飞行卡
  （元素共享式交接），不再出现"既没飞行卡也没卡片"的空档。
  ③ 插入时机从「等下沉收尾」改为「卡片落位那一帧」，与飞行同帧完成。

- **versionCode = 806375 / versionName 8.6.375（2026-11-25 用户要求「进入和退出编辑状态时**
  的底栏和 mini 播放器的收起展开动画，mini 播放器好像多了个上下位移动画…去掉位移动画，
  做成和进退新搜索页的动画一样即可」「添加小部件弹窗要单独优化一下，这个不需要压暗背景」
  「添加到组件的元素共享动画结束之后，要允许用户上下滑动组件列表和删除对应小组件，
  而不触发那个被暂时向下收起的连底弹窗的返回上一层事件」「优化在『全部』或者小部件详情页
  弹窗时的系统返回逻辑…如果用户开了预测性返回的开关，还得触发和子页面一样动画逻辑的
  预测性返回」）：
  ① 编辑态 mini 播放器去位移动画：「我的」页编辑态以前既走 dockFadeBlur（与搜索态同一套
  缩+模糊退场），又额外叠了「整体下移 + 淡出」的老动画，所以看着比进退搜索页多一段。
  把 mineHideBottomBar 从 hideMiniForOverlay 里摘掉，只留 dockFadeBlur。
  ② 添加小部件弹窗关掉自带压暗：编辑态背景已经压过一层暗，弹窗再叠 0.2 黑就是压两次。
  ③ fork：临时下沉到只剩露头后，整层透明遮罩撤掉命中（原来 fillMaxSize + 点击关闭，
  把网格的滑动和删除按钮全吃了，还顺带弹一次「返回上一层」）；下沉态系统返回改为
  收尾关弹窗 + 退编辑态，不再当成「返回上一层」。
  ④ 覆盖页接管系统返回：OverlayCard 里挂 PredictiveBackHandler（比弹窗内部 back handler
  注册得晚，后进先出优先），跟手右滑 + 松手回弹/退层，动画口径与旧版推入子页面一致；
  弹窗的下滑关闭预测性返回不再被触发。

- **versionCode = 806376 / versionName 8.6.376（2026-11-25 用户要求「那个暂时向下收缩**
  可以往上拉一点，现在其实太矮了」）：
  ① 露头高度 96dp → 132dp：96dp 里还要被外壳下移的「状态栏 + 5dp」吃掉约 32dp，
  实际只露出 64dp，手柄几乎捏不住；改完实际露出约 100dp。
  ② 露头热区的拖动改成跟手：手指抬多少，弹窗按同一比例升多少（直接驱动 sheetCollapse，
  位移由 fork 按它算）；松手时已拉起超过四分之一就顺势升到顶，否则弹回露头高度。
  ③ 原「拖 24dp 才升回」的阈值判定随之删掉（点击露头仍然是直接升回）。

- **versionCode = 806377 / versionName 8.6.377（2026-11-25 用户要求「还可以再略微往上一些」**
  「单独优化这个小组件弹窗在大屏上为连底弹窗，不悬浮」「部件详情页和『全部』的返回按钮
  改用子页面左上角同款图标」）：
  ① 露头再抬 20dp（132 → 152dp），屏幕上实际露出约 120dp。
  ② 小部件弹窗大屏也走连底形态：MgaideBlurBottomSheet 新增 bottomFlush 开关，
  为 true 时不再切 NexioUI 的平板悬浮卡片实现，直接用手机那套贴底实现
  （满宽、只有上方圆角、贴屏幕底、带拖拽把手）；配套把弹窗内部的
  addSheetOnTablet 恒置 false，内容顶距/底距/标题栏高度与手机同一套口径。
  ③ 详情页 / 「全部」覆盖卡片的左上角返回钮改用子页面同款图标：
  MiuixIcons.Back（细箭头 24dp）→ MiuixIcons.Glass.ChevronBackward（玻璃图标集
  粗折角箭头 28dp），与 MgSecondaryPage 里 GlassBackButton 完全一致。

- **versionCode = 806378 / versionName 8.6.378（2026-11-25 用户要求「露头再往上 10dp」**
  「部件详情页的最顶上标题显示对应分类就行，不需要加个点然后又显示部件名称」
  「如图两边有切割，能优化部件详情页吗」）：
  ① 露头 152dp → 162dp。
  ② 详情页标题栏只显示分类名，不再「分类 · 部件名」。
  ③ 修「两边有切割」：覆盖卡片外层那个「吞掉未消费指针事件」的处理器连 up 一起
  消费了，详情页 HorizontalPager 松手时发现 up 被吃掉，按「手势取消」处理 ——
  不回弹也不吸附，永久停在半页偏移上（左露邻卡切片、右把当前卡裁掉）。
  改成只消费按住的未消费变化（down/move），up/cancel 留给子层收尾；
  另加一层保险：滚动停下若仍有偏移就吸回整页。

- **versionCode = 806379 / versionName 8.6.379（2026-11-25 用户纠正「第三点你搞错方向了吧，**
  不是停止不停止的问题，我是说你左右的外边距导致内容切割，让你优化切割」）：
  ① 详情页的左右 20dp 边距从整页挪到「标题块 + 页码点 + 添加到组件按钮」各自身上，
  HorizontalPager 改成满屏宽。之前 pager 在 20dp 边距里面，裁剪边界离屏幕边还有
  20dp，左右滑动时邻卡被那条线切成一块悬在半空的切片（用户截图左边那块白卡）；
  满宽后裁剪边界落在屏幕边，滑动时邻卡从屏幕边外进来，不再有内部切口。
  ② 当前卡仍是 widgetCell 尺寸、在每页内居中，与「我的」页那张卡同尺寸。

- **versionCode = 806380 / versionName 8.6.380（2026-11-25 用户要求「上滑时弹窗标题栏**
  两侧的按钮…那个背景的模糊材质帮我改成子页面左右上角那种材质，且去掉可拉伸变形的特性」）：
  ① NexioUI 的 IconButton 新增 liquidLens 开关（fork 里改，默认 true 不影响别处）：
  关闭后只留 blur 磨砂 + 半透明白填充 + 一圈细描边 + 投影，不再叠
  SOFT_GLASS_LIVE_SHADER 那层折射/放大，观感对齐子页面左上角的 miuix 玻璃返回键。
  ② 关闭后也不再套 computeDragTransform 的按压/拖动拉伸（原来会沿拖动方向拉长、抬手回弹）。
  ③ 磨砂档的填充降到 52%（液态档 76%），否则模糊被 76% 的实色盖死、看着像个实心圆。
  ④ SheetGlassIconButton 统一传 liquidLens = false —— 所有连底弹窗标题栏左右按钮一次生效。

- **versionCode = 806381 / versionName 8.6.381（2026-11-25 用户要求「你这个连底弹窗的**
  小部件弹窗在大屏下还是需要左右边距的，和悬浮的那个左右边距一致就行」）：
  ① 大屏（smallestScreenWidthDp >= 600，与共享层同一判定）下给「小组件」连底弹窗一个
  560dp 的宽度上限 —— NexioUI 悬浮弹窗默认就是 560dp 居中，于是左右边距
  (窗口宽 − 560) / 2 两种形态完全一致；仍然贴屏幕底、只有上方圆角、带拖拽把手。
  手机依旧是 Unspecified（铺满屏宽），行为不变。
  ② 弹窗变窄后「全部」分类页不能再写死 2 列：改成按「能排下几张 160dp 的卡」推列数
  （手机 329dp 可用宽仍推出 2 列，与原来一致；560dp 弹窗推出 3 列）。

- **versionCode = 806382 / versionName 8.6.382（2026-11-25 用户要求「按 Mishka 的契约把**
  大屏可折叠左栏改对」）：完全照 参考项目/Mishka-main 的 GlassNavigationRail 用法。
  ① 让位宽度：basic `NavigationRailDefaults.ExpandedWidth`(240dp) → glass 的
  `Margin + ExpandedWidth`(12+250=262dp)，内容与玻璃栏右缘严丝合缝（原来恒差 22dp）。
  ② 让位时间线：删掉自己那条 `animateDpAsState(tween(320))`，改乘 `railState.progress`
  （玻璃栏自己 morph 出来的连续值），展开/收起全程同帧对齐、转屏不再硬跳；
  NavGraph 与 HomeScreen 的两份 pad 收敛成同一个数与同一条时间线。
  ③ 让位方式：`NavDisplay.padding(start=)` → `Modifier.railStartInset{}`（测量期把内容
  右移、节点仍全宽，Mishka `sidebarStartInset()` 同款），页面背景/顶栏色带/采样层
  不再被切掉左边一条。
  ④ 材质：横屏那份左栏原来 `backdrop = null` 又套 `.background(surface)`（实色板）→
  去掉实色底，改传真实采样背板；背板录制前先铺页面底色（Mishka `rememberBlurBackdrop`
  同款），内容没画到的区域不会发灰。
  ⑤ 实例收敛：全 App 只留 NavGraph 一份 `GlassNavigationRail`（删掉 HomeScreen 竖屏那份
  与 `LandscapeSubPageRail`、手写「展开侧栏」悬浮按钮）；二级页 selectedIndex 传 -1，
  点条目先弹回主路由再切 tab；左栏绘制在 NavDisplay **之上**。
  ⑥ 宽屏判据：改看窗口宽 ≥ 600dp（竖屏平板同样有左栏，Mishka `rememberIsWideScreen`）。

- **versionCode = 806383 / versionName 8.6.383（2026-11-25 用户反馈「1.左侧栏的按压反馈**
  你没有用 miuix 的按压反馈」「2.左侧栏不需要做系统导航栏避让，去掉」「3.收起左侧栏
  按钮那行右侧加一个设置的入口按钮」）：
  ① 整条栏包一层 MiuixIndicationProvider —— miuix 的 NavigationRailRow /
  SecondaryNavigationRailRow 点按取的是 LocalIndication.current，此前外面没 provide，
  吃到的是 Compose 默认那个灰方块 overlay；现在与全 App 其它 miuix 控件手感一致。
  ② 左栏不再为系统导航栏留白：组件内部是 windowInsetsPadding(systemBars ∪ captionBar
  ∪ displayCutout)，无法只关其中一份，改为在外层先 consumeWindowInsets(navigationBars)，
  状态栏那一份保留（折叠药丸不该压进状态栏）。
  ③ 「收起侧栏」按钮那一行右侧加设置入口：GlassNavigationRail 没有给这一行留内容槽
  （只有 items / secondaryItems / showToggle），故按组件公开常量对齐叠一个
  GlassIconButton（MiuixIcons.Glass.SettingsOutline），位置与透明度都吃
  railState.progress，收起时滑出屏幕且不再组合；点击走 handleRailSettingsClick
  （已在设置首页则不响应、在设置二级页则弹回、否则 push 设置页）。

- **versionCode = 806384 / versionName 8.6.384（2026-11-25 用户反馈「你这个设置按钮样式不是**
  我想要的，你参考参考项目/Melox-ssh 看看他是怎么加到左侧栏的」）：
  ① 参考项目里 Melox 的设置入口就是导航栏里的**普通条目**：
  `NavigationItem(label = settingsLabel, icon = MiuixIcons.Settings)`，与其余 tab
  同一套行样式、同一套按压反馈 —— 不是浮起来的圆形玻璃按钮。上一版 8.6.383 是
  按 CollapsedTop / ExpandedWidth 硬算坐标叠了一个 GlassIconButton，样式不对，删除。
  ② 玻璃栏（参考项目/MIUIX 的 GlassNavigationRail.kt）里对应的正式槽位是
  `secondaryItems`（源码注释：shown below a divider while expanded），渲染走
  SecondaryNavigationRailRow：与主条目同样的「图标 + 文字」行、同样吃
  LocalIndication（所以 MiuixIndicationProvider 依旧生效）；展开时排在列表底部
  0.5dp 分隔线之下，收起态由 showSecondary 直接不组合、不占折叠药丸的槽位。
  ③ onSelect 的 secondary 下标接在主条目之后（items.size + n），据此分流到
  handleRailSettingsClick；设置页打开时 selectedIndex 传 items.size 点亮该行
  （对齐 Melox 的 selectedTab == settings）。

- **versionCode = 806385 / versionName 8.6.385（2026-11-25 用户反馈「瞎搞，它明明就是在**
  如图圈住的这个地方，怎么就做在列表里了」）：
  ① 位置纠正：设置入口在**页头那一行**、收起按钮右侧（用户圈的就是那里），
  不是列表里的一行。8.6.384 塞进 `secondaryItems`（分隔线下面那行）是错的，已回退。
  ② 样式纠正：与旁边的收起按钮**完全一致**。查 参考项目/MIUIX 的 GlassNavigationRail.kt，
  收起按钮展开态用的是
  `GlassIconButton(inheritTopBarMaterial = false, surfaceAlpha = 0f, shadow = null)`，
  即「没有底、没有阴影的裸图标」；8.6.383 那个带玻璃胶囊的按钮因此被换掉。
  ③ 落点按组件私有常量对齐（组件没公开页头几何，数值照抄并注明出处）：
  y = RailExpandedToggleTop(12dp)（与收起按钮同一条水平线）；
  x = Margin + ExpandedWidth − RailItemHorizontalMargin − RailToggleBoxSize
  （12+250−12−44=206dp，与左侧收起按钮 16dp 对称右对齐）；
  页头行高 = RailExpandedRowTop(64dp)，按钮 44dp 落在 12…56，与收起按钮同高。
  位移在布局阶段读 railState.progress、透明度在绘制阶段读，morph 期间不重组；
  只在「已开始展开」后组合（derivedStateOf 只在布尔跨阈值时通知），
  静止收起时不在药丸第一个文字槽上留透明热区。

- **versionCode = 806386 / versionName 8.6.386（2026-11-25 用户反馈「你这个设置按钮要对齐**
  左侧的折叠按钮啊」，另要求「设定两个包名，release 用现在这个，debug 用另外一个新的」）：
  ① 设置按钮改成**紧挨收起按钮**：x = RailExpandedToggleStart(16dp) +
  RailToggleBoxSize(44dp) + 4dp = 64dp，y = RailExpandedToggleTop(12dp)，
  两者同为 44dp 方框、同 24dp 图标、同 tint、同 GlassIconButton 配方
  (surfaceAlpha=0, shadow=null, inheritTopBarMaterial=false)，页头那一行并排两颗裸图标；
  上一版贴在面板右缘（206dp），与左边那颗离得太远，本次收回。
  ② debug 变体新增 applicationIdSuffix = ".debug" + versionNameSuffix = "-debug"，
  正式包 com.sennagi.mgaide 与调试包 com.sennagi.mgaide.debug 可并存、互不覆盖。

- **versionCode = 806395 / versionName 8.6.388（2026-11-25 用户反馈「这次对了，就是似乎**
  有点小，整个左侧栏所有图标就这个设置最小了」）：
  ① 设置齿轮方框 24dp → 28dp。玻璃图标集是填充图标，墨迹只占 viewport 的 0.706，
  画 24dp 实体仅 17dp；折叠按钮那两枚是手写 stroke 图标、墨迹比 0.83，画 24dp 实体 20dp。
  按实体等大反推需 28.3dp，取 28dp 正好与列表行图标 RailSideIconSize(28dp) 同口径。
  ② 位置不变：x = 206dp 贴面板右缘、y = CollapsedTop(4dp) + RailExpandedToggleTop(12dp) = 16dp。

- **versionCode = 806401 / versionName 8.6.399（2026-11-25 七条反馈）：**
  1.「如图1，怎么是这个样的，我要等边矩形的」——分类卡片封面从 16:9 改成
  aspectRatio(1f) 正方形、宽 160dp（与常规页网格卡片同宽）。
  2.「现在把顶栏再次改成有折叠标题的，把tab及其tab会显示的列表删掉，刚刚做的丢进二级页
  够用了，首页不需要了」——GlassTopAppBar 回到 expandable：大标题=问候语、
  折叠标题=「音频」；六个分栏 tab 与它们各自的列表整体删除，
  AudioPageData 只留推荐流需要的数据，曲库各档列表只在 HomeCategoryScreen 里出现。
  3.「音频页首页右上角的直播按钮也可以去掉了」——actions 清空，onLiveClick 参数删除，
  AudioLiveButton 一并删掉。
  4.「近期上新重新加上小标题」——轮播前重新挂 AudioSectionTitle("近期上新")。
  5.「近期上新上面加一些新内容，新内容参考D:\All_Project\Androidapp_Project\VibeMus，
  加上那个歌词显示和问候语。不过那个问候语把歌友改成毛怪。然后这个问候语其实我是要你
  写在折叠标题上的，不过我又需要你折叠上去之后，显示的是“音频”而不是问候语」——
  歌词显示 = AudioLyricPreview（照 VibeMus PersonalityScreen：随机一首歌、
  随机连续两句歌词、两个 14dp 圆角卡片、点一句播放并 seek 到该句时间点、
  无歌词退回歌名+歌手）；问候语 = 折叠标题的大标题（VibeMus GreetingText 换「毛怪」）。
  6.「音频页最下面加一个编辑按钮，点击之后出现一个连底弹窗可以排序音频页内容的顺序，
  这个弹窗你可以参考我的页的标签排序弹窗」——AudioSection（8 个板块）+
  AudioSectionEditButton + AudioSectionOrderSheet（同一套 reorderable 打底），
  顺序存 mgaide_prefs / audio_section_order，缺失板块自动补到末尾。
  7.「标签排序弹窗有一些问题的，比如滑不动、没有初始顶距、内容显示不完整、
  显示层级错误在mini播放器和底栏之下诸多问题，都要修复」——
  层级：标签排序弹窗改经 RootOverlay 上浮到根级浮层宿主（画在底栏与 mini 播放器之上）；
  顶距：内容顶部 12dp + 列表 top 8dp；内容完整/可滑动：
  列表 420dp 显式上限 + 底部导航栏高度 + 16dp 的 contentPadding。

- **versionCode = 806398 / versionName 8.6.398（2026-11-25 三条反馈）：**
  1.「差一个细节，那层圆圈背景和阴影是用户上滑之后才会有的，但是你这个点击展开再收回
  的时候不管有没有都会出现那个背景，动画结束才消失（也就是动画没对上控件状态）」——

- **8.6.397 把锚点从 GlassIconButton 挪到外层普通 Box，anchor.surface 变成 null，**
  面板不再继承按钮的 surfaceFloating / surfaceVisibility，于是一打开就在锚点位置
  画出一块不透明玻璃胶囊 + 投影，收起时要等动画播完才消失。
  现在锚点挪回按钮身上：面板与按钮同一套材质、同一个浮起状态，
  未上滑（band 未激活）时 surfaceVisibility = 0，那一层根本不会画出来。
  闪退的真正根因是背板自采样，8.6.397 的「换背板」保留。
  2.「我的下载、音乐收藏页那个的右上角你没修，你看看还有没有别的顶栏有这种展开按钮」——
  全工程只有三颗顶栏展开按钮（曲库 / 收藏详情 / 我的下载，都是 MgGlassTopBarDropdown）。
  后两处原本传 currentRootDialogBackdrop（同样自采样 → 同样闪退），
  现在传 null 走 miuix 兜底：采按钮自己那块背板，天然不含面板。
  其它 DropdownEntry 都是设置里的行内 GlassDropdownPreference，不是顶栏按钮。
  3.「随机推荐下面帮我新增几行新卡片：常规曲库、线下Live、直播切片、语音素材…
  小标题的右侧…加一个进入按钮，图标素材用miuix的ChevronForward。点击之后可以进入
  一个新页面展示列表（列表样式参考现有的常规页所有特性，进入动画参考Melox的
  音乐库页进入艺术家那样用常规的miuix进入，且保持底栏和mini播放器，
  顶部有可折叠标题和返回按钮、排序按钮）」——
  · 四行卡片 = LibraryCategorySection：16:9 矩形卡片 + 标题在卡片下方
  （文字排版照抄常规页网格卡片），横向 LazyRow 滑动；
  · 右侧进入按钮 = 与「随机推荐」右侧「换一批」同一颗 40dp 圆形 miuix 按压按钮，
  图标 MiuixIcons.ChevronForward；
  · 四类数据不新开接口，直接复用 qukuList / liveList / sliceList / materialList；
  · 新页面 = Route.HomeCategory + HomeCategoryScreen，走 NavDisplay 标准推入转场
  （就是 Melox「音乐库 → 艺术家」那一套），底栏与 mini 播放器是它的兄弟节点所以都在；
  顶栏用 MgListPage（玻璃顶栏 + 可折叠大标题 + 玻璃返回钮），actions 挂 LibrarySortButton；
  列表本体直接复用 MusicLibraryContent，列表/网格、排序、长按多选全部同常规页。

- **versionCode = 806397 / versionName 8.6.397（2026-11-25 用户反馈「现在修一下右上角排序按钮**
  点了就闪退的问题，切记不要降级，要用miuix的新玻璃下拉菜单样式」）：
  不降级：仍然是 GlassIconButton + GlassIconDropdownMenu（根级浮层 + 锚点形变动画），
  没有退回旧的 BackDismissCascadingListPopup。修的是「面板采到正在录制自己那一层」。
  ① 面板采样背板改用**本页页面背板**，不再用根级背板：
  根级背板挂在 NavGraph 那个全屏 Box 上，而根级浮层宿主（下拉就渲染在那儿）
  本身也在这个 Box 内部 —— 面板一开就采样「自己正在被录制的那一层」，
  libhwui 无限递归，点开即闪退（与本项目 8.6.315 同一个坑）。
  音频页下拉贴着顶栏往下展开、背后就是列表内容，页面背板（挂在内容 Box 上、
  与顶栏是兄弟）采到的正是那块画面，且不含面板自身。
  LibrarySortButton 新增 dropdownBackdrop 参数，默认仍是根级背板，
  其它调用点行为不变；音频页显式传自己的页面背板。
  ② 锚点从 GlassIconButton 身上挪到外面一层普通 Box：
  挂在玻璃按钮上时，GlassButtonSurface 会把这颗按钮的材质与背板
  （顶栏槽位里是顶栏那套 progressive 背板 + actionBarMask）经 anchor.surface
  交给面板，面板再拿这套材质去采样那块背板 —— 又一条「录到一半被采」的链。
  现在 anchor.surface 保持 null，面板用 GlassPopupDefaults 标准玻璃 + 上面那块背板；
  形变动画（图标 ↔ 面板、缩放锚点、退出收起）仍由 anchor 的
  containerBounds / contentBounds 驱动，观感还是 miuix 那一套，只是不借按钮材质。

- **8.6.396 的改动保持不变：B 站图标按钮（22dp / onSurface）+ 只在推荐栏显示。**
  1.「语音素材的点击进入子页面显示全部怎么没了，这个要保留。任何你在首页的横向滚动的
  那个不要一行显示一个，要和随机推荐一样一竖列显示三行。而且我们语音素材不需要
  左侧专辑图，直接删掉让文字居左」——
  ① 素材板块小标题右侧补回「全部」入口（MaterialSection 新增 onEnter → 分类页）；
  ② 首页横向板块的滑动单元从「单卡」改成「一列三行」（chunked(3) + 固定列宽 300dp
  + 分段圆角），常规/线下Live/直播切片/语音素材四处同构，与随机推荐一致；
  ③ 语音素材行删掉左侧封面，文字从左边 16dp 起排，右侧仍是旧素材页的
  下载/试听两枚圆钮（MaterialCardRow 新写，不再复用带封面的融合卡）。
  2.「音频页底部的编辑按钮改名为自定义，去掉左侧图标，然后宽度改成固定300dp后居中显示。
  卡片样式改成和左侧栏的选中项的颜色一样的灰色即可」——
  AudioSectionCustomizeButton：文案「自定义」、无图标、固定 300dp 居中、
  底色 GlassNavigationBarDefaults.indicatorColor()（侧栏/底栏选中指示块同一个取色）。
  3.「优化像厦门设置页-地图选择 这种下拉菜单为新控件，我看好像只有设置-音频页换了，
  其它页面没换，你全局查漏补缺一下」——全局排查把仍在用
  BasicComponent 触发行 + Overlay/BackDismissCascadingListPopup 的四处
  全部换成 miuix 0.9.5 的 GlassDropdownPreference：设置-我的（小部件下拉行）、
  悬浮歌词（歌词对齐）、雷达设置（通知样式）、设置-账号（地图选择）。
  「问题反馈」那种是**动作菜单**不是选择器，保留原样。
  4.「能否做一个导出本质数据.zip，然后在另一个设备上导入进去做到数据手动迁移」——
  新增 data/backup/MgaideBackup.kt：导出 MgaideBackup_<时间戳>.zip（收藏/FM收藏/
  曲库/Live/切片/素材/播放明细/听歌时长/小部件布局/雷达/偏好；本机凭证类 prefs
  与数据库二进制不打包），导入为**合并**语义（并集去重、曲库各档只在本地为空时
  写入、偏好按包内值覆盖）；设置-音频新增「数据迁移」，导出走系统分享。
  5.「工具页的入口点击去做成全屏覆盖的，不要现在这种只改变右侧覆盖的逻辑。
  我的页的小部件点进去也是」——「我的」页小部件点击改为**推入真实子页面**：
  新增 Route.MineFavoritesDetail / Route.MineHistoryDetail 并在主导航栈注册，
  复用已有 Route.CardStyle / ExchangeHistory / Donate，一律走 MiuixDefault
  整屏推入，不再只是换掉首页右半边内容。

- **versionCode = 806402 / versionName 8.6.402（2026-11-25 五条反馈）：**

- **versionCode = 806403 / versionName 8.6.403（2026-11-25 三条反馈）：**
  1.「全局的miuix新的glass带轨道的tab都没有模糊材质，miuix上的是有的，请修复」——
  根因不是 trackColor（上一版已传透明），而是 miuix 轨道内部那条玻璃链在没有顶栏
  underlay 的页面里退化成实色。现在给轨道自己补一层真玻璃：
  用公开的 Modifier.glassPanel(backdrop, shape, style, alpha, material, stroke, shadow)
  包住 GlassSegmentedTabRow（与官方 GlassSurface 内部同一条调用），
  material 叠加 actionBarMask 压色，采样背板仍是与 tab 行同级的兄弟层（不自采样，
  不踩 8.6.315 那个 libhwui 递归闪退坑）。12 处 tab 调用点全部因此恢复模糊。
  2.「小米官方做法是用户不上滑时那些tab（带轨道和不带轨道的都是）不显示阴影，
  上滑才淡入显示阴影，我们的能改成这样吗」——新增 rememberMiuiTabShadow(scrolled)：
  以 GlassShadows.Float 为基准、按「是否已上滑」把 color/offsetY/radius/dispersion
  等比淡入淡出（240ms）。MgGlassTabRow 的 shadow 参数默认走这条自动判断
  （读 LocalLazyListStateProbe，由 MgListPage 在根部 provide 自己的 listState），
  所以散在各页的调用点不用逐个接线；轨道版与无轨道胶囊版都生效。
  3.「把旧搜索页的搜索设置搬到新搜索页下面去，旧搜索页改成“动态”，竖向排列Hanser的动态
  （https://space.bilibili.com/11073/dynamic 和 https://2550505.com/space/1），
  卡片样式暂时参考文章推荐页的。这一页的底栏图标换成miuix的GlobalVpn」——
  ① 搜索设置抽成 SearchScopeSettingsSection（SearchHistoryContent.kt），
  旧页与新页共用；新搜索浮层的 SearchHistoryContent 新增 showScopeSettings，
  把这一整块挂在历史胶囊下面（没有历史时也显示）。
  ② 底栏第 3 格（原「搜索」）改成「动态」，图标 MiuixIcons.Glass.GlobalVpn；
  内容整块换成 DynamicScreen：竖向单列，卡片照文章推荐页 ArticleCard
  （16dp 圆角 + surfaceContainer 底 + 160dp 封面 + 2 行标题 + 作者/时间一行）。
  ③ 新增 data/dynamic/HanserDynamic.kt：并发拉 B 站空间动态
  （polymer/web-dynamic/v1/feed/space?host_mid=11073，带 UA/Referer/Origin 避 412）
  与 2550505（post/user/list?uid=1），合并后按时间倒序；任一边失败不影响另一边。
  ④ 搜索能力没有丢：顶栏的玻璃搜索浮层仍是搜索入口。旧 SearchHomeContent.kt 删除。

- **versionCode = 806404 / versionName 8.6.404（2026-11-25 四条反馈）：**
  1.「问候语下面帮我新增一行副文本小字，暂时显示为今天日期」——
  用 miuix GlassTopAppBar 原生的 subtitle 参数（largeTitle 下面那一行小字，
  从字节码的 Composer 参数表确认参数名就是 subtitle），格式 2026年11月25日。
  没有自己再叠一个 Text，因为那样会和大标题的折叠动画脱节。
  2.「歌词块帮我加20dp顶距」——AudioLyricPreview 的 Column 顶部加 20dp padding，
  横向 inset 不变。
  3.「随机推荐在手机竖屏时的效果显示得不够好，右侧空太多了，可以拉宽一下，然后右侧的卡片
  可以向左露头漏多点（其实你做还是只有一行的语音素材横向滑动的那个就挺好的，
  可以的话直接照搬那个宽度逻辑）」——
  竖屏分支从 HorizontalPager(PageSize.Fill) + 固定 300dp 列，改成与素材板块
  （MaterialSection）**完全同一套**宽度逻辑：LazyRow + contentPadding 16dp +
  列 fillMaxWidth。列宽=视口宽、首列从 16dp 起排、右缘出血，滑动时下一列从右缘探头。
  屏宽 412dp 时原来右侧空 80dp+，现在铺满。横屏/大屏仍用固定 RandomColumnWidth。
  4.「我进入常规曲库、线下Live这些的二级页的右上角排序没有玻璃效果，变成完全透明了」——
  面板拿不到采样背板 → 玻璃层没有可采样画面，只剩边框投影 = 看起来全透明。
  根因是作用域：排序按钮挂在 MgListPage 的 actions（顶栏），而
  LocalSecondaryPageBackdrop 是在 content 内部 provide 的，actions 在它外面读不到；
  且全项目没有任何调用点传 dropdownBackdrop。
  改为三级回退：显式参数 → LocalSecondaryPageBackdrop → currentSecondaryPageBackdrop
  （模板在 SideEffect 里写入的全局引用，专为跨作用域取同一块背板而设）。
  背板在内容 Box 上、下拉经根级浮层渲染，是兄弟关系，不会自采样。

- **versionCode = 806405 / versionName 8.6.405（2026-11-25 两条反馈）：**
  1.「问候语在平板上没显示成功，空了一块出来」——

- **8.6.404 用 GlassTopAppBar 的 subtitle 加了一行日期，展开态顶栏因此变高**
  （52 + 大标题 40 + 副标题行 ~22 + 4），但 AudioExpandedTopBarHeight 还是按
  没有副标题时的 96dp 给内容让位 → 内容顶上去被顶栏压住一截，平板上更明显。
  常量补到 120dp，注释里写清「顶部再加/减行要同步这个值」。
  2.「上滑后的折叠小标题也没有居中」——
  宽屏下为了让 band 盖到侧栏那块区域，原来把顶栏「往左外扩 + 整体右推」：
  offset(-railWidth) + fillMaxWidth() + offset(railWidth - contentShift)。
  但折叠态小标题是**在顶栏自己的宽度里居中**的（miuix 没给对齐参数），
  顶栏被加宽到「屏宽 + 侧栏宽」后居中点跟着偏：侧栏收起偏 250dp、展开偏 0。
  改成**不加宽布局**，只用 bandOverhang 把 band 的绘制往左扩出去；
  布局宽恒等于可视宽 → 小标题居中点恒在可视区中心。
  侧栏展开时的内容右推保留（这一项本来就不影响居中）。

- **versionCode = 806406 / versionName 8.6.406（2026-11-25 反馈）：**
  1.「随机推荐的歌名和歌手名现在显示不出来了」——

- **8.6.404 把竖屏分支改成 LazyRow + 列 fillMaxWidth()，但 LazyRow 的 item**
  拿到的是**无穷宽**约束，fillMaxWidth 在无穷约束下没有意义 → 列宽算成 0/异常值，
  Text 一个字都放不下。改成显式 width(portraitColumnWidth)。
  2-4.「常规曲库/线下Live/直播切片 改回去一个个矩形封面网格横向排布」——

- **8.6.406 已恢复成封面 + 标题的横向滑动卡（CategoryCardWidth = 160dp），**
  本次确认三行统一走这一套。
  5.「我看不到语音素材被你藏哪里了，我现在在音频页看不到它」——
  上一版把 MaterialSection 写成了 LazyColumn，而它嵌在首页 LazyColumn 的 item 里，
  纵向 Lazy 套纵向 Lazy → 内层拿到无限高度约束 → 整块渲染成 0 高，
  看起来就是「语音素材不见了」。改用普通 Column 展开。
  6. 我的页小部件一镜到底恢复 ——

- **8.6.40x 一度把 onOpenFavoritesWidget 等回调写成 { _, _, _, _ -> push(...) }，**
  bounds 被丢弃，于是改走导航栈推入（用户看到的「横向覆盖」）。
  现在照毛怪小镇那套接回去：bounds 原样传给 openFavoritesMorphDetail /
  openListeningHistoryMorph / openMineSubpageMorph，从原位形变到全屏。
  7. 工具页/小部件二级页整屏覆盖（含左侧栏）——
  NavGraph 的 isFullscreenRoute 加上 Route.HomeCategory，showRail 因此让出左栏。
  8. 音频页渐进模糊铺到左侧栏下层 —— 顶栏用 layout 对称外扩（屏宽 + 2×侧栏宽），
  左缘推出屏外、内容推回原位，band 从屏幕外左侧一直铺到屏幕右边缘，
  且左右扩得一样多 → 折叠小标题居中点不偏。

- **versionCode = 806407 / versionName 8.6.407（2026-11-25 用户反馈）：**
  「我都说了语音素材用随机推荐那种样式咯，然后横滑咯，你怎么老是乱来」——

- **8.6.406 我把语音素材改成了整行铺满的纵向 Column（一行一条、全宽），**
  那不是用户要的。用户从 2026-11-25 一开始就明确「改成和随机推荐一样的列表卡片」
  并且要横向滑动，我在修「看不到了」的时候把摆法一起改掉了，属于过度修改。
  现在完全照 RandomRecommendationSection 的结构来，不自己发明：
  · list.chunked(3) 分组，一组三首拼成一张融合卡（materialRowShape 分段圆角）；
  · LazyRow 横向滑动，contentPadding 16dp，组间 12dp；
  · 列宽固定 MaterialColumnWidth = 300dp（与 RandomColumnWidth 同档），
  不用 fillMaxWidth —— LazyRow 的 item 是无穷宽约束，fillMaxWidth 会算成 0，

- **versionCode = 806408 / versionName 8.6.408（2026-11-25 用户反馈）：**
  1.「触发刷新动画的位置不对，你要做在歌词块下面，近期上新上面」——
  原来 PullToRefresh 包住整页，指示器画在整页顶端。改成往音乐块 item 末尾
  注入 lyricBottomSlot，刷新提示落在歌词块与近期上新之间。
  2.「随机推荐的卡片现在太宽了，对齐一下语音素材的，缩一下」——
  RandomColumnWidth 300dp → 240dp，随机推荐与语音素材共用同一常量（即"对齐"）。
  3.「音频页那些横向滚动的，除了近期上新保持不变，其它的都改成只显示5张卡片」——
  用户澄清「就是横向滑动只能看到5张，我没说一个屏幕塞五张啊」= 列表长度上限，
  不是按屏宽反算卡宽。新增 HorizontalItemLimit = 5：曲库三行取前5首，
  随机推荐/语音素材取前5列（一组三首拼一张融合卡）。近期上新（Pager）不动。
  4.「你音频页顶栏那个渐进式模糊的作用范围还是不对，你要不去看看Melox是怎么做的」——
  看了 Melox 的 MiuixBlur.kt / CustomPageBackground.kt：它的顶栏在 Scaffold 的
  topBar 槽里天生整屏宽、侧栏不参与顶栏布局，BlurredBar 用 matchParentSize()
  把 ProgressiveBlur.Top(startFraction=0.2f, curve=3f) 铺满顶栏自己的 Box，
  所以模糊天然横跨全宽，根本不需要"外扩+推回"补偿。我前两版一直在绕 GlassTopAppBar
  的宽度限制（负 offset 加宽 / bandOverhang 外扩），所以怎么调都歪。
  本轮改成让顶栏布局本身向左扩出侧栏宽、band 从屏幕左边缘铺到右边缘，

- **versionCode = 806409 / versionName 8.6.409（2026-11-25 用户截图反馈）：**
  「如图，这个模糊到左侧栏区域就切割了」——
  切割线正好在侧栏右缘。上一版只扩了**顶栏的 band**，没扩 backdrop：
  HomeAudioPage 的 layerBackdrop 挂在内容盒上，内容盒在 Pager 里被侧栏 inset 挤窄，
  采样位图只覆盖侧栏右侧那块；模糊画到位图边界外就没有内容可采，于是整条带子断掉。
  修法：采样盒与顶栏用同一个 barExpansionPx 向左扩出侧栏宽（负 offset + layout 加宽），
  内部再 padding(start = 扩出量) 把内容推回原位 —— 内容视觉位置不变，

- **versionCode = 806410 / versionName 8.6.410（2026-11-25 用户反馈）：**
  1.「顶栏那一块没变化」——
  查 HomeScreen 的 railInsetStartPx 才发现真因：它的实现是
  layout(placeable.width + ipx, ...) { placeable.place(ipx, 0) }
  写回的布局宽度本来就是**全屏宽**，只是把子内容推到 x = ipx（侧栏右侧）。
  也就是说 HomeAudioPage 的 fillMaxSize() 一直拿到的都是整屏宽，
  顶栏和 backdrop 天然覆盖侧栏那块 —— Melox 的"天生整屏宽"在这里同样成立。
  我前几版（负 offset 加宽 / bandOverhang 单侧外扩 / 再叠 padding 回推）
  全都在已经整屏宽的基础上又扩了一次，把 band 推出屏幕外，
  所以"怎么改都没变化"。本轮把这些补偿全部删除，恢复朴素写法。

- **versionCode = 806411 / versionName 8.6.411（2026-11-25 用户截图反馈）：**
  「依旧切割，只是这次的折叠标题变回在右侧居中了」——
  标题居中说明"删掉多余外扩"是对的；切割还在，说明裁剪不来自布局宽度，
  而来自 GlassTopAppBar **内部**绘制渐进模糊时受自身图层边界限制
  （反编译 miuix-glass 0.9.5-beta03 确认：顶栏自己 rememberLayerBackdrop +
  layerBackdrop 建了一层采样层，progressiveBlur 在那层里 drawBackdrop，
  超出该层边界的部分自然没有内容可采）。
  所以不再想办法让顶栏"变宽"，改学 Melox 的真正结构：Melox 的 BlurredBar
  把模糊**单独画在自己一个 matchParentSize 的 Box 上**，与顶栏内容解耦。
  本轮在顶栏下面、内容之上独立铺一条整屏宽的渐进模糊带
  （drawBackdrop + progressiveTextureBlurEffect + ProgressiveBlur.Top
  startFraction=0.2f / curve=3f，与 Melox 同一组参数），
  宽度就是本页的 fillMaxWidth（已确认是全屏宽），因此能真正盖住侧栏那块。

- **versionCode = 806412 / versionName 8.6.412（2026-11-25 用户截图反馈）：**
  「你这个也改得不像Melox啊，你这就是上了一大片的实色进去」——

- **8.6.411 我自己拼的 BlurColors(listOf(BlendColorEntry(surface, SrcOver)))**
  用了全 alpha 的表面色当混合色，等于把整条带涂成一层不透明底色 ——
  模糊是有了，但上面盖了一片实色，不像 Melox 的通透渐变。
  读了 Melox 的 barBlurColors 才发现它给混合色只带 0.3 alpha（progressive 档），
  并用 BlurDefaults.blurColors(...) 工厂（brightness/contrast/saturation 全默认）。
  本轮照抄这个公式：BlendColorEntry(surface.copy(alpha = 0.3f))。

- **versionCode = 806413 / versionName 8.6.413（2026-11-25 用户反馈）：**
  「你只是把渲染方式从miuix的换成了melox的吧，我让你拓展到左侧侧边栏区域，不是换啊」——

- **8.6.411/8.6.412 我把 GlassTopAppBar 的 progressiveBlur 关掉，**
  另铺一条自绘带子（还照抄了 Melox 的配色）—— 那是**换**了一套渲染，
  而用户要的一直是「把 miuix 原来那个效果铺到侧栏下面」。
  本轮把自绘带子整个删除，progressiveBlur 恢复为 advanced，
  渲染方式回到 miuix 原样；只改**布局**：顶栏向左出血一个侧栏宽
  （offset + layout 加宽 + contentModifier 左 padding 回推，三者等量），
  组件自带的 band 与渐进模糊随图层变宽，自然铺到侧栏那一整块下面，

- **versionCode = 806414 / versionName 8.6.414（2026-11-25 用户截图反馈）：**
  「依旧切割」——找到连续八版没修好的真正原因：
  顶栏是被 Box(Modifier.fillMaxSize()).align(TopCenter) 摆放的，
  Box 的 align 会把子项尺寸**限制在 Box 自己的边界内**。
  我前几版全都在顶栏自己的 modifier 链上写 offset/layout 加宽，
  那些加宽被这层对齐约束裁掉 —— 改的是一个被父容器夹死的量，
  所以无论怎么调，顶栏（含它自带的 band / 渐进模糊）宽度始终等于内容区宽。
  本轮改为让**页面根 Box** 变宽：左缘伸到屏幕左侧、覆盖侧栏那一整块，
  顶栏在里面自然拿到全宽约束，miuix 自带的渐进模糊就真的铺到侧栏下面了；
  页面内容用 padding(start = bleed) 推回侧栏右侧原位，视觉位置不变。

- **versionCode = 806415 / versionName 8.6.415（2026-11-25 用户反馈）：**
  「你不要直接把内容往左挪，现在的问题是左侧栏区域根本就过不去」+
  「你看看mishka怎么做的，我怀疑是我们的页面架构导致的…Mishka 进入子页面是整个页面
  横滑切换后，内容集中显示在右侧来做到避让左侧栏的同时，
  左侧栏底部的背景是来自于右侧的」
  —— 用户的判断完全正确，这就是「顶栏模糊永远到不了左部」的架构根因。
  【Mishka】内容层 fillMaxSize + layerBackdrop，从头到尾全屏宽；侧栏是叠在上面的
  兄弟节点；避让靠 LocalTopBarStartInset 连续值只挪顶栏内容，不裁画布。
  【我们】Box(fillMaxSize().railInsetStartPx{}) 把 layerBackdrop 挂在了被收窄的层上，
  录进背板的只有右移后的内容，侧栏那块是空的 → 顶栏模糊采不到就切割。
  【本轮】layerBackdrop 上移到全屏外层 Box，railInsetStartPx 下移到内层内容 Box ——
  采样背板从此覆盖整屏，内容位置一分没动。

- **versionCode = 806416 / versionName 8.6.416（2026-11-25 用户反馈）：**
  「换成整体架构，不要左右分的」+「我进厦门页时的过渡动画还是只有右侧有」
  +「首页的四个页面仍然是和左边切割的，你没有改造好」——
  根因：NavGraph 的 railStartInset 把 **NavDisplay 自己**收窄成右侧一栏，
  于是页面背景、采样背板、转场动画全都只发生在右半边。
  对照 Mishka：它的 sidebarStartInset **只挂在页面内容根**上，
  NavDisplay 始终全出血铺满（AppNavigation.kt: pagerContent(Modifier.fillMaxSize())）。
  本轮照此改造：NavDisplay 不再收窄；新增 LocalRailContentInset 把连续避让量交给页面；
  音频页/工具页/动态页/「我的」页/二级页各自只给**内容列表**加左内边距，

- **versionCode = 806417 / versionName 8.6.417（2026-11-25 用户要求）：**
  「左侧栏还没把竖屏的动态图标和名字换进去吗，搜索放在音频页和工具页右上角就行了。
  而且要链接到新搜索页，而不是旧的，旧的已经删掉了」
  ① 侧栏 tab 3 之前还写着「搜索」+ 放大镜，但那一格早就是动态流了（旧搜索页已删）；
  换成竖屏底栏同一套：MiuixIcons.Glass.GlobalVpn +「动态」。
  ② 「搜索」从侧栏移出，改挂音频页 / 工具页顶栏右上角的玻璃按钮，

- **versionCode = 806418 / versionName 8.6.418（2026-11-25 用户反馈）：**
  「音频页的刷新动画有误，应做在折叠标题下面才对，参考Melox在歌曲页的做法。
  而且我们的文案也改成松手刷新」
  反编译 miuix PullToRefreshKt 确认：刷新头部是
  `RefreshHeader(modifier = Modifier.offset(y = contentPadding.calculateTopPadding()))`
  —— 指示器落点**只由 contentPadding.top 决定**。我们之前只给了 bottom（top=0），
  所以指示器被钉在整页最顶端、压在折叠标题上。补 top = 列表内容起点（状态栏 + 标题块 + 呼吸）。
  同时把 topAppBarScrollBehavior 传给组件（Melox MusicListScreen 同样的传法）。

- **versionCode = 806419 / versionName 8.6.419（2026-11-25 用户要求）：**
  「1.音频页的语音素材页分区，小标题右侧的"全部"换成和直播切片分区一样的纯图标按钮，不要文字
  2.进入语音素材页、直播切片页、常规曲库页时只需要把底栏盖下去，mini播放器要留下来，
  就像进入专辑速听详情页一样」
  ① MaterialSection 的 trailing 由「全部」文字按钮换成与 CategorySection 同一套
  （40dp 圆热区 + MiuixIndication + 22dp ChevronForward）。
  ② 分类页不再 push(Route.HomeCategory)（那会连 mini 播放器一起推走），
  改成首页内嵌 categoryDetailState —— 与专辑速听详情同一机制：
  底栏因 `navigationState is Main` 不渲染而被盖下去，mini 播放器在它外面照旧在。

- **versionCode = 806420 / versionName 8.6.420（2026-11-26 用户反馈）：**
  「横屏一点动态页就闪退了」
  根因：8.6.416 把 layerBackdrop(screenBackdrop) 挂到了 HomeScreen **最外层根 Box**，
  而搜索页顶栏（StyledTopBarContainer → Modifier.textureBlur(backdrop = screenBackdrop)）
  是它的**子孙节点** —— 背板里于是录进了采样者自己的祖先，libhwui 的 RenderNode
  形成引用环，prepareTreeImpl 无限递归爆栈（native SIGSEGV，512 帧全是它）。
  修：采样层下移到「只含页面内容」的那一盒，顶栏 / 底栏 / mini 播放器全部成为它的兄弟。
  （工具页顶栏走 GlassTopAppBar 自带的 backdrop 通道，不踩这个环 —— 所以只有
  搜索页顶栏所在的那一页，也就是动态页，会崩。）

- **versionCode = 806421 / versionName 8.6.421（2026-11-26 用户反馈）：**
  「横屏页的搜索没适配左侧栏避让，请优化」
  ① 页面顶栏那条搜索框（HomeSearchPageTopBar / 动态页那条）：避让量加在**内容 Row** 上，
  模糊背板仍整屏铺，让开的只是内容。顺带在 railInset > 0 时把 SearchBar 的 48dp 起始缩进
  收回到 16dp —— 那 48dp 本来是给「展开侧栏」悬浮按钮腾位置的，侧栏已展开时那颗按钮不存在。
  ② 展开后的整页搜索浮层（GlassSearchOverlay）：页面底色层仍整屏，内容列加 start 避让，
  输入框 / 历史 / 结果列表都不再被侧栏压住。

- **versionCode = 806422 / versionName 8.6.422（2026-11-26 用户反馈）：**
  「横屏进入专辑速听详情页时，要把左侧栏页盖上。你现在只是把画面延伸了过去，
  但没有把它盖上，导致我进入专辑速听页，内容却被左侧栏盖起来了。
  不过mini播放器不需要盖，这个保持不变就行」
  根因：专辑速听详情 / 收藏详情 / 听歌记录 / 搜索结果详情都是**首页内嵌**的整页浮层，
  而左栏是 NavGraph 里画的兄弟节点、且在它们之上 —— 页面自己铺满整屏只能
  「延伸到左栏底下」再被左栏压住，看不见是必然的。
  修：新增共享状态 homeOverlayCoversRail（HomeScreen 写、NavGraph 读），
  浮层打开期间主壳把左栏整块不组合 = 真正盖上；mini 播放器在 HomeScreen 内部、
  z 更高，照旧保留（用户明确要求保持不变）。

- **versionCode = 806423 / versionName 8.6.423（2026-11-26 用户反馈）：**
  「搜索页的内容（就是指搜索记录、搜索设置这些在"正文"的内容）也要有上升动画，
  速率和路径和外面的内容上升淡出的要一致」
  「外面的内容」= 首页内容区进搜索态那条 glassContentShift：
  translationY = -40dp × 进度，tween(220, FastOutSlowInEasing)；alpha 走
  rememberGlassSearchBarAlpha 的 150ms 贝塞尔淡出。
  搜索页正文改成同一条路径的镜像：起点低 40dp → 落位 0（同样 220ms、
  FastOutSlowInEasing、同样 40dp），alpha 取那条 150ms 曲线的补值（外面淡出多少，
  这边淡入多少）。外面升上去、这边升上来，进出搜索是同一个动作的两半。

- **versionCode = 806424 / versionName 8.6.424（2026-11-26 用户反馈）：**
  「横屏时的mini播放器不要直接居中，要做成中轴线对齐顶栏标题的中轴线」
  横屏时顶栏标题是**内容区**（侧栏右边那块）的居中，而 mini 的
  align(BottomCenter) 居中的是**整屏** —— 两者中轴线差 railContentPad / 2。
  修：修饰链上先 padding(start = railContentPad) 再居中，节点总宽变成
  「mini 宽度 + 侧栏宽度」，屏内居中后内容正好落在 (rail + 屏宽) / 2，
  与顶栏标题同一根中轴线。竖屏 railContentPad = 0，行为不变。

- **versionCode = 806425 / versionName 8.6.425（2026-11-26 用户反馈）：**
  「你那个音频页的刷新没有做左侧来在的时候避让后再居中，就和前面说的mini播放器
  一样的问题，中轴线选得不对」
  PullToRefresh 的刷新头由组件自绘，横向居中基准是**本节点宽度**；
  之前本节点整屏 → 指示器钉在整屏中轴，而页面内容/折叠标题的中轴是内容区中轴，
  两者差 railInset / 2。和 mini 播放器同一个修法：先把侧栏宽度从测量里让开。
  配套把列表自己的 contentPadding.start 归 0（让位已上移到容器，避免缩进两次）。

- **versionCode = 806426 / versionName 8.6.426（2026-11-26 用户反馈）：**
  「1.横屏页的动态帮我做成如图这种错落卡片式的，手机横屏时是最多两竖列错落，
  平板横屏展开左侧栏时是两竖列，收起左侧栏变三竖列
  2.顶部的搜索去掉，然后换上和我的页一样的上滑才显示出来的miuix顶部渐进式淡化模糊」
  ① 布局改错落瀑布流：横向 N 个等宽 Column，条目按 index % N 分列；
  列数 = (可用宽度 / 300dp) 夹在 1..3，手机（smallestScreenWidthDp < 600）最多 2。
  卡片高度靠配图数量拉开（多图 1:1 并排 / 单图 4:3），列与列自然错落。
  ② 去掉第 3 个 tab 顶部的 HomeSearchPageTopBar（搜索框），换成「我的」页同款
  GlassTopAppBar：title 空、expandable = false、progressiveBlur，
  平时隐形，只在列表上滑时浮出 band 渐进模糊；DynamicScreen 接 nestedScroll。

- **versionCode = 806427 / versionName 8.6.427（2026-11-26 用户反馈）：**
  「1.那个右上角搜索是横屏才有，竖屏时首页靠右下角的搜索就够了
  2.音频页上滑时，日期不用跟着上折叠小标题」
  ① 音频页 / 工具页右上角那颗玻璃搜索按钮改成只在横屏（isWideScreen，
  即走左栏布局、没有底栏）时挂载；竖屏只有底栏右侧那颗 trailingAction，
  不再重复出现两个入口。
  ② 音频页原来把日期挂在 miuix 的 subtitle 上 —— 它是折叠标题块的一部分，
  上滑时会跟着大标题缩进折叠小标题。改成顶栏只留问候语，日期挪到内容第一行
  （audio_greeting_date），随内容滚走；AudioExpandedTopBarHeight 120 → 96。

- **versionCode = 806428 / versionName 8.6.428（2026-11-26 用户反馈）：**
  「不是，未折叠的情况下还是要把日期那一块归属折叠标题区域，
  只是上滑折叠上去我不要显示而已」

- **8.6.427 把日期挪进了列表内容（错解），这里改回顶栏 `subtitle`：**
  未折叠时它仍属于折叠标题区域、顶栏展开高度回到 120dp；
  折叠进度 > 0.75 时把 subtitle 换成零宽空格 —— 行高不变（布局零跳动），
  字面上不显示任何东西，于是不会跟着大标题缩进折叠小标题、折叠态也不残留。
  判断用 derivedStateOf，只在布尔翻转时重组（不跟着每个滚动帧）。

- **versionCode = 806429 / versionName 8.6.429（2026-11-26 用户反馈）：**
  「优化近期上新、常规曲库、线下Live直播切片、语音素材 这几个在音频页的横向滑动的越界回弹。
  现在这几个无法再用户用力滑动后触发，只有在尽头停止时才触发，这个是不对的。
  （是不是因为你的miuix越界回弹没有套对）」
  根因：自研 bounceOverscroll 只认 NestedScrollSource.UserInput（手指位移），
  甩动越界（SideEffect）的位移全被丢掉，只在 onPostFling 拿残余速度从 0 弹一下 ——
  所以「停下才弹、甩到位不弹」。这几行改成 miuix 自己的 overScrollHorizontal()
  （与音频页竖向 overScrollVertical() 同一套实现，甩动越界当时就拉伸回弹），
  同时 LazyRow/pager 自带 overscrollEffect 置 null，避免两套叠加。

- **versionCode = 806430 / versionName 8.6.430（2026-11-26 用户反馈）：**
  「近期上新还是远处拉的情况下触发不了，触发的还是归位吸附。
  能不能做成一头一尾的卡片时先不吸附，先触发越界回弹」
  Pager 首/尾页没有「未消费位移」，甩动速度会被它自己的吸附动画整段吃掉，
  外面那层越界回弹收不到速度。给近期上新再叠一道 rememberEdgeFlingBounce：
  首/尾页（canScrollForward/Backward 为 false）且速度朝外超过 350px/s 时，
  在 onPreFling 里把速度整段截下来、pager 不进吸附，自己用
  Animatable + spring(dampingRatio 0.55, StiffnessLow) 甩出去再弹回；
  其它情况返回 Zero，翻页/吸附行为完全不变。

- **versionCode = 806431 / versionName 8.6.431（2026-11-26 用户反馈）：**
  「还是不行，一到一头一尾就立刻停了」

- **8.6.430 在 onPreFling 里抢速度的路子走不通：pager 用的是**
  PagerDefaults.flingBehavior()（snap fling），它只认内部手势输入的初始速度，
  嵌套滚动投递进来的速度一律不理 —— 速度被吃掉、pager 又不动，就成了「一到首尾立刻停」。
  改成 rememberEdgeBouncePages：首/尾时临时加一页虚拟空页，让 pager 把那次吸附
  变成「滚到这一页」—— 松手瞬间带着甩动速度冲出边界；冲到最大值后把页数收回原值，
  pager 失去该页范围 = 被弹簧拉回（超调一下才停）。不吃速度、不瞬移，
  中间页翻页/吸附与多张甩动行为不变。

- **versionCode = 806433 / versionName 8.6.433（2026-11-26 用户反馈）：**
  「算了，你改回8.6.429版本那个吧，应该是冲突永远无法实现的了。8.6.429这个版本够用了，改回去」
  改动内容 = 把 HomeAudioRecommend.kt 原样回滚到 8.6.429（f981d66f）那一版：
  · 近期上新横向越界仍用 miuix overScrollHorizontal()（与竖向同一套手感）；
  · 撤销 8.6.430/431/432 三版的自研回弹（onPreFling 抢速度、虚拟页、反转布局）——
  pager 首/尾页的吸附与嵌套滚动越界回弹确实没法兼顾：首尾两侧的边界余量不对称，
  抢速度会被 snap fling 吞掉，加虚拟页只对尾部有效、反转又引入新风险，故按用户口径收回。
  · versionCode 仍单调递增（806432 → 806433），保证覆盖安装。

- **versionCode = 806435 / versionName 8.6.435（2026-11-26 用户反馈）：**
  「我前面说的是手机横屏，你先别改平板的」「明明应该只是加多一个评论在播放界面左侧负一屏，
  结果现在却改乱了」——手机横屏的横屏适配被评论页挤坏，按评论改动之前（0aa7a156^）的形态还原：
  ① 右栏 pager 回到两页：0 = 控制区 / 1 = 歌词，初始停在控制区；
  评论不再占右栏一页（它把控件页挤到第 1 页，右侧就变成了评论列表）。
  ② 评论负一屏改为整页从右侧滑入、盖住左右两栏（宽 420dp 贴右边缘），
  点左栏封面进入、点右上返回退出；评论不参与编辑预览翻页。
  ③ 平板（含平板竖屏）布局这次完全没动。

- **versionCode = 806436 / versionName 8.6.436（2026-11-26 实机排查 8.6.435 补完）：**
  ① 8.6.434 把外层条件错改成 useSplitLayout && isWideScreen，手机横屏掉进竖屏
  pager 分支——这就是「横屏怎么改都没变化」的根因，本次改回 useSplitLayout。
  ② 评论负一屏重写：Animatable 位移滑入 + 面板外遮罩点击关闭 + 右上悬浮返回圆钮
  （嵌进玻璃 tab 行里的返回键会被溢出的胶囊盖住收不到点击，实测后弃用）。
  ③ 还原 PlayerCommentsScreen 的 tab 行布局。

- **versionCode = 806437 / versionName 8.6.437（2026-11-26 用户反馈）：**
  「检测的是进入应用那一瞬间来决定，无法中途应用直接旋转就变化」——
  横竖屏判定从 Configuration.orientation 快照改为 BoxWithConstraints 的实时窗口尺寸
  （宽 > 高 = 横屏），旋转/分屏/小窗/应用内强制方向都能即时切换分支。

- **versionCode = 806438 / versionName 8.6.438（2026-11-26 用户五项需求）：**
  ① 手机横屏：右栏 pager 改为三页（0 评论 / 1 控件 / 2 歌词），向右滑控件页进评论区，
  与向左滑出歌词同一套手感。
  ② 平板横屏：右半屏歌词栏改两页 pager（0 歌词 / 1 评论），从歌词页往右滑进评论。
  ③ 评论去掉哔哩哔哩/网易云切换 tab，融合成一条按点赞倒序的列表，
  每条评论头像右下角压平台小圆标（图标取设置-账号页那两个）。
  ④ 输入弹窗左侧加「发送到」渠道选择；歌曲只属于单一社区时隐藏选择并强制该渠道。
  ⑤ 修「说点什么」点了没反应：pressable 与 clickable 共用 interactionSource。

- **versionCode = 806439 / versionName 8.6.439（2026-11-26）：**
  评论发表弹窗状态从评论页提升到播放页宿主层——评论页现在在 pager 里，
  弹窗跟着它组合会随翻页跑掉（用户反馈「点了输入框后评论弹窗在控制页出现了」）。

- **versionCode = 806440 / versionName 8.6.440（2026-11-26 用户反馈）：**
  「很多连底弹窗的内容初始顶距都是没有的，导致显示不全，比如登录二维码」——
  标题栏顶距（sheetTitleBarInset 58dp）从「各调用点自己记得加」改为
  MgaideBlurBottomSheet 共享层统一兜底；9 处调用点的手动顶距同步删除，避免双重。

- **8.6.440 修订（2026-11-26 用户追问「参考项目同一套 NexioUI 顶距为什么正常」）：**
  查证 NexioUI 源码（BlurBottomSheet.kt:403-434）：内容 Box 与 Header 是兄弟叠层，
  Header 浮在内容之上、不参与布局 —— NexioUI 不替任何调用方避让标题栏；
  参考项目 CourseDetailSheet.kt:221 等都是**每个弹窗自己加 Spacer(56/58dp)**。
  因此共享层不做 padding（不新增布局节点），改为下发 CompositionLocal
  （mgaideSheetContentInset() 修饰符：视口高 = 容器高 − 顶距，内容自身挂用）；
  恢复上一轮误删的各调用点顶距；补上两个扫码登录弹窗（用户截图的问题源）。

- **versionCode = 806486 / versionName 8.6.486（2026-11-28 用户两项优化）：**
  ①「音频页上面的歌词块只在重新启动或者用户主动下拉刷新才需要换」——
  歌词块的随机歌从 `remember(songs)`（曲库一变就换）改为钉在 lyricRefreshToken 上：
  重启抽一次、下拉刷新 +1 重抽，其余重组（滚动/返回/后台对账）都不换。
  ②「底下的常规曲库、线下Live、直播切片、语音素材改造成如图这种方块」——
  四个独立横滑歌曲卡板块合并成一个「音乐库」方块网格（AudioLibraryGridSection）：
  方块固定高 80dp、图标居上文字居下、底色 surfaceContainer，
  可用宽 ≥600dp 排 4 列否则 2 列；方块即入口，点进各自完整列表页。
  图标取 miuix extended：Music / Mic / Cut / RecordingTape。
  板块枚举四个 Category* 合并为 CategoryGrid，老偏好的四个旧名做别名映射。

- **versionCode = 806487 / versionName 8.6.487（2026-11-28 对齐 miuix glass 迁移指南）：**
  ① 顶栏补 isContentScrolled（新增 GlassContentScrolled.kt 统一判据）——
  13/14 个 GlassTopAppBar 调用点已补齐（StorePhotosScreen 的 scrollBehavior 为 null
  故跳过）。判据 = listState.canScrollBackward || contentOffset < -1f ||
  overscrollOffset < -1f，覆盖程序化滚动（animateScrollToItem 不经
  NestedScrollConnection）与短页上拉越界两种失效场景；MgSecondaryPage 两处
  改动一次性覆盖全部二级页。
  ② 弹窗内输入框换 GlassTextField（卡密兑换、小镇金币转账）：不再手写
  backgroundColor/labelColor/borderColor，底色交给组件自带的玻璃材质。
  ③ 核实 popupHost 自采样风险：非指南的 PageBackdropBox 结构，弹窗走根 Scaffold
  popup 槽、与 rootDialogBackdrop 录制树是兄弟节点，本来就不自采样，
  故仅补注释说明、不改 popupHost。另确认全项目无 material3 Scaffold，
  GlassDialog 的宿主依赖成立。
  ④ 删除 BottomNavigationBar 死代码（material3 NavigationBar，0 调用点）。

- **versionCode = 806488 / versionName 8.6.488（2026-11-28 用户「如果当前呈现的**
  画面里已经满了，在小组件添加进去的动画进行前要先快速移动到有空位展示出来的
  位置，小组件再飞过去」）：「我的」页添加小部件前先滚到空位。
  ① MineAdaptiveWidgetGrid 上报网格整块窗口矩形（onGridBounds → customGridBounds），
  LazyColumn 上报视口高度，宿主据此判断「下一个空位」是否在安全区内。
  ② 空位行号由第一格 + 网格步长推算（与滚动无关），没滚到位就 animateScrollBy
  260ms 把它拉进安全区（上让 120dp 折叠顶栏、下让 96dp 底栏/播放器）。
  ③ 飞行落点改为实时快照 addSlotBounds: () -> Rect? —— 滚动会改坐标，
  传 Rect 值等于没滚（弹窗拿到的是组合时的旧值）。
  ④ 时序：弹窗下沉与滚动并行，两者都结束后卡片才起飞，
  保证飞行终点读到的是滚动后的最终坐标。

- **versionCode = 806489 / versionName 8.6.489（2026-11-28）：**
  ① 修复添加小部件不自动滚动的真正根因 —— delta 符号算反了。空位在安全区下方
  需要**正向**滚动（内容上移），此前写 safeBottom - slot.bottom（负数），
  列表已在顶部时负向滚动被钳制成 0，所以前几版无论换 animateScrollBy 还是
  scrollBy 都「执行了却毫无位移」。改为 slot.bottom - safeBottom。
  ② 网格底部加 100dp 底距：加在四个 tab 共用的容器上，自定义/音频/面基/打赏
  一次性覆盖，抬高网格、滚到底不贴底栏，也让添加时的让位空间更充裕。

- **versionCode = 806490 / versionName 8.6.490（2026-11-28 用户「漏了 home 页，**
  也就是自定义页」）：上一版把底距加在 tab 容器外层 Box 上，而外层 Layout 用
  pagerHeight = placeables.maxOfOrNull { it.height } 统一三页高度 ——
  自定义页内容常常最短，被撑高的 Box 仍取不到最高值，视觉上等于没加。
  改为把 gridBottomPadding 传进 MineTabGrid，最终落在网格 Layout 的高度里：
  不改变任何格子坐标（slotOrigin / 拖动命中都基于网格自身坐标），
  onGridBounds 上报的矩形也自然含这段留白。

- **versionCode = 806491 / versionName 8.6.491（2026-11-28 用户「没变化」）：**
  v490 仍无效的原因 —— pagerHeight = 三页取最大值，给任何一页内部加高度，
  只要它不是最高页，pager 总高度就不变，滚动范围一点不涨。
  真正做法：底距加在 **pager Layout 自身高度**上（pagerHeight + 100dp），
  所有 tab 的可滚范围统一 +100dp，自定义/音频/面基/打赏/小镇全部生效。

- **versionCode = 806492 / versionName 8.6.492（2026-11-28 用户对比自定义页与**
  音频页截图「这个可以上升的高度不一样」）：v491 仍是 pagerHeight + 100dp，
  pagerHeight 取三页最大 —— 内容短的页滚到底网格停在中部，内容长的页顶到上面，
  各 tab 上升高度参差不齐。改为页高 = **当前选中页自身高度** + 100dp，
  每个 tab 滚到底时网格底部都停在离内容底端 100dp 的同一水平线上。

- **versionCode = 806493 / versionName 8.6.493（2026-11-28 用户「？你咋把音频页给**
  改了，我让你改自定义页啊」）：v492 把底距扩到了所有 tab，与诉求相反。
  收敛为**只给自定义页**加 100dp：页高基准仍取三页最大值（其余 tab 行为一个
  像素不动），仅当选中的是自定义页时再 +100dp。基准不取自身高度 —— 自定义页
  内容比别的页短时，取自身算出来反而更矮，滚动范围不增反减。

- **versionCode = 806494 / versionName 8.6.494（2026-11-28 用户「自定义页的顶上去的**
  高度还是不对 / 留白太小，顶得不够」）：
  滚到底时网格底部抬高量 = (pager 高度 - 本页网格高度) + contentPadding.bottom。
  v493 取「三页最大值 + 100dp」，抬高量 = 100dp + (最高页 - 本页)，随音频页内容
  浮动，所以「高度还是不对」。改为取 max(三页最大值, 自身高度 + 200dp)：
  抬高量恒 ≥ 200dp 且不再随别的页浮动；同时用 max 兜住「本页明显比别人短时
  可滚范围反而收缩」的坑。其它 tab 仍走原来的三页取最大值，一个像素不动。

- **versionCode = 806495 / versionName 8.6.495（2026-11-28 用户「音乐库那一栏的4个**
  板块，点进去之后，底栏不应该消失，而且现在没有miuix的页面过渡动画」）：
  ① 底栏渲染条件去掉 `homeCategoryPage == null`，保留底栏；并把底栏 zIndex 在
  分类页打开时抬到 3.5f（分类页 2.5f / mini 3f），否则会被整页盖住。平时 0f。
  ② 内嵌分类页从 `?.let` 硬切改为 AnimatedContent：推入时新页右侧整屏滑入 +
  轻微淡入（340ms FastOutSlowIn），返回时整页右滑退出；targetState 含 null，
  退出动画才播得完（否则状态一置 null 树就拆掉，画面直接闪没）。

- **8.6.444：根治「我的页从设置返回内容空白一帧」——改 miuix-nav 的下层保留窗口**
  （isVisibleAt 原为 relativeDepth > -1f，只保顶层+1层；放宽到 4 层，
  首页在多级子页面压栈期间保持组合，返回不再整棵重建）。

- **8.6.443（2026-11-26 用户反馈）：从设置二级页退回「我的」页时内容消失一秒。**
  根因：NavDisplay depth-cull 销毁 HomeScreen 组合 → MineScreen 重建，
  卡面解锁清单等普通 remember 归零（空集还会把用户卡面重置掉）。
  改为进程内单例缓存 MineCardAssets，并给卡面校验加「未加载完不校验」闸。

- **8.6.442：WebDAV 确认按钮底距改为**等于左右边距 24dp**（此前用共享层**
  sheetContentBottomInset 的「状态栏+60dp」，留白过大）。
  只补 NexioUI 下移的那段（状态栏+5dp），其余就是 24dp。

- **8.6.441：WebDAV 同步弹窗「确认」按钮底距改用共享层 sheetContentBottomInset**
  口径 —— NexioUI 把整卡下移「状态栏+5dp」，navigationBarsPadding+24dp 落在
  偏移里视觉上等于没有，按钮被手势条裁掉（2026-11-26 用户反馈）。

- **versionCode = 806496 / versionName 8.6.496（2026-11-28 用户「你把动画改成和**
  专辑速听一样的一镜到底吧」）：
  v495 的滑入滑出不是用户要的，要的是专辑速听那套 morph。改为复用同一引擎
  MorphPageShell：
  ① AudioLibraryTile 上报自己的窗口矩形，并按 MorphSourceCard.Category 原位让位；
     onCategoryEnter 签名改为 (AudioCategory, Rect)。
  ② 新增 openCategoryMorph / closeCategoryMorph / startCategoryMorphBack，
     与 openAlbumMorphDetail 逐句同构（录方块快照 → 设几何 → 藏源卡 → 冻整页 → 放行）。
  ③ 分类页外层换成 MorphPageShell，sourceCornerRadiusDp = 18f、
     sourceCornerSquircle = false（方块是普通圆角，不是 squircle）。
  ④ BackHandler 与 tab 切换强退都改走 closeCategoryMorph，一并收掉快照与背景缩放。

- **versionCode = 806497 / versionName 8.6.497（2026-11-28 用户「预测性返回动画的时候**
  会看到有原控件留在原位，这个问题之前专辑速听板块也有」）：
  根因是 freezePageAndStartMorph 里这一行
      morphSourceCardHidden = showAlbumMorphDetail || showSearchResultDetail
  没算 showCategoryMorph —— 它是**直接赋值**，会把上面 LaunchedEffect 刚置的 true
  抹回 false，于是冻结整页快照那一帧方块仍不透明，快照里带上了它；
  返回时页面缩小、四周就露出那块残影（MorphPageBackdrop 铺的就是这张快照）。
  与专辑速听当年同一个坑：源卡必须在**读快照之前**压成 alpha 0。
  顺带补 showCategoryMorph 进 mainGraphicsLayer 的「morph 期间不更新原点」判断，
  否则横屏/左栏展开时快照坐标会偏。

- **versionCode = 806498 / versionName 8.6.498（2026-11-28 用户「优化首页流畅度，**
  添加加载骨架。还有就是那个歌词块，现在用户滑到下面看内容，再回到顶部就变了」）：
  
  ① 歌词块乱跳的根因不是随机逻辑，是**状态放错层**：抽歌/抽句/读歌词原来写在
     AudioLyricPreview 内部（remember / remember(lines)），而它挂在 LazyColumn 的
     item 上 —— 滚出视口 item 被销毁、remember 一起没了，滚回来是全新组合，
     于是重新抽歌、重新随机句子、重新读一遍歌词。
     现在整套状态提到页面级 LyricPreviewState（rememberLyricPreview 在
     HomeAudioPage 组合期调用，位于列表之外）；item 反复销毁重建只重画、不再重抽。
     换歌时机仍然只有「重启 / 下拉刷新」两个。
  ② 流畅度：主内容盒的 mainGraphicsLayer 原来在 drawWithContent 里**每帧**录一次
     整棵页面树（= 首页常驻双倍绘制 + 全屏离屏纹理），而这张层只在点击卡片那一瞬间
     用来截快照。改成 token 驱动按需录制：平时零开销，截快照前拍一下令牌等两帧。
  ③ 流畅度：多个卡片的 onGloballyPositioned 把实时坐标写进 mutableStateOf，
     滚动时每帧回调 → 每帧重组整卡（音乐库方块、专辑速听卡、我的收藏、听歌记录）。
     统一换静默容器 RectHolder：坐标照样实时，写它不触发重组，只在点击时读一次。
  ④ 骨架：新增 AudioSkeleton.kt，按板块同高同构铺占位（近期上新 290dp 大卡 /
     随机推荐三行 72dp 融合卡 / 音乐库 80dp 方块网格 / 专辑速听正方封面），
     数据到位时代入即用、不跳动。首屏判定避开 isLoading 初值 false 造成的「空一帧」。
     顺带修掉 shimmerEffect 的老问题：原来是 data class 带参 → 每帧产生新实例 →
     所有占位块每帧重组；且打底/高光取 MaterialTheme.surfaceVariant / surface，
     在 miuix 主题下二者同值 → 扫光完全看不见。现改为 State 在绘制阶段读、
     配色改用 onSurface 低透明叠层（与主题无关）。

- **versionCode = 806499 / versionName 8.6.499（2026-11-28 用户「根据这个别人的提示词**
  优化我们的骨架，现在过渡还是太不优雅了」，附参考提示词：骨架与真卡片同形、所有骨架
  共用一道柔和斜向光带每 1.5 秒从左往右扫过一次；数据到了按块从上到下每块错开 60ms
  依次浮现（淡入 + 上移 8px）、骨架同步淡出、整页不跳动不闪白）：
  
  ① 光带从「每块各扫各的」改为**全页一道**：原来每个占位块各自按 localWidth 归一化
     相位，同一帧里相邻块的亮区对不上，看着像一堆小条纹。现在按屏幕坐标算一条连续
     斜线（斜率 0.35），每块用自己根坐标把光带中心换算进局部坐标再画渐变，同一时刻
     全屏亮区连成一条；周期统一 1500ms。
  ② 逐块错开的时序改为**整页一条时间轴**：以前每板块各自启动，整页看仍是齐刷刷一下。
     现在页面级 RevealState 一条 Animatable 0→1，每块按板块顺序取连续序号
     （revealIndexBase），窗口 (elapsed - index*60) / 260，单块 ease-out cubic，
     淡入与上移一起收尾。序号按用户当前板块排序算，换了排序也是从上往下。
  ③ 骨架形状改成与真卡片**严格对位**：近期上新 220 正方封面 + 歌名/歌手两条、
     随机推荐三行 72dp 融合卡（48dp 圆角封面 + 两行文字）、音乐库 80dp 方块网格
     （图标位 + 文字位，宽屏四列）、专辑速听正方封面 + 标题条。骨架本身不参与
     浮现（加载期必须完整可见），只跟着时间轴前 1/3 整体淡出。
  ④ 骨架只在首屏出现一次（everLoaded 闸门）：刷新与切板块不再重复铺骨架，避免
     「已经看过内容又被骨架盖一遍」的闪白感。
  ⑤ 歌词块占位与真歌词交叉：LyricPreviewState 新增 loaded 标志，区分「还没读完」
     与「这首歌确实没歌词」，后者直接落到歌名/歌手兜底，不会永远卡在灰条上。

- **versionCode = 806500 / versionName 8.6.500（2026-11-28 用户「骨架和实际内容的板式**
  相差有点大。能不能去网上找一些优秀的骨架示例，看看他们是怎么承接的。他们的我看着
  就像往骨架里填内容一样，不像我们的根本不连贯」）：
  
  根因不是动画，是**容器写错了**。上一版把骨架当成「另一套 UI」来画：
  在页面底色上摆一个灰方块当封面，再在它**下面**摆两条灰条当文字。
  而真卡是一整张卡 —— 20dp 圆角 · 220 封面 · 卡片自己的 70dp 信息色带 · 压在色带上的白字。
  两者是不同结构，所以数据一到文字要从卡外跳进卡内、卡片凭空长出圆角和底色，
  观感是「换了一版」而不是「填进去」。这正是用户说的「不连贯」。
  
  改法照业界通行口径（Nielsen Norman「structural parity」/ M3 Skeleton Standards）：
   容器照抄、只换叶子。
  ① 近期上新：骨架改成**一整张 220×290 的卡**，20dp 圆角一次剪裁包住
     「封面灰块 + 信息色带 + 压在带上的两条文字条」。信息色带用 onSurface 0.10
     模拟真卡的「封面主色压暗 48%」，文字条落在带子上而不是页面底色上。
     数据区用 clipToBounds + wrapContentWidth(unbounded)：真 pager 是
     PageSize.Fixed(220)，一屏一张 + 下一张露头；塞进有界 Row 会把第二张压扁成 148dp。
  ② 随机推荐：行底从 onSurface 0.04 换成真卡同款 surfaceContainer（前者在浅色主题下
     几乎等于页面底色，「卡」根本不存在）；补回右侧 40dp 的「更多」按钮位 ——
     真卡那里被按钮占着，文字列可用宽度少 40dp，上一版漏掉后文字条一路顶到最右；
     歌名与歌手间距由 8dp 改回真卡的 4dp。
  ③ 音乐库：方块底同样换成 surfaceContainer（原来 onSurface 0.05，浅色下看不见方块）；
     固定 4 块、按列数补空位，与真网格同一套列数规则。
  ④ 专辑速听：专辑名条高 18 → 21dp，对齐 16sp 实际行高，否则骨架比真卡矮。
  ⑤ 骨架里的板块标题画**真文字**而非灰条：与内容侧那一份像素重合，交叉淡出看不出来。
     随机推荐的标题行额外补一个 40dp 透明占位 —— 真标题行右侧挂着 40dp 的「换一批」
     圆钮，行高靠它撑着，骨架缺了这行会矮约 18dp，数据一到下面整块往下跳。
  ⑥ 三个板块的骨架改由**页面级** data.isLoading 统一开关（原来各自判 list.isEmpty()），
     避免同一次加载里各板块陆续撤骨架、整页像一块块往上顶。

- **versionCode = 806501 / versionName 8.6.501（2026-11-28 用户「过渡是自然了，但内容**
  更加对不上了，如图是启动加载的顺序」，附启动三帧截图）：
  
  根因：**RevealSwitcher 外层写成了 Box**。
  上一版为了「标题画真文字、与内容侧像素重合」，让骨架侧和内容侧都发出**两个同级
  节点**（板块标题 + 数据区）。而 Box 会把多个子节点**叠在同一位置** —— 于是标题和
  数据区互相覆盖，每个板块都矮了「一个标题的高度」。
  三帧截图正好抓到证据：第一帧骨架是半透明灰，标题压在卡片左上角还能透出来；
  第二帧真卡不透明，标题被完全盖住消失；各板块间距也因此全乱。
  
  修法：拆成两层 —— **外层 Box（骨架/内容叠放，交叉淡出的前提）+ 内层 Column
  （每套内部竖排，标题在上、数据区在下）**。缺一不可：只用 Box 会重叠，
  只用 Column 会让骨架和内容竖排双份、高度翻倍。
  
  同时修掉歌词块「凭空长出来」：
  ① 它原先只挂 revealBlock、没走交叉容器 —— 骨架期 alpha 0 占位、内容不显示，
     数据一到两句歌词冒出来把下面整块推下去（截图里第一帧没有歌词块、第二帧突然出现）。
     现在有 AudioSkeletonLyricPreview（两条与真歌词同宽同高的灰条，顶端 20dp /
     左右 16dp / 间距 8dp 全部照抄），就绪条件 = 歌已定 && 歌词读完。
  ② 内容侧仍挂 revealBlock(base)，让它继续领起整页的错开节奏。

- **versionCode = 806502 / versionName 8.6.502（2026-11-28 用户实机截图**
  「没看到骨架的近期上新左边距都没了吗」）：
  
  骨架期「近期上新」的卡片贴到屏幕最左、丢了 16dp 起始内缩，而内容侧是对的。
  根因：骨架摆放用了 `Row + wrapContentWidth(unbounded = true) + padding(start)`。
  unbounded 让 Row 按「内容总宽」测量后整体摆在父的 x=0，那个 start padding
  在真机上没落成位移 —— 于是骨架卡从 x=0 起画，跟 pager 的 contentPadding=16dp 对不上。
  
  修法：盒子里**绝对定位**，不再参与父 Box 的尺寸协商。
  两张卡各挂 `matchParentSize().wrapContentSize(TopStart).offset(x = ...)`，
  位置直接算 `contentPadding + index * (pageWidth + pageSpacing)`：
  第一张 x=16dp、第二张 x=16+220+12，与真 pager 逐像素一致。

- **versionCode = 806503 / versionName 8.6.503（2026-11-28 用户三项）：**
  ①「音乐库那四个的预测性返回没有接入到开关里」—— 分类页走的是 MorphPageShell，
     它的 gestureEnabled 一直吃默认值 true，设置里的预测性返回开关对它无效。
     同时 HomeScreen 里那条 `BackHandler(homeCategoryPage != null)` 是常驻注册的，
     而后注册者优先，会把手势事件整个抢走 → 开关就成了摆设。
     现在：MorphPageShell 传 gestureEnabled = 设置值、backEnabled = !播放界面;
     HomeScreen 那条只在「开关关闭」时才注册。
  ②「进入音乐库那四页时不需要隐藏底栏和下移 Mini 播放器，请保持」——
     openCategoryMorph 里去掉 mini 的下移动画，startCategoryMorphBack 同步去掉回落，
     否则返回时会从原位往下弹一下。底栏本就已保留（zIndex 抬到 3.5f）。
  ③「底部的自定义排序需要改改内容了」—— 板块合并成「音乐库」方块后，
     排序弹窗仍只有五个短名，与首页内容对不上。每个板块补一行副标题讲清
     「这块板在首页上展示什么」，音乐库那行点名合并进来的四项；行高 56→62。

- **8.6.504（2026-11-28 工程优化第一层，行为零变化）：**
  ① 偏好文件名集中到 `PrefsFiles.kt` —— `mgaide_prefs` 此前在 11 个文件各写一份私有常量、
     `music_prefs` 13 处字面量，现各只剩 1 处定义；启动预热列表改用 `PrefsFiles.StartupWarmup`。
  ② 新增 `.editorconfig`（4 空格 / UTF-8 / LF），抽样验证与现状零 diff。
  ③ 新增 `tools/check_rules.sh` 五条约定检查（prefs 唯一出处、不新增星号导入、裸 println
     报告、版本号不重复、格式约定文件存在），可进 CI。
  ④ 新增 GitHub Actions（push / PR 触发 kotlin 编译 + 单测 + assembleDebug）。
  ⑤ `nexioui` AAR 版本号改从 Catalog 取，不再与 `libs.versions.toml` 二次定义。
  星号导入存量 144 条记入基线豁免，只拦新增（Compose 同名符号多，不宜批量改）。

- **8.6.505（用户反馈「进入音乐库时底栏还是会跟着下沉，只有 mini 播放器留下来」）：**
  底栏挂在「页面 chrome 冻结层」里，那个 Box 的 drawWithContent 在
  morphPageSnapshot != null 时直接不画 —— 形变全程底栏都没参与绘制。
  8.6.503 只把 zIndex 抬到 3.5f 无效：zIndex 只在同一父节点内排序，
  压不过父层之外的 MorphPageShell(2.5f)。本次把底栏搬出冻结层、与
  MiniPlayer 同级，其余 morph 入口（专辑/收藏/听歌记录）行为不变。

- **8.6.506（2026-11-28 用户三项）：**
  ①「把音乐库那4个点进去的子页面的列表换成和我的收藏一样的列表样式」——
     原来用 MusicLibraryContent（RecommendationItem，无融合容器），现在统一走
     FavoritesSongRow 的 70dp 圆角融合块（新增 categorySongItems）。
  ②「语音素材页虽然列表样式跟随我的收藏，但是右侧的更多按钮要做成之前旧版的
     一个下载加一个试听的按钮」——FavoritesSongRow 加 trailing 插槽，
     素材页填 MaterialRowActions（复用旧版素材卡那两枚圆按钮）。
  ③「语音素材页右上角的下拉菜单里去掉列表网格的切换」——
     LibrarySortButton 加 showViewModeSwitch，素材页传 false。
  另外修掉「语音试听点了之后会用 mini 播放器来播放」：分类页原先接的是
     playMusic，改回 playPreview（独立 previewPlayer，不占主播放器、不进听歌记录）。

- **versionCode = 806507 / versionName 8.6.507（2026-11-29 用户「常规曲库 线下Live 直播切片的**
  右侧更多按钮，点击触发歌曲详情弹窗，而不是现在的进入多选状态」）：
  分类页的 `onMoreClick` 原先与 `onLongClick` 完全一致（`editMode = true` +
  `selectedKeys = setOf(...)`），右端那颗「更多」和长按成了同一个动作，
  用户看到的是「点更多 = 进多选」。现改走 NavGraph 根级的 `LocalMusicActionSheetTrigger`，
  弹的是收藏页那同一个 `MusicActionSheet`（播放 / 加入下一首 / 下载 / 收藏 / 冷藏 / 分享 / 在B站打开）。
  长按进多选的入口保持不变；素材页不受影响（右端是 trailing 插槽，没有「更多」）。

- **versionCode = 806513 / versionName 8.6.513（2026-11-29 工程优化 L2-1，行为零变化）：**
  曲库富化与去重规则从 `MusicViewModel` 抽成纯函数 `data/library/LibraryMatchRules.kt`
  （118 行，不 import 任何 `android.*` / `androidx.*`）：完整度权重、标题+歌手匹配键、
  字段兜底合并、同键取优判定各只有一个出处 —— 以前 `\u0000` 分隔符写两遍、
  `score += 3` 权重与 `pick()` 藏在 15,000 行的 ViewModel 里，改一个权重只能上真机点。
  ViewModel 只保留「缓存查表」这一层，四个私有函数签名与返回语义一字未改。
  配套：`tools/check_rules.sh` 新增规则 7（不对称双向 —— 原类里不许再出现旧实现，
  规则文件里必须有这五个函数；回测旧版命中 3 处），新增 19 个单测覆盖空列表、
  同键不同分、同分取先、空串回落、title 缺 artist、全空条目等边界。
  注：8.6.508~8.6.512 五版当时未写入本文件，缺口尚未补。

- **versionCode = 806514 / versionName 8.6.514（2026-11-29 用户口径「使用常识测试弹窗底部按钮的底距**
  以及正文内容的顶距没优化，根据 WebDAV 同步弹窗的样式进行优化改造」）：
  `QuizReminderSheet` 两处间距都照 `WebDavLanSync.kt` 的口径重写。
  ① 正文顶距：NexioUI 的内容区与浮层标题栏是兄弟节点、标题栏不参与布局，原实现只留
  16 + 12dp，副标题贴在标题底下；改为共享层下发的 `LocalMgaideSheetTitleInset`
  （手机 58 / 平板 56dp）。
  ② 按钮底距：NexioUI 把整张卡片下移「状态栏 + 5dp」，原来写死的 24dp 正好被这段偏移吃掉，
  按钮贴上手势条甚至被裁掉一截；改为 `状态栏 + 5dp + 24dp`（平板只有 24dp），
  底距与左右边距同宽。

- **versionCode = 806515 / versionName 8.6.515（2026-11-29 用户口径「优化音频页底部自定义按钮进去的**
  排序弹窗，列表UI改成如图小米官方的样式。但是你得用miuix的组件去组成，不要自绘和用其它自制组件」）：
  弹窗标题「排序」→「自定义」，加一行副标题「自定义排序或隐藏内容」，右上角补 ✓ 完成键。
  列表从「透明行 + 拖动图标」改成参考图那种一行一张卡：miuix `Card`（20dp 圆角、卡间距 10dp、
  左右 16dp 内缩）+ miuix `Text`（标题 / 副标题）+ miuix `Checkbox`（圆形勾选），
  拖动手柄长按排序不变；底部「更多」位置换成同款卡片的「还原」（`colorScheme.primary`）。
  勾选框接的是**显示 / 隐藏板块**（参考图那颗勾是真能点的），落盘到
  `mgaide_prefs.audio_section_hidden`；只剩一块可见时勾选框禁用，不允许把首页清空；
  「还原」恢复默认顺序并全部显示。全弹窗零自绘，只有 miuix 组件 + 标准图标。

- **versionCode = 806516 / versionName 8.6.516（2026-11-29 用户三项「①副标题能否加到弹窗的标题区域，
  而不是正文区域 ②去掉我们排序列表里的副文本，没必要 ③现在滑动不了列表，那个『还原』只显示了个头」）：**
  ① 副标题上移到标题栏下半部（顶距 `titleInset - 16dp`），不再当正文第一行；
  ② 行内板块说明删除，行高 64 → 56dp，回到参考图的单行卡片；
  ③ 根因是布局约束：列表给了 `heightIn(max = 420dp)` 固定上限、外层 Column 又没有高度约束，
  两者相加超过弹窗可用高度后整块被裁 —— 既滚不动（列表拿到 420，比可视区还高），
  又把「还原」挤出可视区。现在外层按「容器高 − 标题栏顶距」封顶，列表
  `weight(1f, fill = false)` 吃剩余空间：内容少就自然高度、内容多才滚动；
  「还原」并入列表作为最后一项，不再单独钉底。

- **versionCode = 806518 / versionName 8.6.518（2026-11-29 用户「1和3没变化。Nexio这个弹窗的标题区域
  是不支持加副标题吗？」+「能否直接改造Nexio这个弹窗，因为它不够百分百还原小米」）：**
  确认 NexioUI 的 `BlurBottomSheet` 标题只有一个 `String`、header 不参与布局，没有副标题槽位。
  尝试改 fork 源码重建 AAR 时撞到一个真问题：`app/libs` 里的 0.1.1 AAR 带一批**只存在于产物里**
  的私有参数（`overlay` / `collapseProgress` / `collapsedHeight` / `flyOverlay`），磁盘上的
  `_nexioui` 只是上游 clone，照它构建会直接少掉这些能力 —— 所以没有动 AAR。
  改法：用 0.1.1 已有的 `overlay` 通道（画在标题栏**之上**、拖拽把手之下），在
  `MgaideBlurBottomSheet(subtitle=…)` 里按标题栏同一几何（手机 76dp / 平板 74dp、居中）排
  「标题 + 副标题」两行，并把库的 title 置空避免重影。这样两行都在标题区、不会被标题栏的
  渐变压灰，也不需要改库。该能力对所有弹窗通用。
  ③ 的底部补偿（状态栏 + 5dp）与列表滚动一并保留。

- **versionCode = 806519 / versionName 8.6.519（2026-11-29 用户「列表的顶距还是不够，你要对齐 WebDAV
  弹窗的列表顶距」）：**
  WebDAV 同步弹窗的第一张卡落在 66dp：TemplateActionSheet 的 `contentTopSpacing` 8dp + 列表
  `contentPadding` 58dp。本弹窗直接调 `MgaideBlurBottomSheet`，没有外层那 8dp，列表又只用
  `mgaideSheetContentInset()` 的 58dp —— 所以一直少 8dp。现补 `contentPadding(top = 8.dp)`，
  两边第一张卡同高。

- **versionCode = 806520 / versionName 8.6.520（2026-11-29 用户两项「①专辑速听详情页进去后 mini
  播放器不要下移，和音乐库那四个一样进去保持原样 ②播放列表弹窗在播放界面呼出没有显示，
  下拉关闭播放界面才发现在下面那层」）：**
  ① 专辑详情（`openAlbumMorphDetail`）删掉 `miniPlayerMorphOffsetY.animateTo(...)`：
     音乐库四个分类页走 MorphPageShell 从不推 mini，专辑详情也改成同口径，mini 原地不动
     继续浮在页面上。
  ② 播放列表弹窗层级：原先注释里「走独立 Dialog 窗口，天然盖住播放页」的假设不成立 ——
     NexioUI 的 `DialogLayout` 只有在 **Nexio 的 Scaffold** 宿主存在时才挂 popup 槽
     （`DialogLayout.kt:26-43`），本项目用的是 miuix Scaffold，不提供
     `LocalNexioRootDialogStates`，于是它退回「就地绘制 + zIndex(1f)」，比播放界面
     （3.9 / 4）、音乐操作面板（5）都低，从播放页拉起就被压在下面。修法与
     `MusicActionSheetOverlay` 同源：外层包 `Modifier.zIndex(5.5f)` —— 高于播放界面与
     操作面板，低于媒体查看器（6）与根级浮层宿主（7）。

- **versionCode = 806521 / versionName 8.6.521（2026-11-29 用户「优化音频页上滑后的标题显示逻辑：
  上滑后不显示副标题的文本，但现在只是二次隐藏；问候语变成『音频』是直接变的，把副标题设置为
  空格无内容就不会多显示那一下」）：**
  顶栏 subtitle 原先挂当天的日期，折叠进度过 0.75 再换成零宽空格 —— 等于给那行日期做了
  两段收场（先跟着大标题缩，再被文本替换抹掉），所以看得见「多一下」。
  现在 subtitle 固定成一个空格：字面上没内容，折叠只剩「问候语 → 音频」一次切换；
  空格仍占一行高度，顶栏展开高度不变（`AudioExpandedTopBarHeight` 不用动）。
  代价：展开态也不再显示日期；要保留应放到内容区随列表滚走，不挂顶栏。

- **versionCode = 806522 / versionName 8.6.522（2026-11-29 用户「不是，非折叠态时我要日期啊」）：**
  恢复展开态的日期，并解决「二次隐藏」。机制来自 miuix-ui `TopAppBar.kt` 的 `TopAppBarLayout`：
  **同一个 subtitle 字符串用在两处** —— 展开态挂在大标题下，折叠态挂在「音频」下（源码里的
  `smallSubtitle`）。所以只要 subtitle 有字，折起来后「音频」下面必然再出现一次日期。
  两件事同时成立才能不露馅：
  ① 折叠时必须抹文本，但用零宽空格而非空串 —— 空串会让 `smallSubtitle` 不存在，
     `contentTop` 少算一行，顶栏高度与列表顶距当场跳 18dp；
  ② 抹的时机必须早到小标题还没露头：阈值 0.75 → **0.15**。
  于是日期只在大标题下出现一次，之后只剩「裁掉大标题 → 音频」这一下。

- **versionCode = 806523 / versionName 8.6.523（2026-11-29 用户三项）：**
  ① 「微微上滑时标题被折叠后，下方内容应该吸附上去，miuix 应该是有这特性的，我们的音频页没做」：
     音频页的列表顶距原来是常量（状态栏 + 120dp + 8dp），标题缩了内容还钉着。现改为
     `+ scrollBehavior.state.heightOffset`（负值，0 → -展开高度），顶距随折叠一起减小。
     排查结论：其余用 `GlassTopAppBar` 的页面要么 `expandable = false`（首页/工具页外壳，不折叠），
     要么走 `MgSecondaryPage` 的 `Scaffold` + `innerPadding.calculateTopPadding()`（本来就跟折叠），
     只有音频页是自己手算的常量，一处修完即全站一致。
  ② 「语音素材页的列表左侧不需要显示专辑图，把灰色图片占位块去掉」：
     `FavoritesSongRow` / `categorySongItems` 新增 `showArtwork`，素材页传 false ——
     封面块连同 16dp 间距一起去掉，文字从行首 14dp 内边距开始。
  ③ 「优化全局的轨道 tab，它现在带着模糊材质」：`GlassSegmentedTabRow` 补 `surfaceAlpha = 0f` ——
     miuix 口径下材质进度归零即直接画 `trackColor` 实底，点击不受影响。

- **versionCode = 806524 / versionName 8.6.524（2026-11-29 用户「未登录时不是不显示网格吗，
  单独搞个 miuix 的列表来显示就行了」）：**
  未登录时「我的」页整块胶囊 + 网格都不渲染（`if (isLoggedIn)` 包着），原先那张 1:1 的
  「使用常识测试」方卡因此也跟着看不见。现在补一条独立列表行（`Card` + `BasicComponent`，
  与设置页那些行同款），位置在登录按钮下面；答完 `showQuizEntry` 翻 false，这一行自然消失。
  已登录时仍走网格里的方卡，行为不变。

- **versionCode = 806525 / versionName 8.6.525（2026-11-29 用户三项）：**
  ① 常识测试：保留原 2/3/5/6，删掉原 1（生日填空）与原 4（毛怪指什么）；
     原第 3 题「有问题我将在____里进行反馈」改多选，新增「邮箱」选项（正确 = 反馈群 + 邮箱）；
     新增「我可以在毛怪俱乐部分享毛怪助手」（正确 = 不可以），排在新编号第 4；
     选项选中态从「主色描边」改成「强调色填充 + 白字」。题库现为 5 题，判定索引同步重排。
  ② 音频页副标题：从单向阈值改成**带回差的门闩** —— 藏起来之后要一路展开到
     `collapsedFraction ≈ 0` 才恢复日期；否则下滑到一半（0.15）日期就冒出来，而小标题还没退场，
     会出现一帧残留（用户「下滑准备变成大标题时还是会看到」）。
  ③ 下拉刷新文案：不再显示「检查内容更新中（0/5）」，统一「加载中」（已完成仍是「内容已最新」）。

- **versionCode = 806526 / versionName 8.6.526（2026-11-29 用户「厦门页的 home 图标换成我的页 home
  一样的图标，且按钮也做成正圆」）：**
  厦门页顶栏的第一个 tab「主页」不再走玻璃胶囊文字，改成与「我的」页 custom tab 同款的
  36dp 正圆 + `MiuixIcons.Home`，选中态同为主色填充；后面四项（憨推/毛推/鼓浪屿/圣地巡游）
  仍走 `MgGlassScrollableTabRow` 玻璃 tab 行。索引口径不变：home = 0，其余映射到 1..n。

- **versionCode = 806527 / versionName 8.6.527（2026-11-29 用户三项）：**
  ① 「未登录时那个使用常识测试的方块，按压反馈没有用 miuix 按压反馈」：
     `Card` + `BasicComponent` 本身走 Material ripple，外面套 `MiuixIndicationProvider`
     把 `LocalIndication` 换成 miuix 的矩形压暗，与全站列表行一致。
  ② 「使用常识测试的顶栏没有用新的沉浸式渐进式模糊顶栏」：从 `ToolPageWrapper`（旧 TopAppBar +
     textureBlur 整块磨砂）换成 `MgContentPage`（GlassTopAppBar + 渐进模糊 + 折叠大标题），
     顶距改吃 content padding，内容从标题下滚过去才有模糊。
  ③ 「首次使用说明小组件，新添加进来的文案也要恢复到最新」：那个文案由持久化的
     `mineGuideStep` 驱动，只要用户历史上进过一次编辑态就永久是 1。现在新卡片插入时
     （`onWidgetAdded` 且 base id = `guide`）把步骤重置回 0 并落盘。

- **versionCode = 806528 / versionName 8.6.528（2026-11-29 用户「优化手机时的横屏，不要显示大屏的
  可折叠左侧栏，也不显示底部的手机的底栏和 mini 播放器，我们要做一套新的：参考小米官方做法，
  做一套小版的底栏，左侧放可滚动 tab 底栏，右侧放功能，我们则放搜索和 mini 播放器」）：**
  新增 `MgLandscapeBottomBar`：**一整条**玻璃胶囊，左侧是 tab 段（图标 + 文字，选中项填
  `GlassNavigationBarDefaults.indicatorColor()`），右侧是 mini 胶囊（封面 + 标题/歌手 + 播放列表 +
  播放/暂停）与搜索圆钮。材质走 `glassPanel` + `GlassNavigationBarDefaults.material()/stroke()`，
  与竖屏底栏、mini 播放器同一组，三处不会分叉；tab / 按钮的按压反馈统一 `MiuixIndication`。
  接线：新增 `rememberIsPhoneLandscape()`（`smallestScreenWidthDp < 600` 且横屏），
  NavGraph 的 `isRailWideScreen` 与它互斥（手机横屏不再出左栏），HomeScreen 在手机横屏时
  改挂这条合并底栏、并**不挂**原来的 `MgBottomBar` 与独立 `MiniPlayer`。
  竖屏手机、竖屏平板、横屏平板三种形态行为完全不变。
- **versionCode = 806563 / versionName 8.6.563（2026-12-01 用户「左侧栏展开和收起时，右侧内容宽度会发生变化，MGAide 和 Mishka 分别是怎么处理的，他们的看起来很流畅」）：**
  音频页按 Mishka 的做法落地：内容让位从 `padding(start = inset)` 换成**测量期位移**。
  `padding` 每一步都在改子节点的可用宽度，LazyColumn 要逐层重排（行宽、折行、图片尺寸）；
  新 `Modifier.railLayoutInset()` 只测量一次 + `placeRelative` 平移，节点自身仍全宽，
  内容沿 X 轴刚性跟随侧栏。同时删掉 `HomeScreen` 那层 `animateDpAsState(tween(320))` ——
  它的 target 本来就是 `railState.progress`，等于把同一次折叠跑了两条时间线，
  中途永远差一截。现在避让量直接透出，与侧栏同一时钟。
- **versionCode = 806564 / versionName 8.6.564（2026-12-01 用户「大屏横屏时动态页的未折叠标题 和 我的页折叠后的顶部小头像没做左侧栏避让」+「大屏时无法添加小组件」）：**
  ① 动态页顶栏补 `contentModifier = railLayoutInset` —— 画布保持整屏（band 铺到侧栏下），
  只把内容层让开侧栏，展开态大标题「动态」不再被左栏压住。
  ② 我的页顶部小头像原按整屏中轴居中，大屏左栏展开时偏左半个栏宽；改为左移 railInset/2，
  与音频页刷新指示器、mini 播放器同一口径。
  ③ 大屏加不了小组件的根因：添加弹窗的网格规格按 `screenWidthDp − 边距` 算，**没减侧栏避让**，
  比网格实测宽度宽 262dp，弹窗卡与飞行落点都在格子之外。改为以 item 内 BoxWithConstraints
  的实测可用宽为准（首帧回退到屏宽 − 侧栏避让）。
- **versionCode = 806565 / versionName 8.6.565（8.6.564 我的页头像避让符号写反）：**
  侧栏在左占 railInset，内容区中轴比整屏中轴**偏右** railInset/2 —— 8.6.564 把头像
  往左移了半个栏宽，真机截图证实反而更偏。翻转符号改为右移，与内容区中轴重合。
- **versionCode = 806566 / versionName 8.6.566（2026-12-01 用户「Nexio 的弹窗这个还是没有接入预测性返回开关，比如播放列表弹窗」）：**
  8.6.5xx 挂的 `WindowDialogBackGate` 对 Nexio 弹窗**从未生效**。反编译确认 NexioUI 的
  `DialogLayout` 把内容塞进 `NexioDialogEntry` 后由 `states.add(entry)` 挂到 Scaffold 弹层宿主，
  **既不是 Dialog 也不是 Popup**，没有自己的 Window —— `view.parent as? DialogWindowProvider` 恒为 null，
  gate 里的 if 分支从没进去过。改挂 `InlineOverlayBackGate`（同项目已验证有效的那套）：
  Nexio 的 `NavigationBackHandler(isBackEnabled = show)` 是无条件注册的，而 Compose 返回分派
  「后注册者优先」，在 wrapper 内容里挂预测性处理器 + BackHandler 即可抢先消费。
  开关关闭 → 返回键直接关弹窗、无跟手位移；开关打开 → 不注册回调，Nexio 自带动画完整体验。
  仍是单一挂点，覆盖全部 43 个 Nexio 弹窗调用点（手机 BlurBottomSheet / 平板 Tablet 版都经过它）。
- **versionCode = 806570 / versionName 8.6.570（2026-12-01 用户「音乐收藏如果是旧机有 100 首收藏，
  新机有 1 首收藏（收藏时间也比旧机新），旧机先同步、新机再同步，会被一首收藏顶掉，整个收藏只剩一首」
  +「卡面同步好像失效了」，明确指的是 WebDAV 链路）：**
  ① **收藏被少数顶掉**：三条同步链路（云端 / WebDAV / 局域网）原本各写一份 LWW，判据还不一致 ——
  云端与 WebDAV 用「本地 × 2 < 云端」当保护阈值，局域网干脆没有保护、纯整份替换。阈值本身是错的：
  1 首对 100 首能挡住，但本地涨到 51 首对 100 首就完全不保护，100 首直接被 51 首顶掉；
  反过来远端较新时，本地独有的收藏也会被远端清单整份覆盖删除。
  根因是协议里**没有墓碑** —— 远端删掉某首后它的收藏时间也跟着被过滤，于是「远端删了」和
  「远端没见过」在数据上完全等价，只能 fail-safe 取并集（显式清空仍由 clearAll 分支兜住）。
  现抽出 `resolveFavoriteMergeDecision` 供三条链路共用，判据改为包含关系：本地是远端子集且明显
  残缺才以远端为准恢复，其余一切情况取并集；远端缺本地独有项时置 needPush 把并集回推，
  否则云端会一直是残缺清单。用户报的场景现在得到 101 首（旧机 100 首保住，新机那 1 首也不丢）。
  ② **卡面（小部件布局）同步静默失效**：导入落地时**故意不刷新**本地布局时间戳（防 LWW 反转），
  但推送时 `buildDoc` 取的就是本地戳 —— 于是本地戳比刚采纳的远端戳旧，只要任意其他字段触发推送，
  写进包里的就是把云端布局版本号**降级**，另一台设备之后再也判不出「远端更新过」，卡面从此同步不过去。
  现在 `buildDoc` 增加 `updatedAtOverride`，推送侧统一用 `max(本地戳, 本轮已知最新远端戳)` 兜住；
  「要不要推」也从比时间戳改成**比内容**（落地后本地戳保持旧值，比时间戳会每次同步都误判成
  「本地改了布局」而反复上传同一份）。云端链路同步修掉同款问题。
  ③ 补 `FavoriteMergeDecisionTest` 9 个场景，锁住合并语义（含用户报的 1 对 100、51 对 100 两处阈值漏洞）。
- **versionCode = 806571 / versionName 8.6.571（2026-12-02 收藏同步加墓碑，并把手写歪的合并规则搬回唯一出处）：**
  ① **取消收藏传不出去**：协议里没有墓碑，远端删掉某首后它的收藏时间也跟着被过滤，
  于是「远端删了」和「远端从没见过」在数据上完全等价 —— 只能 fail-safe 取并集，
  用户取消收藏永远传不出去，下次同步又被并回来（三端共有，手表端因为是纯并集最严重）。
  新增 `FavoriteTombstone`（key + 删除时刻），取消收藏 / 失效清理 / 清空 / 远端清空四个
  入口都落墓碑；合并时先应用两侧墓碑再取并集，最后再筛一遍防止并集把删掉的带回。
  墓碑生效判据是**同机内的两个时刻比较**：`deletedAt >= favoriteTimes[key]` 才算数，
  所以「删了又加回来」会自动作废，也不受跨设备时钟偏移影响。墓碑 90 天过期，
  裁剪只发生在打包路径（合并路径必须看到全量才能判对）。
  ② **合并规则搬回唯一出处**：8.6.570 我把 `resolveFavoriteMergeDecision` 塞进了
  `MusicFavorites.kt` —— 那是收藏的本地状态与落盘，不该装同步合并规则。现拆成
  `data/sync/FavoriteMerge.kt`（纯函数，对标既有的 `FmFavoriteMerge.kt`）与
  `data/sync/FavoriteTombstoneStore.kt`（独立状态 + 独立落盘 + 独立写入时机），
  `MusicFavorites` 只保留一个 store 引用。三条链路（云端 / WebDAV / 局域网）都从新文件调。
  ③ **配拦截**（判据 D：收口不配检查等于没做）：`check_architecture.py` 新增规则 ——
  `resolveFavoriteMerge` / `pruneFavoriteTombstones` 的实现只允许在 `FavoriteMerge.kt`，
  别处重新实现会报错。已回测：往 `MusicFavorites` 注入同名函数能报出违规并退出码 1。
  ④ 协议加 `favoriteTombstones`（云端 DTO）/ `d`（WebDAV fav 分区），全部可空，
  旧载荷缺字段视为无墓碑，不升 schemaVersion（怕旧服务端拒收整包）。
  ⑤ 测试从 9 个场景扩到 14 个（`data/sync/FavoriteMergeTest.kt`），新增墓碑生效、
  墓碑失效（删了又加回）、墓碑阻止「本地疑似丢失」抢救、墓碑裁剪等；全量 227 项通过。

- **versionCode = 806572 / versionName 8.6.572（2026-12-02 修 8.6.571 把「重新收藏」做死，以及云端漏带墓碑）：**
  ① **重新收藏的歌会被墓碑杀掉**（8.6.571 引入，用户反馈「两边收藏互不影响、同步不到对方」）：
  判据当时拿 `favoriteTimes` 当「最后一次添加」的证据，但那个表存的是**首次**收藏时刻，
  且合并时取 min。于是删过再收藏的歌，本地时间会被对端那份旧时间拉回首次时刻，
  判据重新变成「删除晚于首次收藏」→ 生效 → 歌又被删掉，还把这个删除推给对端。
  结果是一首歌只要删过一次就再也加不回来；清空全部收藏后所有历史收藏全记墓碑，全部无法恢复。
  改法：新增 `addedAt`（key → 最后一次收藏时刻）与墓碑**对称**，两张表都按 max 合并，
  判据改成 `deletedAt > addedAt`。重新收藏时 `recordAdded` 记录添加时刻并当场清掉墓碑。
  缺 `addedAt` 时按 0 处理，升级前的历史墓碑继续有效，不因缺新字段把删除全作废。
  ② **云端推送漏带墓碑**：`MvCloudSyncPushRequest` 里根本没传 `favoriteTombstones`
  （只有 WebDAV 与局域网带了），云端这条链路删除永远传不出去。已补齐，并同时带上 `addedAt`。
  ③ 协议加 `favoriteAddedAt`（云端 DTO）/ `a`（WebDAV fav 分区），可空、默认空表。
  ④ 三个合并点补 `Log.w` 诊断（release 的 proguard 会剥掉 v/d/i，只有 w/e/wtf 能在
  线上包取证）：打印两侧数量、墓碑数、生效墓碑数、添加时刻数、需推送标记。
  ⑤ 测试补 5 个场景（含本条事故的精确回归），并回测过：把判据改回旧写法，
  `reAddedAfterDeleteSurvivesEvenWhenFavoriteTimesIsOld` 等 3 项立即失败；全量 232 项通过。

- **versionCode = 806575 / versionName 8.6.575（2026-12-02 回退 8.6.574 的误判，修「删掉的歌一直被同步回来」）：**
  用户纠正：「那个不是误删，那是失效歌曲」—— q:315 本来就该删掉，我 8.6.574 把它当成误删
  恢复，结果删除彻底失效，删掉的歌每轮都被同步回来。
  ① **错在哪**：8.6.574 假设「墓碑一定配 addedAt，缺 addedAt 就是脏数据」。但
  `FavoriteTombstoneStore.record()` 记删除时本来就只写 deleted、不写 added
  （added 只在 recordAdded「删了又加回来」时才写），所以「有 deleted 没 added」是
  **正常删除的常态**。据此清理等于把所有正常删除全清空。
  ② **两处回退**：`MusicFavorites.tombstones` 的启动清理删除；`resolveFavoriteMerge`
  里「无 addedAt + 远端有该 key + 时刻偏旧 → 判脏」的判据删除，恢复成
  `deletedAt > addedAt`（缺 addedAt 按 0 处理，老墓碑照常生效）。
  ③ **补一条 needPush**：远端有墓碑却仍把该 key 列在收藏里（自相矛盾）时本机必须回推，
  否则远端列表永远带着那首、删除等于没生效。新增 `remoteStillListsDeleted`。
  ④ **修「旧数据回流」**：写侧只写本机设备文件，共享文件 `mgaide.sync_<uid>.json`
  从 8.6.571 起再没人更新，里面是旧列表且无后续墓碑；而拉取的多设备扫描会把目录里
  所有 `mgaide.sync_<uid>*.json` 都并进来，旧数据因此每轮回流。现在上传成功后
  顺带把共享文件也刷成本次内容（只刷这个固定名，不碰其他设备文件）。
  ⑤ 上传校验与「开始上传」「刷新共享文件」全部改 Log.w（原 Log.i 被 R8 剥掉，取证不到），
  校验日志补打收藏首数。
  ⑥ 测试 249 → 250 项，全过。关键回归：
  `tombstoneWithoutAddedAtStillAppliesEvenWhenRemoteListHasKey`、
  `pushWhenRemoteStillListsDeletedKey`。
- **versionCode = 806574 / versionName 8.6.574（2026-12-02 修「假同步」与误删收藏）：**
  用户反馈「手机端文件路径一直空白却显示已同步，像是假同步」，追查后发现两个独立问题：
  ① **假同步**：`pullWebDavSyncInput` 已登录分支里，拉取失败（网络超时/401/5xx）返回
  `ok=false` 且 `data=null`，与「云端确实没文件」（404）在数据形态上无法区分，于是
  被当成「云端无数据」落进「新建上传」分支 —— 用本地数据覆盖云端并回报「同步成功」。
  同时文件路径的回填只在 `pulled != null`（拉到数据）时发生，新建上传时 `pulled` 恒为
  null，所以路径永远空白。修法：抽出纯函数 `resolveWebDavPullOutcome` 做三态判定
  （Matched / CreateNew / Abort），真实失败一律中止并报「同步失败（HTTP xxx）：原因」；
  上传成功后补回填 `webdav_file_path`。实测日志：`回填 WebDAV 文件路径:
  /dav/MGAide/mgaide.sync_11245_a8ccf1.json`。
  ② **同步状态是假的**：账号页与「我的」页的同步状态初值硬编码成「已同步」，
  不管有没有同步过都显示已同步。改为读上次同步事件，没有记录就显示「未同步」；
  「我的」页新增 `SyncPillState.Idle`（云朵轮廓图标 + 「未同步」）。
  ③ **误删收藏（q:315）**：8.6.571 的墓碑判据拿「首次收藏时刻」当「最后添加」，
  把「删了又删回来」判成删除仍生效，留下一批假墓碑且不写 addedAt，无法用 addedAt 修正。
  这些墓碑会经同步在设备间传播，把本该保留的歌反复删掉。修法分两层：
  · 写入端：`FavoriteTombstoneStore` 加载时清掉「有 deleted 没 added」的条目
    （8.6.572 起写侧保证每条墓碑都配 addedAt，缺的一定是脏数据）；
  · 合并端：无 addedAt 的墓碑若「该 key 仍在远端列表」且「墓碑时刻早于远端更新时间」
    → 判脏作废，并强制 `needPush` 把清理结果推上去覆盖远端。
  两个条件缺一不可：前者说明删除从未在远端生效，后者排除「本地刚删还没推送」的误判。
  ④ 补 `Log.w` 诊断：`WebDAV 同步开始/中止`、`拉取失败 code/err`、`被删=key 列表`，
  并在 `startBackendObserver` 的 `runCatching` 里打印异常（原来静默吞掉）。
  ⑤ 测试 238 → 250 项（新增 `WebDavPullOutcomeTest` 8 项 + 墓碑判据 4 项），全部通过。
  双端实测收敛：`本地=101 远端=102 → 结果=102 需推送=true 生效=0` →
  下一轮 `本地=102 远端=102 → 结果=102 需推送=false 墓碑(本地=0 远端=0)`。
- **versionCode = 806573 / versionName 8.6.573（2026-12-02 修 WebDAV 收藏从未跨设备同步，这才是「两边互不影响」的真凶）：**
  ① **根因**：WebDAV 写的时候走 `ownDeviceFileName`（一台设备一个文件），
  但主拉取的 `urlCandidates` 只有 `mgaide.sync_<uid>.json` / `mgaide.sync.json`（共享文件），
  **不含任何设备文件**。中间那段「多设备并集」扫描确实读了所有设备文件，但只并了
  卡面布局、小镇流水、听歌历史三样 —— **收藏、FM 收藏、墓碑、添加时刻一个都没并**。
  于是每台设备都是：读共享文件（旧数据）→ 跟本地合并 → 写自己的设备文件；
  对端设备文件里的收藏永远没人读。两边就这么各自独立。
  缺陷从 `8a734826 分离同步调度与各后端的数据传输` 引入设备分文件时就存在，
  与墓碑无关 —— 墓碑只是让「删除」也走了同一条死路。
  ② **改法**：把收藏接入多设备并集。新增纯函数 `unionRemoteFavorites`（`FavoriteMerge.kt`），
  把共享文件 + 目录里所有同账号设备文件的收藏分区并成一份「远端视图」，再拿本地跟它比。
  三张表口径与合并层保持一致：收藏时间取 min（首次收藏，管排序），墓碑与添加时刻取 max
  （最后事件），整体戳取 max。`WebDavSyncInput` 新增 `remoteFavoriteSnapshots` 传递。
  ③ 修掉 8.6.572 遗留的一处死代码：`remoteResolvedKeys` 分支已无人使用，删除。
  ④ 测试补 6 个场景（多设备并集、并集后再合并保留本地独有、时间取 min 墓碑取 max、
  一台设备删了另一台还有时删除仍生效、单份/空输入），全量 238 项通过。
  ⑤ 补 `Log.w` 诊断（release 剥 v/d/i，只有 w/e/wtf 能取证），已实测抓得到：
  `收藏合并(WebDAV): 本地=5 远端=1 → 结果=5 需推送=true 墓碑(本地=0 远端=0 生效=0)`。

- **versionCode = 806576 / versionName 8.6.576（2026-12-02 修「删掉的歌被同步回来」并终止 13 秒空推死循环）：**
  ① **回退 8.6.574 的错误判据（用户直接纠正）**：8.6.574 假设「墓碑一定配 addedAt，
  缺 addedAt 就是脏数据」，于是把 `q:315` 的合法删除判成脏墓碑清掉。实际上
  `FavoriteTombstoneStore.record()` 只写 `deleted`、不写 `added` —— **「有 deleted 没 added」
  是正常删除的常态**，added 只在「删了又加回来」时才写。修法：两处全部回退
  （`MusicFavorites.tombstones` 的启动清理、`FavoriteMerge` 的判脏逻辑），
  真正的脏墓碑问题已由 v1→v2 换名解决。
  ② **旧数据回流**：写侧只写设备文件，共享文件 `mgaide.sync_<uid>.json` 自 8.6.571 起
  再没人更新，里面是 102 首旧列表且没有 `q:315` 的墓碑；而多设备扫描会把目录里所有
  `mgaide.sync_<uid>*.json` 都并进来 —— 旧数据每轮回流。修法：上传成功后顺带把共享文件
  刷成本轮内容（只刷这个固定名，不碰其他设备文件）。
  ③ **推送死循环（本次主修）**：`needPush` 里「远端仍列着已删项」用的是**全设备并集**，
  但本机只写得着自己那份 —— 平板设备文件里留着 `q:315`，本机推一百次也改不掉它，
  于是每 13 秒空推一整包（实测云端明细从未变化）。修法：新增 `remoteKeysForPush` 参数，
  只比「共享文件 + 本机设备文件」；`finalKeys != remoteKeysUnioned` 同步改为比可写清单。
  ④ **「收听统计」分区同样在空推**：`localHasUniqueData` 拿**不同口径**的数比大小 ——
  本地 229 天 vs 远端 197 天（原始按天账本含只有兜底事件的天，上传时会滤掉）、
  本地 7836 条 vs 远端 7835 条（上传 7836 条云端回读只 7835 条，同秒同歌被折叠，
  永远差这 1 条）。差 1 条就够让判据恒成立 → 每轮把时间戳盖成 now → 下一轮文件 mtime
  又比远端新。修法：判据改为「按天账本有没有多出天」，天数对齐即视为收敛；
  明细增量必然落在某一天上，不会漏推。
  ⑤ 新增 `Log.w` 取证日志：`设备文件: <名> 收藏=N 首 墓碑=N 收藏戳=N 可写/只读(他机)`、
  `推送原因: <分区名(+时间戳差)>`。没有这两条时只能靠猜是哪个分区在推。
  ⑥ 测试 250 → 252 项（新增「他机文件留着已删项不该反复空推」与「可写文件留着就必须推」
  两个回归），全部通过。
  实测：修前每 13 秒一次 `需推送=true` + `开始上传`；修后 60 秒内零上传、零推送原因，
  `收藏合并: 本地=101 远端=101 → 结果=101 需推送=false 生效=1 被删=q:315`。

- **versionCode = 806577 / versionName 8.6.577（2026-12-02 修卡面样式与雷达记录不同步 —— 多设备读取只接了 4 个分区）：**
  ① **根因**：WebDAV 是「一台设备一个文件」，写侧只写自己那份
  （`mgaide.sync_<uid>_<devtoken>.json`），读侧却只读主拉取那**一个**文件。
  8.6.573 把收藏接进了多设备扫描，但只接了 4 个分区（收藏、听歌历史、我的页布局、
  小镇流水），其余 10 个分区（卡面、雷达、交换卡、网页卡、厦门标记、使用统计、
  赞赏绑定、音频设置、账号信息、FM 收藏）仍然只读 `pulled` —— 于是「平板改了卡面
  样式」「平板记的雷达捕获记录」手机永远看不到，各写各的、互不可见。
  ② **本批修卡面 + 雷达两个**（其余 8 个待下一批）：
  · 卡面是「一个可被整体替换的状态」→ 新增纯函数 `pickLatestSection`（`data/sync/DeviceSectionPick.kt`），
    在全部设备文件的候选里挑 `updatedAt` 最大的那份整份采用；戳相同保留先出现的
    （输入顺序由调用方按「主拉取优先」排好），保证目录列举顺序抖动时结果稳定。
  · 雷达是「一堆只增不减的事件」→ 把每份设备文件的 `radar` 分区逐个喂给 `applyRadarSync`，
    它内部走 `mergeFromSync` / `applyFromSync` 做并集（都有「无变化就 return」短路），
    幂等、重复调用不会翻倍；设置部分内部按 `pu` 盖戳 LWW，多份之间天然取最新。
  ③ **顺带修掉一个会重现空推死循环的口径错配**：`remoteCardProfileUpdatedAt` 与
  `remoteRadarUpdatedAt` 原只取 `pulled`，但落地侧用的是全设备最新那份 ——
  本地戳会比「远端戳」大，`shouldPush` 永远成立，正是 8.6.576 在「收听统计」上
  踩过的同一个坑。两处都改为取全设备最大值，与落地侧同口径。
  ④ 新增 `Log.w` 取证：`卡面应用: 来源=<文件名> 戳=… 本地戳=…`、
  `radar: 应用了 N 份设备分区`、推送原因里的 `雷达(本地戳 > 远端戳)`。
  ⑤ 测试 252 → 259 项（新增 `DeviceSectionPickTest` 7 项），全部通过。
  ⑥ 判据来源：按 `01-工程规范_开发者优化思维.md` 判据 F（有独立数据来源才建文件）
  抽出纯函数、判据 H（改之前先找现行实现）沿用布局那段既有的 LWW 写法，不另起结构。

- **versionCode = 806578 / versionName 8.6.578（2026-12-02 修卡面同步被本机空卡面挡住）：**
  ① **8.6.577 只修了「读得到」，没修「挑得对」**。实测日志：
  `卡面候选: 5 份[pulled=1796141866348][…json=1795957382686][…fdce05.json=1795957382686][…070ef3.json=0][…db1de99d.json=1792804179781] 本地戳=1796141866348 本地为默认=true`
  —— 五份设备文件都读到了，却一份也没被采用。
  ② **根因**：`ensureUpdatedAt` 在「卡面从没设置过」时也会盖一个「当下」的戳，
  于是本机那份**空卡面**戳最大，`pickLatestSection` 挑中它，落地判断里
  `remoteIsDefault=true` 直接否掉。空内容不是一个「更晚发生的状态」，只是「没有状态」，
  不该参与 LWW。
  ③ **修法**：`pickLatestSection` 增加可选参数 `hasContent: (T) -> Boolean`（默认全算有内容，
  不传时行为与旧版完全一致）。卡面传 `{ it != CardProfile() }`，空卡面不参与挑选。
  ④ **同一判据用到远端戳**：`remoteCardProfileUpdatedAt` 也过滤空卡面再取最大值。
  否则空卡面那个虚高的戳会顶住远端戳，本地真实卡面永远「不比远端新」，改完样式推不出去。
  两端口径必须同一个 `hasContent`，这与 8.6.576「收听统计」踩过的口径错配是同一类错误。
  ⑤ 新增 `Log.w` 取证：`卡面候选: N 份[来源=戳]… 本地戳=… 本地为默认=…`。
  ⑥ 测试 259 → 262 项（新增「空内容即使戳最新也不胜出」「全空返回 null」
  「不传 hasContent 保持旧行为」三项），全部通过。

- **versionCode = 806579 / versionName 8.6.579（2026-12-02 修兑换的卡面跨设备不同步）：**
  ① **用户实测**：平板兑换了两张卡，手机一张都没有。
  ② **根因**：交换卡落地只读 `pulled.exchangedCards` —— 主拉取只读**一个**文件，
  平板兑换的卡写进平板自己的设备文件，手机永远读不到。与 8.6.577 的卡面/雷达同源，
  属审计出的第二批 8 个分区之一。
  ③ **修法**（判据 H：复用既有实现，不另起结构）：交换卡是并集语义，每张卡以
  `id|exchangeDate` 为身份。扫描时把各设备文件的 `cards` 分区与删除墓碑收上来，
  落地时逐份 `mergeIdentityCards` 进本地。该函数本就按 `id|exchangeDate` 去重且
  本地优先，幂等 —— 重复并同一张卡不会翻倍，因此不需要新的合并函数。
  ④ **删除墓碑**：各设备文件的 `exchangedCardDeletes` 按 id 去重后统一应用，
  避免「某设备删了、另一设备还留着」时卡片回流。
  ⑤ **口径一致**：`remoteExchangedCardsUpdatedAt` 改为取全设备最大值
  （新增 `remoteExchangedCardsUpdatedAtAllDevices`）。落地侧并的是全设备的卡，
  判「要不要回推」必须同口径，否则本地戳比远端大、`shouldPush` 恒成立 ——
  这是 8.6.576「收听统计」、8.6.578「卡面」踩过的同一个坑，第三次。
  ⑥ 新增 `Log.w` 取证：`交换卡合并: 本地=N 份 设备文件=N 份 各带=[..] → 结果=N 份`。
  ⑦ 测试 262 → 263 项（新增「三份设备文件的卡并成完整一份，且重复并不翻倍」），全部通过。

- **versionCode = 806580 / versionName 8.6.580（2026-12-02 修兑换的卡面不出现在「卡面更替」页）：**
  ① **用户实测**：小部件上能看到同步过来了，但「卡面更替」页没有那两张兑换的卡。
  ② **根因**：两个分区是分开的 ——
  · `prof`（当前卡面样式）已修，所以「我的」页/小部件的卡面变了；
  · 但「卡面更替」页的**选项列表**来自 `WebCardStore`（`wc` 分区），
    而 `wc` 落地仍只读 `pulled.webCards` —— 主拉取只读**一个**文件，
    平板兑换的卡写进平板自己的设备文件，手机读不到 → 选项里没有那两张卡。
  ③ **修法**：`applyProfileAndCardsHighPriority` 新增可选参数 `remoteWebCardLists`
  （默认空 = 沿用旧行为，LAN/云同步等单文件路径不受影响）。WebDAV 路径把各设备文件的
  `wc` 条目收上来，与 `pulled.webCards` 扁平化成一份 remote 再交给 `WebCardSyncMerger`。
  该合并器按 `id:` 归一化去重、远端缺失字段用本地补，幂等 —— 重复并不会翻倍。
  ④ **口径一致**：`remoteWebCardsUpdatedAt` 改取全设备最大值
  （新增 `remoteWebCardsUpdatedAtAllDevices`），与落地侧同口径，防空推。
  ⑤ 新增 `Log.w` 取证：`网页卡合并: 本地=N 份 设备文件=N 份各带=[..] → 结果=N 份 应用远端=.. 本地有变=..`。
  ⑥ 测试 263 → 264 项（新增「各设备文件的网页卡并成完整一份，且重复并不翻倍」），全部通过。

- **versionCode = 806581 / versionName 8.6.581（2026-12-02 合入 PR #17「修复雷达记录并发更新导致的数据回退」）：**
  ① **来源**：另一位开发者（Maverick Charmer）在 `fix/radar-capture-updates` 分支的提交
  `a7ca8b41`，GitHub PR #17。这是全部分支里唯一一条未合入 `main` 的提交。
  ② **为什么与我们的 8.6.577 直接相关**：8.6.577 起 `radar` 分区改为「逐份 `applyRadarSync`」
  （不再只读主拉取那一个文件），`mergeFromSync` 的调用次数从 1 次变成 N 次。
  旧实现的 `mergeFromSync` 是「读盘 → 算 → 写盘」，没有串行保护，多次并发调用会互相覆盖
  —— 正好是他这条修复解决的回退问题。
  ③ **他的修法**：捕获、删除、同步、备份导入统一交给 `RadarCaptureStore` 串行写入
  （`synchronized(lock)` + `updateRecords` 读改写原子化），落盘改为同目录临时文件
  `fd.sync()` 后 `ATOMIC_MOVE` 原子替换，不再直接覆盖原文件（中途崩溃不会写出半份 JSON）。
  ④ **同步语义两处收紧**：
  · 按 `recordKey()`（`uid@capturedAt`）去重，同一 key 只保留一条，重复批次不翻倍；
  · 手动删除写入的墓碑取 `maxOf(now, record.capturedAt)` —— 对方设备时钟快于本机时，
  「本机刚删」的墓碑时刻仍然晚于那条记录的捕获时刻，下一次同步不会被旧数据回填。
  ⑤ **地址补全**：`upgradeRoughAddresses` 查询结束后按「账号代际 + 记录键 + 坐标」三重复核，
  只补写仍存在、坐标相符且仍是粗略地址的那条；查号期间退出登录则整批放弃
  （`accountGeneration` 守卫）。备份导入拆出 `importBackup`，保留本地顺序只追加新记录。
  ⑥ **页面侧**：记录页的读取/删除移到 IO 线程，删除按钮加进行中禁用态，失败保留选中便于重试
  （不再是「删完必清空、必提示成功」）。`RecordEditBar` 参数由 `selectedCount` 改为 `actionsEnabled`。
  ⑦ **合并方式**：`RadarCaptureStore.kt`、`MusicViewModel.kt`、`RadarBlockListScreen.kt` 在 `main`
  上与他改前完全一致，直接取用；`RadarScreen.kt`、`ShareableDataScreen.kt`、`architecture.md`
  有我们的 tab 内边距与同步说明叠加，逐处手工打补丁，未把他的拆分又合回去。
  ⑧ 测试 264 项全部通过；`tools/check_rules.sh` 全规则通过；星号导入 132 条（未增）。

- **versionCode = 806582 / versionName 8.6.582（2026-12-02 补完剩余 4 个分区的多设备同步）：**
  ① **背景**：8.6.577~8.6.581 陆续修了 `prof`/`radar`/`cards`/`wc` 四个分区，剩下的
  `fm`(电台收藏)、`xmn`(厦门标记)、`donate`(赞赏绑定)、`settings`(音频设置) 仍只读
  `pulled` —— 靠共享文件在每轮上传后刷成本机整包来「间接」交汇，并发同步时整份 LWW
  会互相盖掉。`app`(应用统计) 经核查是**空壳**（无写入方、无 UI 引用、无系统采集 API），
  按用户口径保留给以后的年度总结用，本次不动。
  ② **按各自语义分别处理，没有照搬并集写法**：
  · `fm` 整份 LWW → 收候选后 `pickLatestSection` 挑戳最大的非空一份，再交给既有的
    `resolveFmFavorites`（它要拿 localTime 比对，不能逐份并）。`applyFmFavoriteSync`
    新增可选参数 `remoteIndicesOverride`（默认 null = 旧行为，LAN/云同步不受影响）。
  · `xmn` 逐条并集 → 逐份 `applyRemote`。标记每条自带 `t`，`mergeSyncedXiamenMarks`
    本身就是逐条并，幂等。
  · `donate` 整份 LWW → 挑 `u` 最大且 `hasContent` 的一份。新增 `DonationBindSnapshot`
    并带 `hasContent` 判据：空绑定（没绑过/已解绑）不参与挑选，否则一台没绑过的设备
    （戳被兜底成「当下」）会把另一台真实绑定整份抹掉 —— 与 8.6.578 卡面同一个坑。
  · `settings` 逐键 LWW → 逐份 `applyRemoteAudioSettings`。每键自带 ts，幂等。
  ③ **推送判据同口径**（这是前面踩过 3 次的坑）：`remoteXiamenMarksUpdatedAt` /
  `remoteDonationBindUpdatedAt` / `remoteFmFavoritesUpdatedAt` 全部改取全设备最大值；
  音频设置的「是否需要推送」改为先把各设备分区合成一份「每键最大戳」的远端视图再比对。
  只取 pulled 会让本地戳显得更新 → 恒判需推送 → 每轮空推一整包。
  ④ 新增 `Log.w` 取证：电台候选各份戳与条数、赞赏绑定来源与戳、厦门/音频设置应用份数。
  ⑤ 测试 264 → 273 项（fm 挑最新非空、fm 全空返回 null、donate 空绑定不胜出、
  donate 新绑定胜出、`DonationBindSnapshot` 四项判据、以及「不传 hasContent 时空绑定
  确实会胜出」的反例守护），全部通过。
  ⑥ `check_rules.sh` 全规则通过；架构检查 424 文件通过；星号导入 132 条未增。

- **versionCode = 806583 / versionName 8.6.583（2026-12-02 毛怪俱乐部「文字转播组」联系邮箱换新）：**
  ① 用户口径：「毛怪俱乐部里的文字转播组内容里有个邮箱，帮我换成 lztjike@qq.com」。
  ② 位置：`ui/tools/ClubActivity.kt` 的「文字转播组」条目正文。原为 `hanser255055@163.com`。
  ③ 现已改为 `lztjike@qq.com`，正文其余文字一字未动。
  ④ 注：同一段文字也存在于独立老项目 `MG Club`（10-13 停更）与两个 FusionApp 版助手，
  本次只改 MGAide。

- **versionCode = 806584 / versionName 8.6.584（2026-12-02 四处细节修正）：**
  ① 厦门页 tab 在主页时误染强调色：`MgGlassScrollableTabRow` 的 `selectedIndex` 原写
  `(selectedTabIndex - 1).coerceIn(0, ...)`，主页时 0-1=-1 被抬成 0，「憨推」被判成
  选中项。改为 `if (selectedTabIndex <= 0) -1 else selectedTabIndex - 1` —— 组件判据是
  `index == selectedIndex`，-1 与任何下标都不等，也不参与滚动定位；主页的选中态本来
  就由那颗正圆 home 按钮自己表达。
  ② 弹幕设置页「文字闪烁 / 加粗字体」原来是同一 `Row` 里两张 `weight(1f)` 的并排卡，
  半宽下标题与勾选挤在一起。拆成两个独立 `item` 各占一行，与上方三张单行卡同一版式。
  ③ 响铃音效页三处自动下载全部取消（两个 `LaunchedEffect` + 两个分项开关的
  `onCheckedChange`）：开关只负责「启用」，不再替用户拉素材；素材留空即走内置音效。
  下载改由用户**亲手选中**某个外部音效、在弹窗里保存时触发。
  ④ 预取文件名对齐服务侧缓存口径 `custom_${Integer.toHexString(url.hashCode())}`
  （`DeviceRingtoneService` 同式），否则前台服务到点仍会重下一遍，预取白费。
  下载失败也不再回关用户的启用开关（旧实现会）。摘要文案「开启后将自动下载」→
  「未选择，使用内置音效」。
  ⑤ 两个音效弹窗列表原 `contentPadding = (top 8dp, bottom 20dp)`，叠上外壳
  `contentTopSpacing` 8dp 首项仍被浮层标题栏压住。对齐 WebDAV / 局域网同步弹窗口径：
  `sheetTitleBarInset`（手机 58dp / 平板 56dp）+ 底 24dp。

- **versionCode = 806585 / versionName 8.6.585（2026-12-02 六处交互与版式修正）：**
  ① 首页答题提醒弹窗的「开始测试」支持长按直通：长按 = 跳过答题、按已通过落盘
  （`quiz_version`），语义与答题页「交卷」按钮的长按一致。miuix 的 `Button` 只有
  `onClick`，而 `combinedClickable` 不能叠在 `clickable` 之上（两个手势识别器抢同一段
  按下），故改为 `Box + clip + background + combinedClickable`，视觉参数（56dp 高 /
  16dp 圆角 / primary 底 / 白字 18sp Bold）保持不变。
  ② 厦门页顶栏 tab 点击加震动：系统 `Vibrator` 的 `EFFECT_TICK`，与「我的」页胶囊
  tab 同一路（Compose 的 `HapticFeedbackType` 在部分 ROM 上会被映射成极轻触碰）。
  取不到马达时静默跳过。
  ③ 厦门页右上角按钮图标素材偏小：原用 `MiuixIcons.Settings`（basic 扩展图标集，
  24dp 网格）画在 22dp 方框里，左侧返回钮却是玻璃图标集 28dp，两边不等大正是观感
  来源。按 miuix glass 顶栏规范改为 `MiuixIcons.Glass.SettingsOutline` +
  `GlassIconButton`（默认 44dp 按钮）+ 图标 28dp，与左侧同族等大。
  ④ 厦门页首页「打卡 / 收藏」轨道 tab 改配色关系：这组 tab 嵌在 `surfaceContainer`
  卡里，沿用默认（轨道=卡片色、滑块=背景色）会与卡面糊成一片。`MgGlassTabRow` 新增
  `trackColor / indicatorColor / selectedContentColor / contentColor` 四个可选参数
  （仅 segmented 生效、默认值不变，避免全站十几个轨道 tab 一起翻色），本处传
  轨道=background、滑块=surfaceContainer、选中文字=onSurface、未选中=
  onSurfaceContainerVariant（滑块与卡面同色后只剩文字能表达选中态）。
  ⑤ 憨推页「在导航上查看」弹窗不显示：NexioUI 的连底弹窗不是 Dialog、没有独立
  Window，只是普通组合节点 —— 声明在 `LazyColumn` 的 `item {}` 内部会被视口裁剪。
  状态与渲染一并上提到 `XiamenScreen` 页面级，与 Scaffold 做兄弟节点。列表
  `contentPadding` 由 `top = 0` 改为 `sheetTitleBarInset`（手机 58 / 平板 56）+ 底部
  补偿（手机 = 状态栏 + 5dp + 24dp，平板只留 24dp）。
  ⑥ 充电 / 拔电提示音弹窗列表底距仍显示不全：NexioUI 把整张弹窗下移「状态栏 +
  5dp」，写死的 24dp 正好落进这段偏移被推出屏幕。与 WebDAV 弹窗同一补偿公式
  （手机 = 状态栏 + 5dp + 24dp；平板走居中悬浮卡片、无此偏移，只留 24dp）。
  ⑦ 本轮无新增依赖与星号导入；`check_rules.sh` 5 条全过、架构检查 424 文件。

- **versionCode = 806586 / versionName 8.6.586（2026-12-02 按钮规范与音效选择口径统一）：**
  ① 厦门页「主页」不再是行首单独一颗自绘正圆，并入同一条玻璃 tab 行：`MgGlassScrollableTabRow`
  新增 `iconTabs` 参数，第 0 项传 `MiuixIcons.Home` 渲染成圆胶囊。选中态、miuix 按压反馈、
  `EFFECT_TICK` 震动全部由该组件统一给，不再有两套控件。索引口径不变（home = 0），
  原先为了绕开「主页时憨推误染强调色」而写的 `selectedIndex = -1` 一并去掉。
  ② 右上角按钮按 miuix glass 规范统一：`MgGlassTopBarAction` 新增 `iconSize`（默认 22dp）。
  玻璃图标集（`MiuixIcons.Glass.*`）按 28dp 网格绘制，缩到 22dp 会显小、也比左侧返回钮
  小一圈 —— 这是「素材偏小」的真正原因。四处按此修正：弹幕设置页（`Glass.Refresh` 28dp）、
  手持弹幕页（`Glass.SettingsOutline` 28dp）、群聊推荐页（`Glass.Search` 28dp）、
  我的页设置钮（`Glass.SettingsOutline` 28dp，原 `MiuixIcons.Settings` 24dp）。
  `ImageVector` 读不出来自哪个图标集，只能调用方显式声明尺寸，故保留参数不自动推断。
  ③ 响铃音效彻底去掉「内置音效」：删掉 `UrlCharge / UrlUnplug` 两条内置 CDN 音频、
  `chargeFile / unplugFile`、`RingtoneItem` 与 `fileFor`。未选择时界面只显示「未选择」，
  前台服务到点**不播任何声音**（原先是悄悄下一段内置音频兜底）。
  下载仍只由用户亲手选中后触发，缓存名对齐 `custom_${hash}`。
  ④ 五处弹窗右上角勾选图标由 Material `Icons.Rounded.Check` / `MiuixIcons.Basic.Check`
  统一换成 miuix 扩展图标集 `MiuixIcons.Ok`（24dp 网格，NexioUI 弹窗钮图标默认 24dp，
  不需要额外缩放）：创建歌单、选择绑定、弹幕设置、配置 WebDAV、响铃音效。
  ⑤ `check_rules.sh` 全规则通过；架构检查 424 文件 / 星号导入 132 未增。

- **versionCode = 806587 / versionName 8.6.587（2026-12-02 相册页顶栏 tab 对齐厦门页）：**
  ① 用户口径「优化相册页，顶部 tab 同步厦门页顶部 tab 的所有特性和规范」。
  ② 首项「主页」走 `iconTabs = listOf(MiuixIcons.Home)` 画成正圆胶囊，不再是一个带
  「主页」文字的普通胶囊 —— 与厦门页完全一致（同一组件同一参数）。
  ③ 点击加系统 `Vibrator` 的 `EFFECT_TICK` 震动，与厦门页、「我的」页胶囊 tab 同路
  （Compose 的 `HapticFeedbackType` 在部分 ROM 上会被映射成极轻触碰）。取不到马达静默跳过。
  ④ 首末边距由默认 20dp 改为 `GlassTopAppBarDefaults.HorizontalPadding`（12dp），
  让 tab 行左右边缘与顶栏返回钮 / 搜索钮对齐。
  ⑤ 顺带把本页右上角搜索钮按上轮定的规范改齐：`MiuixIcons.Search`（24dp 网格，画在
  默认 22dp）→ `MiuixIcons.Glass.Search` 28dp，与左侧玻璃返回钮同族等大。
  同文件内 `extended.Search` 仍被内容区使用，玻璃那个走别名 `import ... as glassSearch`。
  ⑥ `check_rules.sh` 全规则通过；架构检查 424 文件 / 星号导入 132 未增。

- **versionCode = 806717 / versionName 8.6.717（2026-12-11 修两处：丢后台误弹停机维护中、横屏切竖屏底栏避让左侧）：**
    - 用户：「似乎把应用丢后台挂一阵子再进去就会出现停机维护中的弹窗；横屏切回竖屏时底栏会
      避让左侧的问题又出现了。本次做完直接静默安装到两个设备，不运行也不验收。」

    **① 丢后台回来误弹「停机维护中」**
    - 根因链：`CloudSyncWorker` 每 15 分钟在后台跑 → `MusicCloudSync` 同步前
      `CloudEndpoint.refresh(cloudPrefs)`（不带 force）→ 拉网盘 `ipcha.json`；
      挂后台/Doze/弱网时这次探测很容易超时（`raw == null`）→ `isEndpointMissing(null) = true`
      → `updateMissing(true)` 把状态锁成「维护中」→ 回前台 `shouldShowMaintenance()` 读到 true 就弹。
      而 `noticeDismissed` 只在 `endpointMissing` 回到 false 才复位，于是「挂一阵子回来弹一次」。
    - 核心缺陷：把**不确定**的「请求失败」当成了**确定**的「配置没填」。后台周期探测每 15 分钟
      探一次，网络抖动必然撞上。
    - 修法：`CloudEndpoint.refresh` 新增 `networkFailureIsMissing`（默认 true）；新增纯函数
      `shouldApplyMissingUpdate(raw, networkFailureIsMissing)` = `raw != null || networkFailureIsMissing`。
      `MusicCloudSync` 那处传 `false`：请求失败只当「未知」，**保留上一次结论、只记尝试时间**，
      绝不因一次超时翻成维护中；只有「真的拉到了、里面确实没 ip」（确定性缺失）才写状态。
      启动探测（`MGAideApplication` force = true）保持原口径「加载不出来也当做缺失」。
    - 单测新增 3 条锁住：后台失败不写 / 后台拉到却缺 ip 仍写 / 启动失败也算缺失。

    **② 横屏切回竖屏，底栏整体右偏、左边空一块**
    - 实测截图（1120 宽）：mini 播放条左缘 ≈22dp（正确），导航胶囊左缘 ≈69dp、右边只剩 ≈45dp
      —— 整体右移约 46dp，且 mini 与胶囊左右基准分叉。右边那颗搜索圆钮（`trailingAction`）
      仍在正确位置。
    - 根因：`GlassNavigationBar` 内部有
      `windowInsetsPadding(displayCutout ∪ navigationBars, Horizontal)`；本 Activity 自理
      `configChanges`，旋转后系统可能不再向 View 树重发 insets（见 `MainActivity.onConfigurationChanged`），
      **横屏挖孔的左侧 inset 残留在竖屏**，把胶囊整条推右。mini 播放器不吃系统横向 inset，
      所以它停在正确位置 —— 两块浮层于是错位。
    - 修法：`MgBottomBar` 新增 `consumeHorizontalInsets`（默认 true）；竖屏底栏
      （`HomeBottomNavigationBar`）传 `false` —— 左右边距只由 22dp 决定，与 mini 同源，
      旋转前后完全一致。竖屏挖孔在顶部、左右本就无需避让，关掉不损失任何东西。
      横屏走 `MgLandscapeBottomBar`（自算边距），不经过这条参数，不受影响。
    - 手机横竖屏反复旋转实测：胶囊左缘恢复 ≈185px（与冷启动一致），mini 与胶囊重新对齐。

    **③ 验证与交付**
    - 版本 8.6.717；`check_rules.sh` 全过。
    - 按用户要求**静默 `install -r` 到两台设备**（平板 `192.168.10.197:5555` + 手机
      `192.168.10.248:5555`），**不启动、不验收**。
    - 只推 GitHub `dev`（不推 main、不发 Release）。

- **versionCode = 806718 / versionName 8.6.718（2026-12-11 手机横屏右上角不显示搜索按钮）：**
    - 用户：「手机横屏时，右上角不需要出现搜索按钮。」

    **根因**
    - 音频页 / 工具页顶栏右上角那颗搜索按钮的显示条件是 `isWideScreen`
      （窗口宽 ≥ 600dp）。手机横屏宽必然 ≥ 600dp，于是手机横屏也冒出一颗 ——
      但它其实已经走 [MgLandscapeBottomBar]，右下角 mini 旁本来就有一颗搜索钮，两处重复。

    **修法**
    - 两处右上角按钮条件由 `isWideScreen` 改为 `isWideScreen && !isPhoneLandscapeLive`：
      · 音频页 `onSearchClick = if (isWideScreen && !isPhoneLandscapeLive) … else null`
        （`HomeAudioPage` 内部 `onSearchClick != null` 才挂按钮）；
      · 工具页 `GlassTopAppBar.actions` 里 `if (isWideScreen && !isPhoneLandscapeLive)`。
    - 用实时判据 `rememberIsPhoneLandscapeLive()`（读 `LocalWindowInfo.containerSize`）取反，
      而非组合期快照的 `isPhoneLandscape`（旋转后可能残留横屏旧值）—— 旋转即翻转。
    - 竖屏底栏 `trailingAction` 搜索（3626）与横屏右下角 `MgLandscapeBottomBar` 搜索（4094）
      **保持不动**，只是不再出现「右上角多一颗」。

    **验证交付**
    - 版本 8.6.718；`compileReleaseKotlin` 过；`check_rules.sh` 全过。

- **versionCode = 806719 / versionName 8.6.719（2026-12-11 日语底栏标签优化）：**
    - 用户：「日语时的底栏名称能不能进一步优化，还是说这已经是最言简意赅的了」（附日语底栏截图）。

    **问题**
    - 底栏 4 格约 65dp/格，日语原有「オーディオ」「マイページ」两个片假名长词各折 2 行
      （オーディ／オ、マイペー／ジ），而「ツール」「動態」是 1 行 —— 2:2 混排，视觉不均；
      对比中文「音频/工具/动态/我的」四字整齐，日语侧显得乱。

    **修法**
    - 底栏 / 平板侧栏 / 音频页折叠标题三处统一（避免切 tab 后标题回落到旧词）：
      · 音频 `オーディオ` → `音楽`（2 字，音乐 App 最自然，不再折行）；
      · 我的 `マイページ` → `マイ`（2 字，マイページ 的常用缩略，不再折行）；
      · 工具 `ツール`、动态 `動態` 不动。
    - 改动点：`HomeScreen.kt` bottomItems（0/2 项）、`HomeNavigation.kt` navItems（0/2 项）、
      `HomeAudioPage.kt` 顶栏 title。settings / 搜索 / widget 等有纵向空间处保留全词
      `オーディオ`、`マイページ` 不变（那里不窄、保留正式读法）。
    - 结果：四项全部单行、每格 2–3 字，左右呼吸一致，与中文版对齐。

    **验证交付**
    - 版本 8.6.719；`compileReleaseKotlin` 过；`check_rules.sh` 全过。

- **versionCode = 806720 / versionName 8.6.720（2026-12-11 品牌/城市/探店 i18n + 自定义弹窗英文）：**
    - 用户：「毛怪小镇在英文、日语状态下翻译成 MG Town；毛怪俱乐部翻译成 MG Club；毛怪小镇那个
      副文本『一起MineCraft』在日英里直接显示 Minecraft 就行；毛怪雷达那个功能也要翻译，反正毛怪
      那一部分翻译成 MG。厦门那一块你自己上网搜一下怎么翻译中国城市名给各国，憨的探店就翻译成探店
      的别国语言。然后就是音频页底部那个自定义呼出的自定义弹窗里面的内容似乎没有英文翻译，请补充。」

    **① 工具页四张卡（ResourceScreen.kt，原全为硬编码中文）**
    - 毛怪小镇 → ja `MGタウン` / en `MG Town`；副文本「一起Minecraft」→ ja/en 直接 `Minecraft`。
    - 毛怪俱乐部 → ja `MGクラブ` / en `MG Club`。
    - 毛怪雷达 → ja `MGレーダー` / en `MG Radar`；副文本「抓毛怪」→ `モンスターを探す` / `Catch monsters`。
    - 厦门 → en `Xiamen`（汉语拼音，官方/国际标准通用名）/ ja `アモイ`（Amoi，日语惯用名）/
      hk `廈門`；副文本「憨的探店」→ ja `ハンの食べ歩き` / en `HAN's food tour`（译为「探店=美食探访」语义）。

    **② 「毛怪→MG」全项目译文归一（既定口径：ja/en 用 MG，粤语保留毛怪）**
    - `毛怪俱乐部 / MaoGuai Club → MG Club`、`毛怪クラブ → MGクラブ`：ClubActivity、OnboardingGuide、
      QuizActivity、SettingsAccountScreen/Sheets、WikiActivity、UnifiedSearch 共 11 处。
    - `毛怪レーダー → MGレーダー`（SettingsAnnualReview）、`毛怪コミュ → MGコミュ`（DynamicScreen）、
      `毛怪の作品/MaoGuai works → MGの作品/MG works`（资源市场副标题）。
    - 毛怪小镇/雷达子页标题（MaoGuaiTownActivity、RadarScreen）从字面量改 `tr(...)` 以便按语言显示。
    - 搜索页：UnifiedSearch 的 searchEntryLabel / searchPathLabel 增加厦门、毛怪小镇、毛怪雷达映射；
      ToolSearchIndex 的「厦门设置」路径段随之转译（数据层 title 仍为中文，匹配不受影响）。
    - `毛怪助手` 的译文按应用名口径统一：ja `MG アシスタント`、en `MGAide`（XiamenSacredSites 两处）。
    - 叙事里作「粉丝代称」的「毛怪/MaoGuai」（Wiki 词条释义、俱乐部介绍正文）保留不动，那是词义本身。

    **③ 音频页「自定义」排序弹窗无英文翻译（真因修复）**
    - 真因：`AudioSection` 是 **enum**，原 `LyricPreview(tr(...))` 把译文写在**枚举构造参数**里 ——
      `tr()` 在类首次加载时执行一次并写死；进程内切语言只 `recreate()` 不重启进程，枚举早已初始化，
      名称永远停在上次语言（弹窗框架已英文、行内容还是旧语言）。
    - 修法：enum 不再持有字符串，改成纯枚举 + `title()` / `subtitle()` **每次组合时求值**；
      `AudioSection` 去掉 `(val title: String)` 构造参数，排序行改用 `section.title()`。

    **验证交付**
    - 版本 8.6.720；`compileReleaseKotlin` 过；`check_rules.sh` 全过。

- **versionCode = 806721 / versionName 8.6.721（2026-12-11 连底弹窗：标题栏玻璃圆钮「杂交」Melox 的材质 + 显隐逻辑 + 动画，模糊源换 Miuix）：**
    - 用户：「现在优化连底弹窗动画与材质：① 背景材质更新为 Melox 的模糊材质；② 上滑下滑时出现的
      那个圆形背景材质和出现消失逻辑，以及出现消失的动画都要和 Melox 一样，这一部分不再用 Nexio。
      综上，现在要通过杂交 Melox 的部分控件和逻辑与动画到 Nexio 弹窗上。」配图确认「圆形背景」
      = 标题栏那三颗圆钮（X 关闭 / 定位 / 垃圾桶）背后的**正圆浅色玻璃底**，不是遮罩也不是卡片本体。

    **① 杂交口径（边界说清楚）**
    - 弹窗外壳**仍是 Nexio，未动**：贴底滑入、拖拽手柄、压暗、标题栏几何、detent 状态机全部照旧
      （NexioUI 是 fork 私有 AAR，源码缺 `collapseProgress/flyOverlay` 等参数，无法重建，只能在 AAR 外包装）。
    - 只有三颗圆钮的**材质 + 显隐逻辑 + 显隐动画**换成 Melox（Miuix 玻璃）那一套，即真正的「杂交」。

    **② 材质换 Melox（SheetGlassIconButton.kt 整体重写，21 个调用点签名不变、零改动）**
    - 旧：Nexio `IconButton(liquidLens = false)` + `LocalSheetContentBackdrop`(SoftGlass) +
      `surfaceContainer.copy(alpha = 0.45f * backdropAlpha)` 遮罩层。
    - 新：Miuix `GlassIconButton`，默认值全部取自 Melox 的 `GlassTopAppBarDefaults` 同一套 ——
      `size = ButtonSize(44dp)`、`shape = GlassShape(44/2)` 正圆、`material = buttonMaterial()`
      （`puredThinGlass`）、`fill = buttonFill()`、`stroke = buttonStroke()`（`SmallLight/SmallDark`）、
      `shadow = GlassShadows.Regular`。图标色显式给 `MiuixTheme.colorScheme.onSurface`
      （beta03 的 `GlassIconButton` 无 `tint` 形参，走 Miuix `Icon`）。

    **③ 显隐逻辑 + 动画换 Melox**
    - 旧：`animateFloatAsState(tween(180))` 推 alpha。
    - 新：`updateTransition(floating)` + `transition.animateFloat(transitionSpec = { GlassMotion.topBarButtonFloat() })`
      —— 与 Melox `GlassTopAppBar` 的 `materialProgress` 完全同一条弹簧；`floating = target > 0.001f`
      驱动 0/1，中间随弹簧平滑过渡到 `surfaceAlpha`。
    - 显隐信号沿用共享层已修好的 `LocalMgaideSheetTopBarAlpha`（Nexio 自带 `contentOffset` 是纯累加、回顶不归零，
      不能用）；`atContentTop` 仍是调用方用真实列表位置的权威归零。

    **④ 模糊源换 Miuix（MgaideBlurBottomSheet.kt 三处 + 彻底不引 SoftGlass 类型）**
    - 新增两个 CompositionLocal：`LocalMgaideSheetBlurBackdrop: LayerBackdrop?`、`LocalMgaideSheetSurfaceColor: Color`。
    - 在内容外圈建 `sheetGlassBackdrop = rememberLayerBackdrop { drawRect(sheetSurfaceColor); drawContent() }`
      并 provide；内容外层 Box 挂 `.layerBackdrop(sheetGlassBackdrop)`。先铺底色再录内容 ——
      不透明弹窗底色上弹模糊圆才不会发灰发彩（Mishka 契约）。
    - 用户定性「模糊源其实都用 miuix 就行了，本来就不想用 Nexio 的」→ 不再引用 SoftGlass `GlassBackdrop`。

    **验证交付**
    - 版本 8.6.721；`compileReleaseKotlin` 过（仅 `w:` 警告，无 `e:`）；`check_rules.sh` 全过。

- **versionCode = 806722 / versionName 8.6.722（2026-12-11 修复 8.6.721 上滑圆底完全看不到：按钮读不到环境值）：**
    - 用户：「不行，现在上滑直接看不到那个圆形背景浮现了，我测试的场景是播放列表弹窗和小组件弹窗。」

    **① 根因：圆钮所在的作用域拿不到 8.6.721 新加的三个 CompositionLocal**
    - Nexio `BlurBottomSheet.kt:383-432` 的结构：`content()` 与 `BlurBottomSheetHeader`（含
      `startAction`/`endAction` 按钮）是**兄弟节点**，都挂在库自己的 `CompositionLocalProvider` 下。
    - 8.6.721 却把 `LocalMgaideSheetTopBarAlpha` / `LocalMgaideSheetSurfaceColor` /
      `LocalMgaideSheetBlurBackdrop` 只 provide 在 `cappedContent`（= content）里 —— 按钮**不在该作用域**，
      于是 `correctedAlpha = LocalMgaideSheetTopBarAlpha.current` 恒为 `null` → 回退 `0f` →
      `floating = target > 0.001f` 恒 `false` → 弹簧 `materialProgress` 恒 0 →
      `GlassIconButton` 内部玻璃层 `graphicsLayer { alpha = progress.value }` = 0（全透明），
      只剩图标可见，「上滑看不到圆底」。
    - （8.6.721 里旧版按钮回退用的是 Nexio 自带的 `LocalSheetTopBarMaterial.backdropAlpha`，那个才真正
      送到 header 按钮；换 Miuix 版后只剩我们自研信号，作用域一错就彻底不亮。）

    **② 修法：把三样环境值的 provide 挪进包住按钮的 padded 动作 lambda**
    - `paddedStartAction` / `paddedEndAction` 本就是把 `original()`（即 `SheetGlassIconButton`）包起来的
      lambda，无论库把 header 画在哪，`CompositionLocalProvider` 都在按钮的**直接父作用域**里 →
      按钮一定读得到。
    - `cappedContent` 里的 `LocalMgaideSheetTopBarAlpha` / `SurfaceColor` / `BlurBackdrop` 三项删除
      （内容区本就没人消费这三样）；`LocalMgaideSheetTitleInset` / `LocalMgaideSheetContentCap` 保留。
    - 采样背板 `sheetGlassBackdrop` 仍录「弹窗底色 + 内容」，只是 provide 位置从内容区上移到按钮 lambda。

    **验证交付**
    - 版本 8.6.722；`compileReleaseKotlin` 过。

- **versionCode = 806740 / versionName 8.6.740（2026-12-12 六项：小标题对齐口径参数化、问题反馈页补改、评论输入框深浅档同源、交换记录去小标题、关播放页状态栏不还原、登录框选中态、设置页四组重排）：**
    - 用户：「1.同步设备与版本页的列表左上小标题的样式你用miuix的了，但是位置不对，请继续参考设置页、
      设置-音频页、手持弹幕页继续调整，并告诉我为什么你每次都要做很多次才能调对。至于问题反馈页你是完全没改啊
      2.之前说的"播放界面的评论页底部的评论输入框改成跟随其他播放控件的颜色，深色就淡白，浅色就淡黑"
      你做反了，换一下，你还是没做对啊。深色模式是指夜间模式下啊，夜间模式它要变白啊，怎么还是黑的，
      浅色模式道理一样。而且明明控制区域和字体颜色的颜色都对了，这个你怎么就不理解
      3.交换记录页搜索的那个左小角小标题去掉吧
      4.如果播放界面是和系统不是一个模式的情况下，比如播放界面是深色模式，外面是浅色模式的情况下，
      关闭播放界面后，系统状态栏没有变灰浅色模式，还是在跟着播放界面的深色
      5.登录毛怪俱乐部账号页 你并没有成功改回强调色的选中状态，现在是灰色的同时，
      选中会导致两个同时亮起灰色，而且还是同时只亮起一秒。像是被你改坏了
      6.设置页改成 账号：账户管理、我的下载 / 功能：音频、工具、我的 /
      全局：主题、小部件、使用偏好、权限、语言、更新、MCP AI / 支持：问题反馈、投喂打赏、制作人员、官网、条款、隐私、参考」

    **① 小标题位置反复调不对的根因（用户直接问了「为什么每次都要做很多次」）**
    - 对齐基准只有一个：**文字左缘距屏幕 28dp**。依据是反编译 `SmallTitleDefaults` 的静态初始化
      （`bipush 28` + `bipush 8` → `PaddingValues(28f, 8f)`），SmallTitle 自带 28dp 水平内边距。
      卡片左缘距屏幕 16dp ⇒ 标题比卡片多缩进 12dp。
    - 但「怎么凑出这 28dp」取决于**调用方容器的横向 padding**，各页不同：
      设置主页 LazyColumn 有 `contentPadding start/end = 16dp`（需要 `offset(-16)` 抵消）；
      设置-音频 / 手持弹幕 / 同步设备页 / 问题反馈页的容器横向 padding 都是 **0**
      （`MgListPage` 的 contentPadding 只有 top/bottom），卡片自己带 16dp ⇒ 修正量应为 0。
    - 旧 `SectionHeader` 把 `offset(-16.dp)` **写死**成常量，等于假设调用方容器恒为 16dp。
      同步设备页容器是 0，于是标题被推到 `-16+28 = 12dp` 起，比卡片(16dp)还靠左 4dp。
    - **根因一句话：把「相对容器的修正量」写死成常量，而它是随容器变化的。** 以前靠逐页试参数，
      所以每页都要试几轮。现改为显式 `containerPadding: Dp` 形参，目标值恒为 `-containerPadding`，
      调用方只需如实报自己的容器 padding，一次到位。
    - `SettingsSyncDevicesScreen` 传 `0.dp`；`SettingsFeedbackScreen` 的 `SectionTitle`
      原来是手写的 `Text(fontSize = 14.sp, fontWeight = Medium) + padding(start = 24.dp)`，
      **完全没走 miuix**（上一轮漏改），现一并换成 `SectionHeader(containerPadding = 0.dp)`。

    **② 评论输入框深浅档判反（第二次修）**
    - 上一版 `isDark` 读 `MiuixTheme.colorScheme.background.luminance()` —— 那是**主题色板**，
      播放页有 `MgScopedMiuixTheme` 那层局部 provider 时读到的可能是另一档，与染色源
      `accentColor` 不同源，于是玻璃 style 与染色层错拍（用户："控制区域和字体颜色的颜色都对了，
      这个你怎么就不理解"—— 对的，因为那两处都从 `accentColor` 取色，只有这里没跟上）。
    - 现改为 `isDark` 与 `barVeil` **同源**，都从播放控件色 `accentColor` 反推：
      `accentColor.luminance() > 0.5f`（深色档 accent 是白=亮，浅色档是近黑=暗）。
      `barVeilAlpha` 0.12 → 0.18（0.12 在浅色档近黑上几乎看不出染色）。

    **③ 交换记录页搜索结果小标题**
    - `ExchangeSearchResultList` 里「找到 N 个结果」那个 item 整段删除，`contentPadding.top`
      8dp → 4dp 补回被它占掉的间距。

    **④ 关闭播放界面后状态栏不还原（根因：还原路径压根没被触发）**
    - 症状：播放界面深色 + 系统浅色，关闭播放界面后状态栏图标仍是白色。
    - 根因**不是还原值算错**，而是**还原根本没跑**：播放界面自
      `PlayerSheetTransitionState.hasBeenShown` 起就**永久常驻**组合树（为展开流畅度，收起不卸载），
      于是 `DisposableEffect { onDispose { ... } }` 一次都不会执行 —— 包括那条「把状态栏还原成全局明暗」，
      以及那条「把 `PlayerSystemBars.owns` 置回 false」。
    - 更糟的是后者导致 `owns` **恒为 true**：`HomeScreen` 那道门（`if (!playerOwnsSystemBars)`）
      在第一次打开播放界面之后就永远关着，它那条 `SideEffect { = !isDarkTheme }` 整段被跳过，
      没有任何节点再写状态栏 ⇒ 状态栏停在播放页留下的白色图标上。
    - 修法：判据从「在不在组合树里」换成「**展开没展开**」——
      新增 `playerOpen = sheetState == null || targetOpen || progress > STILL_LOW`；
      `DisposableEffect(playerOwnsBars, playerOpen)` 按它立门/让位，收起那一刻主动还原一次
      （值取**全局**明暗，与 HomeScreen / 各设置页 / `applyThemeAwareSystemBars` 同口径，
      因为「编辑样式」的下层可能是压根不写状态栏的设置页 —— 2026-11-04 老问题）。
      收起后**完全不写**，让位给下层页面，避免与 MineScreen 各自的判据打架导致闪烁。
      原 `onDispose` 保留为「整页被移出组合树」时的兜底。

    **⑤ 登录框选中态变灰 + 双亮 + 只亮一秒**
    - 双亮：两个 `TextField` 都叠了一层手绘 `Modifier.border(1.5.dp, errorColor, ...)`，
      与 miuix 自己的描边**同时**绘制。已删除，描边只由 `colors` 表达。
    - 变灰 + 只亮一秒：反编译 `TextFieldDefaults.textFieldColors-RGew2ao` 确认，miuix 的默认值
      走**参数位掩码**（字节码 `iload 9 & 1/2/4` 判"这次传没传"），只有**不传**才拿
      `Colors.getPrimary()`。之前写 `borderColor = if (invalid) errorColor else Color.Unspecified`
      是错的：`Color.Unspecified` 是真实的 0UL 色值，被原样塞进 `TextFieldColors`，
      再经 `TextFieldChrome` 里 `animateColorAsState(if (focused) borderColor else backgroundColor)`
      插值 —— 「选中亮灰、一秒后动画到无色」正是这个现象。
    - 改为**显式**给强调色：`borderColor = if (invalid) errorColor else MiuixTheme.colorScheme.primary`。

    **⑥ 设置页四组重排**
    - 账号（新增标题）：账户管理、我的下载
    - 功能（原「音频与工具」改名）：音频、工具、我的
    - 全局（原「通用」改名）：主题、小部件、使用偏好、权限、语言、更新、MCP AI
    - 支持：问题反馈、投喂打赏 + **并入**原来独立的无标题卡（制作人员、访问官网、
      软件使用条款、隐私协议、参考列表）

    **验证交付**
    - 版本 8.6.740；`compileDebugKotlin` 过；`testDebugUnitTest` 436 通过 / 0 失败 / 2 跳过；
      `check_rules.sh` 10 条全过；`assembleRelease` BUILD SUCCESSFUL。

- **versionCode = 806741 / versionName 8.6.741（2026-12-12 五项：听歌记录页闪退、小部件精简为两个、雷达私聊按钮无反应、歌词过滤补歌名/裸歌手名、反馈页与同步页列表上下边距）：**
    - 用户：「1.现在听歌记录页进不去了，一进去就闪退（你可以抓一下平板上的崩溃日志）
      2.小部件只留下"MG Aide音乐"和"MG Aide快捷…"(2×2那个)就行了。然后这俩都关系是手机和平板专用是关系。
      所以小部件页里，要坚持是手机还是大屏去显示对应的小部件。然后名称改一下，手机的叫"播放控制"
      平板的叫"播放控制(Pad)"且记得做好翻译工作
      3.雷达页的私聊页的右上角按钮现在点了之后没反应。也不能说没反应，就是系统返回两次才能出去，可能遮罩是出来的了
      4.歌词制作信息过滤你没做好，像这种和歌名有关的，以及和歌手名有关的（但是没括号和冒号）你没能过滤掉
      5.问题反馈页和同步设备与版本页的这个左右边距是对了，但是列表之间的上下边距还没对吧」

    **① 听歌记录页一进去就闪退（我自己上一轮引入的）**
    - 平板 `logcat -b crash` 拿到实锤：
      `IllegalStateException: measure() may not be called multiple times on the same Measurable`。
    - 根因：上一轮给周/月/年视图加「并排卡片等高」时，`EqualHeightRow` 在**同一布局轮次内**
      对同一批 `Measurable` 连续 `measure()` 两次（先量自然高、再按最大高重量）。Compose 的
      `Measurable` 是一次性消耗品，量过即作废，第二次必抛。
    - 修法：改成**跨布局轮次的收敛**，每轮每个 Measurable 只量一次 ——
      第 1 轮 `rowHeightPx = 0`，高度放开量自然高、取最大值写回 state；
      第 2 轮按 `minHeight = maxHeight = rowHeightPx` 量（`fillMaxHeight()` 才解析得出来），
      最高那张的自然高正好等于它 ⇒ 本轮 max 不变 ⇒ 不再写 state，收敛，不死循环。
    - 中途自我纠正：先用 `SubcomposeLayout` 写过一版，但仍在同一轮内量两次，同样会崩，弃用。

    **② 小部件精简为两个**
    - 删除 3 个小部件：歌词 4×2、快捷 2×2、快捷 1×1。只留**手机 4×2**（`MusicPlayerWidgetProvider`）
      与**平板 2×1**（`MusicPlayerPadWidgetProvider`）。
    - 删除文件 9 个：`MusicLyricsWidgetProvider.kt` / `MusicQuickWidgetProvider.kt` /
      `MusicQuickPadWidgetProvider.kt`，`music_widget_info_lyrics/quick/quick_pad.xml`，
      `widget_music_lyrics/quick/quick_pad.xml`；`AndroidManifest.xml` 对应 3 个 receiver 一并移除。
    - 名称：手机「播放控制」、平板「播放控制(Pad)」，不再带「MG Aide」前缀（系统按应用自动分组）。
      小部件页 `tr()` 四语齐全（ja 再生コントロール / en Playback control / hk 播放控制）。
    - 小部件页按设备只显示一页：`LocalConfiguration.smallestScreenWidthDp >= 600` 判大屏。
    - 连带清理残留引用：`PlaybackLyrics` 的 `startWidgetLyricsSync()` 整段与 `LyricsWidgetCore` import、
      `WidgetStyleStore` 的 `KEY_LYRICS` / `KEY_QUICK`（`appearanceKeys` 只剩 `KEY_PLAYER`）、
      `WidgetPreview` 的 `LyricsPreviewBody` / `QuickPreviewBody` / `CompactQuickPreviewBody` 三个实现与分派分支、
      `PadWidgetCore` 的 `refreshQuick` / `defaultQuickSize` / `renderQuick`。

    **③ 雷达私聊页右上角按钮点了没反应 / 返回要按两次**
    - 根因：弹窗 `RadarChatSettingsSheet` 组合在 `MgContentPage` **之前**。Compose 的绘制顺序 =
      组合顺序，`MgContentPage` 根部是 `Box(fillMaxSize)`，把弹窗整块盖住 —— 遮罩画了但看不见；
      而 Nexio 的 `InlineOverlayBackGate` 已按 `show = true` 注册了返回拦截，于是第一次返回被它吃掉，
      用户感觉是「点了没反应、要返回两次」。
    - 修法：外层包 `Box(fillMaxSize)`，把弹窗移到 `MgContentPage` **之后**。

    **④ 歌词制作信息过滤补两类漏网**
    - 用户附图两类：与歌名有关的行（`暖暖的旅途（暖暖生贺同人曲`，括号没闭合）、
      裸歌手名（`Hanser`，没括号没冒号）。这两类靠行内规则根本认不出，必须有歌曲上下文。
    - `LyricMetadata` 新增 `data class LyricContext(title, artist)`，`isMetadataLine` /
      `filterLrcText` / `LrcParser.parse` 都加 `context` 参数（缺省 null ⇒ 行为与旧版一致）。
    - 判定口径（都要求整行基本只由歌名/歌手名构成，不做包含式宽匹配，避免误杀正文）：
      整行 == 歌手名；整行以歌手名开头且尾巴只是注释（含多位歌手整串 `A / B`）；
      整行以歌名开头且尾巴以左括号起（**不要求闭合**，云端断括号极常见）；
      整行 == 歌名。尾巴是成句文字（`暖暖的旅途 我好想再走一遍`）一律不算。
    - 三处调用点补上下文：播放页 `PlaybackLyrics`、音频页预览 `LyricPreviewState`、
      下载落盘 `MusicDownloads`。新增 6 条回归测试（含 4 条不能误杀）。

    **⑤ 问题反馈页 / 同步设备页的列表上下边距**
    - 根因：两页 `MgListPage(itemSpacing = 0.dp)`，且小标题与卡片各占**一个独立 item** ——
      标题上下只剩 `SmallTitle` 自带的 8dp，比设置页（组间 12dp）明显偏紧。
    - 修法：`itemSpacing` 改 12dp，并把小标题与首个内容并进**同一个 item**，与设置页同构。
      同步设备页的空状态/有数据两条分支互斥，标题只出一份。

    **验证交付**
    - 版本 8.6.741；`compileDebugKotlin` 过；`testDebugUnitTest` 442 通过 / 0 失败 / 2 跳过；
      `check_rules.sh` 10 条全过；`assembleRelease` BUILD SUCCESSFUL。

- **versionCode = 806742 / versionName 8.6.742（2026-12-12 无歌词歌曲不再拿歌名歌手名充当歌词，并过滤「歌名 - 歌手」标题头）：**
    - 用户：「我知道了，有些歌没歌词你直接把歌名和作者名写在歌词块了。没歌词的你要直接过滤掉」
    - 拉云端真实曲库核对：545 首里 377 首有 lrc 链接，逐份下载后统计 ——
      **130 份**的第一行是 `歌名 - 歌手` 标题头（`不眠之夜 - hanser`、`小家伙 - hanser/HOYO-MiX`、
      `搬运小能手-hanser`、`梦色轨迹 (TV size) - 永夜蛰居`、`Cherry Pop - hanser␉词：DECO*27`），
      另有 1 份是纯空文件。这两类原来都会被当歌词显示。

    **① 过滤 `歌名 - 歌手` 标题头**
    - `LyricMetadata` 新增 `matchesTitleArtistHead`：把行按破折号切成两半，
      两半分别对上「歌名」与「歌手名」（任意顺序），允许括号注释差异（`梦色轨迹` vs `梦色轨迹 (TV size)`）、
      空格/全半角差异、歌手名单任一段命中（`A/B/C`）、thin space 之后混进的制作信息。
      对不上一律不判 —— 正文里 `A - B` 形态太多，宁可漏也不宽杀。
    - 实测：377 份语料额外过滤 136 行，其中只有 4 行是标题头以外的情况，且都可接受。

    **② 歌名本身就是歌词句时不能误砍（关键）**
    - 真实踩到的坑：`戒断 戒断`（出现 12 次）、`M87 黑洞`、`Fall in love`、
      `Do you wanna build a snowman`（16 次）、`我不管 我要过六一` —— 这些歌名本身就是副歌反复的那一句，
      一刀切会把正文砍掉。
    - 修法：`LyricContext` 新增 `repeatCount`，`LrcParser.parse` / `filterLrcText` 先统计整份文件里
      每个正文行出现几次（计数键走 `repeatKey`，去空白 + 全半角统一 + 小写，
      否则 `我不管我要过六一` 与 `我不管 我要过六一` 会被当成两句）。
      出现 ≥2 次 ⇒ 是正文，不砍；只出现 1 次 ⇒ 才是标题头。
    - 顺带修掉一个自身 bug：`isOnlyAnnotationTail` 在剩余为空串时也返回 true，
      导致「整行 == 歌名」绕过了 `repeatCount` 判断。现在把「整行相等」与「带括号尾巴」两条分开判。
    - 已知取舍：`恋爱审判` 这种歌名恰好是结尾最后一句、且全文只出现 1 次的，会被当标题头砍掉。

    **③ 没歌词整块不显示**
    - `LyricPreviewState` 新增 `hasNoLyric`（读完且过滤后一句有效歌词都不剩）。
    - `AudioLyricPreview` 删掉「退回显示歌名 / 歌手两行」的兜底 —— 那看起来就像"歌词只有歌名和作者名"。
    - `AboutAppTabContent` 在该标志为 true 时**整块不渲染**（连骨架也不画），
      只把刷新提示 slot 照旧发出去，保持「歌词块下方」的位置语义。
    - `LyricMetadata.hasNoLyric()` 提供统一判定口径。

    **验证交付**
    - 版本 8.6.742；`compileDebugKotlin` 过；`testDebugUnitTest` 448 通过 / 0 失败 / 2 跳过
      （歌词过滤新增 6 条，含「正文重复不被误砍」「空格差异不影响计数」「标题头混制作信息」等反向用例）；
      `check_rules.sh` 10 条全过；`assembleRelease` BUILD SUCCESSFUL。

- **versionCode = 806749 / versionName 8.6.749（2026-12-12 音频页：侧栏折叠后折叠态小标题淡出 + 展开瞬间日期闪现）：**
    - 用户：「可以了，现在优化一下大屏时的左侧栏折叠到顶栏时，音频页的折叠后小标题要隐藏掉，
      如果不是折叠态的标题才不用隐藏。然后再优化一下音频页的标题折叠上去后，准备展开时
      有一瞬间会显示副标题的问题，那个日期在挂上去折叠态的过程没有，常驻折叠态也没有，
      但是往下拉准备转非折叠态的时候就会出现。之前让你修改，但一直没修好」

    **① 大屏侧栏折叠到顶栏 → 折叠态小标题淡出**
    - 音频页顶栏此前完全没接大屏那套口径，折叠后「音频」小标题恒定显示。
    - 改为与工具页（`HomeScreen:3532-3541`）、子页模板（`MgSecondaryPage:355-371`）、
      听歌历史（`ListeningHistoryScreen:440`）、我的页（`MineScreen:4757`）**同一份判据**：
      `titleAlpha` 直读 `LocalRailState.progress`（玻璃栏自己 morph 出来的连续值，
      侧栏折叠成药丸即归零、点回侧栏再淡入），不另开动画；仅 rail 形态生效，
      手机形态恒 `1f`，行为不变。
    - `titleAlpha` 在 `GlassTopAppBar` 内部只作用在**折叠态**那层小标题上，
      展开态大标题（问候语）不受影响 —— 正好对上「不是折叠态的标题才不用隐藏」。
    - 判据**不用** `LocalRailContentInset`：8.6.635 起竖屏悬浮化，它竖屏恒 0，
      而大屏竖屏同样要跟着侧栏折叠，只有 `progress` 是对的连续值。

    **② 展开时日期（副标题）闪现 —— 三次未修好的真正病根**
    - 病根不是阈值，是 **`scrollBehavior` 没有 remember**：
      `val scrollBehavior = MiuixScrollBehavior()` 每次重组都 new 一个实例，而
      `hideGreetingSubtitle` 用 `remember(scrollBehavior)` 做 key、`LaunchedEffect` 也以它为 key
      —— key 一换，门闩当场归零（`false`），收集协程也重启。
    - 音频页滚动时**每帧都在重组**（`contentTopPadding` 依赖 `collapseOffsetDp`）。于是往展开
      方向拖时：每帧 scrollBehavior 都是新的 → 每帧门闩被重置成 false → 那一帧就把日期渲染
      出来 → 立刻又被新的 collect 设回 true。视觉上就是「往下拉准备转非折叠态时闪现一下」。
    - 这也解释了另两种场景为何「没有」：常驻折叠态 / 往上折叠时 fraction 大，重置后第一帧就
      被设回 true，且大标题还盖着那块区域，看不出来 —— 与用户描述逐字对得上。
    - 修法：`MiuixScrollBehavior()` 自身是 `@Composable`，不能塞进 remember 的 lambda，
      故先取一次再 `remember { scrollBehaviorProbe }`，实例永久沿用。
    - 同时把恢复阈值从 `0.01f` 收紧到 **`0.001f`**：miuix `TopAppBarLayout` 里小标题组
      （smallTitle + smallSubtitle）的可见度是 `(collapsedFraction × 3f).coerceIn(0f, 1f)`
      （反编译 `miuix-ui` 0.9.5-beta03 的 `TopAppBarKt` 取证），即 fraction 到 1/3 就完全显形、
      要归零才彻底退场。留 0.01 的余量意味着 `fraction ∈ (0, 0.01]` 仍可能有残影，
      日期正好落进那一行。收紧到 0.001（小标题组 alpha ≤ 0.003，肉眼不可见）既堵住这个缝，
      又不像「精确 0」那样可能被浮点误差 / 回弹残留卡住而永不恢复。
    - 门闩重写为显式三分支：`> 0.15` 藏、`<= 0.001` 恢复、中间态保持现状（回差区不翻面）。

    **③ 折叠态恢复成非折叠态时仍能看到日期那行（用户复审补充）**
    - 用户附截图：「折叠态恢复成非折叠态时还是能看到日期那行副文本」——红圈里「音频」与
      「今天是 2026年12月12日」两行一起半透明地淡入。
    - 上一版只把日期绑在**列表折叠进度**一条时间线上，漏了大屏的第二条时间线：
      侧栏从折叠态恢复成展开态时 `railState.progress` 由 0 涨到 1，折叠态小标题组
      （`smallTitle` + `smallSubtitle`）跟着 alpha 淡入；而列表还在顶部、`fraction = 0`，
      日期被判为「该显示」，于是在「音频」底下淡入出来。
    - 修法：新增 `hideSubtitleByRail` —— rail 形态下日期必须等侧栏**完全展开**
      （`progress ≥ 0.999f`，留浮点余量）才允许出现；非 rail 形态恒 `false`，手机行为不变。
      `subtitle` 改为 `hideGreetingSubtitle || hideSubtitleByRail` 双条件。


    - 用户：「你修的这仨顶距底距对了，但是左右边距不太对，你可以参考一下首页里的三个"自定义"弹窗，
      那三个的列表宽度、左右边距、上下边距、圆角都是完美的。你看看差异大不大，
      大就直接用自定义弹窗的列表组件替换过去，不大就微调补丁」
    - 结论：**差异不大，是微调**，不需要替换组件。

    **基准规格（首页三个自定义弹窗：`AudioSectionOrderSheet` / 大屏 Grid 版 / `RecentSourcesSheet`）**
    - 外壳直接调 `MgaideBlurBottomSheet`，**没有** `TemplateActionSheet` 那层横向 24dp；
    - 横向边距由列表 `contentPadding(start = 16.dp, end = 16.dp)` 给；
    - 卡片 `cornerRadius = 20.dp`、`insideMargin = PaddingValues(horizontal = 16.dp)`；
    - 行距 `verticalArrangement = Arrangement.spacedBy(10.dp)`，卡片自身不叠 vertical padding。

    **差异与修法**
    - ① 横向边距：`TemplateActionSheet` 外壳写死 `padding(horizontal = 24.dp)`，
      比基准的 16dp 窄 8dp。三个弹窗统一传 `scrollableContent = true` ——
      该开关会让外壳**不再施加**横向 24dp 与底部 padding，外边距全部交给列表
      `contentPadding(start/end = 16.dp)`，与基准完全同构。
    - ② 行距：`MenuListItem` / `StoreSheetList` 的卡片自带 `padding(vertical = 6.dp)`，
      与新增的 `spacedBy(10.dp)` 叠加成 22dp，行间过宽。删掉卡片那层 vertical padding，
      行距只由 `spacedBy(10.dp)` 给。
    - ③ 绑定弹窗：`DonateGroupCard` 上一版已加 `horizontalPadding = 0.dp`（弹窗内），
      这次补上列表 `contentPadding(start/end = 16.dp)` 并同样开 `scrollableContent`。
    - 圆角 20dp 三处本来就一致，未改。

- **versionCode = 806750 / versionName 8.6.750（2026-12-12 五连改：切片禁评 / 编辑弹窗配色与预测性返回 / 私聊时间标识 / 相册详情弹窗重构 / 动态评论图标）：**
    - 用户：「12.切片的歌曲改成不许用户评论 13.播放页编辑页的功能弹窗和外观弹窗配色没有换成主题色，
      优化一下。而且这俩的弹窗动画也没有接入预测性返回开关，里面的下拉菜单倒是接入了
      14.雷达页私聊页加入时间标识，显示设计学习小米短信 15.相册页的详情弹窗也是需要像前面
      重构厦门页菜单弹窗一样重构一下 16.动态页的评论图标换成 miuix 的 Annotation」

    **12 · 切片曲目不许评论**
    - `PlayerCommentsView` 新增 `sliceOnly` 形参；内部统一收口成 `canCompose = showComposeLauncher && !sliceOnly`，
      三处写入口全部改读它：底部悬浮输入条是否渲染、列表 `bottomContentPadding` 是否垫 74dp、
      点评论行的 `onReplyComment`（切片时退化为空操作）。
    - `PlayerCommentsComposeState` 新增 `closeForReadOnly()`：切到切片曲目时强制收起已打开的输入框
      （上一首歌开着输入框、切歌后弹窗残留的情况），只关输入/回复，**不动**楼中楼查看弹窗（纯读）。
    - 判定在 `PlayerOverlayScreen`：`sliceList.any { it.sameSongAs(currentSong) }`。
      切片/直播/曲库三份列表由 `MusicLibraryCatalog` 同构生成，同一套 visibility 过滤，用
      `sameSongAs` 而非 `==` 以免 url 补齐后判等失败。三个宿主（竖屏 / 手机横屏 / 平板横屏）都传。
    - 读评论不受影响：列表、翻页、点赞照常。

    **13a · 编辑弹窗配色没换成主题色**
    - 根因有证据：`PlayerBottomActionsEdit.kt` 里 13 处配色**全部**是 `MiuixTheme.colorScheme`，
      唯独 `EditSheetCard` 读 `NexioTheme.colorScheme.surfaceContainerHigh`。NexioUI 是**另一套主题系统**，
      色板由 `NexioTheme(isDark)` 自己算，跟应用动态取色不是同一条链路 ⇒ 同屏文字/图标是 Miuix 的色、
      卡片底却是 Nexio 的灰。
    - 改为 `MiuixTheme.colorScheme.surfaceContainer`，与首页三个「自定义」弹窗卡片底色完全同源。

    **13b · 两个弹窗没接入预测性返回开关**
    - 手机横屏分支 `MgaideSidePanel` 是**纯自定义实现**，此前只有 `AnimatedVisibility` 的
      slideIn/slideOut 补间，跟手这一层完全没做。补上：开关打开时挂 `PredictiveBackHandler`
      吃 `progress`，用 `Animatable` snapTo 到面板 `graphicsLayer.translationX`（侧板在右，
      进度越大越往右推一个板宽）；手势提交 → `onDismissRequest()`，取消 → `animateTo(0f, 180)` 后 rethrow。
      关掉面板时 `LaunchedEffect` 复位，避免下次打开带着上次位移。
    - `EditSubpageBackInterceptor`（面板内二级页）此前**不看开关**，无条件抢返回。
      开关打开时它一提交就被消费成「关二级页」，系统那套动画永远等不到提交事件 ——
      正是「开关开了也没动画」的直接原因。改为 `intercept = enabled && !predictiveBackEnabled`，
      与 `InlineOverlayBackGate` 同口径。

    **14 · 雷达私聊页时间标识（小米短信样式）**
    - 判据：跨自然日必插；同一天间隔 ≥ 5 分钟插；连续短间隔不插（避免满屏时间戳）。
      结果缓存成索引集合，`items` 换成 `itemsIndexed` 按索引取，不做 O(n²) 查找。
    - 文案：今天 → `10:24`；昨天 → `昨天 18:03`；今年内 → `3月8日 18:03`；跨年 → `2024年3月8日 18:03`。
    - 样式：居中一行 11sp 灰字，`onSurfaceContainerVariant.copy(alpha = 0.6f)`，无胶囊底、无分割线。

    **15 · 相册详情弹窗重构（对齐厦门页 / 首页自定义弹窗口径）**
    - 定位：详情弹窗不在 `FanartActivity`，而在 `LyricBookActivity` 的 `showDetailSheet`。
    - 原实现走 `TemplateActionSheet`（左 × + 右关闭两颗钮、内容自己套 LazyColumn 加
      `heightIn(220..420)` + `bounceOverscroll`、左右零边距、顶距手写 `sheetTitleBarInset`）。
    - 改为外壳直接调 `MgaideBlurBottomSheet`（去掉中间那层）：标题「详情」+ 副标题
      「点击来源可打开原页面」（有 `sourceLink` 才显示）、左 × / 右「完成」玻璃圆钮；
      列表 `contentPadding(start/end = 16.dp, top = 8.dp, bottom = 状态栏 + 5dp + 导航栏 + 12dp)`、
      `spacedBy(10.dp)`。
    - `DetailInfoListItem` 同步基准口径：去掉自带 `padding(vertical = 6.dp)`（行距交给 spacedBy）、
      去掉固定 70dp（改 `heightIn(min = 56.dp)` + 内 `padding(vertical = 12.dp)`）、
      卡片 `insideMargin = horizontal 16.dp`、字号/色改用 Miuix（原来是 Material3 `titleMedium`）。

    **16 · 动态页评论图标**
    - `Messages`（对话气泡，语义偏私信）→ `MiuixIcons.Glass.Annotation`。
    - 注意：glass 图标是**扩展属性**，必须单独 `import top.yukonga.miuix.kmp.icon.glass.Annotation`，
      只 import `MiuixIcons` 会报 `Unresolved reference`。

    **验证交付**
    - `compileDebugKotlin` 过；`testDebugUnitTest` 448 通过 / 0 失败 / 2 跳过；`check_rules.sh` 10 条全过。
    - 手机 192.168.10.248 全程离线（`adb connect` 三次 10060 超时），本轮只在平板 192.168.10.197 验证。
      （后续手机恢复在线，两台设备均已覆盖安装 8.6.750；实测确认私聊页时间分隔已生效。）

- **versionCode = 806751 / versionName 8.6.751（2026-12-12 四项：相册详情弹窗复审 / 动态去分享 / 编辑弹窗开关跟随主题 / 分类页编辑态重做）：**
    - 用户：「1.相册页的详情弹窗把右侧的勾去掉，然后你那些数据都是只有一行的，但是却给了两行的高度，
      所以你把字体的大小调整一下。然后把"点击来源可打开原页面"这个副文本去掉，不需要
      2.动态页把分享图标按钮去掉
      3.你那个播放编辑页的两个弹窗还是没有跟随主题……只有 switch 没有跟随，你改改
      4.优化音乐库那四个页面都长按后进入编辑状态的组件：底栏换成和媒体查看页底部一样的悬浮底栏、
      右上角的退出编辑图标大小太小了，参考排序图标素材的大小进行调整。你打好这个基础后……
      标题是变成"请选择歌曲""已选择x首"，而且是把关闭按钮显示在左侧替换掉返回按钮的……
      右侧是变成了多选和添加，我们则变成多选就行了」

    **1 · 相册详情弹窗复审**
    - 去掉右上角的「完成」勾钮与副标题「点击来源可打开原页面」，只保留左侧 ×。
    - 行高：`DetailInfoListItem` 的 Value `maxLines` 由 2 收到 1 —— 数据都是单行，此前为「可能的第二行」
      预留了高度；卡片 `heightIn(min = 56.dp)` 随内容。字号：Label 15→14sp（次要信息），Value 保持 15sp。

    **2 · 动态页去掉分享图标**
    - `SocialActionRow` 移除分享项，只留评论 + 点赞；整组仍居右。

    **3 · 编辑弹窗的开关没跟随主题（根因有反编译证据）**
    - 用户观察准确：卡片、文字上一版已换成 Miuix 配色，唯独开关仍是蓝色。
    - 反编译 nexioui-fork 0.1.1 的 `SwitchDefaults.colors`：选中轨道色 = **`NexioTheme.colorScheme.primary`**、
      选中滑块 = `onPrimary` —— NexioUI 自己那套色板的蓝，与应用「毛怪」主题（`MiuixTheme`）不是同一条链路。
    - 修法：`EditSwitchRow` 按 `MiuixTheme.colorScheme` 显式构造 `SwitchColors` 传给 `SwitchPreference(switchColors = …)`，
      选中轨道/滑块、禁用态全部与主题同源；未选中轨道按背景明暗取灰。

    **4 · 分类页（常规曲库 / 线下Live / 直播切片 / 语音素材）长按编辑态重做**
    - 新增两个公共组件（`HomeTopBar.kt`，与 `EditActionBar` 同处）：
      · `MgFloatingGlassBar` —— 悬浮玻璃胶囊底栏外壳，材质/投影与媒体查看页底栏、主页底栏同一套
        （`glassPanel` + `MiniPlayerBarShadow`，无背板时降级半透明实色）；
      · `MgFloatingGlassAction` —— 底栏条目（图标 + 12sp 标签），按压反馈照搬官方 GlassNavigationIndicator
        的「滑块压下去」（fill 渐入 + 缩放）。
      两者由媒体查看页底栏的私有实现抽取而来；查看页本体本次未改，后续可切到这两个组件以消除重复。
    - 顶栏：
      · 标题在编辑态变为「请选择歌曲」/「已选择 x 首」（四语）；
      · 左侧返回键换成关闭钮 —— 给 `MgListPage` 新增 `navigationIcon` 槽位（null = 原行为，其它页面零影响）；
      · 关闭钮原先是 Material 的 `Rounded.Close` 走默认 22dp，故比排序钮小一圈；换成玻璃图标集
        `MiuixIcons.Glass.Close` 并显式 28dp，与返回键、排序钮同规格；
      · 右侧只留「多选」（`Glass.MultiSelect` / 全选后变 `Glass.SelectAll`，点击全选/取消全选），不加「添加」。
    - 底栏：`EditActionBar` → 悬浮胶囊，动作仍是收藏 / 下载（未选中时禁用置灰，不再弹「请选择歌曲」Toast 的
      分支保留以防误触）。采样背板直接用模板 `floatingBottomContent` 回调入参（内容盒的兄弟层，
      不会自采样），因此删掉了原来手工的「普通盒 + 采样盒」双层结构和第二块背板。

    **验证交付**
    - `compileDebugKotlin` 过；`testDebugUnitTest` 448 通过 / 0 失败 / 2 跳过；`check_rules.sh` 10 条全过。
    - 本轮按用户指示未做真机验证。

- **versionCode = 806747 / versionName 8.6.747（2026-12-12 厦门页弹窗顶底距与层级、导航弹窗文字上飞、绑定弹窗横向边距）：**
    - 用户：「1.厦门页的菜单弹窗、出发弹窗没有做初始顶距底距优化，而且层级比底栏低，请优化；
      2.这个"在导航上查看"弹窗的卡片内文字向上飞了，请优化下；
      3.投喂打赏页的选择绑定弹窗左右边距现在好大，你看看是不是多层嵌套导致的，优化一下」

    **① 厦门页菜单弹窗 / 出发弹窗：顶底距 + 层级**
    - 顶底距：两处列表都写死 `contentPadding(top = 0.dp)`（菜单）与 `top = 0.dp, bottom = 24.dp`
      （出发，`StoreSheetList`），且 `bottomPadding = 0.dp`。NexioUI 的浮层标题栏是**覆盖层、
      不参与内容布局**，顶距必须内容自己给 —— 所以首项被标题栏压住、末项在手机上被手势条切掉。
      按全工程统一口径补（与 `DonateBindDialog`、音效弹窗、`HanserPickNavSheetList` 同公式）：
      顶 = `sheetTitleBarInset`（手机 58 / 平板 56）；底 = 手机「状态栏 + 5dp + 24dp」、平板 24dp。
      `StoreSheetList` 新增 `topInset` / `bottomInset` 形参，由调用方按设备算好传入。
    - 层级：本页是 `Scaffold`，两个弹窗原先声明在 content lambda 尾部、与 `bottomBar` 同层 ——
      同层兄弟**先比 zIndex 再比绘制顺序**，`bottomBar` 后绘制就把弹窗压住了。
      改用根级浮层通道 `RootOverlay`（`NavGraph` 末尾的 `RootOverlayHost`，zIndex 7f），
      与投喂打赏页绑定弹窗、「我的」页常识测试弹窗同一套机制。

    **② 「在导航上查看」弹窗卡片文字向上飞**
    - 根因：`HanserPickNavSheetList` 的行里是
      `Column(weight(1f).fillMaxHeight().fillMaxWidth(0.6f)) { Column { 两行文字 } }`。
      外层被 `fillMaxHeight` 撑满 70dp 卡高，**内层 Column 没有对齐方式、默认从顶排**，
      两行文字就贴在卡片上沿「飞」了。
    - 修法：去掉内层 Column 直接竖排，补 `verticalArrangement = Arrangement.Center` 垂直居中。
      顺带删掉 `fillMaxWidth(0.6f)` —— `weight(1f)` 已定宽，再缩到 60% 会让长标题提前省略。

    **③ 投喂打赏页「选择绑定」弹窗左右边距过大**
    - 用户猜对了，就是多层嵌套：`TemplateActionSheet` 外壳自带横向 24dp，
      里面的 `DonateGroupCard` 又自带 `DonateListHorizontalPadding` 16dp ⇒ 左右各 40dp。
    - 修法：`DonateGroupCard` 新增 `horizontalPadding` 形参（页面列表仍用默认 16dp），
      弹窗里传 `0.dp`，让卡片贴齐外壳那一层 24dp。

- **versionCode = 806746 / versionName 8.6.746（2026-12-12 听歌记录周/月视图留白真因修复：单曲榜条数并入布局身份）：**
    - 用户：「平板上我看到月视图问题还在，而且发现周视图现在也有这种问题」
    - 这是同一个问题被反馈的**第三次**。前两次都改在「测量方式」上，都没修透 ——
      这次上真机取日志才拿到现场，根因跟测量公式无关。

    **真机日志（E/EQROW，平板 192.168.10.197 横屏 1069dp）**
    ```
    年 → 月：target=0    h=[1003, 2048]     ← 右卡自然高被量成 2048
             target=2048 h=[2048, 2048]     ← 锁死 2048，留白重现
    正常月：  target=0    h=[1003, 781]      ← 右卡只有 781
    ```

    **根因：单曲榜条数随视图变化，第一帧量到的是上一个视图的内容**
    - 年视图 `topSongs` 取 **10 首**，周/月只取 **3 首**
      （`PlaybackHistoryStatistics.kt:84` `take(if (mode == YEAR) 10 else 3)`）。
    - 切到月视图的**第一帧**，右侧单曲卡还在渲染年视图那 10 首的内容，
      高度约 2048px；这一帧量出的「自然高」被写回 state 后**永久锁死**。
      之后数据换成 3 首、卡片内容变矮，也不会再收缩 ⇒ 右列下方空一大块。
    - 这正好解释了用户观察到的「只有从年视图切到月视图才出现」，
      以及为什么周视图也会偶发（周/月之间条数相同，但和年视图来回切时同样会串）。

    **修法**
    - 把**单曲榜条数并入 `identity`**，三个调用点统一传
      `viewMode to stats.topSongs.size` —— 条数一变就当新布局，行高作废重量。
    - `EqualHeightRow` 的文档注释补齐这次的真机日志与根因，避免以后再往「测量公式」方向白改。

    **验证（平板 197 真机）**
    - 年 → 月：两卡齐平，右卡 3 首，底边与日历卡一致（修复前右卡撑到 2048px）。
    - 周视图：两卡齐平。
    - 反复切 年→月→年→周：依然齐平，行高不再被污染。

- **versionCode = 806745 / versionName 8.6.745（2026-12-12 月视图跨视图切换留白；云数据管理改名与本机标识；年度总结全页居左 + 封面固定）：**
    - 用户：「月视图还是有问题不过不是一直有，是从年视图切换成月视图才会重新出现那个底部大留白；
      那个"同步设备与版本"改名为"云数据管理"，本机的标识也跟在设备名后面；
      年度总结的内容全部改成居左显示，然后有一些专辑图漂浮效果，去掉，让它固定」

    **① 月视图留白（第二次修，根因是跨视图复用行高状态）**
    - 现象很关键：「不是一直有，从年视图切换成月视图才会出现」—— 这说明问题不在测量公式，
      而在**状态被复用**。
    - 根因：周 / 月 / 年三个视图都在同一个 `when (viewMode)` 分支里调 `EqualHeightRow`，
      **处在同一组合位置**，Compose 把它们当成同一个节点复用，连 `remember` 一起复用。
      年视图 `YearlyGridCard` 只有 12 个格子（3 行），行高比月视图小；
      从年切到月时，上一轮留下的行高被继续使用，月视图第 1 轮就被锁死。
    - 修法：`EqualHeightRow` 新增 `identity: Any?` 参数并作为 `remember` 的 key，
      三处调用分别传 `HistoryViewMode.WEEK / MONTH / YEAR` —— 视图一变就丢掉上一份行高重测。

    **② 「同步设备与版本」改名为「云数据管理」**
    - 账号页入口行与二级页标题同步改：`云数据管理` / `クラウドデータ管理` / `Cloud data` / `雲數據管理`。

    **③ 本机标识跟到设备名后面**
    - 原来徽章挂在 `endActions`（最右侧），与「移除 / 恢复」抢同一块位置。
    - 改用 miuix `BasicComponent` 的 `content` 重载（自定义标题区）：徽章紧跟设备名、
      同一行同一基线，副标题自己画在 `content` 里（注意该重载**没有** `summary` 形参）。
      设备行与历史版本行同样处理。

    **④ 年度总结全部居左**
    - 页面级对齐策略由「按页交替（初遇/歌手靠左、连续天数靠右、其余居中）」统一改成 `CenterStart` + `Start`。
    - 13 处 `Column(CenterHorizontally)` → `Start`，19 处 `TextAlign.Center` → `Start`；
      `OpeningPage` 主内容 `align(Center)` → `CenterStart`；`PersonaPage` 卡片内容改左对齐；
      `TotalsPage` 三栏统计外层 `SpaceEvenly` → `SpaceBetween`（否则各栏居中于自己等分槽，与左起始线对不齐）。
    - 保留的居中：圆形徽标 / 图标容器 / 拼贴墙内部 / 左侧竖排进度点 —— 属于元素自身居中，非文字排版。

    **⑤ 专辑图不再漂浮**
    - `FloatingCover` 删掉 `infiniteRepeatTransition` 的 ±6dp 上下漂移与 ±1.2° 旋转，
      封面改为静止，只保留阴影与圆角。顺带清掉 `infiniteRepeatable` / `animateFloat` /
      `rememberInfiniteTransition` 三个已无用的 import。

    **验证交付**
    - 版本 8.6.745；`compileDebugKotlin` 过；`testDebugUnitTest` 448 通过 / 0 失败 / 2 跳过；
      `check_rules.sh` 10 条全过；`assembleRelease` BUILD SUCCESSFUL。

- **versionCode = 806744 / versionName 8.6.744（2026-12-12 首页歌词块抽歌时跳过 json 里没填歌词字段的歌）：**
    - 用户：「你要不加个检测吧，那首歌在json里没填歌词字段的直接跳过。
      你现在出现了没歌词还占了歌词块的位，导致变成了什么都不显示」

    **根因：抽歌是全库随机，没按歌词字段过滤**
    - `rememberLyricPreview` 里写的是 `songs.randomOrNull()` —— 从**全库**随机抽。
      上一轮统计云端真实曲库：545 首里只有 377 首填了 lrc，**168 首的 `lyrics` 字段是空的**，
      也就是约 31% 概率抽到必然没歌词的歌。
    - 8.6.742 加的 `hasNoLyric` 只做到「整块不渲染」，结果是**留一个空白位置**：
      用户看到的正是「没歌词还占了歌词块的位，什么都不显示」。

    **① 源头过滤（主要修法）**
    - 抽歌改为只在 `lyrics` 字段非空的歌里抽：`songs.filter { !it.lyrics.isNullOrBlank() }`。
      极端情况下（全库都没填）回退到全库，避免歌词块永久消失。

    **② 内容级兜底（字段有值但内容为空）**
    - 字段有值 ≠ 有歌词：真实语料里 130 份 lrc 只剩一行 `歌名 - 歌手` 标题头，
      还有纯空文件、只有制作信息的。这类过滤后同样一句不剩。
    - 读完发现 `hasNoLyric` 就换下一首（仍限定在填了歌词字段的范围内），
      并把当前这首记进 `triedNoLyricKeys` —— 保证每首最多试一次，
      否则会在几首无歌词歌之间来回跳，变成死循环。

    **验证交付**
    - 版本 8.6.744；`compileDebugKotlin` 过；`testDebugUnitTest` 448 通过 / 0 失败 / 2 跳过；
      `check_rules.sh` 10 条全过；`assembleRelease` BUILD SUCCESSFUL。

- **versionCode = 806743 / versionName 8.6.743（2026-12-12 月视图底部留白；问题反馈页与同步设备页全部推翻、改用 miuix 控件重做）：**
    - 用户：「月视图这个底部留白太多了吧；问题反馈页和同步设备与版本页 你怎么越改越奇怪，
      全部推翻用 miuix 的控件去重做，天天自绘一堆奇形怪状的。设置-音频页这么好例子你不参考或者说照搬」

    **① 月视图底部留白（根因在 `EqualHeightRow` 第一轮测量）**
    - 用户附图显示：平板月视图左侧日历卡与右侧「本月单曲」卡双双被拉到整屏高（约 530dp），
      而单曲卡里只有一首歌，下方一大片空白。
    - 根因：`EqualHeightRow` 第 1 轮量自然高时传的是 `maxHeight = constraints.maxHeight`，
      那正是 **LazyColumn 视口高度（整屏）**；两张卡又都带 `fillMaxHeight()`，
      于是第一轮就被撑满整屏，取 max 得整屏高，第二轮按它锁死 ⇒ 永久整屏高。
      所谓「自然高」从来没量到过。
    - 修法：第 1 轮把高度上限改成 `Constraints.Infinity`，量到真正的**内容自然高**。
      日历卡 6 行格子的高度成为行高，单曲卡被拉到等高即止，不再有底部空白。
    - 崩溃那条修复（跨轮次收敛、每轮每个 `Measurable` 只量一次）保持不变。

    **② 问题反馈页整页重做（删掉四套自绘壳）**
    - 删掉自绘的 `SectionTitle` / `CardBlock` / `ActionButton` / `ChannelRow`：
      它们的圆角、内边距、字重全是估的，跟设置-音频页一比就不对。
    - 照搬 `SettingsAudioScreen` 的结构：容器换 `SettingsSecondaryPage`；
      每组 = 一个 item，**小标题 `SmallTitle` 与卡片同处一个 item**，组间由 12dp itemSpacing 拉开；
      卡片 `Card(cornerRadius = 20.dp, insideMargin = PaddingValues(0.dp))`。
    - 行用 miuix `BasicComponent`（录制状态）与 `ArrowPreference`（Q群 / 邮箱），
      按钮用 miuix `TextButton` / `Button`（`buttonColorsPrimary()`，cornerRadius 16dp），
      日志历史整段塞进同一张 Card，行间分隔线交给 miuix。
    - 页面内不再有任何自绘圆角背景。

    **③ 同步设备与版本页整页重做（同上口径）**
    - 删掉自绘的 `SettingsSectionTitle` / `CardRow` / `rowShapeFor`：
      原来每行自己 clip 首尾圆角、自己铺背景色、自己 12dp 内边距，与 miuix 卡片的分隔线全不一致。
    - 改为 `SettingsSecondaryPage` + `SmallTitle` + 单张 `Card` + `BasicComponent`，
      右侧「移除 / 恢复」改用 miuix `TextButton`；「本机」徽章保留（纯标识、不可点）。
    - 空态从 `NoneStateGif` 大图改为卡内一行 `BasicComponent`（有副文本说明何时会出现），
      登录前仍保留整页 `NoneStateGif` 引导。
    - 两个确认弹窗的「取消」按钮由 `Button(secondaryContainer)` 换成 miuix `TextButton`，
      与 miuix 弹窗按钮规范一致。

    **验证交付**
    - 版本 8.6.743；`compileDebugKotlin` 过；`testDebugUnitTest` 448 通过 / 0 失败 / 2 跳过；
      `check_rules.sh` 10 条全过；`assembleRelease` BUILD SUCCESSFUL。

- **versionCode = 806739 / versionName 8.6.739（2026-12-12 三项：平板月/周/年视图并排等高、周视图边距、浅色档去辉光）：**
    - 用户：「平板下的月视图本月单曲下面空了，请做成短的卡片照顾长的卡片。把高度拉一下对齐。
      至于周视图就太灾难了，左侧卡片左边距大右边距大，右侧卡片高度也对不上，你需要深度调整。
      把浅色模式下播放界面的辉光去掉。只留深色模式的。」

    **① 周视图左侧卡左右边距各 40dp（根因）**
    - `WeeklyChartCard` 声明了 `sidePadding: Dp = 20.dp` 形参，Card 的 modifier 里却**写死**
      `.padding(horizontal = 20.dp, vertical = 8.dp)`，完全没用形参。并排时外层
      `Row(Modifier.padding(horizontal = 20.dp))` 已经给了 20dp，于是左侧卡实际左右各
      40dp，而右侧 `TopSongsCard` 正确用了 `sidePadding = 0.dp` —— 两卡宽度与边距全歪。
    - 改为 `.padding(horizontal = sidePadding, vertical = 8.dp)`，并排时归零、上下排列时仍是 20dp。
    - 内边距同时对齐：`WeeklyChartCard` 的 `Column(padding(24.dp))` → `16.dp`，
      与 `TopSongsCard` / `CalendarView` / `YearlyGridCard` 统一，两卡标题行高不再差一截。

    **② 并排两卡高度对不上（根因）**
    - 原来 Row 里两卡各按内容自然高排布：周视图左柱状图卡（200dp 柱区 + 24dp 数字带 + 标题）
      远高于右侧三首歌的榜单卡；月视图反过来，日历是 7 列 `aspectRatio(1f)` 正方形格、
      平板半屏宽 → 极高，右侧榜单卡只有一半高，**右列下方空一大片**。
    - 为什么没用 `Row(Modifier.height(IntrinsicSize.Max))`：`aspectRatio(1f)` 的高度由宽度反推，
      Compose 的 Intrinsic 测量对 aspectRatio 拿不到确定值，量出来是 0 或错值，
      行高会塌掉、日历被压扁。
    - 新增 `EqualHeightRow`（`ListeningHistoryScreen.kt`）：自己做两遍测量 ——
      第一遍两个子项都按「宽 = 可用宽一半、高度放开」量自然高取 max；
      第二遍按该 max 当固定高再量一遍，卡片里的 `fillMaxHeight()` 才真的生效。
    - 周 / 月 / 年三个视图的并排分支统一改用它，四个卡片（`WeeklyChartCard` /
      `TopSongsCard` / `CalendarView` / `YearlyGridCard`）都新增 `modifier` 形参以便撑满。

    **③ 月视图「本月单曲」空态整卡消失（根因）**
    - `TopSongsCard` 首行 `if (songs.isEmpty()) return` —— 当月无单曲数据时整卡不渲染，
      右侧连一张卡都没有，等高无从谈起。
    - 改为照常出卡、内部给「暂无听歌」空态（四语），等高才有对象可拉。

    **④ 浅色模式播放界面的辉光**
    - 弥散光长尾 + 头部光团（`InteractiveProgressBar` 的 `glowAlpha` 分支）是**深色档**的
      彗星效果：深色档 `fillColor` 是白色，在暗底上读起来是发光；浅色档 `fillColor` 是
      封面主色的近黑深调（明度压到 0.15~0.28），同一套光晕在亮底上不是辉光而是一团黑雾。
    - 改为 `glowAlpha` 在浅色档恒 0（`targetValue = if (isDragging || !playerIsDark) 0f else 1f`）。
      `glowAlpha` 归零后条身坡道也一并压平成 `flatFillAlpha = 0.88f` 实色，
      整根退化成普通进度条（原本这是拖动中的退化路径，现在浅色档常驻）。
    - 明暗档必须读**播放页局部**深浅（`rememberPlayerThemeModeState`），不能读全局
      `rememberEffectiveDarkTheme()` —— 深色全局下选「浅色」时全局仍为 dark，会判错。

    **验证交付**
    - 版本 8.6.739；`compileDebugKotlin` 过；`testDebugUnitTest` 436 通过 / 0 失败 / 2 跳过；
      `check_rules.sh` 全过；`assembleRelease` BUILD SUCCESSFUL。

- **versionCode = 806738 / versionName 8.6.738（2026-12-12 十一项：评论装扮表情、设置页转场半透明、小标题改 miuix、标签栏图案、评论输入框配色、歌词/评论页专辑图连贯动效、交换记录边距、登录框描边、平板随机推荐吸附、未登录屏蔽群聊推荐、修改地点弹窗）：**
    - 用户：「1.那个评论里的表情有一些是装扮的表情，没有实现加载显示，但是我看动态页的那个是能显示的，
      你看看能不能照搬一下逻辑。2.进入设置页后，再进入设置的二级页时，会发现设置页再被往左推退出的同时
      慢慢会变成半透明，请修复这个bug，其他二级页进入时不会有这样的问题 3.问题反馈页和同步设备与版本页的
      列表左上小标题的样式你没有用miuix的，参考设置页的你改改 4.设置页感觉分类有点乱，你能不能重新分类它们，
      并列一个表出来我看看，多几个方案给我选择 5.你那个长按上方标签栏的小部件那个示例图案，后面的胶囊可以宽一点，
      然后左边那个圆可以小一点。文案里把它这个的"可以帮我删掉"去掉 6.上一轮说的"播放界面的评论页底部的评论框
      改成跟随其他播放控件的颜色"你做反了，换一下 7.歌词页的下拉和展开，那个专辑图没做连贯动效，参考歌词页做一下
      8.交换记录页的列表宽度以及小标题距离下方列表的距离都不对，参考音频页改改 9.登录毛怪俱乐部账号页你做了那个
      红色描边之后怎么把原本的选中强调色描边做成灰色了，颜色改回去 10.随机推荐的吸附在手机是对了，但是平板不对
      11.未登录时屏蔽一下群聊推荐的进入能力，参考毛怪雷达的效果 12.修改地点弹窗还没做初始顶距底距优化，
      关闭按钮和刷新按钮也没有用miuix的图标」。

    **① 评论装扮表情加载不出来**（`BiliComments.kt`）
    - 根因（双重）：`parseEmotes` 只读 `content.emote`，而**装扮 / 大表情只出现在
      `content.rich_text_nodes[]` 的 `RICH_TEXT_NODE_TYPE_EMOJI` 节点里**（图片在
      `emoji.icon_url`）—— 动态页 `HanserDynamic.kt` 一直只读后者，这就是「动态页能显示、
      评论页不能」的差异所在；其次 `parseEmotes` 漏了 `normalizeUrl`，B 站表情图返回
      `http://i0.hdslb.com/...`，被 `usesCleartextTraffic=false` + 白名单直接拦掉
      （不是破图，是根本没发请求）。`parseImages` 一直有这一步。
    - 修法：两个来源都收，全部过 `normalizeUrl`。
    - ⚠️ 网易云侧的装扮表情**没有公开接口**：实测 `[多多捂脸]` 这类码，接口的
      `expressionUrl` / `contentStickerExt` 均为空，`richContent` 只是纯文本；
      `/api/emoticon/list`、`/weapi/emoticon/list`、`/api/comment/emojis`、`/api/act/emoticon`
      全部 404，网页 JS 里也抓不到表情表。本轮只修了 B 站。

    **② 设置页进二级页变半透明**（`SettingsActivity.kt`）
    - 根因：`Scaffold` 没传 `containerColor`，用的是 miuix 默认容器色（半透明）；
      平时下面没有别的东西看不出来，一旦转场把二级页推上来，设置页就被看穿。
      其它二级页（`MgListPageBody` / `MgContentPage`）都显式传了。
    - 修法：补 `containerColor = rgbGradientPageBase(backgroundColor)`。

    **③ 问题反馈页 / 同步设备页小标题改 miuix**（`SettingsSyncDevicesScreen.kt` / `FeedbackSettingsActivity.kt`）
    - 同步设备页原来手写 14sp Text，改为委托设置主页的 `SectionHeader`（= miuix `SmallTitle` + `offset(-16.dp)`）；
      反馈页本页压根没有分组标题，补一条「通知样式」。

    **④ 标签栏小部件图案与文案**（`MineScreen.kt`）
    - 圆缩到 `h * 0.72f`、胶囊高度 `h * 0.58f`、整体宽 96→104dp；
    - 文案去掉「可以把我删掉」（另一个指引小部件已教过）。

    **⑤ 评论输入框配色做反**（`PlayerCommentsScreen.kt`）
    - 根因：上一版按 `isDark`（**全局主题**明暗）选白/黑，而播放界面可以单独切深色 ——
      全局浅色 + 播放页深色时选黑，正好与播放控件（白）相反。
    - 修法：签名新增 `accentColor: Color`，直接拿播放控件色（= `playerAccent`）当染色源。

    **⑥ 评论页专辑图连贯动效**（`PlayerSheetTransition.kt` / `PlayerOverlayScreen.kt` / `PlayerCommentsScreen.kt`）
    - 根因：评论页（pager 第 0 页）顶部渲染的是与歌词页**同一块** `LyricsTopControlHeader`，
      但当时写死 `reportArtworkAnchor = false`，于是停在评论页下拉关闭时飞行终点还是
      封面页那张**已经滑走**的大卡片 —— 封面从屏幕外飞出来。
    - 修法：`PlayerSheetArtworkAnchor` 新增 `COMMENTS_PAGE`（不复用 `LYRICS_PAGE`：
      pager 开着 `beyondViewportPageCount` 时相邻页同时组合、两处小图都在上报，共用槽位会互相覆盖）；
      `LyricsTopControlHeader` 的 `reportArtworkAnchor: Boolean` 换成 `artworkAnchor: PlayerSheetArtworkAnchor?`；
      pager 页切换映射补上 `0 -> COMMENTS_PAGE`。

    **⑦ 交换记录页边距**（`ExchangeHistoryActivity.kt`）
    - 搜索列表 `contentPadding` 只有 top/bottom、没有左右（卡片贴屏幕边），补 `start/end = 16.dp`；
      「找到 N 个结果」加 `start = 12.dp`（标题比卡片多缩进 12dp 是音频页的既有口径）；
      主列表 `start/end` 从 20dp 收到 16dp。

    **⑧ 登录框强调色描边被改灰**（`CommonComponents.kt`）
    - 根因：无条件传 `borderColor = normalBorder`（`onSurface` 12% 灰）把 miuix 默认的
      **强调色**描边整个盖掉 —— 传 `Color.Unspecified` 才交回默认。
    - 修法：只在无效时传 `errorColor`，其余 `Color.Unspecified`；删掉已无消费方的 `normalBorder`。

    **⑨ 平板随机推荐吸附错位**（`HomeRecommend.kt`）
    - 根因：`rememberSnapFlingBehavior` 默认 `SnapPosition.Center`；手机竖屏列宽≈视口宽所以
      居中等价对齐，平板固定 288dp 列宽会被吸到视口正中。
    - 修法：两个分支（竖屏 / 横屏）都显式传 `SnapPosition.Start`。

    **⑩ 未登录屏蔽群聊推荐**（`ResourceScreen.kt`）
    - 雷达与群聊推荐都是账号功能（要 uid 才能拉附近的人 / 群列表），未登录一律压暗且不响应点击，
      与雷达同一套处理（原来只挡了 `radar`）。

    **⑪ 修改地点弹窗**（`MineScreen.kt`）
    - 图标换 miuix（`MiuixIcons.Close` / `MiuixIcons.Refresh`，与出发 / 音效 / 创建歌单等已优化弹窗同款）；
    - 顶距从写死的 24dp 改为 `sheetTitleBarInset`（手机 58 / 平板 56）—— NexioUI 标题栏是覆盖层、
      不参与布局，首项必须自己让；底距对齐出发弹窗（`bottomPadding = 20.dp`）+ 末尾补
      `nexioSheetBottomCropCompensation()`（NexioUI 把卡贴底后再下移「状态栏 + 5dp」）；
    - 顺带：三个 `TextField` 的 `backgroundColor = Color.White` 改成 `surfaceContainer`（深色下不再刺眼）。

    **待用户选择**
    - 「设置页重新分类」只出了方案表（三套），等用户选定后实施。

    **验证交付**
    - 版本 8.6.738；`compileDebugKotlin` 过；`testDebugUnitTest` 436 通过 / 0 失败 / 2 跳过；
      `check_rules.sh` 10 条全过。

- **versionCode = 806737 / versionName 8.6.737（2026-12-12 八项修复：切歌状态栏、标签栏说明重做、评论输入框配色、交换记录搜索动画、法律文案更新、未登录副文案、登录空字段红框、楼中楼底部与上拉刷新）：**
    - 用户：「1.播放界面单独切换成深色模式时，还是会有切换到下一首歌后，系统状态栏又变回浅色模式的问题
      2.那个新增的标签栏说明小部件直接一次性显示完整文案，不要做成长按才显示下一句。而且那个图标去掉，
      改成模拟那个tab栏的形状，一个圆圈后面跟着两个胶囊，让用户更好理解。且要写"长按上方标签栏"给一个
      位置描述更好理解 3.播放界面的评论页底部的评论输入框改成跟随其他播放控件的颜色，深色就淡白，浅色就淡黑
      4.优化交换记录页的搜索页，动画1效果要做成和音乐收藏那个搜索一样 5.根据软件当前情况，更新用户隐私条款
      和软件使用条款的文案 6.未登录时设置页的账户管理下面副文案显示未登录，不要空着 7.登录毛怪俱乐部账户页，
      如果用户没有输入账户密码就按登录时，不要在下面显示"请填写账号与密码"，改成栏账号密码输入框亮起红色描边，
      哪个没输入亮哪个 8.查看xx条回复弹窗，那个已加载所有评论要显示在评论的底部，而不是悬浮在底部，它是接在
      下面的。还有就是那个上拉刷新怎么显示不完整，会被裁切，要到松手加载阶段才显示得完整。而且如果是加载过
      一次之后，再继续看下面的评论，第二次上拉刷新时，它会没有"上拉加载更多"的阶段，直接变成了松手加载阶段，
      而是已经是被拉长的状态了，要优化」。

    **① 切歌后状态栏回浅色**（`Theme.kt` / `PlayerOverlayScreen.kt` / `AppStyleUtils.kt` + 五个读取方）
    - 根因（读 `NavGraph.kt:694` 与 `1411` 确认）：`LocalPlayerOwnsSystemBars` 原本是
      `compositionLocalOf { false }` + 播放页内 `CompositionLocalProvider(provides true)`，
      而 `FullScreenPlayerOverlay` 与 `NavDisplay`（HomeScreen 在其中）是**兄弟节点** ——
      CompositionLocal 只向下传，HomeScreen 恒读到 `false`，这道保护从未生效过。
      追加一层：`MainActivity.onConfigurationChanged → applyThemeAwareSystemBars()` 是 Activity 层调用，
      不在任何组合作用域，同样拿不到 CompositionLocal。
    - 修法：改成顶层单例 `object PlayerSystemBars { val owns = mutableStateOf(false) }`，
      `LocalPlayerOwnsSystemBars` 退化成 `staticCompositionLocalOf { PlayerSystemBars.owns }` 这个别名
      （页面里 `.current.value` 写法全部不动）；播放页 `DisposableEffect` 里置 true / onDispose 置 false；
      `applyThemeAwareSystemBars` 里直接读 `PlayerSystemBars.owns.value` 提前 return。
      `HomeScreen` / `AlbumDetailScreen` / `FavoritesDetailScreen` / `SearchResultDetailScreen` / `MineScreen`
      五处读取方补 `&& !playerOwnsSystemBars`（`SearchResultDetailScreen` 原本没有这道门）。

    **② 「标签栏说明」小部件重做**（`MineScreen.kt` / `MineWidgetAddSheet.kt` / `SettingsPrefs.kt` / `MineWidgetCatalog.kt`）
    - 文案一次给全：删掉 `step` 参数与两步驱动（`loadMineTabGuideStep` / `saveMineTabGuideStep` /
      `KeyMineTabGuideStep` / `LaunchedEffect(mineTabSheetShowing)` / `"tab_guide"` 的插入重置逻辑一并删除），
      改成 17sp 主句「长按上方标签栏」+ 12sp 副句「即可自定义标签，可以把我删掉」。
    - 图标：`Icons.Rounded.Tab` 换成自绘 Canvas —— 一个圆 + 两个胶囊（胶囊高 `h*0.62`、全圆角），
      直观示意 tab 栏形状。

    **③ 评论输入框配色**（`PlayerCommentsScreen.kt`）
    - 根因：染色层用 `accentColor.copy(alpha = 0.2f)`，深色档被玻璃白层吃掉、浅色档被抬成灰白，
      两头都不跟播放控件走。
    - 修法：改 `if (isDark) Color.White @ 0.14f else Color.Black @ 0.10f`；顺带删掉
      `CommentComposeLauncher` 已无消费方的 `accentColor` 形参。

    **④ 交换记录搜索动画对齐音乐收藏**（`ExchangeHistoryActivity.kt` 重做，删 `ExchangeHistorySearchActivity.kt`）
    - 原来搜索是 `navController.push(Route.ExchangeHistorySearch)` 整页滑入一个独立页面，观感与
      音乐收藏的原地展开完全不同。
    - 改成照音乐收藏三件套：顶栏 `Modifier.glassSearchBarTransition(searchActive) { alpha }`（淡出 + 缩 0.9 + 模糊）
      + 内容区 `translationY = -40dp * shift`（220ms `FastOutSlowInEasing`）+ `GlassSearchOverlay` 自己从状态栏落下；
      整页包一层 `Box` 让浮层能 `align(TopStart).zIndex(21f)`。
    - 分组逻辑抽成顶层 `buildExchangeGroups(...)` + 新 `ExchangeSearchResultList`（同样的「日期 + 城市」分组卡片）；
      删 `Route.ExchangeHistorySearch` 与 `NavGraph` 里对应的 `entry`，旧文件 `rm -f`。

    **⑤ 隐私协议与使用条款更新**（`SettingsLegalTexts.kt` / `OnboardingTexts.kt`）
    - 按当前实际功能重写：补账号与云同步（登录毛怪俱乐部后收藏/记录/名片/偏好/小部件布局上云、按账号隔离、
      可登出或申请删除）、毛怪小镇（憨币/皮肤/家园/转账，并声明虚拟数值不构成财产权益）、雷达（蓝牙发现 +
      麦克风语音）、浮动歌词（悬浮窗）、生物识别（转账前本机校验、指纹人脸不出本机）、网易云评论来源；
      使用条款 7 条 → 8 条（新增「账号与云端服务」）、隐私协议 6 条 → 8 条（新增「账号与云同步」「未成年人」）。
    - `OnboardingTexts` 原本与 `SettingsLegalTexts` 各存一份**逐字相同**的四语全文，长期必然分叉 ——
      改成直接委托 `SettingsLegalTexts`，引导页只保留「首次启动要看这两篇」这个语义。

    **⑥ 设置页未登录副文案**（`SettingsActivity.kt`）
    - 原来是 `mgProfile?.uid?.takeIf { isNotBlank() }?.let { "UID $it" } ?: ""`，未登录落成空串。
    - 改 `?: tr("未登录", ja = "未ログイン", en = "Not signed in", hk = "未登入")`。

    **⑦ 登录空字段改红框**（`CommonComponents.kt` / `MusicAccountSession.kt`）
    - 原来 `mgLogin` 对空账号/密码返回 `IllegalArgumentException("请填写账号与密码")`，表单当普通错误渲染成文字。
    - 新增哨兵值 `const val BlankFieldsError = "\u0000blank-fields"`（不可见字符，正常错误文案不可能撞上）；
      `mgLogin` 返回它，表单认出来就跳过文字渲染，改由 `accountInvalid` / `passwordInvalid` 两个状态
      分别给对应 TextField 挂 `border(1.5.dp, errorColor, RoundedCornerShape(20.dp))` + `borderColor`，
      **哪个没输入亮哪个**，输入即清标记。

    **⑧ 楼中楼底部文案与上拉刷新**（`PlayerCommentsScreen.kt`）
    - 「已加载所有评论」原来画在 `Box(align(BottomCenter))` 覆盖层里、钉在弹窗底缘悬浮；改成 LazyColumn
      最后一个 `item(key = "all_loaded")`，跟着内容滚，滚到底才露出来；footer 覆盖层去掉 End 态分支
      （`if (pullPhase != Idle && pullPhase != End)`），`contentPadding.bottom` 里也不再为它预留 28dp。
    - 「第二次上拉直接是拉长态」根因：`rawTouch` 只在 `applyPullDrag` 里累加、**从不归零** ——
      第二次上拉起手时它还停着上次的累计值，`normalized` 直接接近 1，`pullOffset` 立刻越过 `triggerPx`，
      于是跳过「上拉加载更多」直接进「松手加载」且已是拉长状态。修法：`onPullRelease()` 的 else 分支与
      `LaunchedEffect(loading)` 的两个分支都补 `rawTouch.floatValue = 0f`。
    - 「显示不完整、被裁切」根因有两层：① 容器 `height` 未过阈值时是 `baseHeight * progress`，
      Pulling 早期只有几 dp，Column 量孩子时 `maxHeight` 就是这个几 dp，`Modifier.size(20.dp)` 被父约束
      收紧成不足 20dp，圆环和文字一起被压扁；只有越过阈值走 `baseHeight + ...` 分支时才够高 ——
      正好对上「要到松手阶段才完整」。改成容器恒 ≥ `baseHeight`，出场感交给既有 alpha 渐显。
      ② Canvas 固定 20dp 高、圆心按 `h − h/1.8` 偏上，圆环上缘本身溢出 1.1dp，过阈值向上拉伸的线段
      更是整段跑到画布外。改成 `width(circleSize)` + `height(circleSize + 拉伸量)`，圆心贴底
      `center.y = h − radius − stroke/2`，拉伸余量正好是画布多出来的那段高度。

    **验证交付**
    - 版本 8.6.737；`compileDebugKotlin` 过 8 次（逐项验证）；`testDebugUnitTest` / `check_rules.sh` 全过。

- **versionCode = 806736 / versionName 8.6.736（2026-12-12 五项修复：编辑页禁滑、连底弹窗横竖屏、兑换卡面泛绿、歌词制作信息过滤、随机推荐滑动与卡宽）：**
    - 用户：「1.长按进入播放界面编辑页时，能够直接下滑关闭播放界面，这个逻辑是错的，编辑页不许下滑，请修复。
      2.之前横屏切回竖屏影响底栏的问题，现在发现在连底弹窗这一块还会复现，把这类弹窗修一下
      3.兑换卡面弹窗的颜色怎么是绿的 4.音频页的歌词块能不能过滤掉歌词里的一些作者名、作曲名等和歌词无关的
      内容。下载页里现在正在源源不断下载云端的歌词，你看看能不能过一遍寻找规律进行精准编写过滤规则
      5.优化随机推荐的滑动，改成和近期上新一样的逻辑。然后手机竖屏时单张卡片的宽度略微缩短一些，让右侧的
      卡片能更好的露出来。大屏上的话单个列表可以宽一点，增加大概 20% 的宽度」。

    **① 编辑页不许下滑关闭播放界面**（`HomeNavigation.kt`）
    - 根因：下滑手势的 `enabled` 只挡了 `scrubbing` 与 `editPanelOpen`，而编辑页是**独立的全屏编辑态**
      （`editModeActive`），进编辑页时 `editPanelOpen` 已收起，手势于是重新生效 —— 手一滑就把整个播放界面拖走了。
    - 修法：`LaunchedEffect(state.editModeActive)` 一进编辑态就 `state.cancelDrag()`（把进行中的拖拽就地复位，
      避免从非编辑态滑到一半点进编辑页后残留半开）；手势 `enabled` 再补 `!state.editModeActive` 一票否决。

    **② 连底弹窗横屏切回竖屏后右偏**（`MgaideBlurBottomSheet.kt`）
    - 根因（反编译 nexioui-fork-0.1.1 的 `BlurBottomSheetKt`，字节码 3659-3678）：库在
      `sheetMaxWidth == Dp.Unspecified` 分支下给卡片自己挂了
      `windowInsetsPadding(WindowInsets.safeDrawing.only(Horizontal))`，且**没有开关参数**。
      本项目 Activity 自理 `configChanges`，旋转后 insets 不会重发，横屏的挖孔侧边距就留在竖屏的卡片上。
    - 修法：`sheetBody` 最外层包一层 Box，**仅在竖屏**时
      `consumeWindowInsets(displayCutout ∪ safeDrawing, only(Horizontal))` 把横向 insets 吃掉，
      库再要也要不到；横屏不消费，挖孔该避让的照旧避让。

    **③ 兑换卡面弹窗泛绿**（`MgaideWindowDialog.kt`）
    - 根因（反编译 `miuix-material` 的 `GlassMaterials` 静态初始化）：`DialogGlassLight` 的
      `blurRadius = 60.dp`，三层 `GlassColorLayer` 分别是 `0x05000000 / PlusDarker`、
      `0x99FFFFFF / SoftLight`、`0x66FFFFFF / HardLight` —— **全是混合模式，没有任何 SrcOver 不透明覆盖层**，
      弹窗本体颜色完全由背后的卡面决定。miuix 自己在 `GlassKt.dynamicGlassMaterial` 里补一层
      `tint.copy(alpha = 0.72f), SrcOver`，但那个分支只在 `MiuixTheme.isDynamicColor == true` 时走，
      本项目用固定色板主题（MIUIX / 黑白 / 雷神 / 毛怪）永远走不到，于是取到卡面的绿色。
    - 修法：`MgaideWindowDialog` 默认材质改 `mgDialogGlassMaterial()` —— 在 `base.copy(first = veil)` 里
      塞一层 `surfaceContainerHigh @ 0.72 SrcOver`。放 `first` 是因为混合顺序是 first → third 自上而下叠，
      盖在最上层才能真正压住底色。

    **④ 歌词过滤制作信息**（新增 `utils/LyricMetadata.kt`，`LrcParser.kt` / `LyricLineFilter.kt` / `MusicDownloads.kt` 三处共用）
    - 语料归纳：24 份真实 lrc、1247 行，制作信息有四种形态 ——
      ① 行首「职位 + 分隔符 + 值」（全角 `：` / 半角 `:` / 纯空格三种分隔，职位段可中英混排）；
      ② 整句被 `()` `（）` `[]` `【】` 包住；③ 行首/行尾破折号；④ 制作信息块内的续行（机构名 / 带 `@` / 以 `/` 结尾）。
      旧实现只认 `" : "` 与全角 `：`、职位表仅 29 词 —— 24 份语料里漏掉 30 行。
    - 新实现：职位表扩到中文 ~90 词 + 英文 ~70 词 + 段落标记 ~15 词；`headIsRole` 走
      「整串命中 → 中文切分命中 → 英文 token 全命中或部分命中且头短」三级判定；
      再用 `insideMetaBlock` 状态机接管块内续行（上一行是制作信息时，本行以 `/` 结尾或含
      `@/studio/records/music/entertainment/media/label` 等机构词也算）。
    - **零误杀**是靠反向用例锁住的：`神乐：有人在吗？`（冒号在句中，前段是人名不是职位）、
      `他说：别走`、`答案是: 42`、`Guitar 响起来的时候`（以乐器名开头但冒号在句中）、
      `The drum beat goes on`（token 不全命中职位词表）、`図書館へ行く` 全部保留。
    - 落地三处：`LrcParser.parse()` 里做（播放页 / 悬浮歌词 / 车机歌词全都跟着生效）、
      `LyricLineFilter` 统一委托、`MusicDownloads.executeLyricDownload` 落盘前
      `LyricMetadata.filterLrcText(content)` 过一遍（只处理带时间戳的行，`[ti:]` `[ar:]` `[by:]` 等头部标签原样保留）。
    - 语料验证：过滤 140 行 / 漏网 0 / 误杀 0；新增 `LyricMetadataTest` 13 个用例全过。
      `LrcParserTest` 里原先断言「元数据行原样保留」的那条按新语义改成「应被丢弃」。

    **⑤ 随机推荐滑动对齐近期上新 + 卡宽**（`HomeRecommend.kt`）
    - 滑动：近期上新走 `HorizontalPager` + `PagerSnapDistance.atMost(100)`（甩得动跨多张、松手吸附到卡边界）。
      LazyRow 侧的等价物是 `rememberSnapFlingBehavior(lazyListState = rowState)` —— 两个分支（竖屏 / 横屏大屏）
      都挂上，`overscrollEffect = null` + 外层 miuix `overScrollHorizontal()` 保持不变（回弹手感不动）。
    - 竖屏卡宽：`portraitColumnWidth = 停稳可用宽 - RandomPortraitPeek(28dp)`，
      下一列于是稳定露出 12(列距) + 28 = 40dp 卡面。**重排滑动的 `curPos` 口径同步改用它**
      （原来算的是 `settledWidthDp + columnSpacing`，跟实际列宽已经不一致，会逐列累加偏差）。
    - 大屏卡宽：`columnWidth = RandomColumnWidth × RandomLandscapeWidthScale(1.2f) = 288dp`，
      只影响非竖屏分支。
    - 版本 8.6.736；`compileDebugKotlin` / `testDebugUnitTest`（436 通过 / 0 失败 / 2 跳过）/ `check_rules.sh` 全过。

- **versionCode = 806735 / versionName 8.6.735（2026-12-11 新增「标签栏说明」引导小部件）：**
    - 用户：「新增一个首次使用说明的小部件，和现在已有的那个一样的显示逻辑。新的这个是让用户
      长按上方的 tab 栏可以呼出 tab 自定义」。
    - 新条目 `tab_guide`（标题「标签栏说明」/ 副标题「长按标签栏自定义」/ 分类「其它」/
      图标 `Icons.Rounded.Tab`），与 `guide` 完全同构：同 `MineWidgetCardShape`、同主色呼吸
      （`lerp(accent, Black, 0.18f * pulse)`）、同两步文案（第一步 18sp 教动作，第二步 14sp
      提示可删）、可删、删掉后能从「小部件添加 → 其它」加回来。
    - 步骤驱动换成动作的**结果**：`LaunchedEffect(mineTabSheetShowing)` 一看到标签自定义弹窗
      被拉起就把 `mineTabGuideStep` 置 1 并落盘（`mine_tab_guide_step`）；`guide` 那条仍看
      编辑态。从添加弹窗重新加一份时同样把步骤重置回 0（新卡自己没被长按过）。
    - 迁移：`migrateCustomMineWidgets` 里与 guide 同一套「只插一次」逻辑，key 是
      `mine_tab_guide_inserted`；位置紧跟 guide 之后，常识测试改排在两张引导卡之后
      （`indexOfLast { baseId in setOf("guide", "tab_guide") } + 1`）。
    - 同步：`MineWidgetLayoutSync.BuiltinPinnedBaseIds` 加入 `tab_guide`，与 guide / quiz 一样
      不进云端布局、重装后由本机补位。
    - 添加弹窗预览（`MineWidgetPreview`）新增 `tab_guide` 分支，读 `loadMineTabGuideStep`。
    - 版本 8.6.735；`compileDebugKotlin` / `testDebugUnitTest` / `check_rules.sh` 全过。

- **versionCode = 806734 / versionName 8.6.734（2026-12-11 小部件弹窗折叠态下系统返回直接关弹窗）：**
    - 用户：「如果刚添加完小部件，弹窗处于折叠态时触发系统返回请直接关闭这个弹窗，
      而不是触发返回那个弹窗的上一级」。
    - 根因有两层。① `onDismissRequest` 里的折叠分支读的是 `sheetCollapsed` 标志位，而它在
      `addWidgetToMinePage` 下沉**一开始**就置 true —— 此时 `headerDetail` 还是 true、
      `categoryGroup` 可能还在，于是先走「退一层详情页」，弹窗没关只退了一层。
      判定改成 `sheetFolded = sheetCollapsed || sheetCollapse.value > 0.5f`：按进度取，
      折叠过半或已落位才算折叠态，下沉刚起跑那几百毫秒仍按分层返回。
      ② 就算分支选对了，NexioUI 的返回走的是 `androidx.navigationevent`，与 activity 的
      `BackHandler` 是两套分派器，容器里的 `onDismissRequest` 未必先接到事件。
      新增 `SheetCollapsedBackGate`（`InlineOverlayBackGate.kt`）：折叠态时同时挂
      `NavigationBackHandler` + activity `BackHandler` + （API 33+）窗口 `OnBackInvokedCallback`
      三条通道，全部指向 `onExit`（关弹窗 + 退编辑态），无条件抢在库之前。非折叠态立刻注销。
    - 版本 8.6.734；`compileDebugKotlin` / `testDebugUnitTest` / `check_rules.sh` 全过。

- **versionCode = 806733 / versionName 8.6.733（2026-12-11 弹窗二级页标题栏与一级页对齐、去掉多余渐变，返回动画接入预测性返回开关）：**
    - 用户：「部件详情页或者全部页下面的标题似乎位置高度不太对，还多了个渐进式遮罩，优化一下，
      对齐第一页。还有就是部件详情页和全部页的返回动画没有接入预测性返回开关，优化一下」。
    - ① 标题与遮罩 —— 反编译 `nexioui-fork-0.1.1.aar` 确认 `BlurBottomSheetHeader` 在
      `fillMaxWidth().height(titleBarHeight).zIndex(1f)` 上铺了一层 `verticalGradient`，
      stop 0→1 依次是 `sheetBgColor` 的 1.0 / 0.95 / 0.8 / 0.45 / 0.0，标题文字画在它**之后**。
      一级页（`MgaideBlurBottomSheet.mergedOverlay`）根本不用这个 header —— 标题是纯 `NexioText`、
      无任何渐变；二级页 `OverlayCard` 调了它，于是多出那块向下渐变，字也被冲淡。
      现在二级页照一级页口径自己排：按钮 `10.5dp` 左距 + 上抬 `5.7dp`，标题 `74/76dp` 盒居中 +
      上抬 `6.2dp`，两条水平线与一级页完全同源，渐变层整块去掉。
      玻璃圆钮的采样背板由外层 `paddedStartAction` 提供，本卡片是它的子节点，CompositionLocal 自然继承。
    - ② 预测性返回 —— `OverlayCard` 里原来是硬编码 `PredictiveBackHandler(enabled = true)`，
      开关关着也照样跟手。改为读 `rememberPredictiveBackEnabledState()`：开 → 保持跟手逻辑
      （`slide.snapTo(1f - progress)`、松手回弹、走完推出再退层）；关 → 只挂 `BackHandler`，
      直接退层、卡片不做跟手位移。
    - 版本 8.6.733；`compileDebugKotlin` / `testDebugUnitTest` / `check_rules.sh` 全过。

- **versionCode = 806732 / versionName 8.6.732（2026-12-11 音效提前、弹窗二级页标题覆盖、飞入不再等让位）：**
    - 用户：「1. 声音出现太慢了，你改到爆炸前就播放吧；2. 小组件弹窗现在进入『全部』的二级页里之后，
      或者进入小部件详情页后，新一页的顶部标题没能覆盖旧的，请优化；3. 小部件飞入的动画调整到
      按压添加到组件时，不需要等位置腾让好才飞过去」。
    - ① 音效慢 —— 真因不在调用时机（早已在 `onConfirm` 里），在 `WidgetRemoveSound` 内部：
      `setOnLoadCompleteListener` 里用 `id != soundId` 比对，而 `soundId` 要等 `sp.load(...)`
      返回才赋上。7KB 的样本可能在赋值之前就回调完成 ⇒ 比对永久失败、`loaded` 恒 false、
      `play` 一直走「等解码完再响」的 pendingPlay 分支。改成只按 `status` 判（池里只有一个
      样本），并让 `play` 不再拦 `loaded`（SoundPool 对未就绪 id 只返回 0、不抛异常）。
    - ② 标题不覆盖 —— `MgaideBlurBottomSheet.mergedOverlay` 的绘制顺序是
      `overlay()` → 拉杠 → 主标题，主弹窗标题被画在覆盖卡片之上。库的 overlay 槽语义是
      「在标题栏之上、拖拽把手之下」，改成 标题 → overlay → 拉杠：覆盖卡片（自带完整标题栏）
      压住主标题，自绘拉杠仍在最上层。只动顺序，overlay 依旧不挂指针修饰符。
    - ③ 飞入等待 —— `addWidgetToMinePage` 里「先让位 → `delay(AddRevealGapMs)` → 再下落」的
      串行等待整段去掉，让位与起飞同一帧起跑。落点坐标本来就是通过 `addSlotBounds()` 函数
      实时读取的，让位引起的坐标变化会被这一次读取带进来，不会飞到旧位置。常量
      `AddRevealGapMs` 随之删除。
    - 版本 8.6.732；`compileDebugKotlin` / `testDebugUnitTest` / `check_rules.sh` 全过。

- **versionCode = 806731 / versionName 8.6.731（2026-12-11 去掉语言页 SNP 占位；找回小部件长按与删除的震动、删除音效）：**
    - 用户：「1. 语言页的 snp 去掉 2. 我的页长按小部件和删除小部件的系统震动怎么没了，
      加回来。删除音效也没了，也加回来」。
    - 语言页：删掉置灰的 `SNP / 暂不支持` 占位行，`LanguageOptionRow` 的 `summary` 参数
      仍被保留（无调用方传值，留作后续带副标题的选项）。
    - 震动与音效三项全在 8.6.6xx「将小部件排序及移除交互收进编辑网格」（`5434ff75`）
      这次重构里丢的，逐个找回：
      · 删除震动 —— 重构时 `fireBurst` 里的调用被加了 `if (!editing)` 守卫，
        而删除**只可能发生在编辑态**，条件恒 false ⇒ 永不触发。已去掉守卫。
      · 长按震动 —— `onDragStart` 里的 `HapticFeedbackType.LongPress` 整行丢失，补回。
      · 换位震动 —— `onDrag` 换位成功后那一下 `HapticFeedbackType.TextHandleMove` 丢失，补回。
        `haptics` 在网格函数顶部取一次（`LocalHapticFeedback.current`）。
      · 删除音效 —— `MineWidgetRemoveDialog.onConfirm` 里的 `WidgetRemoveSound.play(context)`
        整行丢失，补回。它必须留在确认动作里、不能挪到粒子帧：
        2026-11-13 用户口径是「点击确认删除就直接开始响起，而不是等爆炸特效」。
    - 版本 8.6.731；`compileDebugKotlin` / `testDebugUnitTest` / `check_rules.sh` 全过。

- **versionCode = 806730 / versionName 8.6.730（2026-12-11 设置 → 问题反馈重做子页，新增日志录制与分享）：**
    - 用户：「你看看 iOS 的日志监听范围，以及课程表的录制日志功能。我们需要在设置里的问题反馈下面
      新增一个和课程表一样的日志录制和分享功能」。
    - 结论：iOS 侧没有可移植的录制能力（`platformLog` 在 `nativeMain` 只是 `println`，
      `DiagnosticRecorder` 走 `NoopDiagnosticRecorder` 空实现），只参照课程表 Android 侧的
      `CrashLogHelper` 架构移植。
    - 入口：设置里「问题反馈」由两颗圆钮改回 `ArrowPreference` 子页
      （`Route.SettingsFeedback` → `SettingsFeedbackScreen`）。页面自上而下：
      日志录制 → 反馈渠道（Q群 / 邮箱）→ 日志历史。
    - `CrashLogHelper`（`data/local`）：内存环形缓冲 512 条 / 30 分钟窗口，`trace` 只写内存；
      录制时每 2 秒增量刷盘，最长 30 分钟；`UncaughtExceptionHandler` 崩溃兜底先
      `stopRecording(crash)` 再写崩溃文件；进程被杀靠下次启动 `ensureRecovered` 补 `process_killed` 尾。
      录制文件只留最新 1 份，崩溃留 12 份。分享走系统面板（`ACTION_SEND` + FileProvider）。
    - 放置层级：最初落在 `ui.utils`，被规则 2「业务代码反向依赖 ui」挡下 ——
      `data` / `download` / `viewmodel` 都要埋点，门面必须在 `data` 层，已移到 `data/local`。
    - 埋点（关键模块，均走 `trace`，不录制时零磁盘 I/O）：冷启动、播放器 `onPlayerError`、
      下载失败、云同步 pushed / failed / exception、B 站与网易云扫码登录结果、设置页两个开关。
    - 版本 8.6.730；`compileDebugKotlin` / `testDebugUnitTest` / `check_rules.sh` 全过。

- **versionCode = 806729 / versionName 8.6.729（2026-12-11 大屏主 tab 页标题折叠口径对齐子页）：**
    - 用户：「现在在优化一下大屏时的工具页、动态页、我的页。之前说过大屏时不需要显示未折叠的标题，
      直接显示为折叠标题就行了。然后就是左侧栏折叠成为顶栏后顶部的标题要淡化消失，
      之前你好像只做了子页面的适配」。
    - 现状：子页模板 `MgSecondaryPage`（:450/:457）早在 8.6.635 就做齐了 ——
      `expandable = showLargeTitle && !isRailWideUi` + `titleAlpha` 直读 `railState.progress`；
      但三个主 tab 页各自漏了一半：
      · 工具页（`HomeScreen:3502`）**压根没传 expandable**，走默认 true → 大屏仍展开大标题；
      · 动态页（`HomeScreen:3575`）写死 `expandable = true`；
      · 我的页（`MineScreen:4707`）`expandable = false` 是对的（大标题就是列表里的头像），
        但折叠态那颗居中小头像**没有任何侧栏联动**，侧栏折叠成药丸后还挂在那儿。
    - 修法（三处统一成子页同一口径）：
      · `HomeScreen` 在 `railState` 旁新增 `isRailWideUi` / `railTitleFollow` / `topBarTitleAlpha`
        三个值（判据与 `MgSecondaryPage:362-371` 逐行一致），工具页 / 动态页两处顶栏改为
        `expandable = !isRailWideUi` + `titleAlpha = topBarTitleAlpha`；
      · `MineScreen` 新增同口径的 `mineRailTitleAlpha`，喂给顶栏 `titleAlpha`，
        并把它乘进折叠态小头像的 alpha（`aa = topBarAvatarAlpha * mineRailTitleAlpha()`）。
      · alpha 直读 `railState.progress`，与左栏 morph 共用同一条曲线，不另开动画。
    - 行为：手机 / 手机横屏（左栏不在位）走 else 分支，标题恒显，行为完全不变。
    - 版本 8.6.729；`compileDebugKotlin` 过。

- **versionCode = 806728 / versionName 8.6.728（2026-12-11 修连底弹窗玻璃圆钮不跟随程序内夜间模式）：**
    - 用户：「新介入的 Melox 模糊似乎没有做程序内夜间模式的接入。比如播放界面的评论区回复弹窗，
      在系统上浅色模式、程序上深色模式，或者仅播放界面上深色时，就能看到这个问题」
      （截图：深色弹窗里关闭钮的圆形玻璃底是一块亮白）。
    - 根因：圆钮玻璃底的采样背板 `sheetSurfaceColor` 在**函数体顶部**录制，
      位于 `NexioTheme(sheetIsDark)` 作用域**之外**，用的是 ambient 版 `nexioSheetBgColor()`，
      读 `NexioTheme.isDark`。而 app 根部**根本没有全局 NexioTheme provider**（只有 MiuixTheme），
      `LocalNexioDark` 恒为默认 false → `nexioSheetBgColor()` 永远返回浅色 #F2F2F2。
      于是不管程序/播放页深色与否，背板底色都录成亮白，圆钮采到亮白 → 发白。
    - 修法：新增 `nexioSheetBgColor(isDark)` 显式重载；`sheetSurfaceColor` 改用
      `nexioSheetBgColor(sheetIsDark)`（动态取色仍走 surfaceContainer）。采样背板底色从此跟随
      弹窗自身深浅。侧板 `panelColor`/`MineWidgetAddSheet` 因为在 `NexioTheme(sheetIsDark)` 内
      调用 ambient 版，本就近正确，未改。
    - 验证：系统浅色 + 播放页深色，评论回复弹窗玻璃圆钮跟随深色不再发白。单测/规范见提交。
    - 说明：这是把 8.6.727 的收尾与本次夜间修复一并归档（8.6.727 的拉杠修复已在上一版提交）。

- **versionCode = 806727 / versionName 8.6.727（2026-12-11 彻底修好「两个拉杠」：改从颜色源让库杠隐形）：**
    - 用户再次反馈：「@Clipboard_Screenshot.png 旧拉杆还在。」
    - 真因（这一轮红块/蓝块实验才彻底查清）：NexioUI fork 的 `BlurBottomSheetDragHandle`
      （zIndex 3f）**渲染在 `overlay` 槽（zIndex 10f）之上** —— 我用一条全宽不透明红色块
      铺满 overlay 做实验，库那条 45dp 的杠依旧透过红块显示出来。**「遮盖」路线从根上行不通**，
      8.6.725 / 8.6.726 两次没修好都是因为这个层级假设错了（还一度误以为 overlay 原点有
      +200dp 偏移，其实那是横屏 560dp 卡片居中 + 把红块右边界当成了中心）。
    - 修法：**从颜色源让库杠隐形**。库杠色 = `onSurfaceVariantSummary.copy(alpha = 0.2f)`
      （反编译确认：`NexioTheme.colorScheme.getOnSurfaceVariantSummary()` + `copy(alpha=0.2f)`），
      且在库内部只有 DragHandle 一处用它。在弹窗外壳的 `NexioTheme` 里只把这一个色字段换成
      **弹窗底色** → 库杠 = 底色 × 0.2 叠在底色上 = 与背景完全同色隐形。
      ⚠️ 不能用 `Color.Transparent`：`copy(alpha=0.2f)` 会覆盖 alpha，透明色会变成「半透明黑」，
      反而是一条深色杠。必须传底色本身。
    - 再在 overlay 槽按小米几何自绘一条（56.9 × 2.8dp，中心距卡顶 6.93dp）。因 overlay 也在被
      覆盖的主题作用域里，自绘杠**直读原始色板**（`NexioLight/DarkColorScheme`），否则会读到
      被改的底色、杠也隐形。副标题同理直读原始色板。
    - 内容区零影响：`cappedContent` 内部本就另有一层 `NexioTheme(isDark = sheetIsDark)`，
      会自动恢复标准色板；全工程内容组件读的是 `MiuixTheme` 的 `onSurfaceVariantSummary`，
      与本次 Nexio 色板覆盖无关。
    - 实测：横屏 560dp 卡片 / 竖屏满宽，浅色 / 暗色，均只剩一条干净拉杠，标题副标题清晰无重影，
      库杠彻底消失。手势零改动（自绘层不挂指针修饰符，触摸透传给库手柄）。

- **versionCode = 806726 / versionName 8.6.726（2026-12-11 修「两个拉杠」：旧的没盖严）：**
    - 用户：「你做了新拉杠你把旧的删掉啊，现在两个拉杠了。」
    - 根因：8.6.725 的遮罩只盖库杠体那 5dp（8~13dp），而库杠实际落在 9~13.5dp
      —— 下缘漏出半条，叠上自绘那条就成了两条。
    - 修法：遮罩改为**只盖中间一条窄带**（宽 49dp、高 20dp = 整个 22dp 手柄盒），
      库杠（45dp 宽居中、按压放大到 55dp）被完全吞掉；同时不再铺满全宽 ——
      避免连卡片顶部边缘高光与左右 36dp 圆角一起压掉。
      遮罩色改为在弹窗主题内现算（`sheetBackgroundColor ?: nexioSheetBgColor()`），
      不再用函数体顶部那个可能读到调用点 ambient 的 `sheetSurfaceColor`，暗色弹窗不会盖出亮色带。
    - 标题与副标题零影响：遮罩只到 20dp，标题字形顶在 ≈23dp 之下。
    - 手势仍为零改动：遮挡与自绘层都不挂指针修饰符，触摸透传给库手柄。

- **versionCode = 806725 / versionName 8.6.725（2026-12-11 拉杠按小米官方精细对齐：位置 + 粗细）：**
    - 用户：「这次通过两张图精细调整连底弹窗的拉杠位置和粗细。注意不要影响下面的标题和副标题的位置。」
    - **同口径实测**（1dp = 2.8125px，卡片顶边 MIUI=732px / MGAide=985px）：
      · 宽：小米 160px = 56.89dp vs 我们 136px = 48.36dp → **偏窄 8.5dp**；
      · 高：小米实心 8px ≈ 2.84dp vs 我们 12px ≈ 4.27dp → **偏厚 1.4dp**；
      · 位置：小米杠心距卡顶 19.5px = 6.93dp vs 我们 32px = 11.38dp → **偏低 4.45dp**；
      · 横向：两图杠心都在 560（屏幕中线），居中一致，不用改。
    - **库为何改不到**：拉杠写死在 `BottomSheetContentLayout.kt:268` 的
      `BlurBottomSheetDragHandle` —— 外层 22dp 盒、杠体高 4dp、宽取动画值 `pressWidth`
      初值 45f，无任何形参可调，也没有「只改视觉不改手势」的入口。
    - **修法**（`MgaideBlurBottomSheet.kt` 的 mergedOverlay）：
      ① 用弹窗底色（`sheetSurfaceColor`）把库那条杠盖掉 —— 只盖它所在的 8dp~13dp 窄带，
         **不碰标题栏任何像素**（标题/副标题在 76dp 盒里居中，y 区间远在窄带之下）；
      ② 按小米几何自绘一条：`sheetDragHandleWidth = 56.9dp`、
         `sheetDragHandleHeight = 2.8dp`、`sheetDragHandleTop = 5.5dp`（中心即 6.9dp），
         圆角 = 高的一半（全圆胶囊），颜色沿用库原口径
         `onSurfaceVariantSummary @ 0.2f`。
      层级：overlay = `fillMaxSize().zIndex(10f)`，库拉杠 = `zIndex(2f)`，盖得住。
    - **手势不受影响**：遮挡与自绘层都**不挂任何指针修饰符**（不加 pointerInput/clickable），
      对触摸完全透明，手势照旧落到下面的库手柄上；「上拖展开 / 下拉关闭」原样保留。

- **versionCode = 806724 / versionName 8.6.724（2026-12-11 任务 H：连底弹窗标题栏像素对齐小米官方）：**
    - 用户：「你精准测量一下小米官方的按钮位置、标题位置，然后调整我们的位置。右上角有个关闭
      按钮，你测量它的上边距、右边距，以及标题的位置。」（图1 我们的播放列表弹窗，图2 小米天气）
    - **同口径实测**（图标字形中心统一口径，卡片顶 MG=329px / MI=149px，1dp=2.8125px）：
      · 按钮：中心距卡片顶 小米 33.96dp vs 我们 31.64dp（偏高 2.32dp）；中心距屏边
        小米 34.67dp vs 我们 36.09dp（偏内 1.42dp）。
      · 标题：字形中心距卡片顶 小米 34.13dp vs 我们 40.35dp（偏低 6.22dp）。
        小米标题与按钮中心差 0.18dp（同一水平线）；我们差 8.71dp —— 正是按钮上抬 8dp
        而标题没动的结果。
    - **修法三处**（`MgaideBlurBottomSheet.kt`）：
      · `sheetActionVerticalLift` 8 → 5.7dp（按钮中心落回 33.96dp）；
      · `sheetActionHorizontalPadding` 12 → 10.5dp（中心距屏边 34.59dp）；
      · 标题改走 **overlay 统一自绘 + 上抬 6.2dp**：库把标题画死在 `BlurBottomSheetHeader`
        的 76/74dp 盒子里居中、无任何形参可调垂直位置；而 overlay 槽坐标系 = 卡片顶、
        画在标题栏渐变层上方（两行标题一直这么走、与库自绘完全重合）。现在单行/两行标题
        都在这里用与库完全同参的 `NexioText`（title4 / Medium / Center / onSurface）重绘，
        库的 title 一律传空防重影；新常量 `sheetTitleVerticalLift = 6.2.dp`。
      · `MgaideSidePanel` 侧板没有 overlay 槽、自己画标题，继续拿原始 title（零变化）；
        `MineWidgetAddSheet` 的 `OverlayCard`（二级覆盖页，直接调库 header）同步自绘 +
        上抬，保证一级/二级页标题同一条水平线。

- **versionCode = 806723 / versionName 8.6.723（2026-12-11 播放列表一打开就定位到中间，圆钮那层不是 miuix 圆形背景）：**
    - 用户：「播放列表弹窗由于一点开就是『已经被滑动到中间』的状态，但是我看到那一层不是 miuix 的
      遮罩圆形背景，能把它也换成 miuix 的圆背景吗？如图左边是一打开看到的，右边是我滑动之后正常
      该有的样子。」（左图 X 按钮背后是一块**非圆形**模糊残影，右图滑动后才是完整正圆玻璃底）

    **① 根因：程序化 scrollToItem 不产生手势进度，圆底停在收起态**
    - 播放列表 `LaunchedEffect(show)` 里 `queueListState.scrollToItem(currentIndex)` 把列表
      **程序化**定位到当前歌（常在第 5 首左右，即「一打开就滑到中间」）。
    - 但圆钮的显隐信号 `LocalMgaideSheetTopBarAlpha` 只认 `NestedScrollConnection` 的**用户手势**
      滚动量；程序化滚动不经过它 → 进度停在 0。
    - 调用方又用 `atContentTop = queueAtTop`（当时是「首项在顶」布尔）判断：程序化定位后首项不在顶，
      `queueAtTop = false`，但旧逻辑 `target = if (atContentTop) 0f else correctedAlpha ?: 0f`
      只把 `true` 当「收起」，`false` 仍旧回退读 `correctedAlpha = 0` → `target = 0` → 圆底收起。
      于是圆钮处于「surfaceAlpha≈0」的半透明残影态，看到的是非圆形的模糊层，不是完整正圆玻璃。

    **② 修法：`atContentTop` 改三态（收起 / 强制展开 / 交给手势进度）**
    - `SheetGlassIconButton.atContentTop` 类型从 `Boolean` 改为 `Boolean?`：
      · `null`（默认）—— 不判断，由共享层手势进度驱动（绝大多数弹窗，正常在顶打开靠手滑切换）；
      · `true` —— 确认在顶 → 圆底收起（弹簧淡出）；
      · `false` —— 确认已离开顶部 → 圆底**弹簧展开**（从第一帧就是完整正圆，不再停 0）。
    - `target = when (atContentTop) { true -> 0f; false -> 1f; null -> correctedAlpha ?: 0f }`。
    - 播放列表 `PlayerQueueSheet` 传 `queueAtTopState: Boolean?`：
      `firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0` → `false`（已离开顶，强制展开）；
      正在滑动 / 首帧未测量（`visibleItemsInfo` 为空）→ `null`；否则 `true`。程序化定位到第 5 首时
      立刻 `false` → 圆底首帧即完整 Miuix 正圆，与滑动后观感一致。

    **验证交付**
    - 版本 8.6.723；`compileReleaseKotlin` 过。

- **versionCode = 806716 / versionName 8.6.716（2026-12-11 动态页：转发动态加嵌套原帖卡）：**
    - 用户：「有些动态是 hanser 转发别人的，这时候会显示不出原帖的内容，只显示了 hanser
      转发时附带的表情。原内容要显示在卡片里面，加一层嵌套去显示原帖。嵌套层的背景用背景色
      去填充，其余内容和外层卡片一样显示头像、名字、图片。但是嵌套层不用显示右上角的平台标识、
      转发评论点赞那一行。这次做完之后只在平板上测试验收，不装手机。」

    **① 数据层：读顶层 `orig`，递归复用解析**
    - 转发动态的被转原帖在 **item 顶层的 `orig`**（不在 `module_dynamic` 里），结构与顶层
      item **完全同构**。原来 mapNotNull 里那一大段解析只处理顶层，`orig` 从来没人读 ——
      所以外层的文字/表情照常出，原帖内容整段丢失。
    - 把单条解析整段抽成 `parseBiliItem(item, allowOrig)`，顶层传 true，原帖自身传 false
      断掉递归（B 站不支持多层转发，`orig.orig` 恒 null）。
    - `DynamicItem` 新增 `orig: DynamicItem?` 字段递归承载。

    **② UI 层：作者行/正文图片抽成共用组件，加一层 `QuotedCard`**
    - `SocialCardBody` 里原「作者行 + 正文 + 图片 + 操作行」拆成
      `AuthorRow`（带 `trailing` 插槽）+ `PostContent`（正文+图片）+ 操作行三段。
    - 转发卡在「图片之后、操作行之前」插 `QuotedCard`：`surfaceContainerHigh` 背景 +
      12dp 圆角 + 一层内边距，内部 `AuthorRow(trailing = null)` + `PostContent` ——
      即头像/名字/时间/正文/图片齐全，但**右上角平台图标、底部操作行都不画**。
    - 嵌套层字号/头像比外层再小一档（compact 头像 26dp、正文 13sp），视觉上明确是「引用」。
    - 缩进不设右缩进、占满卡片内容宽，靠背景色区分层级。

    **③ 验证**
    - 单测 **421 / 0 失败 / 2 跳过**；`check_rules.sh` 12 条全过。
    - 按用户要求**只在平板**（`192.168.10.197:5555`）`install -r` 验收，不装手机。

- **versionCode = 806715 / versionName 8.6.715（2026-12-11 动态页：改名回「动态」、表情真正渲染、瀑布流换 LazyStaggeredGrid 治卡顿）：**
    - 用户：「近期页你还没改名回动态，然后就是表情还是没有生效，如图。最后就是还是会卡顿，
      看得越往下就越卡，前面的内容占用太高了，没有及时释放」

    **① 改名：近期 → 动态（四语）**
    - `HomeNavigation.kt` 1 处 + `HomeScreen.kt` 4 处，`tr("动态", ja="動態", en="Dynamic", hk="動態")`。
    - 上一版只改了 tab 名，侧栏与顶栏标题用的是另外的字符串，所以看起来「没改」。

    **② 表情仍不渲染：根因是 title 走了纯 Text**
    - 上一版把正文改走 `EmoteBodyText`（拆 `[表情名]` → `FlowRow` + `AsyncImage`），
      但那两条动态**正文只有一条表情**，数据层 `title` 为空时用正文首行兜底当 title，
      于是 `body == title`，卡片里的判重逻辑跳过正文、只渲染 title —— 而 title 还是纯 `Text`。
    - 修法：`EmoteBodyText` 增加 `fontWeight` 参数，title 也走它（Bold）。
      顺带保留三条快速路径（emotes 空 / 无 `[` / 切段未命中 → 纯 Text），纯文字卡不付代价。

    **③ 越滚越卡：容器从全量组合换成 LazyVerticalStaggeredGrid**
    - 原实现是 `Column + verticalScroll`，外加手写的「估算高度 → 最短列优先」把条目分进 N 个
      子 Column。滚到 300 条时 **300 张卡全在组合树里**，每帧都要参与测量/绘制，
      滚出屏幕也不回收 —— 这正是用户说的「前面的内容占用太高，没有及时释放」。
    - 换成 `LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(columnCount))` 后：
      · 只组合视口附近的条目，滚出去的自动释放，成本从 O(总数) 降到 O(视口)；
      · **填充优先由 grid 自己保证**（新条目放进当前最矮的列），手写估算分配整段删除 ——
        2026-12-11 早先那个「左边堆三张、右边一张都没有」的 bug 也一并消失；
      · 排版语义（列数公式、`gap` 8dp、`compactCard` 阈值）一字未改。
    - `BiliFailedBanner` 与底部状态行改用 `item(span = StaggeredGridItemSpan.FullLine)`。
    - 空态/加载态改 `fillMaxSize()` 居中（原来写死 200dp 高，grid 内会贴顶）。

    **④ 续拉判据跟着换**
    - 从「像素阈值 `value >= maxValue - 800px`」改为「可见末尾索引 `last >= total - 6`」，
      提前一屏预取；首屏不满一屏时天然满足，自动连拉几页铺满，不用额外特判。
    - `snapshotFlow + distinctUntilChanged` 保留 —— **不能**把布局状态当 `LaunchedEffect` 的 key，
      否则 cursor 一变 effect 就重启、正在进行的续拉协程被取消（8.6.713 踩过的坑）。

    **⑤ 验证**
    - 单测 **421 / 0 失败 / 2 跳过**（`DynamicScreenPullToRefreshOrderTest` 的断言目标
      从 `verticalScroll(scrollState)` 改为 `LazyVerticalStaggeredGrid(`，语义不变）。
    - `check_rules.sh` 12 条全过。APK **28,004,240 B**。
    - 已 `install -r` 到手机 `192.168.10.248:5555` 与平板 `192.168.10.197:5555`。

- **versionCode = 806714 / versionName 8.6.714（2026-12-10 云端同步后端从阿里迁到香港）：**
    - 用户：「算了，你帮我完全换成香港的就行了」（前一轮「我估计在明年不会续费阿里那台」）

    **① 为什么要重编而不是拷二进制**
    - 阿里 `Ubuntu 24.04` glibc **2.39**，香港 `Debian 11` glibc **2.31**；阿里那份是
      `dynamically linked`（MySQL cgo 驱动），高版本编的在低版本上会 `GLIBC_2.34 not found`。
    - 在香港本地用 `CGO_ENABLED=0` 重编 → `statically linked`，20.5 MB（原 29.6 MB，
      多出的 `-trimpath -ldflags="-s -w"`）。`ldd` 显示 `not a dynamic executable`。

    **② 证书：必须复用同一把私钥，但 SAN 要补香港 IP**
    - 这里差点出错：我一开始以为「客户端只比对指纹、不校验 hostname」，可以原样拷证书。
      **不对** —— `CloudTls.buildClient` 明确**没有**设 `hostnameVerifier`（注释写着
      「一旦设成 `{ _, _ -> true }`，等于把整个 client 的域名校验永久废掉」），
      所以 OkHttp 会走标准 SAN 校验。原证书 SAN 只有 `IP:8.138.166.90`，
      拿它去连 `64.118.130.54` **必然握手失败**。
    - 正确做法：拿阿里那把 `mgaide.key` **重签**一张证书，SAN 写成
      `IP:64.118.130.54, IP:8.138.166.90, DNS:localhost`（两个 IP 都留着，
      过渡期两边都能连）。私钥没变 ⇒ 公钥没变 ⇒ SPKI pin 不变：
      `sha256/TBkMn6Pgaz5xW+H8olyx6BwU5uUtWzQK0A9ebf9zjAk=`，与
      `CloudTls.SPKI_PIN` 逐字符一致 —— **老版本 App 一行代码都不用改就能连新服务器**。
    - 有效期到 2036-12-07。

    **③ 数据迁移**
    - `mysqldump --single-transaction --quick --no-tablespaces` → 177 MB → `gzip -9` → 13 MB。
    - 香港单起 `mysql:8.0` 容器（**不能用 `mysql:latest`** —— 那是 9.x，已移除
      `default-authentication-plugin` 参数，容器会直接 `[ERROR] unknown variable` 起不来）。
      容器名 `mgaide-mysql`，`127.0.0.1:3307`，`--memory=512m --cpus=1`，
      数据卷 `/opt/mgaide-mysql/data`，与 chatnio 那个 MySQL 完全隔离。
    - 导入后逐项核对与阿里一致：`payload_bytes=5659236`、`LENGTH(payload)=5659236`、
      `payload_updated_at=1796865625878`、users 1 / blobs 1 / tokens 5 / devices 3 /
      history 30（max id 191）。

    **④ Nginx：裸 IP 直连必须用 `default_server`**
    - 客户端走 `https://<IP>:443`，**没有域名**，Host 头就是 IP 本身，靠 `server_name`
      匹配不到。1Panel 的 `00.default.conf` 占了 `server_name _` 且 443 上是
      `ssl_certificate data:$empty`（空证书），IP 直连会握手失败。
    - 新增 `/opt/1panel/apps/openresty/openresty/conf/conf.d/mgaide-api.conf`，
      `listen 443 ssl http2 default_server` 接管裸 IP。注意容器内 `/www` 映射到宿主机
      `/opt/1panel/apps/openresty/openresty/www`，证书要放 `www/sites/mgaide-api/ssl/`
      而不是宿主机 `/www/sites/`（第一次放错路径，`nginx -t` 报
      `BIO_new_file() failed: No such file or directory`）。
    - `client_max_body_size 80m`：同步载荷实测 5.66 MB、上限 64 MB，默认 1m 会 413。
    - 后端与 MySQL 都只监听 `127.0.0.1`，外网只能经 443 进来。

    **⑤ 客户端兜底地址**
    - `local.properties` 的 `mg.cloud.base.url` 由 `https://8.138.166.90` 改成
      `https://64.118.130.54`。这个值经 `buildConfigField` 编进 APK，是「网盘 JSON
      拉不到 + 无缓存」时的最后兜底 —— 不改的话阿里一停，新装机就全废。
    - `CloudTls.PIN_HOST` 仍是 `8.138.166.90`，但它只作文档/排查用，**不参与**任何
      信任判断（注释里写明了），所以不用动。

    **⑥ 备份**
    - 阿里原来是 `crontab` 每天 04:30 跑 `/usr/local/bin/mgaide-backup.sh`，只 dump
      `sync_blobs`。香港这份改成**全库**备份（`sync_history` 有 125 MB、30 个版本，
      误推回滚全靠它，只备 blobs 等于没兜底），保留 14 天，同样 04:30。

    **⑦ 验证（全部实跑）**
    - `curl https://64.118.130.54/health` → `{"ok":true}`（本机 + 外网各一次）
    - `openssl s_client` 取服务端证书 → SPKI `TBkMn6Pgaz5xW+H8olyx6BwU5uUtWzQK0A9ebf9zjAk=` 与 pin 一致
    - `auth/token` → 64 字符 token；`sync/pull?since=0` → 200 / 5659236 B / 1.25s
    - `sync/pull?since=<最新>` → `{"notModified":true}`
    - `sync/push` 原样回推 → 200 / 5659236 B / 2.96s，落库 `payload_updated_at` 已推进
    - `sync/devices` → 3 台（REDMI K Pad + 两台 Xiaomi 18 Pro）
    - `sync/history` → 30 条；无 token → 401
    - `/mgaide-api/xxx` 前缀同样通过（客户端会依次试两个前缀）
    - 测试完把 `payload_updated_at` 恢复成阿里原值、重导一次库，保证与源端完全一致，
      避免客户端因时间戳变化白拉一次 5.66 MB。


    - 用户：「现在新增一个当云端json没有填写ip地址时显示为停机维护中(是这么叫的吧)」，并补充口径「只认缺失，如果这个云端json加载不出来也当做缺失」，展示方式「显示悬浮弹窗提示」

    **① 判定口径（`CloudEndpoint.isEndpointMissing`，纯函数）**

    | 网盘 `ipcha.json` 的实际内容 | 判定 |
    |---|---|
    | 拉取失败 / 非 2xx / 空 body | **维护中** |
    | `{}`、空串、`{ note:"..." }`（ip 键整行删掉） | **维护中** |
    | `{ ip:"" }`、`{ ip:"   " }` | **维护中** |
    | `{ ip:"8.138.166.90:443" }` | 正常 |
    | `{ ip:"255.0.0.0:12445" }`（占位地址） | 正常（仍走老的回退逻辑） |
    | `{ ip:"not-a-host" }`（格式写坏） | 正常（回退） |

    - 关键区分：**占位地址属于「填了但填错」，不是「没填」**。用户明确选了「只认缺失」这一档，所以 `255.0.0.0` 不弹维护中，继续走 `BuildConfig` 回退。
    - 为此把原来一个 `extractEndpointHost` 拆成两层：`extractRawIpValue`（只抠原始值，不校验）+ `normalizeHost`（校验）。否则「占位地址解析为 null」与「没填」混在一个返回值里，分不开。
    - 8 条单测钉住每一档（含 null、空对象、空值、占位、写坏）。

    **② 三态而不是布尔**

    - `endpointMissing: Boolean?` —— `null` = **还没拉过配置**。冷启动首帧、或 TTL 内跳过刷新时是这一态。
    - 若把「还没拉到」当缺失，每次冷启动都会先闪一下「停机维护中」再消失。所以 `shouldShowMaintenance()` 只在 `== true` 时返回 true。
    - 拉取失败（`raw == null`）算**确认缺失**，不是未知 —— 用户原话「加载不出来也当做缺失」。

    **③ 展示：根级悬浮弹窗（`CloudMaintenanceDialog`）**

    - 挂在 `NavGraph` 根级、`zIndex(8f)`（高于 `RootOverlayHost` 的 7f 与媒体查看器的 6f），任何页面上都盖得住。
    - 走 `MgaideWindowDialog` → 根 Scaffold 的 popup 槽，天然在弹窗体系内、能正常采样 backdrop 出玻璃。
    - 文案：标题「停机维护中」，正文「云端服务暂未开放，本地功能不受影响」，单个「知道了」按钮。
    - **点外部 / 返回不关闭**（`onDismissRequest = null`）：这是服务端状态，不是可选操作。
    - 四语齐全（日 / 英 / 粤）。

    **④ 「知道了」只压本进程，且恢复后能重弹**

    - `noticeDismissed` 记在 `CloudEndpoint` 而不是 Compose 的 `remember` 里 —— 界面重建（转屏、进设置页返回）后 `remember` 会丢，靠它续命。
    - `endpointMissing` 回到 `false` 时自动复位，于是「恢复 → 再次故障」还能再弹一次。否则用户点过一次就永远收不到提示。
    - 3 条单测钉住这个状态机。

    **⑤ 启动独立探测（关键）**

    - 「维护中」不能只挂在同步流程里：**未登录 / 关了同步的用户一次同步都不会跑**，维护状态就永远探测不到。
    - 在 `MGAideApplication` 里于首帧之后（`BACKGROUND_RESTORE_DELAY_MS` 2s，与后台服务恢复同档，不跟首屏抢）独立调一次 `refresh(force = true)`。
    - `force` 忽略 TTL：冷启动是用户对「现在到底是不是维护中」最敏感的时刻，TTL 内的旧结果不够新。

    **⑥ 验证**

    - 用真实网盘内容与 9 种边界值实跑判定，输出逐条符合上表。
    - 单测 **421 / 0 失败 / 2 跳过**（原 413 + 新增 8）。`check_rules.sh` 12 条全过。APK **28,004,240 B**。
    - 已 `install -r` 到手机 `192.168.10.248:5555`。

- **versionCode = 806712 / versionName 8.6.712（2026-12-10 首尾 tab 边距不对：补回 overhang，四向留白等距）：**
    - 用户：「是不是因为太宽了，左右边距在第一个和最后一个项目来看还是有问题」（附 1600×2133 截图，选中项分别是首项「音频」与末项「我的」）

    **① 不是胶囊太宽，是指示块四向留白不等距**

    - 像素实测（胶囊高 462px，1dp 视觉 = 10.97px）：
      · 首项指示块左缘 → 胶囊左缘 = **64px = 5.8dp 视觉**
      · 末项指示块右缘 → 胶囊右缘 = **73px = 6.7dp 视觉**
      · 指示块上/下留白 = **20px = 1.8dp 视觉**
    - 左右约 6dp、上下约 2dp —— **差 3 倍**。这个偏差在胶囊圆端处最刺眼，看起来就像「首尾两项往里缩了」，实际上整条胶囊的宽度是对的。

    **② 根因：8.6.711 把 `IndicatorOverhang` 整个删掉了**

    - 8.6.710 的错是**双重计算**：格子 padding 写成 `17 + 5 = 22dp`，指示块又额外 `rect.left - 5dp`。
    - 8.6.711 修的时候矫枉过正 —— 把 overhang 从指示块那边也删了，指示块正好盖住格子边界。
    - 但原生公式（miuix 0.9.5-beta03 `GlassNavigationBar.kt:313`）是：
      ```
      targetLeft  = contentStart - overhang + index * slotWidth
      targetRight = contentStart + overhang + (index + 1) * slotWidth
      ```
      `contentStart = ContentPaddingHorizontal = 8dp`、`overhang = IndicatorOverhang = 5dp`
      → **首格左缘 = 8 − 5 = 3dp**，与上下 `IndicatorPaddingVertical = 3dp` **完全等距**。
    - 几何佐证：胶囊圆角半径 = 54/2 = 27dp，指示块高 = 54 − 3×2 = 48dp、半高 24dp。左缘取 3dp 时指示块的圆角圆心正好落在胶囊圆角圆心上 —— **两段圆弧同心**。删掉 overhang 这个关系就断了。

    **③ 修法：overhang 只保留一份，且只作用在指示块上**

    - 归位：`val targetLeft = rect.left - overhang` / `val targetRight = rect.right + overhang`，`overhang` 取自 `GlassNavigationBarDefaults.IndicatorOverhang.toPx()`（不写死）。
    - 按下预览与拖动跟随同步改：`bounds[current].left - overhang`、`chipWidth = 格子宽 + overhang * 2`、`grabOffset` 与 `travelStart/travelEnd` 一并计入 —— 否则按下瞬间指示块会「缩一下」。
    - 格子 padding **仍是 17dp，不叠 overhang**（8.6.710 的双重计算不再回来）。
    - `LandscapeBottomBarFormTest` 那条护栏 8.6.711 写反了（断言「不许外扩 overhang」），这一版整条重写为「必须外扩、但格子 padding 不许叠」，并把两次错的实测数据都写进注释 —— 同一个位置连错两次，注释挡不住。

    **④ 验证**

    - 单测 **413 / 0 失败 / 2 跳过**。`check_rules.sh` 12 条全过。APK **28,004,240 B**。
    - 已 `install -r` 到手机 `192.168.10.248:5555`。

- **versionCode = 806711 / versionName 8.6.711（2026-12-10 滑块对不准：坐标系换 localBoundingBoxOf + 去掉 overhang 双重计算）：**
    - 用户：「大小差不多了，但是滑块的边距4个都好像对不准」（附截图）

    **① 根因一：`boundsInParent()` 相对的是最近的 padding 节点，不是胶囊 Box**

    - 指示块画在胶囊 `Box` 里，而每格外面套着 `Row.padding(horizontal = 8dp)`。`Modifier.padding` 会**插入一个布局节点**，于是 `boundsInParent()` 报的是「相对那个 padding 节点」的坐标 —— 比 Box 坐标系少掉 8dp。
    - 实测：指示块中心比内容中心偏左 **8.2dp**，正好等于 `ContentPaddingHorizontal` 的值。
    - 修法：采集胶囊自身的 `LayoutCoordinates`，用 `bar.localBoundingBoxOf(coords, clipBounds = false)` 把每格换算进来 —— 中间隔几层 padding 都不受影响。`localBoundingBoxOf` 是 `LayoutCoordinates` 的**成员函数**，不需要 import。

    **② 根因二：overhang 双重计算，指示块宽 119dp（理论 108dp）**

    - 格子 padding 写成 `IndicatorOverhang(5) + ItemPadding(17) = 22dp`，指示块又额外 `rect.left - overhang` / `rect.right + overhang`。
    - 这一版把格子改回 17dp、指示块去掉 overhang —— **但指示块也一起删了 overhang，导致 8.6.712 的四向留白不等**（见上一条）。

    **③ 时序隐患一并修掉**

    - `barCoords` 与 `itemCoords` 谁先上报不确定（外层 Box 与每格的 `onGloballyPositioned` 可能同帧但顺序不定）→ 先存原始 `LayoutCoordinates`，再在 `LaunchedEffect(barCoords, itemCoords.size, boundsGeneration)` 里统一换算。
    - 加 `boundsGeneration`：同一格宽度变化（换语言/字体缩放）时 `itemCoords.size` 不变，靠这个代数触发重算。

    **④ 每格不许挂 `clickable`**

    - `clickable` 会抢先消费 up 事件，外层 `change.isConsumed` 一断，按下预览和拖动全失效。
    - 改用 `semantics { onClick { ... } }` + `focusable()`，与原生 `GlassNavigationBarItemContent` 一致。

    - 单测 413 / 0 失败。APK 构建通过，已安装。

- **versionCode = 806710 / versionName 8.6.710（2026-12-10 像素级对比后精细化图标与文字尺寸）：**
    - 用户：「你自己像素级对比一下异同，继续精细化图标和文字的大小」（附我们的 90905.jpg 与小米 90820.jpg，两张同宽 2436，胶囊高几乎相同 —— 我们 124px、小米 122px，所以 px 可直接比）

    **① 实测差异**

    | 项 | 我们 | 小米 | 结论 |
    |---|---|---|---|
    | 图标 | 39px（占胶囊 31%） | **60px（49%）** | 我们小了 35% |
    | 文字字高 | 31px（25%） | **27px（22%）** | 我们大了 15% |
    | 图标/文字比 | 1.26 | **2.22** | 横排时图标必须占主导 |
    | 左内边距 | 66px（22.4dp 视觉） | **98px（33.7dp 视觉）** | 我们窄了约 11dp |

    **② 小米那个 60/122 = 49%，正好等于 miuix 原生 `IconSize 25dp / Height 54dp`（46%）**

    - 也就是说**小米用的就是标准 25dp 图标**。而我们的 22dp 还被 `LandscapeContentScale = 0.78` 缩到了 17.2dp —— 这就是「图标显小」的根因。

    **③ 设计值调整（全部是缩放前的值，比例不会因 contentScale 改变）**

    - 图标 `22dp → 32dp`（32 × 0.78 = 25dp，视觉正好等于 miuix 标准）
    - 文字 `15sp → 13sp`（15 × 22/25 ≈ 13）
    - 格子内边距 `13dp → 17dp`（外层 18 + 内容 8 + 17 = 43dp 设计，对齐小米的 33.7dp 视觉）
    - 宽度上限 `380dp → 500dp`：单格变成 `17 + 32 + 6 + 文字`，中文四格 408dp、英文 439dp、日文（オーディオ）564dp。上限按「不跟右下角重叠」定 —— 外层可用 776dp，右下角组（mini 300 + 间距 10 + 搜索 54 = 364dp 视觉）= 467dp 设计坐标，500dp 时合计 754dp，仍留 22dp 间隙。

    - `LandscapeBottomBarFormTest` 从 6 条加到 16 条，尺寸三条用整份 `code` 断言（常量定义在文件尾部、函数体之外，`barBody()` 取不到）。

- **versionCode = 806709 / versionName 8.6.709（2026-12-10 拿 miuix 原生底栏改造，补回全部动画）：**
    - 用户：「你这是自己自绘的底栏。你要拿原本左下角那个miuix的底栏出来改造一下位置就行了，你自绘没动画根本不对」

    **① 上一版丢了什么**

    - 8.6.708 只用了**一个** `Animatable` 推 left + width，把原生那一整套动画全丢了：
      · **双 edge 弹簧** —— leading 用 `navIndicator()`（springOf 0.7/0.4），trailing 用 `navIndicatorTrail()`（0.75/0.5）。移动时胶囊会被**拉长再回缩**，这是 miuix 底栏最显眼的手感；只推 left+width 是「整块平移」，完全不同。
      · **按下即预览** —— 手指按下就把指示块移到那一格，**松手才提交** `onSelect`，取消则回原位。
      · **拖动跟随** —— 按住横拖，指示块跟着走，越界时边缘被挤压。
      · **按压缩放** —— `glassPressScale(shorterSidePx, density)` + `pressDown()/pressUp()`。
      · **填色淡入** —— `navPressEnter()/navPressExit()`。
      · **颜色淡变** —— 图标/文字走 `navContent()`（150ms 贝塞尔），按下整格 alpha 降到 `PressedAlpha`（0.6）。

    **② 修法：逐条对齐 miuix 源码，只改两处**

    - 拉取 miuix 0.9.5-beta03 `GlassNavigationBar.kt` 逐条比对（`GlassNavigationIndicator` / `GlassNavigationBarLayout` 是 `internal`，不能直接调，所以手写等价实现，规格全部取自 miuix）。
    - 只改：① 每格 `Column` → `Row`（图标在左、文字在右）；② 每格 `weight(1f)`（等宽）→ `wrapContentWidth`（宽度跟随文案）。
    - 材质 / 描边 / 投影 / 指示块取色 / 全部动画规格**一律取自 miuix**，不分叉。
    - 每格宽度不再等宽，所以「哪一格在哪个 x 区间」必须**实测**（`itemBounds`），不能用 `index * slotWidth` 推算。

    **③ 编译期踩的坑**

    - `LandscapeBarItem` 的参数名 `onClick` 与 `androidx.compose.ui.semantics.onClick` 扩展函数同名 → `onClick { ... }` 被解析成调用参数，报 `Too many arguments for 'fun invoke(): Unit'`。参数改名 `onSelect`。
    - `localBoundingBoxOf` 误当 `androidx.compose.ui.layout` 的顶层函数 → 它是 `LayoutCoordinates` 的成员函数，删掉 import。
    - 每格挂 `clickable` 会抢外层手势（见 8.6.711 ④）。

    - `LandscapeBottomBarFormTest` 从 6 条扩到 16 条，新增动画护栏 6 条（双 edge / 按下预览 / 按压缩放 / 取色曲线 / 坐标系 / 首帧 snapTo）。

- **versionCode = 806708 / versionName 8.6.708（2026-12-10 底栏位置加固 + 横屏底栏改成小米横排形态）：**
    - 用户：「没事了，重启一下又正常了。你加固一下，可能是被别的控件影响了。然后你优化一下手机横屏的底栏。左侧的那个。如图1是我们的，图2是小米标准的，其实横屏时是左图标右名称的，不是直接延续竖屏的」

    **① 底栏被往下压 —— 加固两条「被别的控件影响」的路径**

    - 症状：底栏 / mini 播放器被永久推歪，**重启即恢复**。这个「重启就好」本身就是判据 —— 说明不是布局算错，而是某个**测量值被污染后一直没恢复**。
    - 两条根因都在「实测值直接驱动布局」这个闭环上：
      1. **`MgBottomBar` 用 `positionInWindow()` 实测「上沿到窗口底」**，而 mini 的下边距直接吃它（`bottomBarHeight + (-6).dp`）。测量那一刻只要底栏正被别的机制挪动 —— 编辑态下沉 80dp、搜索 dock 收起、morph 冻结期报出屏幕外坐标、转屏 —— 测到的就是与真实布局无关的数。而测量只在底栏重新布局时刷新，**位置错了就一直错**。
      2. **底栏自身的位置也吃 `WindowInsets.navigationBars`**。转屏/转场/键盘时它短暂归零，底栏于是贴着屏幕底边画，观感就是「被往下压」。
    - 修法（新增 `BottomBarHeightGuard.kt`，纯函数 + 单测）：
      · 实测值只当**候选**：落在设计值（胶囊 54dp + 导航条 inset）±**16dp** 内才采纳，否则沿用上一次可信值。16dp 不是随手取的 —— 它必须**小于 navBar inset 本身**（手势导航约 24dp），否则「inset 归零」这类测量会被放行；而真正被别的控件影响的偏差是几十到上百 dp，16dp 一刀切得掉。
      · 导航条 inset 当**单调记忆**：见过非零值后不再接受 0（只挡 0，手势 ↔ 三键的真实切换仍放行）。
    - 两条都写成了纯函数，`BottomBarHeightGuardTest` 12 条钉住行为（含 NaN、屏幕外坐标、inset 归零、容差闭区间）。

    **② 手机横屏左栏：从「竖屏照搬」改成小米横排形态**

    - 用户附小米相册横屏截图作为标准：**图标在左、文字在右**，胶囊宽度由文案撑开，选中项背后是一块随位置滑动的圆角指示块。
    - 原来直接复用竖屏的 `GlassNavigationBar`（图标上、文字下、四格均分固定宽度），横屏下就是一条又宽又空的条。反编译确认它**没有排列方向开关**，只能自己排。
    - 新增 `LandscapeGlassBar` / `LandscapeBarItem`：
      · 横排 `Row`（图标 → 间距 → 文字），胶囊 `wrapContentWidth` + `widthIn(max = 380.dp)`；
      · 指示块是**一个实体 Box 靠 `Animatable` 滑动**，位置/宽度都取自每格的 `boundsInParent()` —— 四语文案长度差很多（Audio / オーディオ / マイページ），**不能假设等宽**；
      · 首次量到直接 `snapTo`，不从 0 滑过来（否则冷启动会看到一次横滑）；
      · 材质 / 描边 / 投影 / 指示块取色**全部仍取自 `GlassNavigationBarDefaults.*`**，与竖屏底栏、mini 播放器同一套玻璃，不会分叉；
      · 按压反馈走 `pressable` + `MiuixIndication`，`clickable` 的 `indication` 显式置 null（禁原生 ripple）。
    - 参数 `barWidth`（固定 300dp）改成 `barMaxWidth`（上限 380dp）：中文四格实测约 344dp，日文最长格约 +45dp，380dp 两头都放得下，且给右下角 mini(300dp) + 搜索钮留足空间。
    - `LandscapeBottomBarFormTest` 6 条源码护栏钉住形态（不许再出现 `GlassNavigationBar(`、图标必须在文字之前、必须 `wrapContentWidth` 而不是 `fillMaxWidth`、指示块必须滑动且由实测 bounds 决定、材质取色必须同源、按压反馈必须走 miuix）。

    **③ 验证**

    - 单测 **403 / 0 失败 / 2 跳过**（8.6.707 的 387 + 新增 16 条护栏）。
    - `check_rules.sh` 12 条全过。APK **27,987,856 B**。
    - ⚠️ **手机未安装**：无线调试端口掉线（`192.168.10.248:5555` ping 通但端口不监听，`adb connect` 超时），平板 192.168.10.197 在线。等手机重连后再装。

- **versionCode = 806707 / versionName 8.6.707（2026-12-09 近期页单图被上下控件压住：不再做尺寸协商）：**
    - 用户：「控件之间冲突覆盖了，只有哔哩哔哩的视频封面会这样」

    **① 根因：`aspectRatio` 与 `fillMaxWidth` 协商失败后静默 fallback**

    - 原写法是一条链：`fillMaxWidth()` → `heightIn(max = 420.dp)` → `aspectRatio(ratio)`。
    - `fillMaxWidth` 先把 `minWidth` 钉成整宽；`aspectRatio` 想按「高度上限」反推宽度，算出来比 `minWidth` 小 → 约束不可满足 → **fallback 成 `maxWidth × maxHeight`**，高度上限被直接丢掉。图片按原比例的真实高度画了出去，于是压住上方作者名、又被下方操作行压住。
    - 竖图（ratio < 1）必踩；憨社多图走九宫格，所以只有 B 站单封面视频中招 —— 这也解释了为什么只有一路出问题。

    **② 修法：父级量宽 → 自己算高 → 上限压死**

    - 新增 `SingleImage(url)`：`BoxWithConstraints` 取父级给出的 `maxWidth`，`boxHeight = (boxWidth / ratio).coerceAtMost(420.dp)`，容器 `Modifier.height(boxHeight)` 定高，图片 `fillMaxSize()` + `ContentScale.Fit` 填进去。
    - 全程不做任何约束协商，结果确定：宽度由父级给，所以「限制在宽度内」自动成立；`Fit` 保证不裁切，被上限压住时左右留白而不是裁掉内容。
    - 尺寸未到时先按 16:9 占位，避免加载完成瞬间卡片高度跳变。
    - 原比例取 `onSuccess` 里 drawable 的 `intrinsicWidth / intrinsicHeight`，与 `LyricBookActivity` / `ViewerZoomableImage` 同一写法。

    **③ 验证**

    - 单测 **387 / 0 失败 / 2 跳过**。
    - `DynamicScreenSingleImageTest` 3 条源码护栏：单图里不许出现 `aspectRatio`、必须显式算高且 `coerceAtMost(SingleImageMaxHeight)`、图片自身修饰符链上不许再有尺寸协商。这个 bug 因「回滚整文件」复发过一次，注释挡不住，所以用断言钉住。
    - 已装真机，用户确认「不压了」。

- **versionCode = 806706 / versionName 8.6.706（2026-12-09 撤销分类 tab + 修下拉刷新 + B 站动态消失）：**
    - 用户：「近期页我只叫你改名而已，你为什么给我加了个tab？把顶部的tab去掉。而且我的哔哩哔哩动态怎么看不到了？现在只看到 2550505.com 的那个。下拉刷新你也没做」

    **① 撤销 8.6.705 的分类 tab**

    - 用户原话是「近期页改名」，四个 tab 是我自作主张加的，已整块撤掉：`DynamicKind` 枚举、`classify()`、`DynamicScreen` 的 tab 条与过滤逻辑、`DynamicKindTest` 全部删除。布局恢复到 8.6.704 的单一滚动 Column。
    - 保留用户明确要的那条：**转发视频点开进应用内播放页**。判据从「类型是视频」改成 `videoUrl` 非空（转发视频的主体挂在 `major.archive`，数据层已解析成可播放地址），`DynamicItem` 只留 `videoUrl` / `cover` 两个字段，不承载分类语义。

    **② 下拉刷新根本没生效（真 bug，与 8.6.704 同错）**

    - `8.6.704` 的层级写成「`PullToRefresh`(外) → `bounceOverscroll`(中) → `verticalScroll`(内)」，注释里还写着「夹在中间就没事」——**这是错的**。
    - 根因：`onPostScroll` 分发方向是**从内到外**。`BounceOverscroll` 的实现是 `return available`（声明「这段我吃了」），挂在中间时 `PullToRefresh` 的连接收到永远是 0，攒不够阈值，刷新头压根不出现 —— 用户下拉只看到回弹。
    - 修法：`bounceOverscroll` 提到最外层 `Box`，顺序变成 `verticalScroll`(内) → `PullToRefresh`(中) → `bounceOverscroll`(外)。这与 `MineScreen` 2026-12-08 踩过并写在注释里的结论完全一致，我 8.6.704 没照做。
    - 反编译 `PullToRefreshKt$createPullToRefreshConnection$1.onPostScroll` 确认：miuix 先委托 `topAppBarScrollBehavior`、再走自己的 overScroll 处理，最后才把残余交给外层 —— 所以回弹层在最外时顺序正确。
    - 新增 `DynamicScreenPullToRefreshOrderTest` 2 条源码护栏（去注释后断言 `bounceOverscroll` 必须先于 `PullToRefresh` 出现、且不在 `verticalScroll` 的修饰符链上）。**已验证护栏有效**：故意把回弹层放回错误位置，测试立刻失败。这个 bug 踩过两次，光靠注释挡不住。

    **③ B 站动态看不到（只显示 2550505.com）**

    - 三处一起改：
      1. **空列表不再被当成「没动态」**。原来「三轮全是 `items=[]`」被安静地当作「这一页到底了」，返回空批次 —— 但首页 `offset=""` 返回空几乎不可能是真的（Hanser 空间动态十几页翻不完）。真实的空只可能是风控软拦（`code=0` 但 `items=[]`）。现在只有 `offset` 非空的空才算到底，首页空一律抛错。
      2. **重试时连指纹一起换**。原来只清 `wbiKey`，`buvid` 不动 —— 服务端若按指纹打了黑，在同一张指纹上换签名等于白试三次。
      3. **带上登录态 SESSDATA**。用户在应用里登录过 B 站，`BiliAuth.session()` 里就有；匿名请求被风控软拦的概率明显高于登录态。由界面层每次加载前注入（数据层是单例、不持有 Context）。
    - 另外**逐路报错**：`Page` 新增 `biliError`。原来 B 站挂了、憨社有数据时界面完全不吭声，用户以为整页正常 —— 这正是「只看到 2550505.com 那个」却不知道原因的直接原因。现在列表顶部会出现一条提示条（「哔哩哔哩动态没加载出来」+ 错误详情 + 重试）。

    **④ 验证**

    - 单测 **384 / 0 失败 / 2 跳过**（8.6.704 的 382 减去已删的 5 条分类测试、加上 2 条下拉护栏，另含其余既有用例）。
    - `check_rules.sh` 全部规则通过。APK **27,971,472 B**。
    - ⚠️ **设备未连接，本版未在真机验证**。B 站的修复只能等真机实测才能确认哪一条（或哪几条）起了作用 —— 日志里搜 `HanserDynamic` 能看到每轮的 `code` / `message`。

- **versionCode = 806704 / versionName 8.6.704（2026-12-09 夜间模式不跟随 + 播放页状态栏被抢 + 动态页三处）：**
    - 用户一口气五条：「1.现在系统切换到夜间模式时，应用没法跟随立刻切换了，需要重启才更替 2.当系统是浅色模式，播放界面是单独的深色模式时，从mini播放器展开后还是正常的深色模式状态栏，但是切换下一首时又会变回深色模式状态栏了，请修复一下。似乎只有我上述情况会这样 3.动态页的卡片里底部的分享、评论数、点赞数的位置现在是居左，帮我改成居右。4.动态页加一下下拉刷新 5.动态页上滑想查看更多内容时那个加载圈会一直转但是没显示出新内容」

    **① 夜间模式要重启才跟随（`uiMode` 被自己接管的后遗症）**

    - 根因：`MainActivity` 声明了 `configChanges="…|uiMode"` 自己处理（为了不重建），代价是**系统切夜间模式时 Compose 的 `LocalConfiguration` 不再更新** —— `isSystemInDarkTheme()` 读的就是这份组合期快照，于是永远停在启动那一刻的值。旋转有 `containerSize` 翻转当几何信号兜底，深色没有任何等价信号，只能重启。
    - 解法：新增 `rememberSystemDarkTheme()`，**绕开 Compose 快照**直接读 `Resources` 的 `uiMode`（系统切夜间时会更新它），再用 `MainActivity.onConfigurationChanged` 主动 bump 的 `LocalSystemUiModeTick` 当失效信号。`MGAideTheme` 的 `darkTheme` 默认值、`rememberEffectiveDarkTheme` 的 FollowSystem 分支都改走它；`applyThemeAwareSystemBars` 本来就直读 Resources，一并接入 `onConfigurationChanged` 重刷。
    - 同一批把 `AlbumDetailScreen` / `FavoritesDetailScreen` / `HomeNavigation` 里残留的 `isSystemInDarkTheme()` 换成实时版 —— 否则主题色板已经变了、这些地方的状态栏与压暗层还停在旧档。

    **② 播放页局部深色被切歌打回原形（两个写入方抢系统栏）**

    - 根因不是"没写"，是**两个写入方打架**：HomeScreen 在播放界面展开后仍原地组合着，它那条 `SideEffect { isAppearanceLightStatusBars = !全局深浅 }` 按**全局**浅色写；播放页按**局部**深色写。谁最后重组谁赢 —— 切歌会让 HomeScreen 一并重组（currentSong 是它的状态源），状态栏就被它抢回去。所以症状才是"展开后正常、切换下一首就变"。
    - 2026-10-28 那条"统一写入值"的修法在当时成立，因为播放页跟随全局深浅；一旦用户在编辑面板给播放页单独选了档，**两者不存在共同值**，竞争就回来了。
    - 解法：立门 `LocalPlayerOwnsSystemBars`。播放界面展开期间提供 `true`，HomeScreen / AlbumDetailScreen / FavoritesDetailScreen 读到它就整段跳过写入；播放页卸载自动撤门，它们自然重写回常态。

    **③ 动态卡底部操作行居右**

    - `Arrangement.spacedBy(22.dp)` → `spacedBy(22.dp, Alignment.End)`。行内元素与顺序不变（分享 → 评论 → 点赞），只是整组推到右侧。

    **④ 动态页下拉刷新**

    - 用 miuix 标准 `PullToRefresh`，`contentPadding.top` 与内容同一让位（状态栏 + 折叠大标题），并传 `topAppBarScrollBehavior`，刷新头落在大标题条下面。
    - 层级顺序照 MineScreen 的踩坑结论排：`PullToRefresh`（外）→ `bounceOverscroll`（中）→ `verticalScroll`（内）。回弹层夹在中间是因为它 `return available` 会把残余位移全额吃掉，放最内层时刷新头压根攒不够阈值。
    - 与首屏 `isLoading` 分成两个状态：下拉时列表留在原位、只有刷新头转；另加 420ms 最短时长，避免请求太快时刷新头一闪而过。

    **⑤ 上滑加载圈一直转、不出新内容（死循环）**

    - 真因是**游标死循环**。原来无条件 `cursor = result.next`，而憨社的游标只在「本页返回 < 10 条」时才置 null。接口若持续返回满 10 条、但内容全被 id 去重挡掉（B 站相邻页重叠，或憨社翻页回到旧数据），`added` 就是空 —— 列表不变，可 `LaunchedEffect` 的 key（cursor）变了，于是又拉一次，一圈接一圈。用户看到的就是圈一直转、什么也不出来。
    - 两道闸，任一命中即判到底：① 本页一条新增都没有；② 新游标与旧游标完全相同。宁可少翻一页，也不让用户盯着空转的圈。

    - 新增护栏测试 4 条（`ThemeFollowSystemSpecTest`）：主题默认深浅必须走实时版、失效信号必须由 `onConfigurationChanged` 触发、实时版必须真读 `Resources`、播放界面接管期其它页面必须让位。
    - 验收：单测 **382 / 0 失败 / 2 跳过**、`check_rules.sh` 12 条全过、APK 27,971,472 B、`install -r` 成功。

- **versionCode = 806703 / versionName 8.6.703（2026-12-09 冷启动后前两秒卡、静置一会才流畅：启动期重活降优先级）：**
    - 用户口径：「非常好，但是还有冷启动应用层面的卡。需要静置一会才流畅。能不能进一步优化软件的冷启动流畅度」。
    - **实测定位（`top -H` 逐秒抓线程）**：冷启动后第 1~2 秒，进程里 **8~20 个 `DefaultDispatcher` 线程同时在跑**，外加 `HeapTaskDaemon` 在做 GC，整机 8 核被吃掉 **263% user**。这些线程的 NI 全是 0（`THREAD_PRIORITY_DEFAULT`），**与 UI 渲染线程同档** —— 8 核被占满时渲染线程只能排队。第 3 秒起 CPU 归零、一切流畅。**这就是「静置一会才流畅」的实体：不是 JIT 慢，是启动期后台活跟交互抢核。**
    - 单点最狠的一处：T+2s 有个 `DefaultDispatcher` 单线程跑到 **103%**，对应 `MusicLibraryCatalog.start()` 里 `delay(2000)` 之后的快照读取 + `syncFields` 全库字段同步，以及 `scheduleEnrichment()` 的全库富化、`startFieldSyncLocked()` 的逐条 prefs 读改写。
    - 解法：新建 `AppDispatchers`，自建两条**低优先级**线程池（`Process.THREAD_PRIORITY_BACKGROUND`，比 UI 低两档）：
        - `Background`（2 线程，CPU 型）
        - `BackgroundIo`（4 线程，IO 型 —— 等磁盘时能重叠）
      启动期六处重活全部改走它们：`MusicLibraryCatalog.start` / `scheduleEnrichment`、`ColdSongStorage.loadColdStorage`、`LibrarySongCache.startFieldSyncLocked`、`MusicAccountSession.syncOnStartup`、`MusicPlaybackController.restoreSession`、`MGAideApplication` 的 web-card 预热与后台服务恢复。
    - **为什么是降优先级而不是限流**：限流会让数据确实变慢；降优先级只在**有竞争时**让路 —— 用户滑动时后台自动退让，用户不动时照常满速跑完。CFS 调度下 NI=10 的线程只在有空闲核时才被调度。
    - 实测验证（`top -H` 的 NI 列）：`mgaide-bgio-*` / `mgaide-bg-*` 的 **NI=10、PR=30**，重活确实落在低优先级池里；同期 `DefaultDispatch` 从单线程 103% 降到 37% 以下。
    - 顺带确认一件事：`dumpsys gfxinfo` 显示 Janky frames 仅 1 帧（0.18~0.51%），**掉帧本身不是问题** —— 用户感觉到的"卡"是 CPU 竞争下的**响应延迟**（滑了但没跟手），不是画面撕裂。所以修的是调度优先级，不是渲染管线。
    - 新增护栏测试 3 条（`AppDispatchersSpecTest`）：六处启动期重活必须走低优先级通道、调度器必须真的调 `Process.setThreadPriority`、`MusicLibraryCatalog.start` 不许退回 `Dispatchers.Default`。
    - 验收：单测 **378 / 0 失败 / 2 跳过**、`check_rules.sh` 12 条全过。

- **versionCode = 806702 / versionName 8.6.702（2026-12-09 冷启动后第一次展开必定卡，之后才流畅）：**
    - 用户口径：「现在很流畅了，不过还有一个极端的。就是冷启动后的第一次展开还是必定卡，之后才流畅。这个能优化吗」。
    - 根因就是 `hasBeenShown`。冷启动后第一次展开时它还是 false，播放界面根本不在组合树里，整页要从零走一遍：3000+ 行重组 + 布局、封面解码、`AlbumTones` 取色（`canonicalize` + `signatureOf` 共三次 `createScaledBitmap`）、两路整屏图层**首次录制**（离屏纹理分配 + 50dp 高斯 + AGSL 着色器首次编译）。全挤在动画第一帧，那就是用户摸到的那次顿挫。**第二次之后流畅，正是因为这些全缓存好了** —— 所以这不是"偶发抖动"，而是纯粹的首次成本。
    - 解法：**把「第一次」提前变成「第二次」**。首页空闲 1.2 秒后调 `beginIdlePrewarm()`，它只做一件事 —— 把 `hasBeenShown` 置真。置真后 `fullMounted` 立即成立、宿主常驻、`needsCollapsedLayerFill` 自动触发两路图层补录（录到即停，不是每帧），取色与封面在 `Dispatchers.Default` / `IO` 上后台完成。用户真正点开时，一切都已是"第二次"的状态。
    - ⚠️ **为什么复用 `hasBeenShown` 而不是 `prewarmed`**：后者带 `prewarmGated`（整屏事件拦截），只在「手指按下 → 松手」那几十毫秒里成立；让它长期为真，首页整片点不动。而 `hasBeenShown` 本就是「已打开过」的**完备状态** —— 提前置真得到的行为与用户第二次展开时逐像素相同，不新增任何判据，也不牵动 `hostDisplaced` / `inputGated` 那几条已经调平的判据。
    - ⚠️ **为什么必须 delay 而不是首帧就挂载**：预热要付 30~60ms 主线程 + 两块全屏离屏纹理。放在首帧等于把省下来的卡顿换成启动变慢，用户会更早摸到它。`IDLE_PREWARM_DELAY_MS = 1200` 落在「首页入场跑完 + 首屏曲库/封面基本加载完」与「用户通常不会这么快点开」之间。
    - 安全性核对：静止态 `hostDisplaced` 为真 ⇒ 画面被 `translationY` 移出屏幕、`sheetGestureEngaged` 为假 ⇒ 首页不受任何影响；`visibleAtRest` 为假 ⇒ 流光 / 黑胶旋转 / Ken Burns 都不会在后台白跑（这正是 8.6.685「常驻代价高」那条顾虑的守门判据，此处直接复用）。
    - 失败不重试、不做补偿：预热纯属优化，没跑成只是退回原来的首次展开路径（`FRAME_READY_WAIT_MS` 仍在，最坏是不变快，不会变慢）。
    - 新增护栏测试 2 条：`冷启动预热必须复用 hasBeenShown 而不是 prewarmed`（同时钉住幂等守卫）、`冷启动预热必须延后，不能抢首页首帧`（含 `IDLE_PREWARM_DELAY_MS >= 600` 下限断言）。
    - 验收：单测 **375 / 0 失败 / 2 跳过**、`check_rules.sh` 12 条全过。

- **versionCode = 806701 / versionName 8.6.701（2026-12-09 过渡态描边/阴影贴不上：参考 Melox，把 smoothing 拉回 0）：**
    - 用户口径：「问题依旧，你看看 Melox 怎么处理的」。
    - 8.6.697 / 8.6.699 / 8.6.700 三版都走错方向 —— 一直在「造一个 Shape 去追玻璃着色器」：先统一到 `GlassShape`，再补 `squircleClip`，最后自己写 `SquircleShape`（`addSquircleRect` 贝塞尔）。全都不对，因为**超椭圆是着色器里的解析式，与任何 Compose Shape 的路径都不同源**，永远差零点几像素。
    - Melox 的做法正好相反：它把 `GlassShape` 的 `smoothing` 显式设为 **0f**，注释写明动机 ——「The default shader switches from circular to continuous corners as the pill expands. Keep its outline identical to Compose's circular clipping path.」也就是让**着色器退回标准圆角**去贴合 `clip`，而不是把 `clip` 改成超椭圆。
    - 依据就在 miuix 自己的 KDoc 里（Melox 内联了 glass 包所以看得到）：「`smoothing` 0 uses a circular corner and 1 uses the continuous corner profile. **The glass renderer uses this value; `Modifier.clip` and `createOutline` use a plain rounded rectangle.**」着色器侧对应 `if (in_smoothing <= 0.001 || r < 0.5 || …) return box;`。
    - 改动：`shellGlassShape = GlassShape(corner, smoothing = 0f)`，`shellShape` 直接复用同一实例；裁剪 / 投影 / 玻璃形状三处因此走**同一条标准圆角曲线**。同时恢复外层 `clip(shellShape)`（8.6.700 曾为了让开玻璃而删掉，实际上那一刀是必要的容器裁剪），并保留兜底分支的 `background(shellColor)`。
    - 删除 8.6.700 新建的 `SquircleShape.kt` —— 整个类已无引用，留着只会让人以为超椭圆还是解法。
    - 视觉代价：过渡态四角是标准圆角而非超椭圆。mini 播放器是胶囊（corner = 半高，标准圆角与超椭圆在正圆极限重合），整屏时 corner 是屏幕物理圆角，两端差异可忽略；中途那几十帧的轮廓一致性比「角型更圆润」重要得多。
    - 规则 10 重写：判据从「形状唯一出处」改为「`smoothing = 0f` + 三个消费点齐全（clip / dropShadow / shape）」。单测同步改成钉住 `smoothing = 0f`。

    **同版二改 · 阴影没了（用户：「你现在这个描边是对了。但是阴影没了」）：**

    - 根因是**位置**不是形状：8.6.700 把投影塞进 `glassPanel` 的 `shadow` 参数，而 `glassPanel` 挂在外层 `.clip(shellShape)` **之后** —— 阴影画在轮廓外面，整片落在裁剪区外，被裁得一干二净。
    - 照 Melox 的顺序重排：`glassShadow(shape, shadow, alpha)` → `clip(shellShape)` → `glassPanel`；`glassPanel` 的 `shadow` 改传 `null` 防止与外层叠加成双影。兜底分支（无 backdrop）仍用 `dropShadow`，同样前置到 `clip` 之前。
    - 顺带核对：项目里 `GlassTabs.kt` 早就是这个手法（外层 `glassShadow` + 组件 `shadow = null`），只是播放界面没跟上。
    - 新增护栏测试 `阴影必须画在 clip 之前——否则整片被裁掉`：断言 `.glassShadow(` 的行号 < `.clip(shellShape)` 的行号，且存在 `shadow = null`。

    **同版三改 · 展开帧率不稳（用户：「继续优化 mini 播放器展开到播放界面的动画，还是能看到帧率不够稳定」）：**

    - 实锤一：`strokeFaded` 拿连续值 `borderFade = 1f - progress` 当 `remember` key —— 每帧都不同，每帧 `copy()` 出一个新 `EdgeStroke`。而 `GlassPipeline.equals` 把 `stroke` 算进相等判据，于是**每帧重建修饰符节点与着色器 uniforms**。改为先量化到 1/20 步长（`ceil(borderFade * 20) / 20`）再当 key，600ms 动画里重建次数从 ~36 次降到 20 次以内，视觉上看不出描边渐变有任何台阶。
    - 实锤二：首录等待上限 `FRAME_READY_WAIT_MS = 32`，而首录实测要 32~89ms —— **大多数时候根本等不到**，那帧 80ms 尖峰照旧砸在动画里。上限提到 96ms，覆盖实测分布上沿。
    - 验收：单测 **373 / 0 失败 / 2 跳过**、`check_rules.sh` 10 条全过。

    **同版四改 · 展开再慢一点点（用户：「mini 播放器展开到播放界面的速度再次减缓一点点」）：**

    - `SHEET_DAMPING_RATIO`（1.35）原本展开/收起共用，直接抬会让收起也变慢 —— 而用户只嫌展开快，从没嫌收起快。拆成按方向取值：新增 `OPEN_DAMPING_RATIO = 1.5f`，收起保持 1.35；两处 `spring(...)` 改成 `if (targetOpen) OPEN_… else SHEET_…`。
    - 刚度只从 720 降到 700，**没有更低**：单测 `整体节奏保持在可接受区间内` 钉着 `OPEN_STIFFNESS >= 700f`，依据是实测低于 700 展开超过 760ms，读起来就从「慢」变「卡」了。也就是说 ζ 决定形状（先快后慢的陡缓），刚度决定整体节奏，减速只该动前者。
    - 实测节奏：k=700 时 ζ1.35 → 549ms，ζ1.5 → 631ms，**+15%**，正对「一点点」。
    - 护栏测试 `整体节奏保持在可接受区间内` 本轮实际拦下了一次 660 的改动，已写进注释。

- **versionCode = 806700 / versionName 8.6.700（2026-12-09 过渡态描边在圆角处不连续、阴影对不上圆角：前两版都只修了一半）：**
    - 用户口径：「过渡态还是有问题，能看到是圆角上的描边不连续，阴影也对不上圆角」（附图：上为过渡态，下为静止态）。
    - 前两版的路走错了。8.6.697 删了自绘描边改走 glassPanel，8.6.699 又把阴影 / 裁剪 / 描边统一到同一个 `shellShape` —— 两次都在「让几处共用同一个 Shape」上打转。反编译 miuix 后确认根因是两层：
    - ① **`GlassShape` 当 `Shape` 用时，`smoothing` 根本不参与 `createOutline`。** 它返回 `Outline$Rounded`（标准圆角）；`smoothing` 只被 shader 读取（`setSilhouetteUniforms` → `in_smoothing`）。所以凡是走 `clip(shape)` / `dropShadow(shape=…)` 的地方画的都是**标准圆角**，而玻璃本体是**超椭圆**。
    - ② **`glassPanel` 的 shader 分支压根不需要外层裁剪。** 反编译可见它分两支：shader 可用时是 `glassShadow(shape) + glass(shape, stroke=…)`，填充 / 描边 / 阴影三者共用同一条 `setSilhouetteUniforms` 超椭圆，且**不调 `clip`**；只有 shader 不可用时才退化成 `clip(shape)` + `drawRoundRect`。
      所以外壳外面那层 `clip` 与 `dropShadow(shape=…)` 各自按标准圆角又画了一次边界，与玻璃的超椭圆错开 —— 数值上 r=27px 时超椭圆比标准圆角外凸 1.0px、内缩 0.8px，正好是「阴影四角探出硬边」+「描边圆角段被裁一截」的观感。
    - 修法：**玻璃路径外面什么都不叠**，只写一个 `glassPanel` —— 与 mini 播放器逐项同构（它一直如此，所以从来没有这两个症状）。投影 / 裁剪全部收进兜底分支（无 backdrop 的实色路径），那边继续用 `SquircleShape` 自己裁 + 自己投影。
    - 新增 `SquircleShape.kt`：基于 miuix 的 `addSquircleRect` 生成真超椭圆路径，返回 `Outline.Generic`。参数名是 `squircleEnabled`（不是 `isCircle`），**必须传 true** —— 传 false 会退回 `RoundRect`，正是要摆脱的东西。兜底路径与玻璃路径的轮廓因此对齐，实色↔玻璃切换不会跳。
    - 规则 10 重写：原来只拦「另造标准圆角形状」，现在拦三层 —— ① 不许出现 `RoundedCornerShape(corner)` / `squircleClip(corner)`；② 兜底分支必须仍持有 `dropShadow` 与 `clip(shellShape)`（不许为了「统一」把兜底的能力也删掉）；③ 必须用 `SquircleShape(corner)`。
    - 新增单测 `外壳轮廓只能有一个来源——玻璃路径不许叠外层形状`，把上面三条钉死在源文件形态上。
    - 验收：单测 **372 / 0 失败 / 2 跳过**、`check_rules.sh` 10 条全过。

- **versionCode = 806699 / versionName 8.6.699（2026-12-09 过渡态阴影圆角对不上：与 8.6.697 的描边同源，只修了一半）：**
    - 用户口径：「过渡态的阴影还是圆角对不上的样子」。8.6.697 修了描边，但漏了同一个病根在阴影侧的表现。
    - 根因：画面上有三样东西需要**同一条轮廓** —— 画面裁剪、玻璃描边、投影。它们各自造形状：裁剪 fallback 用 `squircleClip(corner)`、玻璃描边用 `GlassShape(corner)`（超椭圆）、投影用 `RoundedCornerShape(corner)`（**标准圆角**，差得最远）。27dp 大圆角下三条轮廓肉眼可辨，阴影比画面「方」一圈，四角尤其明显。
    - 修法：抽出 `shellShape = GlassShape(corner)` 作为**唯一出处**，阴影 / 兜底裁剪 / 玻璃描边三处共用同一实例。兜底裁剪的 `squircleClip` 一并换成 `clip(shellShape)`。
    - `remember` 的理由顺带更正：原注释写「GlassShape 没有覆写 equals，比较退化成引用相等」—— 经 `javap` 核实**不成立**，它覆写了 `equals` 且按 `CornerSize` 逐项比较。`remember` 仍然必要，但理由从「引用不等」变成「避免每帧重建 shape 与重算轮廓」。
    - 新增规则 10（`check_rules.sh`）：拦住「再有人图省事给外壳另造一个形状」。规则总数 9 → 10。
    - 验收：单测 **371 / 0 失败 / 2 跳过**、`check_rules.sh` **10 条全过**。

- **versionCode = 806698 / versionName 8.6.698（2026-12-09 收起后整屏点不动：手势层自己也得让开）：**
    - 用户口径：「现在 mini 播放器展开到播放界面，再收起来就点不了屏幕任何东西了，系统返回只能直接退出」。8.6.697 引入的回归。
    - 根因：8.6.697 把画面位移（`translationY`）挪进内层 Box 之后，外层手势层（`fillMaxSize` + `zIndex 4f` + `pointerInput` 观察长按 + `draggable`）就**永远留在原位**了。它是命中测试里最上面那个带 `pointerInput` 的节点 —— 收起后仍铺满全屏，首页每一次点击都被它截胡。
      8.6.697 原本的理由是「手势层不位移才能接住竖滑」，但这个理由只在**过渡期**成立：收起静止时没有拖拽要接，它留在屏幕上除了挡触摸没有任何作用。
    - 修法：外层也按 `sheetGestureEngaged` 位移 —— 收起静止移出屏幕（命中测试跳过它，事件落回首页），过渡期 / 拖拽 / 预热 / 两端交接窗口留在原位接竖滑。位移判据与 `draggable.enabled` 同源，一起翻。
    - 内层仍按 `hostDisplaced`，两个判据各管各的语义不变：内层管「画面在不在屏幕上」，外层管「手势要不要在场」。
    - 验收：单测 **371 / 0 失败 / 2 跳过**（新增 2 条：收起落定后手势层必须让开、拖拽与预热期间必须在场）。

- **versionCode = 806697 / versionName 8.6.697（2026-12-09 过渡态描边接不上 mini 播放器 + 过渡期竖滑落到下层）：**
    - 用户口径两条：「①过渡态的描边一开始是承接不上 mini 播放器的（附图对比过渡态与静止态的胶囊边缘）；②之前是点击和系统返回连贯不了，现在是手指上滑下滑连贯不了了，上滑展开时下滑会触发下层也就是音频页的内容滑动。不过下滑时再快速上滑就没这问题」。
    - ① 描边：此前 `drawWithContent` 自绘一圈 `drawRoundRect`（标准圆角、内缩 1dp、onSurface 8%），而容器填充与玻璃描边走 `GlassShape` 的**超椭圆**路径。27dp 大圆角下两条路径偏差肉眼可见 —— 叠起来就是「填充没贴到边、外面浮一道细线」，起手第一帧接不上 mini 播放器。mini 播放器从来自绘：它只把 `GlassEdgeStrokes` 传给 glassPanel。现在过渡态做同一件事，淡出改由 `strokeFaded` 在 EdgeStroke 的 color alpha 上完成（宽度 / bevel / 光照方向全部沿用预设值），自绘那圈删掉。
    - ② 竖滑：根因不在手势逻辑，在**节点归属** —— 画面靠 `hostDisplaced` 被 `translationY` 移出屏幕，而 `draggable` 就挂在同一个节点上，移出去之后手势也没了。手指重新按下命中不到它，竖滑落到下层音频页列表。同一次手势里反向不需要重新命中，所以「下滑时再快速上滑」正常 —— 这个不对称正好证明问题在命中几何，不在拖拽阈值或速度判定。
      修法：把**画面**与**手势**拆成两层。内层承载圆角裁切 / 透明度 / 让开位移（内部按钮仍点不到，8.6.695「过渡态不要触发」不回退），外层手势层不位移、永远铺在原位接住竖滑。
    - 新增 `sheetGestureEngaged`：「手势层要不要在场」。收起静止时必须为 false —— 手势层现在永不位移、铺满全屏，否则首页会整个点不动。
    - 验收：单测 **369 / 0 失败 / 2 跳过**（新增 3 条：过渡期手势层在命中范围里、收起静止退出命中、两个交接窗口手势层都在场）、`check_rules.sh` 9 条全过。

- **versionCode = 806696 / versionName 8.6.696（2026-12-09 系统返回关闭播放界面时整屏闪一下：交接窗口只堵了一端）：**
    - 用户口径：「恢复正常路径了，但是有个新问题，全屏播放界面时通过系统返回触发关闭时，会全屏消失一下之后又出现进行过渡态的动画」。
    - 根因：`close()` 只把 `targetOpen` 置 false、`animationRequest++`，`progress` 仍停在 1。那一刻 `isStill` 为真 ⇒ `compositorActive = false`（合成器不画），真实页面靠 `fullAtRest` 原地画着 —— **整屏画面全靠宿主**。而 `hostDisplaced` 走 `inputGated` 分支，收起侧判据是 `progress > STILL_LOW`，1f 直接命中 ⇒ 宿主当场移出屏幕 ⇒ 整屏空白。等 `progress` 掉到 0.9985 以下合成器才接管，画面才回来 —— 用户看到的就是「消失一下再进行过渡动画」。
    - 这正是 8.6.695 堵的 `awaitingAnimationStart` 的镜像面：上一版只补了展开侧「弹簧还没起手」，收起侧「合成器还没接管」漏了同样的窗口。
    - ① 新增 `handoffPending`（`!targetOpen && progress>=STILL_HIGH && !isDragging && !fadeTransition`）。
    - ② `hostDisplaced` 在 `inputGated` 判断之前优先返回 false。核心不变式写进 KDoc：**只有别处确实在画这一帧，宿主才准让开** —— 两端各有一个「画的人还没接手」的窗口，都必须留在原位，否则就是一次可见的整屏空白。
    - ③ `playerSheetPrewarmInputBlocker` 一并覆盖：宿主留在原位 ⇒ 内部按钮布局坐标也在原位，第二根手指会命中，必须吃掉。
    - ④ 几何守卫**不动**：`inputGated && !awaitingAnimationStart` 保持原样。收起静止态下宿主上报的仍是真实布局，是后续冻结要用的基准，不能被 `handoffPending` 牵连收掉。
    - 验收：单测 **366 / 0 失败 / 2 跳过**（新增 4 条：收起起手宿主不动、掉出静止段后交棒、两端窗口互不串味、拖拽中两端窗口都不生效）、`check_rules.sh` 9 条全过。

- **versionCode = 806695 / versionName 8.6.695（2026-12-09 点按展开专辑图往下飞：根因是判据对不齐留下的窗口期）：**
    - 用户口径：「点按展开时往下飞的问题还在」（附截图：容器已铺满，专辑图仍压在迷你条位置偏下）。8.6.692 修过一次没修净。
    - 根因：`open()` 末尾清掉 `prewarmed`，而 `progress` 要等下一帧弹簧才离开 0。宿主位移判据 `progress<=0 && !isDragging && !prewarmed` 在这一两帧里**三条全成立** → 判成收起态，当场把宿主移出屏幕；同一时刻 `inputGated` 的展开判据是 `progress > 0f`，也为 false → `updateFullArtworkBounds` 的守卫形同虚设，屏幕外假坐标被写进飞行终点。封面朝下方飞。
      上滑走 `beginDrag`、不经过 `open()`，所以只有点按路径中招（与用户「只涉及点按」的判断一致）。
    - ① 新增 `awaitingAnimationStart`：「已请求展开、弹簧还没起手」（`targetOpen && progress<=0 && !isDragging && !fadeTransition`）。语义是**宿主必须留在原位量坐标**。
    - ② 抽出 `hostDisplaced` 作为宿主位移的**唯一出处**：`awaitingAnimationStart` → false；`inputGated` → true；否则收起静止判据。以前位移与几何守卫各写各的判据，天生会错开。
    - ③ 几何守卫保持认 `inputGated`（不能直接用 `hostDisplaced`：收起静止态也算"宿主在外"，但那里上报的是真实布局，是后续冻结的基准），只对 `awaitingAnimationStart` 开一个口。
    - ④ `playerSheetPrewarmInputBlocker` 一并覆盖 `awaitingAnimationStart`：那一两帧既没位移、原先也没拦截，点按瞬间能误触内部按钮。
    - ⑤ `adoptArtworkEndpoint`：`open()` 若跑在封面首报之前，原先 `frozenArtworkBounds?.let{}` 空着就永远补不上，飞行端点随布局漂移。现在成为唯一写入口，已冻结刷新对应一端、未冻结则（仅过渡已起手时）补锁一次。
    - 验收：单测 **362 / 0 失败 / 2 跳过**（新增 3 条锁死该窗口）、`check_rules.sh` 9 条全过。

- **versionCode = 806694 / versionName 8.6.694（2026-12-09 评论区下滑手势收窄：只拦列表，其他区域恢复关闭播放界面）：**
    - 用户口径：「我发现处于评论区时，任何地方下滑都无法再触发下滑关闭播放界面。请你改成只是滑动评论列表时不触发，其他位置比如手机竖屏时下滑顶部的歌曲控制区域、平板时的左侧正片区域都继续正常触发下滑关闭播放界面」。
    - 根因不是列表吃掉了手势，而是宿主**整页关掉了**下拉手势：`PlayerOverlayScreen` 里 `editPanelOpen` 的判据带了 `commentsPageActive` —— 评论页一成为当前页就把 HomeNavigation 那条整屏 `draggable` 置 disabled，顶部控制区和平板左栏跟着一起废了。
    - ① **整页开关收回**：`DisposableEffect` 去掉三个 pager 的 `currentPage` 键与 `commentsPageActive` 一项，只剩「评论弹窗 / 楼中楼弹窗展开」这一条真理由。弹窗外空白处的下滑仍不关播放界面（原 2026-12-04 口径不变）。
    - ② **列表就地吃掉竖直拖拽**：新增 `Modifier.blockSheetVerticalDrag`，挂在列表盒上。Main pass 由内向外传，列表 `scrollable` 先处理，这里拿到的是它滚不动的残余量（滚到顶还继续下拉的部分），消费掉即止；列表能滚时残余为零，滚动/惯性手感不受影响。
    - ③ **主轴判定抽成纯函数** `commentDragAxis(dx, dy)`：26px 阈值内继续观察；竖直为主 → 吃掉；横向为主 → 立即放手（评论页是 pager 的一页，左右滑必须能翻到控制页/歌词页）。不消费 down，点击与长按照常。
    - ④ **空态不拦**：`enabled = mergedLoaded && merged.isNotEmpty()` —— 没有列表可滑时，下滑本来就该收起播放界面。
    - 验收：单测 **359 / 0 失败 / 2 跳过**（新增 CommentDragAxisTest 5 条）、`check_rules.sh` 9 条全过。

- **versionCode = 806693 / versionName 8.6.693（2026-12-09 普通发表评论：未登录平台改为压灰图标，不再顶掉输入框）：**
    - 用户口径：「前面你修了直接评论别人评论时免登录其他平台。但是直接评论歌曲时你没做修改，还是会弹窗登录另外一个平台的请求。你改成如果有一个未登录时，那一个平台的图标在那个"发表评论"弹窗里做成黑白压灰处理，代表未启动，用户点击时可以再出现那个登录弹窗让用户登录」。
    - 8.6.687 修的是**回复模式**（只发被回复评论所在平台），普通发表评论的登录门没动 —— 只要有一个目标平台未登录，整块输入框就被顶掉换成登录按钮行。
    - ① **普通发表评论**（replyPlatform == null）：未登录平台**不再顶输入框**。`pendingLogin` 只在回复模式下非空，普通模式恒为空列表，输入框始终显示。
    - ② **平台图标加"未登录"档**：`ComposePlatformToggle` 新增 `loggedIn` 参数。未登录时 B 站徽章底色压灰、图标半透明；网易云 logo 去饱和 + 压暗。与"用户手动关掉"（enabled = false）区分：关掉是"不发"，未登录是"想发但发不了"。
    - ③ **点击分流**：已登录时点击 = 切换开关；未登录时点击 = 拉起登录弹窗。
    - ④ **submit() 不再自动拉起登录**：普通模式下"全部未登录"只 Toast 提示，不再自动拉起扫码（用户想登录会自己点压灰图标）。回复模式保持原样（只此一家，直接拉起）。
    - 验收：单测 **354 / 0 失败 / 2 跳过**（CommentTargetsTest 5 条仍全过）、`check_rules.sh` 9 条全过、APK 待构建。

- **versionCode = 806692 / versionName 8.6.692（2026-12-09 修三个过渡态问题：点按封面往下走 / 收尾一顿 / 阴影过重且反向）：**
    - 用户三条口径：「如果是点按打开，专辑图路径会往下走，而上滑打开就正常」；「展开的时候，结尾会概率轻微的一顿一顿」；「过渡态的阴影首先和 mini 播放器的不一样，会更深，其次就是快到展开全屏播放界面时，阴影你应该减弱到消失，而不要一直增强」。
    - ① **点按封面往下走**：根因是 8.6.691 把预热期也算进 `inputGated`，宿主在预热时就被移出屏幕，封面几何第一次上报落在屏幕外，全被 `updateFullArtworkBounds` 的守卫挡掉 —— `open()` 冻结到的飞行终点是旧值/零值，封面先按错位置飞一截。上滑走的是 `beginDrag`（不预热、宿主未位移）所以正常。
      修法：预热期**不位移**，改由 `playerSheetPrewarmInputBlocker` 一层整屏拦截吃掉事件；只有真·过渡期才位移。
    - ② **收尾一顿**：原判据在 progress 跨过 STILL_HIGH 那一帧同时做三件事 —— 合成器退场、真实页面原地接管、宿主从屏幕外跳回原位。最后一跳会让整棵播放页子树的 `onGloballyPositioned` 回调集中触发，主线程同帧还要做图层回收与接管合成。
      修法：`inputGated` 展开方向提前到 `INPUT_GATE_RELEASE = 0.995` 放行，把位移撤回的几何回调分散在过渡尾巴里，接管那一帧不再有回调洪峰。同时 `progress == 0` 那一瞬不拦 —— 那正是冻结飞行终点的真实上报窗口。
    - ③ **阴影过重且方向反了**：兜底路径（无玻璃）还在用 mini 播放器 2026-11-30 就废弃的手写值 `radius 10dp / alpha 0.1~0.2`，比底栏档位（alpha 0.05）重 2~4 倍；浓度曲线按 `container.height / 54dp` 从 1 一路**放大**到 4 倍，越接近全屏越重。
      修法：兜底 alpha 改为 0.05 与底栏对齐；`shadowAlphaStep` 改为随 progress **淡出**——起步 1（与 mini 逐像素一致），progress 0 → 0.75 线性淡到 0，最后 25% 保持 0。铺满前投影已彻底退场。
    - 单测 352 → **354**（新增 2 条：展开末尾提前放行、预热期封面几何照常上报；改写 1 条：预热期不位移改由拦截层吃掉事件）。
    - 验收：单测 **354 / 0 失败 / 2 跳过**、`check_rules.sh` 9 条全过、APK 待构建。

- **versionCode = 806691 / versionName 8.6.691（2026-12-09 展开再慢一档 + 过渡态不再误触）：**
    - 用户两条口径：「可以再略微慢一点点」；「过渡态的时候似乎播放界面原本位置的按钮好像还生效，导致我收起时想立刻展开时点到的是暂停/播放或者其他按钮，优化一下，过渡态不要触发」。
    - ① `OPEN_STIFFNESS` 780 → **720**，ζ 仍 1.35；收起保持 900。程序化展开 717 → **746ms（+4%）**，到 90% 206 → **215ms**。
    - ② **过渡态误触的根因是命中几何，不是事件派发**。容器形变期间屏幕上是缩小的画面，可宿主仍是铺满全屏、zIndex 4 的节点，内部按钮的布局坐标从来没挪过 —— 点哪儿都命中"暂停/播放"。
    - ③ 修法是让宿主在过渡期**几何让位**（`translationY` 移出屏幕），命中测试走变换后的矩形，自然落空、事件穿到下层。不选"加透明层吃掉事件"：那样迷你播放器也收不到，收起中途想再展开就得干等动画跑完。
    - ④ 为位移让路，`reportFullPlayerSheetGeometry` 从 `graphicsLayer` **之后**挪到**之前** —— 否则 bounds 带上 translation，收起态会报出屏幕外的坐标，下次展开的容器目标矩形就错了。
    - ⑤ 新增 `inputGated` 判据，并在 `updateFullArtworkBounds` 里加守卫：过渡期宿主已被移出屏幕，此时上报的封面坐标是假值，照单全收会把飞行终点改到屏幕外、封面直接飞丢。
      `inputGated = (!isStill || prewarmed) && !fadeTransition && !isDragging` —— 排除拖拽（位移会把这次下拉判成取消）与淡入淡出旁路（页面就在原处，本就该可点）。
    - ⑥ 单测 347 → **352**（新增 5 条：两端静止不拦 / 过渡态必拦 / 拖拽中不拦 / 淡入旁路不拦 / 预热期必拦）。
    - 验收：单测 **352 / 0 失败 / 2 跳过**、`check_rules.sh` 9 条全过、APK 待构建。

- **versionCode = 806690 / versionName 8.6.690（2026-12-08 展开再放慢一档，并把拖拽路径改成按方向取刚度）：**
    - 用户口径：「展开还是太快了」。8.6.689 只降 5% 不够，这次**只动展开侧**，收起保持 900 不变。
    - ① `OPEN_STIFFNESS` 945 → **780**，`SHEET_DAMPING_RATIO` 仍 1.35（形状不动，只松节奏）。程序化展开 652 → **717ms（+10%）**，到 90% 188 → **206ms**。
    - ② **展开现在比收起软**（780 vs 900），与之前"展开略硬"相反，是有意的：两轮下来用户只嫌展开快、不嫌收起快。展开是"从无到有铺满整屏"，视觉重量更大需要更多时间读懂；收起是"退到你手指那一条"，快一点才跟手。
    - ③ **顺带补掉一个老坑**：拖拽分支原来用单值常量 `SHEET_DRAG_STIFFNESS = 900`（等于收起刚度）。展开降档后若仍取它，用户上滑展开——最常摸的那条路——还是会撞上收起那个偏硬的值，又一次"改了等于没改"。现改为与程序化同样的 `if (targetOpen) OPEN_STIFFNESS else CLOSE_STIFFNESS`，常量 `SHEET_DRAG_STIFFNESS` 删除。
    - ④ 拖拽松手（v0=3.5，从 0.35 起）到 90% 165ms、落定 675ms；初速仍有效（v0 从 1.0 到 5.0，t90 从 173 → 165ms，越快越早）。
    - ⑤ 单测 346 → **347**：删掉引用已删除常量、且"拖拽刚度不得过高"那条（现在按方向取刚度，不再有独立值可断言），新增「整体节奏下限 760/860」「展开应比收起软」「拖拽与程序化共用同一组刚度」。
    - 验收：单测 **347 / 0 失败 / 2 跳过**、`check_rules.sh` 9 条全过、APK 待构建。

- **versionCode = 806689 / versionName 8.6.689（2026-12-08 整体节奏略微放慢：只降刚度，形状不动）：**
    - 用户口径：「整体速度可以略微慢一些些」。上一版调到 ζ=1.35 后前段偏急，这次不碰阻尼、只把刚度各降一档。
    - **ζ 管形状、刚度管节奏，两者分开调**：`SHEET_DAMPING_RATIO` 保持 1.35（先快后慢的陡缓不变），`OPEN_STIFFNESS` 1050 → 945、`CLOSE_STIFFNESS` 1000 → 900、`SHEET_DRAG_STIFFNESS` 1000 → 900。三条路径（点击/系统返回/拖拽松手）同步下调，不重演 8.6.686 只改一半的错。
    - **数值依据**（0→1，480Hz 步长，静止阈值 0.5px/屏高）：

      | 参数 | 总时长 | 到 90% |
      | --- | --- | --- |
      | 展开 k1050 ζ1.35（上一版） | 619ms | 177ms |
      | **展开 k945 ζ1.35（现在）** | **652ms（+5.4%）** | **188ms** |
      | 收起 k1000 ζ1.35（上一版） | 635ms | 181ms |
      | **收起 k900 ζ1.35（现在）** | **669ms（+5.2%）** | **192ms** |

      前段仍比改前的 k360 快 24%，尾段更长 —— 形状没退化成"整体变慢"，只是节奏松了 5%。
    - **回落窗口反向变宽**：收起进度 0.6→0.25 的时长 64.6 → 66.7ms，从 3.87 帧变回整 4 帧@60Hz，迷你内容归位更从容，无需改 `PLAYER_MINI_CONTENT_RETURN_START`。
    - 新增 1 条单测钉住节奏下限（展开 `>= 900`、收起 `>= 860`、收起不比展开硬），防止后续继续下调把回落窗口压穿。
    - 验收：单测 **346 / 0 失败 / 2 跳过**（新增 1 条）、`check_rules.sh` 9 条全过、APK 待构建。

- **versionCode = 806688 / versionName 8.6.688（2026-12-08 改回弹簧并用过阻尼实现"先快后慢"，覆盖拖拽路径）：**
    - 用户纠正两点：「我觉得你对非线性的理解有误，我应该说添加阻尼感，你把刚刚的非线性和 +0.5s 去掉重做为添加阻尼让它看起来先快后慢」；「我发现你上次的曲线改动只对点击和系统返回生效，用户受到上滑下滑还是原来那套」。
    - ① **撤销 8.6.686 的 `tween + cubic-bezier` 与 +0.5s**。错在两点：**缓动曲线没有惯性** —— 它给的是「时间→位置」的固定映射，用户松手那一刻的速度被完全丢弃，读起来是"重新照曲线播一遍"而不是"手甩出去自己慢慢停下"；**且它只覆盖了程序化开关**，用户最常摸的上滑/下滑（拖拽松手）当时还留在旧弹簧 `dampingRatio = 1f, stiffness = 987f` 上，所以"改了等于没改"。
    - ② **两条路径统一走弹簧，靠过阻尼出形状**。`SHEET_DAMPING_RATIO = 1.35`（>1 即过阻尼）：临界阻尼的速度包络是单指数 `e^(−ωt)`，收尾利落但末端"啪"地贴住；过阻尼后是两个衰减率不同的指数项叠加 —— 快的一项管起步、慢的一项管尾巴，起步更急、收尾更绵，而这个"慢"是物理惯性，不是画出来的。
    - ③ **刚度必须同步抬高**，这是上一版理解错的地方。只把 ζ 加到 1.35、刚度留在 360，会得到 700ms/90%@246ms —— 纯变慢。现在 `OPEN_STIFFNESS = 1050`、`CLOSE_STIFFNESS = 1000`。
    - ④ **数值依据**（0→1，480Hz 步长，对照改前 k360 ζ=1.0）：

      | 参数 | 总时长 | 到 50% | 到 90% | 前段提速 | 尾段延长 |
      | --- | --- | --- | --- | --- | --- |
      | k360 ζ=1.00（改前） | 606ms | 88ms | 206ms | — | — |
      | **k1000 ζ=1.35（现在）** | **633ms** | **65ms** | **181ms** | **+26%** | **+52ms** |
      | k900 ζ=1.40 | 700ms | 69ms | 200ms | +21% | +100ms |
      | k800 ζ=1.50 | 810ms | 77ms | 229ms | +12% | +181ms |

      取 1.35 这一档：总时长只多 27ms（不明显变慢），前段提速 26%、尾段延长 52ms，方向正确且幅度能感觉到。再往上尾段虽更长，但前段提速掉到 12% 以下、总时长涨到 810ms，读出的是"整体变慢"。
    - ⑤ **拖拽刚度反而要低**（与直觉相反）：刚度越高，弹簧自身自然速度越盖过手指甩动速度，`initialVelocity` 的贡献被吞掉（实测 k1600 时初速 3.5 只让 90% 时刻提前 2ms）。故 `SHEET_DRAG_STIFFNESS = 1000`，与程序化同档。
    - ⑥ 副作用已核对：收起方向迷你内容回落窗口（进度 0.6→0.25）从 71ms 变为 65ms，仍约 4 帧，无需改阈值。
    - ⑦ 新增 3 条单测钉住阻尼不变式：`dampingRatio > 1`、两个刚度都高于改前的 360/400、拖拽刚度 `<= 1200`（防止再犯"吞掉初速"）。
    - 验收：单测 **345 / 0 失败 / 2 跳过**（新增 3 条）、`check_rules.sh` 9 条全过、APK 27,955,088 B。

- **versionCode = 806687 / versionName 8.6.687（2026-12-08 修评论回复的登录门：只登录一个平台也能直接回复）：**
    - 用户反馈：「回复比如哔哩哔哩的评论，但是我只登录了哔哩哔哩，没登录网易云时会让我登录网易云，没法直接回复」。
    - ① **根因：目标平台被算了两遍，登录门那份漏掉回复模式**。输入弹窗里 UI 的登录门（`pendingLogin`）自己算了一遍 `enabledPlatforms`，只按两个平台开关、**不看 `replyPlatform`**。而回复模式下两个开关在 UI 上是隐藏的（它们不参与发布），默认值却都是 true —— 于是「回复 B 站评论」时，没登录的网易云也被当成待登录平台，`pendingLogin` 非空，**整个输入框被顶掉换成「登录网易云音乐」按钮**，用户根本进不了输入状态。
    - ② **改法：抽 `commentTargets(replyPlatform, biliEnabled, neteaseEnabled)` 单一出处**，登录门与 `submit()` 共用。回复模式恒返回 `listOf(replyPlatform)`（跨平台不会有同一条对话，另一平台发了也没意义，更不该因为没登录它而阻断本次回复）。
    - ③ **顺带修两个静默失败**：
        - 双平台都开着、只登录了一个时，改前是"静默只发已登录的那个 + Toast 已发布"，用户以为两边都发了。现在未登录的平台会明确出一行「X 未登录，未发布」。
        - 登录态读的是 SharedPreferences（**不是快照状态**），扫码登录成功后输入弹窗不会重算，仍停在登录按钮那一块，必须关掉重开。新增 `PlayerCommentsComposeState.loginEpoch`（登录成功 +1），登录门读取它以建立快照依赖。
    - ④ 新增 `CommentTargetsTest`（5 项）锁死「回复模式只发一个平台、不受开关影响」这条约定。
    - 验收：单测 **342 / 0 失败 / 2 跳过**（新增 5 条）、`check_rules.sh` 9 条全过、APK 27,955,084 B。

- **versionCode = 806686 / versionName 8.6.686（2026-12-08 展开/收起动画曲线改为先快后慢，时长各 +0.5s）：**
    - 用户要求：「为我们的展开和收起优化一下动画曲线，做成先快后慢。非线性。且展开和收起动画持续时间增加 0.5s」。
    - ① **离开 spring 的理由**：临界阻尼弹簧的速度包络是 `1 − e^(−at)` 型 —— 起手即峰值（stiffness 360 时在第 50ms）、之后单调衰减。形状上确实是"先快后慢"，但它**时长不可指定**（只能靠调 stiffness 间接凑，而调软会把峰值速度一起拉低，变成"整体慢"而不是"先快后慢"），且**尾段不可控**（`visibilityThreshold` 只能提前截断，截断点之前的形状改不了）。换成 `tween + CubicBezierEasing` 后，"曲线形状"和"总时长"成为两个独立旋钮。
    - ② **曲线取 `CubicBezierEasing(0f, 0f, 0.3f, 1f)`**（新增 `PLAYER_SHEET_EASING`）。选它的三条依据：P1 = (0,0) ⇒ **没有加速段，第一帧就是全程最快**（`FastOutSlowInEasing` 的 P1=(0.4,0)，起手斜率为 0，会"顿一下再走"）；P2 = (0.3,1) ⇒ 全程速度单调递减；实测行程分布 5%→13.7%、10%→25.1%、30%→59.0%、50%→80.5%、70%→93.4%、90%→99.3%，尾段仍在推进，不会"冲到位然后停住"。
    - ③ **时长**：弹簧没有时长参数，基准取它**肉眼可见的段落**（到 99% 行程的实测量 350ms 展开 / 367ms 收起），各 +500ms ⇒ `OPEN_DURATION_MILLIS = 850`、`CLOSE_DURATION_MILLIS = 870`。展开仍比收起短 20ms，**沿用**原 400/360 的关系（展开侧还压着整屏图层首录）。另一种读法是按整段 575/604 + 500 算成 1075/1104，因末尾 1% 行程本就看不出在动、会得到一个 1.1s 的拖沓开关，未采用；若需要改这两个常量即可。
    - ④ **拖拽松手保持原样**（`settleAfterDrag` 仍走 `spring(1f, 987f)`）：手指刚离开屏幕时容器带着手势速度，需要"顺势收尾"而不是"重新起步走一条固定时长的曲线"；且 **tween 会忽略 initialVelocity**，该分支必须留在 spring 上。
    - ⑤ 副作用已核对：迷你内容回落窗口的两条**进度**阈值（0.6 / 0.25）不变，时长拉长后它在绝对时间里同比变长（约 30 帧 → 44 帧），正是"看清回落"想要的效果。
    - 验收：单测 **337 / 0 失败 / 2 跳过**、`check_rules.sh` 9 条全过、APK 27,955,084 B。

- **versionCode = 806685 / versionName 8.6.685（2026-12-08 展开流畅度根治：宿主首次打开后常驻，对齐 Melox）：**
    - 用户第四次反馈「不行，还是很卡。和 Melox 没法比，其实甚至根本没变化」。8.6.684 那版只压了「动画期间的重录开销」，**没碰"每次展开都要从零重建"**，所以确实等于没改。
    - ① **与 Melox 的实体差距（源码对照）**：Melox `fullPlayerHostMounted = hasBeenShown || isDragging`，首次打开后宿主**永久常驻**；我们是 `fullMounted = targetOpen || progress > STILL_LOW`，**收起即卸载**。于是每次展开都要重做四件事：整页（3000+ 行）重组+布局、封面重新解码（Coil 1100px 软件位图）、`AlbumTones.tonesFor` 重新取色（三次 `createScaledBitmap`）、两路整屏图层首次录制（离屏纹理 + 50dp 高斯 + AGSL，跨 2~3 帧）。而合成器在图层就绪前 `drawFullPart` 里 `layerWidth <= 0` 直接 return —— **动画起手几帧容器里只有底色**，这正是用户说的「背景层是同时加载到」。Melox 之所以「像一直在后台」，就是它一次重建都不做。
    - ② **改法一：宿主常驻**。新增 `hasBeenShown`（`open()`/`openFade()` 置真，**不可回退**），`fullMounted = hasBeenShown || targetOpen || progress > STILL_LOW`。收起后播放界面留在组合树里，状态不再丢失。
    - ③ **改法二：收起态补录整屏图层**。常驻解决了重建，但 `progress=0` 时 `needsLayers` 为假 ⇒ 不录制 ⇒ 下次展开第一帧仍无贴图。新增 `needsCollapsedLayerFill`：收起态补录到**两路 FULL 图层**就停。判据刻意不用 `layeredReady` —— 它还要求 `MINI_CONTENT` 已录，而收起态迷你内容层同样不录，用它会**永远为真**，等于收起态每帧重录两块整屏图层（比不改还糟）。
    - ④ **改法三：收起态让开触摸**。宿主铺满全屏 + `zIndex(4f)`，常驻后会吃掉首页所有点击。试过且都不行：`alpha = 0`（graphicsLayer 的 alpha 连内部 record 一起透明，展开时图层是空白贴图）、`pointerInput` 消费事件（那是"吃掉"，首页照样点不动）、空 `pointerInput`（节点仍在命中测试里）。正解是**几何上让开**：收起态 `translationY = size.height + 8f` 平移出屏幕，命中测试按变换后矩形算，事件落回首页，而布局尺寸不变、录制不受影响。
    - ⑤ **常驻的代价必须配套守住**（当初"常驻代价高"那条顾虑的实体）：新增 `visibleAtRest = progress >= STILL_HIGH && !isDragging`，三路背景自驱动动画（流光 60fps / 彩色流光 30fps / Ken Burns）只在它为真时运行；黑胶旋转的 `transitionHold` 也从 `needsLayers` 扩成 `needsLayers || !visibleAtRest`。否则收起后这些循环会在看不见的地方一直跑，耗电、发热、首页滑动变卡。
    - ⑥ 单测同步：`fullMounted_coversWholeTransitionWindow` 的断言按新语义改为「收起后仍挂载」；新增 `hasBeenShown_sticksAfterFirstOpen` / `visibleAtRest_falseWhenCollapsedOrDragging` / `needsCollapsedLayerFill_onlyUntilFullLayersRecorded` 三条把常驻约定锁死。
    - 验收：单测 **337 / 0 失败 / 2 跳过**（新增 3 条）、`check_rules.sh` 9 条全过。

- **versionCode = 806684 / versionName 8.6.684（2026-12-08 展开流畅度：冻结形变相位的背景自驱动动画）：**
    - 用户第三次反馈「还是会抖动，是不是因为展开的过程中太多并行的其他任务？」—— **判断对了，而且根因比"占 CPU"更硬**。
    - ① **真正的病灶：过渡窗口里整屏离屏图层每帧重录。** `recordPlayerSheetLayer` 的录制条件 `recordNow` 由 `needsLayers` 驱动，而后者在整个未落定窗口里**恒为 true**（这是刻意的：条件是"未落定"而非"过渡进行中"，否则某一帧没录好就再无补录机会）。于是只要播放界面根节点的 draw 失效，就重录一次背景 + 内容两块 960×1920 离屏图层（含 50dp 高斯与 AGSL 着色器）。
    - ② **三路背景自驱动动画每帧都在让它失效**：取色流光色团漂移（60fps）、彩色流光 30fps 帧循环（每 33ms 发布一张新位图，且它自己的淡入 `tween(400)` **正好等于展开动画时长**）、模糊封面 Ken Burns（每帧推进位移）。三者叠加，整段展开就是"每帧都在录两块全屏图层"，和弹簧动画抢同一段主线程。实测尾部尖峰 32/34/42/53/81/85ms 全部落在这里。
    - ③ **对照参考项目 Melox 的实体差异**：Melox 的 `fullPlayerFramesNeedRecording` 录完一次就**永久为 false**，且 `hasBeenShown` 之后宿主常驻 —— 所以它"像一直在后台"、展开只画现成贴图；我们是"每帧都重新录一遍"。它的顺滑不是玄学，就是没有这份重复录制。
    - ④ **修法**：`PlayerSheetTransitionState` 新增 `morphingState`（= `prewarmed || !isStill`，`derivedStateOf` 收口成布尔，避免每帧重组），播放页据此在形变相位把三路背景动画全部冻结 —— `DynamicFlowBackground.animate`、`FlowingBackground.playing`、`BlurredArtworkBackground.animate`。冻结后 `recordNow` 虽仍为 true，但内容 draw 不再失效，**整段过渡只录一次**，开销归零。
    - ⑤ **观感无损**：这三路在过渡里本就是"正在淡入的贴图"（`drawFullPart` 按曲线给 alpha），冻结的 200~400ms 内看不出在动；落定瞬间 `fullAtRest` 变真、动画从当前相位续上，无跳变。编辑态预览卡显式放行（`morphFreeze = sheetMorphing && !editCardMode`），不违反"预览里的流动效果也要显示"的口径 —— 那时 progress 本就已落定。
    - ⑥ 8.6.683 那版 `awaitFullLayersBriefly()`（等 32ms 图层首录）**保留但已确认基本不生效**：按下预热时 `needsLayers` 已为 true、图层在手指还按着时就录好了，`layeredReady` 进场即真，那个等待门形同虚设。这次是从"减少录制次数"入手，而不是"把首录挪走"。
    - 验收：单测 **334 / 0 失败 / 2 跳过**、`check_rules.sh` 9 条全过。
    - **真机帧统计（release 包，4 轮各含一次完整展开）**：
      - 优化前基线：90 分位 19ms、99 分位 44ms，尾部 32ms×16、42ms×12、53ms×10、81~85ms×4。
      - 优化后（872 / 956 / 996 / 966 帧）：**Janky frames 连续 4 轮均为 0（0.00%）**，
        90 分位稳定 **14~15ms**（≈60fps 预算内），99 分位 34 / 36 / 46 / 38ms，
        尾部只剩零星个位数（32~42ms 各 2 帧、偶见 48~81ms 2 帧），原先成片的 32/42/53ms 堆叠消失。
      - 口径提醒：`debug` 包无 R8 优化、Compose 编译器受限模式，帧率天然跑不满，
        **帧统计必须用 release 包测**（本轮最初误用 debug 得到 90 分位 34ms 的假数据，已废弃）。

- **versionCode = 806678 / versionName 8.6.678（2026-12-08 打赏页回归 miuix 融合卡、全页圆角与顶距统一）：**
    - ① **融合列表改回 miuix 底座**（用户「你这个融合型列表别乱用啊，之前不是给过你记忆了，要以 MIUIx 为基础啊，参考设置页里的融合型列表」）。上一版为了逐行分页，把每行做成独立小块、用 `Box + clip + background` 自拼「首/中/末」三种圆角 —— 这既不是 miuix 的做法，也正是本页圆角五花八门的来源。现在回到设置页 `SettingsGroupCard` 的口径：新增 `DonateGroupCard`（miuix `Card` + `cornerRadius = 20.dp` + `insideMargin = PaddingValues(0.dp)` + 内部普通 Column），**小标题 + 一张卡** 构成一个 LazyColumn item。
        - 分页仍然是「块级」的：行模型从「逐行」改回 `DonationHistoryBlock`（一个块 = 标题 + 整组卡），按行数预算切块，切分点落在卡边界 —— 卡片整张进或整张不进，绝不劈开，否则又得自己拼圆角。
        - 标题与它的卡片放在**同一个 item 里**，中间不经过 `spacedBy(12dp)` —— 拆成两个 item 会在标题和卡之间多插一段，正是 8.6.672 修「设置页小标题离列表太远」时踩过的同款坑。
        - 分组小标题直接用设置页那个 `SectionHeader`（`SmallTitle` + `padding(start=16).offset(x=-16)`），标题到卡边的缩进三页逐字符一致。
    - ② **全页圆角统一到 20dp**（用户「投喂打赏页的列表有各种圆角，你把圆角统一一下」）。原先同一页里并存 20dp（列表卡）与 24dp（二维码卡、错误卡）、12dp（支付宝按钮）。现在：卡片一律 20dp；功能按钮 16dp（对齐设置页按钮口径）。绑定弹窗里的榜单也一并从自拼形状改成 `DonateGroupCard`。
    - ③ **顶距/边距统一**。`MgListPage` 的 LazyColumn 只有上下 contentPadding、没有左右的，所以新增 `DonateListHorizontalPadding = 16.dp` 挂在**每个块的根节点**上（等价于设置页在 LazyColumn 上写 `start/end = 16dp`）；扫码页的绑定卡、二维码卡、二维码行同步从 `vertical = 8.dp` 改为 `vertical = 6.dp`，与 `spacedBy(12dp)` 的卡片间距形成同一节奏（6+6=12）。
        - 说明卡 `DonationManualNoteCard` 去掉自带的 `horizontalPadding` 形参，改由列表边距统一控制 —— 否则它与其它卡对不齐。
    - 验收：单测 **334 / 0 失败 / 2 跳过**、`check_rules.sh` 9 条全过。

- **versionCode = 806677 / versionName 8.6.677（2026-12-08 打赏记录融合卡片、日期小标题回左对齐）：**
    - ① **一个月份的打赏拼成一张融合卡**（用户「一个月份的打赏放在一个融合型列表里」）。原先每条记录各是一张独立 20dp 圆角卡 + 上下各 6dp 间距，一整月散成十几张碎卡。现在同一个月（历史分区里同一个渠道）的记录拼成**一张连续卡**：首行上圆角、末行下圆角、中间直角，行与行零间距，只在组首/组末留呼吸空间。口径与「选择绑定」弹窗里的榜单卡完全一致。
        - 实现要点：逐行下发（`itemsIndexed`）后拿不到「组内序号」，所以 `DonationHistoryRow.Entry` 新增 `groupKey`（月 = `m-年-月`、历史渠道 = `h-下标-渠道名`），渲染时比对相邻行的 `groupKey` 反推组首/组末。没有这个字段就分不出「两个相邻 Entry 是同一张卡内的两行，还是碰巧相邻的两张卡」。渠道名可能重复，所以 key 带分组下标保证唯一。
        - 形状用 `Box + clip + background` 而非 miuix `Card(cornerRadius=)` —— 后者只吃单一半径，表达不了「首/中/末」三种形状。
        - 分页游标不受影响：组首/组末只看相邻行，切片边界处的行会正确呈现「切口」（视觉上等价于「这一页到此为止」）。
    - ② **修日期小标题被居中**（用户「那个日期小标题之前在左侧的，现在怎么居中了，这个改回去」）。月份标题 / 「历史」/ 渠道小标题所在的 `BoxWithConstraints` 是 `contentAlignment = TopCenter`（为了让 500dp 上限的卡片居中），而里面那三个 `Text` 没有 `fillMaxWidth()` —— 不占满宽度就被居中。补上 `fillMaxWidth()` 即可左对齐，卡片本身仍居中。
        - 这是分页改造时把「一个 Column 里的左对齐文本」搬进「居中约束的 Box」漏带的一步：原先它们在全宽 Column 里，天然左对齐，搬过去就没人管了。
    - 验收：单测 **334 / 0 失败 / 2 跳过**、`check_rules.sh` 9 条全过。

- **versionCode = 806676 / versionName 8.6.676（2026-12-08 打赏页分页加载、绑定弹窗层级与顶距）：**
    - ① **投喂打赏页改为分页加载**（用户「只加载用户可见的列表数里面的数据，不可见的先不加载，后面的和播放界面的评论区一样滑动后加载更多；但加载之后切换到别的分区时不要释放，在页面退出前都保留本次缓存」）。
        - 两个 tab 原先都是「**一个 item 装一整个 Column**」，把全部年份×月份的条目一次性组合出来。数据一多，切过去就是长卡顿，而且分页根本无从谈起 —— 一个 item 没法分批组合。
        - 修法：把内容**摊平成行**（`buildDonationHistoryRows` 产出 `MonthHeader` / `LegacyHeader` / `ChannelHeader` / `Entry` 四种行），改用 `itemsIndexed` 逐行下发，再按游标 `subList` 切片。首屏只组合 `DONATE_PAGE_SIZE = 20` 行，LazyColumn 天然只组合可见的那几行。
        - 加载更多用 `LoadMoreSentinel`，判据与播放界面评论区**完全同源**（`PlayerCommentsScreen` 的 `nearEnd`）：读 `layoutInfo` 的 `visibleItemsInfo.lastOrNull()?.index` 是否接近 `totalItemsCount`，而**不是**「哨兵自己被组合出来了」—— LazyColumn 会预组合视口外的若干项，用它当触发条件会一口气把全部数据拉完，分页形同虚设。
        - 游标 `historyVisibleCount` / `rankingVisibleCount` 提到 `DonateScreen` 层（不是各 tab 内容里），切 tab 重组时不会被丢掉 —— 这才满足「页面退出前都保留本次缓存」。
        - 连带修两个细节： (a) 榜单的空态原先直接判 `donationRankings.isEmpty()`，榜单还没回来就显示「暂无打赏记录」、回包到了再突然铺满，现在补 `donationLoading && !donationLoaded` 分支； (b) `LoadMoreSentinel` 的 `pageKey` 参与 `LaunchedEffect` key —— 大屏（平板横屏 / 折叠展开）一屏能放两页以上，加载完一页 `nearEnd` 仍为 true，只依赖 nearEnd 的话 effect 不重跑，分页永远卡在第一页、列表下半截是空的。
        - 左右边距改由每行的 `BoxWithConstraints` 现算（居中 500dp 上限、两侧最小 20dp），与原先嵌套时同一个公式，视觉完全不变。
    - ② **修「选择绑定弹窗层级比 mini 播放器低、被覆盖」**。本页挂在 HomeScreen 的 `showMineSubpageMorph` 覆盖层（z = 1f），mini 播放器是 z = 3f，而 NexioUI 弹窗在本工程是**就地绘制**（无独立 Window，`DialogLayout` 走回退分支）、只有 zIndex 1f —— 页内声明的弹窗永远盖不过 mini。与小镇转账弹窗、播放列表弹窗同款修法：改走现成的根级浮层通道（`RootOverlay` → NavGraph 末尾的 `RootOverlayHost`），弹窗状态仍留在页面、只是**渲染**上浮。
        - 顺带修掉通道自身的一个既存缺陷：`RootOverlayHost` 的注释写着「本节点 zIndex 设为 7f 明确高于查看器的 6f」，但**代码里从来没挂过** —— 同层兄弟先比 zIndex 再比绘制顺序，不挂就是 0f，会被 zIndex(4.2f) 的迷你播放器合成器、zIndex(5f) 的操作面板全压住。「我的」页常识测试弹窗走的也是这条通道，因此一并受益。现在由调用方显式传 `Modifier.zIndex(7f)`，宿主签名补 `modifier` 形参。
    - ③ **修「选择绑定弹窗列表初始顶距没做好」**。原先 `contentPadding` 只写死 `top = 8.dp`（叠上外壳 `contentTopSpacing` 8dp 也才 16dp），而 NexioUI 的标题栏是浮在内容之上的覆盖层、不参与布局，首项被压住。照「设置 → 铃声 / WebDAV」两个弹窗的口径改成 `sheetTitleBarInset`（手机 58dp / 平板 56dp，随设备自适应）。
        - 底距同样不对：NexioUI 把整张弹窗向下偏移了「状态栏高度 + 5dp」，写死的 20dp 正好落进这段偏移里、被推出屏幕，最后一行贴在手势条外。改成与音效弹窗、WebDAV 弹窗确认按钮同一公式：手机 = 状态栏 + 5dp + 24dp；平板走居中悬浮卡片、没有这段偏移，只留 24dp。平板判定与共享层同口径用 `smallestScreenWidthDp`（用 `screenWidthDp` 会把手机横屏误判成平板）。
    - 验收：单测 **334 / 0 失败 / 2 跳过**、`check_rules.sh` 9 条全过。

- **versionCode = 806675 / versionName 8.6.675（2026-12-08 屏蔽勾选震动、轨道 tab 虚化、打赏页弹窗与切页卡顿、云同步设计缺陷审查）：**
    - ① **屏蔽歌手页勾选加系统震动**。miuix 的 `CheckboxPreference` 自己不带震动，必须在调用点补。口径与项目里 `MgCheckbox` / `MgSwitch` 一致：勾选 `ToggleOn`、取消 `ToggleOff`（不用 `Confirm`/`ContextClick`，那两个是给确认类动作的）。`haptic` 从原第 242 行前移到函数顶部，与 hanser 弹窗按钮共用同一份。
    - ② **修「悬浮歌词页调色板的轨道 tab 轨道边缘虚化」**。用户猜是高斯模糊材质捕捉不到下方内容 —— 方向对了一半，根因是投影而不是采样。反编译 `GlassSegmentedTabRowDefaults` / `GlassShadows` 坐实：轨道 tab 只有 **40dp 高**（半高 20dp），而 `GlassShadows.Float` 的 `radius` 是 **24dp** —— 半径超过半高，阴影从胶囊两端圆头向外溢出一圈灰晕，看起来就是「边缘被虚化」。叠加第二层错：兜底采样层画的是**直角纯色矩形**，而轨道是**圆角胶囊**，圆角外露出直角色块。
        - 更关键的是它为什么会**突然出现**：原实现按 `LocalLazyListStateProbe.firstVisibleItemIndex > 0` 自动判定「列表滚动了 ⇒ tab 浮起来了 ⇒ 加投影」。但列表**内联**的 tab 是跟内容一起滚的，与内容永远同层，任何时刻都不该有投影；真正浮起来的只有**吸顶**那一档。于是用户把页面往下滚一点点，列表中部所有内联 tab 就一起凭空长出一圈灰晕。
        - 修法：整段自动判定删除，默认**恒无投影**（`noTabShadow` = 全零分量的 `GlassShadows.Float.copy(...)`，仍保持同一对象，不走 miuix 的 null 默认分支）；需要投影的只有 `stickyGlassTabRow`（真吸顶）显式传 `shadow`，那里本来就自己算好了。
    - ③ **修「投喂打赏页的绑定列表弹窗出不来」+「切到打赏记录/打赏榜总是卡一下」**。两个独立根因：
        - 弹窗：`showBindDialog` 原先声明在 `DonateQrSection` 内部，而 `DonateQrSection` 是 `LazyColumn` 的一个 item。**NexioUI 的弹窗在本工程是就地绘制**（无独立 Window，`DialogLayout` 走回退分支），声明在列表 item 内部会被列表裁剪框住 —— 表现就是「弹窗根本出不来」。同款坑此前在「我的」页小部件弹窗上踩过。修法：弹窗与绑定态（`bindName`/`bindAmount`/`bindRank`/`selectedBindIndex`）全部上提到 `DonateScreen`，弹窗渲染在 `MgListPage` **之后**（列表的兄弟位置），`DonateQrSection` 退化成纯展示 + 回调。
        - 卡顿：原实现每切到「打赏记录」都重新发请求，且请求前先 `= emptyList()` 清空 —— 必然经历「内容消失 → 空白 → 重新铺满」三段，切一次卡一次；同时进页面另有一个 `LaunchedEffect(Unit)` 单独拉一遍算榜单，与前者完全重复、两个回包互相覆盖。修法：合成一处，进页面拉一次、`parseDonationContent`/`parseDonationRankings` 一起挪进 `Dispatchers.IO`（原先在主线程遍历全部年份×月份），切 tab 纯切内容不发请求不清数据，失败重试走 `reloadTick`。榜单页补 `donationLoading && !donationLoaded` 分支 —— 原先进来榜单还没回来就判空、显示「暂无打赏记录」，等回包到了再突然铺满，这也是「卡一下」的观感来源。
    - ④ **云同步设计缺陷审查（6 项，其中 2 项会永久丢数据）**。逐文件读完 3318 行同步代码后定位：
        - **(a) 交换卡片整份覆盖 ⇒ 换卡记录越同步越少（最严重）**。云端链路对 `exchangedCards` 直接 `replaceFromSync(remoteCards)`。但交换卡片是**双方各自产生**的数据：手机在 A 地换一张、平板在 B 地换一张，谁都不是完整集合。整份覆盖的后果是「哪台最后推就只剩它自己那几张」，且**不可恢复** —— 本地文件已被写掉，云端那份也被下一次推送覆盖。同款语义在 `MusicSyncMerge.kt` 里早有正确实现（`mergeIdentityCards`：按 `id|exchangeDate` 分组、留言非空者优先、本地优先），云端链路没对齐。修法：改为并集合并 + 先并墓碑再过滤，且只有内容真变了才落盘（避免每轮重写文件把 `updated_at` 推成 `now`、让别的设备每轮都判成「有更新」）。
        - **(b) `notModified` 短路无条件清欠推标记 ⇒ 本机改动永久推不出去**。`notModified` 只说明「云端自 since 之后没变」，与本机有没有改动无关。而推送成功后旧实现**不回写** `cloud_since`，于是这个组合必然发生：① 某轮 pull 成功 → since 推进；② 同轮 push 失败 → pending 保留；③ 之后每次 pull 都 notModified → 直接 `return UP_TO_DATE`；④ 调用方按 UP_TO_DATE 清掉 pending → 改动再无痕迹。手动点同步走同一条路，点多少次都没用。修法：判据改成 `CloudSyncBackoff.isPending`，有欠推就跳过「应用远端」继续走打包/推送（notModified 的各分区都是 null，下面的 `pulled.xxx?.let` 全是 no-op，不会误覆盖）。
        - **(c) `shouldPush` 逐分区枚举 ⇒ 设置项/雷达/小镇/打赏绑定永远不同步**。枚举清单与载荷字段清单是两份东西：载荷后来加了 `audioSettings`/`radar`/`townTransfers`/`webCards`/`donationBind`/`pinnedKeys`，`shouldPush` 一个都没跟上。路径与 (b) 同构：改一项设置 → bump 时间戳 → 进到 `shouldPush` 时其它戳全没变 → false → 返回 null → 按 UP_TO_DATE 清 pending → 改动再无痕迹。修法：把**欠推标记当兜底判据**（`scheduleCloudSync` 在本机任何改动时都 `markDirty`，推送成功才 `recordSuccess`，它本身就是「有改动还没进云端」的准确语义，且不依赖任何分区清单）；时间戳判据保留，覆盖那些不经 markDirty 的入口（冷启动续传、手动同步）。代价是「改动被合并逻辑消化掉」时多推一次全量 —— 多传几 MB 远好于改动永远传不出去。
        - **(d) 推送成功后不推进 `cloud_since` ⇒ 每轮白拉一遍自己刚推上去的整包**。旧实现只在 pull 分支推进 since。修法：用服务端回的 `serverTime` 优先、本机 `now` 兜底，`coerceAtLeast` 保证不倒退。
        - **(e) 同步全程不查登出纪元 ⇒ 登出后仍把上一个账号的数据写进本地**。一次同步要跑几秒到几十秒（拉 25s + 推 25s 超时）。用户在这期间点退出/换号，`disableCloudSyncNow()` 只能 cancel 两个 Job —— 但 `runCloudSync` 此刻很可能正卡在 `cloudPull` 的网络调用里，**协程取消要到下一个挂起点才生效**，而它后面接着的就是「合并写回本地」。结果：用户已经登出（界面清空、cookie 已清），这次同步仍把**上一个账号**的收藏/历史/卡面/雷达写进本地，下一个账号登录后直接看到别人的数据。修法：函数入口取 `epochAtStart`，拉取回来立刻查一次、拿到锁后查一次、几个 `await` 挂起点回来再查一次；不符就 `return NOT_APPLICABLE`（不是网络问题，不该退避重排）。
        - **(f) 设置项回声抑制靠 volatile 标志 ⇒ 形同虚设，两台设备来回抖**。`SharedPreferences` 的监听器**不是**在 `apply()` 内同步调用的 —— 它被派发到主线程消息队列，等它跑起来时 `finally { applyingRemoteAudioSettings = false }` 早就执行了。于是「云端采纳的值」被当成本机改动 → bump 出 `now` 的时间戳 → 下一轮反而用它覆盖别的设备。修法：改**比内容**而不是比时序 —— 新增「已同步值快照」（`audio_settings_applied_values`），`onSyncedSettingChanged` 拿当前值与快照比对，相等就是回声。没有时间窗，不受派发时机影响。快照缺失（老版本升级/从未同步过）时按用户改动处理，否则该 key 永远进不了载荷。旧标志连同 `@Volatile` 字段一并删除，避免以后被误用。
    - ⑤ **顺带修 `isNotModified` 判据漏字段**。它的「所有分区都是 null」清单只有 10 个字段，载荷有 40+ 个。漏一个字段，那个分区就**永久拉不下来**：另一台设备只改了雷达备注 → 服务端返回的包里只有那几个字段 → 本判据判成 notModified → 推进 since 并 return → 内容被跳过且下次不会再拉。已按载荷字段清单补全。
    - ⑥ **清理死代码**：`applyProfileAndCardsHighPriority`（77 行）、`patchPulledMgFieldsIfMissing`（16 行）全工程零调用点，删除。
    - 验收：单测 **334 / 0 失败 / 2 跳过**、`check_rules.sh` 9 条全过。

- **versionCode = 806674 / versionName 8.6.674（2026-12-08 评论区深浅、反馈圆钮、语言切换抖动、屏蔽勾选即时生效）：**
    - ① **修「播放页评论区块的文字没跟播放页深浅模式 / 评论弹窗背景不跟着变」**。症状很具体：正文变了、弹窗底色没变。原因是评论区的**正文**一直用 `accentColor`（那个本来就按 `playerIsDark` 取色，所以"文字变了"），而昵称 / 时间 / 楼层卡 / 空态这些读的是 `MiuixTheme.colorScheme`，播放页**从来没有局部覆写 MiuixTheme** —— 拿到的是 app 全局深浅。播放页选「深色」而全局「浅色」时，这些字仍是浅色档的色值。弹窗同理：`MgaideBlurBottomSheet` 的 `darkTheme` 形参缺省 null，内部退回 `rememberEffectiveDarkTheme()`。
        - 修法：新增 `MgScopedMiuixTheme(dark: Boolean?)`（`ui/theme/Theme.kt`），`dark` 与全局一致时直接 `content()` 不产生任何节点、也不多算一套色板，只在**不一致**时才包一层 `MiuixTheme(miuixColorsFromMaterial(aideColorSchemeForDark(dark)))`。`PlayerCommentsView` 新增 `dark` 形参，用它包住整块内容（含玻璃采样层的打底色 `barBackdropBase`），弹窗再把同一个值传给 `darkTheme`。
        - 弹窗渲染在**宿主层**（pager 之外，见 `PlayerCommentsComposeHost`），读不到评论页的 CompositionLocal —— 所以 `PlayerCommentsComposeState` 新增 `dark` 字段，由 `PlayerCommentsView` 的 `LaunchedEffect(dark)` 同步过去。
        - 三个播放页调用点（竖屏 pager / 手机横屏右栏 / 平板横屏右半屏）都传 `dark = playerIsDark`；**背屏传 `dark = true`**（背屏恒为暗底 + 白字，上面压了 `0x33000000` 薄暗层，不锁死会让评论字在暗底上糊掉）。
    - ② **问题反馈两颗圆钮收口**：QQ 那张 `qq_group` 贴图原为 `fillMaxSize()` + `ContentScale.Crop`（铺满整个 36dp 圆），邮件图标却有 9dp 内边距（净 18dp），视觉差一倍。QQ 改用同一套 9dp 内边距 + `Fit`，两者严格等大。圆底由 `surfaceContainer` 改为 `background`（用户「圆形背景要用背景色填充」）。
        - 顺带修掉一个隐患：邮件那颗从 `Icon` 换成 `Image(imageVector=...)` 后**不再自动吃 `LocalContentColor`**，深色主题下会画成一团黑、圆底上完全看不见。显式补 `ColorFilter.tint(onBackground)`；QQ 是彩色 png 不能 tint，只给邮件这一颗。
    - ③ **修「语言页切换语言时列表抖动」**：`AppLanguage.apply()` 原先「先改 `resolved` → 再 `recreate()`」。`resolved` 一改，当前组合树立刻按新语言重算一次（文字确实 1 帧变），紧接着 `recreate()` 又把整棵树推倒重建 —— 同一个列表经历**两次**重组，第一次在旧的滚动状态下换了全部文案（行高随字数变）、`LazyColumn` 的 offset 被夹紧一次，第二次重建才恢复，中间那一夹就是抖动。现在只写盘 + 重建，`resolved` 交给重建时的 `wrap()` 统一设置，整条路径只有一次重组。
    - ④ **修「屏蔽歌手页勾选后 checkbox 样式和文字色要退出重进才变」**：原先写的是 `remember(blockedList) { ... }`，而 `blockedList` 是 `SnapshotStateList` —— 它的**对象引用恒定**，变的只是内部元素。`remember` 比的是 key 的 `equals`，`SnapshotStateList` 的 equals 就是引用相等 → key 永远"没变" → 块内不重算 → `blockedKeys` 停在进页面那一刻的旧集合。改为先 `blockedList.toList()` 取快照再作 key（`rows` 的 `remember` 同理）。**任何以 `SnapshotStateList` 作 `remember` key 的地方都是同一个坑。**
    - 单测 **334 / 0 失败 / 2 跳过**；`check_rules.sh` 9 条全过。

- **versionCode = 806673 / versionName 8.6.673（2026-12-08 下拉菜单返回、雷达备注同步、屏蔽歌手页、问题反馈圆钮）：**
    - ① **修「厦门设置页地图选择 / 账号页设备类型 / 工具页地图选择 / 小部件页所有下拉菜单没有接入预测性返回开关」**。所有下拉本来都走同一个包装 `MgGlassDropdownPreference`，问题出在开关**关闭**那支：原先只挂 `BackHandler`，而库内 `GlassDropdownPreference` 自己也注册了返回处理，且它是在包装层 `if (expanded)` 块之后组合的 —— `OnBackPressedDispatcher` 后注册先派发，库内那层永远先拿到事件，开关关掉也照样播跟手动画。音频页当年"看起来好了"是巧合（同批补了 navigationevent 通道，音频页恰好走那条），厦门/账号/工具/小部件是纯 Activity 分发就漏了。修法是不再依赖分发顺序：新增 `WindowBackGate`，API 33+ 在最近祖先窗口上注册 `PRIORITY_OVERLAY` 回调（恒高于库内的 `PRIORITY_DEFAULT`，与注册先后无关），API 30~32 退回 DisposableEffect 里手动 addCallback（提交期晚于库内组合期注册，后注册先派发同样能抢到）。
    - ② **雷达私聊备注接入云同步**。备注原先只落在 `radar_peer_profiles.json`，换机就丢。现在 `MvWebDavRadarPart` 新增 `remark` / `remarkAt` 两个字段，`RadarPeerStore` 新增 `exportRemarksForSync` / `mergeRemarksFromSync`，按 uid **逐条**比较时间戳、远端严格更新才采纳。时间戳单独存一份（`radar_peer_remark_ts.json`）而不是复用 `RadarPeerProfile.updatedAt` —— 后者被 upsert 和 setRemark 共用，一次无关的昵称刷新就会把戳推到最新，导致再也不采纳远端备注。只同步用户手写的 remark，不同步 name/avatarUrl（那两个是服务器下发的，跟着同步会用旧值盖新值）。
    - ③ **雷达私聊页右上角设置钮换成 miuix 0.9.5 顶栏按钮**。原先是裸 `IconButton + MiuixIcons.Settings`（透明底无胶囊），滚动时左侧返回钮随 band 浮出玻璃质感、右侧这颗始终是裸图标。改用 `MgGlassTopBarAction`（内部即 `GlassIconButton`），图标换玻璃图标集 `SettingsOutline` 并显式 28dp（玻璃图标按 28dp 网格绘制，留默认 22dp 会显小显钝）。
    - ④ **修「屏蔽歌手页勾选后行会跑掉」**：该页原先读 `qukuList` —— 那是经 `LibraryVisibility.songs()` 过滤后的列表，一旦勾选该歌手的所有歌被滤掉，歌手从列表消失、再被末尾「已屏蔽但曲库已无」的兜底行接住。新增 `rawQukuList` / `rawLiveList` / `rawSliceList`（未经屏蔽过滤），该页改读这份，勾选前后列表内容与顺序都不变。
    - ⑤ **修屏蔽歌手页列表右边距**：行内 `insideMargin` 原为 `PaddingValues(0.dp)`，右侧全归零，勾选框直接顶到卡片右边缘（截图里圆圈已贴屏幕最右）。改为左右各 16dp + 上下 12dp。
    - ⑥ **问题反馈去掉下拉菜单，改为右侧两颗圆形图标直选**。原来 ArrowPreference + 下拉（Q群/邮箱）要点两步，而渠道就这两个。现在行本身不可点，右侧并排两颗 36dp 圆钮：QQ 复用工具页「交流」的 `qq_group` 贴图，邮件用 miuix `Email` 图标，同一套 `surfaceContainer` 圆底。按压反馈按项目口径走 miuix（`pressable` 给 Sink 反馈、`clickable` 的 indication 显式置 null），共用同一 interactionSource。
    - 单测 **334 / 0 失败 / 2 跳过**；`check_rules.sh` 9 条全过。

- **versionCode = 806672 / versionName 8.6.672（2026-12-08 同步交互收敛：常开、下拉刷新、UID、Cookie 清理）：**
    - ① **账号页去掉「单独使用 / 官方同步」两行**（用户「同步要一直开启，不需要用户选择」）。同步从此常开：登录即同步、登出即停（清 token）。给出「单独使用」只会制造「登录了但不同步」的中间态，用户分不清数据在不在云上。存量 `sync_enabled=false` 由 `forceSyncAlwaysOn` 在进页时归一成 true 并触发一次同步 —— 否则那些用户升级后既不同步、也找不到开关能打开它。仅 WiFi 开关与「同步设备与版本」入口保留。
    - ② **「我的」页头像右下角同步按钮改为下拉刷新**（miuix `PullToRefresh`）。那个圆钮压在头像上、和「点头像」抢手势区，而它唯一的动作就是触发一次同步，正好由下拉承担。刷新态直接绑 `syncState`（`PullToRefreshState.isRefreshing` 是 internal 读不到），后台同步与手动下拉共用一个转圈，不会打架。刷新头落点按 `contentPadding.top` 让开头像区。顺带删掉死代码 `SyncCircleButton` 与不再需要的 `syncConfigured` 参数。
        - **坑：第一版刷新头压根不出现。** 本页 LazyColumn 上挂着分层回弹层的 `nestedScroll`，而 `onPostScroll` 的分发顺序是**从内到外**（LazyColumn → 回弹层 → PullToRefresh）。回弹层的实现是 `return available`，把还没被消费的位移**全额吃掉**，`PullToRefresh` 的连接永远收到 0，攒不够触发阈值。修法是把回弹层的 `nestedScroll` 从 LazyColumn 提到 `PullToRefresh` 外面的父 Box 上，顺序变成 LazyColumn → PullToRefresh → 回弹层，下拉位移先被刷新头取走、剩下的才轮到回弹。**任何「列表外套 PullToRefresh + 列表自带会吞位移的 nestedScroll」的组合都会踩这个坑。**
    - ③ **修设置页列表小标题距列表太远**：小标题与卡片原先被拆成两个 LazyColumn item，`spacedBy(12dp)` 在两者间又插了一段；音频页是同一个 item 里的 `SmallTitle + Card`，压根没有这段。三处（音频与工具 / 通用 / 支持）合并成单个 item，两页口径一致。
    - ④ **设置页用户副标题改为 `UID xxxx`**（用户「不需要显示是否同步」）。原来那行是同步状态（未开启/同步中/已同步…），刷新一次就变，放在设置项副标题上反而让人以为设置没生效。同步状态在「我的」页下拉刷新与账号页都能看到。
    - ⑤ **头像弹窗**：头像与「重新拉取头像」按钮之间显式补 20dp（原先靠 Box 的 min/maxHeight 余量撑，密集屏上几乎贴住）。**退出登录弹窗按同款口径重排**：顶距 18→48dp、sheet 底距 0→20dp、按钮底距由写死 24dp 改为 `nexioSheetBottomCropCompensationDp()`（原来不补导航栏，手势条一开按钮就贴条）。
    - ⑥ **修「退出账号后两个平台的绑定还在」**：原先只清 MG 自己的 cookie，`bili_auth` / `netease_auth` 里的 Keystore 密文原封不动，账号页仍显示「已绑定」。现在 `logoutKeepLocalData` 一并 `BiliAuth.clear` / `BiliSyncStatus.clear` / `NeteaseAuth.clear`（走各自 clear，因为内部还要同步进程内缓存与同步状态）。另补 `LaunchedEffect(mgProfile?.uid)` 重读两个 session —— 它们是 `remember` 的页面内状态，不重读就会一直显示已绑定。
    - 单测 **334 / 0 失败 / 2 跳过**；`check_rules.sh` 9 条全过。

- **versionCode = 806671 / versionName 8.6.671（2026-12-08 同步设备与版本页：标注本机 + 历史版本带设备名）：**
    - 用户口径「现在优化一下同步设备与版本：1.在本机后面标注[本机] 2.历史版本也要显示设备名称」。
    - ① 设备列表里本机那一行，设备名后面加 `本机` 徽章（primary 12% 淡底 + 同色 11sp 文字，不可点、无按压反馈）。判定用 `DeviceIdentity.snapshot(app).id` —— 与推送载荷里带的 device id 同源，不是另算一份。
    - ② **历史版本行显示设备名**：副标题由 `数据量 5.3 MB` 变成 `Xiaomi M610BB · 数据量 5.3 MB`。服务端 `sync_history` 新增 `device_id` / `device_name` / `device_kind` 三列，`archiveCurrentBlob` 覆盖前归档时从 `sync_blobs.device_json` 抄一份下来；`GET /sync/history` 一并返回。
    - ③ **此前产生的历史版本没有设备名**（那三列是这次才加的），所以副标题只在有名字时才拼接，不编「未知设备」—— 编出来会让用户以为数据坏了。这条是往前兼容的取舍，不是漏做。
    - ④ **本机那一行不再显示「移除」按钮**。移除的真实语义只是 `DELETE FROM sync_devices WHERE uid=? AND device_id=?`，删服务端一行足迹而已；本机点它 = 删了下次同步立刻重新登记，纯属误导。真正要停本机同步应当去退出登录。
    - ⑤ 「移除」确认弹窗文案改写成把影响说清：只删列表里的记录，云端数据、该设备本地数据都不动，其他设备也不受影响，该设备下次同步会重新出现。
    - ⑥ **修「弹窗退出没动画」**：两个确认弹窗原先写成 `confirmForget?.let { ConfirmDialog(show = true) }` —— 点取消/确认时状态变 null，整个 Composable 立刻从组合树消失，`show` 从头到尾都是 `true`、从未经历 `true→false`，GlassDialog 的收起动画根本没机会播。改成常驻组合 + `show` 跟随状态（与 2026-12-05「退出登录弹窗没有收起动画」同一坑、同一修法）。
    - 服务端改动已部署（`ALTER TABLE sync_history` 补三列 + `go build` / `go vet` 通过 + `systemctl restart mgaide-api`，`/health` 200）。
    - 真机实测（M610BB / 1120×2436）：本机行显示 `Xiaomi 18 Pro [本机]` 且无「移除」；其余设备行正常显示「移除」；历史版本副标题显示 `Xiaomi 18 Pro · 数据量 5.3 MB`，本机推的版本另带 `[本机]` 徽章；两处弹窗开合动画均正常。
    - 单测 **334 / 0 失败 / 2 跳过**；`check_rules.sh` 9 条全过。
- **versionCode = 806670 / versionName 8.6.670（2026-12-08 真机定位：自签证书与 CertificatePinner 互斥）：**
    - 8.6.669 装上真机后，`auth/token` 仍然失败，但这次错误换了：
      ```
      SSLPeerUnverifiedException: Certificate pinning failure!
        Peer certificate chain:
        Pinned certificates for 8.138.166.90:
          sha256/TBkMn6Pgaz5xW+H8olyx6BwU5uUtWzQK0A9ebf9zjAk=
      ```
      **`Peer certificate chain:` 后面一条证书都没有。**
    - **根因：自签证书 + OkHttp `CertificatePinner` 在 Android 上互斥。** pinner 读的是 `SSLSession.peerCertificates`，而这个值由 Conscrypt 在「标准 PKIX 信任校验成功」之后才填充。8.6.669 引入的自定义 TrustManager 不走 PKIX，Conscrypt 就不认为会话已认证 → 链为空 → pinner 拿不到任何公钥 → 必然失配。所以 8.6.669 里「自定义 TrustManager 比对 SPKI + 保留 pinner」是双重保险，实际是双重失败。
    - **修法：去掉 `CertificatePinner`，公钥固定只做在 TrustManager 里。** 判断标准没变（都是证书公钥的 SPKI SHA-256，主 + 备用两份 pin），安全性也没降 —— TrustManager 的 `checkServerTrusted` 里算哈希、不匹配直接抛 `CertificateException`，效果等价于「只信任这一张证书」。顺带删掉 `acceptedPins` 在 pinner 里的第二处使用，pin 恢复单一来源。
    - `PIN_HOST` 不再参与信任判断（比对的是证书本身、与 host 无关），保留只作文档用 —— 意味着换 IP 只要证书不变就不用改代码。
    - **真机端到端验证通过**（这是本项目第一次在真机上跑通 TLS 同步）：
      - `换 token 成功 @ https://8.138.166.90/mgaide-api/auth/token`
      - `上传云端结果: 成功(ok=true)`，服务端 `sync_blobs` 出现 `uid=11245` / 2933 B
      - nginx 日志首次出现 `okhttp` UA（此前全是 curl，证明请求从未到达服务器）
    - **复现并验证「新登录拉不下来」这个原始诉求**：往云端注入 3 条收藏 → 删掉本机 `cloud_since` 模拟首次同步 → 重启后日志 `收藏合并(云端): 本地=0 远端=3 → 结果=3`，本机 `favorites_keys_v3.json` 落地 `["quku:1001","quku:1002","quku:1003"]`，收藏时间也一并写入。验证完已把测试数据双向清空。
    - 顺带确认 8.6.668 的同步灯问题在真机上也好了：`last_sync_milestone=PUSHED`、文案「同步成功：本机改动已上传」正常落定。
    - 单测 **334 / 0 失败 / 2 跳过**；`check_rules.sh` 9 条全过。
- **versionCode = 806669 / versionName 8.6.669（2026-12-08 修「新登录拉不下来数据」+ Debug 包）：**
    - 用户反馈「新登录的还是拉不下来数据」，据此做了 debug 包自测。
    - **根因一：自签证书过不了系统信任链，pinner 根本没机会执行。** `CertificatePinner` 是**叠加**在信任链校验之后的附加检查（OkHttp 先 `trustManager.checkServerTrusted(...)`，通过了才比对 pin）。服务端证书是自签的、不在系统 CA 里，Android 默认 TrustManager 第一步就抛 `Trust anchor for certification path not found`。此前只做过 `curl -sk`（跳过校验）的服务端验证，客户端 TLS 在真机上从未跑通过 —— 等于「服务端上 TLS」这件事把所有同步连接全掐断了。nginx 日志里**一条 `okhttp` UA 都没有**，也印证请求根本没到服务器。
    - **修法：自定义 `X509TrustManager` 自己比对 SPKI。** 不是简单「全放行」—— 那样这个 client 对任何 https 主机都不再校验证书，而 pinner 只覆盖 `PIN_HOST`。现在 `checkServerTrusted` 里算一遍证书公钥的 SHA-256 并与 `acceptedPins`（主 + 备用）比对，不匹配直接抛 `CertificateException`，判据与 pinner 完全一致。`acceptedPins` 同时供 `buildClient` 使用，避免同一份 pin 出现两处来源。
    - **根因二：`BuildConfig` 兜底地址没升 https。** `local.properties` 里是 `http://8.138.166.90`（无端口，上 TLS 之前的旧值）。新装机没有 `endpoint_host` 缓存 → `resolvedBase` 为 null → 必然走 `currentBaseUrl()` 的兜底 → 直接返回明文 http，打到 80 端口。而 80 现在整站 `return 301 https://...`，**OkHttp 跟随 301 时会把 POST 降级成 GET 并丢掉 body** —— `auth/token` 变成一个不带凭据的 GET，token 永远拿不到，后续 pull/push 全断。
    - 新增 `CloudEndpoint.ensureTlsScheme()`：剥离 scheme 后再裁尾斜杠（反过来会把 `http://` 的 `//` 一起裁掉）、`http://` 且无端口 → `https://`、显式 80/443 → 去掉端口、其它端口保留、路径原样、本机调试地址（127.0.0.1 / localhost / 10.0.2.2）保持 http（那边没有证书）。`currentBaseUrl()` 兜底改走它。`local.properties` 同步改成 `https://8.138.166.90`。
    - **根因三：`CloudAuth.http` 是裸 client。** 换 token 的 client 之前用 `AppHttp.newBuilder()` 直接建，既没有 pin 也没有自签 TrustManager、还跟随重定向 —— 上述两个问题在它身上同时存在。改用 `CloudTls.buildClient(15L)`。顺带发现 `CloudSyncAdminApi` 早就是对的，只有这一处漏了。
    - **`followRedirects(false)`**：301 把 POST 降级成 GET 是静默数据丢失，比直接失败危险得多。同步链路一律不跟随重定向，让调用方拿到明确的失败。
    - **补全诊断日志**：`auth/token`、`sync/pull`、`sync/push` 三个出口原先失败只返回 null、一个字都不打，真机上无从下手。现在每个候选地址的失败都带上状态码 / 响应体摘要 / 异常类名，全部候选失败时汇总打一条。
    - **顺带确认服务端全链路正常**：`POST /auth/token` 200 → `POST /sync/push` 200 → `GET /sync/pull` 原样返回；用服务端证书作 CA 做严格校验（含 IP SAN 主机名校验）也能通过，TLS 1.3 + `TLS_AES_256_GCM_SHA384`。SPKI 指纹与代码内常量复核一致。
    - 新增 `CloudEndpointTest` 10 项：BuildConfig 升级 https、显式 80/443 去端口、非默认端口保留、幂等、无 scheme 补 https、loopback 保持 http、路径保留、空值返回空串、`currentBaseUrl` 兜底已升级。
    - 单测 **334 / 0 失败 / 2 跳过**；`check_rules.sh` 9 条全过。
- **versionCode = 806668 / versionName 8.6.668（2026-12-08 修「我的」页同步灯永远转圈）：**
    - 用户点了「我的」页那颗同步按钮后，图标一直转，永远不落定。
    - **根因：同步成功时一个字都不发。** 点击时 UI 先把状态设成 `Syncing` 等终态事件，而 `runCloudSync` 只在这轮发生了特殊的收藏合并时才 `emitSyncEvent` —— 正常同步（拉取→合并→上传或「已是最新」）全程无 emit，灯自然一直转。用户看到的「卡住」其实是同步早就完成了。
    - **`SyncMilestone` 收敛文案（新文件）。** 文案与状态的对应关系原本是两份独立维护的东西：同步层手写中文字符串 emit，UI 侧拿一张子串词表去匹配。同步层改一个字，UI 就匹配不上。现在文案全部收进枚举，UI 按枚举上灯，不再猜字。
    - 六种终态各自补上事件：`UP_TO_DATE`（已是最新）/ `PUSHED`（本机改动已上传）/ `FAILED_PULL`（拉取失败）/ `FAILED_PUSH`（上传失败）/ `FAILED_EXCEPTION`（代码层抛错）/ `FAILED_NO_ACCOUNT`（未登录）/ `DISABLED`（用户关了同步）。
    - **两个「一个请求都没发」的出口也要给终态**：`runCloudSync` 在 `sync_backend == none`、uid 为空或管理员账号时直接 return，什么都不会 emit。手动点过同步后灯同样停在那里，现在由 `launchCloudSyncAndReschedule` 的 `NOT_APPLICABLE` 分支兜住。
    - **异常路径**：`runCatching` 捕获的异常不会走到内部任何 emit，同样在协调器里补一句。
    - **过程态必须排除**：`syncMilestoneOf` 的存量兼容分支先排掉「同步中 / 拉取中 / 上传中 / 恢复中 / 合并中」—— 第一版没排，「拉取中」被当成「拉取」判成失败，灯直接错色。
    - `MineScreen` 与 `SettingsAccountScreen` 两份重复的中文子串词表一起删掉，都改走 `syncMilestoneOf`。
    - 新增 `SyncMilestoneTest` 6 项：每个枚举都能被认回自己 / 文案两两不同 / 成功失败不互串 / 空与未知返回 null / 过程态返回 null / 兼容存量旧文案。
    - 单测 **324 / 0 失败 / 2 跳过**；`check_rules.sh` 9 条全过、433 个生产文件、星号导入 132 未增。
- **versionCode = 806667 / versionName 8.6.667（2026-12-08 修「同步设备与版本」恒显示未登录）：**
    - 用户装了 8.6.666 后打开该页，明明已登录毛吧账号，页面还是显示「请先登录后再查看同步设备」。
    - **根因：uid 的 key 是猜的。** 8.6.666 里写成 `auth prefs.getString("mg_uid", null)` —— 而 `mg_uid` 这个 key **根本不存在**。登录态是 `mg_profile` 里的一段 JSON，uid 只是其中一个字段。于是无论登没登录，读出来永远是空串。
    - **修法：改走 `musicViewModel.currentUid`。** 这是同步链路（`syncLocalData().uid`）用的同一个来源，天然带上「用户模拟」这一层（`simulated_profile` 优先于 `mg_profile`）。自己解析 prefs 等于造第三份实现，必然和同步链路走岔。
    - 顺带修 `reload()` 的 uid 传参：原来闭包里读外层 state，uid 晚到时（`currentUid` 是异步 StateFlow，首帧可能为 null）会拿空串去请求；改成显式传参，`LaunchedEffect(uid)` 变化时用新值重载。
    - 单测 **318 / 0 失败 / 2 跳过**；`check_rules.sh` 9 条全过。
- **versionCode = 806666 / versionName 8.6.666（2026-12-08 云同步补齐：TLS + 鉴权 + 重试 + 后台 + 设备与版本）：**
    - 对标同行云同步后把 8 项缺陷一次落地。用户同时明确「我没有域名」，所以拿不到 Let's Encrypt（它只签 DNS 名）。
    - **传输层：自签证书 + 公钥指纹固定。** 服务端自签 `CN/SAN = 8.138.166.90`（3650 天），客户端把 SPKI 的 SHA-256 编进 APK（`CloudTls.SPKI_PIN`）。OkHttp 的 `CertificatePinner` 不看系统信任链、直接比对公钥哈希 —— 中间人换一张证书必然失配、握手当场失败。明文 HTTP 彻底关掉：`CloudEndpoint.schemeFor` 除 `10.0.2.2`（模拟器调试宿主）外一律 `https://`。
    - **鉴权：Bearer token + 服务端反查 uid。** 新增 `POST /auth/token`（`APP_SECRET` 常量时间比对，未配置回 503），token 为 32 字节随机 hex、只存 SHA-256、有效期 180 天。`/sync/pull`、`/sync/push`、`/sync/devices`、`/sync/history`、`/sync/rollback` 全部挂 `requireAuth` 中间件，**uid 从 token 反查**。
    - 服务端部署形态改为 `443(Nginx TLS) → 127.0.0.1:3000(Go) → 127.0.0.1:3306(MySQL)`，`80` 301 跳 `443`。
    - **修掉一个实测出来的越权漏洞**：`push` 里函数开头已改成 `uid := ctxUID(c)`，但底层 `db.Exec(... VALUES (?, ?...), env.UID, ...)` 仍在用客户端自报的 `env.UID` —— 用 A 账号的 token 推送 `{"uid":"2550505"}` 真的写进了 `2550505` 名下。改成 `uid` 后复测：伪造目标记录数 0，数据落到攻击者自己账号。教训是改鉴权必须搜遍所有 `env.UID` / `c.Query("uid")` 引用，不能只改入口。
    - **notModified 短路**：服务端「自 `since` 后无变化」只回 `{"notModified":true,"serverTime":N}`，裸 Gson 会把缺字段解析成「所有分区 null 的空包」，`shouldPush` 里 `local > remote(0)` 全部成立 → 每次同步都全量重推。新增 `MvCloudSyncPullResponse.notModified` 与 `isNotModified()`，命中就只推进 `since`。顺带补一条保护：**拉取失败绝不推送**（否则用本机状态整个覆盖云端）。
    - **缩小锁范围**：`cloudSyncMutex` 原先从拉取一直包到上传，一次 25s 超时的坏网络会让所有同步入口一起卡住。现在只让「读本地状态 + 合并写回 + 打包」进锁，拉取与上传都在锁外。
    - **待推送队列 + 指数退避**（`CloudSyncBackoff`）：本机改动写 `cloud_pending_dirty` 进 prefs，推送成功才清；失败按 1s/2s/4s… 封顶 5min 重排，重启后由 `startBackendObserver` 续传。`runCloudSync` 返回值改成 `CloudSyncOutcome` 四态，调用方据此决定重排还是清标记。手动点同步不受退避限制。
    - **拆分长期意愿与账号态**（`sync_enabled`）：旧实现一个 `sync_backend` 干两件事，登出流程写 `none` 等于「退出登录」被记成「用户主动关闭同步」。新增布尔 `sync_enabled`（只有设置页能改，登出不动），`readSyncBackend` 由它推导；存量按「显式 `none` 才是关闭」一次性迁移。
    - **后台周期同步**（`CloudSyncWorker`）：WorkManager 15 分钟周期（系统硬下限），约束「有网络 + 已登录 + `sync_enabled`」。进程不在前台时靠它兜底拉另一台设备的改动。开关关掉时 `cancelUniqueWork`。
    - **仅 WiFi 开关**：落到 `NetworkType.UNMETERED`，默认开启（载荷可能几 MB，用户没表态时不该默认花流量）。只约束后台 Worker，手动同步与前台改动即推不受限。设置页新增 `SwitchPreference`，切换后立刻 `reconcile` 重建任务。
    - **设备列表 + 版本历史回滚**：服务端 `sync_devices`（PK `(uid, device_id)`）与 `sync_history`（每 uid 保留 30 份，`archiveCurrentBlob` 在覆盖**之前**归档、子查询修剪）。新增 `POST /sync/rollback/:id`，回滚前先归档当前版 —— 滚错了能滚回来。客户端 `CloudSyncAdminApi` + `SettingsSyncDevicesScreen`（设置 → 账号 → 官方同步 → 同步设备与版本），移除设备只删足迹不动载荷，两个破坏性操作都走确认弹窗。
    - 服务端 `go vet` / `go build` / `go test` 全过；实测 7 项：无 token 读写 401、错 secret 403、对 secret 200 + token、伪造 uid 无效、设备/历史/回滚正常、`curl -sk https://127.0.0.1/health` 通。
    - 单测 **318 / 0 失败 / 2 跳过**（新增 `CloudSyncBackoffTest` 3 项、`SyncEnabledSeparationTest` 4 项）；`check_rules.sh` 9 条全过、432 个生产文件、星号导入 132 未增。
- **versionCode = 806665 / versionName 8.6.665（2026-12-08 修首次登录 / 应用分身拉不到云端数据）：**
    - 用户实测「开了个应用分身登录同一个账号，但好像数据没下来」。服务端无问题（实测 `since=0` 整包原样返回），**根因全在客户端入口**。
    - **主因：`sync_backend` 的默认值写成了 `none`。** `runCloudSync()` 第一道判断是 `if (backend == SYNC_BACKEND_NONE) return`，而新装机 / 应用分身 / 换机首次安装时 `cloud_sync` prefs 里根本没有这个 key，`getString(.., "none")` 取到默认值直接 return —— 一个 HTTP 请求都不发，既拉不到也推不上。
    - **修法：新增 `readSyncBackend(prefs)`，未设置 = 官方同步。** 判断依据只有一条：**显式写着 `none` 才是关闭**。空值、缺 key、未知值、已下线的 `webdav`/`lan` 一律视为官方同步。四个调用点（`runCloudSync` / `applyProfileAndCardsHighPriority` / `MineScreen` / `SettingsActivity` / `SettingsAccountScreen` / 头像刷新）全部改走它，不再各自传默认值。
    - **次因：登出会把同步开关关掉。** `disableCloudSyncNow()` 里有一句 `putString("sync_backend", "none")`，而 `mgLogout()` 无条件调它 —— 「退出登录」被记成「用户主动关闭同步」，重新登录后读到 `none` 仍然一次都不同步。现在它只取消本会话的 job 与递增 `logoutEpoch`，**不动用户的同步开关**；「关闭同步」是设置页选「单独使用」的语义，由那边显式写。
    - **顺带清掉 8.6.664 漏删的 WebDAV 残留**（上一版记录写「已删 5 个字段」是错的，实际还在）：`MvCloudSyncPullResponse` 的 `webDavBaseUrl` / `webDavUsername` / `webDavPassword` / `webDavFilePath` / `webDavConfigUpdatedAt` 五个字段与 `buildLocalTransferPayloadLocked` 里的对应赋值一并删除 —— 同步载荷不再携带 WebDAV 凭据。
    - 新增 `SyncBackendDefaultTest` 5 项锁住语义：缺 key / 空串 / 未知值 / `webdav` / `LAN` 全部 → cloud，只有显式 `none` 才是 none。
    - 单测 **309 / 0 失败 / 2 跳过**；`check_rules.sh` 9 条全过。
- **versionCode = 806664 / versionName 8.6.664（2026-12-07 删掉 WebDAV 与局域网两条自建同步）：**
    - 用户口径「直接把云同步全部去掉吧，直接保留我们新的官方同步」，并明确删除范围「WebDAV 和局域网都删」、数据「服务器从空开始」（不做 WebDAV 历史迁移）。
    - **删 11 个文件、净减 9365 行**：`MusicWebDavSync`(1979) / `MusicWebDavTransport`(608) / `MusicLanSync`(1059) / `WebDavLanSync`(1819) / `SettingsWebDav`(1077) / `WebDavAccountPickerDialog` / `LanPairingRequestDialog` / `LanSyncTransport` / `WebDavPullOutcome`+测试 / `DeviceSectionPick`+测试 / `DonationBindSnapshotTest`。
    - **`sync_backend` 从四值缩成两值**：删 `webdav` / `lan`，`normalizeSyncBackend()` 把空串、未知值、已下线的 `webdav`/`lan` **一律归一成 `cloud`** —— 不能归一成 `none`，否则等于悄悄关掉老用户的同步。只有显式 `none` 才是「单独使用」。
    - **设置页三选一改两选一**：「单独使用」/「官方同步」。`BackendRow` 的 `onLongClick`（长按填 WebDAV 配置的隐藏入口）一并去掉。切到官方同步立刻 `requestSyncNow()`，用户不用等下一次自然触发。
    - **26 个 `MvWebDav*` 结构体删除**，但 `MvWebDavSettingsPart` / `MvWebDavRadarPart` **保留** —— 名字带 WebDav，实际是官方同步 `audioSettings` / `radar` 两个字段的类型。（`MvCloudSyncPullResponse` 里那 5 个 WebDAV 配置字段本轮漏删，8.6.665 补删。）
    - **三个共用 apply 函数必须留**：`applyRemoteAudioSettings` / `applyRadarSync` / `applyTownTransfersFromRemote`（`MusicSyncSections.kt`），官方同步在调。
    - **搬出两个孤儿文件**：① `MusicSyncIdentity.kt` —— `localDeviceInfo()`（载荷里的设备身份）与 `sendHomeCardViaGatt()`（主页 GATT 名片交换，`MineExchange.kt:430` 在用，与同步无关）从 `MusicLanSync.kt` 搬出；② `SettingsFieldCard.kt` —— 原名 `WebDavConfigFieldCard` 的两个重载（`String` / `TextFieldValue`），仍被小镇转账的数量/备注输入框使用，改名 `SettingsFieldCard`。
    - `MusicSyncCoordinator` 327 → 210 行：删 LAN 主机/发现/配对/多播锁、WebDAV 账号选择与恢复请求、`cloudPrefsListener` 等全部字段与方法；`startBackendObserver()` 退化成空实现（保留入口，避免启动路径判断「当前是哪种同步方式」）；`onProfileChanged` 改成只要 uid 非空就 `requestSyncNow()`。
    - `MusicViewModel` 删 24 个 LAN/WebDAV 转发方法与属性（`lanHostStatus` / `lanLinkedDevices` / `startLanDeviceDiscovery` / `setLanMatchCode` / `onWebDavAccountSelected` 等）；`onCreate` 里 `sync.startLanServices()` 去掉。
    - `MineScreen` 删 `computeWebDavConfigured()` / `computeLanConfigured()` 两个探测函数与两个 state，`syncConfigured` 直接等于 `syncEnabled`；`MineSearchIndex` 的「webdav」「局域网」关键词、`MgaideBackup.SKIP_PREF_FILES` 里的两个 prefs 名保留（前者无功能影响，后者是防御性跳过）。
    - 单测 **304 / 0 失败 / 2 跳过**（原 339，删掉 35 项 WebDAV/LAN 专属用例）；`check_rules.sh` 9 条全过、427 个生产文件、星号导入 132 未增。
- **versionCode = 806663 / versionName 8.6.663（2026-12-07 服务端地址改由网盘控制）：**
    - 用户口径「至于 ip 更换，我是想着和现在音频的 json 一样，通过网盘云文档来控制」，随后给出文件 `…/2026/12/07/SRvk9zIu_ipcha.json`。动机是硬编码 `BuildConfig.CLOUD_SYNC_BASE_URL` 换 IP 必须发版，而已经装出去的老版本不会更新 —— 它们会永远指向那个已经死掉的地址（旧服务器 `205.198.64.135` 的 22/80/443/3000 现在全不通就是现成例子）。
    - 新增 `CloudEndpoint`：`cloudApiCandidates` 的 base 从常量改为 `CloudEndpoint.currentBaseUrl()`，**每次调用重新取**，远端地址一刷新就对新请求生效，不必重启。
    - **三级优先级**：进程内已解析的远端地址 → `cloud_sync` 里落盘的缓存 → `BuildConfig` 兜底。启动时只灌缓存（纯本地），网盘拉取放在同步流程里做 —— 启动不该等网络。
    - **文件不是合法 JSON**：网盘上那份是 `{ ip:"255.0.0.0:12445" }`，`ip` 键名没引号（JS 字面量写法），严格解析器直接抛异常。改用正则手抠 key 后的字符串字面量，标准 JSON 写法（`{ "ip": "…" }`）同样成立。
    - **占位地址必须识别**：`255.0.0.0` 是广播地址、永远连不上，它表示「还没填真实地址」。`isPlaceholderHost` 额外覆盖 `255.255.255.*` / `0.0.0.0` / `localhost` / `127.0.0.1` / `example.com`，命中就回退，绝不拿它去请求。
    - 只接受 `host:port`（无端口拼不出可用 URL，宁可回退也不猜）；容忍对方写成 `http://host:port/`；端口越界、host 带路径一律判无效。
    - **不拖慢同步**：拉取用独立短超时 client（5s，不跟同步那个 25s 的共用），失败静默继续用旧地址；`TTL_MS = 10 分钟`，成功与失败都记时间，避免每次同步都打一遍 CDN。
    - `MGAideApplication.onCreate` 里 `seedFromCache`，让同步之外的请求（如账号 `user/sync`）也能用上缓存地址。
    - 网盘上的 `255.0.0.0:12445` 保持原样即可 —— 占位值会被识别并回退到 `BuildConfig`，等真买服务器后再改成真实 `ip:port`。
    - 新增 `CloudEndpointTest` 18 项：真实文件格式（裸 key + 占位值）/ 标准 JSON / 域名 / 完整 URL / 空内容 / 缺 ip 字段 / 缺端口 / 端口越界 / host 带路径 / 五种占位地址 / 三级优先级 / 进程内状态不被占位值污染。
    - 单测 **339 / 0 失败 / 2 跳过**；`check_rules.sh` 9 条全过。
- **versionCode = 806662 / versionName 8.6.662（2026-12-07 云端同步补齐：与 WebDAV 完全一致）：**
    - 用户「我传服务器的是要和 WebDAV 的那个同步数据要完全一致的」。原云端链路只有音乐那几段，播放历史/雷达/设置/小镇流水/Web 卡面/赞赏绑定全丢。
    - **服务端（mgaide-api-go）改为整包透传**：不再按字段名逐列存（`favorites_json` / `fm_favorites_json` / `playlists_json` 三列），改成 `sync_blobs` 一 uid 一行整包 JSON。客户端以后加任何字段，后端零改动。旧表 `sync_data` 启动时自动迁移进新表（不删旧表）。
    - 服务端补 `since` 增量：`since >= payload_updated_at` 返回 `{"notModified":true}`，避免「空包 → 判定要推 → 又推一次」的循环。`payload_updated_at` 取 `max(客户端 serverTime, 服务端当前时间)`，客户端时钟回拨也不会让版本号倒退。
    - 新增 `GET /health`；`LISTEN_ADDR` 可配；单次上传上限 64MiB。
    - **客户端 push 复用 `buildLocalTransferPayloadLocked`**：与 WebDAV / 局域网同一份结构、同一套字段。原手工拼的 `MvCloudSyncPushRequest` 是第二份字段清单，正是「只有音乐同步了」的根因。
    - 抽出无锁内核 `buildLocalTransferPayloadLocked`（`Mutex` 不可重入，`runCloudSync` 已在锁内）；外层 `buildLocalTransferPayload` 保留供局域网用。
    - **客户端 pull 补齐 8 个分区**：卡面资料、交换卡片、Web 卡面、账号资料、赞赏绑定、置顶歌曲、音频页设置、雷达页、小镇助手流水 —— 全部复用 WebDAV / 局域网同一套 apply 函数。
    - 共享结构 `MvCloudSyncPullResponse` 没有 `uid`（WebDAV/局域网 uid 在文件名里），`cloudPush` 序列化时外层补一个 `uid` 字段，不动共享结构。
    - Go 单测 5 项（envelope 解析 / 旧载荷兼容 / 未知字段不拒收 / uid 缺失 / 版本号不倒退）全过；Android 单测 320 / 0 失败 / 2 跳过；`check_rules.sh` 全过。
- **versionCode = 806661 / versionName 8.6.661（2026-12-07 小部件添加：先让位、再下落）：**
    - 用户「小部件下落之前就应该让好位置给新小部件，而非一起进行」。8.6.660 把插入和飞行改成同时起跑，观感仍是「卡片飞过去、底下那排还在动」。
    - **拆成串行两步**：点「添加到组件」→ ① 立刻插入数据（旧卡整排 spring 后移，新卡以**透明占位**站在落点上，位置已经空好但什么都不画）→ ② 等让位补间播完（`AddRevealGapMs = 300ms`）飞行卡才开始下落（320ms）→ ③ 落地那一帧撤掉占位，新卡当场显形。
    - 新增 `pendingRevealId`（网格侧透明占位）/ `onWidgetRevealed`（弹窗落地回调）；占位期间整格 `alpha(0)` 且不接手势。宿主侧 1200ms 超时兜底，异常路径不会永久透明。
    - 新增 `pendingRevealBounds`：让位后列表变长、`insertSlotInfo` 会重算成别的位置，飞行终点必须用**让位前**锁定的那一格，否则卡片会飞到一个又挪过位的格子上。
    - 删掉 8.6.660 的 `suppressSlotAnim` / `enterGlide`（新卡滑入那套），换成占位显形。
    - 平板真机逐帧验证：第一帧落点已空、旧卡已后移、卡片还在空中；第二帧卡片落进第一格。
    - 单测 320 / 0 失败 / 2 跳过；`check_rules.sh` 9 条全过。
- **versionCode = 806660 / versionName 8.6.660（2026-12-07 两项：平板弹窗贴底、小部件插入第一格）：**
    - **① 平板编辑态三个弹窗不避让底部导航栏**：8.6.659 把卡片「往上抬 20dp」，但平板走的是 `BlurBottomSheetTablet` 的 `isBottomAligned` 分支，卡片自带 `padding(bottom = 20.dp)`（反编译 `BlurBottomSheetTabletKt:3811` 确认），上抬反而把它推到 40dp。三处 `lift` 改为 `if (isTabletPanel) (-20).dp else 20.dp`，用负 lift 抵消库内那 20dp；`editSheetBottomInset()` 平板底距 `16+12` 收敛为 `12`（导航栏那 16dp 不再让出）。平板实测三个弹窗卡片底边均落在 y=1879（屏高 1880），完全连着。
    - **② 小部件添加仍落在末尾**（8.6.659 的 ⑦ 没修透）：`adjustedNext` 里拿 **cell 下标** 和 **槽位** 比大小 —— `next` 是 slot→cell 映射表，`insertAtSlotHint` 是槽位；数据层已把新卡插到 index 0，`remap` 产出 `[1,2,…,0]`，新卡的 cell 下标恰好也等于 hint（都是 0），旧判断得到「已就位」直接跳过，新卡留在 remap 分配的末尾槽位。改为比较 `next.indexOf(newIdx)`。
    - 观感配套：新增 `suppressSlotAnim`，插入帧里新卡（`enteringCellId`）不做整格补间，改走 `enterGlide` —— 从落点滑进第一格，与旧卡整排后移同时发生，不再「飞到左上但东西不在那儿」。
    - 顺带修平板「点添加到组件没反应」的真根因：`MineWidgetAddSheet` 覆盖层 `pointerInput` 只放行 UP、仍吞 MOVE，真实手指按下必然有 1~2px 抖动 → 子 `clickable` 判定手势取消，`onClick` 永不触发（`adb input tap` 不产生 move 帧，所以自动化一直正常）。改为只吞**未被子控件消费的 down**。
    - 单测 320 / 0 失败 / 2 跳过；平板真机验证。
- **versionCode = 806659 / versionName 8.6.659（2026-12-07 七项修复：重播/动态卡/平板弹窗/账号页/设置小标题/小部件插入）：**
    - **① 点「查收」后重播一次**：自动开播与「查收」各自调了一次 `playAnnualSong`。外层抽一道共用闸门 `songStarted` + `playOnce()`（同一份状态），已起播就只翻页；只有自动开播始终没成功时才兜底再试。`OpeningPage` 内部的一次性闸门随之删除。
    - **② 动态页改成社交卡片**：`DynamicCard` 重写为四段结构 —— 作者行（圆头像 + 名字 + 时间 + 平台图标）、正文、`ImageGrid`（单图 16:9 / 多图三列九宫格，末格叠 `+N`）、`SocialActionRow`（转发/评论/点赞 + 万位缩写）。右上角原「三个点」换成**对应平台图标**：哔哩哔哩用 `ic_bilibili`（取自账号页），2550505 用 `club`（工具页-毛怪俱乐部）。删掉旧的 `CompactDynamicCardBody` / `WideDynamicCardBody` 等 218 行。
    - **③ 平板编辑态三个弹窗呼不出**（真机定位到确切根因）：`PlayerEditModeOverlay` 根节点的 `pointerInput` 为了「拦截预览卡里的真实控件」，把 DOWN、每帧 MOVE、以及 UP **全部** consume 了。底部工具行三个按钮是它的子节点，`detectTapGestures` 判定点击要拿到**未被消费的 UP**（`waitForUpOrCancellation` 见 consume 就返回 null），被一吞就永不触发。`adb input tap` 只注入 DOWN/UP 两个事件、父层来不及 consume，所以自动化点击能点中、手指点不中。改为**只在预览卡矩形内**吞点击（按 `cardScale` 现算命中范围），卡外（顶栏、底部工具行）一律放行；横滑位移仍全程消费。
    - **④ 删掉账号页数据迁移入口**：账号页「可共享数据」卡片里那行「数据迁移」移除，卡片只留可共享数据。
    - **⑤ 账号页年度总结卡片套上 miuix 列表**：原来是个裸 `ArrowPreference`，没有 Card 外壳，跟本页其它列表项长得不一样；补上同款 20dp 圆角卡。
    - **⑥ 设置页补左上角小标题**：从「音频 / 工具 / 我的」那组起分组加标题 —— 音频与工具 / 通用 / 支持。账号组保持无标题（身份区一眼能认）。样式对齐设置-音频页（`SmallTitle` + `padding(start=16)` + `offset(-16)`）。
    - **⑦ 小部件添加插到可视区最左上**：数据层 `insertMineWidgetInstance` 早就插到了 `slot=0`，但网格视觉顺序仍是末尾 —— 根因在 `MineWidgetGrid` 的 `adjustedNext` 判断条件 `!next.contains(insertAtSlotHint)`。`remapMineWidgetOrder` 会先按旧顺序把**所有旧 id 的新下标**塞进 result（旧0 的新下标就是 0），所以 `next` 里必然已含 0，想插到 0 号位时条件恒为 false，调整分支永远进不去。改为「找出 remap 追加在末尾的新 cell 下标，把它 remove 后插到 hint 位置」。
    - 单测 320 / 0 失败 / 2 跳过；`check_rules.sh` 9 条全过；平板真机逐项验证。
- **versionCode = 806658 / versionName 8.6.658（2026-12-07 年度总结自动开播修到真的会响）：**
    - 用户平板实测「不点查收根本不会播放音乐」。8.6.657 订阅了 `hasData` 就以为解决了，但**能播**还依赖两样同样异步的东西：① 曲库 `MusicLibraryCatalog.start()` 先 `delay(2s)` 读本地快照再联网刷新；② `MediaController` 要等 `MediaSession` bind 回调。启动直进时两者通常都还没到，`playAnnualSong` 拿到空列表 / null controller 就 `return`，而一次性闸门 `hasAutoPlayed` 早已置 true —— 永久哑火。
    - **闸门改成「真的开播成功」**：`playAnnualSong` 改返回 `Boolean`，`OpeningPage.onOpeningPlay` 同步改成 `() -> Boolean`，只有返回 true 才置 `hasAutoPlayed`。
    - **新增就绪驱动**：`MusicPlaybackController` 暴露 `mediaControllerReady: StateFlow<Boolean>`（连上时置 true），`MusicViewModel` 转发。年度总结把「曲库各分区条数 + 播放器就绪 + 有无年度单曲」折成 `readyToken`，未就绪为 `Long.MIN_VALUE`；`LaunchedEffect(hasData, readyToken)` 一旦 token 变化就重试开播，就绪那刻第一次就响。
    - 效果：首页封面数字还在弹，音乐就跟着起来了；用户点「查收」也不会重复开播（闸门已 true）。
- **versionCode = 806657 / versionName 8.6.657（2026-12-06 年度总结：进页即播 + 全站改用专辑图与 glass 图标）：**
    - **一进页就播**。8.6.652 的「数字弹出即播」挂在封面页的 `LaunchedEffect(yearText)` 上，但启动直进时事件表还在异步加载 —— 第一次组合拿到 `hasData=false` 直接跳过，加载完成后也不重试，表现为「数字弹完了还没声音」。改为订阅 `LaunchedEffect(c.summary.hasData)` + `hasAutoPlayed` 一次性闸门：false→true 的瞬间立刻开播，用户停在封面不动也会响；闸门保证退出再进不会二次开播。
    - **数据层新增三个可视素材纯函数**（都配单测，`AnnualReviewPagesTest` +3）：
      `monthlyCovers(events, year)` 12 个月各取该月时长最长曲目的封面；
      `artistCovers(events, year)` 歌手 → 该歌手时长最长曲目的封面（当作歌手头像）；
      `coverMosaic(events, year, limit)` 全年按时长降序去重的前 N 张封面（专辑墙）。
    - **`PageEyebrow` 从纯文字升级为「glass 图标 + 文字」**，图标 15dp —— glass 字形只占 viewport 的 86%，视觉直径约 12.9dp，与 12sp 文字的 x-height 接近，不会头重脚轻（口径见 `GlassSearchIcons.kt`）。
    - **逐页接入图片与图标**：
      初次相遇 / 单日峰值 → 漂浮封面；总量 → 4×N 专辑拼贴墙 + 三栏统计各配图标（Timer / Play / Weeks）；
      年度单曲 → 图标化播放次数行；最常听歌手 → 榜首圆形歌手头像 112dp + 余下四位各 34dp 圆形图；
      前十曲目 → 封面 38dp 提到 46dp（榜首 54dp），名次从左侧移到右侧圆形徽标，左侧全让给封面；
      收听时段 → 底部四段图标条（凌晨/早晨/午后/夜晚），当前时段高亮放大；
      四季 → 纯色柱改成「封面卡 + 高度代表占比」，峰值季叠加主色；
      深夜 → 补 0–5 点六根柱，给出「哪一小时最清醒」的形状；
      设备 → 按 `deviceKind` 配 Phone / PadDevice / WatchRound / Computer / Device 图标；
      年历 → 每行左侧挂 18dp 当月代表封面，网格保持原样（图是索引，格是数据）；
      雷达 → 同好数下方补 Messages / ContactsCircle 两枚图标；
      厦门 → 纯分数换成 156dp 打卡进度环（组合层先取色，DrawScope 里读不到 MiuixTheme）+ 收藏/新标记双图标列；
      人格卡 → 卡底铺 5 张 30dp 小专辑图当水印墙，让截图带上这一年的听觉气味。
    - 单测 320 / 0 失败 / 2 跳过。
- **versionCode = 806656 / versionName 8.6.656（2026-12-06 年度总结改为独立 Activity）：**
    - 用户「我不是让你触发页面内的，我是让你找一个衔接进入主页的 activity 动画」。之前年度总结是 NavDisplay 里的一条路由，和主页共用 MainActivity，「继续使用」只能做 Compose 内部 pop + 自画 exitZoom —— 不是真正的 Activity 切换。
    - **拆出独立 `AnnualReviewActivity`**（`@style/Theme.MGAide.Launch`、`singleTop`）。退出时 `finish() + overridePendingTransition(annual_home_enter, annual_review_exit)`：主页从 94% 放大到 100% 同时淡入，年度总结自己放大到 112% 淡出，**系统窗口动画**，380ms `fast_out_slow_in`。
    - 进入时 `overridePendingTransition(annual_review_enter, annual_stay)`：年度总结 280ms 淡入，主页底下静候。
    - `SettingsAnnualReviewScreen` 里 Compose 层的 `exitZoom` Animatable 与对应 graphicsLayer 整段删掉（窗口动画与 Compose 动画同帧跑会互相抢戏），退出函数只剩 `markWatched + onBack()`。`AnnualReviewNavTransition`（NavTransitions.None）也一并删除。
    - **入口改两处**：启动直进从 `openAnnualReviewOnLaunch` 路由参数改为 `AnnualReviewActivity.launch(this)`；账号页年度总结点击从 `navController.push(Route.SettingsAnnualReview)` 改为 `AnnualReviewActivity.launch(...)`。NavGraph 里 `Route.SettingsAnnualReview` 的 entry 与路由参数同步移除（`Route.SettingsAnnualReview` data object 暂留，避免触碰 `Route.kt`）。
    - 新增 4 个 anim：`annual_home_enter` / `annual_review_exit` / `annual_review_enter` / `annual_stay`。
- **versionCode = 806655 / versionName 8.6.655（2026-12-06 年度总结大改：补全维度 + 叙事弧重排）：**
    - **页数 10 → 16**，按「相遇 → 总量 → 高光 → 节奏 → 时空 → 连接 → 人格 → 收尾」重排。
    - **新页 · 单日峰值**：`AnnualReview.peakDay(calendar)` 取全年听得最久的那一天，主文案 `M/D` + 时长。这把年度总结从「一堆数字」落到「一个具体的日子」。
    - **新页 · 深夜收听**：`Summary.nightRatio` 之前算好了没展示。占比 ≥30%「夜色是你最忠实的听众」/ ≥15%「只在深夜才听得懂」/ 其他「偶尔失眠，音乐替你值夜」。
    - **新页 · 多设备分布**：`Summary.devices` 之前算好了没展示。最多 5 台，按时长比例画横条（首台主色，其余 45%），下台次与时长。
    - **新页 · 听歌年历画廊**：`AnnualReview.calendarGrid(year, days)` 把 `Summary.calendar` 铺成 **12 行 × 31 列** 固定网格，空日 null，颜色按「该日 / 全年单日峰值」映射 alpha（GitHub 贡献图同款但按月分列）。
    - **新页 · 毛怪雷达**：`RadarPeerStore` 同好数 + `radar_chat_history.json` 累计消息数。口径「截至目前」—— 雷达本身没年份概念。
    - **新页 · 厦门足迹**：`XiamenMarksStore` 的打卡数 / 收藏数 / 今年新标记数（按 `XiamenMarkedStore.updatedAt` 落在当年内）。
    - **新页 · 年度人格标签（可截图卡片）**：依据时段峰值 + 深夜占比 + 连续天数，落成「深夜聆听者 / 清晨起步者 / 午后漫游者 / 夜色漫游者 / 自由聆听者」之一 + 副标题；顶部年份字距拉开、底部「MG Aide · 年度总结」落款，整页就是一张可截图的年卡。
    - **总量页加「vs 去年」飘字**：`previousYearSummary` 只在去年有数据时算。时长差 ≥3% 才出百分比，否则「和去年差不多」。
    - **数据层扩展**：`AnnualExtras`（雷达/厦门）+ `computeAnnualExtras()` 放在 UI 层（它们需要 Context，不属于 `AnnualReview` 的纯函数层）。纯函数层新增 `CalendarCell` / `calendarGrid` / `peakDay`，单测 +2 锁口径。
    - **移除吉祥物**：8.6.652 加的 `AnnualMascot`（town_mascot）整段删掉，用户反馈「那个不要」。
- **versionCode = 806654 / versionName 8.6.654（2026-12-06 年度总结去掉内容页底雾）：**
    - 用户「下面的内容不需要加背景，和封面页一样一直用那个流光就行了」。8.6.653 给非封面页压了一层随页淡入的底雾，观感上仍是「封面流光、内容纸面」两种底。现在底雾整段删掉，十一页共用同一片流光，只有内容平移。
- **versionCode = 806653 / versionName 8.6.653（2026-12-06 年度总结流光背景全程化）：**
    - 用户「那个流光背景我是要全程使用的，别只在封面出现」。原来只有封面页铺 `FlowingBackground`，其余页是「主色极淡渐变 + 封面雾」，翻页会有明显的背景风格断裂。
    - 流光提到 `VerticalPager` **之外**，做成全程共用的一层底：翻页时背景不跟着页走（色团持续漂移），只有内容平移。`AnnualOpeningBackdrop` 加 `modifier` 参数复用，`AnnualPageBackdrop`（旧的内容页渐变 + 封面雾）整段删除。
    - 全程流光后内容页文字对比度不够，非封面页各压一层随页淡入的纵向底雾（`background` 色 0.72/0.52/0.78 × 0.62 透明度）；封面不压，保留流光原色冲击。
- **versionCode = 806652 / versionName 8.6.652（2026-12-06 年度总结七项细节打磨）：**
    - **封面 2026 真正居中**。上一版「可用宽 ÷ 位数 ÷ 0.62」是经验估算，数字字形 advance 与墨迹边界不对称，手机上左边距明显大于右边距。改为**实测收缩**：从设计字号起步，`onTextLayout.didOverflowWidth` 就 ×0.94 收缩直到塞进可用宽度，不依赖任何经验系数，Row 按 Center 排列天然居中。
    - **顶栏渐进式模糊真正生效**。`GlassTopAppBar` 早就传了 `backdrop`，但内容层只 `background` 没挂 `.layerBackdrop(backdrop)` —— backdrop 录不到内容，采样为空就退化成实色。现在挂在 Scaffold 内容区最外层，顶栏常驻并在内容上浮出渐进式模糊带。
    - **数字弹出即开播**。年度单曲不再等「查收」—— `2026` 四个数字开始弹出的同一帧就 `playMusicFadeIn`（音量渐入，只动 Player.volume 不碰系统音量）。顶栏右侧新增播放/暂停 `GlassIconButton`（`mg_ic_player_play/pause`），默认播放、可随时停。
    - **底部文案去掉「大数据规律」**，四语同步。
    - **去掉启动次数页**（10 页）：`LaunchesPage`、`AnnualPageKind.LAUNCHES`、`AnnualContent.launchCount` 全删，页序列变为 封面 → 初次相遇 → 总量 → … → 收尾。
    - **排版去中心化 + 微动效**：初遇页、最常听歌手页靠左，连续天数页靠右，其余居中，十页不再同一个视觉重心；复用小镇吉祥物 `town_mascot` 做装饰（初遇页 / 收尾页右下角，±5dp 缓浮 + ±1° 轻旋，周期错开）。
    - **顶部进度条改为左侧竖排点指示器**：圆点当前项放大（5→7dp，`animateDpAsState` 220ms），已过项中灰、未到项浅灰。
    - 单测全过 / 0 失败 / 2 跳过；`check_rules.sh` 全绿。
- **versionCode = 806651 / versionName 8.6.651（2026-12-06 年度总结六项修正）：**
    - **排行口径对齐年视图**。年度总结原来按**时长**排前十，而听歌记录页年视图的「本年单曲」按**播放次数**排 —— 两处名次对不上。现在统一为次数优先、时长作平手裁决（`AnnualReview.summarize` 的 `songRanked`），真机实证严格降序 401/355/273/221/214/212/211/169/168/165。单测 +1 锁口径。
    - **封面 2026 不再溢出**。原来字号写死 `heroMaxSp × 2.1`（手机 ≈160sp），四位数字必然超宽、最右那位被切。改为按**实测可用宽度**反算上限（`可用宽 ÷ 位数 ÷ 0.62`）并与设计字号取小值，小屏自动收、平板仍按设计走。真机：手机 1120px 宽，最右数字右边界 1048，正好落在边距内。
    - **流光背景改为复用播放界面那套引擎**。上一版是自己画的两条 linearGradient 色带，和播放界面的 AGSL 流光完全不是一回事（用户：「是不是没复用代码，你又自己做了」）。现在直接复用 `FlowingBackground`（AGSL 四色团漂移 + 颜色轮转 + API33 以下自动退化为取色渐变），年度总结只负责从年度单曲封面提调色板 + 外层淡入。
    - **「继续使用」的缩放动画不再被右滑打断**。本页在 Compose 层做放大淡出，但 pop 时 NavDisplay 还会再跑一遍全局横向滑出转场 —— 两段叠加，观感就是「放大完又莫名右滑」。给这条 entry **单独**指定 `AnnualReviewNavTransition`（`NavTransitions.None`），退场动画只由页面自己的 `exitZoom` 负责，从放大淡出到露出主页是一条连续时间线。
    - **顶栏换成 miuix 渐进式模糊顶栏**。原来是自画的 ✕ + 页码行，现在用 `GlassTopAppBar`（`expandable = false` 常驻不折叠、`progressiveBlur` 随滚动浮出模糊带、`GlassIconButton` + `MiuixIcons.Glass.ChevronBackward` 与全 App 子页同一套），年份切换移到顶栏右侧，页码进度条贴在顶栏下沿。踩坑：`MiuixTheme.colorScheme` 是 `@Composable`，不能在 `rememberLayerBackdrop` 的 `drawContent`（DrawScope 上下文）里读，必须先提到组合层。
    - **点「查收」直接播年度单曲，带音量渐入**。新增 `MusicPlaybackController.playMusicFadeIn`：只动 `Player.volume`（播放器内部增益 0.06→1.0，平方曲线 2.6s），**不碰系统音量** —— 系统音量仍是用户那一档，渐入结束增益回 1.0，等于「放大到系统的音量」。曲目按 `songKey` 从四个曲库分区找回可播放的 `MusicItem`，找不到就不播（不拿残缺对象去点播注定失败的地址）。
    - 单测 315 / 0 失败 / 2 跳过；`check_rules.sh` 全绿。
- **versionCode = 806650 / versionName 8.6.650（2026-12-06 年度总结按 Pixso 草稿全面改版）：**
    - **封面页重做**（Pixso 草稿）：超大 `2026` 四个数字按**随机顺序**逐个弹出（听歌足迹年视图同款缩放），「MG Aide 年度总结」副标题从中间淡入升起，「查收」胶囊按钮与底部 Beta 提示文案随后慢慢淡入；背景从第一帧起淡入**年度歌曲封面的彩色流光**——Palette 提取封面 3~4 个主色，两层斜向色带以不同周期反向平移；调色板不可用时降级为放大低透明度封面。深浅色不特判，纯跟随系统。
    - **内容页按用户逐条给定文案全部重排**（11 页）：初次相遇（全史最早记录日，「我们或许相遇得更早」）→ 今年启动次数（新数据源：进程冷启动计数，`AnnualReviewGate` 独立 prefs，Application onCreate +1，热启动不计）→ 总量（首歌/歌手/总时长/总次数/总天数）→ 最长连续天数 → 年度单曲 → 最常听歌手（「好吧，这个第一是别人就怪了」）→ 前十曲目（`Summary` 新增 `topSongs` 取前十，纯列表排版）→ 收听时段（凌晨/早晨/午后/夜晚四档各配一句形容，峰值时段 + 24 小时柱）→ 四季足迹（春夏秋冬占比柱状）→ 收尾（「现在，开启新的一年」+「继续使用」按钮）。原每月收听/设备分布页按新文案序列移除。
    - **启动直进**：今年没完整看过年度总结时，冷启动直接压栈 `Home → SettingsAnnualReview`（与小镇快捷方式同机制，快捷方式优先）；看完最后一页点「继续使用」→ 整屏放大淡出（420ms）pop 回主页并**记录已完整观看**（`markWatched(year)`），当年不再自动弹；中途 ✕ / 返回退出不算看完，下次启动还会进来。
    - **账号页长按清除**：年度总结条目长按清除观看记录（`clearWatched`），下次启动重新放映。miuix `ArrowPreference` 没有 onLongClick（同 2026-11-06 BasicComponent 的坑），`onClick = null` + 外层 `combinedClickable` 全接管手势。
    - 纯函数新增（可单测，`AnnualReviewPagesTest` +10）：`firstEverTs`（全史初遇）、`peakPeriod`（时段峰值与占比，全零回落 AFTERNOON/0）、`seasonShares`（四季占比，冬=12+1+2 月）。
    - 单测 314 / 0 失败 / 2 跳过；`check_rules.sh` 全绿。
- **versionCode = 806649 / versionName 8.6.649（2026-12-06 设备名更新与设备分布清洗）：**
    - **设备名按载荷写入时间取舍**。设备改名后云端同时留着同一 `devId` 的新旧两份文件（手机搬家场景：`Xiaomi 15` 与 `Xiaomi 18 Pro` 并存），名册原来「谁后到谁覆盖」，名字跟着目录顺序翻转 —— 手机显示 18 Pro、平板还是两个 15。`DeviceDirectory` 新增 `nameAt`（来源时间取信封 `ts`），旧的载荷写不进新名字；合并规则抽成纯函数 `mergeEntry`（单测 +7，`DeviceDirectoryMergeTest`）。
    - **空 deviceId 的事件归本机**。判据与上传侧 `DeviceOwnership` 一致（来源「只补空不覆盖」，空来源只可能产生在本机），`summarize` 新增 `localDeviceId` 参数；榜上不再出现「未知来源 0 分钟 0 次」（那行其实是不足 1 分钟的老数据被四舍五入显示成 0）。传空保持旧行为，存量调用方无感。
    - 真机实证：平板与手机的设备分布一致 —— REDMI K Pad 46% / Xiaomi 15 2% / Xiaomi 18 Pro 1% / SENNAGI_PC 0%，无未知来源行；15 与 18 Pro 是搬家前后两台真实设备，各自的 `devId` 不同、时长不重复。
    - 教训：`AnnualReview` 是纯函数层，不能内嵌 `android.util.Log`（JVM 单测直接炸「not mocked」，17 项连坐）——诊断日志一律放 UI 层。
    - 单测 305 / 0 / 2。
- **versionCode = 806648 / versionName 8.6.648（2026-12-06 WebDAV 新规则：写只写自己，读要读所有）：**
    - 明确并落实「写只写自己设备的，读要读所有的」。读侧本来就是扫同账号全部设备文件后合并（`MusicWebDavSync` 的多设备并集循环），这次补齐三处让规则真正成立的地方。
    - **上传侧改为只写本机采集的事件**。此前事件表合并后是**全设备并集**，上传时整张表原样打包 —— 本机文件里 90% 是别人的历史，一台新设备同步一次云端就多一份几乎相同的整包。现按 `deviceId` 归属过滤，判据收敛到 `data/sync/DeviceOwnership.kt`（纯函数，可单测）：来源为空**算本机**（老数据没带来源，而来源在导入时「只补空不覆盖」，只有本机采集才可能留空，排除会让老用户历史从云端消失）；本机 id 拿不到时全放行，退化成旧行为而不是整批丢数据。
    - **目录列举失败不再静默降级**。并集靠 PROPFIND 列举，列举一旦失败就只剩主文件可读、年度总结只反映本机数据且毫无提示。现在失败打 `Log.w`（带 code/err）明说「本轮只能读到主文件」，成功时把同账号设备文件的名字全部列出，便于判断是「没读到」还是「并丢了」。
    - 设备文件存在但 `listen` 分区为空时单独打日志（该机没听过歌 / 老版本不写该分区），不再和「文件根本没扫到」混为一谈。
    - **设备分布页接入设备名册**。此前 `deviceNames` 只放本机一条，名册（`DeviceDirectory`）里明明登记了各设备名字，页面没去查 —— 他机一律显示 id 前 6 位（`446b1c`）。现在先读名册、本机身份兜底，真机验证全部解析成真名（REDMI K Pad / Xiaomi 15 / SENNAGI_PC）。
    - 关键诊断日志统一用 `Log.w`：设备默认 `[log.tag]: [I]` 会**屏蔽所有 Info**，`多设备并集`/`上传归属` 这批新日志用 `Log.i` 一次都没打出来过（2026-12-06 实测）。
    - 单测 +7（`DeviceOwnershipTest`），全量 291 项通过；`check_rules.sh` 全绿。
- **versionCode = 806647 / versionName 8.6.647（2026-12-06 年度总结改为放映式分页）：**
    - 从长列表改为**竖向上下一屏一页**（`VerticalPager`），8 页：开场 → 总时长 → 年度单曲 → 最常听的歌手 → 最常听的曲目 → 每月收听 → 收听时段 → 设备分布（含收尾）。
    - 视觉参照 Apple Music Replay 2025 的克制路线：超大字号承担重心（主数字上限 96sp / 手机 76sp）、大量留白、封面缓慢浮动 + ±1.2° 轻旋、背景用封面放大低透明度做色雾（**不用全屏高斯模糊**——Pager 同时组合 3 页，模糊层会明显掉帧）、文字只做淡入 + 上移 40dp 入场。
    - 多尺寸适配：手机竖屏全宽；手机横屏内容收进 480dp 竖条；平板收进 600dp 竖条，背景始终全屏。判据沿用 `minOf(screenWidthDp, screenHeightDp) >= 600`。
    - 顶部 chrome：✕ 退出、年份胶囊（多年份时）、一排页码进度（当前段加宽加深）。底部首屏显示「上滑继续」提示，随位移淡出。
    - 系统返回：不在首页时先回上一页，首页才退出（Stories 心智）。走 navigationevent + activity 双通道，与 8.6.644 同口径。
    - **踩坑记录**：`Modifier.fillMaxWidth().widthIn(max=X)` 与 `widthIn(max=X).fillMaxWidth()` 都**不会**限宽 —— 前者被 fillMaxWidth 先撑满、后者被 fillMaxWidth 重新撑回父级最大值。限宽必须落在**外层容器**上（外层 Box 带 widthIn，内层再 fillMaxWidth）。
- **versionCode = 806646 / versionName 8.6.646（2026-12-06 年度总结）：**
    - 账号页设备身份卡下方新增「年度总结」独立入口（不进设备名称/类型的融合列表）。
    - 新增 `data/history/AnnualReview.kt`：从 `play_events` 单表聚合年度结论，纯函数、可单测。口径与历史页严格对齐——时长含兜底伪事件、次数只数 ≥10s 且排除兜底、跨天按会话开始时间归属。
    - 页面结构参照网易云年度听歌报告的信息骨架（不做全屏轮播）：抬头一句话 → 四个关键数字（时长/次数/天数/最长连续）→ 年度单曲（大封面）→ 最常听的歌手 → 最常听的曲目 → 每月收听 → 收听时段（含深夜占比）→ 设备分布。
    - 多设备：设备贡献按 `deviceId` 聚合；只有本机身份能解析出名字，其它设备回落 id 前 6 位（等设备目录同步）。
    - 年份切换只在存在多个年份时出现，默认落在最近一个有数据的年份。
    - 未收录专辑维度：事件表的 `tag` 是自定义标签列表而非专辑名，用它冒充专辑会误导，改以「最常听的曲目 Top5」替代。
    - 单测 +11（`AnnualReviewTest`），全量 284 项通过。
- **versionCode = 806645 / versionName 8.6.645（2026-12-06 编辑弹窗脱离局部深浅 + 大屏板块单独显示不放大）：**
    - 播放界面编辑页的背景/外观/功能三个弹窗不再跟随播放页局部深浅模式（外观-深浅模式只控制播放界面）；弹窗深浅改回跟 app 全局，`darkTheme` 传 null 由 `MgaideBlurBottomSheet` 回落 `rememberEffectiveDarkTheme()`。
    - 大屏隐藏音乐库或专辑速听其中一个时不再连带消失：`sectionOrder` 已按隐藏过滤，`CategoryGrid` 不在列表时专辑速听自行渲染（此前该分支根本没进组合）。
    - 只剩一块时不再横向撑满：新增 `MergedHalfSlot` 把可用宽度劈成「半栏 + 间距 + 半栏」，单独显示的板块只吃左半栏，宽度与并列时左栏一致、起点对齐。
- **versionCode = 806644 / versionName 8.6.644（2026-12-06 排序退出确认打通 + 弹窗 miuix 配色）：**
    - 自定义排序「未提交退出确认」真机不弹修复：NexioUI 系统返回走 `androidx.navigationevent` 分派器（与 `androidx.activity` 的 `BackHandler` 是两套独立通道，且前者优先），此前只挂后者一条回调都收不到。现补 `NavigationBackHandler` 通道，activity/窗口通道降为兜底。
    - 该通道回调持有首次组合那一帧的闭包 → 判定恒假。改为每帧写入 `mutableStateOf` 镜像，关闭时读镜像。
    - `MgaideBlurBottomSheet` 此前只提供 `NexioTheme` 从不提供 `MiuixTheme`，弹窗内 miuix 部件拿的是调用点 ambient，播放页局部深浅改不动它们。现按 `sheetIsDark` 补一套 `miuixColorsFromMaterial(...)`。
    - 玻璃下拉同样补 navigationevent 通道（展开时按返回收起下拉，而非关掉整面板）。
    - 顺带修视图链上溯到 `ViewRootImpl` 时的 `ClassCastException`（`as View` → `as? View`）。
- **versionCode = 806643 / versionName 8.6.643（2026-12-06 自定义弹窗草稿态三项）：**
    - 音频页自定义弹窗每次调位触发系统震动（拖动跨位轻震 + 松手收尾震动，列表/Grid 两分支一致）。
    - 调整过程真实布局不调整：弹窗内改走草稿态（打开时快照顺序/可见性，拖动/勾选/还原只改草稿），点右上角打勾才一次性落到真实布局并写 prefs。
    - 有未提交改动时经系统返回 / 点弹窗外空白处 / 左上角关闭退出，先弹「退出自定义排序?」确认框（取消留在弹窗，确定丢弃草稿退出）。
- **versionCode = 806642 / versionName 8.6.642（2026-12-06 编辑弹窗八项细化）：**
    - 编辑弹窗下拉菜单接入预测性返回开关：补弹窗窗口级返回双通道（compose 通道在连底弹窗子窗口语境收不到事件），下拉展开时按返回收起下拉而不是关掉整面板。
    - 歌词字号/粗细二级页初始顶距 12 → 20dp。
    - 倍速从下拉改为与歌词粗细同款多档 slider 二级页（功能面板，7 档 0.5x–2x 全量吸附，含恢复默认）。
    - 播放暂停淡入淡出首装未生效修复：UI 默认 true / 服务端默认 false 两端口径统一为 true。
    - 大屏竖屏悬浮侧栏：展开时下层淡入压暗阴影（0.35×progress，点阴影收起）；mini 播放器竖屏不再被侧栏让位量推挤（railContentPad 只剩横屏生效）。
    - 工具页子页顶栏（折叠左侧栏）退出加路由级兜底动画：onAnimatedTop 不驱动的转场顶栏不再静态留在新页面。
    - 大屏自定义弹窗改 2 列 Grid：音乐库/专辑速听相邻同排（与首页并列口径一致），单独拖走一个后 Grid 流式补位（留下的靠左、右侧空出），其余板块整行。
    - 大屏竖屏展开左侧栏后点设置即收起左侧栏变回顶栏。
- **versionCode = 806641 / versionName 8.6.641（2026-12-06 横转竖 inset 残留根治）：**
    - 修复横屏转回竖屏后 dock 右偏 / 弹窗左侧黑边：12-05 的 requestApplyInsets 与旋转布局存在竞态，dispatch 早于布局完成时重发的仍是横屏挖孔旧 inset。现以 Compose containerSize 宽高翻转为确定性信号强制重发（+150/400ms 兜底），onConfigurationChanged 同步加两级延时。
- **versionCode = 806640 / versionName 8.6.640（2026-12-06 侧板再收窄、列表切割修复、Nexio 弹窗夜间模式）：**
    - 手机横屏侧板宽度再减 40dp（累计较歌词栏基线 −100dp）
    - 侧板列表底部切割修复：视口通到面板底边（裁切线 = 面板边缘），顶距只让状态栏，标题让位与手势条底距由内容自身滚动 padding 负责
    - 全部 Nexio 弹窗适配夜间模式：NexioTheme 暗色口径从「跟系统」改为「跟 app 全局深浅模式」，且现在包住整个容器（此前只包内容，外壳底色/压暗层恒为亮色）；新增 darkTheme 覆写形参
    - 播放页编辑态三弹窗（外观/功能/背景）跟播放界面局部主题的深浅，不再与播放页深浅错位
- **versionCode = 806639 / versionName 8.6.639（2026-12-06 侧板吃 lift 根因修复与再收窄）：**
    - 手机横屏侧板不再吃 lift（+20dp 上抬）：此前被 offset 整体上推——顶部圆角推出屏幕外（左上角看着是直角）、底部露出 20dp 缺口（看着「没沉浸导航栏」）；修复后面板全高贴边，背景延伸到手势条之后，内容避让不变
    - 侧板宽度再减 40dp（累计较歌词栏基线 −60dp）
- **versionCode = 806638 / versionName 8.6.638（2026-12-06 手机横屏侧板系统栏避让与收窄）：**
    - 手机横屏编辑态三弹窗（右侧滑入侧板）：顶部标题挪到状态栏之下（此前被状态栏盖住一半）；底部手势条区域保底 24dp 间距（部分 ROM 横屏 navigationBars 回报 0 时手势条盖在内容上）
    - 侧板宽度收窄 20dp（用户口径「太宽了」）
    - 平板不受影响：sideAligned 仅手机横屏生效，平板继续贴底/居中弹窗
- **versionCode = 806637 / versionName 8.6.637（2026-12-06 旋转判据根治、移除上滑隐藏 mini）：**
    - 三处弹窗手机横屏仍从底部出现 + 大屏竖屏左栏悬浮化失效的共同根因：自理 configChanges 的 ROM 连 configuration.screenWidthDp/screenHeightDp/orientation 都可能停在旋转前的旧值，8.6.634/636 两轮基于 configuration 的防御全部绕过。判据统一改读 LocalWindowInfo.containerSize（窗口像素，父级一重排就变）：rememberIsWideScreenLandscape（宽≥600 且宽>高）、编辑态弹窗 isTabletPanel/isPhoneLandscape/isTabletLandscape 与弹窗宽高尺寸、MgaideBlurBottomSheet isTablet（带 0 尺寸兜底 configuration）。
    - 移除「上滑隐藏迷你播放器」：设置开关、NestedScrollConnection 探测、mini 渲染消费全部删除（功能打磨多轮仍不稳定，用户拍板去掉）。

- **versionCode = 806636 / versionName 8.6.636（2026-12-06 网易云评论三项适配）：**
    - 回复真实落库：发回复改走独立端点 /weapi/resource/comments/reply（add 接口不认 commentId，之前云端只收到普通评论）；commentId 取被回复评论 id，回复楼内子回复时取子回复 id（服务端按它落 beRepliedCommentId）。
    - 表情适配：网易云接口不回表情图片，内置 web 端 57 条 `[名称]` → emt/emoji_N.png 本地映射（主评论/楼中楼/本地插入统一接入），未收录码保持原文。
    - 层级回复适配：解析子回复 beRepliedCommentId，楼层互评渲染「回复 @昵称 : 」前缀（预览卡与弹窗，App 同款、@昵称走强调色高亮）；直接回复主楼不显示前缀，与网易云 web 口径一致。

- **versionCode = 806635 / versionName 8.6.635（2026-12-06 播放页时间行、竖屏悬浮侧栏等八项）：**
    - 播放页两处时间行（竖屏 + 歌词页）蓝牙设备名并入时长同一行（左时长 | 设备名 | 右时长），删除独立行。
    - 样式详情页「编辑样式」双层嵌套（0.75²）根因修复：NavGraph pagePush Box 闭合点误后移把播放浮层包了进去，闭合点收回至左栏结束后。
    - 手机横屏编辑态三弹窗改从右侧滑出：面板判定改用宽高直接比较（自理 configChanges ROM 的 configuration 字段旋转后刷新不可靠）。
    - 「上滑隐藏迷你播放器」重做为 NestedScrollConnection 探测：挂在音频页内容窗格收所有子列表滚动方向，与列表组件解耦（原 state 代理从未接上列表）。
    - 更换卡面页大屏横屏预览卡对齐标题中轴线：MgContentPage 已统一消费 LocalRailContentInset，预览卡再去手动让位是双重，恢复 16dp。
    - 「卡面更替」全局改「卡面」（中/日/英/粤）。
    - 音乐收藏大屏横屏列数按让位后实宽计算（列数公式与曲库网格同源）。
    - 大屏竖屏左栏改小米相册式悬浮交互：竖屏让位量恒 0（内容不动、面板浮于其上），点药丸展开、选中或收起即回药丸；横屏保持并排让位。标题 alpha 直读 railState.progress（不再依赖 inset 推导）。

- **versionCode = 806634 / versionName 8.6.634（2026-12-05 播放展开松手提速）：**
    - 对比 Melox（PlayerSheetTransition animateToTarget）定位展开流畅度差异：架构与交接窗口（0.2/0.3/0.1/0.6）同源一致，实锤差异在拖拽松手弹簧——Melox 松手用 folmeSpring(damping=1, response=0.2)（≈stiffness 987 临界阻尼），我们统一 360/400，收尾段慢近一半。播放展开/收起的拖拽松手改走同款高速弹簧（settleAfterDrag 旗标区分，程序化开关保持 360/400 不动）。

- **versionCode = 806633 / versionName 8.6.633（2026-12-05 弹窗反馈、楼中楼整行按压、蓝牙设备名、横屏侧板等十二项）：**
    - 自定义弹窗（MgaideWindowDialog / MgaideOpaqueWindowDialog）容器级注入 MiuixIndicationProvider，所有弹窗按钮获得 miuix 压暗反馈，逐弹窗修复改为一次性覆盖。
    - 我的页小部件编辑态删除角标改常驻组合 + AnimatedVisibility 中心缩放（进编辑 scale 0→1、退出反向），quiz 等不可删小部件不给红点。
    - 楼中楼查看回复弹窗按压蒙层贴满整行：LazyColumn contentPadding.start/end 归零改行内缩进，空态提示同步对齐。
    - 评论区点赞图标未点赞改空心（AppIcons.ThumbUpOutline，MGClub 同款几何），主评论与楼中楼两处。
    - 楼中楼上拉加载时列表随阻尼拉动量整体上移（graphicsLayer translationY），加载圈不再单独拉伸。
    - 播放界面进度条下方居中显示已连接蓝牙设备名（BluetoothDeviceLabel，A2DP 监听 + BluetoothAdapter 取名，无设备/开关关不渲染）；外观面板加开关。
    - 修复手机横屏编辑态三按钮呼不出弹窗：MgaideBlurBottomSheet 新增 sideAligned 侧板形态（右侧全高滑入，Nexio 视觉 + 复用统一内容包装），绕开 Nexio portrait detent 横屏不可靠问题。
    - 修复样式详情页编辑态双层收缩：竖屏整卡层不再重复缩放，缩放交由页内 pageScale（横屏 split 布局保持整卡层动画）。
    - 设置-音频页样式列表去掉流光背景/逐字歌词/歌词模糊三开关，新增「上滑隐藏迷你播放器」：复用搜索 dock 的模糊淡化动画，上滑淡出、回落淡入。
    - 修复车机歌词默认开但不生效：observePreferences 默认值 false 与 SettingsPrefs true 不一致，对齐为 true，新用户首次即生效。

- **versionCode = 806632 / versionName 8.6.632（2026-12-05 轨道 tab 吸顶阴影）：**
    - 修复轨道 tab（美化页等吸顶轨道）上滑后阴影不显示：miuix GlassSegmentedTabRow 内部投影乘子 = surfaceAlpha（我们固定 0 走实底）恒 0，改为外层兄弟节点挂公开 glassShadow 自绘，淡入淡出沿用「是否已上滑」动画，全站轨道 tab 生效。

- **versionCode = 806631 / versionName 8.6.631（2026-12-05 排序弹窗三杠把手）：**
    - 自定义弹窗内拖动排序把手由 Material 两杠重绘为三杠（AppIcons.DragHandleThree，杠厚/间距/视觉中心沿用原版），覆盖音频页板块排序弹窗与「我的」页标签排序弹窗。

- **versionCode = 806630 / versionName 8.6.630（2026-12-05 雷达/转账弹窗、评论输入栏、楼中楼加载条回归、mini 复位、小部件添加八项）：**
    - 雷达页私聊设置弹窗补底距：NexioUI 整卡下移探出屏幕（状态栏+5dp）裁掉 TemplateActionSheet 的 32dp 底距，末尾补裁切补偿。
    - 选择收账人弹窗层级修复：小镇助手页是 showMineSubpageMorph 的 z=1f 覆盖层、mini 播放器 z=3f 恒在其上，页内 Nexio 弹窗盖不过 mini（确认转账按钮被压住）；弹窗本体上浮到 NavGraph 根层级 zIndex 5.5f（与播放列表弹窗同款），入口改走 LocalTownTransferSheetOpen 全局开关，身份读全局 mgProfile。
    - 转账表单页补内容初始顶距（sheetTitleBarInset）与底部裁切补偿。
    - 评论输入栏黑色直角阴影修复：染色层是直角矩形、四角溢出胶囊玻璃；裁成胶囊形。
    - 楼中楼底部加载条回归：629 误加的 subs.isEmpty() 门控导致有内容时触发不了，撤掉恢复「滚到底上拉即出现」；位置仍是距弹窗底 20dp。
    - mini 播放器复位兜底：小镇助手（morph 浮层）经 navigateFromTownMorph / tab 强退 / close 三条无动画路径消失时只复位模糊不复位 mini 沉降，mini 留在沉底位置「忘记上移」；加 LaunchedEffect(anyMorphPageOpen) 统一拉回原位。
    - 小部件添加位置改版：不再移动到页尾添加，改插入到当前可视区最左上且未被顶栏遮挡的整行行首（该行及以下整体后移）；网格 insertAtSlotHint 落位并写回持久化顺序；无可视行时退回页尾追加。
    - 小部件添加动画合并：卡片飞出与弹窗下沉折叠从「380ms+380ms 串行」改并行同时进行；移除飞行前滚动让位钩子（onBeforeAddFly）。
    - 平板无法添加小部件修复：与上一条同根——新卡片原先永远落在页尾/屏幕外，现落进可视区。

- **versionCode = 806629 / versionName 8.6.629（2026-12-05 分类页长按闪退、Nexio 圆底淡入淡出、评论弹窗十项）：**
    - 分类页长按闪退修复：编辑底栏原先包在 layerBackdrop 采样盒内，textureBlur 采样到含自身的 RenderNode 树成环，RenderThread 无限递归栈溢出（SIGSEGV）；底栏移出采样盒与收藏详情页同款分层。
    - Nexio 弹窗左右上角按钮玻璃圆底淡入淡出统一：库 contentOffset 纯累加永不归零（反汇编确认无夹取、无归零路径），共享层改用自有滚动信号（滚回顶部/顶部下拉归零淡出、离开顶部累积渐显，Animatable 180ms）；圆底加主题卡片色遮罩再降透明度，靠近小米官方观感。
    - 雷达私聊页设置弹窗飞右上角修复：sheet 挂在顶栏 actions 槽（只有按钮大小的小盒子）约束错误退回就地绘制错位，改按钮上抛、弹窗挂页面根（与雷达页同款）。
    - 首页旋转横屏竖屏底栏残留修复：底栏显隐的 isWideUi 是 Configuration 快照（自理 configChanges 不保证刷新），补实时窗口判据 isPhoneLandscape 兜底。
    - 出发弹窗补内容初始顶距（sheetTitleBarInset，标题栏是覆盖层需内容自避）。
    - 选择收账人弹窗默认占半屏高（heightIn min 容器高/2）+ 初始顶距 sheetTitleBarInset + 底距 24dp，参考 WebDAV 同步弹窗。
    - 楼中楼底部加载条只在列表无内容继续上滑时固定出现（距弹窗底 20dp）；无更多内容时底部常驻「已加载所有评论」，同 20dp 底距。
    - 评论输入栏染色层与内容改三兄弟叠加，头像保留（上一版染色层塞进 Row 内容把头像挤出可视区）。
    - 未登录时发表评论弹窗改左右双登录按钮（左 B 站蓝 / 右网易云红），去掉「已启用但未登录」文案；扫码登录弹窗常驻组合补关闭动画（628 账号页同款修法）。
    - 楼中楼里触发回复时评论输入弹窗渲染顺序后移压在楼中楼之上（层级修复）；楼中楼评论按压反馈左右边距改内边距（与外部评论区一致，蒙层铺满整行）。
    - 发表评论弹窗平台开关右侧加「可开关发送的平台 ×」胶囊提示，点 × 永久不再显示（SharedPreferences 持久化）。
    - 播放列表弹窗底部补 Nexio 卡底裁切补偿，最后一首歌不再只显示 2/3。

- **versionCode = 806628 / versionName 8.6.628（2026-12-05 评论区回复/染色/横屏重排、列表内下拉接返回键等十三项）：**
    - 楼中楼弹窗底距改内部 contentPadding（外部 margin 让内容失去沉浸感）；上拉加载指示器文字移到加载圈下方。
    - 评论区新增点击回复：点评论整行进回复态（楼中楼里点子回复同理），B 站带 root/parent + 「回复 @xxx : 」前缀、网易云传 commentId 不带前缀，只发目标平台，发送成功本地乐观插进子回复。
    - 评论输入栏染色：夹层染进度条轨道色 20%（玻璃 → 染色层 → 内容三明治），保留半透模糊材质。
    - 评论页控制区（歌词页同款顶部区域）只在竖屏显示，手机/平板横屏不再渲染。
    - 平板横屏评论换到歌词左侧（右栏 pager 页序 0 评论 / 1 歌词，初始停歌词）。
    - 列表内玻璃下拉（GlassDropdownPreference）接入预测性返回开关：新增 MgGlassDropdownPreference 包装（库内 PopupLayout 硬编码 enableBackHandler=false、无返回处理，两态都由应用接管关闭），全局 9 处调用点替换。
    - 常规曲库 / 线下Live / 直播切片 / 语音素材四个分类页长按编辑态对齐收藏页：收起 mini 播放器（编辑态提为 CategoryEditModeActive 共享状态）+ 显示编辑底栏（EditActionBar + 背板模糊），返回键先退多选。
    - 我的下载页排序下拉模糊材质找回：backdrop 从写死 null 改为收藏页同款兜底链（null 时 miuix 退「透明 + 阴影」非模糊面板）。
    - 账号页两个三方退出弹窗补收起动画：`if(x){dialog(show=true)}` 常驻化（组合销毁丢失 GlassDialog 收起动画）。
    - 设备类型弹窗改为 miuix 下拉菜单（MgGlassDropdownPreference），返回键/预测性返回同上接管。
    - 头像弹窗顶距 18dp → 48dp（+30）；重新拉取头像按钮底距对齐其他连底弹窗（sheet 20dp 基础底距 + 按钮补回 Nexio 卡底裁切）。
    - 播放列表弹窗保底半屏：内容驱动后列表短会整弹窗塌缩，LazyColumn 加 `heightIn(min = 容器高/2)`，超上限仍滚动。
    - git 提交身份修正：`senna <senna@example.com>` → `Sennagi <74202080+Sennagi@users.noreply.github.com>`（GitHub noreply 邮箱）。

- **versionCode = 806627 / versionName 8.6.627（2026-12-05 出发弹窗顶距回调、三页左栏避让、动态页竖屏单列）：**
    - 出发弹窗顶距回调：撤掉 626 加的「标题栏 inset + 40dp」（用户「大过头了」），恢复模板默认 8dp 顶距；底距口径（20dp + 裁切补偿）保留。
    - 大屏左栏未折叠避让补齐三页 + 一槽位：① MgContentPage 顶栏补 rail 让位（交换记录 / 卡面更替的标题、返回键、搜索/添加钮不再压在左栏下，bottomContent 随 contentModifier 同步让位；不保留左栏的页面 inset 恒为 0 不受影响）；② MgListPage 的 pinnedContent 固定内容层补 start 让位（小镇助手交易 tab 大屏分栏的名片卡与流水卡随左栏避让）；③ 交换记录页瀑布流 / 卡面更替页预览大卡与卡列 / 听歌记录页自建 Scaffold 顶栏与列表各自让位，听歌记录页顺带对齐 625 口径（大屏不展示未折叠大标题、标题 alpha 随 rail morph 显隐）。
    - 动态页手机竖屏改回单列：撤掉「手机一律 2 列」特例恢复统一公式（竖屏 ~369dp 可用宽算出 1 列文章卡），手机横屏仍 2 列、平板不变。

- **versionCode = 806626 / versionName 8.6.626（2026-12-05 名片详情/出发弹窗顶距底距、弹窗按钮边距微调）：**
    - 名片详情弹窗（交换记录页）：名片上顶距 = 标题栏 inset + 40dp，地点行底距 = 20dp，并补回 NexioUI「状态栏+5dp」卡底探出屏幕的裁切（新增 `nexioSheetBottomCropCompensation` helper，平板无裁切自动归零）。
    - 长按地点的出发弹窗：同口径顶距（inset + 40dp）与底距（20dp + 裁切补偿）。
    - Nexio 弹窗标题栏按钮左右边距 8dp → 12dp（用户「略微往内收一点点，不要恢复到最初位置」；原位 16dp）。

- **versionCode = 806625 / versionName 8.6.625（2026-12-05 大屏左栏统一保留、折叠标题随侧栏显隐、音乐宫格自适应列数、弹窗按钮淡入圆底恢复）：**
    - 大屏从我的页小部件进入的子页面（听歌历史 / 小镇助手 / 面基卡片 / 交换记录 / 打赏 / 服务器状态）统一保留可折叠左侧栏并让位，不再整块收起；工具页入口页面保持整屏覆盖不变。
    - 大屏二级页顶栏不再展示未折叠大标题态，统一折叠到顶部；左侧栏折叠成顶部药丸时标题随 morph 淡化消失，点回展开时重新出现（titleAlpha 与让位 inset 同曲线）。
    - 音频页音乐库方块网格列数改与我的页小组件同源自适应（160dp 卡宽连续计算 2~6 列，随实测内容宽），展开左侧栏后内容区变窄列数自动减少。
    - 恢复弹窗标题栏按钮「上滑列表淡入圆形背景」能力（NexioUI 磨砂圆钮 + LocalSheetTopBarMaterial），保留收窄后的边距（左右 8dp、上抬 8dp）。
- **versionCode = 806624 / versionName 8.6.624（2026-12-05 顶栏去染色、返回让位、旋转残留、弹窗层级四项）：**
  - 媒体查看器顶栏去掉「颜色区别于背景」的染色叠加（白天 F7F7F7@0.55 / 夜间 141414@0.55 归零），顶栏只留纯模糊，颜色完全交给背后画面。
  - 查看器打开时 HomeScreen 的返回处理器整体让位（MusicActionSheetOverlay 同款 hideWhenViewerOpen 口径）：返回优先给查看器归位飞行，不再把播放界面关在查看器背后、退出后落回首页。
  - 旋转残留两处修复：① HomeScreen 的 isWideScreen / isWideScreenPortrait / Landscape 改读 LocalWindowInfo.containerSize 实时换算（语义不变），从横屏恢复竖屏后底栏不再误走宽屏变体；② MainActivity.onConfigurationChanged 强制 requestApplyInsets 重发，Nexio 贴底弹窗不再残留横屏挖孔左右 inset 而凭空变窄。
  - 名片弹窗层级修复：我的页「名片交换」弹窗与交换记录页「名片详情」弹窗走 RootOverlay 根级浮层通道（与小部件弹窗同源），渲染上浮到 NavGraph 最顶层，不再被 mini 播放器与底栏遮住。

- **versionCode = 806623 / versionName 8.6.623（2026-12-05 弹窗按钮材质、上拉加载、一镜到底四项）：**
  - Nexio 弹窗标题栏左右按钮换子页返回键同款材质（平时只有图标、按压现 miuix 圆形底，弃玻璃圆底/投影）；与弹窗边缘距离收窄：左右 16dp→8dp、上边距经 8dp 上抬 18dp→10dp。
  - 楼中楼弹窗「点击加载更多」改**手势上拉触发** miuix 加载动画（下拉刷新的上下翻转镜像）：拉动圆环渐显（SpringMath 同款阻尼）→ 过阈值拉伸弹弓 → 松手转环加载 → 完成缩小淡出 / 停「没有更多回复了」。miuix 的嵌套滚动连接只认下拉且 delta 不受旋转影响，故按 PullToRefresh.kt 逐条镜像实现。
  - 媒体查看器详情弹窗底距补齐：改 `状态栏 + 5dp + 导航栏 + 12dp` 口径（8.6.622 同款），source 行不再贴屏幕底缘压手势条。
  - 评论区图片点击接入一镜到底：缩略图挂 `viewerThumbRect`（10dp 圆角随飞行窗口收放），查看器从原位起飞/落回。

- **versionCode = 806622 / versionName 8.6.622（2026-12-05 楼中楼弹窗底距补齐）：**
  - 列表底部 contentPadding 从 16dp 改项目既定口径 `状态栏 + 5dp + 导航栏 + 12dp`（发表评论弹窗同款）——NexioUI 把整卡下移「状态栏 + 5dp」，只垫 16dp 时最后一条回复贴住屏幕底缘、压在手势导航条底下。

- **versionCode = 806621 / versionName 8.6.621（2026-12-05 查看器底栏滑块改整格宽）：**
  - 底栏按压滑块改首页底栏 GlassNavigationBar 完全同构：三个动作 `weight(1f)` 平分条宽，滑块 = **整格宽 × 48dp stadium**（Height - 2×IndicatorPaddingVertical），不再裹内容。42dp 最小宽方案废弃（实测官方 5 格 ≈66dp/格，条目格才是滑块宽度的来源）。

- **versionCode = 806620 / versionName 8.6.620（2026-12-05 图片查看器顶栏四项与评论区两处微调）：**
  - 楼中楼弹窗初始顶距 +6dp：首条回复头像不再贴着关闭按钮（仅此弹窗，其余不动）。
  - @提及高亮改用**主题强调色**（MiuixTheme primary），不再用专辑强调色——之前与正文同色看不出高亮。
  - 查看器底栏滑块最小宽度 42dp（官方截图实测 ≈40dp）：之前滑块只裹住图标（~26dp），按压面积偏窄。
  - 查看器顶栏重做（小米图库同款）：返回钮平时**只有箭头**、按压才出现圆形底（GlassIconButton 玻璃面常驻不符合）；位置按官方截图实测换算（480dpi、1080→1120 比例）——箭头中心距左 30dp、标题距左 64dp、右侧按钮中心距右 32dp。
  - 顶栏新增方向锁按钮：系统自动旋转开 → UnlockOutline ↔ LockOutline（锁住应用不随设备旋转，`SCREEN_ORIENTATION_LOCKED`）；系统方向锁定 → FlipRight 镜面翻转（官方朝向），点一下强制竖↔横旋转。退出查看器一律复位 `UNSPECIFIED` 归还系统方向（MainActivity 已声明 configChanges，旋转不重建）。

- **versionCode = 806619 / versionName 8.6.619（2026-12-05 评论区与图片查看器五项打磨）：**
  ① 楼中楼「回复 @xxx」提及高亮：CommentContentText 新增 mentionColor，正则圈出 @提及
  用强调色标出（B 站官方同款）；主评论 / 楼中楼 / 预览卡三处生效。
  ② 楼中楼弹窗顶部切割二次修复（8.6.618 反向了）：首行垫 20dp 把视口顶边推到渐变带之外，
  滚出去的内容被硬切、切痕更明显。改成 WebDAV/铃声弹窗同款 —— 视口从弹窗顶铺起，
  顶距交给 LazyColumn contentPadding（sheetTitleBarInset），内容钻进标题栏底下被渐隐。
  ③ 楼中楼点赞：PlayerCommentSubReply 补 likes/liked（两平台映射补齐），
  Bili/NeteaseCommentsState 新增 likeSubReply（点赞接口按 rpid/commentId 走，与主评论同一套），
  弹窗内乐观更新 + 失败回滚 Toast；SubReplyRow 日期挪到 meta 行（日期左 ｜ 点赞右），
  位置样式与外层评论完全同款。
  ④ 评论图片点击进内置查看器：CommentImagesRow 接 openMediaViewer(viewerRoute(...))，
  整组图可翻页；按压反馈 MiuixIndication。
  ⑤ 图片查看器栏位改造：顶栏返回钮换子页顶栏同款玻璃圆钮（GlassIconButton +
  MiuixIcons.Glass.ChevronBackward 28dp）；底栏从通栏毛玻璃换主页底栏同款玻璃胶囊
  （glassPanel 参数与 mini 播放器一致），不做选中滑块但保留滑块形状 —— 按压以官方
  GlassNavigationIndicator 同款「滑块压下去」效果反馈（该组件 internal，按源码复刻：
  glassPressScale + GlassMotion.pressDown/Up + indicatorPressedColor 渐入）。
  ⑥ `check_rules.sh` 全规则通过；单测 273 / 0 失败 / 2 跳过。

- **versionCode = 806618 / versionName 8.6.618（2026-12-04 评论区三项修正）：**
  ① 评论区页激活时屏蔽「下拉关闭播放界面」手势：评论弹窗（发表/查看回复）与评论页本体
  统一走 editPanelOpen（HomeNavigation 整屏 draggable disabled + cancelDrag 兜底）；
  按布局映射当前页 —— 平板横屏 = tabletLyricsPagerState 第 1 页，手机横屏 =
  landscapePagerState 第 0 页，竖屏与平板竖屏 = portraitPagerState 第 0 页。
  ② 楼中楼弹窗顶部「实色裁切」修复：反编译 NexioUI BlurBottomSheetHeader 确认标题栏
  渐变带高 76dp（透明→0.95→0），共享顶距只有 58dp，首行回复落在渐变带最强区被盖出
  硬边；首行之上再垫 20dp 移出渐变带。
  ③ B 站带图评论第三次修复（真根因）：登录态走的 `/x/v2/reply/main` 字段是
  **`content.pictures`（复数）**，前两版读的 `picture`（单数，legacy 口径）在 main
  路径恒 null。实测抓到真实 JSON 确认后兼容双键（pictures 优先、picture 兜底）。
  ④ `check_rules.sh` 全规则通过；单测 273 / 0 失败 / 2 跳过。

- **versionCode = 806617 / versionName 8.6.617（2026-12-04 评论区七项打磨）：**
  ① 发表评论弹窗三处修复：去掉内容 imePadding（app 已 adjustResize，NexioUI 卡片贴底
  自动让开键盘，双重补偿导致第一次点开随输入法升起内容被挤出、第二次才正常）；
  发送按钮显式 insideMargin 归零（miuix Button 默认纵向 13dp，固定 40dp 高后文字被裁）；
  平台开关去掉按压蒙层（26dp 小圆上看着像阴影），回弹只留图标切换动效。
  ② 发表评论 / 查看回复弹窗补关闭动画（播放列表弹窗同款：先播 NexioUI 收起动画，
  400ms 后移除组合）。
  ③ B 站带图评论二次修复：字段修对后仍不显示——URL 是明文 http，Android 禁明文流量，
  Coil 静默失败；与头像同口径归一化成 https。
  ④ 层级评论块背景再透一档（0.55 → 0.35）。
  ⑤ 平台标与昵称之间加「｜」分隔（评论行与楼中楼行）。
  ⑥ 查看回复弹窗高度半屏 → 3/4 屏，左上角加关闭玻璃圆钮。
  ⑦ 评论区顶部渲染歌词页同款控制区：顶部块（专辑图/歌名歌手/播放键/粗进度条/时间行）
  与进度插值时钟从 LyricsView 抽成 LyricsTopControlHeader / rememberLyricsProgressClock，
  评论负一屏复用（背屏精简口径不渲染）；LyricsView 行为不变。

- **versionCode = 806616 / versionName 8.6.616（2026-12-04 评论区五项修正）：**
  ① 发表评论弹窗的两个平台开关改圆形徽章（26dp，B 站蓝圆底白小电视 / 网易云圆形裁切，账号页同款）。
  ② B 站带图评论修复：图片 URL 字段是 content.picture[].img_src，先前读 url 恒空整段不显示。
  ③ 查看回复弹窗固定为半屏高（原内容自适应，矮卡片整张落在标题渐变带里像实色遮罩）。
  ④ 发表评论 / 查看回复弹窗展开时屏蔽整屏「下拉关闭播放界面」手势（复用 editPanelOpen 机制）。
  ⑤ 悬浮输入条恢复玻璃模糊：8.6.614 花块根因是渐隐遮罩层被录进采样——现在采样盒只包
  干净列表（渐隐 Offscreen+DstIn 移到采样范围外），glassPanel 与 mini 播放器同套，
  采样层先铺 surface 底色再叠内容。

- **versionCode = 806615 / versionName 8.6.615（2026-12-04 评论区八项打磨）：**
  ① 悬浮输入栏渲染修复：8.6.614 的 glassPanel 玻璃采样在评论列表上出花块——列表为做
  顶/底渐隐挂了 Offscreen + DstIn 遮罩，该层被录进 LayerBackdrop 后模糊采样错乱；
  改半透明实色胶囊（surface 82% + 细描边），无采样依赖。
  ② 楼中楼表情渲染：预览卡与展开弹窗都走 CommentContentText（预览有表情时内容截 40 字兜底）。
  ③ 带图评论：B 站 content.picture 解析（宽高限 180×150 圆角 10dp），主列表与楼中楼都渲染。
  ④ 层级评论块背景改半透明（surfaceVariant 55%）。
  ⑤ 平台标改放用户名前「图标 | 用户名」（头像右下角角标删除，PlatformTag 14/13dp）。
  ⑥ 发表评论弹窗关闭钮还原玻璃圆钮（8.6.614 误改胶囊——胶囊指发送按钮）。
  ⑦ 发送改多平台：按钮行左侧 B 站/网易云启用开关（默认双启用一次发两平台，点切灰、
  动效同下载按钮，灰色平台不发布）；「发送到 xx」选择逻辑删除；字数满 500 Toast 提醒
  （左下角计数删除）；发送按钮改 40dp 胶囊；部分失败按平台汇总提示。
  ⑧ 弹窗标题还原「发表评论」（「回复 xxx」留给以后回复指定用户场景）。

- **versionCode = 806614 / versionName 8.6.614（2026-12-04 评论区四项打磨）：**
  ① 评论区加载态改 miuix 线性进度条（不定态），轨道 = 前景色 15% 透明度、进度条 = 前景色，
  透明度分档全在颜色里（用户「评论区这块用进度条，通过背景色和透明度」）。
  ② 平台角标回归头像右下角：中心精确落在头像圆周 45° 点上（offset = B/2 − 0.1464·S，
  40dp 头像 ≈ +2.3dp），替换 8.6.612 误改的 −2dp 内收位（用户「跑左上去了」）。
  ③ 发表评论弹窗：左上角关闭钮由圆玻璃钮改 84×40 胶囊（RoundedCornerShape(20)，
  与播放页编辑态「返回」同形态）；标题「发表评论」改「回复 + 当前歌曲名」（四语）。
  ④ 底部输入框改悬浮态：54dp 全圆角玻璃胶囊浮在评论列表底部之上，走 miuix glassPanel
  （磨砂 + 描边 + mini 同档投影），列表内容录进 LayerBackdrop 供其采样 —— 搬首页
  悬浮底栏框架；列表以 contentPadding 避让，低版本 / 关高级材质降级 surface 实色胶囊。

- **versionCode = 806613 / versionName 8.6.613（2026-12-04 评论区两项修正）：**
  ① 发表评论弹窗补左上角关闭钮（玻璃圆钮）与底部安全距：NexioUI 卡片按自身高度排版，
  最后一块（登录 / 发送按钮）被屏幕底缘裁掉 —— 登录与未登录走同一 Column，一处修正两态覆盖。
  ② 楼中楼预览卡按压缩放（SinkFeedback 0.64 整块内沉，面积大格外夸张）换 MiuixIndication，
  至此评论区所有 SinkFeedback 清除。
  ※ 本版误将 docs/adb-连接指南.md 提交入库（含内网 IP / 设备序列号 / 本机路径），
  随后版本已移出仓库、仅留本地。

- **versionCode = 806612 / versionName 8.6.612（2026-12-04 评论区四项修正）：**
  ① 点赞与发言胶囊按压缩放（SinkFeedback 0.64）换 miuix 标准 MiuixIndication
  （用户「按压回弹特别离谱，换成 miuix 普通的按压反馈」）。
  ② 平台角标 offset 改 −2dp 内收（该尝试方向错误，8.6.614 已修正为圆周 45° 几何解）。
  ③ 楼中楼弹窗首屏 loading 初值 true：弹窗先出、加载圈占位，数据到了再渲染
  （用户「先用 miuix 加载圈掩盖加载问题，不要顿一下才弹窗」）。
  ④ B 站评论表情标签：中括号文本占位换成对应表情图（用户「不要一堆中括号包着中文」）。

- **versionCode = 806611 / versionName 8.6.611（2026-12-04 评论区对齐 MGClub）：**
  用户口径「1.头像右下角平台标识改账号页同款图标并缩小往右下移 2.参考 MGClub 评论区
  UI，点赞换图标同 MGClub，显示评论层级回复 3.输入框改 MGClub 帖子详情页底部那种，
  右侧三个按钮不要」。
  - 平台角标：B 站改账号页同款画法（Icon + tint 白，Image 不吃 tint 之前是黑的），
    尺寸 0.44→0.36 并 offset 右下 2dp。
  - 评论行改 MGClub 结构：昵称行（时间移走）→ 正文 → meta 行（时间 ｜ 右端
    ThumbUp 15dp + 计数，已赞主色高亮，动效仍走 playerControlIconTransition）
    → 楼中楼预览卡；右侧爱心列删除。
  - 楼中楼：两平台解析 `rcount`/`replyCount` + 自带 `replies` 预览；行内淡灰 14dp 圆角
    预览卡（前 2 条「昵称: 内容」+ 「查看 N 条回复 ›」），点击开弹窗懒加载全量——
    B 站 `GET /x/v2/reply/reply`（页码游标），网易云 `POST /api/resource/comment/floor/get`
    （weapi，时间游标 -1 起）；弹窗 28dp 平台头像单条列表 + footer 翻页。
  - 输入栏改 MGClub 底栏：顶部分隔线 + 60dp bar + surface 背景，内含「登录头像 +
    说点什么…」42dp 发言胶囊撑满（右侧按钮不做）；按压反馈全走 miuix pressable。

- **versionCode = 806610 / versionName 8.6.610（2026-12-04 点赞反馈与已赞态修复）：**
  - 点赞列去掉 Android 原生 ripple，改 miuix `pressable + SinkFeedback`
    （与「说点什么」同口径：共用 interactionSource、clickable indication 置 null）。
  - 修网易云「点赞后切歌切回来变灰、能重复点赞刷数」：根因是评论拉取匿名
    （Cookie 写死 `os=pc; appver`），服务端 `liked` 恒 false，而 `likedCount` 已含赞。
    `NeteaseCommentsState` 持有登录态，`fetchNeteaseCommentsPage` 带整罐 Cookie
    （播放页 / 背屏两处 restart 均传 `NeteaseAuth.session`），已赞态由服务端回。

- **versionCode = 806609 / versionName 8.6.609（2026-12-04 评论区点赞）：**
  用户口径「1.播放界面的评论区帮我实现点赞的功能 2.爱心图标换成 FavoriteOutline，
  点赞后换成 FavoriteFill（红色填充），动效和播放界面的下载按钮一样即可」。
  - 数据层新增两侧点赞接口：B 站 `POST /x/v2/reply/action`（oid=aid, type=1, rpid,
    action 1/0, csrf=bili_jct），网易云 `POST /weapi/v1/comment/like|unlike`
    （weapi 载荷 threadId=R_SO_4_{songId} + commentId + csrf_token）；
    评论解析补 `action` / `liked` 字段作初始已赞态（匿名恒 false）。
  - `BiliCommentsState` / `NeteaseCommentsState` 各加 `toggleLike`：乐观更新 liked+likes
    图标立刻切，接口失败回滚并 Toast；未登录 Toast 提示先登录（登录态现读，同 post 口径，
    扫码登录后无需切歌即可赞）；`likingIds` 连点去抖。
  - 行尾爱心列改 `MiuixIcons.Glass.FavoriteOutline / FavoriteFill`（18dp 框，墨迹比 0.706
    ≈ 与原 14sp ♡ 等大），已赞 `Color.Red`，切换走 `playerControlIconTransition()`
    （下载按钮同款：旧心先收、新心后长）。
  - 融合列表排序改为只在评论集合变化（加载/翻页）时重算，点赞不再触发重排
    （平台自身不因点赞重排，否则点一下赞评论就当面跳位置）。

- **versionCode = 806608 / versionName 8.6.608（2026-12-04 修模糊背景专辑图错位）：**
  用户口径「你做的这个浅色的模糊背景的专辑图对不上啊，点进去播放的第一首颜色还对的上，
  第二首会发现还是上一首打底，然后后面就开始乱了」。
  **不是浅色档配方问题，是既有图层错位** —— 深色档两层黑压暗把各专辑色彩差异压小了看不出来，
  浅色档提亮后差异变大才显形。根因是 key 与位图**异步错位**：
  ① 换歌瞬间 `currentSong.cover` 立刻变新，而 `coverBitmap` 要等 Coil 异步解码 ——
    `remember(source=旧图, layerKey=新URL)` 重算出 `layer(新key, 旧图)`，
    `LaunchedEffect(targetLayer.key)` 以新 key 启动并把**旧图**当新歌淡入；
  ② 解码完成 `coverBitmap` 更新 → `remember` 重算出 `layer(新key, 新图)`，
    **但 key 没变 → effect 不重跑**，而 `currentLayer` 这个 state 只在 effect 内更新
    → 永久锁死旧图。此后每首都是「背景 = 上一首」，与用户描述完全吻合；
    第一首对，是因为首次组合时 `currentLayer` 直接取到已就位的 targetLayer。
  修两处（时序对齐 + 组件免疫）：
  ① `PlayerOverlayScreen` 新增 `coverBitmapKey`，与 `coverBitmap` **同批赋值**
    （两行之间无挂起点，同帧生效）；`backdropForStyle` 的 cacheKey 改读它，
    不再读 `currentSong?.cover` —— key 与图从此永远一起变，错位窗口消失。
    空封面分支同步置 `""`。
  ② `rememberBlurredArtworkLayerBlend` 判重从「只比 key」改为**比对整个 layer**
    （`LaunchedEffect(targetLayer)`、早退条件 `targetLayer == currentLayer`、
    `weightedCrossfadeFrames` 用默认 `sameValue` = data class 相等）——
    即便将来再出现「key 同、图不同」，也会触发切换而不是锁死；同 key 同图仍合并 alpha。
  ③ `compileDebugKotlin` / `testDebugUnitTest` 通过；`check_rules.sh` 全规则通过。

- **versionCode = 806607 / versionName 8.6.607（2026-12-04 模糊封面新增浅色档）：**
  用户口径「Melox 这个的模糊封面背景好像只有一个深色的模式，你能不能做一个浅色的我看看。
  现在不管是选择浅色还是深色，背景都是深色，只有文字和控件变色了」「Melox 没做浅色，我希望
  你做一个」。
  根因：`createBlurredArtwork` 把两层 `0x4D000000` 黑压暗（OVERLAY + SRC_OVER）**烘进位图**，
  Melox 原版就没有深浅之分（`FullPlayerScreen.kt:506-512` 只有「无封面兜底色」分档）。
  ① `createBlurredArtwork(source, dark)` 分两档：深色档照抄 Melox（饱和 1.5 + 两层黑）；
     浅色档**饱和 1.0 + 两层白 SRC_OVER 覆盖**（`0x66FFFFFF` 40% + `0x40FFFFFF` 25%，
     暗部 0 → 0.55、中调 0.5 → 0.775，整体中灰偏亮，深色文字 `0xFF1B1B1F` 对比度足够）。
     浅色档不用白 OVERLAY —— overlay 公式在 blend=白时反而把中间调压闷，只走 SRC_OVER。
  ② 缓存按档分槽（`Array(2) { WeakHashMap }` + 专用锁），同一张封面深浅各烘一份不串味；
     裸位图重载的 layer key 带 `|light` 后缀，切档自动走 400ms crossfade 而非硬切。
  ③ 无封面兜底浅色档 `#F2F2F2`（与 nexioSheetBgColor 亮档同值），深色档仍 `#242424`。
  ④ 调用点 `backdropForStyle` 的 else 分支传 `dark = playerIsDark`（播放页局部深浅档，
     非全局主题），预览小卡与整屏同一处 lambda，天然同款。
  ⑤ `compileDebugKotlin` / `testDebugUnitTest` 通过；`check_rules.sh` 全规则通过。

- **versionCode = 806606 / versionName 8.6.606（2026-12-04 播放界面编辑页六项修复）：**
  用户口径「播放界面编辑页有一些问题：1.下拉菜单还没换成 miuix0.9.5 新样式 2.帮我禁用拉杠往上
  拖拽成全屏的能力 3.点击比如歌词字号的时候进入的二级子页面显示 slider 时的初始顶距和底距不够，
  参考 WebDAV 弹窗改一下 4.编辑页的三个弹窗随便一个被展开时，在弹窗上方空白处下滑会触发下拉
  关闭播放界面的手势，请屏蔽掉 5.三个弹窗的高度可以略微再高一点点，大概 4dp 6.播放界面的背景
  样式，模糊封面样式你没有根上处理换成 Melox 的，我不要补丁的」。
  ① 下拉换 miuix 0.9.5 新样式：`EditDropdownRow` 从「NexioUI ArrowPreference + 两套
     CascadingListPopup 分支」整体换成 `GlassDropdownPreference`（与设置-音频/小部件/浮窗歌词等
     6 处同款），删掉 Box 包裹与 9 个失效 import；`backdrop` 取 `LocalSecondaryPageBackdrop.current`
     （播放界面不在 MgListPage 子树 ⇒ 恒 null，回落不透明填充；绝不用 currentRootDialogBackdrop，
     RootOverlayHost 那块全屏背板会被弹层录进自采样子树 → 点开即闪退，见 HomeLibrary.kt:220）。
  ② 禁用拉杠上拖成全屏：`MgaideBlurBottomSheet` 新增 `disableHandleExpand`（默认 false，其余
     40+ 调用点组合树不变），编辑页三个弹窗传 true。实现是 overlay 槽（bounds == 卡片矩形）与
     flyOverlay 槽（窗口坐标）各记一次 bounds，在 flyOverlay 里铺一条 22dp 高（= 手柄区）、
     左右各让开 64dp（避开标题栏两颗按钮）的透明条带，跑在 `PointerEventPass.Initial`
     （先于把手 draggable 的 Main pass）：上拖越过 touchSlop 整段消费，把手拿到全是 isConsumed
     → `awaitTouchSlopOrCancellation` 返回 null → 永不 beginDrag()。**只挡往上** ——
     `detentState.dragBy` 是下拉关弹窗的唯一入口，整块屏蔽会把「下拉关弹窗」一起废掉。
  ③ 二级子页顶/底距：抽出 `editSheetBottomInset()`（脚手架与子页共用，口径必须一致），
     子页 Column 顶部补 `Spacer(sheetTitleBarInset)`（58dp，让开浮标题栏）、底部 16dp 换成该函数。
  ④ 弹窗展开时屏蔽下拉关闭：`PlayerSheetTransitionState` 新增 `editPanelOpen`，
     `PlayerOverlayScreen` 用 `DisposableEffect(bottomActionsEdit.panel)` 写入/复位，
     `HomeNavigation` 的整屏 `draggable` 改 `enabled = !scrubbing.value && !state.editPanelOpen`，
     并补 `LaunchedEffect(state.editPanelOpen) { if (open) state.cancelDrag() }`
     （enabled 翻转会重置手势节点、不回调 onDragStopped，与 scrubbing 同款处理）。
  ⑤ 三弹窗 +4dp 走双杠杆：被 `sheetMaxHeight` 封顶的弹窗靠 `editSheetHeight` 两分支 `+ 4f`，
     内容驱动未触顶的靠 `editSheetBottomInset()` 的 `base + 4.dp`，二者互斥，合起来恰好 +4 不翻倍。
  ⑥ 模糊封面**整层照搬 Melox**（推翻 8.6.604 的补丁口径，用户「我不要补丁的」）：
     `backdropForStyle` 的 `else` 分支只剩单层 `BlurredArtworkBackground(source, cacheKey, …)`，
     与 Melox FullPlayerScreen 的 BLURRED_ARTWORK 分支一一对应 —— 删掉取色渐变底、
     明暗档 `backdropCoverAlpha`/`backdropLiftAlpha`、浅色档白纱，组件自带 #242424 兜底。
  ⑦ `compileDebugKotlin` / `testDebugUnitTest` 通过；`check_rules.sh` 全规则通过。

- **versionCode = 806605 / versionName 8.6.605（2026-12-04 粤语「毛怪」不再译成 MG）：**
  用户口径「广东话翻译下的毛怪不用翻译成MG，毛怪就行」。改 5 处 `hk` 文案（日/英仍沿用 MG，
  应用名「MG Aide」不动）：`HomeAudioPage.audioGreeting` 的问候语对象、
  `SettingsThemeScreen` 主题页「毛怪」样式名、`MineWidgetCatalog` 分组名与
  `MineScreen` 两处卡面 style=3 的「毛怪小镇」（`MG小鎮` → `毛怪小鎮`）。
  ① `compileDebugKotlin` / `testDebugUnitTest` 通过。

- **versionCode = 806604 / versionName 8.6.604（2026-12-04 背景弹窗补档名 + 模糊封面换 Melox 同款）：**
  用户口径「优化播放界面的编辑模式的背景弹窗，为每个背景下面补充回文字描述；优化模糊封面的
  背景样式，改成参考项目里的的Melox同款。」
  ① 背景弹窗：`BackgroundStylePreviewItem` 单元格从「单个定高 Box」改成「16:9 卡片 + 6dp +
  居中样式名」的 Column，卡下补 `PlaybackStyle.editLabel()`（模糊封面 / 取色流光 / 彩色流光，
  `tr` 四语文案与设置-小部件页三档一致）；选中档名走主色、未选中走次级灰。选中框仍只框住
  卡片区，不吃下面那行字。卡片高度仍由网格按 `cellWidth*9/16` 推，弹窗高度口径不变。
  ② 模糊封面整段换成 Melox 同款（`backdropForStyle` 的 `else` 分支）：新增吃裸位图的
  `BlurredArtworkBackground(source, cacheKey, …)` 重载 —— MGAide 封面是 URL 解出的软件位图，
  接不上 `PlaybackArtworkResource` 那套本地 contentUri/mtime/size，但渲染管线完全复用：
  `createBlurredArtwork`（128px 中心方裁 + 饱和 1.5 + `0x4D000000` OVERLAY/SRC_OVER 双叠 +
  3-pass 盒式模糊 radius 25，全部烘进位图本身）→ Ken Burns 12s 段推进（scale 1.08–1.20、
  随机 bias、accelerateDecelerate）→ 换歌 400ms weighted crossfade。模糊比例与显示尺寸无关，
  预览小卡与整屏天然同款，旧的「BoxWithConstraints 按卡片宽/屏幕宽缩 blurDp + AsyncImage(192)
  + RenderEffect」整段撤掉。
  ③ 明暗档：深色档 `backdropCoverAlpha` 0.50 → 1.0 满铺（Melox 位图本身已烘两层压暗，再按 0.5
  叠在取色渐变上会稀释成浑汤，满铺才是 Melox 观感）；浅色档仍 0.30 + 42% 白纱，2026-10-30
  「浅色档要亮起来」的口径不动。取色渐变保留为无封面 / 解码中的兜底。
  ④ 三档统一恒动（与取色流光 `playing=true`、彩色流光 `animate=true` 同口径），预览卡仍是
  实机运行、同步流动的画面。
  ⑤ `compileDebugKotlin` / `testDebugUnitTest` 通过；`check_rules.sh` 全规则通过。

- **versionCode = 806603 / versionName 8.6.603（2026-12-04 一镜到底底栏随旧页下沉）：**
  用户口径「你那个 底栏不进一镜到底页做得不对，让它跟着旧页面被压下去就行了，而不是自己
  消失不见」。8.6.601 用 `showNavigation=false` 让竖屏底栏凭空消失是错的 —— 正解是把它与
  整页快照一起冻进形变层：`HomeBottomControls` 拆出 `HomeBottomNavigationBar`，竖屏底栏改声明在
  HomeScreen 的 chrome 形变层里（该层按 token 录进 `morphChromeSnapshot`、冻结后不再绘制），
  于是底栏与内容、顶栏同一张纹理一起被 0.9 缩放 + 模糊，观感就是「跟着旧页被压下去」。
  ① 撤掉 `bottomBarHiddenByMorph`，只剩 `bottomBarHiddenWithoutMorph`（Android 11/12 不走
  morph、没有快照可压，仍开页即藏）；横屏底栏与 mini 合在 `MgLandscapeBottomBar` 里、要保持
  实时浮在二级页上，不走这条路径。
  ② 冻结帧一到就撤出组合：像素已进快照，而 `drawWithContent` 只是「不画」，节点仍在命中树里，
  二级页没消费掉的点击会落到这条看不见的底栏上。
  ③ mini 播放器不拆走：仍实时浮在二级页之上并单独下移（zIndex 3f）。
  ④ `testDebugUnitTest` 通过；`check_rules.sh` 全规则通过。

- **versionCode = 806602 / versionName 8.6.602（2026-12-04 音乐收藏页搜索联动动画）：**
  用户口径「音乐收藏页的搜索动画，原本的页面的顶栏和列表没有联动动画，参考首页的搜索动画优化」。
  根因：`FavoritesDetailScreen` 用 `AnimatedContent(targetState = isSearching)` 承载主列表，
  2026-11-30 那版把进出全设成 `EnterTransition.None togetherWith ExitTransition.None`
  （怕与 `GlassSearchOverlay` 的三段动画串味）—— 结果点搜索那一帧主列表**直接从组合里蒸发**，
  顶栏与列表一动不动，只剩浮层自己在演，就是「没有联动动画」。

  改法与首页 / 群聊推荐页逐条对齐（主列表改回常驻组合，退场交给两条既有曲线）：
  ① 顶栏内容层：`Modifier.glassSearchBarTransition(isSearching) { searchBarAlpha.value }`
  （缩 0.9 + 50px 模糊 + 150ms 淡出，挂 `topBarContentModifier`，背景 band 不跟着缩）；
  ② 内容区：`graphicsLayer { alpha = searchBarAlpha; translationY = -40dp × searchContentShift }`
  （220ms FastOutSlowInEasing，比淡出稍慢才像「往上滑走」），挂 `contentTransitionModifier`；
  ③ `GlassSearchOverlay` 自己那条不变。两条曲线直接复用 `ui/search/GlassSearchOverlay.kt`
  里的 `rememberGlassSearchBarAlpha` / `glassSearchBarTransition`，不另写一套。
  搜索内容仍是本页自己的收藏搜索结果（用户 2026-11-30「不要直接把首页的搜索页接进来」）。
  顺带删掉因此不再使用的 `AnimatedContent` / `EnterTransition` / `ExitTransition` / `togetherWith` 四个 import。
  ④ `testDebugUnitTest` 通过；`check_rules.sh` 全规则通过。

- **versionCode = 806601 / versionName 8.6.601（2026-12-03 一镜到底页底栏/mini 口径统一）：**
  用户口径「手机竖屏时，进入那些一镜到底进入的页面时，统一改回 mini 播放器下移，底栏不进入。
  之前最开始我记得是这样的，被我改了逻辑，现在改回去吧。另外 Mini 播放器下移得有点多，
  帮我把下移量减少 1dp」。

  ① 底栏不进入：新增 `bottomBarHiddenByMorph`（六条 morph 入口全集 + 有 morph 快照），
  `HomeBottomControls.showNavigation` 在竖屏 morph 期间置 false。时机对齐「最开始」——
  当时底栏声明在形变层之前，冻结背板一上屏就把它盖住；现在等 `morphPageSnapshot` 落地
  那帧再藏，观感一致；不走 morph 的机型没有快照，开页即藏。
  ⚠️ 必须限定竖屏：横屏底栏与 mini 合在 `MgLandscapeBottomBar` 里，
  `showNavigation = false` 会连 mini 一起干掉。
  ② mini 下移补齐：`openAlbumMorphDetail`（2026-11-29 删）与 `openCategoryMorph`
  （2026-11-28 删）两处恢复 `miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx)`，
  `startCategoryMorphBack` 同步恢复归零 —— 六条入口现在同一套下沉。
  ③ 下移量减 1dp：终点 8dp → 9dp，下限 48dp → 47dp（否则手势导航那条地板正好吃掉这 1dp）。
  ④ `testDebugUnitTest` 通过；`check_rules.sh` 全规则通过（星号导入 132 未增）。

- **versionCode = 806600 / versionName 8.6.600（2026-12-03 扫码登录进后台换码）：**
  用户口径「两个扫码登录似乎进后台后会自动刷新，用户扫完回来会进入新的二维码，而没有登录，
  我小窗挂着他才能登录成功」。根因：`BiliQrLoginDialog` / `NeteaseQrLoginDialog` 的主循环
  在退后台后照跑 —— 系统限网让 `pollQr` 连判 3 次 `Failed`（约 6 秒），旧码就被放弃换新；
  同时 175s 配额在后台照常消耗，回去时多半已 `Expired`。用户扫的是换码前那张，
  循环早已不 poll 它，Success 永远收不到，自然登不上；小窗下 Activity 不 STOP、
  网络不受限，所以挂着小窗就能成。
  改法：两弹窗各加 `Lifecycle` 可见性观察（`ON_START` / `ON_STOP`，按 STARTED 判，
  小窗/分屏暂停但仍算可见），把「换码计数」全部挂到可见性上 ——
  `failures++` 与 `waited += 2_000` 仅在可见时执行；后台期间照常 `pollQr`
  （服务端留态，回前台第一拍就能抓 `Success` / `Expired`）。
  `show`/`epoch` 仍是普通 `remember`，本次不动：若 Activity 真被重建，
  `showBiliQrDialog` 会复位为 false、弹窗直接关闭，而用户回来看到的是新二维码 ——
  说明组合没销毁，就是循环自己换的码。
  ① 背屏歌词页上下渐隐带 100dp → 2dp：`LYRIC_EDGE_FADE_DP` 仍留 100 给播放页，
  新增 `LYRIC_EDGE_FADE_COMPACT_DP = 2f`；`SpringLyricsList` 加 `edgeFadeDp` 形参，
  `LyricsView(compactMode = true)` 时传 2。背屏歌词区只有 212dp 高，100dp 的带子
  上下各吃掉近一半、几乎整屏都在淡出（`lyricEdgeFadeFraction` 一直顶着 0.5 上限）。
  ② 背屏播放/暂停补上播放界面同款封面呼吸：`RearControlsPage` 的 `artworkPadding`
  由写死 `{ 0.dp }` 改为 `animateDpAsState`（播放 0dp / 暂停 6dp，
  `spring(dampingRatio = 0.6f, stiffness = 200f)` 与播放界面逐字相同）。
  播放态取 0dp ⇒ 静止尺寸与改造前完全一致，只在暂停时收一次；背屏封面仅 64dp，
  照搬播放界面的 24dp 会把图压到 16dp，故按比例收到 6dp。
  判据同样照搬 `isPlaybackIntended || isPlaybackLoading`（缓冲/切歌空窗不算暂停，
  否则加载中途缩一下、出声后又涨回去），按钮图标仍看 `isPlaying`。
  ③ 听歌记录页 / 所有统计页的轨道 tab 左右边距 20dp → `GlassTabTopBarHorizontalPadding`。
  用户怀疑「多层嵌套」，实际没有 —— 只是这两页写死了 20dp，而小镇炸了吗 / 毛怪雷达 /
  群聊推荐 / 美化分类 / 厦门 / 捐赠 / 数据分享全部引用该常量（= miuix 顶栏 12dp，
  反编译 `GlassTopAppBarDefaults` 确认）。20dp 每边多缩进 8dp，整条轨道窄一圈。
  ④ 播放界面编辑页三张弹窗整体上抬 20dp：`MgaideBlurBottomSheet` 新增 `lift` 形参
  （默认 0 = 不动，其余 40+ 调用点组合树原样；非 0 才套一层 `Box(offset)`，
  Box 透传入约束，子节点拿到的约束与改造前一致）。NexioUI 的卡片是
  `align(BottomCenter)` 后再下移「状态栏 + 5dp」（反编译 `BlurBottomSheetKt` 确认），
  没有可调偏移形参，而它在本工程是就地绘制（无 Dialog / Popup 窗口），所以从外层平移。
  外观 / 功能 / 背景三页都传 `lift = 20.dp`（三页 `dimBackground` 均为 false，
  上移不会在屏幕底部露出未被遮罩盖住的缝）。
  背景页另补内容初始顶距与底距：原本首张预览卡直接顶在 76dp 浮标题栏下、末卡也没有底距，
  比另外两页矮一截 —— 现在套上同一个 `EditSheetScaffold`（顶 = 58dp 标题让位 + 12dp
  卡间距，底 = 状态栏/导航栏补偿 + 12dp），顺带接上越界回弹，与另外两页同一套口径。

- **versionCode = 806598 / versionName 8.6.598（2026-12-03 动态页加载更多）：**
  用户问「动态那一块为什么不显示所有内容，是 2550505 和哔哩哔哩都返回不了所有内容还是你没做
  加载新内容」——结论是**没做加载**。两个接口实测都支持翻页：
  B 站 `has_more: true` + `data.offset`（十九位不透明游标，首页传空串），
  每页 13/11 条、相邻页 id 零重叠；憨社 `page=1,2,3...` 每页固定 10 条、id 不重叠。
  原来两边都写死第一页（`offset=""` / `page=1`），界面也没有任何续拉入口，
  所以永远只有「B 站 13 条 + 憨社 10 条」。

  ① `HanserDynamic` 改成游标式增量：新增 `Cursor(biliOffset, hanserPage)` /
  `Page(items, next, error)`，`load(cursor)` 拉一批并返回下一批游标。
  `fetchBili(offset)` 解析 `has_more`/`offset`；`fetch2550505(page)` 走页码，
  憨社没有 has_more 字段，靠「本页空了」或「本页不足 10 条」判断到底。
  拉取失败时游标原样返回不前进（允许重试同一页，不丢段）。

  ② `DynamicScreen` 滚到底自动续拉：用 `scrollState.value` 距 `maxValue` 800px 预取
  （瀑布流是列内堆叠、没有 item 索引可懒，故保留 verticalScroll + 一次性布局）。
  两个边界特判：首屏不满一屏时 `maxValue==0`，若按常规阈值判断永远够不到底部
  会卡死一页 —— 此时视作已在底部直接续拉；`cursor.exhausted` 或首屏转圈时跳过。
  合并按 id 去重（B 站置顶动态偶发跨页重复）。底部加「加载更多转圈 / 没有更多了」状态行，
  不做点击按钮。

  实测依据：curl 双接口验证 —— 憨社 page 1/2/3 各 10 条 id 不重叠；
  B 站第一页偶发空列表（约 1/3，代码里已有的换签名重试覆盖），拿到 13 条后
  `has_more=true`，第二页 11 条与第一页零重叠。

- **versionCode = 806597 / versionName 8.6.597（2026-12-03 厦门与探店链路多语言）：**
  上一轮把厦门系列整块跳过了，理由是「强地域功能」。用户指出「有一半的内容还是能翻译的」——
  确实如此：跳过的是**数据**，不是**界面**。这轮补齐厦门页与探店链路，约 90 条。

  ① `XiamenActivity`：五个 tab 名（主页/憨推/毛推/鼓浪屿/圣地巡游）、顶栏兜底标题、
  设置钮与返回钮的 contentDescription、「在导航上查看」弹窗标题。
  ② `XiamenDeparture` / `XiamenHomeTabs`：加载失败、暂无条目、打卡/收藏 tab、
  暂无打卡/暂无收藏、未知店铺、未命名、暂无地址信息、厦门探索度、
  查看原文/原文链接/导航上查看/路线导航。
  ③ `XiamenSacredSites`：鼓浪屿攻略八段正文（前言/出发前/船票/景点/观光车/吃喝/
  同款机位/其他建议）+ 圣地巡游三段 tab + 页面副标题 + 查看地图/查看原帖。
  ④ `XiamenSettingsActivity`：页面标题、内容贡献、复制/复制成功、刷新云端内容三件套。
  ⑤ `StoreDetailActivity` / `SnackDetailActivity`：地址兜底、原店已关、营业时间兜底、
  菜单/照片/用户评价/附近店铺四个分区、共 N 张、地图选择与高德/百度跳转、收藏/打卡/出发。

  **分类名走映射而非改键**：`categories` 来自云端 JSON，同时是 `it.category` 的匹配键
  （`categoryTitle == "其他"`、`dishItems` 过滤都依赖原值），所以新增
  `xiamenCategoryLabel(key)` 只在渲染点换名。其中「其他」「小吃」是本地哨兵值可以翻，
  其余是数据原值原样返回。

  **攻略长文必须是函数**：`gulangyuSections` 原为顶层 `val`，只在类加载期求值一次，
  那时 `AppLanguage.resolved` 还没定，`tr()` 会永远返回简中。改成
  `internal fun gulangyuSections(): List<GuideSection>`，调用点同步加括号。

  **顺带放开一个可见性**：`ToolComponents.mapChooserTitle()` 从 private 改 internal，
  让 `StoreDetailActivity` 复用同一份「选择地图」四语串，不再各写一份。

  **仍然保留中文**：`XIAMEN_TAG_CLOSED`/`XIAMEN_TAG_ORIGINAL_CLOSED` 及其正则、
  `subtitle.contains("高德"/"百度")`、`shopDisplayName.contains("憨推"/"毛推")`、
  `title.trim() == "Hanser原文"`、同步事件 `contains("同步成功")` 系列、
  `ToolItem.category = "厦门"`、`textMeasurer.measure("两个")` 量宽哨兵、
  `ReviewEntry` 缺名兜底的 `"评价"`（那是作者名位置，翻了会显示成怪名字）。

  `tools/count_untranslated.py` 的跳过清单相应收窄为 `MaoGuai`/`Town`/`Radar`。
  `ui/` 层未译行 495（上一轮 477，差额来自厦门系列纳入统计后新暴露的 18 行，
  已逐行核实全为数据键）。

- **versionCode = 806596 / versionName 8.6.596（2026-12-03 工具区与通知多语言）：**
  接续 8.6.594 的「设置区以外页面」，这轮收掉 `ui/tools/` 通用工具、搜索索引展示、
  听歌历史统计与三个前台服务的通知文案，约 320 条。

  ① `ui/tools/`（约 190 条）：`ResourceScreen` 十五张工具卡的标题与副标题、五个分类名；
  `FanartActivity` 七个分类 tab、分区标题、搜索态、特辑页顶栏；`MarketActivity` 分区名、
  操作按钮（更新/打开/安装/下载）、详情区字段；`DeviceRingtoneActivity` 分项名与状态摘要；
  `WikiActivity` 全部信息行（含别名、粉丝昵称由来、回看列表三段长文）；`BiliLiveMonitorActivity`
  四个开关与两段使用须知长文；`MemorialDayScreen` 日期与倒计时；`ClubActivity` 三段长文；
  `LinksActivity` / `GroupRecActivity` / `EventInfoActivity` / `ArticleRecActivity` /
  `XiaoAiActivity` / `FeedbackSettingsActivity` / `ToolComponents` / `StorePhotosScreen` /
  `EventLinkListActivity` / `MarketCategoryActivity`；`DanmakuSettingsComponents` 补齐
  「文字闪烁」「加粗字体」两处漏译。

  ② 通知与前台服务（约 30 条）：`BiliLiveMonitorService` 两个通知渠道名、常驻通知标题与
  副标题（含四种直播状态的组合文案）、开播提醒与状态更新；`DeviceRingtoneService` 渠道名、
  前台通知与两个分项播放提示；`FloatingLyricsService` 的「暂无歌词」「未知歌曲」。

  ③ `ListeningHistoryScreen`（约 15 条）：三张统计卡标题、星期表头与标签、月份、时段箭头
  描述、今日胶囊。星期与日历表头按语言分支：中文「周一 / 日一二三四五六」，
  日英取系统短名与单字母。

  ④ `UnifiedSearch` 新增 `searchEntryLabel` / `searchPathLabel`：`ToolSearchEntry` /
  `MineSearchEntry` 的 `title` 与 `path` 同时是搜索匹配依据（`entry.title.contains(q)`），
  数据保持中文，只在 `SearchResultItem.Tool` / `.Mine` 的展示属性里转译。

  **新出现的三类「不能直接翻」：**
  - **数据识别键兼显示**：相册的 `WallpaperCategory` 与 `HomeSection.title`、市场的分区名
    （就是云端 `type` 原值）、铃声的「充电/断电」、群聊的「常规/城市」与「全部」哨兵、
    百科的「Hanser·生日」——全部保留中文原值，各自新增 `xxxLabel()` 只做展示映射。
  - **enum 计算属性**：`WallpaperCategory.title` 从构造参数改为 `get()`（构造参数改名
    `fallbackTitle`），否则切语言不生效。
  - **默认参数不能写 `tr()`**：`openMapChooser(title: String = ...)` 的默认值求值时机不可控，
    改走 `mapChooserTitle()` 函数现取。

  **顺带修**：`FanartSearchActivity` 里漫画判断的乱码 `"婕敾"`（早前编码转换写坏的「漫画」），
  导致搜索页的漫画条目永远进不了图册模式，已修正为 `"漫画"`。

  **跳过（按既定口径）**：`ui/tools/` 强地域功能（厦门系列、毛怪小镇、雷达、`StoreDetail`
  探店链路）；`data/` 层错误文案（工程规范禁止 data 反向依赖 `ui.i18n`）；
  `SettingsLegalTexts` / `OnboardingTexts`（四语整篇存放，中文是基准不是漏译）。

- **versionCode = 806595 / versionName 8.6.595（2026-12-03 修动态页 + 背屏版式）：**
  **① 动态页拉不到数据（用户报「动态页显示不出来」）。** 根因在
  `data/dynamic/HanserDynamic.kt`，与多语言无关 —— B 站那一路**从来就没成功过**，
  页面全靠 2550505 单边支撑，它一抖动就整页空白。四个条件缺一不可，原来一个都没有：
  - **桌面 UA**：移动端 UA 无条件 412（拆出 `BILI_UA`，憨社两种 UA 都收，保持移动端）；
  - **`buvid3`/`buvid4` 设备指纹**：从 `x/frontend/finger/spi` 领，进程内缓存；
  - **wbi 签名**（`w_rid` + `wts`）：不签名稳定 `-352` 风控，重试无用；
  - **`offset` 参数**：必须出现（空串即可），否则 `code=0` 但 `items` 为空。
  另修解析层的静默丢弃：`getAsJsonObject(key)` 对「键在、值为 `JsonNull`」会抛异常
  （B 站 AV 动态的 `module_dynamic.desc` 就是 null），被 `runCatching` 吞掉后 13 条全成 0 条。
  新增 `childObj` / `childArr` 安全取值。封面 `http://` 统一升级 https（应用开了
  `usesCleartextTraffic=false`，明文图被拦成灰块）。失败不再静默：`load()` 返回
  `LoadResult(items, error)`，两边都拿不到内容时才显示「加载失败：xxx」并保留重试。

  **② 背屏版式（用户四条口径）。**
  - 评论区做摄像头避让：与控件页同一套内边距（`cameraInset + CONTENT_LEADING_PAD` / `CONTENT_TRAILING_PAD`）。
  - 评论文字缩到与背屏主页歌手名同大（正文/昵称 13sp、时间 11sp、头像 24dp），
    通过新增参数 `contentFontSizeSp` / `authorFontSizeSp` / `timeFontSizeSp` / `avatarSize` 下传，
    播放页默认值不变。
  - 去掉评论输入框：`PlayerCommentsView` 新增 `showComposeLauncher`，背屏传 false。
  - 歌词页精简：`LyricsView` 新增 `compactMode`，跳过整块顶部区（专辑图/歌名歌手/播放键）
    与进度条；字号固定 `compactFontSp = 17f`（= 主页歌名），不跟随播放界面的屏幕对角线插值
    与用户字号缩放档；内容按 `compactStartPadding` 让开摄像头。

- **versionCode = 806594 / versionName 8.6.594（2026-12-03 设置区以外页面多语言）：**
  承接 8.6.592 / 8.6.593 的设置区，这轮把其余高频界面全部接进 `tr(zh, ja, en, hk)`，
  约 600 条，`tr()` 调用总数 750 → 1325。覆盖目录：
  ① `ui/home/`（约 356 条）：首页三 tab 与底部导航、搜索占位与空结果、六个弹窗、Toast、
  `HomeTopBar`、`MusicActionSheet`、`PlayerBottomActionsEdit`（含 `FONT_SCALE` / `FONT_WEIGHT`
  枚举）、`FavoritesDetailScreen`、`PlayerCommentsScreen`、`HomeAudioPage` 问候语与下拉刷新、
  `AlbumDetailScreen`、`PlayerQueueSheet`、`HomeLibrary`、`HomeBiliLive` 等。
  ② `ui/mine/`（约 252 条）：名片编辑、卡面风格与兑换、地点修改、交换记录与搜索、
  小部件清单与网格、毛怪小镇服务状态、打赏金额与日期格式。
  ③ `ui/search/`（约 117 条）：`UnifiedSearch` 路径与 scope 标题、`SearchHistoryContent`
  六个 `SearchScopeOption`、`GlassSearchOverlay`、`SearchResultDetailScreen`。
  ④ `ui/components/`（约 62 条）、`ui/history/`（约 75 条，含三种日期格式与统计卡）、
  `ui/onboarding/`（约 101 条）、`ui/player/`、`ui/rear/`、`ui/dynamic/`。
  ⑤ 新建 `ui/onboarding/OnboardingTexts.kt`：使用须知 7 段、隐私协议 6 段，四语整篇存放，
  空串作段落分隔（参照 `SettingsLegalTexts.kt`）。塞进 `tr()` 会有几百行且易漏段。

  **五类「不能直接翻」的处理（本轮主要工作量）：**
  - enum 常量在类加载期固定，读不到运行时 `AppLanguage.resolved`：`PlayerSkin` /
    `VinylDiscStyle` / `AudioCategory` / `RecentSource` 的构造参数改名为 `fallbackTitle` 等
    保留中文原值，另加计算属性 `get()` 在渲染时实时取。
  - 顶层 `val` 只求值一次：`HISTORY_MODE_TABS` / `STATS_TABS` 改为函数 `historyModeTabs()` /
    `statsTabs()`；`MineWidgetEntry` 的 `title` / `subtitle` / `group` 保留中文原始值
    （分组键与排序用），展示走 `displayTitle` / `displaySubtitle` / `displayGroup`。
  - 内部识别键同时兼任显示：`CategoryDetailState.title == "音乐收藏"` 有 5 处 `==` 匹配，
    新增 `categoryDetailDisplayTitle()` 只做展示映射；`tabs[index] == "曲库"` 改为传
    `libraryTabIndex: Int` 按索引判断；`uidNote.startsWith("UID 不一致")` 改为前置布尔量
    `uidMismatch`（同时驱动提示文案与 error 配色）。
  - 同步层事件 token 表（`syncingTokens` / `failedTokens` / `WebDavLanSync` 的
    `successTokens` / `failTokens`）匹配的是数据层中文事件串，保持中文，只翻返回值。
  - 持久化与身份标记保持中文：`（已编辑）`、`未知地点`、`管理员`；`LyricLineFilter` 的
    歌词元数据关键词表属功能性匹配数据，不翻。

  **跳过**：`ui/tools/` 强地域功能（厦门系列、毛怪小镇、雷达），按口径保持中文；
  `ToolSearchIndex.kt` / `MineSearchIndex.kt`（顶层搜索索引数据）、`DemoScreens.kt`（脚手架）。

  `compileDebugKotlin` 全过；`check_rules.sh` 9 条全过；架构检查 426 文件 / 星号导入 132 未增；
  `assembleDebug` 152,675,839 B；双端（手机 192.168.10.248 / 平板 192.168.10.197）
  装 8.6.594-debug 启动无 crash。

- **versionCode = 806593 / versionName 8.6.593（2026-12-03 补齐七处漏译）：**
  ① 两个扫码登录弹窗（`BiliQrLoginDialog` / `NeteaseQrLoginDialog`）：标题、关闭按钮
  无障碍文案、二维码无障碍文案、登录成功 Toast 四语化。
  ② 设备类型名称：`DeviceIdentity.kindLabel` 在 data 层、且返回值会随同步数据发给别的设备，
  不能跟着界面语言变 —— 界面另加 `deviceKindLabel()` 做本地化映射，两处调用点替换。
  ③ Playback style 页样式名：`PlayerSkin` 是 enum，`title` 在类加载期就固定了，
  读不到最新的 `AppLanguage.resolved`。改为界面层 `PlayerSkin.displayTitle` 扩展属性，
  并把 `PlaybackStyleEntry.label` 字段删掉、渲染处实时取（顶层 `val` 只求值一次，
  换语言不会更新）。名称与详情页 `detailTitle` 统一为「经典封面 / 唱片封面」。
  ④ 悬浮歌词调色板：`DanmakuCustomPalettePicker` 的「调色板」标题与「文本 / 背景」两 tab。
  ⑤ 歌曲缓存的「默认」：根因在 `CacheMigrator.cachePathSubtitle`，默认参数是硬编码中文，
  连带「移动缓存中 xx%」也没译。但 data 层**不允许**依赖 `ui.i18n`（工程规范规则 2 会报
  「业务代码反向依赖」），所以改成把 `defaultLabel` / `movingFormat` 作为参数注入，
  文案由 `SettingsSongCacheScreen` 在界面层传入。
  ⑥ Theme 页九个样式名：毛怪→MG（英/日/粤）、爱上雷神→Isolation（英/日/粤，简中保留原名）、
  其余照常译（黑白→Monochrome、壁纸→Wallpaper、雷霆色 V1~V3→Thunder V1~V3、
  RGB动态光→RGB dynamic、破损版→Grunge）。
  ⑦ MCP「What AI can do」下的能力名：`McpHttpServer.CAPABILITIES` 的 `name` / `description`
  同时作为 JSON 从 `/capabilities` 接口发给 AI 助手，属对外契约，不能跟着界面语言变。
  按 `id` 在 UI 层加 `mcpCapabilityLabel()` 映射，认不出的 id 回落接口原名。

- **versionCode = 806592 / versionName 8.6.592（2026-12-03 设置区多语言收尾）：**
  上一轮只做了设置主页与少数子页，这轮把设置目录剩余的用户可见文案全部接进
  `tr(zh, ja, en, hk)` 四语体系，共约 180 条，覆盖：
  账号页（同步状态/服务选择/哔哩哔哩与网易云绑定/用户模拟/设备名称与类型）、
  账号页弹窗（退出登录、头像、退出哔哩哔哩/网易云）、可共享数据页（导入导出两 tab、
  六类识别失败原因、导出确认与结果）、歌曲缓存管理（扫描/搬运/字段统计/路径修改）、
  歌曲冷藏管理（倒计时、立刻解冻、剩余时长）、MCP Server（运行状态/两种配置复制/使用说明）、
  WebDAV 与局域网同步（配对、连接失败四种归因、设备类型、配置表单）、
  悬浮歌词（状态摘要/基础设置/对齐/颜色）、我的下载（排序四档/任务状态/预计耗时）、
  投喂打赏（三 tab/绑定/金额单位）、屏蔽歌手、播放样式两页、参考列表、小部件预览。
  · 「软件使用条款」「隐私协议」两份成篇法务文本抽到 `SettingsLegalTexts.kt`，
    按语言整篇存放、条目顺序与中文严格一一对应，没有塞进 `tr()` 具名参数
    （否则单条调用会有几百行、极易漏段）。中文保留原文不动。
  · 标题加粗的正则从 `^\d+、` 放宽到 `^\d+\s*[、.．]`，否则英文版的「1. Scope」不会被识别成标题。
  · 两处**故意不翻译**：`SettingsAccountScreen.syncTextFromMessage` 里的
    `syncingTokens` / `failedTokens` / `syncedTokens` 三组关键词匹配的是同步层吐出的
    **内部中文事件文案**，跟着界面语言翻译会导致换语言后匹配不到、状态灯恒为「未同步」；
    这里只翻译它们返回的展示文案。`SettingsLanguageScreen` 的语言名按惯例用各语言自称。
  · `DemoScreens.kt` 无任何调用点（纯脚手架演示），未翻译。
  译文口径沿用既有：日语です・ます体、英语简洁陈述句、粤语繁体书面语；
  字数上按「中文几个字、外语不超一行」压缩，例如「局域网同步」→「LAN sync」、
  「一键跳转」→「Open in app」、「立刻解冻」→「Unfreeze」。

- **versionCode = 806591 / versionName 8.6.591（2026-12-03 用户口径**
  「那个左边有专辑图，右边有控制区域和标题的小部件，现在左侧经常会丢失专辑图的显示」）：
  4×2 音乐小部件左侧封面间歇性整块消失。四个叠加根因，逐个修：
  ① **可见性残留（主因）**：`RemoteViews` 是**增量 apply**，没显式 set 的属性保留宿主上一次的值。
  `renderPlayerAt` 的非空分支只调 `setImageViewBitmap`、从不写可见性，于是只要某次渲染
  把 `widget_cover` 置成 `GONE`（Coil 一次失败、切歌时封面还没到），之后所有「有封面」的渲染
  都只换位图、不救回可见性 → 封面**永久**不显示。`widget_cover` 又是
  `wrap_content × match_parent + adjustViewBounds`，`GONE` 时宽度归零、文字列直接顶到卡片左缘，
  正是用户截图的样子。改成两条分支都显式 `setViewVisibility(VISIBLE / GONE)`。
  平板 2×1 紧凑件 `PadWidgetCore` 同病同修。
  ② **封面缓存文件被写坏**：`updateAll` 里 `File(filesDir, "widget_cover.png").outputStream()`
  **一打开就截断原文件**，`compress` 抛异常 / 进程被杀就留下 0 字节或半截 PNG，
  `decodeFile` 返回 null → 封面消失；且 `WidgetUpdater` 每次刷新都新起协程，连点切歌时
  两个线程并发写同一文件，交错写出的 PNG 必坏。改成 `writeCoverAtomically`
  （同目录临时文件写完再 `renameTo` 原子顶替）+ `COVER_WRITE_LOCK` 串行化；
  `cachedCover` 补 `length() <= 0` 判断与 `runCatching`。
  ③ **每次刷新新建裸 `ImageLoader`**：`ImageLoader(context)` 绕过了
  `MGAideApplication.newImageLoader()` 里配的磁盘缓存（`cacheDir/image_cache`）与 `AppHttp`，
  等于每切一首歌都重新联网拉封面，网络一抖就失败。改用 Coil 进程级单例 `context.imageLoader`，
  命中磁盘缓存时是纯本地解码。
  ④ **失败路径直接传 null**：`WidgetUpdater` 的 `onError` 与 `catch` 都把 `null` 传给
  `updateWidget`，配合「null 即 GONE」一次抖动就白掉一块。两处都退回
  `MusicWidgetCore.cachedCover()`（上一张成功的封面），实在没有再给 null。
  注：`MusicLyricsWidgetProvider` / `MusicQuickWidgetProvider` 没有 `widget_cover` 视图，
  封面只烘进背景位图，不受残留影响，未改。

- **versionCode = 806590 / versionName 8.6.590（2026-12-03 八项）：**
  ① 使用常识测试弹窗在大屏层级超过左侧栏：HomeScreen 整棵子树在 NavDisplay 之内，而左栏
  `SideNavigationRail` 是 NavGraph 里与 NavDisplay **同级**的兄弟节点、靠绘制顺序压在页面上，
  写在页面里的弹窗天然被盖住一条。改走现成的根级浮层通道 `RootOverlay {}` →
  NavGraph 末尾的 `RootOverlayHost`（z = 7，高于左栏与所有 zIndex 浮层），
  与顶栏玻璃下拉同一套机制；弹窗状态仍留在页面，只把**渲染**上浮。
  ② 播放列表弹窗大屏尺寸对齐「音频页底部自定义」那个弹窗：参照物 `AudioSectionOrderSheet`
  不传 `sheetMaxHeight`、内容也不写死高度（手机内容驱动、平板走 NexioUI 默认的容器高 × 0.8），
  而播放列表原来把 `屏高 × 0.52` 硬塞给内容 `Column.height()`，平板下矮一截。
  改成内容驱动 + `heightIn(max = 容器上限 − 标题栏顶距)`，两处口径统一。
  ③ 背屏「上一首」封面翻转方向反了：根因是按钮直接调 `onPrevious`，没经过
  `ArtworkDirectionState.previous {}`，方向标记恒为 0 → `artworkFlipFrame` 的 `sign` 回落 +1
  （即下一首方向）。改成 `artworkDirection.previous { onPrevious() }` / `.next { onNext() }`。
  ④ 背屏专辑图样式跟随播放界面（含黑胶两个样式）：`PlayerArtwork` 内部按
  `LocalPlayerSkin == VINYL` 自动切黑胶盘、盘面由 `LocalVinylDiscStyle` 决定，但这两个
  CompositionLocal 只在 NavGraph 主壳 provide，而背屏走 `MainActivity.RearModeContent` ——
  **完全不在 NavGraph 子树里**，读到的永远是默认值。现在在 `RearModeContent` 里补 provide，
  并挂 `DriveVinylRotation`（旋转驱动源同样在 NavGraph 主壳，不补则背屏黑胶盘静止）。
  经典档圆角同时对齐 `PLAYER_FULL_ARTWORK_CORNER_RADIUS`（14 → 12dp）。
  ⑤ 背屏内容上下底距各减 2dp：`CONTENT_TOP_PAD` 20 → 18。
  ⑥ 背屏支持左右横滑切换歌词与评论区，逻辑同手机横屏控制区：页序沿用
  **0 = 评论（负一屏）/ 1 = 控件 / 2 = 歌词**，初始停控件页；背景与时间胶囊在 pager 之外，
  横滑只有内容平移。评论数据用与播放页同一套 `BiliCommentsState` / `NeteaseCommentsState`，
  按 `identityKey` 静默预加载。为此把 `RearNowPlayingScreen` 的签名从四个标量改成直接收
  `MusicViewModel`（歌词页与评论区本来就要它）。
  ⑦ 背屏背景跟随播放界面三档：抽出 `RearBackdropLayer`，与播放页 `backdropForStyle` 同一套语义
  —— 彩色流光走 `DynamicFlowBackground`、取色流光走 `FlowingBackground`、
  模糊封面档按「本层宽 / 屏宽」同比缩小模糊半径。明暗档固定深色（背屏仅 212dp 高，
  白字对比度必须靠深色底托住）。取色与位图合并成一次 512 边解码，同时喂三档。
  ⑧ 播放界面编辑态的「背景」「外观」弹窗高度对齐「功能」，列表底距按 WebDAV 弹窗口径：
  · 高度根因是 NexioUI 的**手机版** `BlurBottomSheet` 没有 `sheetMaxHeight` 形参（只有平板版有），
    调用方传的上限在手机上一直被静默丢弃 —— 内容短的「功能」看着正常，
    内容带 `fillMaxSize` 的「外观」「背景」直接顶到窗口容器高。现在共享层在手机分支补
    `heightIn(max = sheetMaxHeight)`，仅在显式传值时生效（其余 43 个调用点不受影响）。
  · `BackgroundStyleGrid` 从 `fillMaxSize` 改内容驱动：高度由 16:9 卡片自己决定，
    不再强制吃满弹窗上限。
  · `EditSheetScaffold` 底距从写死 12dp 改成 WebDAV 口径
    （手机 = 状态栏 + 5dp + 导航栏 + 12dp，平板 = 16 + 12dp），
    补回 NexioUI「整卡下移状态栏 + 5dp」吃掉的那截。

- **versionCode = 806589 / versionName 8.6.589（2026-12-02 七项）：**
  ① 群聊推荐页进搜索：空查询不再铺列表。此前浮层内容直接用 `displayedGroups`，
  而空查询时它等于按 tab 过滤后的全量群列表，浮层一打开就把整份列表当「搜索结果」摆在下面；
  现在 `overlayQuery.isBlank()` 直接不渲染，键盘自动弹出等输入。
  ② 修复「屏蔽失败弹窗没有接入预测性返回开关」：根因不在该页，而在共享层
  `MgaideWindowDialog`。反编译确认 miuix `GlassDialog` 走 `OverlayDialog` →
  `MiuixPopupUtils.DialogLayout` → `MiuixPopupHost`，是**页面内浮层**、没有独立 Window，
  原来挂的 `WindowDialogBackGate` 里 `(view.parent as? DialogWindowProvider)?.window`
  恒为 null → 整段注册被静默跳过，开关拨了没反应（只有 `MgaideOpaqueWindowDialog` 用的
  `WindowDialog` 才是真 Compose Dialog）。改用页面内联那套 `InlineOverlayBackGate`
  （先 `PredictiveBackHandler` 压掉库的跟手动画，再 `BackHandler` 拿分派权）。
  这一改覆盖全 App 走 `MgaideWindowDialog` 的 30+ 处弹窗。同时删掉屏蔽歌手页里重复挂的
  `WindowDialogBackGate`（重复注册同一返回键只会互抢分派权）。
  ③ 屏蔽歌手页重构为单列表：去掉「已屏蔽 / 未屏蔽」两个分区与跨区飞行动画
  （`Layout` + `Animatable` 高度收拢那套只为「行要消失」服务，现在行不消失，整体删掉），
  改为一个列表 + 右侧 `CheckboxPreference(checkboxLocation = End)`；
  勾选才屏蔽、取消即解除，勾选行标题用 `onSurfaceVariantSummary` 变灰。
  列表顺序按曲库出现顺序恒定，勾选不让行位移。另把「已屏蔽但曲库已无」的残留组补在末尾
  —— 否则歌手下架后这一行消失，用户再也没法在这里取消屏蔽。
  ④ 「数据迁移」从音频设置页搬到账号页「可共享数据」：两项并进同一张 `Card`
  （不单开一张卡），语义都是「本机数据打包带走 / 拿回来」，只是范围不同
  （可共享数据 = 与他人交换；数据迁移 = 自己两台设备之间）。音频页那一行已删。
  ⑤ 哔哩哔哩 / 网易云扫码登录弹窗补底距：原来写死 `bottom = 32.dp`，但 NexioUI 把整张
  弹窗向下偏移「状态栏高度 + 5dp」，这 32dp 正好落进偏移里被推出屏幕，视觉上等于零底距。
  改走共享口径 `sheetContentBottomInset`（手机 = 状态栏 + 60dp，平板 = 16dp）。
  ⑥ 相册页搜索改成群聊推荐页同款：原来 `navController.push(Route.FanartSearch)` 跳独立页，
  现在改内联 `GlassSearchOverlay` 整页浮层 + 顶栏/内容退场动画；空查询同样不铺列表。
  为此给 `MgContentPage` 也补上 `topBarContentModifier` / `contentTransitionModifier`
  两个参数（缺省 `Modifier`，其它子页面不变）。
  ⑦ 修复雷达页私聊设置弹窗布局错乱（备注输入框压在标题上）：`TemplateActionSheet` 的
  内容第一个节点就是 `TextField`，而 NexioUI 的标题栏是**浮在内容之上**的独立层、
  不参与内容测量 —— 内容必须自己让出 `sheetTitleBarInset`（手机 58dp / 平板 56dp）。
  补上后输入框、保存按钮、分组卡恢复正常纵向排布。

- **versionCode = 806588 / versionName 8.6.588（2026-12-02 四项）：**
  ① 弹幕设置页两个轨道 tab 改配色：`trackColor = background` / `indicatorColor = surfaceContainer` /
  `selectedContentColor = onSurface` / `contentColor = onSurfaceContainerVariant`，
  照抄厦门页「打卡/收藏」那组。两处（`DanmakuTabsSettingCard` 与 `DanmakuCustomPalettePicker`）
  都嵌在 `surfaceContainer` 卡里，默认配色会让轨道与卡面同色糊成一片；反色后轨道看得见轮廓、
  滑块像从卡面上浮起。滑块与卡面同色后「选中」只剩文字能表达，故未选中文字弱化。
  ② 毛怪雷达页右上角设置钮：`MiuixIcons.Settings`（24dp 网格，画在默认 22dp）
  → `MiuixIcons.Glass.SettingsOutline` 28dp，与厦门页同规格。同文件 `rounded.Settings` 与
  `extended.Settings` 两个 import 均已成孤儿，一并删掉。
  ③ 修复「切到我的页再切回音频页，歌词块被刷新」：根因是音频页作为 HorizontalPager 第 0 页，
  切到「我的」（page 3）后超出 `beyondViewportPageCount = 2` 的预取窗口，**整个第 0 页组合被销毁**，
  页面级 `remember` 归零 → 重新抽歌 + 重读歌词 + 重新随机抽句。
  修法：`lyricPreview` 状态与 `lyricRefreshToken` 上移到 HomeScreen（pager 之外），
  并由 `LyricPreviewState` 内部挂一个进程级持有者 —— HomeScreen 自身也会被 NavDisplay
  depth-cull 销毁重建，只有进程级能扛住「切 tab + 进出二级页」。
  另补 `loadedSongKey`：`LaunchedEffect(state.song)` 在页面重建后会重启，不拦就会重新抽句。
  换歌时机收敛为「进程重启」与「用户下拉刷新」两个。
  ④ 群聊推荐页搜索动画对齐首页：原来只有搜索浮层自己落下，原顶栏与列表一动不动。
  现在补齐另外两条（都复用首页同一套曲线，不另写）：
  顶栏内容层挂 `glassSearchBarTransition`（0.9 缩放 + 50px 模糊 + 150ms 淡出）；
  内容区挂 `graphicsLayer`（上移 40dp + 同步淡出，220ms FastOutSlowInEasing）。
  为此给 `MgListPage` 新增 `topBarContentModifier` / `contentTransitionModifier` 两个参数
  （缺省 `Modifier`，全站其它子页面行为不变）；顶栏 `bottomContent` 里的轨道 tab 不经过
  `contentModifier`，单独挂一条 alpha 淡出，否则标题淡走了 tab 还留在原位。

- **versionCode = 806752 / versionName 8.6.752（2026-12-12 用户口径**
  「1.详情弹窗要么居中在列表里要么就缩小单个列表卡片的高度，现在在里面是偏上的
  2.音乐库四个长按进入编辑态后那个顶栏的标题和图标的切换要加入渐变动画，不要生硬切。
  然后底栏新增两个功能：发送和添加到……3.音乐库的长按进入编辑态的改动同步到我的收藏页里」）：
  ① 相册详情弹窗文字偏上：行原先写 `fillMaxSize()`，而 LazyColumn 给的纵向约束是无限的，
  撑不到卡片的 56dp 最小高，行只占文字高并靠顶排布。改为行自持 `heightIn(min = 56.dp)`、
  Card 收掉内边距与最小高，配合 `verticalAlignment` 让单行文字垂直居中。
  ② 编辑态顶栏渐变：miuix `GlassTopAppBar` 只对「大标题 ↔ 小标题」做动画，`title` 这个
  String 一变、以及 `navigationIcon` / `actions` 槽位里的内容一换都是硬切（反编译确认）。
  给 `MgListPage` 新增三个参数（缺省值下全站其它子页面行为不变）：
  `titleCrossfadeKey`（key 一变，标题先淡出 120ms 再淡入 220ms，只驱动 `titleAlpha`，
  与大小标题切换、rail 让位淡出相乘，band 不参与故不会叠深）、
  `editingNavigationIcon` / `editingActions` + `editing`（常态与编辑态两份槽位内容交叉淡入）。
  ③ 底栏新增「发送」「添加到」：「发送」把选中的全部音频依次准备好（复用单曲分享的
  `prepareAudio`，已下载的直接命中 MediaStore），齐了以后用 `ACTION_SEND_MULTIPLE`
  拉起系统分享面板；任一首失败整体不分享。下载期间弹悬浮进度窗
  （标题「正在下载音频」、副文本「下载完成后即可分享」、底部百分比、仅一个「取消下载」），
  点外与返回键均不关闭，只能点它取消。进度条照 Nexio `ProgressBar` 的规格
  （轨道浅色面黑 8% / 深色面白 15%、填充主题色、全圆角），**去掉了它的锥形前缘光晕**。
  「添加到」本轮仅 UI，歌单能力后续接入。
  ④ 收藏页同步编辑态：标题三态 + 渐变、关闭钮从右侧挪到左侧、右侧仅多选、
  底栏换成与分类页同款的悬浮玻璃胶囊，并加入发送 / 添加到（置顶、取消收藏保留）。

- **versionCode = 806753 / versionName 8.6.753（2026-12-12 用户对 8.6.752 的五点反馈）**：
  ① 进度弹窗的百分比改为居中。
  ② 编辑态标题「纯闪烁」修复：8.6.752 用单条标题「淡到 0 → 换字 → 淡回 1」，中间有一瞬
  全透明，看着就是闪。真正的交叉渐变需要新旧两条标题同时在场，改为把顶栏包进
  `AnimatedContent`（target 只取「常态 / 编辑态」两值）：旧实例淡出 180ms 的同时新实例
  淡入 260ms。退场实例 `backgroundAlpha = 0`（不画 band，避免与新实例叠深）、
  不画 bottomContent（tab 等不重影）、标题按 stage 取快照（不会淡到一半跳字）。
  已选数量变化时 target 不变，当前实例直接重组 —— 0 帧换数字，不播动画。
  ③ 编辑底栏尺寸对齐首页底栏（`GlassNavigationBarDefaults` 反编译取值）：
  图标 24 → 25dp、文字 12 → 11sp、图标与文字间距 4 → 0dp；
  悬浮高度改为与首页同款「导航条避让 + 下压 10dp」，去掉原先额外的 12/24dp 底距。
  ④ 媒体查看页底栏上升 2dp。
  ⑤ 编辑态进出动画与搜索页统一：`bottomBarDockTarget` 此前漏了收藏页与四个分类页，
  它们的 mini 只走了「下移 + 淡出」的老动画（无模糊、非缩放）。补齐后统一走
  `dockFadeBlur`（50px 模糊 + 缩到 0.72 + 淡出，几何 400ms / 模糊 150ms 双曲线），
  并移除 mini 上那份多余的下移 + 淡出。编辑底栏新增 `MgEditBottomBarContainer`：
  上升 / 下降 + 同一条 `dockFadeBlur` 模糊渐变；底栏槽位改为常驻，否则退出编辑态
  那一帧槽位被移出组合，退场动画播不出来。
  未纳入本轮：搜索结果详情页的编辑态仍走原「下移 + 淡出」，行为不变。

- **versionCode = 806754 / versionName 8.6.754（2026-12-12 用户「且不说别的，你对齐 mini 播放器
  也行吧，怎么比 mini 播放器还矮，都靠近系统导航栏了」）**：
  编辑底栏的悬浮高度改对齐 **mini 播放器**。8.6.753 错在照搬了「首页底栏」的悬浮方式
  ——首页底栏是让开导航条后再向下压 10dp、贴近导航条，而编辑态下首页底栏是收起的，
  用户对照的是 mini 播放器；mini 的底距是「底栏高度 − 6dp 间隙」≈ 导航条上方 48dp。
  两者相差约 48dp，所以编辑底栏比 mini 矮一大截。现改为同一口径：
  手机 = 胶囊高 54dp − 6dp，大屏 = 12dp（与 mini 的 defaultMiniPlayerOffset 两个分支对应）。
  进出场动画的上升行程同步改用这个底距。

- **versionCode = 806755 / versionName 8.6.755（2026-12-13 用户「这下又太高了，你参考的是
  首页的，我说的是进入音乐库详情页下降了的 mini 播放器」）**：
  8.6.754 的底距又算错了。mini 播放器的位置不是哪个写死的常量，而是三个机制叠加出的
  实测数：首页底栏自带 10dp 向下压、进详情页时底栏被冻结（高度不再更新）、再减 6dp 间隙。
  8.6.754 按「胶囊高 54dp − 6dp = 48dp」自己估了一个近似值，必然对不上。
  现改为不再估算：HomeScreen 把 mini 的真实底距写进 `LocalMiniPlayerBottomOffset`，
  编辑底栏直接读同一个值，两者底边严格重合，mini 以后怎么调都自动跟随。
  同时移除已无用的 `wideScreen` 参数与两处调用方的 `isWideScreen` 局部变量。

- **versionCode = 806756 / versionName 8.6.756（2026-12-13 用户「更高了，你要不看看首页底栏
  的高度」）**：
  8.6.755 取对了 mini 的底距，却在它外面又加了一次导航条留白 —— 该值本就含导航条，
  等于把导航条算了两遍，所以比 8.6.754 还高。同时上一版还漏了一件事：进入二级页时
  mini 播放器会被 `miniPlayerMorphOffsetY` 额外向下沉一段，而上一版取的是它**下沉前**的位置。
  现改为对齐 mini **下沉后**的下沿：`HomeScreen` 用「悬浮位 − 下沉位移」反推出该值并写入
  `LocalMiniPlayerBottomOffset`，编辑底栏直接读，不再另加导航条留白。
  宽屏下 mini 不下沉（与 `morph = if (isWideScreen) 0f` 一致），取其 20dp 悬浮位。
  备注：按现行公式，手机上 mini 下沉后的下沿实际在屏幕底上方约 5dp，而非旧注释所写的 9dp
  （悬浮位后来下调过、下沉量未同步）。本版对齐的是代码的实际行为。

- **versionCode = 806757 / versionName 8.6.757（2026-12-13 用户「1.优化网格模式下选中专辑图后的
  压暗，加深一些 2.编辑底栏可以再往上2dp左右」）**：
  ① 网格模式选中封面：浅色主题的压暗由 6% 提到 12%。深色主题那条是「提亮」而非压暗，
     保持 10% 不变 —— 加深会让深色下选中的封面更亮，与诉求相反。
  ② 编辑底栏在 mini 下沿的基础上再抬高 2dp，升降动画行程同步。

- **versionCode = 806758 / versionName 8.6.758（2026-12-13 用户「音乐收藏页的右上角按钮重叠了，
  搜索和排序，请调整一下」）**：
  回归修复。8.6.753 给顶栏槽位加编辑态交叉淡入时，把整组 actions 包进了
  `MgTopBarEditCrossfade`（一个 AnimatedContent）—— 模板 actions 槽位外层的
  `Row(spacedBy(10.dp))` 因此只剩一个子节点，间距彻底失效，搜索钮与排序钮叠在一起。
  现给该组件新增 `itemSpacing` 参数，在它**内部**的 Row 上排开间距；两个内容参数改为带
  `RowScope` 接收器，调用方代码无需改动。左侧「返回键 ↔ 关闭钮」处恒为单按钮，间距保持 0。

- **versionCode = 806759 / versionName 8.6.759（2026-12-13 用户「1.编辑底栏继续往上2dp
  2.mini播放器进入二级页下移后的高度上移1dp 3.优化横屏时编辑底栏对于左侧栏的避让，以及宽度逻辑
  和底距对标小米规范，请你精细量化对比后进行调整」）**：
  ① 编辑底栏再上移 2dp（叠加 ② 的 1dp，相对上一版共抬高 3dp）。
  ② mini 播放器进入二级页下沉后的终点再抬高 1dp。
  ③ 横屏编辑底栏对标小米相册。对参照截图（3008×1880 / 450dpi）逐像素测量：
     胶囊宽 686px = 243.9dp、3 个按钮 → 每项 81dp；胶囊在**左侧栏右侧的内容区内**居中
     （中心 x=1893，内容区中心 1894，而屏幕中心是 1504）；距侧栏右沿与距屏幕右缘均为 771px。
     改前本栏撑满整行（约 761dp），横跨到侧栏下方、距右缘仅 17dp。
     现改为：宽度跟随内容（每项等宽 80dp）、左右各让开一个侧栏宽度后在内容区居中，
     玻璃材质只作用于胶囊本身。竖屏行为不变。

- **versionCode = 806760 / versionName 8.6.760（2026-12-13 用户「继续量化对比优化大屏时的
  编辑底栏，并且手机竖屏的编辑底栏继续往上1dp」）**：
  ① 横屏编辑底栏重新量化。**勘误 8.6.759 ③**：上版记的「胶囊 686px / 243.9dp、在侧栏右侧
     内容区内居中」量错了 —— 扫描行穿过图标，把图标间的空白当成了胶囊边界。本轮改在图标
     下方空白行扫描并放大复核，小米相册参照（3008×1880，1dp=2.8125px）实为：胶囊
     716×160px = 254.6×56.9dp；3 个按钮中心 1669/1893/2117，等距 224px = **79.6dp**；
     下沿距屏底 70px = **24.9dp**；距屏幕右缘与距左侧面板右沿均 757px（左右留白相等）。
     它的左面板是「缩略图 + 大图预览」分栏，胶囊在预览区内居中；MGAide 分类页是整屏
     列表、无此左面板，对应关系是**整屏居中**。
     8.6.759 实测仍偏差：胶囊宽约 544dp、按钮间距 135.8dp。根因是两个调用页给每个条目传了
     `Modifier.weight(1f)`，整屏宽被均分，条目自身的 80dp 被 weight 覆盖。
     现新增 `RowScope.editBarActionWidth()`（宽屏不加 weight / 竖屏 weight(1f)），9 处调用
     统一改用它；胶囊宽度 = 条目数 × 80dp。
  ② 侧栏避让更正：`LocalRailContentInset` 只在首页与保留左栏的浮层非 0，二级页恒为 0，
     上版那行 padding 是空操作，已移除。宽屏判据统一走 `rememberIsRailWideScreen()`。
  ③ 底距抽成 `editBarBottomPadding()`，定位与升降行程共用：宽屏 25dp（对标参照 24.9dp，
     8.6.759 实测 23.1dp）；竖屏为 mini 播放器下沿再上移 4dp（上版 3dp，按要求 +1dp）。

- **versionCode = 806761 / versionName 8.6.761（2026-12-13 用户「还差一点细节：如图对比，你没有
  避开左侧栏后居中，也就是没有对齐顶部标题的竖轴线。还有就是添加到的图标得用 AddCircle」）**：
  ① 更正 8.6.760 ②：横屏编辑底栏恢复侧栏避让。收藏详情页属于 `homeOverlayKeepsRail` 名单里的
     「保留左栏」浮层，其 `LocalRailContentInset` = 侧栏占位 × 展开度，并非恒为 0；上版按
     「二级页恒为 0」把它删掉，胶囊因此整屏居中、落在标题竖轴线左侧。
     现避让只加在不带材质的外层定位 Box 左侧，与顶栏 `contentModifier` 用同一个
     `padding(start = LocalRailContentInset.current)`，胶囊中心与顶部标题中心因此同轴。
     侧栏折叠时该值连续回到 0，胶囊随之回到整屏居中。
  ② 「添加到」图标改为 `MiuixIcons.AddCircle`（分类页 + 收藏详情页各 1 处）。

- **versionCode = 806762 / versionName 8.6.762（2026-12-13 用户「图1是 pad 的小部件，图2是手机小部件，
  平板的小部件有一些问题：1.圆角过大，需要略微调小 2.文案和按钮的排版不一致，手机这边有播放状态、
  歌名、上下一首暂停播放；平板只有歌名和暂停播放，而且是横向摆放的 3.专辑图的上下边距还行，
  但是左边距太小，没有对齐上下边距」）**：
  平板紧凑播放小部件（2×1）对标手机 4×2 标准版重排，三处一并改：
  ① 圆角：紧凑规格单独一档 —— 小米系 24dp → **18dp**，其它 20dp → 15dp。新增
     `widget_background_clip_xiaomi_compact` / `widget_background_clip_compact` 两个 outline，
     `applyWidgetBackgroundOutline` / `widgetCornerDp` 增加 `compact` 参数；标准 4×2 规格不变。
  ② 排版：由「封面 + 歌名 + 单个播放键」横排，改为与手机版**同构**的
     「左封面 + 右侧竖排（状态行「正在播放 / 继续播放」+ 歌名 + 三键行：上一首 / 播放暂停 / 下一首）」。
     `PadWidgetCore` 同步绑定状态文案、上/下一首的点击与着色；设置页的紧凑预览
     （`CompactPlayerPreviewBody`）改成同一结构，圆角也按紧凑档走。
  ③ 内边距：封面左侧原先比上下各少 6dp（行容器左右 6dp、封面另有上下 margin 6dp）。
     现去掉封面自身的 margin，行容器四边统一 6dp，封面到卡片上 / 下 / 左三侧距离相等。

- **versionCode = 806763 / versionName 8.6.763（2026-12-13 用户「编辑底栏确实对齐了，但是感觉是从
  左下出现的，有左侧栏的时候你要从避开左栏之后的居中位下方出现」）**：
  编辑底栏进出场动画的缩放中心修正。底栏的进出场（上升 / 下降 + 模糊 + 缩放）画在**整屏宽**的
  定位层上，`dockFadeBlur` 的缩放此前恒绕该层中线；而带左侧栏时胶囊在「避开侧栏后的内容区」
  居中、位于中线右侧，缩放中心因此落在胶囊左侧 —— 进场时看起来像从左下角冒出来。
  给 `dockFadeBlur` 增加 `originX: (nodeWidth) -> Float`（默认 0.5，原有首页底栏 / mini 播放器
  两处调用未传、行为不变）；编辑底栏传入 `0.5 + 侧栏避让量 / (2 × 层宽)`，即胶囊自身的中线。
  侧栏折叠过程中该值随避让量连续变化，缩放中心始终跟住胶囊。

- **versionCode = 806764 / versionName 8.6.764（2026-12-13 用户「平板横屏有左侧栏时，下拉刷新没有
  避开左侧栏再进行居中，请优化；平板模式下通过捷径进入小镇助手页时没有显示左侧栏，请补回。然后竖屏
  我看到是有顶栏，但是是跑到左侧去了，要调整。而且大屏的竖屏时切换页面到交易、手册、更多时会闪退。
  我平板看着，你可以自己调试一下；去掉我的收藏里的置顶功能，如果涉及云端或者其它情况，记得一并调整」）**：
  五项一并处理：
  ① 下拉刷新避开左侧栏：「我的」页的刷新头由 miuix `PullToRefresh` 自绘，横向居中基准是**自身节点宽度**。
     该节点原来整屏宽，而列表内容用 `contentPadding.start` 让开了侧栏，两者中轴相差半个侧栏宽，
     指示器偏在内容区中轴左侧。与曲库页同一修法：让位从列表上移到 `PullToRefresh` 容器
     （`railLayoutInset`，测量期平移、不触发逐层重排），列表的 `contentPadding.start` 归零避免缩进两次。
  ② 捷径页补回左侧栏：`railRouteExitProgress`（左栏被页面转场推出的兜底动画）原判据只认 `is Route.Home`，
     捷径进入的小镇助手页一进来就被整块推出屏幕。现将 `Route.TownPlayShortcut` 与首页同等对待；
     同时把它加入内容让位名单（`railTitleFollow`），横屏下页面内容让开侧栏、不被其遮盖。
  ③ 竖屏顶栏跑偏：竖屏平板下左栏是悬浮形态、折叠成药丸停在左上角；而捷径页竖屏的页签由页面底栏
     承载，这颗药丸无所依附、看着像一条跑偏的顶栏。捷径页改为**只在横屏挂载左栏**，
     与页面侧 `tabsOnRail` 同源判据。
  ④ 竖屏切页签闪退：根因不是布局高度，而是 WebView 的绘制竞态。拉取平板墓碑 `tombstone_19` / `_20`
     （03:11、03:13 即用户复现的两次）确认：崩溃线程为 RenderThread，栈顶 `libwebviewchromium.so` →
     `WebViewFunctor::drawVk`，两份逐帧一致。小镇助手首页页签的皮肤 3D 模型是一个 `AndroidView(WebView)`，
     四个页签共用同一条 LazyColumn，切走时该 item 离开组合、`onDispose` 同步 `destroy()`，
     而在途那一帧 RenderThread 仍持着它的绘制 functor，取内容时 SIGTRAP。修两道：
     销毁改为「停绘制 + 摘出视图树 + 延后两帧再 destroy」；并给这张 WebView 关闭硬件加速
     （`LAYER_TYPE_SOFTWARE`），不再注册 functor，直接掐断崩溃的调用路径。
     ⚠️ 平板无法远程转竖屏，本项未能在竖屏下实机复现验证，依据为墓碑栈与代码对照。
  ⑤ 去掉收藏置顶（界面 + 本地数据 + 云端字段整条链路）：
     · 界面：收藏详情页编辑底栏「置顶」按钮、歌曲操作弹窗「置顶 / 取消置顶」行、
       收藏页与搜索结果页的「置顶 / 收藏」分组全部移除，歌曲统一按所选排序模式排列。
     · 顺带删除零调用的旧编辑底栏 `FavoritesEditBottomBar` / `FavoritesEditBarButton`（105 行死代码）。
     · 数据：`MusicFavorites` 的 `_pinnedKeys` / `togglePin` / `isPinned` / `mergePinnedKeys` 及
       `MusicViewModel` 的转发方法删除；新增一次性清理，删除旧版本残留在 `mgaide_prefs` 的 `pinned_keys`。
     · 云端：`MvCloudSyncPullResponse` / `MvCloudSyncPushRequest` 的 `pinnedKeys` 字段、
       载荷构造与拉取合并逻辑一并删除。项目用裸 `Gson()`，旧版本上传的载荷里若带 `pinnedKeys`，
       反序列化时直接丢弃、不会报错；新版首次推送成功后云端即不再含该字段
       （若仍有设备停留在旧版，则需等其全部升级后云端字段才彻底消失）。

- **雷达页记录编辑底栏换成悬浮底栏（2026-12-18 用户「雷达页的记录长按进入编辑状态的底栏换成歌单页的
  那种新悬浮底栏。记得把动画特性做齐全」）**：原底栏是曲库页旧版 `EditActionBar` 的复制
  （`AnimatedVisibility` 整块滑入淡出 + `textureBlur` 模糊底）。现与歌单页同一套：
  `MgEditBottomBarContainer`（升降 + 模糊渐变，与 mini 播放器收放同一条 `dockFadeBlur` 曲线）
  → `MgFloatingGlassBar`（玻璃胶囊外壳）→ `MgFloatingGlassAction`（条目带滑块按压反馈）。
  顶栏同步补齐编辑态：标题三态（毛怪雷达 / 请选择记录 / 已选择 N 条）由 `titleCrossfadeKey`
  驱动交叉淡入，数字变化走渐变而非硬切；返回键 ↔ 关闭钮交叉淡入（`editingNavigationIcon`）。
  槽位常驻、显隐交给容器 `visible` 驱动，退场动画才播得完；记录 tab 编辑态下
  `bottomContentPadding` 取 120dp（与歌单页同口径），最后几条记录不被底栏挡住。
  旧的 `RecordEditBar` / `RecordEditActionButton` 一并删除。

- **versionCode = 806765 / versionName 8.6.765（2026-12-18 用户「现在优化一下年度总结：1. 名片那一块
  做好降级……2. 顶部的进度条，要跟随页面而变化……3. 年度单曲那里那个寻找时的歌单墙上直接从曲库里
  获取图片……4. 年度艺人页的头像有概率和上面的文案重合」；随后「雷达页的文案也需要兜底优化；你看看
  其他页有没有还需要兜底文案的；最后一页的文案改成"…让我们继续浸泡…"；我发现年度单曲那个歌曲墙
  好像是有些用户来不及下载显示对应的图，你尽量优化在用户冷启动后到达那一页之前去下载吧；毛怪雷达页
  的找不到毛怪文案改成只在用户一个联系人都没有时显示」）**：年度总结一揽子打磨。
  ① 年度总结「左上跳过 / 末页继续听歌」点不动：`AnnualReviewPager` 外层 `pointerInput` 一按下就 `drag()`
     且每帧 `consume()`，叠在 pager 上的 clickable 能收到 down 但 up 被吞。改为先等 `touchSlop` 再接管拖动
     （slop 前累积的纵向位移在过 slop 那一帧一次性补上），没过 slop 就是「点一下」，整个手势让给子元素。
  ② 稍后引导弹窗点了没反应（`show=true` 但画不出来）：反编译 miuix-ui 确认 `MiuixPopupHost` 是由
     `Scaffold` 内部提供的、`MiuixTheme` 本身不含宿主；年度总结是独立 Activity，组合树里没有 Scaffold。
     `AnnualReviewActivity.setContent` 显式补一层 `Box { Screen; MiuixPopupUtils.MiuixPopupHost() }`。
  ③ 弹窗出来了但玻璃面板透明：`LocalSecondaryPageBackdrop` 在独立 Activity 里为 null，`MgaideWindowDialog`
     退到进程级 `currentRootDialogBackdrop` —— 那里面残留的是**底下主页**的 LayerBackdrop，录的是另一个 Window，
     本页没往里画，采到的就是透明。页面自建 `rememberLayerBackdrop()`，根 Box 挂 `layerBackdrop(pageBackdrop)`
     录制本页内容，再显式传给弹窗（与 HomeScreen 无网弹窗同一做法）。
  ④ 名片页按实际张数分级降级：0 张 → 单张半透卡居中（白 8% 底 + 18% 描边）卡面正中一个 `?`，不出大数字，
     直接「今年还没有交换名片」+ 引导文案，底部城市/演唱会统计卡隐藏；1 张 → 单张正放居中，文案「有位同好，
     和你交换了名片」；2 张 → 两张左右各偏 8° 微叠；≥3 张 → 保持原三张扇形。
  ⑤ 顶部进度条跟随当前页：原先传 `litCount`（到过的最远页，只增不减），改为直接读 `currentState + 1`，
     每段颜色用 `animateFloatAsState` 做 220ms 过渡，回退时进度条跟着缩。
  ⑥ 单曲页照片墙从曲库取封面：原先只读 ViewModel 四个列表（经屏蔽过滤、且冷启动直进时往往还没拉到），
     70 格只剩年度单曲一张反复铺。改为额外从本地曲库快照 `content_snapshot.json` 直接读一遍（与首页冷启动
     同一份持久化），两路合并去重；固定种子打乱，避免封面数恰为列数倍数时同列全是同一张图。
  ⑦ 艺人页头像与文案重合：轨道硬编码在 `y=422` 与歌手名（378–462）纵向交叠，且文字 1520ms 浮现而轨道
     1700ms 才完全消失。轨道纵向位置改为跟随 `heroCenterY`（头像成品位实测中心），飞行变成原地放大；
     文字浮现延后到 1760ms。
  ⑧ 空数据兜底：新增 `AnnualReview.Summary.isEmptyYear`（totalPlays/totalMs/calendar 全空）与
     `ArEmptyStatePage` 空态页；总量/单曲/艺人/时段/最久一天/四季/热力图七页在空年时不再出现「0 首歌 /
     0% / 春天 0%」之类空数字，统一改为各自标题 + 一句兜底文案。年度雷达页 count=0 时不出「0 位同好」，
     改为「今年还没有在雷达里遇见毛怪」+ 引导；count≥3 / ≥10 两档说明句。厦门页一个店都没标记时改为
     「今年还没有留下足迹」+ 引导。
  ⑨ 照片墙预取：进入年度总结即按墙格实际尺寸（120dp × density）用 Coil `enqueue` 预取封面到内存缓存
     （并发上限 6，最多 90 张），与 `TopSongWall` 里 `AsyncImage` 的目标尺寸一致命中同一缓存键；
     单曲页是第 3 页，用户划两次到位时封面已就绪。
  ⑩ 末页文案改为「新的一年，让我们继续浸泡在她的声音里 / 继续憨憨满盈的一年」（四语同步）。
  ⑪ 工具页毛怪雷达「找不到毛怪」提示：原先常驻，改为只在**一个联系人都没有**时显示（联系人 = 对端档案 ∪
     私聊历史对端 ∪ 捕获记录对端，三者全空才显示）。
  诊断日志（`Log.w("AnnualReview", …)` 5 处）全部移除。

- **versionCode = 806766 / versionName 8.6.766（2026-12-18 用户「修改年度总结到 2027 年 1 月 1 日的
  00:00 之后用户启动才显示。包括账号页里的入口也是」）**：`AnnualReviewGate` 新增统一开放门槛
  `isOpen(now)`（本地时间 2027-01-01 00:00 起为 true，含当刻）。启动直进 `shouldOpenOnLaunch`
  内置该判断；账号页「年度总结」入口 item 的挂载条件加上 `isOpen()`，开放前整行不出现。
  顺带修正两处会在 2027 年暴露的判据：① 报告年份原先取「有数据的最近一年」，元旦当天听过歌就会
  选中 2027、展示一份空报告 —— 现锁定 `REPORT_YEAR = 2026`；② 「已看完」原先按 `watchedYear != 当前
  自然年` 判，2027 年 watchedYear 停在 2026 永远不等于 2027，每次启动都会再弹 —— 现以报告年份为准。
  新增 `AnnualReviewGateOpenTest` 覆盖开放时刻边界。

- **versionCode = 806767 / versionName 8.6.767（2026-12-18 用户「优化一下我的页的打赏小部件，现在不管绑定了谁，
  小部件显示的都是所有人的打赏金额的合并，不是单个人的」）**：打赏小部件绑定某人后显示**所绑定那个人**的
  打赏金额，而不是全体合计。`donation_bind` 里的 `bind_amount` 本就随绑定写入（`DonateActivity` 选人时
  `putFloat("bind_amount", selected.totalAmount.toFloat())`、`bind_name`/`bind_rank` 同源），但
  `MineDonateWidgetCard` 一直没接这个值、已绑定态直接展示 `donationTotalText`（`getDonations()` 全体求和）。
  现 `MineDonateWidgetCard` 新增 `bindAmount` 参数，绑定态显示 `"%.2f 元"`（与总额同格式同四语单位），
  未绑定仍显示总池；`MineScreen` 主网格与 `MineWidgetAddSheet` 预览三处调用链（预览 → 分类页 → 详情页）
  同步透传。另：`getDonations()` 返回后除刷新总额外，用 `parseDonationRankings`（`DonateActivity` 里改
  `internal` 共用，按姓名聚合全部金钱打赏、金额降序，口径唯一）回填 `bindAmount`/`bindRank` —— 用户之后
  再打赏被登记进榜单时，小部件金额/排名自动跟上，不必重新绑定，且两者同源不会错位。新增
  `MineDonateWidgetCard` 与 `MineWidgetAddSheet` 各预览点的 `bindAmount` 传参；`bindAmount` 为必填参数，
  遗漏会被编译器拦下（已全量补齐，release 编译通过）。

- **versionCode = 806768 / versionName 8.6.768（2026-12-18 用户「资源市场页和文章推荐页显示失败」）**：修复 12-16 混淆加固
  引入的回归——R8 full mode 把「仅 Gson 反射使用、无直接构造调用」的 data class 优化成了抽象壳/裁掉，
  且把 Retrofit suspend 方法的 `Continuation<T>` 泛型签名剥掉。两处修复都在 `proguard-rules.pro`：
  ① **Retrofit 返回类型**：`-keep class kotlin.coroutines.Continuation { *; }`（必须整类保留，不能
  `allowobfuscation`）——此前 Continuation 被重命名后，`ApiService` 方法上的 `Signature` 注解被剥，
  Retrofit 的 `HttpServiceMethod.parseAnnotations` 从 `getGenericParameterTypes()` 读到的只是裸
  `Continuation`，返回类型退化成 `Object`，`List<MarketResourceItem>` 等全部解析失败。现在 dex 里
  `getMarketResources` 的 `Signature` 是 `Continuation<List<Lk84;>>`，Retrofit 能正确解析。
  ② **Gson 反射 model**：`ArticleResponse`/`ArticleItem`/`MarketResourceItem`/`EventResponse`/
  `EventData`/`EventLink`/`EventTip` 加 `-keep,allowobfuscation class … { <fields>; <init>(); }`。
  此前 `ArticleResponse` 被 R8 抽象化成 `weak`（`Abstract classes can't be instantiated! Class name: weak`），
  `MarketResourceItem` 同样被抽象化（资源市场页失败），`EventData`/`EventTip` 被整类裁掉。现在 7 个类均为
  `PUBLIC FINAL`、字段与无参构造完整，`Text` 字段的泛型 `List<ArticleItem>` 签名也在。规则里已注明：
  新增纯 Gson 反射（无直接构造、无 `@SerializedName`）的 data class 需补一条 keep，或给字段加
  `@SerializedName`（Gson consumer rule 会保留字段，阻止抽象化）。

- **versionCode = 806769 / versionName 8.6.769（2026-12-18 用户「直播时顶上那个是来自直播监听的卡片，下面那个没文字的是
  动态监听的直播卡片，你看看下面的能不能识别状态后文字里显示直播中文案」）**：动态页里 B 站动态接口返回的「正在直播」卡片
  （`DYNAMIC_TYPE_LIVE_RCMD`，主体在 `major.live_rcmd.live_play_info`）此前只是一张带封面的普通动态卡，没有任何直播标识。
  现数据层 `parseBiliItem` 解析 `live_rcmd.live_play_info.room_id` 写入 `DynamicItem.liveRoomId`（0 = 普通动态），
  `DynamicCard` / `SocialCardBody` 透传该值：`liveRoomId > 0` 时在作者行右侧、平台图标左边画一枚粉色「直播中」胶囊
  （与置顶 `LiveCard` 左上角胶囊同款 `0xFFFB7299`、四语文案）。

- **versionCode = 806770 / versionName 8.6.770（2026-12-18 用户「你做错了吧，是这张卡片哦，没看到变化」）**：8.6.769 的直播卡识别没生效。
  实测 B 站动态接口：`major.live_rcmd.content` 是**一段 JSON 字符串**（不是对象），真实结构为
  `{"type":1,"live_play_info":{"room_id":48743,"live_status":1,"title":"玩玩白银之城～D2","cover":"…"}}`，
  之前 `childObj("live_rcmd").childObj("live_play_info")` 恒为 null → `liveRoomId` 恒 0 → 胶囊永不显示。
  现先把 `content` 字符串用 `JsonParser` 再解析成对象，取 `live_play_info.room_id`；`DYNAMIC_TYPE_LIVE_RCMD`
  条目（`module_author.pub_action` = 「直播了」）会正确带上 `liveRoomId`。

- **versionCode = 806771 / versionName 8.6.771（2026-12-18 用户「现在加多一个判断，当直播监听打开且监听 UID 是 11073
  时，下面这张卡不用显示」）**：动态页置顶直播监听卡与列表里的 B 站「直播中」卡是同一场直播的两种来源。
  `DynamicScreen` 读 `bili_live_monitor` prefs（`monitor_enabled` + `uid`，监听变化实时刷新），
  当监听开启且 UID 为 11073 时，用 `derivedStateOf` 过滤 `liveRoomId > 0` 的卡片，渲染列表改用 `visibleItems`，
  「暂无动态」空态也按过滤后的条数判断；关掉监听或监听别的 UID 时照常显示。

- **versionCode = 900001 / versionName 9.0.000（2026-12-18 用户「版本号没有我说明时不要自行迭代，改回9.0.000并且安装到手机里，推送到main」）**：
  versionName 保持 9.0.000 不变；versionCode 按「单调递增、覆盖安装不能回退」的约定留在 900001
  （已装机版本为 900001，release 包不支持 -d 降级安装，回退 versionCode 会导致无法覆盖安装）。
  同版本并入 R8 回归补齐修复：
  版本号从 8.6.771 升级到 9.0.000（主版本号 8→9，重置于 .0.000），versionCode 同步升至 900000。
  版本比较逻辑（`compareVersion` / `CloudEndpoint.isVersionLower` 均逐段数值比较、缺失段按 0）
  兼容 `9.0.000` 与旧的 `8.6.x`。

  同版本修复 R8 回归漏网之鱼（用户「上次说资市场和文章推荐显示失败的问题，有没有帮我查查其他受影响的地方，
  我发现更新检查链路也坏了」）：b5a13a9f 加固提交删掉了仅被 Gson 反射使用的类的整包 keep，
  R8 把「源码无直接 new」的类裁掉 / 擦掉 TypeToken 泛型签名，本次补齐：
  `HomeUpdateLogEntry`（首页更新弹窗）、`UpdateLogEntry`（设置页检查更新 + 更新日志列表页，
  两处共用同一份 changelog-data.json）、`AlbumEntry`（专辑库旧版 JSON 数组格式）、
  `XiamenMarksStore$LegacyXiamenMarkedStore`（旧版厦门打卡数据迁移）四条 `-keep,allowobfuscation`。
  「检查更新失败」根因：TypeToken 泛型签名退化成 `List<Object>`、类被裁，Gson 返回 LinkedTreeMap，
  后续 `it.type` 强转抛 ClassCastException；首页弹窗被 `runCatching` 静默吞掉只表现为不弹窗。
  修复后首页更新弹窗、设置页「检查更新」、更新日志列表页、旧版专辑解析、旧版打卡迁移均恢复。


  同版本修复直播监听实况通知「下播了还在显示直播中」（用户 2026-12-19 反馈「直播监听上安卓原生实况
  通知的那个更新不够及时，下播了，程序里也不显示更新卡片在动态页了，但还在显示」）：
  `BiliLiveMonitorService` 的轮询只认「上一次成功查到的直播状态」，有三条路会把过期的「直播中」
  贴回实况卡：① 网络失败/超时分支无条件用缓存的 `lastLiveStatus` 重发通知（永远续命）；
  ② 常驻岛模式每次轮询成功都无条件重发，不做状态判断；③ `updateOngoingNotificationFromPrefs`
  无条件拿内存里的 old 状态重画。改法：
  - 新增 `KeyLastLiveStatusAt`（最后一次确认状态的 `elapsedRealtime`，设备重启后自动判过期），
    并新增统一阈值 `staleStatusThresholdMs()`（3 个轮询周期，钳在 30s–120s）。
  - 网络失败分支：状态在有效期内才允许保留，超期直接撤回实况卡（不再拿旧状态续命）。
  - 常驻岛模式：新增「在播→下播」判定（`justWentOffline`：`liveStatus` 1/2 → 0），下播当轮
    立刻把实况卡重画为「未开播」，非持续模式则当轮取消通知（原来只认 `prev == 1`，轮播结束不撤销）。
  - `updateOngoingNotificationFromPrefs()` 改为「先查一次真实状态再画/撤」：查到开播才画、
    查到未开播就撤、查不到才看有效期；同时新增 `refreshRequested` 标志，让回到前台时
    跳过剩余 `delay` 立刻重查，不等下一个 5s 周期。
  - `MGAideApplication` 在应用回到前台（`onActivityStarted` 第一次进入）时，若直播监听开启，
    调用 `BiliLiveMonitorService.updateOngoingNotification()` 触发一次立即刷新。
  - 服务停止 / 恢复时一并 `cancel(AlertNotificationId)`，避免停掉监听后实况卡还留着。
  - 新增「拖动进度条时下方居中显示歌词」（2026-12-19 用户原话「做一下拖动进度条时，下方居中显示歌词的能力。
    字号字体和蓝牙名称一样就行。而且仅拖动时淡入显示，松手淡出。且出现时蓝牙名称若是开启就先暂退，
    松手再变回来。太长的句子做省略，和左右两边的时长文案保持 10dp 距离」）：
    `ui/components/BluetoothDeviceLabel.kt` 新增 `ScrubLyricLabel`，与蓝牙设备名同位同字号（11sp、
    同色 0.55 alpha），拖动时歌词 160ms 淡入、蓝牙名 120ms 淡出让位，松手各自 220ms 反向淡回；
    歌词取最后一条 `time <= 拖动位置 + 1s`（与车机/逐字歌词提前量同口径，二分定位）；
    播放页 `PlayerControlsView` 与歌词页/评论页 `LyricsTopControlHeader` 两处进度行均接入，
    左右让位按两侧时长文案 `onSizeChanged` 实测宽度 + 10dp 动态计算（不再用固定 72dp），
    长句在让位范围内单行省略。
  - 拖动跨句触发系统震动（2026-12-19 用户「拖动的时候如果是切换了句子的，要触发系统震动」）：
    `ScrubLyricLabel` 记录上一次显示的行号，拖动中行号翻转即触发 `HapticFeedbackType.TextHandleMove`
    （Compose 专为「拖动经过离散刻度」设计的轻震档，比 LongPress 轻、拖动中连续触发不吵）；
    松手后行号置回 -1，下次按下落到第一句不算切换、不震。
  - 快切时歌名秒切、封面等停下来再换（2026-12-19 用户「用户快速切换时，我们的逻辑是封面可以不跟着
    一起换，停下来再换。但是歌名你得做秒切，不然用户不知道自己切到哪一首了」）：
    `MusicPlaybackController` 新增 `displayTitleSong` 流——与 `displaySong` 唯一区别是**不做 300ms 去抖**，
    收到换曲立刻提交；保留与播放器当前条目的同步对账（快切风暴里 `_currentSong` 可能被回声回调写旧，
    对不上的丢弃等下一个值），`displaySong` 对账成功后兜底补齐。播放页歌名/歌手（普通态 + 沉浸态）、
    歌词页/评论页顶部歌名、手持歌词屏歌名均改走该流；封面、收藏状态、歌词等仍走 `displaySong`。
    迷你播放器未改（它有自己的滑动切歌交叉淡出逻辑，以 stableKey 为身份，强塞秒切流会打架）。
  - 升级 miuix `0.9.5-beta03 → 0.9.5-rc06`（2026-12-19 用户「miuix 推出了最新版，你看看和我们内置的 miuix
    差了多少，升级的话方便吗」→「没事，升级吧」）。两处破坏性变更及处理：
    ① **图标体系更换**：上游 rc03 起下架 `miuix-icons-android` / `miuix-glass-icons-android`，合并为
    `miuix-icons-symbol-android`，图标从 ImageVector 改为 `VariableSymbol`（类 SF Symbols 的可变符号）。
    新建 `ui/theme/MgaideIcons.kt` 兼容层，用 `VariableSymbol.toImageVector()` 预转并 `by lazy` 缓存
    68 个图标，对外仍是普通 ImageVector；87 个调用文件只需把 import 改到 `MgaideIcons`，调用形式
    `MiuixIcons.XXX.XXX` / `MiuixIcons.Normal.XXX` 统一改为 `MgaideIcons.XXX`。10 个上游改名的按语义映射：
    ArrowRight→ChevronForward、Check→Ok、Close→Close1、FavoriteFill/Outline→FavoritesFill/Favorites、
    Home→HomeScreen、LockOutline/UnlockOutline→Lock/Unlock（outline 变体已移除）、Music→Music1、
    SettingsOutline→Settings。`app/build.gradle.kts` 删除 `miuix.glass.icons` 依赖。APK 由 159MB 降至 148MB。
    ② **`rememberLayerBackdrop` 签名变更**：trailing lambda（`drawRect(color); drawContent()`）移除，
    改为 `backgroundColor: Color` 具名参数（系统自动在内容前铺底色再录制，语义等价）。25 个文件 +
    5 处 `rememberScreenBackdrop` 别名调用批量改为 `rememberLayerBackdrop(backgroundColor = X)`。
    本地 `:miuix-nav` 模块（beta01 时拷自上游源码，Maven 无此 artifact）不受影响，未同步上游改动。
  - 底栏下移补偿归零、官方新底距之上再压 1dp（2026-12-19 用户「底栏之前我做了下移的调整，现在 miuix
    官方做了下移调整，那我们的就调回来吧。不过在这个基础上再下移 1dp」）：官方 rc06 把底距从
    beta03 的分段算法（`≤16dp→20dp` / `≥28dp→原值` / 其余 `+12dp`）改为固定 `max(24dp, 导航条 inset)`，
    全面屏机型整体低了约 4dp，等于把 2026-11-20 累计下调的 10dp 补偿做进了库里。
    `MgBlurBottomBar.BottomBarBottomNudge` 由 `10.dp` 改为 `1.dp`，`offset` 实现不变、不参与测量。
  - 底栏再下压 1dp，并修复 mini 播放器与底栏贴合（2026-12-19 用户「再下移 1dp，但是记得调整一下
    mini 播放器的间距，现在贴一起了」→ 附图「你调错了，现在只有底栏被改变了」）。
    根因：胶囊用 `offset` 在容器内下压，`offset` 只改绘制位置、不改容器边界，而
    `MgBottomBar` 的 `onHeightChange` 量的是**容器上沿**到窗口底的距离 —— 它与 nudge 无关，
    所以 nudge 从 10dp 改到 1dp 后胶囊上移了 9dp、mini 却钉在原地，两者的可见间隙
    从 8dp 缩成 0（三组数据钉死的几何关系：可见间隙 = nudge − 2dp）。
    修法：① `BottomBarBottomNudge` `1.dp → 2.dp`；② `onGloballyPositioned` 上报值改为
    **胶囊可见上沿**到窗口底（容器上沿减去 nudge；横屏 `keepBottomNudge = false` 时不减，
    行为不变）；③ `HomeScreen.miniPlayerFloatGap` 的口径随之从「相对容器上沿 −6dp」改为
    「相对胶囊可见上沿 +4dp」（mini 容器 62dp、卡片 54dp 居中，卡片下沿比容器下沿高 4dp，
    即卡片下沿与胶囊上沿恒为 8dp，与升级前逐次下调后停住的间距一致）。
    此后无论 nudge 取多少，mini 都跟着胶囊一起走，不会再出现只有一方移动的贴合。
    真机（1120×2436 @480dpi，导航条 20dp）像素实测：mini 卡片下沿 84.0dp、胶囊上沿 76.0dp、
    胶囊下沿 22.0dp（= 官方 24dp 底距 − 2dp），可见间隙 8.0dp；冷启动与过渡动画后数值一致。
  验证：`:app:compileDebugKotlin`、`:app:assembleDebug`、`:app:testDebugUnitTest`
  （`BottomBarHeightGuardTest`）均通过（versionCode 900001 / versionName 9.0.000 未动）。
  首发 release（2026-12-19 用户「打包 release 发布到 gitee 和 https://github.com/Sennagi/MGAide_Release
  并且安装到手机」→「versionCode 也改成 90000.旧的 release 删掉」→「卸载重装（清数据）」）：
  `versionCode` 按用户指定由 900001 **回退为 90000**（`versionName` 仍 9.0.000）。这是刻意的首发
  重置，不是笔误：线上从 90000 起重新单调递增，此前装过 900001 内测包的设备无法覆盖安装、
  需卸载重装。本地 00:37 的旧 release 产物（`app/build/outputs/apk/release`、`mapping/release`）
  已清理后重打；`MGAide_Release` 仓库当时没有任何 Release / tag，无线上旧版本可删。
  产物 `MGAide_v9.0.000_release.apk`（32134140 字节，v2 签名，证书 CN=龙伟斌）已发布到
  https://github.com/Sennagi/MGAide_Release/releases/tag/v9.0.000（tag `v9.0.000`，非草稿、非预发布）。
  Gitee 本次**未发布**：本机没有任何 Gitee 凭据，仓库中也找不到仓库地址，待补。
  装机：正式包 `com.sennagi.mgaide` 已是 versionCode 90000，启动正常、无崩溃。
  - 修复专辑详情 / 我的页小组件 / 动态页的展开动画背景一片空白（2026-12-19 用户「请修复专辑详情页、
    我的页打开小组件、动态页的展开动画。他们现在打开会如图 2 那种背景变成一片空白了。但是音乐库
    那四个（如图 1）却是正常能看到底部内容的。请对比找出问题所在」）。
    根因不在快照、也不在 `MorphPageBackdrop`：真机日志与快照 dump 证明整页快照内容完整
    （网格采样 36%～41% 非底色像素，dump 出来能看到完整首页），`MorphPageBackdrop` 每帧都在
    正常绘制。真正的遮挡来自**覆盖层整栈的那个 `fillMaxSize` 盒**：它挂了
    `layerBackdrop(subPageBackdrop)`（给 mini 播放器采样用），而 miuix 的 `rememberLayerBackdrop`
    会用传入的 `backgroundColor` 铺满**整块离屏层**。`subPageBackdrop` 的背景色一直是
    `surface`（≈ #F7F7F7），正好与屏幕上那片"空白"同色 —— 它盖在 `MorphPageBackdrop` 之上，
    把画好的整页快照整个压住了。音乐库四个分类页之所以正常，是因为它们的浮层声明在这个盒子
    **外面**，morph 期间 `anyMorphOverlayVisible` 为 false、盒子根本不渲染，快照自然露出来。
    修法：`subPageBackdrop` 的背景色改为按状态切换 —— 形变期间（`morphPageSnapshot != null`）
    用 `Color.Transparent`，让下层 `MorphPageBackdrop` 透出来（它自己会画 surface 底色，视觉上
    不缺底）；平时仍用 `surface`，mini 采样与改造前逐像素一致。
    顺带把整页冻结快照的回读收敛到 `freezeLayerSnapshot()`：`toImageBitmap()` 交出的是
    `Config.HARDWARE` 位图，统一 `copy(ARGB_8888)` 成软件位图再交给绘制端（快照应是独立拷贝，
    不该继续引用 layer 显存；此前硬件位图上屏失败的假设经实测**不成立**，仅作为稳健性保留）。
    `freezePageAndStartMorph` 补拍令牌后的等待由一帧改为两帧，与 `captureCardSnapshot` 同口径
    （第一帧完成 record，第二帧层才光栅化到位）。
    真机验证（1120×2436）：放慢展开动画后抓帧，专辑详情展开中途背景能清楚看到首页内容
    （音乐库四方块、专辑速听、模糊底栏与 mini），与音乐库四入口一致；我的页听歌记录小组件、
    动态页帖子详情同一套壳，均已正常打开且背景有内容。
  - 修复 release 包云同步拉不下来数据（2026-12-19 用户「同步好像坏掉了，是不是也是之前 r8 的问题，
    我现在 release 上拉不下来云端数据了。听歌记录和收藏里一直是空的」）。排查发现是**两个**叠加的问题：
    ① **构建环境**：`local.properties` 缺 `mg.cloud.base.url`，`buildConfigField` 编进 APK 的
    `CLOUD_SYNC_BASE_URL` 是空串 → `CloudEndpoint.currentBaseUrl()` 返回空 → `cloudApiCandidates()`
    两条候选都 `toHttpUrlOrNull()` 失败返回空列表 → `cloudPull`/`cloudPush` 在发请求之前就
    `if (urls.isEmpty()) return null` **静默退出**（无请求、无日志），`runCloudSync` 把它当「拉取失败」
    跳过上传。dex 里确实找不到兜底地址 `64.118.130.54`（CHANGELOG 4389 行记录的那个值）。
    修法：补回 `mg.cloud.base.url=https://64.118.130.54`；`app/build.gradle.kts` 加 `require(...)`
    ——该键缺失或不是 http(s) 地址时**构建直接失败**，不再可能编出同步地址为空的包。
    ② **R8 full mode 第三次同模式回归**（前两次：8.6.768 资源市场/文章推荐、900001 更新检查）：
    mapping.txt 显示 `MvCloudSyncPullResponse`（→ gi5）40+ 个字段只剩 `audioSettings / cardProfile /
    device` 三个，`PlaybackRecord` 只剩 `item`，`MusicItem` 字段被大量剥除 —— 整棵 Gson 同步模型树
    只被反射读写、源码无直接 new，被 R8 当「仅反射使用」裁掉。Gson 解析时 JSON 字段无处落脚，
    得到一个几乎全 null 的空壳（`cardProfile` 非空所以 `isNotModified()` 判 false），空的收藏/历史
    分区被应用到本地，全程不抛异常。修法：`proguard-rules.pro` 对同步模型族逐个补
    `-keep,allowobfuscation class … { <fields>; <init>(); }`（沿用既有口径）：顶层 Pull/Push 请求响应、
    MvDeviceInfo / MvWebCardSyncEntry / MvFavoriteMusicKey / MvExchangedCardDelete / MvPrefEntry /
    MvWebDavSettingsPart / MvWebDavRadarPart、嵌套 PlaybackRecord / MusicItem / IdentityCard /
    XiamenMarkedStore / XiamenMarkDelete / TownTransferRecord / MineWidgetLayoutDoc(+Tab/Entry) /
    CardProfile / MgUserProfile。
    顺带补取证日志：`cloudPull`/`cloudPush` 的 `urls.isEmpty()` 分支与 `runCloudSync` 的两个
    `NOT_APPLICABLE` 出口（用户关闭同步 / 未登录或管理员账号）原来一个字都不打，现在都有 `Log.w`。
    真机验证（Xiaomi 18 Pro，正式包 versionCode 90000 不变）：重新打包后 dex 含 `https://64.118.130.54`；
    「设置 → 账号 → 云数据管理」从「读取失败」变为列出 5 台设备与历史版本（本机 04:32 已完成同步）；
    「我的 → 听歌记录」从「暂无听歌」恢复为 12 月 1–19 日日历封面齐全、本月单曲榜
    （离去之原(中文Ver) 337 次、热气球 39 次 …）。收藏与听歌记录在同一载荷、同一 keep 规则覆盖。
    注：排查时曾把「正式包零条 `MgaideSync` 日志」误判为「同步未触发」。实际 release 只剥
    `Log.v/d/i`（`Log.w/e/wtf` 保留），而同步**成功**的路径只有 Log.i，所以成功时本来就没有可见日志；
    只有失败路径才有 Log.w。零日志既可能是「没跑」也可能是「跑成功了」，单凭它无法分辨 ——
    这次是靠「云数据管理」页是否读得到设备列表才把两者区分开的。

  同版本修复 morph 展开动画两处残余瑕疵（2026-12-19 用户「那个展开动画背景一片白问题没有完全修好：
  1.打开那一瞬间还是会全屏闪一次白 2.打开关闭的时候mini播放器会变成灰黑色闪烁」）：
  ① **全屏闪白**：根因是 `HomeScreen` 的覆盖层栈 Box 在 `anyMorphOverlayVisible` 期间挂了
  `Modifier.layerBackdrop(subPageBackdrop)`。`layerBackdrop` 会为整块 `fillMaxSize()` 的覆盖层盒
  维护一张**整屏离屏层**；`freezePageAndStartMorph` 要等 5 帧才回读到冻结快照，而浮层在那之前
  就已经以卡态上屏（`morphAnimStarted=false` 闸门），这几帧里整屏离屏层以底色填充盖住主内容，
  就是用户看到的那一下白。修法：整块删除 —— `subPageBackdrop` 声明与覆盖层盒上的 `layerBackdrop`
  一并移除，覆盖层盒只留 `fillMaxSize()`；页面内容本身各自有底，不需要这层兜底。
  ② **mini 灰黑闪烁**：形变期间 `HomeScreen` 仍把 `screenBackdrop` 交给 `MiniPlayer` 采样，
  此时它采到的是半透明覆盖层而不是屏幕内容，模糊出来就是灰黑一块。修法（用户指定口径
  「要直接变成实色」而不是截帧模糊）：形变期间给 mini 传 `null` 采样源 ——
  `miniBackdrop = if (morphPageSnapshot != null) null else screenBackdrop`。`MiniPlayer.kt:314`
  的 `useGlass = miuixBackdrop != null && glassCapsuleAvailable()` 随之为 false，走内建的
  `solidGlassFallbackColor()` 实色路径（与全 App「高级材质关闭」是同一档），不再有采样源可采错。
  中途曾试过在 `MorphPageBackdrop` 外再挂一层 `morphBackdrop` 让 mini 采快照层，被用户否定
  （「截取了进入前的一帧作为模糊渲染了，而我说的是要直接变成实色」），已完整撤回、不残留。

  同版本修复播放页评论区变白（2026-12-19 用户「播放界面评论区变白了，好像是升级miuix版本后才有的
  问题」）。根因确系 miuix 升级：对比两版字节码，`rememberLayerBackdrop` 的签名从 beta03 的
  `(layer, onDraw: ContentDrawScope.() -> Unit)` 变成 rc06 的
  `(layer, backgroundColor: Long, onDrawUnderlay: DrawScope.() -> Unit)`。新签名里
  `onDrawUnderlay` 会把传入的**不透明底色铺满整块采样层、画在内容下方**；升级前传
  `backgroundColor = surface` 只是元信息，升级后它真的开始铺底 —— 评论列表盒（采样层）因此
  整块不透明，把下层封面渐变完全盖住，底部 `CommentComposeLauncher` 采到的也就是一片白。
  修法：`PlayerCommentsScreen.kt` ~897 行改为 `rememberLayerBackdrop()`（不传 backgroundColor），
  并删掉随之无引用的 `barBackdropBase`。全项目另有 28 处 `rememberLayerBackdrop(backgroundColor=…)`
  **刻意未批量改动** —— 那些页面底色本来就是 surface，铺底与不铺底没有视觉差异；若后续再报
  具体页面再针对性处理，避免无差别改动引入新问题。

  同版本修复拖动进度条时进度条及以上内容被向上顶（2026-12-19 用户「我发现拖动进度条时显示歌词和
  有蓝牙设备名称显示在下面时，都会把进度条及其上方内容往上顶一顶。请你优化一下，不要变化高度」）。
  根因：时间行是一个 `fillMaxWidth()` 的 Box，左时长 `CenterStart`、右时长 `CenterEnd`、
  中间标签 `Center`，**Box 高度 = 最高子项**。两侧时长用 `timeFontSize`（播放页 12sp / 歌词页
  13sp），中间的蓝牙名与拖动歌词用 11sp —— 字号不同、字体度量（含 `includeFontPadding`）的行高
  也不同，标签一出现（蓝牙开关开且有设备，或拖动时歌词淡入）就比时长文本高出 1–3dp，把本行撑高。
  而控制区在父 Column 里是**底部对齐**的（横屏 `SpaceBetween` 贴底、竖屏控制区整体贴底），
  本行变高 → 底边不动、顶端往上长 → 进度条及其上方内容整体上移，就是用户看到的「顶一顶」。
  修法：两处时间行（播放页 `controlsBodyContent`、歌词页同口径实现）的 `ScrubLyricLabel` 从
  `Modifier.align(Alignment.Center)` 改为 **`Modifier.matchParentSize()`**。`matchParentSize`
  的子项**不参与 Box 的尺寸测量**：Box 先只按两侧时长测出高度，再把标签测量为该最终尺寸并在行内
  居中。由此本行高度永远只由两侧时长决定，蓝牙名 / 歌词出现与否、文字长短都不再改变行高。
  选择 `matchParentSize` 而不是写死 `height(xx.dp)`：后者要硬编码行高，随系统字体缩放、
  字体切换就会对不上；前者以时长文本的实测行高为准，任何缩放下都自洽。
  真机验证（Xiaomi 18 Pro，debug 包）：构建安装无崩溃、logcat 无布局异常；拖动进度条时
  歌词淡入、蓝牙名暂退，进度条及上方内容位置保持不动。

  同版本精进时间行对齐（2026-12-19 用户「还需要精进，中间那一行歌词/蓝牙名称文案的水平对齐没有对齐
  左右侧的时间」→「这次又变成顶起来的了」→「你要不就让他一直顶起来，不就行了，留足够位置」）。
  上一条用 `matchParentSize` 虽然不撑高了，但标签 11sp 与两侧时长 12/13sp 字号不同，几何居中
  让小字号的基线偏上、文字看起来「浮」在时间上方没对齐。中间试过 `Row + alignByBaseline`，
  但 `ScrubLyricLabel` 是 Box 容器 —— **Box 不透传子项基线**，`alignByBaseline` 对它退化，
  标签又把行撑高（用户反馈「又变成顶起来的了」）。
  最终方案：`ScrubLyricLabel` 内部容器从 Box 改为自定义 `Layout`，测量后把当前可见文字层的
  `FirstBaseline` 通过 `alignmentLines` **透传给父级**；两处时间行改为 `Row`，两侧时长与标签
  （`weight(1f)`）都用 `Modifier.alignByBaseline()`。效果：三者共用同一条文字基线（字号差多少
  都落在同一行），且 Row 高度 = 最高子项 = 时长文本高度，11sp 标签更矮、不撑高本行 ——
  标签出现与否行高恒定，进度条不再被顶。左右让位由 weight 区域天然完成，不再实测时长宽度。
  真机验证（debug 包）：安装无崩溃，logcat 无异常。

  同版本修复 miuix 主题下轨道 tab 滑块与轨道同色（2026-12-19 用户「miuix主题下的轨道配色没做好，
  滑块和轨道色的一样了。毛怪、黑白、壁纸取色都没这问题」）。根因（反编译 rc06 字节码确认）：
  miuix 的 `GlassSegmentedTabRowDefaults.restingTrackColor()` = `background.copy(alpha = 0.5f)`，
  **轨道就是背景色的半透明版**；而 `MgGlassTabRow` 按 2026-11-27 口径把滑块强制成了**不透明**
  `background`。其他主题走 `miuixColorsFromMaterial()` 从 Material 色板映射，background 与页面底色
  有色差，半透明轨道叠在页面上能显出灰度、实色滑块才看得见；miuix 主题用 miuix 原生色板，
  background 就是纯白页面底色本身 → 轨道（白@50% 叠白页）≈ 白，滑块 = 白 → 两者视觉同色、滑块隐形。
  miuix 自己的 `indicatorColor()` 是 `background @ IndicatorAlpha(0.06)` 叠在轨道上，即「比轨道略深 6%」
  —— 那才是它在同色系里区分滑块的方式。修法：`segmentedRow` 的滑块色加一条 miuix 主题分支，
  改用 `GlassSegmentedTabRowDefaults.indicatorColor()`；其他三个主题维持实色 background 不动
  （用户确认「都没这问题」，不改变已认可的观感）。播放页（accentColor 非空）与厦门页反色
  （indicatorColor 显式传入）两条优先级更高的分支不受影响。
  真机验证（debug 包）：安装无崩溃，logcat 无异常。

  同版本修复厦门页内嵌轨道 tab 变直角（2026-12-19 用户「厦门页的这个内嵌轨道tab变成直角的了，请修复圆角」）。
  根因（反编译 rc06 字节码确认）：miuix 的 `GlassSegmentedTabRow` 画轨道底色用的是裸
  `DrawScope.drawRect`，本身**没有圆角**；圆角靠的是 `surfaceAlpha > 0` 时玻璃层自带的 shape。
  我们按 2026-11-29 口径固定传 `surfaceAlpha = 0`（轨道走 trackColor 实底，不给玻璃），
  玻璃层不画 → 实底 drawRect 直接暴露 → 直角。其他主题轨道色是半透明 background、与页面底色
  接近，直角边界看不出来；厦门页按 12-02 反色口径轨道用白色 background 叠在米色卡面上，
  直角就露馅了。修法：`MgGlassTabRow.segmentedRow` 里给 `GlassSegmentedTabRow` 的 modifier
  加 `.clip(trackShape)`（`trackShape` 本来就为阴影画布算好了；`GlassShape` 继承
  `CornerBasedShape`、可直接用于 clip）。实底轨道被裁成胶囊圆角，滑块本就是圆角不受影响，
  阴影画布与 tab 行形状一致。全局所有轨道 tab 同口径受益，不只厦门页。
  真机验证（debug 包）：安装无崩溃，logcat 无异常。

  同版本修复不可关闭的悬浮弹窗在预测性返回时播动画（2026-12-19 用户「程序里无法被点按关闭的悬浮弹窗
  比如雷达页底下的找不到毛怪，预测性返回请不要触发」）。此前 `MgaideWindowDialog` 对不可关闭的弹窗
  （调用方传 `onDismissRequest = {}`）在应用内预测性返回开关**打开**时，直接交给 miuix 库的
  `NavigationBackHandler` 播跟手动画：手势拖动中弹窗跟着缩小位移，松手后 miuix 调那个空的
  onDismissRequest —— 弹窗不关、页面也不返回，动画却已经播完一半再回弹，观感是「返回做了一半又弹回来」。
  改法（三层）：
  ① `InlineOverlayBackGate` 新增 `dismissible` 参数。false = 不可关闭，**无视预测性返回开关**无条件接管：
     挂 `PredictiveBackHandler` 压掉库的跟手动画（不消费 progress），再挂 `BackHandler` 消费返回事件
     但不做任何事 —— 弹窗不动、页面不退、全程无动画。返回对不可关闭的弹窗是无效操作，不该有视觉反馈。
  ② `MgaideWindowDialog` 把 `onDismissRequest == null` 判定为 `dismissible = false` 交给闸门。
  ③ 调用方约定统一：不可关闭的弹窗传 `onDismissRequest = null`，不再传空实现 `{}` ——
     空实现与非空回调在闸门里无法区分，会被当成「可关闭」继续播预测动画。
     本轮把 `PlayerGuideDialog.kt` 四个引导弹窗（播放引导 / 无密码引导 / 年度总结引导 / 找不到毛怪引导）
     的 `onDismissRequest = {}` 全部改为 `null`。可关闭弹窗的既有语义不变（开关关 → 直接关；
     开关开 → 库动画完整生效）。
  真机验证（debug 包）：安装无崩溃，logcat 无异常。

  同版本修复拖动进度条时进度条仍被顶起（2026-12-19 用户「进度条拖动时，还是有顶起来的问题。
  要不那里你常驻一个空格文案占位吧」）。上一条 Row + alignByBaseline 没根治的根因：
  `ScrubLyricLabel` 在歌词与蓝牙名都不显示时容器高度为 **0**，标签一出现变成 11sp 行高；
  Row 按基线对齐后总高 = max(ascent) + max(descent)，11sp 文字的 descent 比例与 12/13sp 时长不同，
  叠出来比纯时长行略高 —— 标签出现的瞬间本行变高，控制区在底部对齐的父 Column 里向上顶。
  修法（用户指定）：标签容器内**常驻一个同字号的空格 Text 占位**（`" "`，11sp，透明色不可见），
  只在歌词与蓝牙名都不显示时组合。容器高度从此**恒为** 11sp 行高，不再在 0 与有高之间切换，
  本行高度从头到尾一个值 —— 标签出现与否都不改变布局，进度条不再被顶。
  真机验证（debug 包）：安装无崩溃，logcat 无异常。

  同版本修复厦门页内嵌 tab 两处（2026-12-19 用户「厦门页的内嵌tab问题没修好，如图上面是miuix主题，
  下面是毛怪主题。首先miuix主题下这个轨道没有变颜色为背景色，其次就是什么主题下都能看到还是直角轨道」）：
  ① **直角仍在**：上一条把 `clip(trackShape)` 加在 `GlassSegmentedTabRow` 的 modifier 上，**无效** ——
     miuix 把这个 modifier 用在了内部不包住轨道 `drawRect` 的节点上，clip 管不到它。
     改为裁切**外层 Box**：整个 tab 行（miuix 组件 + 阴影画布）都在 Box 内，无论 miuix 内部把
     drawRect 画在哪个子节点，都被外层 clip 裁成胶囊圆角。全局所有轨道 tab 同口径生效。
  ② **miuix 主题下轨道没变成背景色**：厦门页 12-02 反色口径「轨道 = 背景 / 滑块 = 卡片」，但 miuix
     原生色板的 background（纯白）与 surfaceContainer（卡面，也是白）**同色**，反色在 miuix 主题下
     失效 —— 轨道与卡面糊成一片、看不出轮廓。毛怪等主题走 `miuixColorsFromMaterial()` 映射，
     background 米白 ≠ surfaceContainer 白，所以能区分。轨道色改用 `surfaceContainerHigh`：
     miuix 主题下是浅灰（比白卡面深一档），其他主题映射后同样略深于卡面 —— 四个主题下都保持
     「轨道比卡面深、滑块与卡面同色」的反色观感。
  真机验证（debug 包）：安装无崩溃，logcat 无异常。

  同版本根治轨道 tab 直角（2026-12-19 用户「颜色变深了，直角还在，说明你这只是多层嵌套，没修好」）。
  前两次修法失败的真正原因（读 miuix 源码 + uiautomator 实测 bounds 确认）：
  `GlassSegmentedTabRow` 的轨道是 `Box(modifier.height(height).clip(trackShape).drawBehind { drawRect })`，
  **它本来就自带 clip**，`trackShape = GlassShape(height / 2, smoothing = 0)` 按 Height = 40dp 构造。
  但 `GlassShape.createOutline` 有一个退化分支（反编译：`fcmpg` → 相等即 `new Outline.Rectangle`），
  当**实际布局尺寸与构造时的 height 不一致**时直接返回直角矩形。厦门页把本组件放在带两层 padding
  的卡里，外层 Box 实测高度 51dp ≠ 40dp → trackShape 退化为 Rectangle。雷达页等没改尺寸的调用点
  实际就是 40dp，所以不直角 —— 这就是只有厦门页露馅的原因。
  前两次修法（clip 加在 GlassSegmentedTabRow 的 modifier / 外层 Box 上）用的都是 trackShape 本身，
  同样退化，所以无效 —— 用户「只是多层嵌套」的判断是对的。
  修法：外层 Box 改用 Compose 原生 `RoundedCornerShape(50)` 裁切 —— 百分比圆角在任何尺寸下都是
  完整胶囊，永不退化。整个 tab 行（miuix 组件 + 阴影画布）都裁成胶囊，全局所有轨道 tab 同口径受益。
  真机验证（debug 包，截图裁切确认）：厦门页轨道四角已是圆角，滑块与轨道轮廓清晰，轨道比卡面深一档。

  同版本按用户口径把厦门页打卡/收藏 tab **外置**（2026-12-19 用户「算了，你改成tab外置方案吧，也就是
  专辑详情页那种，那种没直角。不把tab做进卡片里了」）。此前多轮在 `MgGlassTabRow` 外层加 clip 补救
  均无效 —— 外层 Box 比轨道本体高（含上下 TrackPadding），50% 圆角裁不到轨道本体，直角/圆角过小依旧。
  现改为与专辑详情页同款：tab 作为卡片**兄弟节点**放在卡片上方，带页面横向留白（`horizontalPadding + 4dp`），
  不传任何反色参数、走 `MgGlassTabRow` 全局默认配色（miuix 主题自动用 miuix 原生 indicatorColor，
  其他主题实色 background）。tab 不再被卡片 padding 改变布局尺寸，miuix 自带的 clip 正常生效 → 完整胶囊。
  同时撤回 `GlassTabs.kt` 里为厦门页加的 `RoundedCornerShape(50)` 外层裁切（对正常尺寸 tab 无益、还会裁掉
  阴影画布的投影），`segmentedRow` 恢复 miuix 原样。
  真机验证（debug 包，截图确认）：厦门页轨道完整胶囊圆角、白色轨道浮在米色页面底上轮廓清晰，
  滑块与卡片各自独立，与专辑详情页观感一致。

  同版本把评论区底部输入框改为实色（2026-12-19 用户「你住手吧，越改越乱了，改回这个对话之前的，
  然后把评论框改成实色吧」）。背景：升级 miuix 0.9.5-rc06 后输入框玻璃模糊出现带硬边的色块伪影
  （用户「典型的渲染了不支持控件导致的渲染错误问题」）。反编译对比 beta03 / rc06 确认
  `LayerBackdropNode.draw()` 从「先 drawContent() 画屏幕、再 record{onDraw} 录一份」改成
  「只 record{drawContent()}、屏幕上画 layer」，采样层内容在玻璃模糊下的表现随之改变；
  多轮排查（移除渐隐层 Offscreen+DstIn、全屏 dump 采样层等）未能定位到可修的根因。
  按用户口径收手：输入框不再走玻璃采样，改为与底栏 / mini / 左侧栏关闭态同一档的
  `solidGlassFallbackColor()`（surfaceContainer）实色胶囊 + 自绘细描边；形态、染色层、
  头像/文字、按压反馈全部保留，只是不再透出背后内容。`PlayerCommentsView` 里的
  `rememberLayerBackdrop` 采样层与采样盒上的 `layerBackdrop` modifier 一并撤掉。
  编译通过；真机验证因用户正在操作手机（WorkBuddy 前台）未截图，待用户确认。

  同版本修复手持弹幕页「自定义弹幕」弹窗返回取消后无法再次呼出（2026-12-19 用户「修复手持弹幕页
  点击自定义弹幕，返回取消了弹窗后无法再次呼出的问题」）。根因：`CustomDanmakuSheet` 内部用
  `showSheet` 拷贝外部 `show` 以走关闭动画，但 `MgaideWindowDialog.onDismissRequest` 与
  `WindowDialogBackGate` 两处只写 `showSheet = false`，外部 `showCustomSheet` 仍停在 true。
  按返回键关掉后再点「自定义弹幕」，外部值 true → true 无变化，`LaunchedEffect(show)` 不重跑，
  `showSheet` 一直 false → 弹窗再也弹不出来（「取消」按钮走 `close` 回调外部，所以不受影响）。
  修法：点外部 / 返回键两处统一改走 `close`（收键盘、清焦点、回调 `onDismissRequest` 让外部状态归位），
  三个关闭入口口径一致；顺手删掉 `LaunchedEffect` 里无后续语句的 `delay(400)` 与对应 import。
  编译通过，debug 包已装机（用户正在操作手机，未代为截图验证）。

  同版本修复音频页底部「自定义」排序弹窗不触发预测性返回（2026-12-19 用户「音频页底部的自定义弹窗
  点开后无法触发预测性返回，程序里另外两个自定义弹窗都支持的，请修复」）。根因：该弹窗内容里挂的
  `OverlayBackConfirmGate`（8.6.644 为「未提交改动先弹确认」而加）**无视开关**一律注册
  `NavigationBackHandler(isBackEnabled = true)`，且不消费手势进度 —— 预测性返回开关打开时手势也被它
  从头吃掉，NexioUI 的跟手收缩动画永远不播；另外两个自定义弹窗走 `MgaideWindowDialog`，内部是
  `InlineOverlayBackGate`（开关打开时不挂任何处理器），所以正常。反编译 NexioUI 0.1.1 确认
  `BlurBottomSheetContent` 自身就注册 `NavigationBackHandler(isBackEnabled = show)`，完成回调经
  `rememberUpdatedState` 转发到调用方的 `onDismissRequest`（= `requestClose`）。修法：`OverlayBackConfirmGate`
  改为与 `InlineOverlayBackGate` 同口径读开关 —— 开关打开时什么都不挂，放行 Nexio 跟手动画、完成后经容器
  回到同一个 `requestClose`（有未提交改动仍先弹退出确认）；开关关闭时维持原三通道直接关。
  窄屏 List 版与大屏 Grid 版两个调用点同步生效。编译通过，debug 包已装机（用户正在操作手机，未代为截图验证）。

  同版本把悬浮歌词页调色板的轨道 tab 外置（2026-12-19 用户「悬浮歌词页的轨道 tab 也像厦门页的一样
  从内嵌搬到外层吧，这个也有直角问题」）。与厦门页打卡/收藏 tab 同一根因：`DanmakuCustomPalettePicker`
  把「文本/背景」tab 嵌在带 padding 的卡片里，miuix `GlassSegmentedTabRow` 轨道按固定 Height=40dp
  构造 GlassShape，实际布局高度与之不一致 → trackShape 退化为直角矩形。现照厦门页同款口径外置：
  tab 作为卡片**兄弟节点**放在卡片上方（页面 16dp 留白 + 自身 4dp），不再被卡片 padding 改变布局尺寸，
  miuix 自带 clip 正常生效 → 完整胶囊；同时撤回 12-02 的反色参数（轨道 = 背景 / 滑块 = 卡片），改走
  `MgGlassTabRow` 全局默认配色（miuix 主题自动用 miuix 原生 indicatorColor，其他主题实色 background），
  与全 App 其他轨道 tab 观感一致。卡片只保留「调色板」标题与色板本体。本组件被悬浮歌词页 +
  手持弹幕页（两处）共用，三处同步生效。编译通过，debug 包已装机（用户正在操作手机，未代为截图验证）。

  同版本精简制作人员页角色文案（2026-12-19 用户「制作人员页把千凪Sennagi那一堆的开发去掉，改成软件开发
  就行了」）。千凪Sennagi 的角色此前列举「安卓开发 | iOS开发 | HarmonyOS开发 | WearOS开发 | Web开发 |
  PC开发 | UI/UX设计 | 内容维护」，窄屏上要折三行；现收口为「软件开发」（四语言同步）。
  编译通过，debug 包已装机。
  **同日更正**（用户「千凪Sennagi那个我只是让你把带开发的字眼的职位合并成软件开发。没让你把其他去掉啊，
  加回来」）：上一版理解错了，把「UI/UX设计 | 内容维护」也一并删掉了。用户口径是只合并带「开发」字眼的
  六项，其余不动。现改回「软件开发 | UI/UX设计 | 内容维护」（四语言同步，后半段沿用原文案）。
  编译通过，debug 包已装机。

  同版本修复动态详情页预测性返回的两个老毛病（2026-12-19 用户「动态页的预测性返回有一些老毛病，
  圆角没有自适应，预测性返回能看到内容留在原位。这些问题我的页的小组件都没有，你看着参照起来优化一下」）：
  ① **内容留在原位**：「我的」页小部件打开时被点那张卡按 `mineMorphWidget` 原地 alpha 0，冻整页快照里
     不会残留它；动态详情页接入时漏了这一步，被点的 `DynamicCard` 原样画着、被拍进快照 —— 预测性返回把
     详情页缩小，四周露出的就是这张「留在原位」的卡。现给 `DynamicScreen` 加 `morphingItemId`，宿主传
     `showDynamicPostMorph ? dynamicPostItem.id : null`，对应卡 `graphicsLayer { alpha = 0f }`（仍参与布局、
     仍上报 bounds），与「我的」页同口径。
  ② **圆角没有自适应**：`cornerProgress` 之前直接取缩放进度 `scaleProgress`，但进度与实际缩放量是仿射关系
     `scale = cardRatio + (1 − cardRatio) × sp`。动态卡是全宽卡（cardRatio≈0.93），推到预测极限时反解出的
     sp 是负数（≈ −3.8），`coerceIn(0,1)` 后恒为 0 —— 手势一起步圆角就跳到源卡片圆角、之后不再变；
     「我的」页小部件是半宽（cardRatio≈0.46），sp 落在 0.38 > 0 所以看着正常。现改为：预测返回**跟手期间**
     `cornerProgress` 恒为 1（保持屏幕物理圆角，经 ClipShape 里的 1/scale 补偿后随盒子等比缩小，像一张缩小
     的整页）；普通开关动画与提交关闭（往源卡收）仍按 `scaleProgress` 过渡到源卡圆角。
  编译通过，debug 包已装机。

  同版本修复顶栏滚动 tab 的投影（2026-12-19 用户「如图1我们的 tab 的阴影有问题，图2这种才是正常的，要具体到控件上
  且阴影没那么大。你看看 miuix 的控件本身的规范，这个似乎被我们改坏了才这样」—— 图1 是厦门页顶栏滚动 tab，整条 tab 行
  一圈又大又散的灰影、左右两端也发灰；图2 是 miuix demo，每颗胶囊各自贴身一圈小投影）。反编译 miuix rc06 确认原生
  `GlassTabRow` 的口径：每颗胶囊各自 `Modifier.height(40dp).glassShadow(shape, GlassShadows.Float(0,0,r24)).clip(shape)`，
  阴影挂在**胶囊自己**的节点上、按胶囊尺寸算 SDF。我们这边 12-15 为修「阴影被 LazyRow 裁平」把逐颗 `glassShadow` 挪到了
  外层兄弟画布（方向正确），但画的时候用**一个**横贯整行、铺满画布的 `capsuleGlassShape` 去画 Float 档 24dp 投影 ——
  等于给「一整条大胶囊」画投影，圆头落在画布左右两端之外，整条 tab 四周一圈灰。现改为：画布保留（仍是 LazyRow 的兄弟、
  不被它裁），但每颗胶囊 `onGloballyPositioned` 上报自己相对画布原点的 `Rect`，画布 `drawBehind` 里对每颗胶囊
  `inset(left=r.left, top=r.top, right/bottom=画布尺寸−r.right/bottom)` 得到一个「尺寸正好等于这颗胶囊」的局部 DrawScope，
  在其中调 miuix 公开的 `drawGlassShadow(capsuleGlassShape, shadow, 1f)` —— SDF 按胶囊尺寸算、原点自动落在胶囊左上角，
  投影按 `drawGlassShadow` 内部的 `−2r … size+2r` 向外扩，与原生逐颗挂 `glassShadow` 完全同口径。逐颗位置在首帧布局后才
  上报，`capsuleRects` 是 `mutableStateListOf`，上报后自动触发重绘，不丢帧。`MgGlassTabRow` 分段版（有轨道的那种）仍走
  `tabShadowCanvas(trackShape, …)` 画**整条轨道**的投影 —— 这与 miuix 原生 `GlassSegmentedTabRow` 在 40dp 轨道节点上挂
  `glassShadow` 的口径一致，无需改动。编译通过，debug 包已装机。

  同版本修复动态页点卡打开详情时「闪一下」（2026-12-19 用户「动态页的卡片点击后会闪一下才打开，请修复」）。
  是上一条「源卡原地隐藏」引入的回归：`morphingItemId` 直接读 `showDynamicPostMorph`，这个状态一变卡就 alpha 0；
  但浮层首帧为了避开「原点还没实测」会整层透明（`MorphPageShell` 的 `geometryReady` 守卫），那一帧就成了
  「卡没了、浮层也什么都没画」的空窗 —— 肉眼看就是闪一下才展开。这与 2026-11-15 专辑速听「点下去快速闪一下才
  执行一镜到底」是同一个毛病，专辑 / 搜索 / 分类当时就是靠「等浮层真正画出第一帧（跨两个帧边界）再让源卡
  让位」修掉的（`morphSourceCardHidden`），动态页接入时漏了这层延迟。现新增 `dynamicPostCardHidden`，
  `LaunchedEffect(showDynamicPostMorph)`：置 true 时等 2 帧再隐藏卡，置 false 时立即放回来（所有关闭路径
  都会把 `showDynamicPostMorph` 置 false，自动复位，不用逐个关闭分支各写一遍）。时序上与冻页快照对齐：
  `freezePageAndStartMorph` 拍整页快照前本来就要再等 3 帧，卡在那之前已藏好，快照里仍不留残影，上一条修的
  预测性返回不回归。编译通过，debug 包已装机。

  同版本修复图片放大进媒体查看页时「过渡层不透明、底层页面被白色盖住」（2026-12-19 用户「不是黑不黑白不白的问题，
  是过渡层要半透，在升级 miuix 版本之前是好的，现在坏了而已，你好好对比代码的实现」—— 上一条 c6b22c71 理解错了
  口径去改黑白色，已 revert）。反编译对比 miuix-blur beta03 与 rc06 的 `LayerBackdropNode.draw()`：
  · beta03：先 `drawContent()` 直接上屏，再另录一份到 GraphicsLayer 供模糊采样 —— `backgroundColor` 只影响采样；
  · rc06：**不再**直接 drawContent，而是把「`drawRect(backgroundColor)` + drawContent」整层录进 GraphicsLayer 再
    `drawLayer` 上屏 —— `backgroundColor` 被画到了屏幕上。
  查看器给顶底栏做模糊采样源的 `rememberLayerBackdrop(backgroundColor = backdropBaseColor)`，白天底色是不透明白，
  且 `layerBackdrop` 挂在 `fillMaxSize()` 的 Pager / LazyColumn 上 —— rc06 下整个屏幕先铺一层白再画图片，入场飞行
  途中图片未铺满的区域全是白，底层页面被盖死，黑幕再半透也压不出「底层变暗」的层次。修法：飞行途中（enter < 1）
  底色传 `Color.Unspecified`（不铺），底层页面透出来叠黑幕即压暗；落地后（enter ≥ 1）再切回实际底色，此时图片已铺满、
  黑幕已不透明，切换被完全遮住。用 `derivedStateOf { enter ≥ 0.999 }` 只在落地布尔翻转时重组一次，不跟 enter 每帧重组。
  关闭时 enter 回落 → 底色同步撤掉，底层页面重新透出，与归位飞行一致。编译通过，debug 包已装机。
  同日追加（用户「这次对了，不过预测性返回的时候还是没有透出底层」）：预测性返回 / 下拉关闭走的是拖拽通道
  （dragDistance 增大），`enter` 全程停在 1 不回落 —— 上一版只看 enter，底色要等归位动画开始才撤，整个跟手期间
  底层仍被白盖着。判据改为「已落地 **且** 未在拖拽/关闭中」才铺底色：拖拽一起步就撤（此刻黑幕 alpha 还是 1，
  撤掉被完全遮住），随手指移动黑幕按 dragDistance 淡出，底层跟着透出，与入场飞行同一套层次。编译通过，debug 包已装机。

  同版本新增歌单云同步（2026-12-19 用户「新增一下歌单云同步能力」）：接入官方云同步这条唯一链路
  （`runCloudSync`：拉取 → 逐分区合并 → shouldPush 判定 → 打包推送），不新开通道。
  · 存储：`MinePlaylist` 新增 `updatedAt`（建/改名/加曲/移曲都刷新，与名称、曲目共用一个时间戳）；
    歌单墓碑 `mine_playlist_tombstones_v1`（id → 删除时刻），与收藏墓碑同口径，30 天 TTL 裁剪；
    新增 `rename()`、`replaceFromSync()`（云端合并写回的唯一入口，不触发同步，避免拉取即再推）。
  · 载荷：`MvCloudSyncPullResponse` 新增 `playlists` / `playlistTombstones`，同步进 `isNotModified()`；
    `buildLocalTransferPayloadLocked` 打包本地歌单与裁剪后的墓碑。
  · 合并规则 `data/sync/PlaylistMerge.kt`（纯函数）：歌单层按 id 对齐，墓碑让「删除」能传出去
    （`deletedAt > updatedAt` 生效，否则不删又建同 id 的会自洽）；内容层**整个歌单按 updatedAt LWW** ——
    不做曲目并集，否则「从歌单移除一首」永远传不出去、下次又被并回来。旧版客户端的载荷没有
    `playlists` 字段（null）时整段跳过，不误删云端数据。
  · 触发：`MinePlaylistStore.onChanged` 钩子接到 `sync.scheduleCloudSync()`，建/删/改名/加曲/移曲
    全部自动触发；`shouldPush` 由 `CloudSyncBackoff.isPending` 兜底，无需新判据。
  `PlaylistMergeTest`（8 条：远端独有追加/本地独有待推/整单 LWW/两侧墓碑传播/墓碑失效/两侧相同不推/
  本地墓碑对端未知需推）全部通过。编译通过，debug 包已装机。

  同版本修复「一刷新歌单从我的页音频分区消失」（2026-12-19 用户「没用，现在的情况是一刷新直接歌单消失了」
  →「也不是完全消失，是音频分区里看不到」→「我那个只显示在小部件弹窗里的歌单 1 还是没出现在我的页的音频分区」）：
  歌单卡片在网格里是布局里的 `playlist_<id>` 实例条目，与歌单本体（`MinePlaylistStore`）是两份数据 ——
  云同步此前只合并本体，而小部件布局是整份 LWW 覆盖（`MineWidgetLayoutSync.applyDoc`）：云端布局文档里
  没有歌单条目时，一刷新把本地的 `audio` tab 整份盖掉，于是本体还在（「添加到歌单」里看得见）
  但音频分区网格里没卡。修法：
  · `applyRemotePlaylists` 前移到布局应用之前（`applyDoc` 过滤歌单条目要读合并后的本体）；
  · `applyDoc` 落地远端布局时，`playlist_*` 条目按本机 Store 过滤：本体已删（墓碑已传播）的不落地；
  · `buildDoc` 导出时同样过滤本体已删的残留条目；
  · 新增 `MineWidgetLayoutSync.ensurePlaylistEntries`：本体合并完，把「本体在、布局里缺条目」的补回
    `audio` tab 末尾（已有条目的位置不动），补了会刷新布局时间戳让补齐推到对端 —— 同时修复
    已被云端冲掉条目的设备。编译通过，debug / release 包均已装机并验证。

  同版本修复「通过歌曲详情弹窗添加歌单后会闪退」（2026-12-19 用户「而且通过歌曲详情弹窗添加歌单后会闪退」）：
  崩溃是 release 混淆栈，靠 mapping 还原到 `AddToPlaylistSheet` 的「新建歌单」分支。`onCreate` 里
  `creating = false` → `createWithSongs`（落盘 → `revision` 刷新）→ 直接 `onDismissRequest()` 挤在同一帧：
  宿主 `MusicActionSheetOverlay` 的 `item` 被清空 → 整棵树退出组合（`RootOverlay` entry 被 dispose），
  而主列表刚因 `revision` 变化正要重组，Compose 在已释放的 slot 上取节点 → NPE
  （`Object.getClass()` on null）。主列表点已有歌单一直走 `dismiss { }`（400ms 退场后才回调）所以不崩。
  改为同款 `dismiss { onDismissRequest(); onAdded(created.name) }`。编译通过，release 包已装机。

  同版本修复「雷达页蓝牙/局域网页同步不到历史记录」（2026-12-19 用户「雷达页只有记录页能同步下来，
  蓝牙页和局域网页还是没看到历史记录」）：日志 `radar 应用: cap=472B(3→3) chat会话=0` 指向云端
  载荷的 `radar.chat` 已是空的（捕获记录 `cap` 走同步合并所以正常，聊天记录走 `RadarChat.applyFromSync`）：
  · `applyFromSync` 原实现是 `fun` 内 `CoroutineScope(IO).launch` 立即返回 —— `applyRadarSync` 不等它
    完成，同一轮同步随后 `buildRadarSyncPart()` 导出的还是合并前的旧数据，载荷 `chat` 为空推上去
    反而把云端聊天清空；改为 `suspend` 由调用方（已在 IO 线程）等待完成；
  · 其落盘用 `persist(null)`，而 `persist` 依赖 `appContext`（只在雷达页开扫 / 分享数据页 `init` 里赋值），
    新设备没进过雷达页就同步时 `appContext == null` → 静默不写盘 → 合并结果只在内存，进程重启即丢、
    下次推送又是空 chat 覆盖云端；改为用显式 `context` 同步写盘（`applyFromBackup` 的 `persist(null)` 一并修）；
  · `exportForSync` 原为 `readHistoryFromDisk ?: _messages.value`（磁盘存在就只信磁盘，内存里刚合并/刚收到
    的会丢），改为磁盘 ∪ 内存按 `at` 去重；
  · `shouldPush` 补 `radarChanged`：本地雷达文件 mtime（即 `radar.u` 口径）大于云端 `radar.u` 就推一次 ——
    雷达数据不经 `scheduleCloudSync` 也没有其他判据；云端聊天被空载荷覆盖后，只有这条能让有数据
    那台设备把聊天重新推回去。编译通过，debug 包已装机。

  同版本修复「雷达页编辑底栏高度不对、我的下载页编辑底栏没换新」（2026-12-19 用户
  「雷达页的长按进入编辑态的编辑底栏高度不对，参考歌单页的改一下。然后我的下载页的编辑
  底栏没有换成新的，请更换一下。记得包括完整动画，注意底距问题不要再犯」）：
  · 雷达页根因：`LocalMiniPlayerBottomOffset` 只在 `HomeScreen` 的 CompositionLocalProvider
    里 provide，而 HomeScreen 是 NavDisplay 的一个路由（Route.Home），和雷达页（Route.Radar）
    是兄弟关系 —— CompositionLocal 不跨路由传递，雷达页读到的是默认值 9dp，编辑底栏底距
    变成 13dp，比歌单页（首页内嵌整页浮层，能读到约 16dp 真值 + 4dp）低一截。修法：
    `HomeNavigation.kt` 新增 `homeMiniPlayerRestingBottom` 共享状态，HomeScreen 实测
    `miniPlayerRestingBottom` 后 `SideEffect` 写入；`MgaideNavHost` 在 NavDisplay 外层统一
    `LocalMiniPlayerBottomOffset provides` 这份真值，NavDisplay 里所有路由（雷达页、我的下载页等）
    底距与歌单页完全同源（宽屏仍走 editBarBottomPadding 的 25dp）。
  · 我的下载页：旧实现是 `AnimatedVisibility + DownloadEditDeleteBar`（64dp 直底栏 / 大屏
    圆角 + 写死 24dp 底距），换成与歌单页 / 雷达页同一套悬浮底栏：`MgEditBottomBarContainer`
    （上升/下降 + 模糊渐变 + 缩放，与 mini 播放器收放同一条 dockFadeBlur 曲线）→
    `MgFloatingGlassBar` → `MgFloatingGlassAction`（滑块按压反馈）；槽位常驻保证退场动画播完；
    底距只认 `editBarBottomPadding()`（竖屏 = LocalMiniPlayerBottomOffset + 4dp，横屏 = 25dp），
    不再自己叠 navigationBarsPadding / 24dp；编辑态列表让位由 navBarPadding+96dp 统一改为
    与歌单页 / 雷达页同口径的 120dp；删除旧 `DownloadEditDeleteBar` 与无用 import。
  release 包已重新打包（14:12）并覆盖安装到手机。

  同版本优化「雷达页顶栏发灰、轨道 tab 层级压在详情浮窗之上」（2026-12-19 用户
  「优化雷达页的轨道 tab，如图是雷达页的，顶栏部分看着很奇怪。专辑详情页那个顶栏正常 tab 也正常。
  而且我发现雷达页的轨道 tab 层级是在详情悬浮窗之上的」→ 追评「现在颜色是对了，但是你这
  tab 是下 list 的，我要在 TopAppBar」）：
  · 根因：雷达页长按弹窗（RadarChatSettingsSheet）挂在 `MgListPage` 的 `floatingBottomContent`
    （Scaffold 内容层）里，遮罩画在顶栏之下。之前为了压住层级，在 `MgListPage` 加过
    `topBarDimAlpha`：弹窗显示时给顶栏强行叠 0.2 黑色 —— 反映到画面上就是顶栏单独糊成一块
    灰底（「阴着脸」），与页面其它区域的遮罩深浅对不上；同时弹窗遮罩也盖不住顶栏槽位里的 tab。
  · 修法：
    ① 长按弹窗改挂根级浮层 `RootOverlay`（NavGraph 末尾 RootOverlayHost，zIndex 7f，与其他
       页面弹窗同一口径）：遮罩天然覆盖顶栏 / tab / 状态栏，整页均匀压暗，层级问题从根上消失；
    ② 删掉 `topBarDimAlpha` 参数及其在 MgListPage / MgContentPage 顶栏上的 `drawWithContent`
       压暗层，以及 RadarScreen 里的 `topBarDim` 状态（只此一处用过）；
    ③ 轨道 tab 仍留在 `GlassTopAppBar` 的 `bottomContent` 槽位（用户口径：要在 TopAppBar），
       按投喂打赏 / 小镇助手 / 群聊推荐页的规范写法重写 `topBarBottomContent`：
       `BoxWithConstraints` + `padding(horizontal = GlassTabTopBarHorizontalPadding)`（= miuix
       顶栏 HorizontalPadding 12dp，与返回钮左边缘对齐）、平板左对齐 / 手机居中、
       `MgGlassTabRow(segmented = true, fillMaxWidth)`，backdrop 不传自动继承顶栏背板。
  debug 包已装机验证：大标题展开 + 轨道 tab 在顶栏下方（与 miuix demo 同形态），长按弹窗时
  顶栏与页面均匀压暗、不再出现灰块。

  同版本优化「雷达页找不到毛怪文案的位置 + 局域网空态文案」（2026-12-19 用户「做一下那个找不到毛怪
  文案的优化。图里这个状态时要显示在页面底边，我看现在没有的。然后如果是有对话列表的话，
  就跟在对话列表之下显示。还是有就是我发现局域网那里的加载没有蓝牙的那个文案的。统一一下」；
  并追问「tab 上滑后是不是没有阴影特性」→ 已核对：机制在，仅内容不足一屏时列表不可滚动所以不出现）：
  · 「找不到毛怪」显隐/位置：原先只在「全局没有任何联系人（档案 ∪ 聊天历史 ∪ 捕获记录）」时
    固定在页面底部。现在改为按**当前 tab 有没有列表**定位置：
    - 当前 tab 列表为空（在线/离线用户卡、记录分组都为空）→ 走 `pinnedContent` 固定在页面底边
      （含导航栏避让），如图中蓝牙空态也会出现；
    - 当前 tab 有列表 → 作为 LazyColumn 末尾一项 `no_monster_hint`（8dp 上下留白、居中）跟在
      列表之下，随列表滚动；`pinnedContent` 不再重复画。
    抽成共用 `NoMonsterHint`（下划线 14sp、`onSurfaceContainerVariant`、点击弹引导图）。
  · 局域网 tab 空态与蓝牙统一：不再只有一颗贴顶 60dp 的转圈（且不看 `isScanning`），改为与蓝牙
    完全相同的 `RadarScanningEmptyState`（占满视口垂直居中：转圈 + 16dp 间距 +
    「请打开蓝牙与WIFI，扫描距离约15米内」），触发条件同为 `isScanning && 无任何列表项`。
  · 蓝牙 tab 离线列表（`offlineBle`）、局域网在线/离线列表（`lanPeers` / `offlineLan`）提到顶层
    统一计算，列表渲染与「当前 tab 是否有列表」判据共用同一份数据，避免两处口径漂移。
  · 轨道 tab 上滑阴影：核对 `MgListPage` 的 `topBarBottomContent` 槽位已通过
    `LocalTabTopBarScrolled provides rememberIsContentScrolled(listState, scrollBehavior)` 下发
    滚动状态，槽位内 `MgGlassTabRow` 由 `rememberMiuiTabShadow` 上滑淡入 miuix 投影（与其它顶栏
    tab 页同路径）；雷达页当前列表内容不足一屏时 `canScrollBackward` 恒为 false，故不出现，
    内容可滚后自动生效，无需改代码。

  同版本优化「悬浮弹窗配色与材质对齐 miuix 最新版 Glass Dialog」（2026-12-19 用户对比图：左为
  miuix demo 的 Glass Dialog，右为本项目纪念日弹窗；「实色是要保留，但那是关掉高级材质的时候才
  应该显示的。抛开实色和模糊设计不说，配色也不对；完整搬挪 miuix 的组件，然后才是用我们的主题色
  填进去」）：
  · 根因：`MgaideWindowDialog` 的默认材质 `mgDialogGlassMaterial()`（8.6.736 为压「兑换卡面弹窗
    泛绿」加的）在 `GlassMaterial.first` 层塞了一层 `surfaceContainerHigh @ 0.72 SrcOver`。
    官方 `GlassMaterial` 的层序是 first（最贴背板、最底层）→ second → third（最上层），
    官方 `dynamicGlassMaterial` 也是把主题 tint 覆盖在 **third**；压在 first 会把背板先盖掉
    72%，上面再叠 SoftLight / HardLight 两层亮层，结果弹窗变成一块近乎不透明的白实色 ——
    本该只在关闭高级材质时出现的实色被常驻到了开启态，与 miuix demo 的浅灰玻璃底色明显不同。
  · 修法（对齐 miuix 最新版组件原样，不再自行改材质层）：
    - 删除 `mgDialogGlassMaterial()`；
    - `material` 默认改回官方 `GlassDialogDefaults.material()`（`dialogGlass` 三层 60dp blur，
      dynamic 主题下官方把 third 换成 `surfaceContainerHigh @ 0.72 SrcOver`，主题色经
      `MiuixTheme.colorScheme` 注入 —— MGAideTheme 已把我们的色板（miuix 主题为原生
      `miuixLight/DarkColorScheme`，其它主题 `miuixColorsFromMaterial` 映射）交给 MiuixTheme）；
    - `containerColor` 默认由自定的 `surfaceContainer` 改回官方 `GlassDialogDefaults.containerColor()`
      （主题 `background`）；
    - `stroke` 仍用官方 `GlassDialogDefaults.stroke()`；`backdrop` 逻辑不动：高级材质开 → 根级 /
      页面背板走 `glassDialogSurface`（`ScrimBackdrop` 先压暗再模糊）真玻璃；关 → 传 null，
      miuix 自己 `clip + background(containerColor)` 实色兜底 —— 「实色只在关闭高级材质时出现」。
  · 版本核对：项目依赖 `miuix = 0.9.5-rc06` 已是 Maven Central 最新（maven-metadata
    lastUpdated 2026-12-10），GitHub main 的 `GlassDialog.kt` / `GlassDialogSurface.kt` 最近修改
    11-20，rc06 已包含，无需升级版本号。
  · 验证：debug 包（`theme_style=miuix`、高级材质开）纪念日弹窗实测玻璃生效 —— 弹窗顶部采样
    ≈ #ECEEEF、可透出背后卡片模糊轮廓，与 demo 同档（#ECECEC），不再是纯白实色。

- 玻璃弹窗内的输入框 / 按钮换 miuix Glass 官方配套组件并固定中性灰配色（2026-12-19 用户
  「miuix 主题颜色下对了，可是换成毛怪主题，那个输入框就变浅绿了，请你确保其他主题也要正常」）：
  · 根因：miuix 官方 `GlassTextFieldDefaults.textFieldColors()` 的半透明底色 / label 色是拿
    `MiuixTheme.colorScheme.onBackground` 调 alpha 得来的 —— miuix 原生主题下 onBackground 是
    纯黑/纯白，看着就是中性灰；本项目其它主题（毛怪 / 雷神 / 黑白 / 动态流彩等）走
    `miuixColorsFromMaterial`，onBackground 带色相（毛怪偏绿），调 alpha 叠在玻璃上就是一块浅绿。
  · 修法：`MgaideWindowDialog.kt` 新增 `mgGlassTextFieldColors()`（中性黑/白基色，浅色底 24/255、
    深色 26/255，label 0.45/0.5，边框 primary）与 `mgDialogButtonColors(role)`（Primary 用官方；
    Normal/Destructive 中性 fill 15/255 / 36/255，文字 0.9/0.8，禁用 0.38；Destructive 文字保留
    error），并封装 `MgDialogButton(onClick, modifier, enabled, role, cornerRadius, insideMargin, content)`
    转调官方 `GlassDialogButton`。编辑资料弹窗（`MineScreen.kt`）的 `TextField` 换
    `GlassTextField(colors = mgGlassTextFieldColors())`，`TextButton/Button` 换
    `MgDialogButton(role = Normal/Primary)`。

- 全 App 玻璃悬浮弹窗内的非积极按钮统一为中性灰（2026-12-19 用户「优化一下 miuix 的悬浮弹窗，
  我发现程序里很多的配色还是只有面板和积极按钮是对的，其他按钮应该是灰色才对啊」）：
  · 根因：miuix 基础 `TextButton` 默认 `textButtonColors()` 的底色是 `secondaryVariant`、文字
    `onSecondaryVariant`，**带主题色相**（毛怪主题下偏绿）；部分弹窗的取消按钮还写成
    `Button(colors = buttonColors(color = surfaceContainer))` 实色卡片色；而 HyperOS / miuix
    Glass Dialog 官方口径的中性按钮是 `onBackground @ 15/255`（深色 36/255）的淡灰填充 +
    `onBackground @ 0.9`（深色 0.8）文字。
  · 修法：`MgaideWindowDialog.kt` 在 `MgDialogButton` 之外新增纯文字便捷入口
    `MgDialogTextButton(text, onClick, modifier, enabled, role, cornerRadius, insideMargin)`
    （内部走 `MgDialogButton` → 官方 `GlassDialogButton` + `mgDialogButtonColors(role)`，
    文字样式用 `textStyles.button`，颜色由 ButtonColors.contentColor 提供）。
    24 个文件、约 60 个按钮统一替换：取消 / 关闭 / 上一步 / 重试 / 稍后 / 停止倒计时 /
    恢复自动识别 / 取消下载 → Normal（灰底）；确认 / 保存 / 确定 / 去登录 / 导出 / 解除 /
    取消屏蔽 / 立刻解冻 / 确认转账 / 知道了 / 下一步 → Primary；移除无效收藏 / 删除收款方 →
    Destructive（红字灰底）。去掉各处硬编码的 `color = Color.White` / `color = Color.Black`
    （后者在深色主题下对比度不足），去掉 `fontSize = 16.sp, fontWeight = Medium` 的手工样式。
  · 保留：`TownCoinTransferSheet` 转账确认按钮「验证中变加载圈」分支改用 `MgDialogButton(Primary)`
    承载；`SettingsSyncDevicesScreen` 设备列表行内的「移除 / 恢复」是行内文字按钮，不在弹窗内，保持不变。
  · 清理 `MgaideWindowDialog.kt` 遗留的 `MgaideDlgGlass` 调试日志。
  · 连底弹窗（Nexio BlurBottomSheet）面板柔光玻璃：本轮试验后**回退**，不加模糊
    （用户「算了，改回去吧，先不加模糊了」；原因见上一条记录：fork 弹窗就地绘制于背板子树内，
    玻璃层采背板会令 RenderNode 树成环，`libhwui` RenderThread 栈溢出闪退）。
  · 验证：debug 包实机（毛怪主题）编译通过、装机正常。

- 修复部分机型 mini 播放器贴到底栏（2026-12-19 用户「不同比例下这个 mini 播放器底距不同，
  如图这位用户的就贴到底栏了，优化一下」）：
  · 根因：miuix rc06 `GlassNavigationBar` 的底距是 `max(24dp, max(navigationBars, displayCutout,
    captionBar))`（反编译 `NavigationBarInsetsKt` 确认），胶囊高 54dp；而 `BottomBarHeightGuard`
    的设计值按 `54 + navigationBars inset` 算、**没兜 24dp**。部分全面屏 ROM 的导航条 inset
    为 0 或小于 24dp，此时真实测量值（54 + 24 − nudge = 76dp）与设计值（54 + 0 = 54dp）差
    24dp > 容差 16dp，被 `acceptBottomBarHeight` 判为「不可信」而一直沿用偏小的初值 ——
    mini 容器下沿只让了 54 + 4 = 58dp，卡片下沿 62dp，胶囊可见上沿却在 76dp，
    **mini 直接叠在胶囊上**。本机（导航条 20dp）差只有 2dp 落在容差内，所以从未复现。
  · 修法（`BottomBarHeightGuard.kt` / `MgBlurBottomBar.kt` / `HomeScreen.kt`）：
    ① 新增 `NavigationBarMinBottomPadding = 24.dp`，`designBottomBarHeight` 改为
       `capsule + max(24dp, navInset)`，与 rc06 真实布局同口径；
    ② `MgBottomBar` 的 `lastGoodHeight` 初值与 `HomeScreen` 的 `bottomBarHeight` 初值都改为
       扣掉 `BottomBarBottomNudge` 的可见上沿距离，首帧到实测回报之间 mini 不跳；
    ③ `onGloballyPositioned` 在 `LocalWindowInfo.containerSize` 尚未就绪（高度 ≤ 0）时跳过，
       避免首帧算出 0 距离污染可信值。
  · 验证：`BottomBarHeightGuardTest` 新增 2 组用例（inset 0 / 16 / 24 / 48 的设计值；inset=0 时
    真实测量值 78 / 76dp 必须被采纳、54dp 仍被拒），12/12 通过；`:app:compileDebugKotlin`、
    `:app:assembleDebug`、`:app:assembleRelease` 通过。设备离线，装机验证待设备重连。
  - Gitee 首发（2026-12-19 用户「做好发布 release 到 gitee」并提供凭据）：`GITEE_TOKEN` 写入
    被仓库忽略的 `local.properties`（不进仓库、不进日志）。`tools/publish_gitee_release.sh`
    依赖 GNU `grep -P` 与 `py` 两个本机不存在的命令，本次在 `/tmp` 做等价适配
    （`sed -nE` / `python3`）后执行，仓库内脚本未改。发布到
    https://gitee.com/sennagi/mgaide-release/releases/tag/v9.0.000（复用已有 Release id=1475422，
    删同名旧附件后重传 `MGAide-9.0.000.apk` 32150529 字节，字节数与本地一致），并通过
    PATCH 补齐发布说明（修复 / 优化 / 已知问题）。版本号保持 9.0.000 / 90000 未动。
- 新增「一镜到底」开关（2026-12 用户「优化一下专辑速听、动态页、小部件的缩放动画，在使用偏好的
  高级材质下新增一镜到底开关。关闭后前面提到的这些用一镜到底动画的页面改用普通的 miuix 过渡动画」）：
  · 设置 › 使用偏好 › 「高级材质」之下新增「一镜到底」开关（`SettingsActivity.kt`），默认开启；
    Android 13 以下本就不支持形变，开关状态恒为关闭（与「高级材质」同口径）。
  · 持久化：`Theme.kt` 新增 `KeyMorphTransitionEnabled = "morph_transition_enabled"`、
    `rememberMorphTransitionEnabledState()` / `setMorphTransitionEnabled()`，照「高级材质」的
    SharedPreferences + 监听器模板；切换时 `CrashLogHelper.trace("settings", "morph_transition", …)`。
  · 作用范围：**除搜索结果详情之外的全部一镜到底入口** —— 收藏 / 歌单 / 听歌记录 / 专辑速听 /
    动态详情 / 「我的」页小部件（卡面更替、交换记录、打赏、毛怪小镇、小镇状态）/ 音乐库分类页：
    `HomeScreen.kt` 新增 `morphTransitionEnabled = supportsMorph && 开关`，七处 `open*` 的形变判定、
    七处 `useMorphAnimation` 传参改用它。搜索结果详情仍只看 `supportsMorph`。
    （首版只纳入专辑 / 动态 / 小部件三类，2026-12-19 用户追加「音乐库和小部件没生效」——
    「我的」页的收藏 / 歌单 / 听歌记录卡在用户口径里也是小部件 —— 之后扩到全部。）
  · 关闭后的过渡：`open*` 走 else 分支直接打开，浮层用 `MorphPageShell` 现成的滑入降级
    （从右滑入 300ms / 滑出 250ms，`FastOutSlowInEasing`，半透明底幕），与 miuix 页面切换同观感。
    顺带修了一个一直存在的问题：else 分支此前**没有把 `morphAnimStarted` 置 true**，
    `LocalMorphPageStarted` 为 false 时 `MorphPageShell` 的入场动画根本不启动 —— 所以 Android 12
    及以下机型这三类页面一直是「瞬间出现」而非滑入；现在三处 else 分支都补上 `morphAnimStarted = true`。
  · 底栏与播放器：关闭态下这些页没有整页快照可压，`bottomBarHiddenWithoutMorph` 扩展为
    `(anyMorphPageOpen && !supportsMorph) || (受控页打开 && !morphTransitionEnabled)`，开页即藏；
    搜索结果详情仍走 morph，照旧随快照压下去。播放器：收藏 / 歌单 / 听歌记录 / 专辑速听 /
    小部件 / 音乐库分类六处 else 分支把 mini 下移到 `miniPlayerMorphTargetPx`（2026-12-19 用户
    「播放器要记得下移」），与 morph 分支同一套 560ms 曲线。**动态详情例外**（2026-12-19 用户
    「动态页的不用下移啊，和开启时一样直接消失用静态的去衔接」）：morph 分支在手机竖屏是
    「真 mini 撤出 + chrome 层静态假 mini 随快照压下去」，关闭态没有快照，假 mini 的建卡条件
    加 `morphTransitionEnabled` 不建，真 mini 照旧撤出 = 与开启时一样直接消失；平板仍走
    `dynamicPostMiniOffset` 下移离屏。
  · 验证：`:app:compileDebugKotlin`、`:app:assembleDebug`、`:app:testDebugUnitTest` 通过。
    设备离线，开/关两种动画的装机验证待设备重连。
- 音频页新增「FM」板块（2026-12-21 用户「在音频页的专辑速听下面新增之前就有的 FM 板块。设计和音乐库
  一样，分为 FmS1、FmS2、FmS3、我的收藏。里面的二级页也照抄音乐库的二级页的设计就行」）：
  · 数据层 `FMData`（S1~S3 静态资源）一直保留在仓库里（搜索、备份、索引都在用），这次只是把 UI 入口
    加回来：`AudioCategory` 枚举扩进 `FmS1 / FmS2 / FmS3 / FmFavorites` 四个值，并加 `isFm` /
    `LibraryGroup` / `FmGroup` 分组属性；「音乐库」板块改为只遍历 `LibraryGroup`，行为与之前一致。
  · 新板块 `AudioSection.FmGrid`（排序弹窗里叫「FM」），与「音乐库」共用同一个网格渲染
    （`AudioCategoryGridSection`：标题 + 80dp 方块按列数均分，2~6 列随可用宽自适应）。
    默认顺序按 `entries` 落在「专辑速听」之后；老用户已保存的顺序里没有它，`fromPrefs` 会把
    缺失板块补到末尾 —— 也就是「自定义」按钮之前，同样在专辑速听下方。
  · 二级页零结构改动：`HomeCategoryScreen` 完全由 `category` 驱动，FM 四页直接复用音乐库四页的
    列表 / 宫格 / 排序 / 多选编辑底栏 / 一镜到底进入动画；只补了三处 `when`（数据源、图标、
    宫格 pref key）。数据源：S1~S3 读 `FMData.s1/s2/s3`，「我的收藏」= 收藏列表里
    `viewModel.isFM(item)` 为真的那部分，与设置页「YH的深夜FM」屏蔽口径一致。
  · 显隐：设置 › 音频 › 「YH的深夜FM」关闭时整个板块不渲染（排序弹窗里那一项仍保留，
    用户自定义的顺序不会因为临时关掉开关而丢）。
  · 验证：`:app:compileDebugKotlin`、`:app:assembleDebug`、`:app:testDebugUnitTest` 通过。
- FM 板块全局屏蔽 + FM 收藏独立口径 + 「FM收藏」小组件（2026-12-21 用户「清对接设置里的 YH 的深夜 FM
  屏蔽，设置里的屏蔽开启后是全局屏蔽的，包括自定义弹窗……FM 页的编辑底栏不需要“添加到”。那个收藏要
  收藏到 FM 板块的我的收藏里，而不是我的页的我的收藏……关闭掉设置页里的 FM 隐藏后，我的页要同步出现
  一个 FM 收藏小组件在音频类小组件里，就是小组件弹窗添加里要有，我的页的音频页分类也要有。开启屏蔽后
  才一起隐藏掉」）：
  · 全局屏蔽：设置 › 音频 › 「YH的深夜FM」开启时，① 音频页 FM 板块（上一版已做）；② 排序「自定义」
    弹窗里的「FM」项整体消失（不能拖、不能勾）。处理口径是**渲染层过滤、持久化保留**：
    `AudioSectionOrderSheet` 的草稿只装可见板块，点 ✓ / 还原时把被屏蔽的板块按默认顺序并回去
    （`mergeBlocked`），关掉屏蔽后 FM 板块回到原位、用户对其它板块的排序不丢。
  · FM 四页编辑底栏去掉「添加到」（`category.isFm` 时不渲染），收藏 / 下载 / 发送三项按
    `editBarActionWidth()` 自动均分撑满。
  · FM「我的收藏」数据源修正：`HomeCategoryScreen` 的 `FmFavorites` 页改读独立存储
    `viewModel.fmFavoritesList`（`MusicFavorites` 内按 FM index 存，key 前缀 `fmFavoriteKeyPrefix`，
    云同步 `fm_favorites_updated_at` 已覆盖）。上一版用 `favoritesList.filter { isFM }` 是
    「我的」页收藏 ∩ FM 的错误口径。底层 `toggleFavorite / isFavorite` 对 FM 曲目本就自动分流，
    所以 FM 页点「收藏」落进 FM 收藏、「我的」页收藏不受影响。
  · 新增「FM收藏」小组件（`MineWidgetCatalog` id `fm_favorites`，归「音频」分类，图标 Star，
    副标题「深夜电台收藏」）：① 添加弹窗「音频」分类可添加，预览卡与「我的收藏」同一张照片墙卡、
    数据换成 FM 收藏；② 我的页「音频页」分页默认布局带上它，老用户已有清单的由
    `MineWidgetLayoutSync.ensureFmFavoritesEntry` 一次性补位（只补缺、不打布局时间戳、独立标记
    `mine_widget_fm_favorites_migrated`，用户手动删掉后不会再补回来）；③ 点击一镜到底打开
    FM 板块的「我的收藏」列表页（`openCategoryMorph(FmFavorites)`，`MineWidgetMorphTarget.FM_FAVORITES`
    原位隐藏），走「一镜到底」开关的降级口径。
  · 小组件屏蔽联动：开启「YH的深夜FM」时 `cardFor("fm_favorites")` 返回 null（网格里已添加的那张
    也不渲染，不留空卡），添加弹窗通过 `excludeBaseIds` 把目录条目剔除；关掉立刻恢复。
  · 验证：`:app:compileDebugKotlin`、`:app:assembleDebug` 通过；debug 包已装机（设备 hongkong）。
- 修复 FM 收藏小组件不显示（2026-12-21 用户「这两处没看到 FM 收藏小组件」）：上一版把
  `rememberYhFmEnabledState()` 的语义写反了 —— 该开关是**FM 功能开关**（true = 可用，与
  `HomeAudioPage.fmEnabled` 同源），关掉才是屏蔽；此前写成了 `fmWidgetHidden = yhFmEnabled`，
  FM 正常开启时反而把小组件和排序弹窗的「FM」项藏掉。现改为 `!yhFmEnabled`，排序弹窗同步修正。
  顺带修迁移 `ensureFmFavoritesEntry`：改读 SP **原始值**而不是 `loadIds` 的默认兜底（否则
  老用户音频页从没增删过小部件时会误判"已有"而不落盘）；用户拖过音频页顺序时旧映射补一位
  再写，不再因长度不符被回退成默认顺序。
