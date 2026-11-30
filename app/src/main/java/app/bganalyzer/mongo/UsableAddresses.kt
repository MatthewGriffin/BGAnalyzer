package app.bganalyzer.mongo

import com.mongodb.spi.dns.InetAddressResolver
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

/**
 * Some networks run DNS64: their DNS invents an IPv6 address (starting `64:ff9b::`) for a server that only has IPv4,
 * expecting a NAT64 gateway to forward it. Where the gateway does not work, a connection to that address just times out
 * and uses up the time the MongoDB driver allows for finding a server. So when a real IPv4 address exists, the invented
 * ones are dropped and IPv4 is tried first. With no IPv4 address at all, everything is left as it came.
 */
object UsableAddresses : InetAddressResolver {
    /** The well-known NAT64 prefix, 64:ff9b::/96 (RFC 6052). */
    private val NAT64 = byteArrayOf(0, 0x64, 0xff.toByte(), 0x9b.toByte(), 0, 0, 0, 0, 0, 0, 0, 0)

    fun isSynthetic(address: InetAddress): Boolean =
        address is Inet6Address && address.address.copyOfRange(0, NAT64.size).contentEquals(NAT64)

    fun arrange(addresses: List<InetAddress>): List<InetAddress> {
        if (addresses.none { it is Inet4Address }) return addresses
        return addresses.filterNot(::isSynthetic).sortedBy { if (it is Inet4Address) 0 else 1 }
    }

    override fun lookupByName(host: String): List<InetAddress> = arrange(InetAddress.getAllByName(host).toList())
}
