package com.hupux.ui.home

import com.hupux.data.model.Zone
import com.hupux.data.model.ZoneCategory

/**
 * 首页专区标签的默认集（电竞口径）：首次预置与「恢复默认」共用。
 * 只决定往关注表里写什么，不删任何专区——全集仍可在自定义页/发现页加回来。
 */
object HomeZoneDefaults {

    /** 英雄联盟主区。/zone 页漏了它，scraper 靠同值常量兜底注入，这里是拉不到全集时的最后兜底。 */
    val FALLBACK_LOL = Zone(
        topicId = 85,
        topicName = "英雄联盟",
        topicLogo = "https://i1.hoopchina.com.cn/marketing-activity/25318-tby5pw.png",
        count = "32.2万",
        cateId = 7
    )

    private const val GAME_CATEGORY_ID = 7
    private const val MAX_DEFAULTS = 6

    /** 电竞关键词，按优先级排列：命中的专区按这个顺序进默认集。 */
    private val KEYWORDS = listOf(
        "王者荣耀", "DOTA", "绝地求生", "无畏契约", "CS", "炉石", "守望先锋", "永劫无间", "电竞"
    )

    /**
     * 从专区全集里挑默认集：英雄联盟置顶，其余从游戏分类里按关键词优先级挑，
     * 最多 [MAX_DEFAULTS] 个。全集为空/拉取失败时只给英雄联盟兜底。
     */
    fun pick(categories: List<ZoneCategory>): List<Zone> {
        val all = categories.flatMap { it.zones }
        if (all.isEmpty()) return listOf(FALLBACK_LOL)

        val result = mutableListOf<Zone>()
        val seen = mutableSetOf<Int>()
        fun add(zone: Zone) {
            if (seen.add(zone.topicId)) result += zone
        }

        all.firstOrNull { it.topicId == FALLBACK_LOL.topicId }?.let(::add) ?: add(FALLBACK_LOL)

        val gameZones = categories
            .filter { it.categoryId == GAME_CATEGORY_ID }
            .flatMap { it.zones }
        for (keyword in KEYWORDS) {
            if (result.size >= MAX_DEFAULTS) break
            gameZones.firstOrNull { it.topicName.contains(keyword, ignoreCase = true) }
                ?.let(::add)
        }
        return result
    }
}
