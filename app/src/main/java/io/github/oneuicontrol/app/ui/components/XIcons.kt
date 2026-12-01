package io.github.oneuicontrol.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ReportOff
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.oneuicontrol.app.data.BackgroundPolicyMode
import io.github.oneuicontrol.app.data.PreCategory
import io.github.oneuicontrol.app.ui.theme.Tone

object XIcons {
    val sliders = Icons.Rounded.Tune
    val grid = Icons.Rounded.GridView
    val box = Icons.Rounded.Inventory2
    val upload = Icons.Rounded.CloudUpload
    val link = Icons.Rounded.Link
    val lock = Icons.Rounded.Lock
    val shield = Icons.Rounded.Shield
    val mic = Icons.Rounded.Mic
    val folder = Icons.Rounded.FolderSpecial
    val swap = Icons.Rounded.SwapHoriz
    val moon = Icons.Rounded.DarkMode
    val heart = Icons.Rounded.FavoriteBorder
    val chip = Icons.Rounded.Memory
    val bolt = Icons.Rounded.Bolt
    val undo = Icons.AutoMirrored.Rounded.Undo
    val history = Icons.Rounded.History
    val back = Icons.AutoMirrored.Rounded.ArrowBack
    val arrow = Icons.AutoMirrored.Rounded.ArrowForward
    val search = Icons.Rounded.Search
    val check = Icons.Rounded.Check
    val x = Icons.Rounded.Close
    val spark = Icons.Rounded.AutoAwesome
    val export = Icons.Rounded.IosShare
    val logo = Icons.Rounded.GraphicEq
    val warning = Icons.Rounded.WarningAmber
    val checklist = Icons.Rounded.Checklist
    val shake = Icons.Rounded.Vibration

    fun tweak(id: String): ImageVector = when (id) {
        "wifi_switch_better" -> Icons.Rounded.Wifi
        "wifi_ai_handover" -> Icons.Rounded.AutoAwesome
        "bg_wifi_ble_scan" -> Icons.Rounded.Radar
        "mobile_data_always_on" -> Icons.Rounded.SignalCellularAlt
        "anim_scale_05" -> Icons.Rounded.Speed
        "aod_tap_only" -> Icons.Rounded.DarkMode
        "edge_lighting_off" -> Icons.Rounded.PhoneAndroid
        "low_heat_mode" -> Icons.Rounded.Thermostat
        "shizuku_no_adb_timeout" -> Icons.Rounded.Key
        "notif_category" -> Icons.Rounded.Campaign
        "lift_to_wake_off" -> Icons.Rounded.Smartphone
        "nearby_scan_off" -> Icons.Rounded.BluetoothSearching
        "diag_upload_off" -> Icons.Rounded.ReportOff
        "app_jump_block" -> Icons.Rounded.Block
        "cross_device_off" -> Icons.Rounded.Devices
        else -> Icons.Rounded.Tune
    }

    fun mode(m: BackgroundPolicyMode): ImageVector = when (m) {
        BackgroundPolicyMode.KEEP_ALIVE -> Icons.Rounded.Sensors
        BackgroundPolicyMode.DEFAULT -> Icons.Rounded.Contrast
        BackgroundPolicyMode.STRICT_LOCK -> Icons.Rounded.PauseCircleOutline
    }

    fun category(c: PreCategory): ImageVector = when (c) {
        PreCategory.REDUNDANT -> box
        PreCategory.REPORT -> upload
        PreCategory.DEPENDS -> link
        PreCategory.CORE -> lock
    }
}

fun BackgroundPolicyMode.tone(): Tone = when (this) {
    BackgroundPolicyMode.KEEP_ALIVE -> Tone.INFO
    BackgroundPolicyMode.DEFAULT -> Tone.IDLE
    BackgroundPolicyMode.STRICT_LOCK -> Tone.STRICT
}

fun PreCategory.tone(): Tone = when (this) {
    PreCategory.REDUNDANT -> Tone.OK
    PreCategory.REPORT -> Tone.WARN
    PreCategory.DEPENDS -> Tone.INFO
    PreCategory.CORE -> Tone.RISK
}
