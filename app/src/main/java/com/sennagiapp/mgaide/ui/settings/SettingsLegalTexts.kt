package com.sennagiapp.mgaide.ui.settings

import com.sennagiapp.mgaide.ui.i18n.AppLang
import com.sennagiapp.mgaide.ui.i18n.AppLanguage.resolved

/**
 * 设置-「软件使用条款」「隐私协议」的正文。
 *
 * 这两份是成篇的法律文本，段落顺序必须与中文严格一一对应，塞进 `tr(...)` 的具名参数会
 * 变成几百行的单条调用、既难读也容易漏段。这里按语言整篇存放，调用方只按当前语言取一份。
 *
 * 中日英粤四份的**条目数量与顺序完全一致**，段落之间用空串分隔（渲染层靠空串出段间距）。
 * 译文以中文原意为准，不做增删；日语用です・ます体，英语用简洁陈述句。
 */
internal object SettingsLegalTexts {

    /** 软件使用条款。 */
    fun terms(appName: String): List<String> = when (resolved) {
        AppLang.JA -> termsJa(appName)
        AppLang.EN -> termsEn(appName)
        AppLang.ZH_HK -> termsHk(appName)
        else -> termsZh(appName)
    }

    /** 隐私协议。 */
    fun privacy(appName: String): List<String> = when (resolved) {
        AppLang.JA -> privacyJa(appName)
        AppLang.EN -> privacyEn(appName)
        AppLang.ZH_HK -> privacyHk(appName)
        else -> privacyZh(appName)
    }

    /** 条目标题的行首标记：「1、」「1. 」「1 」都算标题行（渲染层据此加粗）。 */
    val HeadingPattern = Regex("^\\d+\\s*[、.．]\\s*.*")

    // ── 软件使用条款 ──────────────────────────────────────────────

    private fun termsZh(appName: String) = listOf(
        "1、适用范围",
        "$appName 提供本地音乐浏览与播放、收藏与列表管理、歌词与音效、名片交换与交换记录、直播状态提醒、毛怪小镇、雷达、浮动歌词，以及可选的账号云同步与 WebDAV／局域网同步等功能。使用本软件即表示你已阅读并同意本条款。",
        "",
        "2、免费与用途",
        "本软件无任何强制性收费内容，你可以免费获取并使用。本软件仅供学习交流、科研等非商业性质用途，请勿将本软件用于商业目的。",
        "",
        "3、账号与云端服务",
        "登录毛怪俱乐部账号后，收藏、播放记录、名片与交换记录、偏好设置、主页小部件布局等会同步到开发者自建服务器，用于多设备一致与换机恢复。云端数据与账号绑定；你可在账号页退出登录，或联系我们删除云端数据。未登录时上述功能仅在本机生效。",
        "",
        "4、功能与权限",
        "为实现特定功能，应用可能请求系统权限：\n• 通知：直播提醒与后台播放通知\n• 蓝牙与附近设备：用于「靠近」模式发现附近设备、交换名片与雷达\n• 相机：用于扫码传递名片\n• 麦克风：用于雷达语音消息\n• 定位（可选）：用于在交换记录中标注交换发生的城市\n• 存储/媒体访问：用于读取与管理本地媒体资源\n• 悬浮窗（可选）：用于在其他应用上层显示浮动歌词\n• 生物识别（可选）：用于毛怪小镇转账前本机校验\n• 安装未知来源应用（可选）：用于下载更新后跳转系统安装器\n你可以拒绝或在系统设置中撤回授权；撤回后相关功能可能受限。",
        "",
        "5、网络与第三方服务",
        "当你启用在线内容或同步功能时，会产生必要的网络请求。例如：\n• 哔哩哔哩直播：查询直播状态与获取播放地址\n• 网易云音乐：获取评论内容\n• 开发者自建服务器：账号登录与云同步\n• WebDAV 服务器：你自主配置的云端同步\n• 局域网同步：同一网络下的设备互联\n上述服务的可用性、稳定性与合规性由对应服务提供方与网络环境决定。",
        "",
        "6、用户内容与责任",
        "你对自己导入、选择、发布或同步的内容负责，包括名片资料、雷达消息与小镇留言。请确保你拥有相关内容的合法使用权，且不发布违法、侵权或骚扰性内容。若你将数据同步到第三方服务器（如 WebDAV），其访问控制、账号安全与备份由你自行负责。",
        "",
        "7、免责声明与风险提示",
        "本软件按“现状”提供，不保证与所有操作系统或硬件设备兼容。由于设备环境、系统限制、网络波动或第三方服务变化导致的功能异常、数据不同步、通知延迟、信息或数据丢失等，在法律允许范围内，开发者不承担由此产生的间接损失。毛怪小镇的憨币等虚拟数值仅在本软件内有效，不构成任何财产权益。",
        "",
        "8、条款更新",
        "我们可能在版本更新时调整条款内容。更新后继续使用视为接受变更。",
    )

