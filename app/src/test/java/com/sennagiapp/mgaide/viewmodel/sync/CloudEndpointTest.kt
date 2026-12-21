package com.sennagiapp.mgaide.viewmodel.sync

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 网盘 `ipcha.json` 控制服务端地址的解析逻辑（2026-12-07）。
 *
 * 这份配置是整个云同步链路的入口 —— 解析错了，用户所有设备就一起连不上服务端，
 * 而且**只能靠发版救**。所以边界值必须死在测试里：
 * 占位地址、裸 key、端口缺失、写成完整 URL、内容为空。
 */
class CloudEndpointTest {

    @After
    fun tearDown() {
        // resolvedBase 是进程内单例状态，测试之间不能相互污染
        CloudEndpoint.resetForTest()
    }

    // ── 真实文件格式 ─────────────────────────────────────────────────

    /**
     * 线上那份文件的确切内容：`{ ip:"255.0.0.0:12445" }`，**键名没有引号**，不是合法 JSON。
     * 内容是占位地址，必须识别为「没有有效配置」并返回 null（从而回退到 BuildConfig）。
     */
    @Test
    fun `placeholder file with bare key is rejected`() {
        val raw = "{\r\n    ip:\"255.0.0.0:12445\"\r\n}"
        assertNull(CloudEndpoint.extractEndpointHost(raw))
    }

    /** 同格式但换成真地址：要能正确抠出 host:port。 */
    @Test
    fun `bare key with real address parses`() {
        val raw = "{\n    ip:\"1.2.3.4:3000\"\n}"
        assertEquals("1.2.3.4:3000", CloudEndpoint.extractEndpointHost(raw))
    }

    /** 标准 JSON 写法同样成立（用户以后用工具生成文件时可能是这种）。 */
    @Test
    fun `quoted key and value parse`() {
        val raw = """{ "ip": "203.0.113.9:8443" }"""
        assertEquals("203.0.113.9:8443", CloudEndpoint.extractEndpointHost(raw))
    }

    /** 域名也行 —— 换服务器时可能直接绑个域名而不是裸 IP。 */
    @Test
    fun `domain host parses`() {
        val raw = """{ ip:"api.mgaide.cn:3000" }"""
        assertEquals("api.mgaide.cn:3000", CloudEndpoint.extractEndpointHost(raw))
    }

    /** 值里带引号包裹的完整 URL：去掉 scheme 与尾斜杠后照样能用。 */
    @Test
    fun `full url value is normalized`() {
        val raw = """{ ip:"http://1.2.3.4:3000/" }"""
        assertEquals("1.2.3.4:3000", CloudEndpoint.extractEndpointHost(raw))
    }

    // ── 异常输入 ────────────────────────────────────────────────────

    @Test
    fun `blank and null input yield null`() {
        assertNull(CloudEndpoint.extractEndpointHost(null))
        assertNull(CloudEndpoint.extractEndpointHost(""))
        assertNull(CloudEndpoint.extractEndpointHost("   \n\t "))
    }

    /** 没有 ip 字段（比如以后配置文件改成别的 key）→ 宁可回退，也不要瞎猜。 */
    @Test
    fun `missing ip key yields null`() {
        assertNull(CloudEndpoint.extractEndpointHost("""{ host: "1.2.3.4:3000" }"""))
    }

    /** 只有 IP 没有端口：拼不出可用 URL，返回 null。 */
    @Test
    fun `port is mandatory`() {
        assertNull(CloudEndpoint.extractEndpointHost("""{ ip:"1.2.3.4" }"""))
        assertNull(CloudEndpoint.normalizeHost("1.2.3.4"))
    }

    @Test
    fun `port out of range is rejected`() {
        assertNull(CloudEndpoint.normalizeHost("1.2.3.4:0"))
        assertNull(CloudEndpoint.normalizeHost("1.2.3.4:65536"))
        assertNull(CloudEndpoint.normalizeHost("1.2.3.4:abc"))
    }

    /** host 里混进路径说明配置写坏了，不能拼出 `http://1.2.3.4/x:3000` 这种地址。 */
    @Test
    fun `host with path is rejected`() {
        assertNull(CloudEndpoint.normalizeHost("1.2.3.4/x:3000"))
    }

    // ── 占位地址 ────────────────────────────────────────────────────

