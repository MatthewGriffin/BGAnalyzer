package app.bganalyzer.mongo

import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.InetAddress

/** Literal addresses only, so nothing is looked up. */
class UsableAddressesTest {
    private fun a(text: String) = InetAddress.getByName(text)

    @Test fun inventedAddressIsDroppedWhenIpv4Exists() =
        assertEquals(listOf(a("65.62.241.105")), UsableAddresses.arrange(listOf(a("64:ff9b::413e:f169"), a("65.62.241.105"))))

    @Test fun realIpv6IsKeptAfterIpv4() =
        assertEquals(listOf(a("192.0.2.1"), a("2606:4700:4700::1111")), UsableAddresses.arrange(listOf(a("2606:4700:4700::1111"), a("192.0.2.1"))))

    @Test fun onlyInventedAddressesAreLeftAlone() =
        assertEquals(listOf(a("64:ff9b::c000:aa")), UsableAddresses.arrange(listOf(a("64:ff9b::c000:aa"))))
}
