# 源码地图

应用业务源码位于 [`app/src/main/java/com/sennagiapp/mgaide/`](../app/src/main/java/com/sennagiapp/mgaide)。下表中的路径均相对此目录。应用路由在 `nav/`，`:miuix-nav` 是导航库。页面开发从应用路由查起。

| 要改的行为 | 从哪里读起 | 改动放在哪里 |
| --- | --- | --- |
| 首页、分类页与播放入口 | `nav/NavGraph.kt`、`ui/home/HomeScreen.kt` | 音频首页由 `HomeAudioPage` 组合，曲库、Live、切片和素材由 `HomeCategoryScreen` 渲染。横竖屏底栏共用 `HomeBottomControls`。 |
| 曲库加载、离线恢复与缓存 | `viewmodel/library/MusicLibraryCatalog.kt` | 四档曲库的原始列表用于索引和快照，页面观察经过筛选的列表。专辑数据归 `AlbumCatalog`，搜索和推荐归 `LibraryDiscovery`，冷藏归 `ColdSongStorage`，播放缓存和字段缓存任务归 `LibrarySongCache`。 |
| 播放、切歌、队列和进度 | `viewmodel/playback/MusicPlaybackController.kt` | 控制器管理 Media3 连接、回调和当前队列。`PlaybackTimeline` 建立列表项与媒体 ID 的映射，`PlaybackSessionPreferences` 读写断点，`PlaybackLyrics` 和 `AudioPreviewPlayer` 分别管理歌词与试听。页面通过共享 VM 发出动作，听歌事件交给 `MusicPlaybackHistory`。 |
| 收藏、历史与下载 | `MGAideApplication.kt`、`viewmodel/MusicViewModel.kt` | 页面从应用级共享 VM 读状态、发动作。收藏归 `MusicFavorites`，会话与历史投影归 `MusicPlaybackHistory`，事件写入 `data/history/PlayEventStore.kt`。下载执行与排队分别归 `download/MusicDownloads.kt` 和 `DownloadQueue.kt`。已下载文件索引由 `DownloadedMusicFiles` 维护，分享音频的 URI 与进度由 `SongFileSharing` 提供。 |
| 云端、局域网与 WebDAV 同步 | `viewmodel/sync/MusicSyncCoordinator.kt` | 协调器负责调度。VM 将同一把互斥锁注入收藏与同步。传输逻辑进入对应后端，合并规则在 `MusicSyncMerge.kt` 或相应业务所有者。收藏的合并判据（含墓碑）唯一出处是 `data/sync/FavoriteMerge.kt`，墓碑存储是 `data/sync/FavoriteTombstoneStore.kt` —— 三条链路都从这里调，不要在收藏类或各后端里重新实现。需要回写其他功能时查询 `MusicSyncLocalData` 已提供的操作。 |
| 设置与共享数据 | `ui/settings/`、`data/`、`download/` | 设置页持有 Compose 观察和交互。倍速与进度条选项在 `data/playback/`，过滤规则在 `data/library/`，文件命名在 `download/DownloadNamingMode.kt`，小镇流水在 `data/town/`。修改已有偏好时沿用存储键。 |
| 图库、表情与账号档案 | `data/repository/WallpaperRepository.kt`、`data/model/MgUserProfile.kt` | 图库和搜索共用完整集合，雷达只取表情索引。页面、服务和雷达读取同一份账号模型。 |
| 登录、退出、档案恢复和毛吧动态 | `viewmodel/account/MusicAccountSession.kt` | 会话持有登录与退出共用的锁、CookieJar、当前身份及偏好监听。`MgAccountGateway` 发账号请求，`MaobaFeed` 管理分页，`AccountLocalData` 区分登出隐藏本地数据和换号清理。同步通过 `AccountSyncActions` 接收会话事件。 |
| 名片扫描、交换与地点补全 | `viewmodel/cards/CardExchangeController.kt` | 扫码与确认共用保存流程。`ExchangedCardHistory` 提供 Room 记录及其可观察列表，`CardDeletionLedger` 保存删除记录，`ExchangeLocationResolver` 负责定位和地理编码。同一人的不同次交换按 ID 和交换时间区分，后台只补全仍在等待定位的那一条。 |
| 雷达擦肩记录、备份与同步 | [`data/radar/RadarCaptureStore.kt`](../app/src/main/java/com/sennagiapp/mgaide/data/radar/RadarCaptureStore.kt) | 扫描、删除、地址补全、备份导入和同步都通过此处更新记录。记录按用户 ID 和捕获时间识别；同步还要应用删除墓碑。地址查询返回后，只补写仍存在且坐标相符的粗略地址。 |
| 厦门店铺收藏、打卡与旧标记迁移 | `viewmodel/xiamen/XiamenMarksController.kt`、`data/xiamen/` | 详情页、列表和同步共用标记状态。控制器通过 `XiamenMarksStore` 读写现有文件。`XiamenStoreIndex` 将旧店名和地址映射为店铺 ID，`XiamenSyncRules` 处理各同步后端的字段优先级和删除时间戳。 |
| 「我的」小部件 | `ui/mine/MineScreen.kt` | 页面编排在宿主，目录、添加弹层、编辑网格分别在 `MineWidgetCatalog.kt`、`MineWidgetAddSheet.kt`、`MineWidgetGrid.kt`。布局偏好和同步文档放在 `data/mine/`。 |