    private fun termsJa(appName: String) = listOf(
        "1. 適用範囲",
        "$appName は、ローカル楽曲の閲覧と再生、お気に入りとリストの管理、歌詞と音響効果、名刺の交換と交換記録、配信状態の通知、マオグアイタウン、レーダー、フローティング歌詞、任意のアカウントクラウド同期と WebDAV／LAN 同期などの機能を提供します。本ソフトウェアを使用した時点で、本規約に同意したものとみなします。",
        "",
        "2. 無償と利用目的",
        "本ソフトウェアに強制的な課金はなく、無償で入手・利用できます。学習・交流・研究など非商業的な用途に限り、商業目的での使用はご遠慮ください。",
        "",
        "3. アカウントとクラウドサービス",
        "マオグアイクラブのアカウントでログインすると、お気に入り、再生履歴、名刺と交換記録、設定、ホームのウィジェット配置などが開発者の自前サーバーへ同期され、複数端末での一致と機種変更時の復元に使われます。クラウドのデータはアカウントに紐づきます。アカウント画面からログアウトでき、クラウドデータの削除はお問い合わせください。未ログインの場合、これらの機能は本機のみで動作します。",
        "",
        "4. 機能と権限",
        "機能の実現のため、アプリは次の権限を求めることがあります：\n• 通知：配信リマインダーとバックグラウンド再生の通知\n• Bluetooth と付近のデバイス：「近づく」モードでの端末検出、名刺交換、レーダー\n• カメラ：QR コードによる名刺の受け渡し\n• マイク：レーダーの音声メッセージ\n• 位置情報（任意）：交換記録に交換した都市を記録\n• ストレージ／メディア：ローカルのメディアを読み取り・管理\n• オーバーレイ表示（任意）：他のアプリの上にフローティング歌詞を表示\n• 生体認証（任意）：タウンでの送金前の本機確認\n• 不明な提供元のアプリのインストール（任意）：更新のダウンロード後にインストーラーへ移動\n拒否することも、システム設定で後から取り消すこともできます。取り消した場合、該当機能が制限されることがあります。",
        "",
        "5. ネットワークと第三者サービス",
        "オンライン機能や同期を有効にすると、必要な通信が発生します。例：\n• bilibili ライブ：配信状態の照会と再生 URL の取得\n• NetEase Cloud Music：コメントの取得\n• 開発者の自前サーバー：ログインとクラウド同期\n• WebDAV サーバー：ご自身で設定したクラウド同期\n• LAN 同期：同じネットワーク内の端末どうしの連携\nこれらの可用性・安定性・適合性は、各サービスの提供者とネットワーク環境に依存します。",
        "",
        "6. ユーザーのコンテンツと責任",
        "読み込み・選択・投稿・同期したコンテンツ（名刺の情報、レーダーのメッセージ、タウンの書き込みを含む）についてはご自身が責任を負います。適法な利用権をお持ちであること、および違法・権利侵害・迷惑な内容を投稿しないことをご確認ください。第三者サーバー（WebDAV など）へ同期する場合、そのアクセス制御・アカウントの安全性・バックアップはご自身の責任で行ってください。",
        "",
        "7. 免責事項とリスク",
        "本ソフトウェアは「現状のまま」提供され、すべての OS やハードウェアとの互換性を保証するものではありません。端末環境・システム制限・通信の変動・第三者サービスの変更により生じた不具合、同期の不整合、通知の遅延、情報やデータの損失などについて、開発者は法律で認められる範囲で間接的な損害を負いません。タウンの憨幣などの仮想値は本ソフトウェア内でのみ有効で、いかなる財産的権利も構成しません。",
        "",
        "8. 規約の変更",
        "バージョン更新に伴い規約を改定することがあります。改定後も使用を続けた場合、変更に同意したものとみなします。",
    )

