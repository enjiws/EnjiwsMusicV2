package com.enjiws.music.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

/** Pengaturan aplikasi. State-nya Compose, jadi UI langsung ikut berubah. */
object Prefs {
    private lateinit var sp: SharedPreferences
    /**
     * Brankas terenkripsi (Android Keystore) untuk kredensial: kunci API Claude +
     * URL/user/password server Navidrome. Null kalau Keystore tidak tersedia di
     * perangkat — saat itu kredensial tetap disimpan di prefs biasa supaya tidak
     * hilang dan aplikasi tetap jalan.
     */
    private var secure: SharedPreferences? = null

    /** 0 = ikuti sistem, 1 = gelap, 2 = terang */
    var themeMode by mutableIntStateOf(1); private set
    /** Warna aksen (0 = Lime, 1 = Emerald, 2 = Emas, 3 = Pink, 4 = Langit). */
    var accent by mutableIntStateOf(0); private set
    var dynamicColor by mutableStateOf(false); private set
    var autoplay by mutableStateOf(true); private set
    var dataSaver by mutableStateOf(false); private set
    var askDownloadQuality by mutableStateOf(true); private set
    /** Kualitas target download; tidak mengubah atau meng-upscale kualitas sumber. */
    var preferredAudioQuality by mutableStateOf(AudioQuality.LOSSLESS); private set
    /** Kunci bagian Beranda yang DISEMBUNYIKAN pengguna (lihat HomeSections). */
    var hiddenSections by mutableStateOf(setOf<String>()); private set
    var sources by mutableStateOf(setOf(Source.YouTube)); private set
    var eqEnabled by mutableStateOf(false); private set
    var eqLevels by mutableStateOf<List<Int>>(emptyList()); private set
    /** API key Claude milik pengguna untuk Mood AI. Disimpan hanya di HP ini, terenkripsi. */
    var apiKey by mutableStateOf(""); private set
    /** Server musik pribadi (Subsonic/Navidrome). Disimpan hanya di HP ini, terenkripsi. */
    var serverUrl by mutableStateOf(""); private set
    var serverUser by mutableStateOf(""); private set
    var serverPass by mutableStateOf(""); private set
    /** Audio engine: ReplayGain 0 = mati, 1 = lagu, 2 = album. */
    var replayGain by mutableIntStateOf(0); private set
    var floatOutput by mutableStateOf(false); private set
    var bitPerfect by mutableStateOf(false); private set
    /** Lanjut putar otomatis saat headset/Bluetooth tersambung lagi setelah terputus. */
    var headphoneResume by mutableStateOf(true); private set

