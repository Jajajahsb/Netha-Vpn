package com.netha.gamingvpn

import android.content.Context
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import java.util.concurrent.Executors

internal object VpnController {
    val tunnel: Tunnel = object : Tunnel {
        override fun getName(): String = "NETHA-GAMING"
        override fun onStateChange(newState: Tunnel.State) = Unit
    }
    val io = Executors.newSingleThreadExecutor()
    @Volatile private var instance: GoBackend? = null

    @Synchronized
    fun backend(context: Context): GoBackend =
        instance ?: GoBackend(context.applicationContext).also { instance = it }
}
