package com.hupux.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.androidx.compose.koinViewModel
import coil3.compose.AsyncImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.hupux.data.model.UserThread
import com.hupux.ui.components.HupuTopBar
import com.hupux.ui.components.LocalTopBarBackdrop
import com.hupux.ui.theme.*
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun UserThreadListScreen(
    onPostClick: (tid: String) -> Unit,
    onBack: () -> Unit,
    vm: UserThreadListViewModel = koinViewModel()
) {
    HazeScope {
    val topBackdrop = rememberLayerBackdrop()
    Box(Modifier.fillMaxSize().background(AppBg)) {
        // 内容滚到顶栏下面，顶部留白由列表的 contentPadding 补。
        // hazeSource 挂在内容上（顶栏的兄弟）：Haze 不允许 haze 与 hazeChild
        // 互为祖先后代，挂到外层 Box 上会直接崩；同一层同时录进 Kyant
        // LayerBackdrop 供顶栏圆钮采样（钮在录制层之外，§6.2）
        UserThreadListBody(
            vm, onPostClick,
            Modifier.fillMaxSize().hazeSource().layerBackdrop(topBackdrop),
            contentTopPadding = hupuTopBarHeight
        )
        CompositionLocalProvider(LocalTopBarBackdrop provides topBackdrop) {
            HupuTopBar(
                title = "我的发帖", onBack = onBack, hazed = true,
                modifier = Modifier.zIndex(1f)
            )
        }
    }
    }
}

/** 发帖列表主体（无顶栏），供「我的发帖」和「用户主页」pill 切换复用 */
@Composable
fun UserThreadListBody(
    vm: UserThreadListViewModel,
    onPostClick: (tid: String) -> Unit,
    modifier: Modifier = Modifier,
    /** 顶栏浮在内容之上时由调用方传入，用来补列表顶部留白；嵌在别处时为 0 */
    contentTopPadding: Dp = 0.dp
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

    Box(modifier.fillMaxWidth()) {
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
                contentPadding = PaddingValues(top = 12.dp + contentTopPadding, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.items, key = { it.tid }) { thread ->
                    ThreadCard(thread, onClick = { onPostClick(thread.tid.toString()) })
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

@Composable
private fun ThreadCard(thread: UserThread, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        onClick = onClick
    ) {
        // 专区标签行
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (thread.topicLogo.isNotEmpty()) {
                AsyncImage(
                    model = thread.topicLogo,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(16.dp).clip(CircleShape)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                thread.topicName.ifEmpty { thread.forumName },
                fontSize = 11.sp, color = TextTertiary,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(thread.createTime.toDateStr(), fontSize = 11.sp, color = TextTertiary)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            thread.title,
            fontSize = 15.sp, fontWeight = FontWeight.Medium,
            color = TextPrimary, lineHeight = 22.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        if (thread.summary.isNotEmpty() && thread.summary != thread.title) {
            Spacer(Modifier.height(4.dp))
            Text(
                thread.summary,
                fontSize = 13.sp, color = TextSecondary, lineHeight = 20.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("💬 ${thread.replies}", fontSize = 12.sp, color = TextTertiary)
            Spacer(Modifier.width(12.dp))
            if (thread.lights > 0) {
                Text("🔥 ${thread.lights}", fontSize = 12.sp, color = TextTertiary)
                Spacer(Modifier.width(12.dp))
            }
            if (thread.recommendNum > 0) {
                Text("👍 ${thread.recommendNum}", fontSize = 12.sp, color = TextTertiary)
            }
        }
    }
}

private fun Long.toDateStr(): String = try {
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(this * 1000))
} catch (_: Exception) { "" }
