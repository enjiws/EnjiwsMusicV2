package com.enjiws.music.data

import java.util.Calendar
import kotlin.random.Random

/**
 * Daily Discover: 40 lagu campuran harian dari favorit, riwayat putar,
 * lagu populer, dan Daily Mix yang sudah termuat. Acaknya stabil per hari
 * (benih dari tanggal), jadi isinya berganti tiap hari, bukan tiap dibuka.
 * Murni memakai data yang sudah ada — tidak ada permintaan jaringan baru.
 */
object DailyDiscover {

    /** Daftar lagu hari ini; kosong kalau belum ada data sama sekali. */
    fun tracks(): List<Track> {
        val pool = (
            Store.favorites +
                Store.history.map { it.track } +
                HomeFeed.popular +
                HomeFeed.mixes.flatMap { it.tracks }
            )
            .filter { it.canStream || it.isLocal }
            .distinctBy { it.key }
        if (pool.size < 5) return emptyList()
        val cal = Calendar.getInstance()
        val seed = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        return pool.shuffled(Random(seed)).take(40)
    }
}
