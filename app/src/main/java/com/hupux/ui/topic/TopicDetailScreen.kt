package com.hupux.ui.topic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.hupux.data.model.Post
import com.hupux.ui.components.TopBarGlassButton
import com.hupux.ui.home.PillButton
import com.hupux.ui.theme.*
import org.koin.androidx.compose.koinViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun TopicDetailScreen(
    tagId: Long,
    tagName: String,
    onPostClick: (String) -> Unit,
    onBack: () -> Unit,
    vm: TopicDetailViewModel = koinViewModel()
) {
    LaunchedEffect(tagId) { vm.init(tagId) }
    val state by vm.state.collectAsState()

    val onHeader = TextPrimary   // 顶栏不再取话题主色，文字统一用主文字色
    // 页底留白（无悬浮底栏）= 导航 inset + 24dp（规范 §2）
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    HazeTopBarScaffold(
        modifier = Modifier.background(AppBg),
        topBar = { barModifier ->
        // ── Header：渐进模糊带 + 玻璃返回钮 ──────────────────────
        Box(barModifier.hazeBar().statusBarsPadding()) {
            Column {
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
                    Text(state.info?.name?.takeIf { it.isNotBlank() } ?: tagName,
                        fontSize = 17.sp, fontWeight = FontWeight.Bold, color = onHeader,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(
                    Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val banner = state.info?.banner
                    if (!banner.isNullOrBlank()) {
                        AsyncImage(model = banner, contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(52.dp).clip(CircleShape)
                                .background(BgGray))
                        Spacer(Modifier.width(14.dp))
                    }
                    Column {
                        Text("🔥 热榜话题", fontSize = 12.sp, color = onHeader.copy(0.85f))
                        Spacer(Modifier.height(4.dp))
                        Row {
                            state.info?.let { info ->
                                if (info.threadNum > 0)
                                    Text("帖子 ${info.threadNum}", fontSize = 11.sp, color = onHeader.copy(0.7f))
                                if (info.followNum > 0) {
                                    Spacer(Modifier.width(16.dp))
                                    Text("关注 ${info.followNum}", fontSize = 11.sp, color = onHeader.copy(0.7f))
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    ) { topPadding ->
        // ── Thread list ───────────────────────────────────────────
        Box(Modifier.fillMaxSize()) {
            when {
                state.isLoading -> CircularProgressIndicator(
                    Modifier.align(Alignment.Center))
                state.error != null -> Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(state.error!!, color = HupuRed)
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
                        if (index == state.posts.size - 3 && state.nextPage != null)
                            LaunchedEffect(state.nextPage) { vm.loadMore() }
                        TopicPostCard(post = post, onClick = { onPostClick(post.tid) })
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
}

@Composable
private fun TopicPostCard(post: Post, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (post.username.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(post.username, fontSize = 12.sp, color = TextSecondary,
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (post.time.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            Text(post.time, fontSize = 11.sp, color = TextTertiary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Text(post.title, fontSize = 15.sp, lineHeight = 22.sp,
                    color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (post.isVideo) {
                        Box(Modifier.background(BgGray, RoundedCornerShape(999.dp))) {
                            Text("视频", fontSize = 10.sp, color = TextTertiary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("💬 ${post.replies}", fontSize = 12.sp, color = TextTertiary)
                    Spacer(Modifier.width(10.dp))
                    Text("👍 ${post.recommendNum}", fontSize = 12.sp, color = TextTertiary)
                }
            }
            post.images.firstOrNull()?.let { img ->
                Spacer(Modifier.width(12.dp))
                AsyncImage(model = img, contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(80.dp).clip(RoundedCornerShape(10.dp)))
            }
        }
    }
}