    @Test
    fun `broadcast and unspecified addresses are placeholders`() {
        assertTrue(CloudEndpoint.isPlaceholderHost("255.0.0.0"))
        assertTrue(CloudEndpoint.isPlaceholderHost("255.255.255.255"))
        assertTrue(CloudEndpoint.isPlaceholderHost("0.0.0.0"))
        assertTrue(CloudEndpoint.isPlaceholderHost("localhost"))
        assertTrue(CloudEndpoint.isPlaceholderHost("127.0.0.1"))
        assertTrue(CloudEndpoint.isPlaceholderHost(null))
        assertTrue(CloudEndpoint.isPlaceholderHost("  "))
    }

    @Test
    fun `real addresses are not placeholders`() {
        assertFalse(CloudEndpoint.isPlaceholderHost("1.2.3.4"))
        assertFalse(CloudEndpoint.isPlaceholderHost("api.mgaide.cn"))
        assertFalse(CloudEndpoint.isPlaceholderHost("203.0.113.9"))
    }

    // ── 三级优先级 ──────────────────────────────────────────────────

    /**
     * 三级优先级的落地就在这几个函数里：远端（applyRemoteHost）> 缓存（seedFromCache）
     * > BuildConfig（currentBaseUrl 最后的兜底）。
     *
     * 2026-12-08 起服务端上了 TLS，非本机地址一律 https（自签 + 公钥指纹固定）。
     */
    @Test
    fun `remote wins over cache and fallback`() {
        CloudEndpoint.resetForTest()
        CloudEndpoint.seedFromCache("2.2.2.2:3000")
        CloudEndpoint.applyRemoteHost("1.1.1.1:3000")
        assertEquals("https://1.1.1.1:3000", CloudEndpoint.currentBaseUrl())
    }

    /** 远端没有时用缓存（上次拉到的），缓存还是比 APK 里编的旧值可信。 */
    @Test
    fun `cache used when remote absent`() {
        CloudEndpoint.resetForTest()
        CloudEndpoint.seedFromCache("2.2.2.2:3000")
        assertEquals("https://2.2.2.2:3000", CloudEndpoint.currentBaseUrl())
    }

    /** 缓存是占位地址时必须忽略，落到 BuildConfig 兜底 —— 否则首次启动就连不上。 */
    @Test
    fun `placeholder cache is ignored and falls back`() {
        CloudEndpoint.resetForTest()
        CloudEndpoint.seedFromCache("255.0.0.0:12445")
        val base = CloudEndpoint.currentBaseUrl()
        assertFalse(base.contains("255.0.0.0"))
        // 落到 BuildConfig，且已升成 https（见 ensureTlsScheme 的说明）
        assertEquals(
            CloudEndpoint.ensureTlsScheme(com.sennagiapp.mgaide.BuildConfig.CLOUD_SYNC_BASE_URL),
            base
        )
    }

    // ── 进程内状态 ──────────────────────────────────────────────────

    /** 远端地址一落地就立即生效，不需要重启（换 IP 后下次同步就走新地址）。 */
    @Test
    fun `applyRemoteHost takes effect immediately`() {
        CloudEndpoint.resetForTest()
        CloudEndpoint.applyRemoteHost("9.9.9.9:3000")
        assertEquals("https://9.9.9.9:3000", CloudEndpoint.currentBaseUrl())
    }

    /** 远端给的是占位地址时不能污染进程内状态。 */
    @Test
    fun `applyRemoteHost ignores placeholder`() {
        CloudEndpoint.resetForTest()
        CloudEndpoint.applyRemoteHost("255.0.0.0:12445")
        assertFalse(CloudEndpoint.currentBaseUrl().contains("255.0.0.0"))
    }

    /** 缓存先灌一次，后续重复灌不能覆盖已经生效的远端值。 */
    @Test
    fun `seedFromCache does not override resolved value`() {
        CloudEndpoint.resetForTest()
        CloudEndpoint.applyRemoteHost("9.9.9.9:3000")
        CloudEndpoint.seedFromCache("2.2.2.2:3000")
        assertEquals("https://9.9.9.9:3000", CloudEndpoint.currentBaseUrl())
    }

    // ── scheme 选择（2026-12-08 TLS） ────────────────────────────────

    /**
     * 服务端上了自签 TLS 后，所有**被接受**的地址一律 https ——
     * 明文 HTTP 会让同步载荷（收藏、完整听歌历史、雷达私聊）在链路上裸奔。
     */
    @Test
    fun `remote hosts are forced to https`() {
        assertEquals("https://8.138.166.90:3000", CloudEndpoint.toBaseUrl("8.138.166.90:3000"))
        assertEquals("https://203.0.113.9:8443", CloudEndpoint.toBaseUrl("203.0.113.9:8443"))
        assertEquals("https://api.mgaide.cn:3000", CloudEndpoint.toBaseUrl("api.mgaide.cn:3000"))
    }