    private fun termsEn(appName: String) = listOf(
        "1. Scope",
        "$appName offers local music browsing and playback, favorites and playlist management, lyrics and audio effects, card exchange and history, live status alerts, MaoGuai Town, Radar, floating lyrics, plus optional account cloud sync and WebDAV/LAN sync. Using the app means you have read and accept these terms.",
        "",
        "2. Free to use",
        "There is no mandatory charge; you may get and use the app free of charge. It is meant for study, exchange and research, not commercial use.",
        "",
        "3. Accounts and cloud service",
        "Signing in with a MaoGuai Club account syncs favorites, playback history, card and exchange records, preferences and home widget layout to the developer's own server, so they stay consistent across devices and survive a device change. Cloud data is tied to your account. You can sign out on the account page, or contact us to delete cloud data. Without signing in, these features work on this device only.",
        "",
        "4. Features and permissions",
        "Some features ask for system permissions:\n• Notifications: live stream reminders and background playback controls\n• Bluetooth and nearby devices: find nearby devices in Near mode, exchange cards, Radar\n• Camera: pass cards by QR code\n• Microphone: Radar voice messages\n• Location (optional): record the city where an exchange happened\n• Storage/media: read and manage local media\n• Display over other apps (optional): show floating lyrics above other apps\n• Biometrics (optional): local check before a Town transfer\n• Install unknown apps (optional): open the installer after a downloaded update\nYou may decline, or revoke later in system settings. Revoking may limit the related features.",
        "",
        "5. Network and third-party services",
        "Enabling online features or sync produces necessary network requests, for example:\n• bilibili Live: check live status and fetch the stream URL\n• NetEase Cloud Music: fetch comments\n• The developer's own server: sign-in and cloud sync\n• WebDAV server: the cloud sync you configure yourself\n• LAN sync: connect devices on the same network\nAvailability, stability and compliance of these services depend on their providers and your network.",
        "",
        "6. Your content and responsibility",
        "You are responsible for content you import, select, post or sync, including card details, Radar messages and Town posts. Make sure you hold the rights to use it and do not post anything unlawful, infringing or harassing. If you sync data to a third-party server such as WebDAV, access control, account security and backups are up to you.",
        "",
        "7. Disclaimer",
        "The app is provided \"as is\" and is not guaranteed to work on every OS or device. Within the limits of the law, the developer is not liable for indirect losses caused by device conditions, system limits, network fluctuation or third-party service changes, including malfunctions, out-of-sync data, delayed notifications, or loss of information or data. Virtual values such as Town coins are valid only inside the app and grant no property rights.",
        "",
        "8. Changes to these terms",
        "We may revise these terms with app updates. Continued use after a revision means you accept the changes.",
    )

