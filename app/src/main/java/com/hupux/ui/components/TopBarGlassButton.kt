package com.hupux.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.hupux.ui.theme.TextPrimary
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.tanh

/**
 * 顶栏采样源：页面骨架（脚手架 / HazeScope 骨架）把「内容层」录进
 * [LayerBackdrop] 后经此提供给顶栏钮。顶栏钮在录制层之外（兄弟层），
 * 采样不包含任何玻璃层本身（规范 §6.2 红线）。
 * 为 null 表示该页采样不可达（如正文 WebView 页），钮走非采样磨砂路径。
 */
val LocalTopBarBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/**
 * 顶栏圆钮（规范 §6 / §7.3，全应用唯一实现，v1.8.25 重建）：
 * 钮体 48dp、图标 24dp，调用方负责把钮体外缘落在距边 16dp 处。
 *
 * - 采样可达（[LocalTopBarBackdrop] 非空）：真采样液态玻璃——只上透镜
 *   （常驻满格 24/24 + 色散，与悬浮底栏药丸同一玻璃语言）、高光常驻
 *   0.85、内阴影与投影随按压进度走药丸同式；薄 veil 保图标对比。
 * - 采样不可达：非采样玻璃质感（§6.2）——半透明磨砂渐变填充 + 高光
 *   描边 + 投影，不做实色圆盘。
 * - 按压与拖拽形变两条路径同族，与魔方 GlassUi / 星际 DragDeformState
 *   同式：press/position 弹簧 (ζ0.5 / k300)，绽放 1+4dp/高×p、方向性
 *   拉伸封顶 4dp/高、tanh(0.05) 阻尼微位移，松手弹簧回弹；位移超
 *   touchSlop 视为拖动不触发点击，无障碍 onClick 语义保留。图标画在
 *   玻璃之上，字形不进透镜。
 */
@Composable
fun TopBarGlassButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = TextPrimary,
    backdrop: LayerBackdrop? = LocalTopBarBackdrop.current,
) {
    val scheme = MiuixTheme.colorScheme
    val dark = scheme.surfaceContainer.red < 0.5f

    val scope = rememberCoroutineScope()
    val press = remember { Animatable(0f) }
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }

    val gesture = if (enabled) {
        Modifier.pointerInput(onClick) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                scope.launch {
                    press.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 300f))
                }
                var dragged = false
                var canceled = false
                var released = false
                val slop = viewConfiguration.touchSlop
                while (!released) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    val dx = change.position.x - down.position.x
                    val dy = change.position.y - down.position.y
                    if (dx * dx + dy * dy > slop * slop) dragged = true
                    scope.launch { drag.snapTo(Offset(dx, dy)) }
                    // 抬起/取消判定：changedToUp 为正常抬起；其余
                    // 「按下→未按下」跃迁（取消/被父层接管）不触发点击
                    if (change.changedToUp()) {
                        released = true
                    } else if (!change.pressed && change.previousPressed) {
                        released = true
                        canceled = true
                    }
                }
                scope.launch {
                    press.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 300f))
                }
                scope.launch {
                    drag.animateTo(Offset.Zero, spring(dampingRatio = 0.5f, stiffness = 300f))
                }
                if (!canceled && !dragged) onClick()
            }
        }
    } else {
        Modifier
    }

    // 拖拽形变（与魔方 GlassUi / 星际 DragDeformState 同式，采样路径走
    // drawBackdrop 的 layerBlock、磨砂路径走 graphicsLayer，读同一份
    // 状态、同一组公式）：整体绽放 1 + 4dp/高 × p；沿拖动主导方向的
    // 方向性拉伸、封顶 4dp/高；微位移走 tanh(0.05) 阻尼、封顶 6dp。
    // 形变不要求位移（§6.5），图标层不参与、画在玻璃之上。
    val deform: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit = {
        val p = press.value
        val o = drag.value
        // CMP 的 GraphicsLayerScope.size 是 Float 像素的 Size
        val hPx = size.height.coerceAtLeast(1f)
        val hDp = hPx.toDp()
        val bloom = 1f + (4.dp / hDp) * p
        val stretch = (max(abs(o.x), abs(o.y)) / hPx)
            .coerceIn(0f, 1f) * (4.dp / hDp) * p
        if (abs(o.x) >= abs(o.y)) {
            scaleX = bloom + stretch
            scaleY = bloom - stretch * 0.5f
        } else {
            scaleY = bloom + stretch
            scaleX = bloom - stretch * 0.5f
        }
        translationX = tanh(o.x * 0.05f) * 6.dp.toPx()
        translationY = tanh(o.y * 0.05f) * 6.dp.toPx()
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (enabled) onClick { onClick(); true }
            }
            .then(gesture),
        contentAlignment = Alignment.Center
    ) {
        if (backdrop != null) {
            // ── 真采样液态玻璃 ──────────────────────────────────────
            val veil = scheme.surface.copy(alpha = 0.20f)
            val rim = if (dark) Color.White.copy(alpha = 0.16f)
                      else Color.White.copy(alpha = 0.55f)
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { CircleShape },
                        effects = {
                            // 透镜常驻满格 + 按压增幅（+10/+14 × p），
                            // 与悬浮底栏药丸同一公式
                            val p = press.value
                            lens(
                                refractionHeight = minOf(
                                    24.dp.toPx() + 10.dp.toPx() * p,
                                    size.minDimension / 2f
                                ),
                                refractionAmount = minOf(
                                    24.dp.toPx() + 14.dp.toPx() * p,
                                    size.minDimension
                                ),
                                chromaticAberration = true,
                            )
                        },
                        highlight = { Highlight(alpha = 0.85f) },
                        shadow = { Shadow(alpha = 0.25f + 0.75f * press.value) },
                        innerShadow = {
                            InnerShadow(
                                radius = 8.dp * (0.5f + 0.5f * press.value),
                                alpha = 0.5f + 0.5f * press.value,
                            )
                        },
                        layerBlock = deform,
                        onDrawSurface = {
                            drawRect(veil, alpha = 1f - 0.3f * press.value)
                        },
                    )
                    .border(1.dp, rim, CircleShape)
                    .clip(CircleShape)
            )
        } else {
            // ── 非采样磨砂玻璃质感（§6.2）：渐变磨砂填充 + 高光描边 ──
            val fill = Brush.verticalGradient(
                listOf(
                    scheme.surfaceContainer.copy(alpha = if (dark) 0.58f else 0.52f),
                    scheme.surfaceContainer.copy(alpha = if (dark) 0.78f else 0.74f),
                )
            )
            val rimBrush = Brush.verticalGradient(
                listOf(
                    if (dark) Color.White.copy(alpha = 0.30f)
                    else Color.White.copy(alpha = 0.90f),
                    if (dark) Color.White.copy(alpha = 0.08f)
                    else Color.Black.copy(alpha = 0.10f),
                )
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer(deform)
                    .shadow(6.dp, CircleShape, clip = false)
                    .background(fill, CircleShape)
                    .border(1.dp, rimBrush, CircleShape)
                    .clip(CircleShape)
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.4f),
            modifier = Modifier.size(24.dp)
        )
    }
}
