package com.hupux.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hupux.ui.theme.HeaderBg
import com.hupux.ui.theme.TextPrimary
import com.hupux.ui.theme.hazeBar
import top.yukonga.miuix.kmp.basic.Text

/**
 * 全站统一顶栏（MIUIX 版）：标题落在页面底色上，不衬实色带；
 * [hazed] 时整条顶栏就是 §6.6 的渐进模糊带（模糊在带内 1→0 走完），
 * 返回钮是独立的非采样磨砂玻璃圆钮（§6.2），画在模糊带之上保持锐利。
 *
 * @param onBack 传 null 表示根级页面（不显示返回箭头）
 * @param hazed 只有「内容已改成滚到顶栏下面、并在同一个 HazeScope 里
 * 挂了 hazeSource」的页面才能传 true；否则顶栏全透明。没改造的页面
 * 保持默认 false，走不透明底色。
 * @param actions 右侧操作区（建议用 [GlassIconButton]，钮间距 8dp）
 */
@Composable
fun HupuTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    hazed: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Column(
        modifier
            .fillMaxWidth()
            .then(if (hazed) Modifier.hazeBar() else Modifier.background(HeaderBg))
            .statusBarsPadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    onClick = onBack
                )
                Spacer(Modifier.width(12.dp))
            }
            Text(
                title,
                fontSize   = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color      = TextPrimary,
                maxLines   = 1,
                overflow   = TextOverflow.Ellipsis,
                modifier   = Modifier.weight(1f)
            )
            actions()
        }
    }
}