    /**
     * loopback 地址在 `toBaseUrl` 这一层就被当占位地址拒掉，
     * 根本走不到 scheme 分支 —— 配置里写 127.0.0.1 / localhost 不可能命中 http。
     *
     * 唯一的例外是 `10.0.2.2`（Android 模拟器访问宿主机的固定地址）：
     * 它不在占位列表里，且 [CloudEndpoint.schemeFor] 明确给它 http ——
     * 那条路径是给本机起后端调试用的，模拟器不会出现在用户手上。
     */
    @Test
    fun `loopback is rejected before reaching scheme`() {
        assertNull(CloudEndpoint.toBaseUrl("127.0.0.1:3000"))
        assertNull(CloudEndpoint.toBaseUrl("localhost:3000"))
        // 模拟器专用地址：允许，且必须是 http（本机后端没有证书）
        assertEquals("http://10.0.2.2:3000", CloudEndpoint.toBaseUrl("10.0.2.2:3000"))
    }

    // ── BuildConfig 兜底的 scheme 升级（2026-12-08 新登录拉不到数据的根因） ──

    /**
     * `local.properties` 里写的是 `http://8.138.166.90`（无端口）——
     * 这是服务端上 TLS 之前的历史值。直接拿去拼 URL 会打到 80 端口，
     * 而 80 现在整站 301 到 https，**POST 被 301 会降级成 GET 并丢掉 body**，
     * `auth/token` 因此永远换不到 token。
     *
     * 新装机没有 endpoint_host 缓存，必然走这条兜底 → 这是「全新登录拉不到数据」
     * 最直接的原因。这里必须断言它被升成 https。
     */
    @Test
    fun `buildconfig http address is upgraded to https`() {
        assertEquals("https://8.138.166.90", CloudEndpoint.ensureTlsScheme("http://8.138.166.90"))
        assertEquals("https://8.138.166.90", CloudEndpoint.ensureTlsScheme("http://8.138.166.90/"))
    }

    /** 显式写了 80 端口：去掉端口（https 默认 443 就是目标）。 */
    @Test
    fun `explicit port 80 is dropped when upgrading`() {
        assertEquals("https://8.138.166.90", CloudEndpoint.ensureTlsScheme("http://8.138.166.90:80"))
    }

    /** 显式写了 443：同样不必写出来。 */
    @Test
    fun `explicit port 443 is dropped`() {
        assertEquals("https://8.138.166.90", CloudEndpoint.ensureTlsScheme("http://8.138.166.90:443"))
        assertEquals("https://8.138.166.90", CloudEndpoint.ensureTlsScheme("https://8.138.166.90:443"))
    }

    /** 非默认端口必须保留 —— 那是服务端真实监听的端口，丢了就连不上。 */
    @Test
    fun `non-default port is preserved`() {
        assertEquals("https://8.138.166.90:8443", CloudEndpoint.ensureTlsScheme("http://8.138.166.90:8443"))
        assertEquals("https://8.138.166.90:3000", CloudEndpoint.ensureTlsScheme("https://8.138.166.90:3000"))
    }

    /** 已经是对的地址不能被动来动去（幂等）。 */
    @Test
    fun `already https is left unchanged`() {
        val url = "https://8.138.166.90"
        assertEquals(url, CloudEndpoint.ensureTlsScheme(url))
        assertEquals(url, CloudEndpoint.ensureTlsScheme(CloudEndpoint.ensureTlsScheme(url)))
    }

    /** 没有 scheme 的裸地址：补 https（不能猜成 http）。 */
    @Test
    fun `scheme-less address gets https`() {
        assertEquals("https://8.138.166.90", CloudEndpoint.ensureTlsScheme("8.138.166.90"))
        assertEquals("https://8.138.166.90:8443", CloudEndpoint.ensureTlsScheme("8.138.166.90:8443"))
    }

    /** 本机调试地址必须保持 http —— 那边没有证书，强制 https 只会连不上。 */
    @Test
    fun `loopback keeps http in buildconfig fallback`() {
        assertEquals("http://127.0.0.1:3000", CloudEndpoint.ensureTlsScheme("http://127.0.0.1:3000"))
        assertEquals("http://localhost:8080", CloudEndpoint.ensureTlsScheme("localhost:8080"))
        assertEquals("http://10.0.2.2:3000", CloudEndpoint.ensureTlsScheme("http://10.0.2.2:3000"))
    }

