# MGAide 雷达 BLE 通信协议

本文描述 MGAide 雷达在蓝牙上的通信方式，面向需要用 ESP32、nRF、树莓派等设备接入或模拟雷达节点的开发者。

## 1. 总览

BLE 在雷达里只承担两件事：

1. **广播发现**：每个节点持续发送 BLE 广播，广播里携带 `uid / 昵称 / 管理员标记`；同时扫描其它节点的同类广播。
2. **定向短留言**：没有局域网地址时，发送方通过 GATT 连接对端，把一行文本写进去，然后立即断开。

没有 BLE 长连接聊天，也没有 notify / CCCD / 配对流程。文字、图片、语音、文件等完整私聊走局域网 TCP，BLE 只负责“发现”和“近场送一条短消息”。

```
                    BLE 广播（不连接）
        ┌──────────────────────────────────┐
        │  uid | 昵称 | 0 | admin           │
        │  Service UUID: 0xA000             │
        └──────────────────────────────────┘
                    ↓ 发现彼此
        ┌──────────────────────────────────┐
        │  GATT 单次连接（可选，发留言时）    │
        │  Service: a011                    │
        │  Characteristic: a012 (Write)     │
        │  写入一行，以 \n 结尾，然后断开     │
        └──────────────────────────────────┘
```

## 2. 广播格式

### 2.1 服务与载荷

| 项目 | 值 |
|---|---|
| 发现服务 UUID | `0000a000-0000-1000-8000-00805f9b34fb`（16-bit 别名 `0xA000`） |
| 载荷编码 | UTF-8 |
| 载荷格式 | `<uid>\|<昵称>\|0\|<admin>` |
| 广播方式 | Legacy Advertising，主广播 + 可选扫描响应 |
| 连接属性 | 可连接（Connectable） |

字段说明：

| 字段 | 规则 |
|---|---|
| `uid` | 4~24 位字母或数字，不能含 `\|`；例如 `ESP32A1` |
| `昵称` | UTF-8，不能含控制字符；建议 ASCII，且不超过 13 字节 |
| 第三段 | 固定为 `0` |
| `admin` | `0` 或 `1`，表示是否管理员 |

示例载荷：

```
ESP32A1|ESP32|0|0
```

长度 17 字节。

### 2.2 广播字节结构

以 `ESP32A1|ESP32|0|0` 为例：

```
02 01 06                              Flags
03 03 00 A0                           Complete List of 16-bit Service UUIDs: 0xA000
14 16 00 A0 45 53 50 33 32 41 31 7C
            45 53 50 33 32 7C 30 7C 30
                                      Service Data - 16-bit UUID
                                      长度 0x14 = 20（类型 1 + UUID 2 + 载荷 17）
                                      类型 0x16
                                      UUID 0xA000（小端：00 A0）
                                      载荷 "ESP32A1|ESP32|0|0"
```

总长 28 字节，在 31 字节的 Legacy Advertising 上限内。

注意：

- **必须使用 16-bit 短 UUID `0xA000`**。广播完整的 128 位 UUID `0000a000-0000-1000-8000-00805f9b34fb` 会直接超过 31 字节。
- 载荷建议不超过 18 字节。理论上最多可到 20 字节左右，但不要把余量用满。
- 昵称按 UTF-8 字节数截断，不要按字符数计算；中文昵称很容易撑爆广播包。
- 没有昵称时也不能省略前两个 `|`，否则字段数不合法。

### 2.3 扫描响应：屏蔽指纹（可选）

节点可以在扫描响应里再发一个 `a010` 的 Service Data：

| 项目 | 值 |
|---|---|
| 屏蔽指纹 UUID | `0000a010-0000-1000-8000-00805f9b34fb`（16-bit 别名 `0xA010`） |
| 空名单 | `-` |
| 非空名单 | 逗号分隔的 4 字符指纹，最多 5 条 |

示例（空名单）：

```
04 16 10 A0 2D
```

其中 `0x10 0xA0` 是 `0xA010` 的小端表示，`0x2D` 是字符 `-`。

