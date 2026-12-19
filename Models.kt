package com.bestestimes.voxnote

import java.io.File

enum class DeviceTheme(val label: String, val accentHex: Long) {
    S26_ULTRA("S26 Ultra", 0xFF3B82F6),
    PIXEL_10_XL("Pixel 10 Pro XL", 0xFF34D399)
}

enum class VuMeterStyle(val label: String) {
    ANALOG("Analog Arc"),
    LED_STACK("LED Stack"),
    WAVEFORM("Waveform"),
    RADIAL("Radial Ring")
}

enum class MicSource(val label: String) {
    BUILTIN("Built-in"),
    BLUETOOTH("Bluetooth"),
    WIRED("Wired/USB")
}

enum class VoiceProfile(val label: String, val tag: String) {
    NATURAL("Natural", "Flat Ref"),
    BROADCAST("Broadcast", "Warm + Crisp"),
    DEEP("Deep Voice", "De-Boom"),
    BRIGHT("Bright/Light", "Warm Mids"),
    SOFT("Soft/Quiet", "Vocal Lift"),
    OUTDOOR("Outdoor/Wind", "Strong HPF")
}

data class RecordingConfig(
    val bitrateKbps: Int = 192,
    val autoGain: Boolean = true,
    val noiseCut: Boolean = true,
    val micSource: MicSource = MicSource.BUILTIN,
    val voiceProfile: VoiceProfile = VoiceProfile.BROADCAST,
    val title: String = "Voice Note"
)

data class SavedNote(
    val file: File,
    val title: String,
    val bitrateKbps: Int,
    val sizeMb: Float,
    val timestamp: Long
)
