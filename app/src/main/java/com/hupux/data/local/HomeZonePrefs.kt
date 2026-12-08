package com.hupux.data.local

import android.content.Context

/**
 * 首页专区标签的「首次预置」标记，只存这一个布尔，不存第二份选择数据——
 * 选了哪些专区始终以 FollowedZonesRepository（发现页关注）为准。
 * 没有这个标记就分不清「新装从未选过」和「用户主动清空了全部」，
 * 后者不该被反复重新预置。
 */
class HomeZonePrefs constructor(ctx: Context) {

    private val prefs = ctx.applicationContext
        .getSharedPreferences("hupu_prefs", Context.MODE_PRIVATE)

    val seeded: Boolean get() = prefs.getBoolean(KEY, false)

    fun markSeeded() {
        prefs.edit().putBoolean(KEY, true).apply()
    }

    companion object {
        private const val KEY = "home_zone_tabs_seeded"
    }
}
