package com.hupux.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.androidx.compose.koinViewModel
import coil3.compose.AsyncImage
import com.hupux.data.model.HotItem
import com.hupux.data.model.Post
import com.hupux.ui.components.GlassIconButton
import com.hupux.ui.theme.*
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onPostClick: (String) -> Unit,
    onTopicClick: (Long, String) -> Unit = { _, _ -> },
    onSettingsClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    scrollToTopTrigger: Int = 0,
    vm: HomeViewModel = koinViewModel()
) {
    val state         by vm.state.collectAsState()

    val recommendListState = rememberLazyListState()
    val hotListState       = rememberLazyListState()

    // 当前 tab 对应的列表滚动到顶附近时才显示 header
    val headerVisible by remember {
        derivedStateOf {
            val listState = if (state.selectedTab == 0) recommendListState else hotListState
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 150
        }
    }

    // 触发器递增时滚到当前分页面顶部
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            if (state.selectedTab == 0) recommendListState.animateScrollToItem(0)
            else hotListState.animateScrollToItem(0)
        }
    }

    Column(Modifier.fillMaxSize().background(AppBg)) {

        // ── Header：大标题直接落在页面底色上，右侧玻璃圆钮 ───────
        AnimatedVisibility(
            visible = headerVisible,
            enter = expandVertically(animationSpec = tween(700)),
            exit  = shrinkVertically(animationSpec = tween(700))
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Column {
                    // Logo row
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("虎扑X", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary)
                        Spacer(Modifier.weight(1f))
                        GlassIconButton(
                            icon = Icons.Outlined.Search,
                            contentDescription = "搜索",
                            onClick = onSearchClick
                        )
                        Spacer(Modifier.width(8.dp))
                        GlassIconButton(
                            icon = Icons.Outlined.Settings,
                            contentDescription = "设置",
                            onClick = onSettingsClick
                        )
                    }

                    // Banner
                    if (state.bannerPosts.isNotEmpty()) {
                        NewsBanner(state.bannerPosts, onPostClick)
                    } else if (state.isLoading) {
                        Box(Modifier.fillMaxWidth().height(220.dp)
                            .background(BgGray))
                    }

                    // Plastic tabs
                    PlasticTabRow(state.selectedTab, vm::selectTab)
                    Spacer(Modifier.height(12.dp))
                }
            }
        }

        // ── Feed ─────────────────────────────────────────────────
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
                    PillButton("重试", onClick = vm::loadRecommend)
                }
                state.selectedTab == 0 -> LazyColumn(
                    state = recommendListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp,
                        top = 12.dp, bottom = LocalBottomBarHeight.current
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.recommendPosts, key = { it.tid }) { post ->
                        PostCard(post = post, onClick = { onPostClick(post.tid) })
                    }
                }
                state.selectedTab == 1 -> HotFeed(
                    items       = state.hotItems,
                    isLoading   = state.isLoadingHot,
                    error       = state.hotError,
                    onRetry     = vm::loadHot,
                    onTopicClick = onTopicClick,
                    listState   = hotListState
                )
            }
        }
    }
}

// ─── Banner ───────────────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NewsBanner(posts: List<Post>, onPostClick: (String) -> Unit) {
    val pagerState = rememberPagerState { posts.size }
    LaunchedEffect(pagerState) {
        while (true) {
            delay(3500)
            pagerState.animateScrollToPage(
                (pagerState.currentPage + 1) % posts.size, animationSpec = tween(600))
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val post = posts[page]
            Box(Modifier.fillMaxSize().clickable { onPostClick(post.tid) }) {
                AsyncImage(model = post.images.firstOrNull(), contentDescription = null,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0f to Color.Transparent, 0.5f to Color.Transparent,
                        1f to Color.Black.copy(0.7f))))
                Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                    if (post.label.isNotEmpty()) {
                        Box(Modifier.background(HupuRed, RoundedCornerShape(4.dp))) {
                            Text(post.label, fontSize = 10.sp, color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(post.title, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        lineHeight = 19.sp)
                }
            }
        }
        // Dots
        Row(Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(posts.size) { i ->
                Box(Modifier
                    .size(if (pagerState.currentPage == i) 16.dp else 6.dp, 6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (pagerState.currentPage == i) Color.White
                    else Color.White.copy(0.4f)))
            }
        }
    }
    Spacer(Modifier.height(12.dp))
}

// ─── Plastic tab row ──────────────────────────────────────────────────────────

@Composable
private fun PlasticTabRow(selectedIndex: Int, onSelect: (Int) -> Unit) {
    val labels = listOf("推荐", "热榜")
    // 下划线式 Tab：不再用大面积色块胶囊，选中态靠强调色文字 + 3dp 指示条
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        labels.forEachIndexed { i, label ->
            val sel = i == selectedIndex
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(i) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    label,
                    fontSize   = 15.sp,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                    color      = if (sel) AccentColor else TextSecondary
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier
                        .width(20.dp)
                        .height(3.dp)
                        .background(
                            if (sel) AccentColor else Color.Transparent,
                            RoundedCornerShape(2.dp)
                        )
                )
            }
        }
    }
}