这套指纹用于“对方是否屏蔽了我”，不是通信必需项。节点不实现 `a010` 时，手机端会当作“旧版本或没广播该字段”，不会误判为解除屏蔽。

### 2.4 手机端的识别规则

手机端扫描到广播后，按以下规则判断是否是雷达节点：

1. 优先读取 `0xA000` 的 Service Data，按 `<uid>|<昵称>|0|<admin>` 严格解析。
2. 没有 Service Data 时，退而读取 Local Name，并按同样的格式解析；这条路径主要兼容 iOS（iOS 广播里通常读不到 128 位 Service UUID）。
3. `uid` 必须匹配 `[A-Za-z0-9]{4,24}`。
4. 昵称不能包含 ASCII 控制字符。
5. uid 与手机自身相同时忽略。
6. 广播停止 **15 秒**后，该节点从附近列表移除；手机大约每 3 秒完成一轮聚合，所以节点应持续广播，间隔 100~500ms 即可。
7. 手机自身广播时通常不包含 Local Name，因此 ESP32 扫描手机时应解析 `0xA000` 的 Service Data，而不是等设备名。

## 3. ESP32 广播示例（Arduino + NimBLE）

以下代码只负责被发现，不接收留言：

```cpp
#include <NimBLEDevice.h>

static const char* UID  = "ESP32A1";
static const char* NAME = "ESP32";

void setup() {
  Serial.begin(115200);
  NimBLEDevice::init("ESP32-Radar");

  char payload[32];
  snprintf(payload, sizeof(payload), "%s|%s|0|0", UID, NAME);
  Serial.printf("payload = %s (%u bytes)\n", payload, (unsigned)strlen(payload));

  auto* adv = NimBLEDevice::getAdvertising();
  adv->setConnectableMode(BLE_GAP_CONN_MODE_UND);
  adv->enableScanResponse(true);

  // 主广播包：a000 + 身份
  NimBLEAdvertisementData data;
  data.setCompleteServices(NimBLEUUID((uint16_t)0xA000));
  data.setServiceData(NimBLEUUID((uint16_t)0xA000), std::string(payload));
  adv->setAdvertisementData(data);

  // 扫描响应：a010 屏蔽指纹，空名单发 "-"
  NimBLEAdvertisementData scanRsp;
  scanRsp.setServiceData(NimBLEUUID((uint16_t)0xA010), std::string("-"));
  adv->setScanResponseData(scanRsp);

  adv->start();
}

void loop() {
  delay(1000);
}
```

烧录后打开 MGAide 雷达页，蓝牙列表应在数秒内出现一个名为 `ESP32` 的节点。

不同 NimBLE-Arduino 版本的 API 名称可能略有差异；如果编译报错，优先核对 `setCompleteServices`、`setServiceData`、`enableScanResponse` 在当前版本中的签名。

## 4. GATT 定向留言

### 4.1 服务定义

| 项目 | 值 |
|---|---|
| 服务 UUID | `0000a011-0000-1000-8000-00805f9b34fb` |
| 特征 UUID | `0000a012-0000-1000-8000-00805f9b34fb` |
| 特征属性 | `WRITE`（带响应） |
| 权限 | `WRITE` |
| 通知 / 指示 | 无 |
| CCCD | 无 |

每个节点在雷达运行期间都同时扮演两个角色：

- **GATT 服务端**：等待别人连上来写留言；
- **GATT 客户端**：主动连到对端写留言。

### 4.2 发送方流程

1. 从 BLE 扫描缓存中取得对端的 `BluetoothDevice`。
2. 发起 GATT 连接。
3. 请求 MTU，目标 517。
4. 发现服务，找到 `a011` / `a012`。
5. 把一行文本按 `MTU - 3` 分块。
6. 每块使用 **Write Request（带响应）** 写入，收到写完成回调后再发下一块。
7. 行尾必须带 `\n`。
8. 全部写完后主动断开。

整个事务的超时时间为 15 秒。文本和表情足够；大语音、大文件不适合走 BLE。

### 4.3 接收方流程

接收方按设备地址维护一个字节缓冲：

