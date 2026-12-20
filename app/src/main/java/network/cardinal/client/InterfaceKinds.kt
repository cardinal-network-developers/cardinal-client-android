package network.cardinal.client

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * What the app tells its service of the phone's network interfaces (node
 * 747c45f, D316): which are a mobile carrier's and which a VPN's, which
 * the service, seeing names alone, cannot know (the emulator's carrier
 * network is `eth0`). Android says it through ConnectivityManager; the app
 * writes it in a file of its own folder, which the service reads whenever
 * it judges the addresses this phone offers, named to it by
 * `CARDINAL2_INTERFACE_KINDS` ([VARIABLE]).
 *
 * The file: one line for each interface named, `cellular NAME` or
 * `vpn NAME`, each ended by a line feed; an empty file names none. The
 * service refuses the whole file for anything else, so only these two
 * kinds are written, a name the service would not take is left out, and
 * each name is written once.
 */
object InterfaceKinds {
    /** The variable that names the file to the service. */
    const val VARIABLE = "CARDINAL2_INTERFACE_KINDS"

    /** The file, in the app's own folder. */
    const val FILE = "interface-kinds"

    const val CELLULAR = "cellular"
    const val VPN = "vpn"

    /** The most bytes the service reads of the file. */
    const val MOST = 16 * 1024

    /**
     * A network as ConnectivityManager gives it: its interface's name
     * (`LinkProperties.getInterfaceName`, null where it has none), and
     * whether its capabilities carry `TRANSPORT_VPN` and `TRANSPORT_CELLULAR`.
     */
    data class Seen(val name: String?, val vpn: Boolean, val cellular: Boolean)

    /**
     * The file's text for the networks seen, in their order. A VPN is
     * tested first: a VPN over mobile data carries both transports, and it
     * is a VPN. Neither (Wi-Fi, Ethernet) is not written: the service's
     * rules judge it. A name given as a VPN's and a carrier's is a VPN's.
     */
    fun text(networks: List<Seen>): String = next("", networks)

    /**
     * The file's text after `previous` (what it said), for the networks
     * Android lists now: what Android last said of each interface. A name
     * listed now takes its word now: a carrier's, a VPN's, or neither
     * (dropped). A name not listed keeps its word: on the emulator
     * mobile data turned off takes the carrier's network from the list,
     * while `eth0` keeps its address and is up, and the service would
     * offer it again for a local network's.
     */
    fun next(previous: String, networks: List<Seen>): String {
        val kinds = LinkedHashMap<String, String>()
        for (line in previous.split('\n')) {
            val (kind, name) = line.split(' ').takeIf { it.size == 2 } ?: continue
            if ((kind == VPN || kind == CELLULAR) && isName(name) && name !in kinds) kinds[name] = kind
        }
        val now = LinkedHashMap<String, String?>()
        for (n in networks) {
            val name = n.name?.takeIf(::isName) ?: continue
            val kind = when {
                n.vpn -> VPN
                n.cellular -> CELLULAR
                else -> null
            }
            // A VPN's word over a carrier's, either over neither.
            if (name !in now || kind == VPN || (kind == CELLULAR && now[name] == null)) now[name] = kind
        }
        for ((name, kind) in now) {
            if (kind == null) kinds.remove(name) else kinds[name] = kind
        }
        val out = StringBuilder()
        var bytes = 0
        for ((name, kind) in kinds) {
            val line = "$kind $name\n"
            bytes += line.toByteArray(Charsets.UTF_8).size
            if (bytes > MOST) break
            out.append(line)
        }
        return out.toString()
    }

    /**
     * Whether the service takes this as an interface's name: 1 to 15
     * bytes (Linux's limit), no space or control character.
     */
    fun isName(name: String): Boolean =
        name.toByteArray(Charsets.UTF_8).size in 1..15 &&
            name.none { it.isWhitespace() || it.isISOControl() || Character.isSpaceChar(it) }

    /**
     * Writes the file in `dir` whole: to a file beside it, then moved over
     * it in one step, so the service never reads half of one. Where it
     * already says this, nothing is written: a carrier's network changes
     * its capabilities with its signal, often. Whether it was written.
     */
    @Synchronized
    fun write(dir: File, text: String): Boolean {
        val file = File(dir, FILE)
        if (file.isFile && runCatching { file.readText(Charsets.UTF_8) }.getOrNull() == text) return false
        val tmp = File(dir, "$FILE.new")
        tmp.writeText(text, Charsets.UTF_8)
        Files.move(
            tmp.toPath(), file.toPath(),
            StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING,
        )
        return true
    }
}
