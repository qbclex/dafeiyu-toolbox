package com.dafeiyu.toolsapp.feature.recommend.movie

import android.content.Context
import android.net.wifi.WifiManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL
import javax.xml.parsers.DocumentBuilderFactory

/** 局域网内支持 DLNA / AVTransport 的投屏接收端（电视、盒子、投影等）。 */
data class DlnaDevice(
    val name: String,
    val udn: String,
    val location: String,
    val controlUrl: String,
    val manufacturer: String = "",
)

/**
 * 轻量 DLNA 投屏（零第三方依赖）：
 * 1. SSDP M-SEARCH 组播发现 `MediaRenderer` 设备；
 * 2. 拉取设备描述 XML 拿到 AVTransport 的 controlURL；
 * 3. SOAP 调用 `SetAVTransportURI` + `Play` / `Pause` / `Stop` / `Seek`。
 * 只使用标准 UPnP 协议，不涉及任何破解或私有接口；设备与手机需在同一 Wi-Fi。
 */
object DlnaCast {
    private const val SSDP_ADDR = "239.255.255.250"
    private const val SSDP_PORT = 1900
    private const val SEARCH_TARGET = "urn:schemas-upnp-org:device:MediaRenderer:1"
    private const val AVT_SERVICE = "urn:schemas-upnp-org:service:AVTransport:1"

