package com.hupux.ui.zone

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.androidx.compose.koinViewModel
import coil3.compose.AsyncImage
import com.hupux.data.model.Post
import com.hupux.ui.components.TopBarGlassButton
import com.hupux.ui.home.PillButton
import com.hupux.ui.theme.*
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ZoneDetailScreen(
    topicId: Int, topicName: String,
    onPostClick: (String) -> Unit, onBack: () -> Unit,
    onNewPostClick: () -> Unit = {},
    vm: ZoneDetailViewModel = koinViewModel()
) {
    LaunchedEffect(topicId) { vm.init(topicId) }
    val state by vm.state.collectAsState()
    val selectedSort = state.selectedTab

    val onHeader = TextPrimary   // 顶栏不再取专区主色，文字统一用主文字色
    // 页底留白（无悬浮底栏）= 导航 inset + 24dp（规范 §2）
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {
    HazeTopBarScaffold(
        modifier = Modifier.background(AppBg),
        topBar = { barModifier ->
        // ── Header：渐进模糊带 + 玻璃返回钮，专区信息与排序标签随顶栏一体 ──
        Box(barModifier.hazeBar().statusBarsPadding()) {
            Column {
                // Back bar
                Row(
                    Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TopBarGlassButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        onClick = onBack
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(state.zoneDetail?.name ?: topicName, fontSize = 17.sp,
                        fontWeight = FontWeight.Bold, color = onHeader,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // Zone info
                state.zoneDetail?.let { zone ->
                    Row(
                        Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(model = zone.logo, contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(52.dp).clip(CircleShape)
                                .background(BgGray))
                        Spacer(Modifier.width(14.dp))
                        Column {
                            if (zone.desc.isNotEmpty())
                                Text(zone.desc, fontSize = 12.sp, color = onHeader.copy(0.75f),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Row {
                                Text("帖子 ${zone.allThreadNum}", fontSize = 11.sp, color = onHeader.copy(0.7f))
                                Spacer(Modifier.width(16.dp))
                                Text("成员 ${zone.followedUserNum}", fontSize = 11.sp, color = onHeader.copy(0.7f))
                            }
                        }
                    }
                }
                // Sort tabs：下划线式同款的胶囊变体——选中态走主题强调色
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("最新回复", "最新发布", "精华").forEachIndexed { i, label ->
                        val sel = i == selectedSort
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(40.dp)
                                .defaultMinSize(minWidth = 64.dp)
                                .background(
                                    if (sel) AccentColor else BgGray,
                                    RoundedCornerShape(20.dp))
                                .clickable { vm.selectTab(i) }
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                                color = if (sel) Color.White else TextSecondary)
                        }
                    }
                }
            }
        }
        }
    ) { topPadding ->
        // ── Post list ─────────────────────────────────────────────
        Box(Modifier.fillMaxSize()) {
            when {
                state.showLoading -> CircularProgressIndicator(
                    Modifier.align(Alignment.Center))
                state.shownError != null -> Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(state.shownError!!, color = HupuRed)
                    Spacer(Modifier.height(12.dp))
                    PillButton("重试", onClick = vm::load)
                }
                else -> LazyColumn(Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp,
                        top = topPadding + 8.dp, bottom = navBottom + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(state.posts, key = { _, post -> post.tid }) { index, post ->
                        if (index == state.posts.size - 3 && state.nextCursor != null)
                            LaunchedEffect(state.nextCursor) { vm.loadMore() }
                        ZonePostCard(post = post, onClick = { onPostClick(post.tid) })
                    }
                    if (state.isLoadingMore) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) {
                                CircularProgressIndicator(size = 24.dp)
                            }
                        }
                    }
                }
            }
        }
    }
    if (state.isLoggedIn) {
        FloatingActionButton(
            onClick          = onNewPostClick,
            modifier         = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 16.dp)
        ) {
            Icon(Icons.Filled.Edit, contentDescription = "发帖",
                tint = MiuixTheme.colorScheme.onPrimary)
        }
    }
    }
}

@Composable
private fun ZonePostCard(post: Post, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        onClick = onClick
    ) {
        // Author row
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(AppBg),
                contentAlignment = Alignment.Center
            ) {
                Text(post.username.firstOrNull()?.toString() ?: "?",
                    fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(7.dp))
            Text(post.username, fontSize = 12.sp, color = TextSecondary,
                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(post.time, fontSize = 11.sp, color = TextTertiary)
        }
        Spacer(Modifier.height(8.dp))
        Text(post.title, fontSize = 15.sp, lineHeight = 22.sp,
            color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (post.isVideo) TagChip("视频")
            if (post.isVote)  { Spacer(Modifier.width(4.dp)); TagChip("投票") }
            Text("💬 ${post.replies}", fontSize = 12.sp, color = TextTertiary)
            Spacer(Modifier.width(10.dp))
            // 「最新发布」来自桌面版，只有亮数没有推荐数
            if (post.lights > 0 && post.recommendNum == 0)
                Text("🔥 ${post.lights}", fontSize = 12.sp, color = TextTertiary)
            else
                Text("👍 ${post.recommendNum}", fontSize = 12.sp, color = TextTertiary)
        }
    }
}

@Composable
private fun TagChip(label: String) {
    Box(Modifier.background(BgGray, RoundedCornerShape(999.dp))) {
        Text(label, fontSize = 10.sp, color = TextTertiary,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
    }
    Spacer(Modifier.width(6.dp))
}
