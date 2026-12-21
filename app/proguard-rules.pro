# ============================================================
# General
# ============================================================

# ============================================================
# 加固（2026-12-16）：混淆强度
# ============================================================
# 之前的规则把 data.model / data.local / data.network 整包 `-keep`（类名 + 包名 + 成员全保留），
# 结果 4707 个 app 类里 4347 个保留原名，反编译后包结构、类名、字段名一览无余。
# 现在只保留「反射真的需要的东西」：字段名（Gson 按字段名匹配）、无参构造（R8 full mode
# 下反射实例化需要）、Retrofit 接口注解方法。类名、包名、方法名全部允许重命名。

# 允许跨包访问修饰符调整：R8 才能把类扁平化进同一个包并做更多内联/裁剪
-allowaccessmodification

# 把所有类压平进默认包（去掉 com.sennagiapp.mgaide.* 包层级）
-repackageclasses ''

# 用字符字典替换 R8 自动生成的 a/b/c 短名：降低"按名字猜类"的可读性
-obfuscationdictionary obfuscation-dictionary.txt
-classobfuscationdictionary obfuscation-dictionary.txt

# 多做几轮优化，尽量内联、合并
-optimizationpasses 5

# Keep Kotlin metadata (needed for reflection)
-keep class kotlin.Metadata { *; }

# Keep generic signatures (needed for Retrofit/Gson type tokens)
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod

# Keep enum valueOf and values methods
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Strip verbose/debug/info logs in release builds (keep Log.w / Log.e / Log.wtf)
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# ============================================================
# App data models (Gson serialization)
# ============================================================

# Gson 按「字段名」匹配 JSON，且 R8 full mode 下反射实例化还要求无参构造。
# 这两条只保留成员名/构造器，**不保留类名**，类本身照常被重命名与压平。
-keepclassmembers class com.sennagiapp.mgaide.** {
    <fields>;
    <init>();
}

# Retrofit 接口：保留接口方法与泛型签名（suspend fun getMusicList(): List<MusicItem>）。
# 方法上的 @retrofit2.http.* 注解由下方 `-keepclassmembers,allowshrinking,allowobfuscation interface *` 保留。
-keep interface com.sennagiapp.mgaide.data.network.ApiService { *; }

# Keep NearbyCardTransport JSON serialization
-keep class com.sennagiapp.mgaide.data.sync.NearbyCardTransport$CardData { *; }

# Retrofit generated classes
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Retrofit 2.11+ bundles official R8 full-mode consumer rules.
# Keep AnnotationDefault/RuntimeVisibleParameterAnnotations for generic service reflection safety.
-keepattributes AnnotationDefault, RuntimeVisibleParameterAnnotations

# OkHttp platform-specific classes
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Retrofit 2.11+ / OkHttp 4.12 / Okio 均自带官方 consumer ProGuard 规则，
# 不再宽泛 `-keep class retrofit2/okhttp3/okio.** { *; }`，允许 R8 正常裁剪未用类。

# ============================================================
# Gson
# ============================================================

# Gson 自带 consumer 规则；保留 Unsafe、@SerializedName 字段及 TypeToken 泛型签名
-keep class sun.misc.Unsafe { *; }

# Keep classes with @SerializedName
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Keep generic type tokens — must include { *; } so anonymous TypeToken subclasses
# retain their Signature attribute (object : TypeToken<List<MusicItem>>() {}.type)
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken { *; }

# ============================================================
# Room
# ============================================================

# Room generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keepclassmembers class * {
    @androidx.room.* <methods>;
    @androidx.room.* <fields>;
}

# ============================================================
# ML Kit (Barcode Scanning)
# ============================================================
# ML Kit 17.2.0 在 R8 full mode 下自带规则未完整覆盖 ComponentRegistrar 与
# 内部条码绑定反射类，必须显式保留，否则扫码打开即闪退。
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_barcode.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_barcode_bundled.** { *; }
-dontwarn com.google.mlkit.**

# ============================================================
# Coil / ZXing / Reorderable
# ============================================================
# Coil 自带官方 consumer 规则；ZXing（仅生成二维码）与 Reorderable 均为纯静态调用，
# 不再宽泛 `-keep`，让 R8 裁掉未用条码格式与未使用代码。
-dontwarn coil.**
-dontwarn com.google.zxing.**
-dontwarn sh.calvin.reorderable.**

# ============================================================
# NanoHTTPD
# ============================================================

-keep class org.nanohttpd.** { *; }
-keep class fi.iki.elonen.** { *; }

# ============================================================
# MIUIX
# ============================================================
# 注意：禁止 `-keep class top.yukonga.miuix.** { *; }`，否则 R8 无法裁剪
# miuix-icons-android 与 8.6 MB 的 miuix-glass-icons-android 中数千个未用图标。
# Compose 组件与图标均为静态引用，miuix-nav 的 @Serializable 路由由 kotlinx.serialization 规则保留。
-dontwarn top.yukonga.miuix.**

