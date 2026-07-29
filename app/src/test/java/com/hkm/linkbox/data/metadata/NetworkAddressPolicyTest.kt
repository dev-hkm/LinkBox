package com.hkm.linkbox.data.metadata

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.net.InetAddress

class NetworkAddressPolicyTest {
    @Test
    fun publicAddressesAreAllowed() {
        val address = InetAddress.getByAddress(byteArrayOf(93, 184.toByte(), 216.toByte(), 34))

        assertThat(NetworkAddressPolicy.isAllowed("example.com", listOf(address))).isTrue()
    }

    @Test
    fun localAndPrivateDestinationsAreBlocked() {
        val privateAddresses = listOf(
            "0.0.0.0",
            "10.0.0.1",
            "100.64.0.1",
            "127.0.0.1",
            "169.254.1.1",
            "172.16.0.1",
            "192.168.1.1",
            "224.0.0.1",
            "240.0.0.1",
            "::",
            "::1",
            "fc00::1",
            "fe80::1",
            "ff02::1",
        ).map(InetAddress::getByName)

        privateAddresses.forEach { address ->
            assertThat(NetworkAddressPolicy.isAllowed("example.com", listOf(address))).isFalse()
        }
        assertThat(
            NetworkAddressPolicy.isAllowed(
                "localhost",
                listOf(InetAddress.getByName("93.184.216.34")),
            ),
        ).isFalse()
        assertThat(
            NetworkAddressPolicy.isAllowed(
                "printer.local",
                listOf(InetAddress.getByName("93.184.216.34")),
            ),
        ).isFalse()
    }

    @Test
    fun everyResolvedAddressMustBePublic() {
        val publicAddress = InetAddress.getByName("93.184.216.34")
        val privateAddress = InetAddress.getByName("192.168.1.10")

        assertThat(
            NetworkAddressPolicy.isAllowed("example.com", listOf(publicAddress, privateAddress)),
        ).isFalse()
    }
}
