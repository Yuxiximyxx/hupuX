package com.hupux.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import org.koin.androidx.compose.koinViewModel
import coil3.compose.AsyncImage
import com.hupux.BuildConfig
import com.hupux.R
import com.hupux.ui.components.HupuTopBar
import com.hupux.ui.theme.*
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val GITHUB_URL = "https://github.com/Yuxiximyxx/hupuX"

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    vm: SettingsViewModel = koinViewModel()
) {
    val input          by vm.input.collectAsState()
    val saved          by vm.saved.collectAsState()
    val signature      by vm.signature.collectAsState()
    val signatureSaved by vm.signatureSaved.collectAsState()
    val updateState    by vm.updateState.collectAsState()
    val context = LocalContext.current

    // 权限 launcher（仅 API 26-28 需要）
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val ok = vm.saveQrCode()
            Toast.makeText(context, if (ok) "收款码已保存到相册" else "保存失败", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "需要存储权限才能保存图片", Toast.LENGTH_SHORT).show()
        }
    }

    fun onSaveQr() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val ok = vm.saveQrCode()
            Toast.makeText(context, if (ok) "收款码已保存到相册" else "保存失败", Toast.LENGTH_SHORT).show()
        } else {
            val perm = Manifest.permission.WRITE_EXTERNAL_STORAGE
            if (ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED) {
                val ok = vm.saveQrCode()
                Toast.makeText(context, if (ok) "收款码已保存到相册" else "保存失败", Toast.LENGTH_SHORT).show()
            } else {
                permissionLauncher.launch(perm)
            }
        }
    }

    HazeTopBarScaffold(
        modifier = Modifier.background(AppBg),
        topBar = { barModifier ->
            // MIUIX 统一顶栏（返回为玻璃圆钮，无 divider）；haz 保持默认开启
            HupuTopBar(title = "设置", onBack = onBack, modifier = barModifier, hazed = true)
        }
    ) { topPadding ->
        Column(
            Modifier
                .fillMaxSize()
                // 放在 verticalScroll 前面：让可滚动视口止于键盘上沿，
                // 输入框获得焦点时才能被自动滚进可见区
                .imePadding()
                .verticalScroll(rememberScrollState())
                // 顶栏浮在内容之上，顶部留白按量到的栏高补
                .padding(top = topPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // ── 登录状态 ────────────────────────────────────────────
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("当前状态", fontSize = 14.sp, color = TextSecondary)
                    Spacer(Modifier.weight(1f))
                    Text(vm.statusText, fontSize = 14.sp, color = HupuRed, fontWeight = FontWeight.Medium)
                }
            }

            // ── 赛事 ────────────────────────────────────────────────
            // 首页「今日比分」横条和评分页 tab 只显示勾选的赛事。
            // 长清单默认折叠（规范 §4）：标题行显示已选数量摘要 + 展开箭头，默认收起。
            val selectedTags by vm.tagPrefs.selectedTags.collectAsState()
            var tagsExpanded by remember { mutableStateOf(false) }
            Column {
                SmallTitle(
                    text = "赛事",
                    modifier = Modifier.padding(bottom = 8.dp),
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                )
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { tagsExpanded = !tagsExpanded }
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("已选 ${selectedTags.size} / ${com.hupux.data.scraper.MatchTag.entries.size} 项",
                                    fontSize = 14.sp, color = TextPrimary)
                                Text("首页比分横条与评分分区只显示勾选的赛事",
                                    fontSize = 12.sp, color = TextTertiary)
                            }
                            Icon(
                                if (tagsExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                contentDescription = if (tagsExpanded) "收起" else "展开",
                                tint = TextTertiary
                            )
                        }
                        AnimatedVisibility(visible = tagsExpanded) {
                            Column {
                                Spacer(Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(Modifier.weight(1f))
                                    TextButton(
                                        text = "全选",
                                        onClick = {
                                            vm.tagPrefs.setSelected(com.hupux.data.scraper.MatchTag.entries.toSet())
                                        },
                                        colors = ButtonDefaults.textButtonColors(textColor = AccentColor)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    com.hupux.data.scraper.MatchTag.entries.forEach { tag ->
                                        val sel = tag in selectedTags
                                        TagSelectChip(
                                            label = tag.label,
                                            selected = sel,
                                            onClick = { vm.tagPrefs.toggle(tag) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 手动 Cookie ─────────────────────────────────────────
            Column {
                SmallTitle(
                    text = "手动 Cookie",
                    modifier = Modifier.padding(bottom = 8.dp),
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                )
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "从桌面浏览器开发者工具复制 Cookie 粘贴到此处",
                            fontSize = 12.sp, color = TextTertiary
                        )
                        Spacer(Modifier.height(12.dp))
                        TextField(
                            value = input,
                            onValueChange = vm::updateInput,
                            modifier = Modifier.fillMaxWidth().height(140.dp),
                            label = "粘贴 Cookie 字符串...",
                            useLabelAsPlaceholder = true,
                            maxLines = 6
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick    = vm::save,
                                modifier   = Modifier.weight(1f).height(48.dp),
                                cornerRadius = 24.dp,
                                colors     = ButtonDefaults.buttonColorsPrimary()
                            ) {
                                Text(if (saved) "已保存 ✓" else "保存", fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onPrimary)
                            }
                            TextButton(
                                text     = "清除登录",
                                onClick  = vm::clearAll,
                                modifier = Modifier.weight(1f).height(48.dp),
                                cornerRadius = 24.dp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "手动 Cookie 优先级高于 WebView 登录获取的 Cookie。清除登录将同时移除两种方式。",
                    fontSize = 11.sp, color = TextTertiary, lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // ── 回复签名 ────────────────────────────────────────────
            Column {
                SmallTitle(
                    text = "回复签名",
                    modifier = Modifier.padding(bottom = 8.dp),
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                )
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "保存后，每条回复末尾会自动追加签名内容",
                            fontSize = 12.sp, color = TextTertiary
                        )
                        Spacer(Modifier.height(12.dp))
                        TextField(
                            value = signature,
                            onValueChange = vm::updateSignature,
                            modifier = Modifier.fillMaxWidth().height(100.dp),
                            label = "输入签名内容，留空则不追加签名...",
                            useLabelAsPlaceholder = true,
                            maxLines = 4
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick    = vm::saveSignature,
                            modifier   = Modifier.fillMaxWidth().height(48.dp),
                            cornerRadius = 24.dp,
                            colors     = ButtonDefaults.buttonColorsPrimary()
                        ) {
                            Text(if (signatureSaved) "已保存 ✓" else "保存签名", fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }

            // ── 外观 ────────────────────────────────────────────────
            Column {
                SmallTitle(
                    text = "外观",
                    modifier = Modifier.padding(bottom = 8.dp),
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                )
                Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {

                    Text("主题", fontSize = 14.sp, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    OptionRow(
                        options  = ThemeMode.entries.map { it.label },
                        selected = ThemeMode.entries.indexOf(ThemeState.mode),
                        onSelect = { ThemeState.updateMode(ThemeMode.entries[it]) }
                    )

                    // 纯黑仅在实际处于深色时才有意义
                    if (isDarkTheme) {
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("纯黑背景", fontSize = 14.sp, color = TextPrimary)
                                Text("AMOLED 屏省电、防烧屏", fontSize = 12.sp, color = TextTertiary)
                            }
                            Switch(
                                checked = ThemeState.amoled,
                                onCheckedChange = { ThemeState.updateAmoled(it) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = DividerColor)
                    Spacer(Modifier.height(14.dp))

                    Text("显示字号", fontSize = 14.sp, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    OptionRow(
                        options  = FontSizeLevel.entries.map { it.label },
                        selected = FontSizeLevel.entries.indexOf(ThemeState.fontSize),
                        onSelect = { ThemeState.updateFontSize(FontSizeLevel.entries[it]) }
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "示例：这是当前字号下的正文效果",
                        fontSize = 15.sp, color = TextPrimary
                    )
                }
                }
            }

            // ── 支持开发者 ──────────────────────────────────────────
            Column {
                SmallTitle(
                    text = "支持开发者",
                    modifier = Modifier.padding(bottom = 8.dp),
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                )
                Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "如果这个 app 对你有帮助，欢迎扫码请我喝杯咖啡 ☕",
                        fontSize = 12.sp, color = TextTertiary, lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    AsyncImage(
                        model             = R.drawable.payme,
                        contentDescription = "收款码",
                        contentScale      = ContentScale.Fit,
                        modifier          = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick  = { onSaveQr() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        cornerRadius = 24.dp,
                        colors   = ButtonDefaults.buttonColorsPrimary()
                    ) {
                        Text("保存收款码到相册", fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onPrimary)
                    }
                }
                }
            }

            // ── 关于 ────────────────────────────────────────────────
            Column {
                SmallTitle(
                    text = "关于",
                    modifier = Modifier.padding(bottom = 8.dp),
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                )
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("版本", fontSize = 14.sp, color = TextSecondary)
                            Spacer(Modifier.weight(1f))
                            Text("${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", fontSize = 14.sp, color = TextPrimary)
                        }
                        Spacer(Modifier.height(12.dp))
                        // 检查更新：MIUIX 主按钮（宽 200dp、高 48dp 胶囊）
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Button(
                                onClick = { vm.checkUpdate() },
                                enabled = !updateState.checking,
                                modifier = Modifier.width(200.dp).height(48.dp),
                                cornerRadius = 24.dp,
                                colors = ButtonDefaults.buttonColorsPrimary()
                            ) {
                                if (updateState.checking) {
                                    CircularProgressIndicator(
                                        size = 14.dp, strokeWidth = 2.dp,
                                        colors = top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults.progressIndicatorColors(
                                            foregroundColor = MiuixTheme.colorScheme.onPrimary,
                                            backgroundColor = MiuixTheme.colorScheme.onPrimary.copy(alpha = 0.3f)
                                        )
                                    )
                                } else {
                                    Text("检查更新", fontWeight = FontWeight.Medium,
                                        color = MiuixTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                        updateState.message?.let { msg ->
                            Spacer(Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    msg, fontSize = 12.sp,
                                    color = if (updateState.hasUpdate) HupuRed else TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (updateState.hasUpdate) {
                                    TextButton(
                                        text = "去下载",
                                        onClick = {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(updateState.releaseUrl))
                                            )
                                        },
                                        colors = ButtonDefaults.textButtonColors(textColor = AccentColor)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = DividerColor)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("开源地址", fontSize = 14.sp, color = TextSecondary)
                                Text(
                                    "github.com/Yuxiximyxx/hupuX",
                                    fontSize = 12.sp, color = AccentColor
                                )
                            }
                            TextButton(
                                text = "访问",
                                onClick = {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL))
                                    )
                                },
                                colors = ButtonDefaults.textButtonColors(textColor = AccentColor)
                            )
                        }
                    }
                }
            }

            // ── 页脚（规范 §8：简介 + 版权行）──────────────────────
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("虎扑第三方客户端", fontSize = 12.sp, color = TextTertiary)
                Spacer(Modifier.height(4.dp))
                Text("Copyright © 2026 Yuxiximyxx", fontSize = 12.sp, color = TextTertiary)
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

/** 分段选择器：一行等宽选项，轨道 BgGray，选中块 CardBg + AccentColor 字，一眼可辨 */
@Composable
private fun OptionRow(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BgGray)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (sel) CardBg else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp)
            ) {
                Text(
                    label,
                    fontSize   = 14.sp,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                    color      = if (sel) AccentColor else TextSecondary
                )
            }
        }
    }
}

/** 赛事多选胶囊：选中 = AccentColor 系底 + 勾，未选 = BgGray */
@Composable
private fun TagSelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) MiuixTheme.colorScheme.tertiaryContainer else BgGray
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        if (selected) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = AccentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) AccentColor else TextSecondary
        )
    }
}
