package com.hupux.ui.components.dock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.zIndex
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastFirstOrNull
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

/** 悬浮 Dock 内边距：槽行与胶囊边缘之间。 */
val DOCK_INNER_PADDING = 6.dp

/** 悬浮 Dock 高度（2–5 栏相同）。 */
val DOCK_HEIGHT = 68.dp

/** Dock 底边与系统导航区之间的间隙（规范 §4：16dp）。 */
val DOCK_BOTTOM_GAP = 16.dp

/** 栏上方额外呼吸，保证滚到底不被遮。 */
val DOCK_ABOVE_BREATH = 28.dp

/** 大屏栏宽绝对上限（规范 §3：另设 380dp）。 */
val DOCK_MAX_WIDTH = 380.dp

/**
 * 按栏数取目标总宽（规范 §3）。封顶 min(屏宽 − 32, 380)；5 栏用屏宽 − 32 再与 380 取小。
 * 栏内边距 6 / 药丸高 56（栏高 68 − 内边距×2）/ 图标 22 / 标签 11sp 已在组件内写死。
 */
fun dockTargetWidth(tabCount: Int, screenWidth: Dp): Dp {
    val sideCap = (screenWidth - 32.dp).coerceAtLeast(0.dp)
    val cap = minOf(sideCap, DOCK_MAX_WIDTH)
    val ideal = when (tabCount) {
        2 -> 224.dp
        3 -> 288.dp
        4 -> 320.dp
        else -> sideCap // 5 栏：屏宽 − 32，再被 380 封顶
    }
    return minOf(ideal, cap)
}

/** 栏位数据。 */
data class FloatingDockTab(
    val icon: ImageVector,
    val iconSelected: ImageVector = icon,
    val label: String,
)

/**
 * 泥坛 LIQUID（液态）档外壳的对齐边缘模型（aligned
 * surround）：双峰边缘——上弧最亮、下弧次之——以两道
 * border 呈现（宽而弱的内发光带 + 窄的边缘线），外加
 * 向外的多层光晕与定色投影。
 */
private data class DockSurround(
    val rimTop: Color,
    val rimBottom: Color,
    val haloBase: Color,
    val shadowColor: Color,
)

private fun dockSurround(dark: Boolean): DockSurround = if (dark) {
    DockSurround(
        rimTop = Color.White.copy(alpha = 0.22f),
        rimBottom = Color.White.copy(alpha = 0.10f),
        haloBase = Color.White.copy(alpha = 0.05f),
        shadowColor = Color.Black.copy(alpha = 0.22f),
    )
} else {
    DockSurround(
        rimTop = Color.White.copy(alpha = 0.90f),
        rimBottom = Color.Black.copy(alpha = 0.10f),
        haloBase = Color.Black.copy(alpha = 0.045f),
        shadowColor = Color.Black.copy(alpha = 0.10f),
    )
}

/** 对齐边缘的光晕层表：描边宽 dp → alpha 系数。 */
private val DOCK_HALO_LAYERS: List<Pair<Float, Float>> = listOf(
    0.75f to 0.30f, 1.5f to 0.22f, 2.25f to 0.16f, 3f to 0.117f,
    3.75f to 0.085f, 4.5f to 0.062f, 5.25f to 0.045f, 6f to 0.033f,
)

/** 双峰边缘的四段垂直渐变刷。 */
private fun dockRimBrush(surround: DockSurround, factor: Float): Brush {
    val top = surround.rimTop.copy(
        alpha = (surround.rimTop.alpha * factor).coerceAtMost(1f),
    )
    val bottom = surround.rimBottom.copy(
        alpha = (surround.rimBottom.alpha * factor).coerceAtMost(1f),
    )
    return Brush.verticalGradient(
        0f to top,
        0.35f to top.copy(alpha = 0f),
        0.65f to bottom.copy(alpha = 0f),
        1f to bottom,
    )
}

/** 光晕：多层同心描边逐层向外扩、alpha 递减。 */
private fun DrawScope.drawDockHalo(haloBase: Color) {
    DOCK_HALO_LAYERS.forEach { (widthDp, factor) ->
        val wPx = widthDp.dp.toPx()
        val half = wPx / 2f
        drawRoundRect(
            color = haloBase.copy(alpha = haloBase.alpha * factor),
            topLeft = Offset(-half, -half),
            size = Size(size.width + wPx, size.height + wPx),
            cornerRadius = CornerRadius(size.height / 2f + half, size.height / 2f + half),
            style = Stroke(width = wPx),
        )
    }
}

