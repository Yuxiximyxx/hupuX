package com.hupux.ui.navigation

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay
import com.hupux.ui.components.dock.FloatingDockTab
import com.hupux.ui.components.dock.FloatingGlassBar
import com.hupux.ui.profile.UserFavoriteListScreen
import com.hupux.ui.home.HomeCustomizeScreen
import com.hupux.ui.home.HomeScreen
import com.hupux.ui.post.PostDetailScreen
import com.hupux.ui.profile.LoginWebViewScreen
import com.hupux.ui.profile.MessageScreen
import com.hupux.ui.profile.NewPostScreen
import com.hupux.ui.profile.ProfileScreen
import com.hupux.ui.profile.UserRecommendListScreen
import com.hupux.ui.profile.UserReplyListScreen
import com.hupux.ui.profile.UserSpaceScreen
import com.hupux.ui.profile.UserThreadListScreen
import com.hupux.ui.score.ScoreDetailScreen
import com.hupux.ui.score.ScoreItemScreen
import com.hupux.ui.score.ScoreScreen
import com.hupux.ui.search.SearchScreen
import com.hupux.ui.settings.SettingsScreen
import com.hupux.ui.theme.*
import com.hupux.ui.topic.TopicDetailScreen
import com.hupux.ui.zone.ZoneDetailScreen
import com.hupux.ui.zone.ZoneListScreen
import top.yukonga.miuix.kmp.basic.Scaffold

private data class NavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