    /** 路径要原样保留（以后可能加反向代理前缀）。 */
    @Test
    fun `path is preserved when upgrading scheme`() {
        assertEquals("https://8.138.166.90/mgaide-api", CloudEndpoint.ensureTlsScheme("http://8.138.166.90/mgaide-api"))
    }

    /** 空值与空白：返回空串，让调用方走「地址为空」分支，别拼出 `https://` 这种非法 URL。 */
    @Test
    fun `blank buildconfig yields empty`() {
        assertEquals("", CloudEndpoint.ensureTlsScheme(null))
        assertEquals("", CloudEndpoint.ensureTlsScheme(""))
        assertEquals("", CloudEndpoint.ensureTlsScheme("   "))
        assertEquals("", CloudEndpoint.ensureTlsScheme("http://"))
    }

    /**
     * 兜底路径与三级优先级一致：没有远端、没有缓存时，
     * `currentBaseUrl()` 必须给出 https 地址而不是 BuildConfig 原值。
     */
    @Test
    fun `currentBaseUrl upgrades buildconfig fallback`() {
        CloudEndpoint.resetForTest()
        val base = CloudEndpoint.currentBaseUrl()
        if (base.isNotBlank()) {
            assertTrue("兜底地址必须走 https: $base", base.startsWith("https://"))
        }
    }

    // ── 停机维护 / 强制升级策略（2026-12-16） ───────────────────────────

    /** 线上 ipcha.json 的实际写法：带尾逗号，键值都是中文。 */
    @Test
    fun `real policy file parses`() {
        val raw = """{
            "停机维护": "2026.12.16.9:30",
            "强制升级": "8.6.000",
        }"""
        val policy = CloudEndpoint.extractPolicy(raw)
        assertEquals("8.6.000", policy.minVersion)
        val until = policy.maintenanceUntilMs
        assertTrue(until != null && until > 0L)
        assertEquals("2026年12月16日 09:30", CloudEndpoint.formatMaintenanceTime(until!!))
    }

    @Test
    fun `missing policy keys yield empty policy`() {
        val policy = CloudEndpoint.extractPolicy("""{ ip: "1.2.3.4:3000" }""")
        assertNull(policy.maintenanceUntilMs)
        assertNull(policy.minVersion)
        assertFalse(CloudEndpoint.isMaintenanceActive(0L))
    }

    @Test
    fun `invalid maintenance time is ignored`() {
        assertNull(CloudEndpoint.parseMaintenanceTime("2026.12.16 9:30"))
        assertNull(CloudEndpoint.parseMaintenanceTime("2026-12-16-9:30"))
        assertNull(CloudEndpoint.parseMaintenanceTime("2026.13.16.9:30"))
        assertNull(CloudEndpoint.parseMaintenanceTime("2026.02.30.9:30"))
        assertNull(CloudEndpoint.parseMaintenanceTime("2026.12.16.24:00"))
        assertNull(CloudEndpoint.parseMaintenanceTime("bad"))
        assertNull(CloudEndpoint.parseMaintenanceTime(null))
        assertTrue(CloudEndpoint.parseMaintenanceTime("2026.01.02.3:04")!! > 0L)
    }

    @Test
    fun `version comparison handles segments`() {
        assertEquals(listOf(8, 6, 0), CloudEndpoint.parseVersionSegments("v8.6.000"))
        assertNull(CloudEndpoint.parseVersionSegments("8.6.x"))
        assertNull(CloudEndpoint.parseVersionSegments(""))
        assertTrue(CloudEndpoint.isVersionLower("8.5.999", "8.6.000"))
        assertTrue(CloudEndpoint.isVersionLower("8.6", "8.6.1"))
        assertTrue(CloudEndpoint.isVersionLower("7.9.9", "8.6.000"))
        assertFalse(CloudEndpoint.isVersionLower("8.6.764", "8.6.000"))
        assertFalse(CloudEndpoint.isVersionLower("8.6.000", "8.6.000"))
        assertFalse(CloudEndpoint.isVersionLower("9.0.0", "8.6.000"))
        // 最低版本未配置 / 写坏：不拦
        assertFalse(CloudEndpoint.isVersionLower("1.0.0", null))
        assertFalse(CloudEndpoint.isVersionLower("1.0.0", "abc"))
        assertTrue(CloudEndpoint.requiresForceUpdate("8.5.999", CloudPolicy(minVersion = "8.6.000")))
        assertFalse(CloudEndpoint.requiresForceUpdate("8.6.764", CloudPolicy(minVersion = "8.6.000")))
    }
}
