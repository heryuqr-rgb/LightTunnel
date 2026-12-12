package com.lighttunnel.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * Turns a share link (vless://, trojan://, vmess://) into an Xray config
 * with a local SOCKS inbound that the VPN service sends traffic to.
 */
object XrayConfig {

    fun build(profile: Profile, socksPort: Int): String {
        val root = JSONObject()
        root.put("log", JSONObject().put("loglevel", "warning"))

        val inbound = JSONObject()
            .put("listen", "127.0.0.1")
            .put("port", socksPort)
            .put("protocol", "socks")
            .put("settings", JSONObject().put("udp", true).put("auth", "noauth"))
        root.put("inbounds", JSONArray().put(inbound))

        val outbound = when {
            profile.xrayLink.startsWith("vless://") -> vless(profile.xrayLink)
            profile.xrayLink.startsWith("trojan://") -> trojan(profile.xrayLink)
            profile.xrayLink.startsWith("vmess://") -> vmess(profile.xrayLink)
            else -> throw IllegalArgumentException(
                "Link tidak dikenal. Pakai vless://, trojan:// atau vmess://"
            )
        }

        val direct = JSONObject().put("protocol", "freedom").put("tag", "direct")
        root.put("outbounds", JSONArray().put(outbound).put(direct))
        return root.toString(2)
    }

    private fun vless(link: String): JSONObject {
        val url = java.net.URI(link)
        val id = url.userInfo ?: error("UUID tidak ada di link")
        val query = query(url.rawQuery)
        val network = query["type"] ?: "tcp"
        val security = query["security"] ?: "none"

        val user = JSONObject().put("id", id).put("encryption", "none")
        if (security == "reality") user.put("flow", query["flow"] ?: "xtls-rprx-vision")

        val vnext = JSONObject()
            .put("address", url.host ?: error("Host tidak ada di link"))
            .put("port", url.port.takeIf { it > 0 } ?: 443)
            .put("users", JSONArray().put(user))

        return JSONObject()
            .put("protocol", "vless")
            .put("settings", JSONObject().put("vnext", JSONArray().put(vnext)))
            .put(
                "streamSettings",
                stream(query, security, network, url.host ?: "")
            )
    }

    private fun trojan(link: String): JSONObject {
        val url = java.net.URI(link)
        val password = url.userInfo ?: error("Password tidak ada di link")
        val query = query(url.rawQuery)
        val network = query["type"] ?: "tcp"
        val security = query["security"] ?: "tls"

        val server = JSONObject()
            .put("address", url.host ?: error("Host tidak ada di link"))
            .put("port", url.port.takeIf { it > 0 } ?: 443)
            .put("password", password)

        return JSONObject()
            .put("protocol", "trojan")
            .put("settings", JSONObject().put("servers", JSONArray().put(server)))
            .put(
                "streamSettings",
                stream(query, security, network, url.host ?: "")
            )
    }

    private fun vmess(link: String): JSONObject {
        val raw = link.removePrefix("vmess://").trim()
        val json = String(
            android.util.Base64.decode(raw, android.util.Base64.DEFAULT),
            Charsets.UTF_8
        )
        val data = JSONObject(json)
        val host = data.optString("add")
        if (host.isBlank()) error("Host vmess tidak ada")

        val user = JSONObject()
            .put("id", data.optString("id"))
            .put("alterId", data.optInt("aid", 0))
            .put("security", data.optString("scy", "auto"))

        val vnext = JSONObject()
            .put("address", host)
            .put("port", data.optInt("port", 443))
            .put("users", JSONArray().put(user))

        val query = mutableMapOf<String, String>()
        data.optString("net").takeIf { it.isNotBlank() }?.let { query["type"] = it }
        data.optString("path").takeIf { it.isNotBlank() }?.let { query["path"] = it }
        data.optString("host").takeIf { it.isNotBlank() }?.let { query["host"] = it }
        data.optString("sni").takeIf { it.isNotBlank() }?.let { query["sni"] = it }
        query["security"] = if (data.optBoolean("tls")) "tls" else "none"

        return JSONObject()
            .put("protocol", "vmess")
            .put("settings", JSONObject().put("vnext", JSONArray().put(vnext)))
            .put("streamSettings", stream(query, query["security"]!!, query["type"] ?: "tcp", host))
    }

    private fun stream(
        query: Map<String, String>,
        security: String,
        network: String,
        fallbackHost: String
    ): JSONObject {
        val stream = JSONObject().put("network", network).put("security", security)
        val sni = query["sni"] ?: query["host"] ?: fallbackHost

        if (security == "tls") {
            stream.put(
                "tlsSettings",
                JSONObject()
                    .put("serverName", sni)
                    .put("allowInsecure", query["allowInsecure"] == "1")
            )
        }
        if (security == "reality") {
            val reality = JSONObject().put("serverName", sni)
            query["pbk"]?.let { reality.put("publicKey", it) }
            query["sid"]?.let { reality.put("shortId", it) }
            query["fp"]?.let { reality.put("fingerprint", it) }
            stream.put("realitySettings", reality)
        }
        if (network == "ws") {
            val ws = JSONObject()
            query["path"]?.let { ws.put("path", it) }
            val headerHost = query["host"]
            if (!headerHost.isNullOrBlank()) {
                ws.put("headers", JSONObject().put("Host", headerHost))
            }
            stream.put("wsSettings", ws)
        }
        if (network == "grpc") {
            stream.put("grpcSettings", JSONObject().put("serviceName", query["serviceName"] ?: ""))
        }
        return stream
    }

    private fun query(raw: String?): MutableMap<String, String> {
        val result = mutableMapOf<String, String>()
        if (raw.isNullOrBlank()) return result
        raw.split("&").forEach { part ->
            val key = part.substringBefore("=", "")
            val value = part.substringAfter("=", "")
            if (key.isNotBlank()) {
                result[key] = java.net.URLDecoder.decode(value, "UTF-8")
            }
        }
        return result
    }
}
