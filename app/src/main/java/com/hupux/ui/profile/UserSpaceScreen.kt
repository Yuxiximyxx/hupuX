package com.hupux.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.androidx.compose.koinViewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.hupux.ui.components.HupuTopBar
import com.hupux.ui.components.LocalTopBarBackdrop
import com.hupux.ui.theme.*
import top.yukonga.miuix.kmp.basic.Text

/**
 * 用户主页：从帖子里点击发言人 → 打开其发帖 / 回帖列表。
 * 用与首页一致的胶囊 tag 在「发帖 / 回帖」间切换。
 * 两个列表分别复用 UserThreadListBody / UserReplyListBody，
 * 各自的 ViewModel 从路由参数 uid（发言人 puid）取数。
 */
@Composable
fun UserSpaceScreen(
    onPostClick: (tid: String) -> Unit,
    onBack: () -> Unit,
    threadVm: UserThreadListViewModel = koinViewModel(),
    replyVm: UserReplyListViewModel = koinViewModel()
) {
    var tab by remember { mutableStateOf(0) }   // 0=发帖 1=回帖

    HazeScope {
    val topBackdrop = rememberLayerBackdrop()
    Box(Modifier.fillMaxSize().background(AppBg)) {
        // 这里保留 Column：下面的列表用了 weight(1f)，换成 Box 会失去权重语义。
        // 顶栏改为浮在上面，所以第一个 Spacer 要把顶栏的高度让出来。
        // 内容层同时录进 Kyant LayerBackdrop 供顶栏圆钮采样（§6.2）。
        Column(Modifier.fillMaxSize().hazeSource().layerBackdrop(topBackdrop)) {
        Spacer(Modifier.height(hupuTopBarHeight + 10.dp))
        UserSpacePills(tab) { tab = it }
        Spacer(Modifier.height(6.dp))

        when (tab) {
            0    -> UserThreadListBody(threadVm, onPostClick, Modifier.weight(1f))
            else -> UserReplyListBody(replyVm, onPostClick, Modifier.weight(1f))
        }
        }
        CompositionLocalProvider(LocalTopBarBackdrop provides topBackdrop) {
            HupuTopBar(
                title = "用户主页", onBack = onBack, hazed = true,
                modifier = Modifier.zIndex(1f)
            )
        }
    }
    }
}

/** 双胶囊切换：选中 = 主题强调色胶囊，未选 = 中性底（BgGray）；颜色对齐语义令牌。 */
@Composable
private fun UserSpacePills(selectedIndex: Int, onSelect: (Int) -> Unit) {
    val labels = listOf("发帖", "回帖")
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        labels.forEachIndexed { i, label ->
            val sel = i == selectedIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (sel) AccentColor else BgGray)
                    .clickable { onSelect(i) }
            ) {
                Text(
                    label, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    color = if (sel) Color.White else TextPrimary, letterSpacing = 0.5.sp
                )
            }
        }
    }
}