    fun init(context: Context) {
        if (::sp.isInitialized) return
        sp = context.getSharedPreferences("enjiws_settings", Context.MODE_PRIVATE)
        secure = try {
            // API security-crypto 1.0.0: MasterKeys (MasterKey.Builder baru ada di 1.1.0-alpha).
            val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
            EncryptedSharedPreferences.create(
                "enjiws_secrets",
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            null
        }
        migrateSecretsToVault()
        themeMode = sp.getInt("theme", 1)
        accent = sp.getInt("accent", 0)
        dynamicColor = sp.getBoolean("dynamic", false)
        autoplay = sp.getBoolean("autoplay", true)
        dataSaver = sp.getBoolean("datasaver", false)
        askDownloadQuality = sp.getBoolean("ask_dl_quality", true)
        preferredAudioQuality = AudioQuality.entries.getOrElse(sp.getInt("preferred_audio_quality", AudioQuality.LOSSLESS.ordinal)) { AudioQuality.LOSSLESS }
        hiddenSections = sp.getString("home_hidden", "").orEmpty().split(",").filter { it.isNotBlank() }.toSet()
        eqEnabled = sp.getBoolean("eq_on", false)
        apiKey = secret("api_key")
        serverUrl = secret("srv_url")
        serverUser = secret("srv_user")
        serverPass = secret("srv_pass")
        replayGain = sp.getInt("replaygain", 0)
        floatOutput = sp.getBoolean("float_out", false)
        bitPerfect = sp.getBoolean("bit_perfect", false)
        headphoneResume = sp.getBoolean("headphone_resume", true)
        eqLevels = sp.getString("eq_levels", "").orEmpty().split(",").mapNotNull { it.toIntOrNull() }
    }

    /**
     * Migrasi sekali jalan: pindahkan kredensial lama yang masih tersimpan
     * plaintext di "enjiws_settings" ke brankas terenkripsi, lalu hapus kunci
     * lamanya. Kalau brankas sudah berisi nilainya, plaintext lama tetap dihapus.
     * Kalau brankas tidak tersedia (secure == null), tidak ada yang dipindah.
     */
    private fun migrateSecretsToVault() {
        val vault = secure ?: return
        val plainEditor = sp.edit()
        var changed = false
        for (key in listOf("api_key", "srv_url", "srv_user", "srv_pass")) {
            val old = sp.getString(key, "").orEmpty()
            if (old.isNotEmpty()) {
                if (!vault.contains(key)) vault.edit().putString(key, old).apply()
                plainEditor.remove(key)
                changed = true
            }
        }
        if (changed) plainEditor.apply()
    }

    /** Baca satu kredensial: dari brankas kalau ada, kalau tidak dari prefs biasa (fallback). */
    private fun secret(key: String): String {
        val vault = secure
        if (vault != null && vault.contains(key)) return vault.getString(key, "").orEmpty()
        return sp.getString(key, "").orEmpty()
    }

    /** Tulis satu kredensial: ke brankas kalau tersedia, kalau tidak ke prefs biasa. */
    private fun putSecret(key: String, value: String) {
        val vault = secure
        if (vault != null) vault.edit().putString(key, value).apply()
        else sp.edit().putString(key, value).apply()
    }

    fun updateThemeMode(v: Int) { themeMode = v; sp.edit().putInt("theme", v).apply() }
    fun updateAccent(v: Int) { accent = v.coerceIn(0, 5); sp.edit().putInt("accent", accent).apply() }
    fun updateDynamicColor(v: Boolean) { dynamicColor = v; sp.edit().putBoolean("dynamic", v).apply() }
    fun updateAutoplay(v: Boolean) { autoplay = v; sp.edit().putBoolean("autoplay", v).apply() }
    fun sectionOn(key: String): Boolean = key !in hiddenSections
    fun updateSection(key: String, on: Boolean) {
        hiddenSections = if (on) hiddenSections - key else hiddenSections + key
        sp.edit().putString("home_hidden", hiddenSections.joinToString(",")).apply()
    }
    fun updateAskDownloadQuality(v: Boolean) { askDownloadQuality = v; sp.edit().putBoolean("ask_dl_quality", v).apply() }
    fun updatePreferredAudioQuality(v: AudioQuality) { preferredAudioQuality = v; sp.edit().putInt("preferred_audio_quality", v.ordinal).apply() }
    fun updateDataSaver(v: Boolean) { dataSaver = v; sp.edit().putBoolean("datasaver", v).apply() }
    fun updateEqEnabled(v: Boolean) { eqEnabled = v; sp.edit().putBoolean("eq_on", v).apply() }
    fun updateEqLevels(v: List<Int>) { eqLevels = v; sp.edit().putString("eq_levels", v.joinToString(",")).apply() }

    // Penyimpanan generik untuk addon.
    fun getBool(key: String, def: Boolean = false): Boolean = sp.getBoolean(key, def)
    fun putBool(key: String, v: Boolean) { sp.edit().putBoolean(key, v).apply() }
    fun getInt(key: String, def: Int = 0): Int = sp.getInt(key, def)
    fun putInt(key: String, v: Int) { sp.edit().putInt(key, v).apply() }

    fun updateServerUrl(v: String) { serverUrl = v.trim(); putSecret("srv_url", serverUrl) }
    fun updateServerUser(v: String) { serverUser = v.trim(); putSecret("srv_user", serverUser) }
    fun updateServerPass(v: String) { serverPass = v; putSecret("srv_pass", serverPass) }

    fun updateReplayGain(v: Int) { replayGain = v; sp.edit().putInt("replaygain", v).apply() }
    fun updateFloatOutput(v: Boolean) { floatOutput = v; sp.edit().putBoolean("float_out", v).apply() }
    fun updateBitPerfect(v: Boolean) { bitPerfect = v; sp.edit().putBoolean("bit_perfect", v).apply() }

    fun updateApiKey(v: String) { apiKey = v.trim(); putSecret("api_key", apiKey) }
    fun updateHeadphoneResume(v: Boolean) { headphoneResume = v; sp.edit().putBoolean("headphone_resume", v).apply() }

    fun toggleSource(s: Source) {
        val next = if (s in sources) sources - s else sources + s
        if (next.isEmpty()) return // minimal satu sumber harus aktif
        sources = next
        sp.edit().putString("sources", next.joinToString(",") { it.name }).apply()
    }
}