    private fun termsHk(appName: String) = listOf(
        "1、適用範圍",
        "$appName 提供本地音樂瀏覽同播放、收藏同列表管理、歌詞同音效、名片交換同交換記錄、直播狀態提醒、毛怪小鎮、雷達、浮動歌詞，以及可選嘅帳號雲同步同 WebDAV／區域網同步等功能。使用本軟件即表示你已閱讀並同意本條款。",
        "",
        "2、免費同用途",
        "本軟件冇任何強制收費內容，你可以免費獲取同使用。本軟件只供學習交流、科研等非商業用途，請勿用於商業目的。",
        "",
        "3、帳號同雲端服務",
        "登入毛怪俱樂部帳號之後，收藏、播放記錄、名片同交換記錄、偏好設定、主頁小部件佈局等會同步去開發者自建伺服器，用嚟多裝置一致同換機恢復。雲端數據同帳號綁定；你可以喺帳號頁登出，或者聯絡我哋刪除雲端數據。未登入時上述功能只喺本機生效。",
        "",
        "4、功能同權限",
        "為實現特定功能，app 可能會要求系統權限：\n• 通知：直播提醒同後台播放通知\n• 藍牙同附近裝置：用「靠近」模式發現附近裝置、交換名片同雷達\n• 相機：用嚟掃碼傳遞名片\n• 麥克風：用嚟雷達語音訊息\n• 定位（可選）：喺交換記錄標註交換發生嘅城市\n• 儲存／媒體存取：用嚟讀取同管理本地媒體資源\n• 懸浮窗（可選）：喺其他 app 上層顯示浮動歌詞\n• 生物識別（可選）：小鎮轉賬前本機核對\n• 安裝未知來源 app（可選）：下載更新後跳去系統安裝器\n你可以拒絕，或者喺系統設定撤回授權；撤回之後相關功能可能受限。",
        "",
        "5、網絡同第三方服務",
        "當你啟用線上內容或者同步功能，會產生必要嘅網絡請求。例如：\n• 嗶哩嗶哩直播：查詢直播狀態同獲取播放地址\n• 網易雲音樂：獲取評論內容\n• 開發者自建伺服器：帳號登入同雲同步\n• WebDAV 伺服器：你自行配置嘅雲端同步\n• 區域網同步：同一個網絡下嘅裝置互聯\n上述服務嘅可用性、穩定性同合規性由對應服務提供方同網絡環境決定。",
        "",
        "6、用戶內容同責任",
        "你對自己導入、選擇、發佈或者同步嘅內容負責，包括名片資料、雷達訊息同小鎮留言。請確保你擁有相關內容嘅合法使用權，並且唔發佈違法、侵權或者騷擾性內容。如果你將數據同步去第三方伺服器（例如 WebDAV），其存取控制、帳號安全同備份由你自行負責。",
        "",
        "7、免責聲明同風險提示",
        "本軟件按「現狀」提供，唔保證同所有系統或者硬件裝置兼容。因為裝置環境、系統限制、網絡波動或者第三方服務變化而導致嘅功能異常、數據唔同步、通知延遲、資料或數據遺失等，喺法律允許範圍內，開發者唔承擔由此產生嘅間接損失。小鎮嘅憨幣等虛擬數值只喺本軟件內有效，唔構成任何財產權益。",
        "",
        "8、條款更新",
        "我哋可能會喺版本更新時調整條款內容。更新後繼續使用視為接受變更。",
    )

    // ── 隐私协议 ──────────────────────────────────────────────────

