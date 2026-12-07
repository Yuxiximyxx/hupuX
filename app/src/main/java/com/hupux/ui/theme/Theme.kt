package com.hupux.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme

// ── 品牌色（不随主题变化）────────────────────────────────────────────────────
val HupuRed     = Color(0xFFE60012)
val HupuRedDark = Color(0xFFBB000F)

// ── 语义颜色（MIUIX 化后统一走 MiuixTheme.colorScheme，全应用一个表面令牌）──
//
//   AppBg        页面底色 = miuix surface（浅 #F7F7F7 / 深 #000000，规范 §1）
//   CardBg       内容卡   = surfaceContainer（浅白 / 深 #242424）
//   TextPrimary  主文字   = onSurface
//   TextSecondary 次文字  = onSurfaceVariantSummary
//   TextTertiary 三级文字 = onSurfaceVariantActions
//   DividerColor 分割线   = dividerLine
//   BgGray       中性底   = secondaryContainer
//   HeaderBg     顶栏底   = surface
//   HotColor / TagBg 是品牌语义强调（热度、分类标签），不是表面，不走表面令牌。

/** 页面背景 */
val AppBg         @Composable get() = MiuixTheme.colorScheme.surface
/** 卡片/Surface 背景 */
val CardBg        @Composable get() = MiuixTheme.colorScheme.surfaceContainer
/** 主文字 */
val TextPrimary   @Composable get() = MiuixTheme.colorScheme.onSurface
/** 次要文字（作者名、摘要等）*/
val TextSecondary @Composable get() = MiuixTheme.colorScheme.onSurfaceVariantSummary
/** 三级文字（时间、回复数等）*/
val TextTertiary  @Composable get() = MiuixTheme.colorScheme.onSurfaceVariantActions
/** 分割线 */
val DividerColor  @Composable get() = MiuixTheme.colorScheme.dividerLine
/** 中性 Chip / Tag 背景 */
val BgGray        @Composable get() = MiuixTheme.colorScheme.secondaryContainer
/** 热度数字（🔥 后面的数值）*/
val HotColor      @Composable get() = if (isDarkTheme) Color(0xFFFF6B5E) else Color(0xFFF04438)
/** 分类标签底色（配 HupuRed 文字）*/
val TagBg         @Composable get() = if (isDarkTheme) Color(0xFF2A1518) else Color(0xFFFFF0F1)
/** 顶栏背景（与页面底色同令牌） */
val HeaderBg      @Composable get() = MiuixTheme.colorScheme.surface
/** 主题强调色（MIUIX primary） */
val AccentColor   @Composable get() = MiuixTheme.colorScheme.primary

// ── 主题入口 ──────────────────────────────────────────────────────────────────

/** 当前是否处于深色（含纯黑）外观。WebView 注入暗色样式等场景用它判断。 */
val isDarkTheme: Boolean
    @Composable get() = when (ThemeState.mode) {
        ThemeMode.LIGHT  -> false
        ThemeMode.DARK   -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

@Composable
fun HupuXTheme(content: @Composable () -> Unit) {
    val dark = isDarkTheme
    // 全局字号：只改 fontScale，不动 density，因此只放大文字不放大图标和间距
    val base = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(base.density, base.fontScale * ThemeState.fontSize.scale)
    ) {
        if (dark && ThemeState.amoled) {
            // 纯黑省电：miuix 深色表面本就纯黑，这里再把卡片面压到近黑
            val colors = remember {
                darkColorScheme().copy(
                    surfaceContainer = Color(0xFF0D0D0D),
                    surfaceContainerHigh = Color(0xFF1A1A1A),
                    surfaceContainerHighest = Color(0xFF262626),
                    surfaceVariant = Color(0xFF121212),
                    secondaryContainer = Color(0xFF1A1A1A)
                )
            }
            MiuixTheme(colors = colors, content = content)
        } else {
            val controller = remember(ThemeState.mode) {
                ThemeController(
                    when (ThemeState.mode) {
                        ThemeMode.SYSTEM -> ColorSchemeMode.System
                        ThemeMode.LIGHT  -> ColorSchemeMode.Light
                        ThemeMode.DARK   -> ColorSchemeMode.Dark
                    }
                )
            }
            MiuixTheme(controller = controller, content = content)
        }
    }
}