// 搜索移到首页/发现页顶部入口，本地收藏已移除（帖子收藏走虎扑账号，在「我的」里）
private val navItems = listOf(
    NavItem("home",      "首页", Icons.Filled.Home,       Icons.Outlined.Home),
    NavItem("zone_list", "发现", Icons.Filled.GridView,   Icons.Outlined.GridView),
    NavItem("score",     "评分", Icons.Filled.Star,       Icons.Outlined.StarBorder),
    NavItem("profile",   "我的", Icons.Filled.Person,     Icons.Outlined.Person)
)

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val backStack     by navController.currentBackStackEntryAsState()
    val currentRoute  = backStack?.destination?.route
    val showBottomBar = navItems.any { it.route == currentRoute }
    val selectedIndex = navItems.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

    // 双击同一 tab 时递增，触发对应页面滚到顶部
    var homeScrollTrigger by remember { mutableStateOf(0) }
    var zoneScrollTrigger by remember { mutableStateOf(0) }
    var scoreScrollTrigger by remember { mutableStateOf(0) }

    // 二次返回退出
    val context = LocalContext.current
    var backPressedOnce by remember { mutableStateOf(false) }

    BackHandler(enabled = showBottomBar) {
        if (backPressedOnce) {
            (context as? Activity)?.finish()
        } else {
            backPressedOnce = true
            Toast.makeText(context, "再按一次退出应用", Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(backPressedOnce) {
        if (backPressedOnce) {
            delay(2000)
            backPressedOnce = false
        }
    }

    // 悬浮底栏的采样源（Kyant LayerBackdrop）：只录页面内容这一层，
    // 底栏本身在录制层之外，采样不含任何玻璃层（规范 §6.2 红线）。
    val barBackdrop = rememberLayerBackdrop()
    // 有底栏时内容底部留白 = 导航 inset + 112dp（栏高 68 + 距底 16 + 呼吸 28，规范 §3）
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dockBottomInset = if (showBottomBar) navBottom + 112.dp else 0.dp

    CompositionLocalProvider(
        LocalBottomBarHeight provides dockBottomInset
    ) {
    Scaffold(
        containerColor = AppBg,
        contentWindowInsets = WindowInsets(0)
    ) { _ ->
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(barBackdrop)
            ) {
        NavHost(
            navController    = navController,
            startDestination = "home",
            // 刻意不吃 innerPadding 的底部：内容铺满、滚到底栏下面去，
            // 底部留白改由各列表用 LocalBottomBarHeight 自己补
            modifier         = Modifier.fillMaxSize()
        ) {
            composable("home") {
                HomeScreen(
                    onPostClick        = { tid -> navController.navigate("post/$tid") },
                    onTopicClick       = { tagId, name ->
                        navController.navigate("topic/$tagId/${java.net.URLEncoder.encode(name, "UTF-8")}")
                    },
                    onSearchClick      = { navController.navigate("search") },
                    onCustomizeClick   = { navController.navigate("home_customize") },
                    scrollToTopTrigger = homeScrollTrigger
                )
            }
            composable("home_customize") {
                HomeCustomizeScreen(onBack = { navController.popBackStack() })
            }
            composable("zone_list") {
                ZoneListScreen(
                    onZoneClick        = { id, name -> navController.navigate("zone/$id/$name") },
                    onSearchClick      = { navController.navigate("search") },
                    scrollToTopTrigger = zoneScrollTrigger
                )
            }
            composable("score") {
                ScoreScreen(
                    onMatchClick = { bizType, bizNo ->
                        navController.navigate("score_detail/$bizType/$bizNo")
                    },
                    scrollToTopTrigger = scoreScrollTrigger
                )
            }
            composable(
                "score_detail/{bizType}/{bizNo}",
                arguments = listOf(
                    navArgument("bizType") { type = NavType.StringType },
                    navArgument("bizNo")   { type = NavType.StringType }
                )
            ) { entry ->
                ScoreDetailScreen(
                    bizType = entry.arguments?.getString("bizType") ?: "",
                    bizNo   = entry.arguments?.getString("bizNo") ?: "",
                    onItemClick = { t, n -> navController.navigate("score_item/$t/$n") },
                    onBack  = { navController.popBackStack() }
                )
            }
            composable(
                "score_item/{bizType}/{bizNo}",
                arguments = listOf(
                    navArgument("bizType") { type = NavType.StringType },
                    navArgument("bizNo")   { type = NavType.StringType }
                )
            ) { entry ->
                ScoreItemScreen(
                    bizType = entry.arguments?.getString("bizType") ?: "",
                    bizNo   = entry.arguments?.getString("bizNo") ?: "",
                    onBack  = { navController.popBackStack() }
                )
            }
            composable("search") {
                SearchScreen(
                    onPostClick = { tid -> navController.navigate("post/$tid") },
                    onBack      = { navController.popBackStack() }
                )
            }
            composable("profile") {
                ProfileScreen(
                    onNavigateToLogin  = { navController.navigate("login_webview") },
                    onPostsClick       = { uid -> navController.navigate("user_posts/$uid") },
                    onThreadsClick     = { uid -> navController.navigate("user_threads/$uid") },
                    onRecommendClick   = { uid -> navController.navigate("user_recommend/$uid") },
                    onZoneClick        = { id, name -> navController.navigate("zone/$id/${java.net.URLEncoder.encode(name, "UTF-8")}") },
                    onMessagesClick    = { navController.navigate("messages") },
                    onFavoritesClick   = { navController.navigate("user_favorites") },
                    onSettingsClick    = { navController.navigate("settings") }
                )
            }
            composable("user_favorites") {
                UserFavoriteListScreen(
                    onPostClick = { tid -> navController.navigate("post/$tid") },
                    onBack      = { navController.popBackStack() }
                )
            }
            composable("messages") {
                MessageScreen(
                    onPostClick = { tid -> navController.navigate("post/$tid") },
                    onBack      = { navController.popBackStack() }
                )
            }
            composable(
                "user_posts/{uid}",
                arguments = listOf(navArgument("uid") { type = NavType.StringType })
            ) {
                UserReplyListScreen(
                    onPostClick = { tid -> navController.navigate("post/$tid") },
                    onBack      = { navController.popBackStack() }
                )
            }
            composable(
                "user_threads/{uid}",
                arguments = listOf(navArgument("uid") { type = NavType.StringType })
            ) {
                UserThreadListScreen(
                    onPostClick = { tid -> navController.navigate("post/$tid") },
                    onBack      = { navController.popBackStack() }
                )
            }
            composable(
                "user_recommend/{uid}",
                arguments = listOf(navArgument("uid") { type = NavType.StringType })
            ) {
                UserRecommendListScreen(
                    onPostClick = { tid -> navController.navigate("post/$tid") },
                    onBack      = { navController.popBackStack() }
                )
            }
            composable(
                "user_space/{uid}",
                arguments = listOf(navArgument("uid") { type = NavType.StringType })
            ) {
                UserSpaceScreen(
                    onPostClick = { tid -> navController.navigate("post/$tid") },
                    onBack      = { navController.popBackStack() }
                )
            }
            composable("settings") {
                SettingsScreen(onBack = { navController.popBackStack() })
            }
            composable("login_webview") {
                LoginWebViewScreen(
                    onLoginSuccess = { navController.popBackStack() },
                    onBack         = { navController.popBackStack() }
                )
            }
            composable(
                "new_post/{topicId}/{zoneName}",
                arguments = listOf(
                    navArgument("topicId")  { type = NavType.IntType },
                    navArgument("zoneName") { type = NavType.StringType }
                )
            ) { back ->
                NewPostScreen(
                    topicId       = back.arguments!!.getInt("topicId"),
                    zoneName      = java.net.URLDecoder.decode(
                        back.arguments!!.getString("zoneName") ?: "", "UTF-8"
                    ),
                    onBack        = { navController.popBackStack() },
                    onPostSuccess = { navController.popBackStack() }
                )
            }
            composable(
                "zone/{topicId}/{topicName}",
                arguments = listOf(
                    navArgument("topicId")   { type = NavType.IntType },
                    navArgument("topicName") { type = NavType.StringType }
                )
            ) { back ->
                val topicId   = back.arguments!!.getInt("topicId")
                val topicName = back.arguments!!.getString("topicName") ?: ""
                ZoneDetailScreen(
                    topicId        = topicId,
                    topicName      = topicName,
                    onPostClick    = { tid -> navController.navigate("post/$tid") },
                    onBack         = { navController.popBackStack() },
                    onNewPostClick = {
                        navController.navigate(
                            "new_post/$topicId/${java.net.URLEncoder.encode(topicName, "UTF-8")}"
                        )
                    }
                )
            }
            composable(
                "topic/{tagId}/{tagName}",
                arguments = listOf(
                    navArgument("tagId")   { type = NavType.LongType },
                    navArgument("tagName") { type = NavType.StringType }
                )
            ) { back ->
                val tagId   = back.arguments!!.getLong("tagId")
                val tagName = java.net.URLDecoder.decode(
                    back.arguments!!.getString("tagName") ?: "", "UTF-8")
                TopicDetailScreen(
                    tagId       = tagId,
                    tagName     = tagName,
                    onPostClick = { tid -> navController.navigate("post/$tid") },
                    onBack      = { navController.popBackStack() }
                )
            }
            composable(
                "post/{tid}",
                arguments = listOf(navArgument("tid") { type = NavType.StringType })
            ) { back ->
                PostDetailScreen(
                    tid        = back.arguments!!.getString("tid") ?: "",
                    onBack     = { navController.popBackStack() },
                    onOpenUser = { puid -> navController.navigate("user_space/$puid") }
                )
            }
        }

            }
            if (showBottomBar) {
                FloatingGlassBar(
                    backdrop = barBackdrop,
                    items = navItems.map {
                        FloatingDockTab(icon = it.unselectedIcon, iconSelected = it.selectedIcon, label = it.label)
                    },
                    selectedIndex = selectedIndex,
                    onSelect = { index ->
                        val item = navItems[index]
                        if (currentRoute == item.route) {
                            // 已在此 tab：触发滚顶
                            when (item.route) {
                                "home"      -> homeScrollTrigger++
                                "zone_list" -> zoneScrollTrigger++
                                "score"     -> scoreScrollTrigger++
                            }
                        } else {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState    = true
                            }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                )
            }
        }
    }
    }
}
