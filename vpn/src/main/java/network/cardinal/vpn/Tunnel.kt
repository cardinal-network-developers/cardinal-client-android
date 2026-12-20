package network.cardinal.vpn

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.util.Log

/**
 * A VPN that carries nothing: a tun interface at 10.111.0.2/24 that routes
 * only its own /24, so no traffic of the emulator's changes. Android lists
 * it as a network with TRANSPORT_VPN, as it would a real one.
 */
class Tunnel : VpnService() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == DOWN) {
            down()
            stopSelf()
            return START_NOT_STICKY
        }
        if (tun == null) {
            tun = Builder()
                .setSession("Test VPN")
                .addAddress("10.111.0.2", 24)
                .addRoute("10.111.0.0", 24)
                .establish()
            Log.i(TAG, if (tun != null) "up" else "not allowed: appops set network.cardinal.vpn ACTIVATE_VPN allow")
        }
        return START_NOT_STICKY
    }

    override fun onRevoke() {
        down()
        stopSelf()
    }

    override fun onDestroy() {
        down()
        super.onDestroy()
    }

    private fun down() {
        tun?.close()
        tun = null
        Log.i(TAG, "down")
    }

    companion object {
        const val UP = "up"
        const val DOWN = "down"
        const val TAG = "TestVpn"
        private var tun: ParcelFileDescriptor? = null
    }
}

/**
 * Turns the VPN up or down (the intent's action), and is gone. Up, it is
 * prepared first: Android's consent, which it gives without a dialog once
 * the drive has allowed it (`appops set network.cardinal.vpn ACTIVATE_VPN
 * allow`).
 */
class Turn : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val up = (intent?.action ?: Tunnel.UP) == Tunnel.UP
        val consent = if (up) VpnService.prepare(this) else null
        if (consent != null) {
            startActivityForResult(consent, ASKED)
        } else {
            turn(up)
        }
    }

    @Deprecated("The one way an activity of API 29 hears a result without a library")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK) {
            turn(true)
        } else {
            Log.i(Tunnel.TAG, "not allowed: appops set network.cardinal.vpn ACTIVATE_VPN allow")
            finish()
        }
    }

    private fun turn(up: Boolean) {
        startService(Intent(this, Tunnel::class.java).setAction(if (up) Tunnel.UP else Tunnel.DOWN))
        finish()
    }

    private companion object {
        const val ASKED = 1
    }
}
