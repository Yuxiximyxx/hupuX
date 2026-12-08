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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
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
import com.hupux.ui.components.TopBarGlassButton
import com.hupux.ui.theme.*
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onPostClick: (String) -> Unit,
    onTopicClick: (Long, String) -> Unit = { _, _ -> },
    onSearchClick: () -> Unit = {},
    onCustomizeClick: () -> Unit = {},
    scrollToTopTrigger: Int = 0,
    vm: HomeViewModel = koinViewModel()
) {
    val state         by vm.state.collectAsState()

    val recommendListState = rememberLazyListState()
    val hotListState       = rememberLazyListState()
    // 每个专区标签一份列表状态，切走再切回不丢滚动位置
    val zoneListStates = remember { mutableStateMapOf<Int, LazyListState>() }
    fun zoneListState(topicId: Int): LazyListState =
        zoneListStates.getOrPut(topicId) { LazyListState() }

    val currentListState: LazyListState = when {
        state.selectedTab == 0 -> recommendListState
        state.selectedTab == 1 -> hotListState
        else -> state.selectedZone?.let { zoneListState(it.topicId) } ?: recommendListState
    }

    // 当前 tab 对应的列表滚动到顶附近时才显示 header
    val headerVisible by remember(currentListState) {
        derivedStateOf {
            currentListState.firstVisibleItemIndex == 0 &&
                currentListState.firstVisibleItemScrollOffset < 150
        }
    }

    // 触发器递增时滚到当前分页面顶部
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            currentListState.animateScrollToItem(0)
        }
    }

    HazeScope {
    Box(Modifier.fillMaxSize().background(AppBg)) {
    Column(Modifier.fillMaxSize()) {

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
                        Text("虎扑X", fontSize = 24.sp, fontWeight = FontWeight.Bold,
                            color = TextPrimary)
                        Spacer(Modifier.weight(1f))
                        // 设置入口已移至「我的」页（v1.8.25），首页只留搜索
                        TopBarGlassButton(
                            icon = Icons.Outlined.Search,
                            contentDescription = "搜索",
                            onClick = onSearchClick
                        )
                    }

                    // Banner
                    if (state.bannerPosts.isNotEmpty()) {
                        NewsBanner(state.bannerPosts, onPostClick)
                    } else if (state.isLoading) {
                        Box(Modifier.fillMaxWidth().height(220.dp)
                            .background(BgGray))
                    }

                    // 标签行：推荐/热榜固定，其后是用户所选专区，末尾编辑入口
                    HomeTabRow(
                        zoneNames        = state.zoneTabs.map { it.topicName },
                        selectedIndex    = state.selectedTab,
                        onSelect         = vm::selectTab,
                        onCustomizeClick = onCustomizeClick
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        }

        // ── Feed ─────────────────────────────────────────────────
        Box(Modifier.fillMaxSize().hazeSource()) {
            when {
                state.selectedTab == 0 && state.isLoading -> CircularProgressIndicator(
                    Modifier.align(Alignment.Center))
                state.selectedTab == 0 && state.error != null -> Column(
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
                else -> {
                    val zone = state.selectedZone
                    if (zone == null) {
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    } else {
                        ZoneFeedList(
                            feed       = state.zoneFeeds[zone.topicId],
                            listState  = zoneListState(zone.topicId),
                            onLoadMore = { vm.loadMoreZone(zone.topicId) },
                            onRetry    = { vm.retryZoneFeed(zone.topicId) },
                            onPostClick = onPostClick
                        )
                    }
                }
            }
        }
    }
    // Header 折叠后列表滚到状态栏之下：补全局渐进模糊带
    // （规范 §6.6，带高 = 状态栏 + 标题区，与各子页同一实现）
    if (!headerVisible) {
        Box(Modifier.fillMaxWidth().height(hupuTopBarHeight).hazeBar())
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
                        Box(Modifier.background(HupuRed, RoundedCornerShape(999.dp))) {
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

// ─── Tab row ──────────────────────────────────────────────────────────────
// 「推荐」「热榜」固定保留，其后是用户所选专区（来自关注集），末尾是自定义入口。
// 标签数量不定，整行横向滚动；选中标签自动滚进可见区。

@Composable
private fun HomeTabRow(
    zoneNames: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onCustomizeClick: () -> Unit
) {
    val labels = listOf("推荐", "热榜") + zoneNames
    val rowState = rememberLazyListState()
    LaunchedEffect(selectedIndex) {
        if (selectedIndex in labels.indices) rowState.animateScrollToItem(selectedIndex)
    }
    LazyRow(
        state = rowState,
        // 首个标签文字落在 16dp 内容边距线上（4 + 标签内边距 12）
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(labels, key = { i, label -> "$i-$label" }) { i, label ->
            HomeTabItem(label = label, selected = i == selectedIndex) { onSelect(i) }
        }
        item {
            // 自定义入口：标签行末尾的胶囊小钮，进专区勾选页
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(BgGray)
                    .clickable(onClick = onCustomizeClick)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Icon(
                    Icons.Outlined.Tune,
                    contentDescription = "自定义首页",
                    tint = TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("编辑", fontSize = 13.sp, color = TextSecondary)
            }
        }
    }
}

/** 下划线式 Tab：不用大面积色块胶囊，选中态靠强调色文字 + 3dp 指示条 */
@Composable
private fun HomeTabItem(label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            fontSize   = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color      = if (selected) AccentColor else TextSecondary,
            maxLines   = 1
        )
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .width(20.dp)
                .height(3.dp)
                .background(
                    if (selected) AccentColor else Color.Transparent,
                    RoundedCornerShape(2.dp)
                )
        )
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

// ─── Zone feed（专区标签的帖流，分页/空态与专区详情页同口径）─────────────────

@Composable
private fun ZoneFeedList(
    feed: ZoneFeedState?,
    listState: LazyListState,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onPostClick: (String) -> Unit
) {
    when {
        feed == null || feed.isLoading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator()
        }
        feed.error != null -> Column(
            Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally
        ) {
            Text(feed.error, color = HupuRed)
            Spacer(Modifier.height(12.dp))
            PillButton("重试", onClick = onRetry)
        }
        feed.posts.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            Text("暂无帖子", fontSize = 14.sp, color = TextTertiary)
        }
        else -> LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = 12.dp, bottom = LocalBottomBarHeight.current
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(feed.posts, key = { _, post -> post.tid }) { index, post ->
                if (index == feed.posts.size - 3 && feed.nextCursor != null)
                    LaunchedEffect(feed.nextCursor) { onLoadMore() }
                PostCard(post = post, onClick = { onPostClick(post.tid) })
            }
            if (feed.isLoadingMore) {
                item {
                    Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) {
                        CircularProgressIndicator(size = 24.dp)
                    }
                }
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