1. 每次收到写入，把数据追加到缓冲。
2. 如果本次写入的最后一个字节是 `\n`，就认为一行收全。
3. 取整段缓冲、去掉结尾换行，交给行协议解析。
4. 清空缓冲，等待下一行。

注意：

- 一行必须完整地以 `\n` 结尾，且换行只能出现在最后一块的末尾。
- 不要把多行拼进同一次写入。
- 连接中断时如果留下半行，下一条消息会被拼在残留数据后面，导致整行无法识别。发送端应保证每次连接只写完整行，接收端也应在断开时清空该设备的缓冲。

### 4.4 ESP32 GATT 服务端示例

```cpp
#include <NimBLEDevice.h>

static std::string rx;

class RxCallback : public NimBLECharacteristicCallbacks {
  // NimBLE-Arduino 1.x：
  //   void onWrite(NimBLECharacteristic* characteristic)
  // NimBLE-Arduino 2.x：
  //   void onWrite(NimBLECharacteristic* characteristic, NimBLEConnInfo& connInfo)
  void onWrite(NimBLECharacteristic* characteristic) override {
    rx += characteristic->getValue();          // 追加本次写入

    size_t pos;
    while ((pos = rx.find('\n')) != std::string::npos) {
      Serial.printf("LINE: %s\n", rx.substr(0, pos).c_str());
      rx.erase(0, pos + 1);
    }
  }
};

void setupGatt() {
  auto* server = NimBLEDevice::createServer();
  auto* service = server->createService(
      NimBLEUUID("0000a011-0000-1000-8000-00805f9b34fb"));

  auto* characteristic = service->createCharacteristic(
      NimBLEUUID("0000a012-0000-1000-8000-00805f9b34fb"),
      NIMBLE_PROPERTY::WRITE);

  characteristic->setCallbacks(new RxCallback());
  service->start();

  // MTU 越大，单块越大；不设置也能工作（默认 23，单块 20 字节）
  NimBLEDevice::setMTU(517);
}
```

## 5. 行协议

BLE 与局域网 TCP 共用同一种行格式：

```
MGAIDE_CHAT|<uid>|<昵称>|<正文>\n
```

示例：

```
MGAIDE_CHAT|ESP32A1|ESP32|[hello:你好]
```

`uid` 最长 80 个字符，昵称最长 48 个字符。昵称中的 `|`、`\r`、`\n` 会被发送方替换为空格。

正文支持以下形态：

| 正文 | 含义 | 备注 |
|---|---|---|
| `普通文字` | 普通消息 | 局域网私聊最多 200 字 |
| `[hello:内容]` | 定向留言 | 蓝牙页发送，内容最多 24 字 |
| `[emo:pid]` | 表情 | `pid` 为表情图库 ID，收发双方各自解析 URL |
| `[voice:base64:秒]` | 语音 | m4a 的 base64 与时长；BLE 通道不建议发送大语音 |
| `[autogreet:内容]` | 自动擦肩留言 | 旧版本 / 其它端使用，接收端仍可识别 |

`[hello:内容]` 是 BLE 定向留言的标准包装。接收后会进入蓝牙通道的会话记录，并触发与普通私聊相同的通知逻辑。

## 6. 反向：ESP32 给手机发留言

手机在雷达运行期间同样开放 `a011` / `a012` 服务端，因此 ESP32 可以主动写入：

1. 扫描广播，找到 Service Data 中包含 `0xA000` 的手机。
2. 从载荷中解析 `<uid>|<昵称>`。
3. 连接手机。
4. 请求 MTU（517）。
5. 发现服务，找到 `a011` / `a012`。
6. 按 `MTU - 3` 分块写入，最后一块以 `\n` 结尾：

```
MGAIDE_CHAT|ESP32A1|ESP32|[hello:来自ESP32]\n
```

7. 断开连接。

手机端会将其显示为一条蓝牙通道留言；如果应用在后台且通知已开启，还会弹出系统通知。

限制与注意事项：