# ============================================================
# Backdrop & Shapes (Liquid Glass effects)
# ============================================================

-keep class com.kyant.backdrop.** { *; }
-keepclassmembers class com.kyant.backdrop.** { *; }
-keep interface com.kyant.backdrop.** { *; }
-keepclassmembers interface com.kyant.backdrop.** { *; }

-keep class com.kyant.shapes.** { *; }
-keepclassmembers class com.kyant.shapes.** { *; }
-keep interface com.kyant.shapes.** { *; }
-keepclassmembers interface com.kyant.shapes.** { *; }

# CornerBasedShape 接口及其 default-method 必须保留，
# R8 优化接口层级后会导致 lens() 中 invoke-interface 找不到 cornerRadii。
-keep class com.kyant.shapes.CornerBasedShape { *; }
-keep class * implements com.kyant.shapes.CornerBasedShape { *; }
-keepclassmembers class * implements com.kyant.shapes.CornerBasedShape { *; }

-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, AnnotationDefault
-dontwarn com.kyant.**

# ============================================================
# Compose / Material
# ============================================================

# Keep Compose runtime (usually automatic, but safe to include)
-dontwarn androidx.compose.**

# Keep material-icons-extended from being stripped incorrectly
# (R8 will remove unused icons automatically)

# ============================================================
# WindowInsetsCompat - prevent R8 from inlining API 31+ calls
# ============================================================
# WindowInsets.getRoundedCorner(int) is API 31+ (Android 12+).
# Keep WindowInsetsCompat impl classes so version checks survive R8 inlining.
-keep class androidx.core.view.WindowInsetsCompat { *; }
-keep class androidx.core.view.WindowInsetsCompat$* { *; }
-keep class androidx.core.view.RoundedCorner { *; }
-keep class androidx.core.graphics.RoundedCorner { *; }

# ============================================================
# 2026-12-18 修复：R8 full mode 下 Retrofit suspend 返回类型被剥签名
# ============================================================
# 症状：资源市场页「加载失败」/ 所有 Retrofit 接口拿到的类型退化成 Object。
# 根因：R8 full mode 会把「非 keep 类」的泛型签名剥掉；suspend 方法的真实返回类型
# 藏在 Continuation<T> 参数里，Retrofit 靠 getGenericParameterTypes() 读它。
# 只 keep 接口（ApiService）不够——Continuation 被 allowobfuscation 重命名后，
# 方法上的 Signature 注解仍然被剥，Retrofit 解析出裸 Continuation → 返回类型退化为 Object。
# 必须把 kotlin.coroutines.Continuation 整类保留（不能 allowobfuscation），
# 方法签名里的 Continuation<T> 才会随 -keepattributes Signature 一起保留。
-keep class kotlin.coroutines.Continuation { *; }

