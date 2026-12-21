package com.sennagiapp.mgaide.data.local

import com.google.gson.Gson
import com.google.gson.GsonBuilder

/**
 * 全项目共享的 [Gson] 单一出处。
 *
 * [Gson] 实例本身线程安全，且内部缓存反射 TypeAdapter；重复 `Gson()` 会丢弃缓存、
 * 增加反射开销与 GC 压力。全项目统一复用 [gson]（需要格式化输出时使用 [prettyGson]）。
 */
internal object AppJson {

    val gson: Gson = Gson()

    val prettyGson: Gson by lazy {
        GsonBuilder().setPrettyPrinting().create()
    }
}