- 手机的 GATT 服务只在雷达运行期间存在：雷达页打开，或开启了“持续雷达”。应用被彻底杀掉后服务消失。
- 手机端不要求发送方先被扫描到；只要 `uid` 不是自己、没被屏蔽，就会接收。因此这是近场通信玩具，不是安全通道。
- 手机端只接受带响应的 Write。ESP32 侧应使用 Write Request，并在每块完成后等待响应再继续。
- 接收端以 `\n` 作为唯一分帧依据；务必保证最后一块带换行。

## 7. 屏蔽指纹

屏蔽采用“本机名单 + 对端通知”的双向模型：

- 本机名单持久化在手机本地。
- 对端屏蔽状态是运行期状态，约 20 秒未续期即失效。
- BLE 广播使用 4 字符指纹而不是明文 uid：对 `uid` 做 FNV-1a 32 位哈希，再映射到 62 字符表。
- 扫描响应里的 `a010` 最多携带 5 条指纹，逗号分隔。

手机判断逻辑：

- 收到 `a010` 且内容为 `-`：对端名单为空，解除屏蔽。
- 收到 `a010` 且列表包含本机指纹：对端屏蔽了本机。
- 收到 `a010` 但列表不含本机指纹：对端仍在广播且没有屏蔽本机，解除屏蔽。
- 完全没收到 `a010`：无法判断，保持原状态。

节点不实现该字段不影响发现和留言，只会让“解除屏蔽”依赖超时。

## 8. 常见问题

| 现象 | 可能原因 |
|---|---|
| 手机扫不到 ESP32 | 用了 128 位 UUID 导致广播超长；载荷超过 18 字节；广播不可连接；广播已停止 |
| 手机能看到，但发留言失败 | ESP32 没有提供 `a011` / `a012`；特征不是 `WRITE`；广播不可连接 |
| ESP32 收到写入但解析不出行 | 最后一块没有 `\n`；把多行塞进一次写入；中途断开留下半行 |
| 手机收到 ESP32 的留言但显示为空 | 行格式不是 `MGAIDE_CHAT\|uid\|昵称\|正文`；`uid` 不满足 4~24 位字母数字 |
| 过一会儿节点消失 | 广播间隔过长或已停止；手机端 15 秒未再收到广播会移除 |
| 中文昵称发出去变短 | 昵称按 UTF-8 字节截断，中文一个字通常占 3 字节 |
| 写入很慢 | 未协商 MTU，单块只有 20 字节；或使用了 Write Without Response 导致重试 |

## 9. 快速验证

1. **只烧广播代码**：打开雷达页，蓝牙列表出现 `ESP32`，说明广播格式正确。
2. **增加 GATT 服务端**：从手机蓝牙会话发送一句 `hi`，ESP32 串口打印 `LINE: MGAIDE_CHAT|...`，说明手机 → ESP32 通路正常。
3. **ESP32 主动写入**：连接手机并向 `a012` 写入 `MGAIDE_CHAT|ESP32A1|ESP32|[hello:...]`，手机出现留言或通知，说明 ESP32 → 手机通路正常。

## 10. Android 端参考实现

| 文件 | 内容 |
|---|---|
| `app/src/main/java/com/sennagiapp/mgaide/data/radar/RadarScanner.kt` | BLE 广播、扫描、身份解析、RSSI、聚合 |
| `app/src/main/java/com/sennagiapp/mgaide/data/radar/RadarBlockStore.kt` | 屏蔽名单、BLE 指纹 |
| `app/src/main/java/com/sennagiapp/mgaide/data/radar/BleGreetingTransport.kt` | GATT 服务端、单次 GATT 写入 |
| `app/src/main/java/com/sennagiapp/mgaide/data/radar/RadarChat.kt` | 行协议、消息记录、通知、媒体落盘 |
| `app/src/main/java/com/sennagiapp/mgaide/data/radar/RadarUdpChannel.kt` | 局域网 UDP 发现（非 BLE） |
| `app/src/main/java/com/sennagiapp/mgaide/data/radar/RadarNsdChannel.kt` | 局域网 mDNS 发现（非 BLE） |

协议本身不依赖 Android 实现。只要广播字节和 GATT 行格式符合本文，任何 BLE 设备都可以作为雷达节点被发现，并与手机互发定向留言。