    /** 搜索局域网内可投屏设备。 */
    suspend fun discover(context: Context, timeoutMs: Long = 4_000L): List<DlnaDevice> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val wifi = appCtx.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val lock = runCatching {
            wifi?.createMulticastLock("dafeiyu_dlna")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }.getOrNull()
        try {
            val locations = LinkedHashSet<String>()
            val socket = runCatching { DatagramSocket().apply { soTimeout = 500 } }.getOrNull()
                ?: return@withContext emptyList()
            try {
                val group = InetAddress.getByName(SSDP_ADDR)
                val msg = buildString {
                    append("M-SEARCH * HTTP/1.1\r\n")
                    append("HOST: $SSDP_ADDR:$SSDP_PORT\r\n")
                    append("MAN: \"ssdp:discover\"\r\n")
                    append("MX: 2\r\n")
                    append("ST: $SEARCH_TARGET\r\n")
                    append("\r\n")
                }.toByteArray(Charsets.UTF_8)
                val deadline = System.currentTimeMillis() + timeoutMs
                var nextSend = 0L
                val buf = ByteArray(4096)
                while (System.currentTimeMillis() < deadline) {
                    val now = System.currentTimeMillis()
                    if (now >= nextSend) {
                        runCatching { socket.send(DatagramPacket(msg, msg.size, group, SSDP_PORT)) }
                        nextSend = now + 1_100
                    }
                    val packet = DatagramPacket(buf, buf.size)
                    try {
                        socket.receive(packet)
                        val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val loc = text.lineSequence()
                            .firstOrNull { it.startsWith("LOCATION:", ignoreCase = true) }
                            ?.substringAfter(':')?.trim().orEmpty()
                        if (loc.startsWith("http", ignoreCase = true)) locations.add(loc)
                    } catch (_: Exception) {
                        // 读超时：继续循环直到整体超时
                    }
                }
            } finally {
                runCatching { socket.close() }
            }
            val out = ArrayList<DlnaDevice>()
            for (loc in locations) {
                val d = runCatching { fetchDevice(loc) }.getOrNull() ?: continue
                if (out.none { it.controlUrl == d.controlUrl }) out.add(d)
            }
            out
        } finally {
            runCatching { lock?.release() }
        }
    }

    private fun fetchDevice(location: String): DlnaDevice? {
        val xml = httpGet(location) ?: return null
        val doc = runCatching {
            DocumentBuilderFactory.newInstance().apply { isNamespaceAware = false }
                .newDocumentBuilder()
                .parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        }.getOrNull() ?: return null
        val root = doc.documentElement ?: return null

        fun firstText(tag: String): String {
            val nodes = root.getElementsByTagName(tag)
            for (i in 0 until nodes.length) {
                val v = nodes.item(i)?.textContent?.trim().orEmpty()
                if (v.isNotEmpty()) return v
            }
            return ""
        }

        // 优先找 AVTransport 服务对应的 controlURL
        var controlUrl = ""
        val services = root.getElementsByTagName("service")
        for (i in 0 until services.length) {
            val svc = services.item(i) as? org.w3c.dom.Element ?: continue
            val type = svc.getElementsByTagName("serviceType").item(0)?.textContent?.trim().orEmpty()
            if (type.equals(AVT_SERVICE, ignoreCase = true) ||
                type.contains("AVTransport", ignoreCase = true)
            ) {
                controlUrl = svc.getElementsByTagName("controlURL").item(0)?.textContent?.trim().orEmpty()
                if (controlUrl.isNotEmpty()) break
            }
        }
        if (controlUrl.isEmpty()) {
            // 有些设备不暴露 serviceType，退而取第一个 controlURL
            controlUrl = firstText("controlURL")
        }
        if (controlUrl.isEmpty()) return null

        val udn = firstText("UDN").ifBlank { location }
        val name = firstText("friendlyName").ifBlank { firstText("modelName").ifBlank { "DLNA 设备" } }
        val manufacturer = firstText("manufacturer")
        val resolved = runCatching {
            if (controlUrl.startsWith("http", ignoreCase = true)) controlUrl
            else URI(location).resolve(controlUrl).toString()
        }.getOrDefault(controlUrl)

        return DlnaDevice(
            name = name,
            udn = udn,
            location = location,
            controlUrl = resolved,
            manufacturer = manufacturer,
        )
    }

    /** 投屏指定媒体地址并开始播放。 */
    suspend fun playUrl(device: DlnaDevice, url: String, title: String, mime: String = mimeOf(url)): Boolean {
        val meta = buildDidl(title, url, mime)
        val ok = soap(
            device, "SetAVTransportURI",
            "<InstanceID>0</InstanceID><CurrentURI>${escapeXml(url)}</CurrentURI>" +
                "<CurrentURIMetaData>${escapeXml(meta)}</CurrentURIMetaData>",
        )
        if (!ok) return false
        return soap(device, "Play", "<InstanceID>0</InstanceID><Speed>1</Speed>")
    }

    suspend fun pause(device: DlnaDevice): Boolean =
        soap(device, "Pause", "<InstanceID>0</InstanceID>")

    suspend fun resume(device: DlnaDevice): Boolean =
        soap(device, "Play", "<InstanceID>0</InstanceID><Speed>1</Speed>")

    suspend fun stop(device: DlnaDevice): Boolean =
        soap(device, "Stop", "<InstanceID>0</InstanceID>")

    suspend fun seek(device: DlnaDevice, positionMs: Long): Boolean {
        val totalSec = (positionMs.coerceAtLeast(0L) / 1000L)
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        val target = String.format(java.util.Locale.US, "%02d:%02d:%02d", h, m, s)
        return soap(
            device, "Seek",
            "<InstanceID>0</InstanceID><Unit>REL_TIME</Unit><Target>$target</Target>",
        )
    }

    fun mimeOf(url: String): String = when {
        url.contains(".m3u8", ignoreCase = true) -> "application/vnd.apple.mpegurl"
        url.contains(".mp4", ignoreCase = true) -> "video/mp4"
        url.contains(".flv", ignoreCase = true) -> "video/x-flv"
        else -> "video/mp4"
    }

    private suspend fun soap(device: DlnaDevice, action: String, body: String): Boolean =
        withContext(Dispatchers.IO) {
            val envelope = "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
                "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" " +
                "s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">" +
                "<s:Body><u:$action xmlns:u=\"$AVT_SERVICE\">$body</u:$action></s:Body></s:Envelope>"
            val conn = runCatching {
                (URL(device.controlUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 4_000
                    readTimeout = 5_000
                    doOutput = true
                    setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"")
                    setRequestProperty("SOAPACTION", "\"$AVT_SERVICE#$action\"")
                }
            }.getOrNull() ?: return@withContext false
            try {
                conn.outputStream.use { it.write(envelope.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                code in 200..299
            } catch (_: Exception) {
                false
            } finally {
                runCatching { conn.disconnect() }
            }
        }

    private fun httpGet(url: String): String? {
        val conn = runCatching {
            (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4_000
                readTimeout = 4_000
                instanceFollowRedirects = true
            }
        }.getOrNull() ?: return null
        return try {
            val code = conn.responseCode
            if (code !in 200..299) null
            else conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    private fun buildDidl(title: String, url: String, mime: String): String =
        "<DIDL-Lite xmlns=\"urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/\" " +
            "xmlns:dc=\"http://purl.org/dc/elements/1.1/\" " +
            "xmlns:upnp=\"urn:schemas-upnp-org:metadata-1-0/upnp/\">" +
            "<item id=\"1\" parentID=\"0\" restricted=\"1\">" +
            "<dc:title>${escapeXml(title.ifBlank { "投屏播放" })}</dc:title>" +
            "<upnp:class>object.item.videoItem</upnp:class>" +
            "<res protocolInfo=\"http-get:*:$mime:*\">${escapeXml(url)}</res>" +
            "</item></DIDL-Lite>"

    private fun escapeXml(s: String): String = buildString(s.length + 16) {
        for (c in s) {
            when (c) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(c)
            }
        }
    }
}
