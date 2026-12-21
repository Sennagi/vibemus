package com.sennagiapp.mgaide.data.sync

/**
 * 设备归属判据 —— 「**写只写自己，读要读所有**」（2026-12-06 用户规则）。
 *
 * 背景：WebDAV 是一台设备一个文件（`mgaide.sync_<uid>_<devtoken>.json`）。读侧会把
 * 目录里同账号的全部设备文件合并进本地事件表，于是合并之后事件表是**全设备并集**。
 * 如果上传时把整张表原样打包，本机文件里就会混进别人的历史 —— 一台新设备同步一次，
 * 云端就多一份几乎相同的整包，文件数与体积随设备数平方级膨胀，而数据没多一条。
 *
 * 所以上传侧必须只写本机采的那部分。判据只有一条：
 * - `deviceId` 为空 → **算本机**。老版本/老数据没带来源，而来源在导入时「只补空不覆盖」，
 *   只有本机采集才可能留下空来源，所以它一定产生在本机；把它排除掉会让老用户的历史
 *   从云端消失。
 * - `deviceId` 与本机一致 → 本机。
 * - 其余 → 他机，不写入本机文件（它自己那份文件里已经有了，读侧照样合并得到）。
 */
object DeviceOwnership {

    /** 该事件是否由 [localDeviceId] 这台设备采集（空来源按本机算）。 */
    fun isOwn(deviceId: String?, localDeviceId: String?): Boolean {
        val src = deviceId?.trim().orEmpty()
        if (src.isEmpty()) return true
        val local = localDeviceId?.trim().orEmpty()
        // 本机 id 拿不到时不能一律判「他机」，否则会把本机历史整批丢掉；
        // 这种情况下只能全放行（退化成旧行为），由日志告警。
        if (local.isEmpty()) return true
        return src.equals(local, ignoreCase = true)
    }

    /**
     * 按归属过滤，只留下本机采集的条目。
     *
     * 顺序保持原样（上传侧对顺序无要求，但保持不动能避免调用方误以为被重排）。
     */
    fun <T> ownOnly(items: List<T>, localDeviceId: String?, deviceIdOf: (T) -> String?): List<T> =
        items.filter { isOwn(deviceIdOf(it), localDeviceId) }
}