    private fun privacyZh(appName: String) = listOf(
        "1、我们收集什么信息",
        "$appName 以本地功能为主，不会在后台主动收集与上传你的个人信息。为了实现你主动使用的功能，应用可能在本机或通过你选择的同步方式处理以下数据：\n• 播放与收藏数据、列表与排序偏好、歌词与音效设置\n• 名片资料（卡面样式、居住地、联系方式、个性留言）\n• 交换记录（对方名片、交换时间；若你授权定位，则包含交换城市与坐标）\n• 账号资料（UID、昵称、头像）与必要的网络会话信息\n• 毛怪小镇数据（憨币余额、皮肤、家园传送点、转账记录）\n• 雷达消息与主页小部件布局",
        "",
        "2、账号与云同步",
        "登录毛怪俱乐部账号后，上述数据会上传至开发者自建服务器，用于多设备一致与换机恢复；未登录时不上传。云端数据按账号隔离，仅你本人登录后可读取。你可在账号页退出登录停止同步，或联系我们删除云端数据。数据在传输过程中使用加密连接。",
        "",
        "3、权限说明",
        "• 通知：用于直播提醒与后台播放控制\n• 蓝牙与附近设备：用于「靠近」模式发现附近设备、交换名片与雷达；蓝牙仅在设备发现与连接期间使用，不会持续扫描或收集位置信息\n• 相机：仅在你主动扫码时启用\n• 麦克风：仅在你按住录音发送雷达语音消息时启用\n• 定位（可选）：仅在你允许后用于推断交换发生城市；拒绝定位时交换记录显示「未知地点」\n• 存储/媒体访问：用于读取本地音乐/素材\n• 悬浮窗（可选）：仅用于在其他应用上层显示浮动歌词\n• 生物识别（可选）：仅用于毛怪小镇转账前的本机身份校验，指纹与人脸数据不出本机\n你可以随时在系统设置撤回授权。",
        "",
        "4、数据存储与同步",
        "数据默认存储在本机。若你登录账号、启用云同步、WebDAV 或局域网同步，应用会按你的配置与指令与对应服务器/设备交换数据。第三方同步（如 WebDAV）的访问控制、保密与备份取决于你所选择的服务与网络环境。",
        "",
        "5、第三方服务与网络请求",
        "当你使用直播提醒、歌词与评论、在线资源或同步功能时，应用需要访问第三方服务（如哔哩哔哩、网易云音乐、你配置的 WebDAV 服务等）。这些服务的隐私政策与数据处理规则由其自身决定，我们仅按功能所需传输必要参数。",
        "",
        "6、你的权利",
        "你可以随时查看与修改名片资料、导出或清理本地数据、在应用内清除应用数据或卸载应用以移除本机存储内容；也可以退出登录停止云同步，并在你的 WebDAV/服务器侧删除相应文件。如需删除已上传的云端数据，可通过软件内反馈渠道联系我们。",
        "",
        "7、未成年人",
        "本软件不面向 14 周岁以下儿童单独提供服务。若你是未成年人，请在监护人陪同下阅读本协议并使用本软件。",
        "",
        "8、协议更新",
        "我们可能随版本更新调整本协议内容。更新后继续使用视为接受变更。",
    )

    private fun privacyJa(appName: String) = listOf(
        "1. 収集する情報",
        "$appName はローカル機能が中心で、バックグラウンドで個人情報を収集・送信することはありません。ご自身が使った機能のために、本機または選択した同期方法で次のデータを扱うことがあります：\n• 再生・お気に入りのデータ、リストと並び順の設定、歌詞と音響効果の設定\n• 名刺の情報（カードの見た目、居住地、連絡先、ひとこと）\n• 交換記録（相手の名刺、交換日時。位置情報を許可した場合は交換した都市と座標）\n• アカウント情報（UID、ニックネーム、アイコン）と必要な通信セッション情報\n• タウンのデータ（憨幣の残高、スキン、ホームの転送ポイント、送金履歴）\n• レーダーのメッセージとホームのウィジェット配置",
        "",
        "2. アカウントとクラウド同期",
        "マオグアイクラブのアカウントでログインすると、上記のデータは開発者の自前サーバーへ送信され、複数端末での一致と機種変更時の復元に使われます。未ログインの場合は送信されません。クラウドのデータはアカウントごとに分離され、ご本人がログインした場合のみ読み取れます。アカウント画面からログアウトして同期を停止でき、クラウドデータの削除はお問い合わせください。通信は暗号化された接続で行われます。",
        "",
        "3. 権限について",
        "• 通知：配信リマインダーとバックグラウンド再生の操作\n• Bluetooth と付近のデバイス：「近づく」モードでの端末検出、名刺交換、レーダー。端末の検出と接続のあいだのみ使用し、継続的なスキャンや位置情報の収集は行いません\n• カメラ：ご自身で QR コードを読み取るときのみ使用\n• マイク：レーダーの音声メッセージを録音して送るときのみ使用\n• 位置情報（任意）：許可された場合のみ、交換した都市の推定に使用します。拒否した場合、交換記録には「不明な場所」と表示されます\n• ストレージ／メディア：ローカルの楽曲・素材の読み取り\n• オーバーレイ表示（任意）：他のアプリの上にフローティング歌詞を表示するときのみ使用\n• 生体認証（任意）：タウンでの送金前の本機確認のみに使用し、指紋や顔のデータは本機から出ません\n権限はいつでもシステム設定から取り消せます。",
        "",
        "4. データの保存と同期",
        "データは既定で本機に保存されます。ログイン、クラウド同期、WebDAV、LAN 同期を有効にした場合、設定と指示に従って該当するサーバー／端末とデータをやり取りします。第三者同期（WebDAV など）のアクセス制御・機密性・バックアップは、選択したサービスとネットワーク環境に依存します。",
        "",
        "5. 第三者サービスと通信",
        "配信リマインダー、歌詞とコメント、オンラインのリソース、同期機能を使うと、第三者サービス（bilibili、NetEase Cloud Music、ご自身で設定した WebDAV など）へのアクセスが必要になります。これらのプライバシーポリシーとデータの取り扱いは各サービスが定めます。当方は機能に必要な範囲のパラメータのみを送信します。",
        "",
        "6. あなたの権利",
        "名刺の情報はいつでも確認・修正でき、ローカルデータの書き出しや削除、アプリのデータ消去、アンインストールによって本機の保存内容を削除できます。ログアウトしてクラウド同期を停止し、WebDAV／サーバー側のファイルを削除することもできます。アップロード済みのクラウドデータの削除は、アプリ内のフィードバック窓口からご連絡ください。",
        "",
        "7. 未成年者",
        "本ソフトウェアは 14 歳未満の児童に単独で提供するものではありません。未成年の方は保護者とともに本ポリシーをお読みのうえご利用ください。",
        "",
        "8. 本ポリシーの変更",
        "バージョン更新に伴い本ポリシーを改定することがあります。改定後も使用を続けた場合、変更に同意したものとみなします。",
    )

