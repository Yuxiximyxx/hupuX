package com.hupux.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.hupux.ui.components.LocalTopBarBackdrop
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 全局共用的 [HazeState]：内容区挂 [hazeSource]，顶栏挂 [hazeBar]，两边靠它配对。
 *
 * 真正的实例由 [HazeScope] / [HazeTopBarScaffold] 提供；默认值只是兜底
 * （用 compositionLocalOf 而不是 staticCompositionLocalOf：Haze 靠它驱动重绘）。
 */
val LocalHazeState = compositionLocalOf { HazeState() }

/**
 * 底部悬浮栏给内容让出的总底部留白（导航 inset + 112dp，规范 §2/§3），
 * 由 `AppNavigation` 在根部提供。没有底栏的页面为 0。
 */
val LocalBottomBarHeight = compositionLocalOf { 0.dp }

/** 标记「这块内容是可被顶栏模糊采样的背景」。放在滚动列表 / 内容容器上。 */
@Composable
fun Modifier.hazeSource(): Modifier = hazeSource(LocalHazeState.current)

/**
 * 顶栏渐进模糊带（规范 §6.6）：模糊强度在带内自上而下 1→0 走完、带外为零，
 * 叠页面表面色 tint（α0.32）保文字可读；半径 24dp。带高就是顶栏自身高度
 * （状态栏 + 标题区），不另加衰减尾。渐进模糊带不是玻璃层，不计两层上限。
 *
 * ⚠️ API 32 以下拿不到 RenderEffect，Haze 退化为 fallbackTint 纯色，
 * 所以 fallback 必须接近不透明，否则低版本文字会和内容糊在一起。
 */
@Composable
fun Modifier.hazeBar(): Modifier {
    val surface = MiuixTheme.colorScheme.surface
    return hazeEffect(
        state = LocalHazeState.current,
        style = HazeStyle(
            backgroundColor = surface.copy(alpha = 0f),
            tints = listOf(HazeTint(surface.copy(alpha = 0.32f))),
            blurRadius = 24.dp,
            noiseFactor = 0f,
            fallbackTint = HazeTint(surface.copy(alpha = 0.92f))
        )
    ) {
        progressive = HazeProgressive.verticalGradient(
            startIntensity = 1f,
            endIntensity = 0f
        )
    }
}

/**
 * 底部浮动条（评论输入条等）的全幅毛玻璃：与顶栏不同，这里不做渐进，
 * 整条均匀模糊 + 表面色 tint。采样红线照旧，只采实色内容层。
 */
@Composable
fun Modifier.hazeBottomBar(): Modifier {
    val surface = MiuixTheme.colorScheme.surface
    return hazeEffect(
        state = LocalHazeState.current,
        style = HazeStyle(
            backgroundColor = surface.copy(alpha = 0f),
            tints = listOf(HazeTint(surface.copy(alpha = 0.45f))),
            blurRadius = 24.dp,
            noiseFactor = 0f,
            fallbackTint = HazeTint(surface.copy(alpha = 0.95f))
        )
    )
}

/**
 * 非采样渐进带（规范 §6.6 几何 + §6.2 采样不可达口径）：给正文是
 * WebView、内容层不能进任何采样链的页面用——带高由调用方按「状态栏
 * + 标题区」给足，表面色 alpha 在带内自上而下衰减到零、带外为零，
 * 与采样页的 [hazeBar] 同族观感（顶重下透）。注意它只有 tint 衰减、
 * 没有真模糊：带下文字滚过时仍是锐利的，这是非采样路线的已知差异。
 */
@Composable
fun NonSampledProgressiveBand(modifier: Modifier = Modifier) {
    val surface = MiuixTheme.colorScheme.surface
    Box(
        modifier.background(
            Brush.verticalGradient(
                0f to surface.copy(alpha = 0.88f),
                0.45f to surface.copy(alpha = 0.60f),
                0.75f to surface.copy(alpha = 0.30f),
                1f to surface.copy(alpha = 0f),
            )
        )
    )
}

/**
 * 在页面内部新开一层毛玻璃作用域：顶栏与内容在这层里是兄弟，
 * 避免 Haze「source 与 effect 不能互为祖先后代」的限制。
 */
@Composable
fun HazeScope(content: @Composable () -> Unit) {
    val state = rememberHazeState()
    CompositionLocalProvider(LocalHazeState provides state, content = content)
}

/**
 * 自绘顶栏页面的通用骨架：顶栏浮在内容之上，内容铺满、滚到它下面，
 * 顶栏用 [hazeBar] 的渐进模糊带（规范 §6.6）。
 *
 * 量到的顶栏高度通过 [content] 的参数回传，内容据此补顶部留白。
 * 首帧高度还是 0，会有一帧内容压在顶栏下，随即校正。
 *
 * @param hazed false 时内容不挂采样源（WebView 页面：平台绘制层录进
 * GraphicsLayer 不可靠且白烧性能），顶栏走不透明底，布局结构不变。
 */
@Composable
fun HazeTopBarScaffold(
    modifier: Modifier = Modifier,
    hazed: Boolean = true,
    topBar: @Composable (Modifier) -> Unit,
    content: @Composable (topPadding: Dp) -> Unit
) {
    HazeScope {
        var topBarHeight by remember { mutableStateOf(0.dp) }
        val density = LocalDensity.current
        // 顶栏圆钮的采样源：内容层同时录进 Kyant LayerBackdrop，
        // 顶栏（兄弟层、在录制层之外）经 LocalTopBarBackdrop 取用，
        // 采样不含任何玻璃层本身（§6.2）。hazed=false 的页面
        // （WebView 正文）不录制，钮自动走非采样磨砂路径。
        val topBackdrop = rememberLayerBackdrop()
        Box(modifier.fillMaxSize()) {
            // 内容先声明 → 先绘制；顶栏后声明 → 覆在上面，且两者是兄弟
            Box(
                Modifier
                    .fillMaxSize()
                    .then(
                        if (hazed) Modifier.hazeSource().layerBackdrop(topBackdrop)
                        else Modifier
                    )
            ) { content(topBarHeight) }
            CompositionLocalProvider(
                LocalTopBarBackdrop provides if (hazed) topBackdrop else null
            ) {
                topBar(
                    Modifier
                        .fillMaxWidth()
                        .onSizeChanged { topBarHeight = with(density) { it.height.toDp() } }
                )
            }
        }
    }
}

/**
 * `HupuTopBar` 的总高度：状态栏 + 52dp 内容行。
 * 内容区用它做顶部 contentPadding；写成算式而不是量高度，少一帧抖动。
 */
val hupuTopBarHeight: Dp
    @Composable get() =
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 52.dp
