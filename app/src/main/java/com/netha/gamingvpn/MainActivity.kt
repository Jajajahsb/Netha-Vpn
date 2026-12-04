package com.netha.gamingvpn

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.VpnService
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var backend: GoBackend
    private lateinit var stateText: TextView
    private lateinit var stateHint: TextView
    private lateinit var profileText: TextView
    private lateinit var profileHint: TextView
    private lateinit var connect: Button
    private lateinit var importButton: Button
    private lateinit var received: TextView
    private lateinit var sent: TextView
    private lateinit var trafficHint: TextView
    private lateinit var message: TextView
    private var busy = false

    companion object {
        private const val PICK_CONFIG = 51
        private const val VPN_PERMISSION = 52
        private const val MAX_CONFIG_BYTES = 256 * 1024
        private const val BG = 0xFF090B12.toInt()
        private const val CARD = 0xFF151A27.toInt()
        private const val PURPLE = 0xFFA78BFA.toInt()
        private const val GREEN = 0xFF6EE7B7.toInt()
        private const val WHITE = 0xFFF4F5FA.toInt()
        private const val MUTED = 0xFFA5ADBD.toInt()
        private const val RED = 0xFFFF8A8A.toInt()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        backend = VpnController.backend(applicationContext)
        makeUi()
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (::backend.isInitialized && ::stateText.isInitialized) refresh()
    }

    private fun makeUi() {
        val scroll = ScrollView(this).apply { setBackgroundColor(BG); isFillViewport = true }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
        }
        scroll.addView(root, ScrollView.LayoutParams(-1, -2))

        val brand = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val mark = text("N", 23f, WHITE, true).apply {
            gravity = Gravity.CENTER
            background = shape(PURPLE, 16)
        }
        brand.addView(mark, LinearLayout.LayoutParams(dp(48), dp(48)))
        val brandLabels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        brandLabels.addView(text("NETHA GAMING", 18f, WHITE, true))
        brandLabels.addView(text("VPN  •  WIREGUARD", 11f, MUTED, true))
        brand.addView(brandLabels)
        root.addView(brand, margin(0, 0, 0, 22))

        val status = panel()
        status.addView(text("CONNECTION STATUS", 11f, MUTED, true), margin(0, 0, 0, 12))
        stateText = text("NOT CONNECTED", 22f, WHITE, true)
        status.addView(stateText, margin(0, 0, 0, 5))
        stateHint = text("Import a WireGuard profile to get started.", 13f, MUTED, false)
        status.addView(stateHint, margin(0, 0, 0, 18))
        connect = button("CONNECT", PURPLE, WHITE)
        status.addView(connect, LinearLayout.LayoutParams(-1, dp(54)))
        connect.setOnClickListener { connectOrDisconnect() }
        root.addView(status, margin(0, 0, 0, 14))

        val profile = panel()
        profile.addView(text("VPN PROFILE", 11f, MUTED, true), margin(0, 0, 0, 12))
        profileText = text("No profile imported", 16f, WHITE, true)
        profile.addView(profileText, margin(0, 0, 0, 4))
        profileHint = text("Choose a .conf file from your device.", 12f, MUTED, false)
        profile.addView(profileHint, margin(0, 0, 0, 14))
        importButton = button("IMPORT WIREGUARD CONFIG", 0xFF222A3A.toInt(), PURPLE)
        profile.addView(importButton, LinearLayout.LayoutParams(-1, dp(48)))
        importButton.setOnClickListener { pickConfig() }
        val remove = text("REMOVE SAVED PROFILE", 11f, RED, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(12), dp(8), dp(8))
            setOnClickListener { removeProfile() }
        }
        profile.addView(remove)
        root.addView(profile, margin(0, 0, 0, 14))

        val traffic = panel()
        traffic.addView(text("DATA TRANSFER", 11f, MUTED, true), margin(0, 0, 0, 12))
        val columns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val down = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        down.addView(text("RECEIVED", 10f, MUTED, true))
        received = text("—", 20f, WHITE, true)
        down.addView(received, margin(0, 5, 0, 0))
        val up = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        up.addView(text("SENT", 10f, MUTED, true))
        sent = text("—", 20f, WHITE, true)
        up.addView(sent, margin(0, 5, 0, 0))
        columns.addView(down); columns.addView(up); traffic.addView(columns)
        trafficHint = text("Connect the tunnel to view transfer counters.", 11f, MUTED, false)
        traffic.addView(trafficHint, margin(0, 12, 0, 0))
        val refresh = text("REFRESH USAGE", 11f, PURPLE, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(12), dp(8), dp(4))
            setOnClickListener { updateTraffic() }
        }
        traffic.addView(refresh)
        root.addView(traffic, margin(0, 0, 0, 14))

        val notice = panel()
        notice.addView(text("IMPORTANT", 11f, PURPLE, true), margin(0, 0, 0, 7))
        notice.addView(text(
            "This app does not include VPN servers. Import a valid WireGuard .conf profile from a server or provider you trust. A VPN cannot guarantee lower Free Fire ping; it may improve, leave unchanged, or increase latency.",
            12f, WHITE, false
        ))
        root.addView(notice, margin(0, 0, 0, 12))
        message = text("Your profile is stored encrypted on this device.", 11f, MUTED, false).apply { gravity = Gravity.CENTER }
        root.addView(message, margin(0, 8, 0, 0))
        setContentView(scroll)
    }

    private fun connectOrDisconnect() {
        if (busy) return
        if (!hasProfile()) { pickConfig(); return }
        if (backend.getState(VpnController.tunnel) == Tunnel.State.UP) {
            disconnect()
        } else {
            val intent = VpnService.prepare(this)
            if (intent != null) startActivityForResult(intent, VPN_PERMISSION) else connectTunnel()
        }
    }

    private fun pickConfig() {
        if (busy) return
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        try { startActivityForResult(intent, PICK_CONFIG) }
        catch (_: Exception) { toast("No document picker is available.") }
    }

    @Deprecated("Kept for compatibility with basic AndroidIDE project templates.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        when (requestCode) {
            PICK_CONFIG -> data?.data?.let { importConfig(it) }
            VPN_PERMISSION -> connectTunnel()
        }
    }

    private fun importConfig(uri: android.net.Uri) {
        if (busy) return
        setBusy(true, "IMPORTING PROFILE…")
        VpnController.io.execute {
            try {
                val raw = contentResolver.openInputStream(uri)?.use { input ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_CONFIG_BYTES) { "Profile exceeds 256 KB." }
                        out.write(buffer, 0, count)
                    }
                    out.toByteArray().toString(Charsets.UTF_8)
                } ?: error("Could not read the selected file")
                val config = Config.parse(BufferedReader(StringReader(raw)))
                require(config.peers.isNotEmpty()) { "The profile has no [Peer] section." }
                ConfigVault.save(this, raw)
                val name = (uri.lastPathSegment ?: "WireGuard profile").substringAfterLast('/').removeSuffix(".conf").take(48)
                getSharedPreferences("vpn", MODE_PRIVATE).edit().putString("profile", name).apply()
                runOnUiThread {
                    setBusy(false)
                    message.text = "Profile imported and encrypted on this device."
                    toast("WireGuard profile imported.")
                    refresh()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    setBusy(false)
                    message.text = e.message?.take(150) ?: "Could not import this profile."
                    toast("Profile import failed.")
                    refresh()
                }
            }
        }
    }

    private fun connectTunnel() {
        if (busy) return
        setBusy(true, "CONNECTING…")
        VpnController.io.execute {
            try {
                val raw = ConfigVault.read(this) ?: error("Import a profile first.")
                val config = Config.parse(BufferedReader(StringReader(raw)))
                backend.setState(VpnController.tunnel, Tunnel.State.UP, config)
                runOnUiThread {
                    setBusy(false)
                    message.text = "WireGuard tunnel active. Check the game's own ping display."
                    refresh()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    setBusy(false)
                    message.text = e.message?.take(150) ?: "Connection failed."
                    toast("VPN connection failed.")
                    refresh()
                }
            }
        }
    }

    private fun disconnect() {
        if (busy) return
        setBusy(true, "DISCONNECTING…")
        VpnController.io.execute {
            try {
                backend.setState(VpnController.tunnel, Tunnel.State.DOWN, null)
                runOnUiThread {
                    setBusy(false)
                    message.text = "VPN disconnected."
                    refresh()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    setBusy(false)
                    message.text = e.message?.take(150) ?: "Disconnect failed."
                    refresh()
                }
            }
        }
    }

    private fun removeProfile() {
        if (busy) return
        if (backend.getState(VpnController.tunnel) == Tunnel.State.UP) {
            toast("Disconnect before removing the profile.")
            return
        }
        ConfigVault.delete(this)
        getSharedPreferences("vpn", MODE_PRIVATE).edit().remove("profile").apply()
        message.text = "Saved profile removed from this device."
        refresh()
    }

    private fun refresh() {
        if (!::stateText.isInitialized) return
        val connected = backend.getState(VpnController.tunnel) == Tunnel.State.UP
        val profile = hasProfile()
        stateText.text = if (connected) "CONNECTED" else "NOT CONNECTED"
        stateText.setTextColor(if (connected) GREEN else WHITE)
        stateHint.text = when {
            connected -> "WireGuard tunnel is running."
            profile -> "Profile ready. Tap Connect to start the VPN."
            else -> "Import a WireGuard profile to get started."
        }
        connect.text = when {
            busy -> "PLEASE WAIT…"
            connected -> "DISCONNECT"
            profile -> "CONNECT"
            else -> "IMPORT PROFILE TO CONNECT"
        }
        connect.background = shape(if (connected) 0xFF263344.toInt() else PURPLE, 16)
        connect.setTextColor(if (connected) GREEN else WHITE)
        profileText.text = if (profile) getSharedPreferences("vpn", MODE_PRIVATE).getString("profile", "WireGuard profile") else "No profile imported"
        profileHint.text = if (profile) "Encrypted profile saved on this device." else "Choose a .conf file from your device."
        importButton.text = if (profile) "REPLACE CONFIGURATION" else "IMPORT WIREGUARD CONFIG"
        if (connected) updateTraffic() else {
            received.text = "—"; sent.text = "—"
            trafficHint.text = "Connect the tunnel to view transfer counters."
        }
    }

    private fun updateTraffic() {
        if (backend.getState(VpnController.tunnel) != Tunnel.State.UP) {
            received.text = "—"; sent.text = "—"
            trafficHint.text = "Connect the tunnel to view transfer counters."
            return
        }
        VpnController.io.execute {
            try {
                val stats = backend.getStatistics(VpnController.tunnel)
                val rx = bytes(stats.totalRx())
                val tx = bytes(stats.totalTx())
                runOnUiThread {
                    received.text = rx; sent.text = tx
                    trafficHint.text = "WireGuard transfer counters, not ping measurements."
                }
            } catch (_: Exception) {
                runOnUiThread { trafficHint.text = "Counters temporarily unavailable." }
            }
        }
    }

    private fun hasProfile() = java.io.File(filesDir, "wireguard-profile.bin").isFile
    private fun setBusy(value: Boolean, status: String? = null) {
        busy = value
        if (status != null && ::stateText.isInitialized) stateText.text = status
        if (::connect.isInitialized) {
            connect.isEnabled = !value; importButton.isEnabled = !value
            connect.alpha = if (value) .6f else 1f
            importButton.alpha = if (value) .6f else 1f
            if (!value) refresh()
        }
    }
    private fun bytes(value: Long): String {
        if (value < 1024) return "$value B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var number = value.toDouble()
        var index = -1
        do { number /= 1024.0; index++ } while (number >= 1024 && index < units.lastIndex)
        return String.format(Locale.US, "%.1f %s", number, units[index])
    }
    private fun text(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }
    private fun panel() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(17), dp(17), dp(17), dp(17))
        background = shape(CARD, 20)
        elevation = dp(2).toFloat()
    }
    private fun button(value: String, backgroundColor: Int, color: Int) = Button(this).apply {
        text = value; isAllCaps = false; textSize = 14f
        typeface = Typeface.DEFAULT_BOLD; setTextColor(color)
        background = shape(backgroundColor, 16); stateListAnimator = null
        minHeight = 0; minimumHeight = 0; setPadding(dp(12), 0, dp(12), 0)
    }
    private fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun margin(l: Int, t: Int, r: Int, b: Int) = LinearLayout.LayoutParams(-1, -2).apply {
        setMargins(dp(l), dp(t), dp(r), dp(b))
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_SHORT).show()
}