// ─── Hot feed（热榜话题）───────────────────────────────────────────────────────

@Composable
private fun HotFeed(
    items: List<HotItem>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onTopicClick: (Long, String) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    when {
        isLoading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator()
        }
        error != null -> Column(Modifier.fillMaxSize(), Arrangement.Center,
            Alignment.CenterHorizontally) {
            Text(error, color = HupuRed)
            Spacer(Modifier.height(12.dp))
            PillButton("重试", onClick = onRetry)
        }
        else -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = 12.dp, bottom = LocalBottomBarHeight.current
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.tagId }) { item ->
                HotItemCard(item, onClick = { onTopicClick(item.tagId, item.tagName) })
            }
        }
    }
}

@Composable
private fun HotItemCard(item: HotItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 排名徽标：前三名红色（热度语义强调，保留品牌红）
            val rankColor = if (item.rank <= 3) HupuRed else TextTertiary
            Text(
                item.rank.toString(),
                fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = rankColor,
                modifier = Modifier.width(32.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(item.tagName, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                    color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    lineHeight = 21.sp)
                if (item.heat > 0) {
                    Spacer(Modifier.height(6.dp))
                    Text("🔥 ${formatHeat(item.heat)}", fontSize = 12.sp, color = TextTertiary)
                }
            }
        }
    }
}

private fun formatHeat(heat: Long): String = when {
    heat >= 10000 -> "${heat / 10000}.${(heat % 10000) / 1000}万"
    else          -> heat.toString()
}

// ─── Card components ──────────────────────────────────────────────────────────

@Composable
fun PostCard(post: Post, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        onClick = onClick
    ) {
        when {
            post.images.size >= 3 -> ThreePicContent(post)
            post.images.size == 1 -> OnePicContent(post)
            else                  -> TextContent(post)
        }
        Spacer(Modifier.height(10.dp))
        PostStats(post)
    }
}

@Composable
private fun TextContent(post: Post) {
    Text(post.title, fontSize = 17.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp,
        maxLines = 3, overflow = TextOverflow.Ellipsis, color = TextPrimary)
}

@Composable
private fun OnePicContent(post: Post) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(post.title, fontSize = 17.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp,
            maxLines = 3, overflow = TextOverflow.Ellipsis,
            color = TextPrimary, modifier = Modifier.weight(1f))
        AsyncImage(model = post.images.first(), contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(112.dp).height(70.dp).clip(RoundedCornerShape(12.dp)))
    }
}

@Composable
private fun ThreePicContent(post: Post) {
    Column {
        Text(post.title, fontSize = 17.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            post.images.take(3).forEach { url ->
                AsyncImage(model = url, contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.weight(1f).aspectRatio(1.4f)
                        .clip(RoundedCornerShape(8.dp)))
            }
        }
    }
}

@Composable
private fun PostStats(post: Post) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (post.label.isNotEmpty()) {
            // 分类标签：浅红底 + 品牌红文字的轻量胶囊，不用深色实心块
            Box(Modifier.background(TagBg, RoundedCornerShape(999.dp))) {
                Text(post.label, fontSize = 12.sp, color = HupuRed,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
            }
            Spacer(Modifier.width(8.dp))
        }
        Text("💬 ${post.replies}", fontSize = 12.sp, color = TextTertiary)
        Spacer(Modifier.width(10.dp))
        // 热度用专门的高亮色，和普通互动数据拉开层级
        Text("🔥 ${post.lights}", fontSize = 12.sp, color = HotColor)
    }
}

@Composable
private fun FollowedPostCard(post: Post, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (post.label.isNotEmpty()) {
                Box(Modifier.background(TagBg, RoundedCornerShape(4.dp))) {
                    Text(post.label, fontSize = 11.sp, color = HupuRed,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                }
                Spacer(Modifier.width(6.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(post.time, fontSize = 11.sp, color = TextTertiary)
        }
        Spacer(Modifier.height(7.dp))
        Text(post.title, fontSize = 17.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Row {
            Text("💬 ${post.replies}", fontSize = 12.sp, color = TextTertiary)
            Spacer(Modifier.width(10.dp))
            Text("👍 ${post.recommendNum}", fontSize = 12.sp, color = TextTertiary)
        }
    }
}

// ─── Shared UI helpers ────────────────────────────────────────────────────────

/** 主按钮（MIUIX Button 主色胶囊：高 48dp、圆角 24dp）。签名不变，其他页面照旧引用。 */
@Composable
fun PillButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.height(48.dp),
        cornerRadius = 24.dp,
        minWidth = 120.dp,
        minHeight = 48.dp,
        colors = ButtonDefaults.buttonColorsPrimary(),
        insideMargin = PaddingValues(horizontal = 28.dp, vertical = 0.dp)
    ) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}