# ============================================================
# 2026-12-18 修复：Gson 反射实例化的 data class 被 R8 优化成抽象壳 / 裁掉
# ============================================================
# 症状：文章推荐页「加载失败: Abstract classes can't be instantiated! Class name: weak」；
# 资源市场页加载失败（MarketResourceItem 同样被抽象化）。
# 根因：这些 data class 只有反射使用（Gson 反序列化，没有直接 new），R8 看不到直接
# 实例化点，就把字段/构造器裁掉，只留带 $stable 的抽象壳；类名还会被混淆字典改成
# 普通单词（如 ArticleResponse → weak），Gson 反射 newInstance 撞上 abstract 即失败。
# 通用规则（见上）只 keep 了成员，没阻止 R8 把「无直接 new」的类抽象化，
# 因此这里对已确认受影响的 Gson 反射 model 显式保留结构：允许改名（allowobfuscation），
# 保留字段名与无参构造（Gson 依赖），同时防止类被抽象化。
# 已确认被抽象化/裁掉（仅 Gson 反射使用，无直接构造）：
#   ArticleResponse / ArticleItem（文章推荐）
#   MarketResourceItem（资源市场）
#   EventResponse / EventData / EventLink / EventTip（活动情报）
# 注意：若新增纯 Gson 反射（无直接构造、无 @SerializedName）的 data class，需在此补一条，
# 或给字段加 @SerializedName（Gson consumer rule 会保留字段，阻止抽象化）。
-keep,allowobfuscation class com.sennagiapp.mgaide.ui.tools.ArticleResponse { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.ui.tools.ArticleItem { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.data.model.MarketResourceItem { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.ui.tools.EventResponse { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.ui.tools.EventData { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.ui.tools.EventLink { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.ui.tools.EventTip { <fields>; <init>(); }

# ============================================================
# 2026-12-18 修复：更新检查链路 + 旧版专辑/打卡迁移的 Gson 反射回归
# ============================================================
# 症状：设置页「检查更新」失败、更新日志列表空白、首页更新弹窗不出现
#      （HomeScreen 里 runCatching 把异常吞了，只表现为不弹窗）；
#      旧版专辑 JSON 数组解析失败、旧版厦门打卡数据迁移失效。
# 根因：b5a13a9f 加固提交删掉了这些类的整包 keep，而通用 keepclassmembers 只保成员
#      不保类 → R8 把「仅被 Gson 反射使用、源码无直接 new」的类整体裁掉（HomeUpdateLogEntry /
#      UpdateLogEntry / AlbumEntry），并擦掉匿名 TypeToken 泛型签名（变 List<Object>），
#      Gson 于是返回 LinkedTreeMap，后续强转 ClassCastException。
# 注意：TypeToken 的泛型实参必须在 mapping/dex 中保留原名（不能 allowobfuscation 到被裁类），
#      所以这几条同时保住类型与字段名。
-keep,allowobfuscation class com.sennagiapp.mgaide.ui.home.HomeUpdateLogEntry { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.ui.settings.UpdateLogEntry { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.data.model.AlbumEntry { <fields>; <init>(); }
# XiamenMarksStore.LegacyXiamenMarkedStore 被 R8 抽象化（改名 XiamenMarksStore$abstract），
# 同上原因：仅被 legacyType 反射使用；显式保留结构以免走回 ArticleResponse 的老路。
-keep,allowobfuscation class com.sennagiapp.mgaide.data.model.XiamenMarksStore$LegacyXiamenMarkedStore { <fields>; <init>(); }

# ============================================================
# 2026-12-19 修复：官方云同步拉下来的包被 R8 剥成空壳（收藏 / 听歌记录一直为空）
# ============================================================
# 症状：release 包登录正常、网络正常、日志里一条 MgaideSync 的 Log.w 都没有，
# 但「听歌记录」和「收藏」永远是空的 —— 云端数据拉不下来。
# 根因：MvCloudSyncPullResponse 及其整棵嵌套树只被 Gson 反射读写（源码里没有
# 直接 new），R8 full mode 把它当「仅反射使用」的类处理：顶层 40+ 个字段只剩
# audioSettings / cardProfile / device 三个（mapping.txt 里 gi5 块仅 3 行字段），
# PlaybackRecord 只剩 item 一个字段，favorites / playbackHistory / listeningHistory
# 等全部消失。Gson 解析时 JSON 字段无处落脚 → 得到一个「几乎全 null」的空壳 →
# isNotModified() 因 cardProfile 非空判 false → 流程继续并把空分区应用到本地 →
# 收藏/历史被空数据覆盖，且全程不抛异常、不打 Log.w（第三次同模式回归：
# 8.6.768 资源市场/文章推荐、900001 更新检查之后）。
# 修法：沿用上面的口径，对同步模型族逐个 keep 结构（允许改名）。
# 覆盖范围 = MvCloudSyncPullResponse 的整棵字段树 + 推送请求/响应：
#   顶层：MvCloudSyncPullResponse / MvCloudSyncPushRequest / MvCloudSyncPushResponse
#   分区：MvDeviceInfo / MvWebCardSyncEntry / MvFavoriteMusicKey / MvExchangedCardDelete /
#         MvPrefEntry / MvWebDavSettingsPart / MvWebDavRadarPart
#   嵌套：PlaybackRecord(MvPlaybackRecord) / MusicItem / IdentityCard / XiamenMarkedStore /
#         XiamenMarkDelete / TownTransferRecord / MineWidgetLayoutDoc(+Tab/Entry) / CardProfile / MgUserProfile
#   枚举：MvMusicCatalog（valueOf 反射，由通用 enum 规则保 values/valueOf）
-keep,allowobfuscation class com.sennagiapp.mgaide.viewmodel.MvCloudSyncPullResponse { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.viewmodel.MvCloudSyncPushRequest { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.viewmodel.MvCloudSyncPushResponse { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.viewmodel.MvDeviceInfo { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.viewmodel.MvWebCardSyncEntry { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.viewmodel.MvFavoriteMusicKey { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.viewmodel.MvExchangedCardDelete { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.viewmodel.MvPrefEntry { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.viewmodel.MvWebDavSettingsPart { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.viewmodel.MvWebDavRadarPart { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.data.model.PlaybackRecord { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.data.model.MusicItem { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.data.model.IdentityCard { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.data.model.XiamenMarkedStore { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.data.model.XiamenMarkDelete { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.data.town.TownTransferRecord { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.data.mine.MineWidgetLayoutDoc { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.data.mine.MineWidgetTabLayout { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.data.mine.MineWidgetLayoutEntry { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.viewmodel.CardProfile { <fields>; <init>(); }
-keep,allowobfuscation class com.sennagiapp.mgaide.viewmodel.MgUserProfile { <fields>; <init>(); }