@Composable
fun FloatingGlassBar(
    backdrop: LayerBackdrop,
    items: List<FloatingDockTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    glass: Boolean = true,
) {
    val tabs = items
    val shape = RoundedCornerShape(percent = 50)
    val scheme = MiuixTheme.colorScheme
    val darkBar = scheme.surfaceContainer.luminance() < 0.5f
    val surround = dockSurround(darkBar)
    // LIQUID 档叠纱（深 #121212 α0.32 / 浅 #FAFAFA α0.32）
    val glassTint = if (darkBar) {
        Color(0xFF121212).copy(alpha = 0.48f)
    } else {
        Color(0xFFFAFAFA).copy(alpha = 0.48f)
    }
    // 选中药丸（规范 §3「药丸统一配方」，0.5.26 起与魔方逐参数
    // 对齐）：深色调液态玻璃基底 + 浅字/浅图标，两主题统一。
    // 深色：黑膜 α0.30（与魔方同值）——压在栏体 tint（#121212
    // α0.48）上比栏体再暗一档、轮廓可辨，七成透光不成黑洞。
    // 浅色：#17171C α0.45——魔方浅色膜只有黑 α0.16、近透明，
    // 小乐要带深色调版：0.45 压在浅栏体上明显是深色调，同时
    // 过半采样纹理透出，满格折射的放大与色散清晰可见。旧值
    // α0.85 是实心黑团、α0.58 配旧弱透镜（10/14dp×q）时折射
    // 被压平，两个旧值都勿回退。
    val pillColor = if (darkBar) {
        Color.Black.copy(alpha = 0.30f)
    } else {
        Color(0xFF17171C).copy(alpha = 0.45f)
    }
    val idleContent = if (darkBar) Color(0xFFF2F2F7) else Color(0xFF3A3A3C)
    val accent = scheme.primary
    // 选中态内容色：深色沿用 accent；浅色药丸是深色基底，选中字/图标转浅色（§3）
    val selectedContent = if (darkBar) accent else Color(0xFFF5F5F7)
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val dockWidth = dockTargetWidth(tabs.size, screenWidth)
    val slotWidth = (dockWidth - DOCK_INNER_PADDING * 2) / tabs.size
    val density = LocalDensity.current
    val slotWidthPx = with(density) { slotWidth.toPx() }
    val dockWidthPx = with(density) { dockWidth.toPx() }
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val selectedIndex = selectedIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))

    // ── 拖动系统（泥坛 MainTabDock 同构，弹簧参数见类注释）──
    val animationScope = rememberCoroutineScope()
    var currentIndex by remember { mutableIntStateOf(selectedIndex) }
    val offsetAnimation = remember { Animatable(0f) }
    val panelOffset by remember(density, dockWidthPx) {
        derivedStateOf {
            val fraction = (offsetAnimation.value / dockWidthPx).coerceIn(-1f, 1f)
            with(density) {
                4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
            }
        }
    }
    val onSelectState = rememberUpdatedState(onSelect)
    val tabsState = rememberUpdatedState(tabs)
    val dampedDragAnimation = remember(animationScope) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = selectedIndex.toFloat(),
            valueRange = 0f..(tabs.size - 1).toFloat(),
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 78f / 56f,
        )
    }
    // 手势决策只在纯手势机里做（泥坛 v1.7.5 的教训：释放时的
    // 导航目标必须来自手势本身的位置，不能读动画的异步状态，
    // 否则快速点按会导航不到）。这里只把指针流翻译成机器
    // 事件、把机器意图执行到动画引擎上。
    val gestureMachine = remember(slotWidthPx, tabs.size, isLtr) {
        DockGestureMachine(
            slotWidthPx = slotWidthPx,
            tabCount = tabs.size,
            isLtr = isLtr,
        )
    }
    fun executeDockIntent(intent: DockGestureIntent) {
        when (intent) {
            is DockGestureIntent.PressStarted -> {
                if (intent.index != dampedDragAnimation.targetValue.roundToInt()) {
                    dampedDragAnimation.updateValue(intent.index.toFloat())
                }
                dampedDragAnimation.press()
            }
            is DockGestureIntent.DragTo -> {
                dampedDragAnimation.updateValue(intent.value)
                animationScope.launch {
                    offsetAnimation.snapTo(offsetAnimation.value + intent.deltaPx)
                }
            }
            is DockGestureIntent.ReleaseSelect -> {
                val wasCurrent = intent.index == currentIndex
                currentIndex = intent.index
                dampedDragAnimation.animateToValue(intent.index.toFloat())
                animationScope.launch {
                    offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                }
                dampedDragAnimation.release()
                if (wasCurrent) {
                    // 点按已选中栏：currentIndex 不变、下方收集器
                    // 不会触发，直接走宿主选择——「系统页子页时
                    // 再点系统栏回总览」的既有行为靠这条保留。
                    if (tabsState.value.getOrNull(intent.index) != null) {
                        onSelectState.value(intent.index)
                    }
                }
            }
            DockGestureIntent.ReleaseCancel -> {
                dampedDragAnimation.animateToValue(currentIndex.toFloat())
                animationScope.launch {
                    offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                }
                dampedDragAnimation.release()
            }
        }
    }
    val dockGestureModifier = Modifier.pointerInput(gestureMachine) {
        awaitEachGesture {
            awaitFirstDown(false, PointerEventPass.Initial)
            val down = awaitFirstDown(false)
            gestureMachine.onEvent(
                DockGestureEvent.Down(down.position.x, currentIndex),
            ).forEach(::executeDockIntent)
            val pointerId = down.id
            var finished = false
            while (!finished) {
                val event = awaitPointerEvent()
                val change = event.changes.fastFirstOrNull { it.id == pointerId }
                when {
                    change == null -> {
                        gestureMachine.onEvent(DockGestureEvent.Cancel)
                            .forEach(::executeDockIntent)
                        finished = true
                    }
                    change.changedToUpIgnoreConsumed() -> {
                        gestureMachine.onEvent(DockGestureEvent.Up)
                            .forEach(::executeDockIntent)
                        finished = true
                    }
                    change.position != change.previousPosition -> {
                        gestureMachine.onEvent(
                            DockGestureEvent.Move(change.position.x),
                        ).forEach(::executeDockIntent)
                    }
                }
            }
        }
    }
    // 外部选中变化（宿主切页）只同步药丸位置；导航由下面的
    // 收集器在 currentIndex 变化时统一发出（宿主回调有守卫，
    // 落到当前栏时是空操作）。
    LaunchedEffect(selectedIndex) {
        currentIndex = selectedIndex
    }
    LaunchedEffect(dampedDragAnimation) {
        snapshotFlow { currentIndex }
            .drop(1)
            .collectLatest { index ->
                dampedDragAnimation.animateToValue(index.toFloat())
                if (tabsState.value.getOrNull(index) != null) {
                    onSelectState.value(index)
                }
            }
    }

    Box(
        modifier = modifier
            .zIndex(10f)
            .navigationBarsPadding()
            .padding(bottom = DOCK_BOTTOM_GAP),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(dockWidth)
                .height(DOCK_HEIGHT)
                .graphicsLayer {
                    // 胶囊橡皮筋平移 + 按压绽放（泥坛同款上限）
                    translationX = panelOffset
                    val bloom = 1f + 0.05f * dampedDragAnimation.pressProgress
                    scaleX = bloom
                    scaleY = bloom
                },
        ) {
            // ── 外壳：玻璃开走 LIQUID 链 + 对齐边缘；关走实色 ──
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = 10.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = surround.shadowColor,
                        spotColor = surround.shadowColor,
                    )
                    .then(
                        if (glass) {
                            Modifier
                                .drawBackdrop(
                                    backdrop = backdrop,
                                    shape = { shape },
                                    effects = {
                                        colorControls(saturation = 1.5f)
                                        blur(8.dp.toPx())
                                        lens(
                                            refractionHeight = min(
                                                24.dp.toPx(),
                                                size.minDimension / 2f,
                                            ),
                                            refractionAmount = min(
                                                24.dp.toPx(),
                                                size.minDimension,
                                            ),
                                            chromaticAberration = true,
                                        )
                                    },
                                    highlight = { Highlight(alpha = 0.85f) },
                                    shadow = { null },
                                    onDrawSurface = { drawRect(glassTint) },
                                )
                                // 光晕贴在轮廓外侧：必须在 clip 之前画，
                                // 否则被裁掉（泥坛同款顺序）
                                .drawBehind { drawDockHalo(surround.haloBase) }
                        } else {
                            Modifier.background(scheme.surfaceContainer, shape)
                        },
                    )
                    .clip(shape)
                    .then(
                        if (glass) {
                            Modifier
                                .border(3.dp, dockRimBrush(surround, 0.25f), shape)
                                .border(1.5.dp, dockRimBrush(surround, 1f), shape)
                        } else {
                            Modifier.border(
                                1.dp,
                                if (darkBar) {
                                    Color.White.copy(alpha = 0.10f)
                                } else {
                                    Color.Black.copy(alpha = 0.07f)
                                },
                                shape,
                            )
                        },
                    ),
            )
            // ── 内层条：药丸（透镜）+ 可见行（常显）+ 手势层 ──
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(DOCK_INNER_PADDING),
            ) {
                // 药丸：只采样页面 backdrop（取舍见函数头注释）。
                // 统一配方（规范 §3「药丸统一配方」，0.5.26 与魔方
                // v1.11.31 逐参数对齐）：透镜常驻满格 24/24 带色散，
                // 按压时在常驻值之上再 +10/14 放大；高光常驻 0.85；
                // 内阴影 8dp×(0.5+0.5p) / α(0.5+0.5p)；投影
                // α0.25+0.75p；叠膜常驻、按压只略减（×(1−0.3p)）。
                // 旧版弱透镜（10/14dp×q、静止有效约 3.5/4.9dp）把
                // 折射压平、药丸只剩平膜，与魔方同库同路却两样，
                // 就是小乐点名的不一致，勿回退。
                val pillModifier = if (glass) {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { shape },
                        effects = {
                            val p = dampedDragAnimation.pressProgress
                            lens(
                                refractionHeight = min(
                                    24.dp.toPx() + 10.dp.toPx() * p,
                                    size.minDimension / 2f,
                                ),
                                refractionAmount = min(
                                    24.dp.toPx() + 14.dp.toPx() * p,
                                    size.minDimension,
                                ),
                                chromaticAberration = true,
                            )
                        },
                        highlight = { Highlight(alpha = 0.85f) },
                        shadow = {
                            Shadow(
                                alpha = 0.25f +
                                    0.75f * dampedDragAnimation.pressProgress,
                            )
                        },
                        innerShadow = {
                            val p = dampedDragAnimation.pressProgress
                            InnerShadow(
                                radius = 8.dp * (0.5f + 0.5f * p),
                                alpha = 0.5f + 0.5f * p,
                            )
                        },
                        layerBlock = {
                            scaleX = dampedDragAnimation.scaleX
                            scaleY = dampedDragAnimation.scaleY
                            val velocity = dampedDragAnimation.velocity / 10f
                            scaleX /= 1f - (velocity * 0.75f).coerceIn(-0.2f, 0.2f)
                            scaleY *= 1f - (velocity * 0.25f).coerceIn(-0.2f, 0.2f)
                        },
                        onDrawSurface = {
                            val p = dampedDragAnimation.pressProgress
                            // 深色调叠膜常驻（按压时只略减，
                            // 不淡到为零）
                            drawRect(pillColor, alpha = 1f - 0.3f * p)
                            drawRect(Color.Black.copy(alpha = 0.03f * p))
                        },
                    )
                } else {
                    Modifier.background(pillColor, shape)
                }
                Box(
                    Modifier
                        .width(slotWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX =
                                if (isLtr) {
                                    dampedDragAnimation.value * slotWidthPx
                                } else {
                                    -dampedDragAnimation.value * slotWidthPx
                                }
                            if (!glass) {
                                scaleX = dampedDragAnimation.scaleX
                                scaleY = dampedDragAnimation.scaleY
                            }
                        }
                        .then(pillModifier),
                )
                // 可见行：图标 + 文字常显（魔方既有口径），画在
                // 药丸之上保证字形不被透镜/薄膜压沉；条目只带
                // 语义（无指针输入），点按与拖动都由手势层经
                // 手势机统一处理（泥坛 DockItem 同款分工）。
                Row(Modifier.fillMaxSize()) {
                    tabs.forEachIndexed { index, item ->
                        val progress = (1f - abs(index.toFloat() - dampedDragAnimation.value))
                            .coerceIn(0f, 1f)
                        val contentColor = lerp(idleContent, selectedContent, progress)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(shape)
                                .semantics(mergeDescendants = true) {
                                    role = Role.Tab
                                    selected = index == selectedIndex
                                    onClick { currentIndex = index; true }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (progress > 0.5f) item.iconSelected else item.icon,
                                    contentDescription = item.label,
                                    tint = contentColor,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            val s = 1f +
                                                0.2f * progress * dampedDragAnimation.pressProgress
                                            scaleX = s
                                            scaleY = s
                                        },
                                )
                                Text(
                                    text = item.label,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    color = contentColor,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
                // 手势层：盖满内层条，按下即入机（无 touch slop，
                // 点按是零位移拖动），与泥坛的姿势一致。
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(dockGestureModifier),
                )
            }
        }
    }
}