    private fun privacyEn(appName: String) = listOf(
        "1. What we collect",
        "$appName is built around local features and does not collect or upload your personal data in the background. To run the features you choose, it may process the following on this device or through the sync method you pick:\n• Playback and favorites data, list and sort preferences, lyrics and audio effect settings\n• Card details (card style, city, contact info, personal note)\n• Exchange records (the other person's card, the time; the city and coordinates if you allowed location)\n• Account details (UID, nickname, avatar) and the session info needed for online features\n• Town data (coin balance, skins, home teleport points, transfer history)\n• Radar messages and home widget layout",
        "",
        "2. Accounts and cloud sync",
        "After you sign in with a MaoGuai Club account, the data above is uploaded to the developer's own server so it stays consistent across devices and survives a device change. Nothing is uploaded while you are signed out. Cloud data is isolated per account and readable only by you after signing in. You can sign out on the account page to stop syncing, or contact us to delete cloud data. Transfers use encrypted connections.",
        "",
        "3. Permissions",
        "• Notifications: live stream reminders and background playback controls\n• Bluetooth and nearby devices: find nearby devices in Near mode, exchange cards, Radar. Used only while discovering and connecting, never to scan continuously or collect location\n• Camera: only when you scan a QR code\n• Microphone: only while you hold to record a Radar voice message\n• Location (optional): only with your permission, to infer the city of an exchange. If declined, records show \"Unknown place\"\n• Storage/media: read local music and assets\n• Display over other apps (optional): only to show floating lyrics above other apps\n• Biometrics (optional): only for a local check before a Town transfer; fingerprint and face data never leave the device\nYou can revoke any permission in system settings at any time.",
        "",
        "4. Storage and sync",
        "Data is stored on this device by default. If you sign in, or enable cloud, WebDAV or LAN sync, the app exchanges data with the matching server or device as you configure and instruct. Access control, confidentiality and backups of third-party sync such as WebDAV depend on the service and network you choose.",
        "",
        "5. Third-party services",
        "Live reminders, lyrics and comments, online resources and sync need access to third-party services such as bilibili, NetEase Cloud Music or your own WebDAV server. Their privacy policies and data practices are set by those providers; we send only the parameters the feature requires.",
        "",
        "6. Your rights",
        "You can review and edit your card details at any time, export or clear local data, clear app data, or uninstall the app to remove what is stored on this device. You can also sign out to stop cloud sync and delete the files on your WebDAV server. To delete cloud data already uploaded, contact us through the in-app feedback channel.",
        "",
        "7. Minors",
        "The app is not offered to children under 14 on their own. If you are a minor, please read this policy together with a guardian before using the app.",
        "",
        "8. Changes to this policy",
        "We may revise this policy with app updates. Continued use after a revision means you accept the changes.",
    )

