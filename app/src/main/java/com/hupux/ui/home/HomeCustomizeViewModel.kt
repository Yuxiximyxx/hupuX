package com.hupux.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hupux.data.local.HomeZonePrefs
import com.hupux.data.model.Zone
import com.hupux.data.model.ZoneCategory
import com.hupux.data.repository.FollowedZonesRepository
import com.hupux.data.repository.ZoneRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class HomeCustomizeUiState {
    object Loading : HomeCustomizeUiState()
    data class Success(val categories: List<ZoneCategory>) : HomeCustomizeUiState()
    data class Error(val message: String) : HomeCustomizeUiState()
}

class HomeCustomizeViewModel constructor(
    private val zoneRepo:      ZoneRepository,
    private val followedRepo:  FollowedZonesRepository,
    private val homeZonePrefs: HomeZonePrefs
) : ViewModel() {

    private val _state = MutableStateFlow<HomeCustomizeUiState>(HomeCustomizeUiState.Loading)
    val state = _state.asStateFlow()

    /** 已选专区 id 集，与发现页「我的关注」同一份数据，增删实时同步 */
    val followedIds: StateFlow<Set<Int>> = followedRepo.getAllIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val followedCount: StateFlow<Int> = followedRepo.getAll()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = HomeCustomizeUiState.Loading
            runCatching { zoneRepo.getZoneList() }
                .onSuccess { _state.value = HomeCustomizeUiState.Success(it) }
                .onFailure {
                    _state.value = HomeCustomizeUiState.Error(it.message ?: "加载失败")
                }
        }
    }

    fun toggle(zone: Zone) {
        viewModelScope.launch { followedRepo.toggle(zone) }
    }

    /** 恢复默认 = 回到电竞预置集（整表替换关注集，发现页「我的关注」同步变化）。 */
    fun resetDefaults() {
        viewModelScope.launch {
            val categories = (_state.value as? HomeCustomizeUiState.Success)?.categories
                ?: runCatching { zoneRepo.getZoneList() }.getOrNull().orEmpty()
            followedRepo.replaceAll(HomeZoneDefaults.pick(categories))
            homeZonePrefs.markSeeded()
        }
    }
}
