package network.cardinal.client.wire

/**
 * Typed records made in the tests, for what no captured reply holds yet:
 * the generated constructors are the package's own, as a reply's reader is
 * what makes them in the app.
 */
object Made {
    fun hello(api: Long, version: String) = Records.Replies.Hello(api, version)

    fun appSpace(name: String, space: ByteArray) = Records.AppSpace(name, space)

    fun appQuestion(
        asks: String,
        id: Long,
        name: String,
        program: String = "/data/local/tmp/cardinal-calendar",
        role: String? = null,
        what: String = "",
        spaces: List<Records.AppSpace>? = null,
    ) = Records.AppQuestion(asks, id, name, program, role, what, spaces, null)

    fun approval(
        id: ByteArray,
        name: String,
        covers: String,
        space: ByteArray?,
        change: Boolean = false,
        device: String? = null,
        thisDevice: Boolean = false,
        revoked: Boolean = false,
        program: String = "/data/local/tmp/cardinal-calendar",
    ) = Records.Approval(change, covers, device, id, name, program, revoked, thisDevice, space)

    fun device(name: String, key: ByteArray, online: Boolean = true, oldSoftware: Boolean? = null) =
        Records.Device(null, null, null, key, name, online, Records.Device.POWER_DEVICE, false, null, null, null, null, oldSoftware)

    fun contact(name: String, identity: ByteArray, unreadable: String? = null) = Records.Contact(
        "", false, identity, false, null, name, false, false, null, null, false, false, null, true, null, null, null, unreadable,
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
    )

    /** A typed record as its bytes are read back: what was made is what the service's bytes would make. */
    fun <T : Typed> roundTrip(t: T, kinds: Array<out MessageDesc<*>>): Typed? = Wire.read(Wire.encode(t), kinds)
}
