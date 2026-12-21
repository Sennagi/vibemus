package com.sennagiapp.mgaide.mcp

import android.content.Context
import android.net.wifi.WifiManager
import java.net.Inet4Address
import java.net.NetworkInterface

object McpUtils {

    fun getLocalIpAddress(context: Context): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val ni = interfaces.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                val addresses = ni.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress
                    }
                }
            }
        } catch (_: Exception) { }

        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val wifiInfo = wifiManager?.connectionInfo
            val ipInt = wifiInfo?.ipAddress ?: 0
            if (ipInt != 0) {
                return String.format(
                    "%d.%d.%d.%d",
                    ipInt and 0xFF,
                    ipInt shr 8 and 0xFF,
                    ipInt shr 16 and 0xFF,
                    ipInt shr 24 and 0xFF
                )
            }
        } catch (_: Exception) { }

        return null
    }

    fun generateMcpConfigJson(port: Int, localIp: String?): String {
        return """
        {
          "mcpServers": {
            "MGAide": {
              "type": "streamablehttp",
              "url": "http://localhost:$port/mcp"
            }
          }
        }
        """.trimIndent()
    }

    fun generateMcpConfigJsonLan(port: Int, lanIp: String): String {
        return """
        {
          "mcpServers": {
            "MGAide": {
              "type": "streamablehttp",
              "url": "http://$lanIp:$port/mcp"
            }
          }
        }
        """.trimIndent()
    }

    fun generateXiaomiMiclawConfig(port: Int, localIp: String?): String {
        val host = localIp ?: "localhost"
        return """
        {
          "mcpServers": {
            "MGAide": {
              "type": "streamablehttp",
              "url": "http://$host:$port/mcp"
            }
          }
        }
        """.trimIndent()
    }
}
