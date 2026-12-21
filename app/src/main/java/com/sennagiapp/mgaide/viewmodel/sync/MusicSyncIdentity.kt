package com.sennagiapp.mgaide.viewmodel.sync

import android.content.Context
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.data.sync.DeviceDirectory
import com.sennagiapp.mgaide.data.sync.DeviceIdentity
import com.sennagiapp.mgaide.data.sync.NearbyCardTransport
import com.sennagiapp.mgaide.viewmodel.MvDeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 同步载荷里带的本机身份（云端同步与主页名片交换共用一份）。
 */
internal fun MusicSyncCoordinator.localDeviceInfo(): MvDeviceInfo {
    val snap = DeviceIdentity.snapshot(app)
    // 本机也进名册（改名后每次同步自动覆盖成新名字）
    DeviceDirectory.record(app, snap.id, snap.name, snap.kind)
    return MvDeviceInfo(id = snap.id, name = snap.name, kind = snap.kind)
}

/**
 * 在 syncScope 中执行主页 GATT 名片发送，避免 Composable 离开组合后协程被取消。
 * 适用于 iOS/安卓/手表等所有通过主页通道触发的自动交换。
 * 如果上一次发送仍在进行中则跳过，避免手表高频广播导致 GATT 连接反复中断。
 */
internal fun MusicSyncCoordinator.sendHomeCardViaGatt(
    context: Context,
    targetDevice: NearbyCardTransport.NearbyDevice,
    myCard: IdentityCard,
) {
    if (homeCardSendJob?.isActive == true) {
        android.util.Log.d("NearbyCard", "[VM] sendHomeCardViaGatt 跳过：上一次发送仍在进行中")
        return
    }
    homeCardSendJob = syncScope.launch(Dispatchers.IO) {
        NearbyCardTransport.sendHomeCardViaGatt(context.applicationContext, targetDevice, myCard)
    }
}
