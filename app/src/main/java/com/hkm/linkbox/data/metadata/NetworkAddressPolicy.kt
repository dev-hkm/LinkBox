package com.hkm.linkbox.data.metadata

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

internal object NetworkAddressPolicy {
    private val blockedHostSuffixes = listOf(
        ".localhost",
        ".local",
        ".internal",
        ".home.arpa",
        ".lan",
    )

    fun resolvesToPublicInternet(host: String): Boolean = runCatching {
        val addresses = InetAddress.getAllByName(host).toList()
        isAllowed(host, addresses)
    }.getOrDefault(false)

    fun isPotentiallyPublicHost(host: String): Boolean {
        val normalizedHost = normalizeHost(host)
        if (isBlockedHostName(normalizedHost)) return false
        val looksLikeIpLiteral = normalizedHost.contains(':') ||
            normalizedHost.all { it.isDigit() || it == '.' }
        if (!looksLikeIpLiteral) return true
        val literal = runCatching { InetAddress.getByName(normalizedHost) }.getOrNull()
            ?: return false
        return isAllowed(normalizedHost, listOf(literal))
    }

    fun isAllowed(host: String, addresses: List<InetAddress>): Boolean {
        val normalizedHost = normalizeHost(host)
        if (isBlockedHostName(normalizedHost)) return false
        return addresses.isNotEmpty() && addresses.all(::isPublicAddress)
    }

    private fun normalizeHost(host: String): String = host
        .trim()
        .removePrefix("[")
        .removeSuffix("]")
        .trimEnd('.')
        .lowercase()

    private fun isBlockedHostName(host: String): Boolean = host.isBlank() ||
        host == "localhost" ||
        blockedHostSuffixes.any(host::endsWith)

    private fun isPublicAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return false
        }
        return when (address) {
            is Inet4Address -> isPublicIpv4(address.address)
            is Inet6Address -> isPublicIpv6(address.address)
            else -> false
        }
    }

    private fun isPublicIpv4(bytes: ByteArray): Boolean {
        val first = bytes[0].toInt() and 0xff
        val second = bytes[1].toInt() and 0xff
        val third = bytes[2].toInt() and 0xff
        return when {
            first == 0 || first == 10 || first == 127 -> false
            first == 100 && second in 64..127 -> false
            first == 169 && second == 254 -> false
            first == 172 && second in 16..31 -> false
            first == 192 && second == 168 -> false
            first == 192 && second == 0 && third in setOf(0, 2) -> false
            first == 198 && second in 18..19 -> false
            first == 198 && second == 51 && third == 100 -> false
            first == 203 && second == 0 && third == 113 -> false
            first >= 224 -> false
            else -> true
        }
    }

    private fun isPublicIpv6(bytes: ByteArray): Boolean {
        val first = bytes[0].toInt() and 0xff
        val second = bytes[1].toInt() and 0xff
        val documentationRange = first == 0x20 && second == 0x01 &&
            (bytes[2].toInt() and 0xff) == 0x0d &&
            (bytes[3].toInt() and 0xff) == 0xb8
        val uniqueLocal = first and 0xfe == 0xfc
        return !documentationRange && !uniqueLocal
    }
}