    private fun privacyHk(appName: String) = listOf(
        "1、我哋收集咩資料",
        "$appName 以本地功能為主，唔會喺後台主動收集同上傳你嘅個人資料。為實現你主動使用嘅功能，app 可能會喺本機或者透過你選擇嘅同步方式處理以下數據：\n• 播放同收藏數據、列表同排序偏好、歌詞同音效設定\n• 名片資料（卡面樣式、居住地、聯絡方式、個性留言）\n• 交換記錄（對方名片、交換時間；如果你授權定位，就包含交換城市同座標）\n• 帳號資料（UID、暱稱、頭像）同必要嘅網絡會話資料\n• 小鎮數據（憨幣餘額、皮膚、家園傳送點、轉賬記錄）\n• 雷達訊息同主頁小部件佈局",
        "",
        "2、帳號同雲同步",
        "登入毛怪俱樂部帳號之後，上面嘅數據會上傳去開發者自建伺服器，用嚟多裝置一致同換機恢復；未登入時唔會上傳。雲端數據按帳號隔離，只有你本人登入後先讀到。你可以喺帳號頁登出停止同步，或者聯絡我哋刪除雲端數據。數據傳輸使用加密連線。",
        "",
        "3、權限說明",
        "• 通知：用於直播提醒同後台播放控制\n• 藍牙同附近裝置：用「靠近」模式發現附近裝置、交換名片同雷達；藍牙只喺裝置發現同連接期間使用，唔會持續掃描或者收集位置資料\n• 相機：只喺你主動掃碼時啟用\n• 麥克風：只喺你按住錄音發送雷達語音訊息時啟用\n• 定位（可選）：只喺你允許之後用嚟推斷交換發生嘅城市；拒絕定位時交換記錄會顯示「未知地點」\n• 儲存／媒體存取：用嚟讀取本地音樂／素材\n• 懸浮窗（可選）：只用喺其他 app 上層顯示浮動歌詞\n• 生物識別（可選）：只用喺小鎮轉賬前嘅本機身份核對，指紋同人臉資料唔會離開本機\n你可以隨時喺系統設定撤回授權。",
        "",
        "4、數據儲存同同步",
        "數據預設存喺本機。如果你登入帳號、啟用雲同步、WebDAV 或者區域網同步，app 會按你嘅配置同指令同對應伺服器／裝置交換數據。第三方同步（例如 WebDAV）嘅存取控制、保密同備份取決於你選擇嘅服務同網絡環境。",
        "",
        "5、第三方服務同網絡請求",
        "當你使用直播提醒、歌詞同評論、線上資源或者同步功能，app 需要存取第三方服務（例如嗶哩嗶哩、網易雲音樂、你配置嘅 WebDAV 服務等）。呢啲服務嘅私隱政策同數據處理規則由佢哋自己決定，我哋只按功能需要傳送必要參數。",
        "",
        "6、你嘅權利",
        "你可以隨時查看同修改名片資料、導出或者清理本地數據、喺 app 內清除 app 數據或者卸載 app 嚟移除本機儲存內容；亦可以登出停止雲同步，並且喺你嘅 WebDAV／伺服器側刪除相應檔案。如需刪除已上傳嘅雲端數據，可以透過 app 內回饋渠道聯絡我哋。",
        "",
        "7、未成年人",
        "本軟件唔會單獨向 14 歲以下兒童提供服務。如果你係未成年人，請喺監護人陪同下閱讀本協議並使用本軟件。",
        "",
        "8、協議更新",
        "我哋可能會隨版本更新調整本協議內容。更新後繼續使用視為接受變更。",
    )
}
