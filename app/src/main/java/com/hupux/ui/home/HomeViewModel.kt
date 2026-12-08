package com.hupux.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hupux.data.local.FollowedZoneEntity
import com.hupux.data.local.HomeZonePrefs
import com.hupux.data.model.HotItem
import com.hupux.data.model.Post
import com.hupux.data.repository.FollowedZonesRepository
import com.hupux.data.repository.HomeRepository
import com.hupux.data.repository.ZoneRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/** 单个专区标签的帖流状态（分页/刷新逻辑与专区详情页同口径：cursor 翻页、tid 去重）。 */
data class ZoneFeedState(
    val posts:         List<Post> = emptyList(),
    val nextCursor:    String?     = null,
    val isLoading:     Boolean     = false,
    val isLoadingMore: Boolean     = false,
    val error:         String?     = null,
    val loaded:        Boolean     = false
)

data class HomeUiState(
    val recommendPosts: List<Post>                    = emptyList(),
    val bannerPosts:    List<Post>                    = emptyList(),
    val hotItems:       List<HotItem>                 = emptyList(),
    /** 首页专区标签 = 关注的专区（与发现页同一份数据），按关注时间升序 */
    val zoneTabs:       List<FollowedZoneEntity>      = emptyList(),
    val zoneFeeds:      Map<Int, ZoneFeedState>       = emptyMap(),
    /** 0 = 推荐，1 = 热榜，>=2 → zoneTabs[selectedTab - 2] */
    val selectedTab:    Int                           = 0,
    val isLoading:      Boolean                       = true,
    val isLoadingHot:   Boolean                       = false,
    val hotError:       String?                       = null,
    val error:          String?                       = null
) {
    val selectedZone: FollowedZoneEntity? get() = zoneTabs.getOrNull(selectedTab - 2)
}

class HomeViewModel constructor(
    private val homeRepo:     HomeRepository,
    private val zoneRepo:     ZoneRepository,
    private val followedRepo: FollowedZonesRepository,
    private val homeZonePrefs: HomeZonePrefs
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state = _state.asStateFlow()

    init {
        loadRecommend()
        observeZoneTabs()
        seedZoneTabsIfNeeded()
    }

    /** 关注集变化（自定义页/发现页增删）实时同步到标签行；选中索引越界时回推荐。 */
    private fun observeZoneTabs() {
        viewModelScope.launch {
            followedRepo.getAll().collect { entities ->
                // repo 按 followedAt 倒序（最新关注在前）；标签行按关注先后正序展示
                val tabs = entities.reversed()
                _state.update { s ->
                    s.copy(
                        zoneTabs    = tabs,
                        selectedTab = if (s.selectedTab > tabs.size + 1) 0 else s.selectedTab
                    )
                }
            }
        }
    }

    /**
     * 首次启动预置电竞默认集：仅当从未预置过、且关注集为空（新装或从未关注过）时写入。
     * 已有关注的老用户只打标记、数据不动；用户日后主动清空也不会再被预置。
     */
    private fun seedZoneTabsIfNeeded() {
        if (homeZonePrefs.seeded) return
        viewModelScope.launch {
            if (followedRepo.getAll().first().isEmpty()) {
                val categories = runCatching { zoneRepo.getZoneList() }.getOrNull().orEmpty()
                followedRepo.replaceAll(HomeZoneDefaults.pick(categories))
            }
            homeZonePrefs.markSeeded()
        }
    }

    fun loadRecommend() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            runCatching { homeRepo.getPosts() }
                .onSuccess { posts ->
                    val banner = posts.filter { it.images.isNotEmpty() }.shuffled().take(5)
                    _state.update {
                        it.copy(recommendPosts = posts, bannerPosts = banner, isLoading = false)
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(isLoading = false, error = e.message ?: "加载失败")
                    }
                }
        }
    }

    fun selectTab(index: Int) {
        _state.update { it.copy(selectedTab = index) }
        when {
            index == 1 && _state.value.hotItems.isEmpty() -> loadHot()
            index >= 2 -> _state.value.zoneTabs.getOrNull(index - 2)
                ?.let { loadZoneFeed(it.topicId) }
        }
    }

    fun loadHot() {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingHot = true, hotError = null) }
            runCatching { homeRepo.getHotItems() }
                .onSuccess { items ->
                    _state.update { it.copy(hotItems = items, isLoadingHot = false) }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(isLoadingHot = false, hotError = e.message ?: "加载失败")
                    }
                }
        }
    }

    // ── 专区标签帖流 ──────────────────────────────────────────────────────

    fun loadZoneFeed(topicId: Int) {
        val cur = _state.value.zoneFeeds[topicId]
        if (cur != null && (cur.isLoading || cur.loaded)) return
        _state.update {
            it.copy(zoneFeeds = it.zoneFeeds + (topicId to ZoneFeedState(isLoading = true)))
        }
        viewModelScope.launch {
            runCatching { zoneRepo.getZonePosts(topicId) }
                .onSuccess { page ->
                    _state.update { s ->
                        s.copy(zoneFeeds = s.zoneFeeds + (topicId to ZoneFeedState(
                            posts = page.posts, nextCursor = page.nextCursor, loaded = true)))
                    }
                }
                .onFailure { e ->
                    _state.update { s ->
                        s.copy(zoneFeeds = s.zoneFeeds + (topicId to ZoneFeedState(
                            error = e.message ?: "加载失败")))
                    }
                }
        }
    }

    fun retryZoneFeed(topicId: Int) {
        _state.update { it.copy(zoneFeeds = it.zoneFeeds - topicId) }
        loadZoneFeed(topicId)
    }

    fun loadMoreZone(topicId: Int) {
        val feed = _state.value.zoneFeeds[topicId] ?: return
        val cursor = feed.nextCursor ?: return
        if (feed.isLoading || feed.isLoadingMore) return
        _state.update { s ->
            s.copy(zoneFeeds = s.zoneFeeds + (topicId to feed.copy(isLoadingMore = true)))
        }
        viewModelScope.launch {
            runCatching { zoneRepo.getZonePosts(topicId, cursor) }
                .onSuccess { page ->
                    _state.update { s ->
                        val cur2 = s.zoneFeeds[topicId] ?: return@update s
                        val seen = cur2.posts.map { it.tid }.toHashSet()
                        s.copy(zoneFeeds = s.zoneFeeds + (topicId to cur2.copy(
                            posts         = cur2.posts + page.posts.filter { it.tid !in seen },
                            nextCursor    = page.nextCursor,
                            isLoadingMore = false
                        )))
                    }
                }
                .onFailure {
                    _state.update { s ->
                        val cur2 = s.zoneFeeds[topicId] ?: return@update s
                        s.copy(zoneFeeds = s.zoneFeeds + (topicId to
                            cur2.copy(isLoadingMore = false)))
                    }
                }
        }
    }
}
