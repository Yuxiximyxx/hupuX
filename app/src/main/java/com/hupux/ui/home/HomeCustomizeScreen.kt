package com.hupux.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.androidx.compose.koinViewModel
import coil3.compose.AsyncImage
import com.hupux.data.model.Zone
import com.hupux.ui.components.HupuTopBar
import com.hupux.ui.theme.*
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton

/**
 * 首页自定义：勾选哪些专区，首页标签行就出现哪些（「推荐」「热榜」固定保留）。
 * 选择数据与发现页「我的关注」共用 FollowedZonesRepository，增删实时同步、落盘保持。
 */
@Composable
fun HomeCustomizeScreen(
    onBack: () -> Unit,
    vm: HomeCustomizeViewModel = koinViewModel()
) {
    val state         by vm.state.collectAsState()
    val followedIds   by vm.followedIds.collectAsState()
    val followedCount by vm.followedCount.collectAsState()

    HazeTopBarScaffold(
        modifier = Modifier.background(AppBg),
        topBar = { barModifier ->
            HupuTopBar(title = "自定义首页", onBack = onBack, modifier = barModifier, hazed = true)
        }
    ) { topPadding ->
        Box(Modifier.fillMaxSize()) {
            when (val s = state) {
                is HomeCustomizeUiState.Loading -> CircularProgressIndicator(
                    Modifier.align(Alignment.Center))
                is HomeCustomizeUiState.Error -> Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(s.message, color = HupuRed)
                    Spacer(Modifier.height(12.dp))
                    PillButton("重试", onClick = vm::load)
                }
                is HomeCustomizeUiState.Success -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp,
                        top = topPadding + 12.dp,
                        bottom = LocalBottomBarHeight.current + 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // ── 已选摘要 + 恢复默认 ─────────────────────────────
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("已选 $followedCount 个专区",
                                        fontSize = 14.sp, color = TextPrimary)
                                    Text("与发现页「我的关注」是同一份，增删实时同步",
                                        fontSize = 12.sp, color = TextTertiary)
                                }
                                TextButton(
                                    text = "恢复默认",
                                    onClick = vm::resetDefaults,
                                    colors = ButtonDefaults.textButtonColors(textColor = AccentColor)
                                )
                            }
                        }
                    }

                    // ── 按分类全集勾选 ─────────────────────────────────
                    s.categories.forEach { cat ->
                        if (cat.zones.isEmpty()) return@forEach
                        item {
                            Column {
                                SmallTitle(
                                    text = cat.name,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                                )
                                Card(Modifier.fillMaxWidth()) {
                                    Column {
                                        cat.zones.forEach { zone ->
                                            ZoneToggleRow(
                                                zone     = zone,
                                                checked  = zone.topicId in followedIds,
                                                onToggle = { vm.toggle(zone) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 勾选行：整行可点、行高 ≥48dp（规范 §7），右侧 miuix Switch 显示状态。 */
@Composable
private fun ZoneToggleRow(zone: Zone, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = zone.topicLogo, contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(36.dp).clip(CircleShape).background(AppBg)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            zone.topicName, fontSize = 15.sp, fontWeight = FontWeight.Medium,
            color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}
