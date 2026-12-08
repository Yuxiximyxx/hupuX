package com.hupux.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.androidx.compose.koinViewModel
import coil3.compose.AsyncImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.hupux.data.model.UserRecommendPost
import com.hupux.ui.components.HupuTopBar
import com.hupux.ui.components.LocalTopBarBackdrop
import com.hupux.ui.theme.*
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun UserRecommendListScreen(
    onPostClick: (tid: String) -> Unit,
    onBack: () -> Unit,
    vm: UserRecommendListViewModel = koinViewModel()
) {
    val state by vm.state.collectAsState()
    val listState = rememberLazyListState()
    val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp

    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= info.totalItemsCount - 3 && state.hasMore && !state.isLoading
        }
    }
    LaunchedEffect(shouldLoadMore) { if (shouldLoadMore) vm.load() }

    HazeScope {
    val topBackdrop = rememberLayerBackdrop()
    Box(Modifier.fillMaxSize().background(AppBg)) {
        CompositionLocalProvider(LocalTopBarBackdrop provides topBackdrop) {
            HupuTopBar(
                title = "我的推荐", onBack = onBack, hazed = true,
                modifier = Modifier.zIndex(1f)
            )
        }
        // 内容滚到顶栏下面。hazeSource 挂在这一层（顶栏的兄弟）而不是外层 Box：
        // Haze 不允许 haze 与 hazeChild 互为祖先后代，挂外层会直接崩；同一层
        // 同时录进 Kyant LayerBackdrop 供顶栏圆钮采样（钮在录制层之外，§6.2）
        Box(Modifier.fillMaxSize().hazeSource().layerBackdrop(topBackdrop)) {

        when {
            state.isLoading && state.items.isEmpty() ->
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator()
                }
            state.error != null && state.items.isEmpty() ->
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error!!, color = HupuRed)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = vm::refresh,
                            modifier = Modifier.height(48.dp),
                            cornerRadius = 24.dp,
                            colors = ButtonDefaults.buttonColors(
                                color = AccentColor,
                                contentColor = MiuixTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text("重试", fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onPrimary)
                        }
                    }
                }
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp + hupuTopBarHeight, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.items, key = { it.tid }) { post ->
                    RecommendCard(post, onClick = { onPostClick(post.tid.toString()) })
                }
                if (state.isLoading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), size = 24.dp)
                        }
                    }
                }
                if (!state.hasMore && state.items.isNotEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) {
                            Text("没有更多了", fontSize = 12.sp, color = TextTertiary)
                        }
                    }
                }
            }
        }
        }
    }
    }
}

@Composable
private fun RecommendCard(post: UserRecommendPost, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        onClick = onClick
    ) {
        // 专区标签行
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (post.topicLogo.isNotEmpty()) {
                AsyncImage(
                    model = post.topicLogo,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(18.dp).clip(RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                post.topicName.ifEmpty { post.forumName },
                fontSize = 11.sp, color = TextTertiary
            )
            Spacer(Modifier.weight(1f))
            Text(post.nickname, fontSize = 11.sp, color = TextTertiary)
        }
        Spacer(Modifier.height(8.dp))
        Text(post.title, fontSize = 15.sp, lineHeight = 22.sp,
            maxLines = 3, overflow = TextOverflow.Ellipsis, color = TextPrimary)
        if (post.summary.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(post.summary, fontSize = 13.sp, color = TextSecondary,
                maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(TagBg)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("推荐 ${post.recommendNum}", fontSize = 11.sp, color = HupuRed,
                    fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.width(10.dp))
            Text("💬 ${post.replies}", fontSize = 12.sp, color = TextTertiary)
            Spacer(Modifier.width(10.dp))
            Text("🔥 ${post.lights}", fontSize = 12.sp, color = TextTertiary)
        }
    }
}