## MusicViewModel 的职责边界

[`MGAideApplication.sharedMusicViewModel`](../app/src/main/java/com/sennagiapp/mgaide/MGAideApplication.kt) 持有应用级实例。[`MusicViewModel.kt`](../app/src/main/java/com/sennagiapp/mgaide/viewmodel/MusicViewModel.kt) 向页面公开状态和操作，组装上表中的功能组件，并连接它们的回调。例如，`playMusic` 直接交给播放控制器，曲库刷新后的 `enrichLibraryDependents` 则依次通知收藏和历史组件。需要调整收藏刷新或历史清理规则时，从对应组件入手。

| 在 VM 中查找 | 这里负责的行为 |
| --- | --- |
| 初始化、`isHistoryFileOwner`、`onCleared` | 连接组件、判断当前实例是否拥有历史文件，以及清理监听和播放器。 |
| `backupMusicSnapshot`、`coldStorageCandidates` | 从多个组件取当前数据，分别组成备份快照和冷藏候选歌曲。 |
| 底栏选中项、小部件编辑态、横屏沉浸模式、打赏须知 | 保存跨页面使用的界面状态，其中沉浸模式和打赏须知还会写入偏好。 |
| `importRadarMerge`、`isNetworkAvailable` | 备份导入分别交给 `RadarChat` 和 `RadarCaptureStore`，VM 汇总两者的新增条数。`isNetworkAvailable` 查询当前网络是否声明互联网能力。 |

## 改代码时怎样选位置

- 先用调用方定位现行实现，例如 `rg -n -w MaterialRowActions app/src`。已有组件可以表达新行为时，修改该组件和真实调用点。新逻辑具有独立状态、数据来源或生命周期时，再按职责建文件。
- `data/` 和 `download/` 可以被界面、VM、服务复用。`viewmodel/` 编排业务并向界面提供状态。业务层需要的枚举、规则或存储若定义在界面文件，迁到所属功能包后让页面引用它。
- 清理前用 `rg -n -w <符号名>` 查声明、调用、导入别名和方法引用。系统通过 Manifest、生命周期回调、反射或序列化访问的代码要单独核对。删除旧入口时一并处理它专用的辅助函数、导入和星号导入豁免，保留现行入口仍在使用的组件。
- 普通回归测试在 [`app/src/test/`](../app/src/test)，Android 进程、设备与 Compose 交互测试在 [`app/src/androidTest/`](../app/src/androidTest)。测试文件按被测功能命名，例如 `utils/LrcParserTest.kt` 和 `data/town/TownTransferHistoryStoreTest.kt`。

## 自动检查覆盖什么

[`tools/check_rules.sh`](../tools/check_rules.sh) 是本地和 CI 共用的入口，使用 Bash 和 Python 3.8 及以上版本。它检查存储与网络约定、星号导入基线，并调用 [`check_architecture.py`](../tools/check_architecture.py) 检查应用包路径及以下源码引用。

| 来源 | 会被拦截的引用 |
| --- | --- |
| `data/`、`download/` | 应用的 `ui.*`、`viewmodel.*` |
| `viewmodel/`（包括 `sync/`） | 应用的 `ui.*` |
| `viewmodel/` 下的功能子包 | 具体的 `MusicViewModel` 类 |
| 应用生产代码 | 在 `MGAideApplication` 以外显式构造音乐 VM，或用 `viewModel<MusicViewModel>()`、`by viewModels()` 等形式取得副本 |
| `viewmodel/MusicViewModel.kt` | 将已拆出的典型实现重新写回门面，例如 `runWebDavSync`、`saveFavorites`、`startPlaybackTimer` |

检查扫描 `app/src/main/java` 和 `app/src/main/kotlin` 下的生产源码，核对 MGAide 命名空间的目录、导入、直接使用的全限定名和上述构造模式。删除历史星号导入时，同时从 `tools/star_import_baseline.txt` 移除相应条目。旧数据能否迁移、系统入口可否触达，仍需结合调用链和回归测试判断。
