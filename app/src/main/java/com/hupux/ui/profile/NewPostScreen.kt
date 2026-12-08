package com.hupux.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.androidx.compose.koinViewModel
import coil3.compose.AsyncImage
import com.hupux.ui.components.TopBarGlassButton
import com.hupux.ui.theme.*
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun NewPostScreen(
    topicId: Int,
    zoneName: String,
    onBack: () -> Unit,
    onPostSuccess: () -> Unit,
    vm: NewPostViewModel = koinViewModel()
) {
    val state by vm.state.collectAsState()
    var title   by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

    val video            = state.video
    val isVideoMode      = video != null
    val titleOk          = title.trim().length in 4..40
    val hasValidContent  = content.trim().isNotEmpty() || state.images.any { it.status == ImageItem.Status.Done }
    val hasUploading     = state.images.any { it.status == ImageItem.Status.Uploading }
    val canSubmit        = if (isVideoMode)
        titleOk && video?.status == VideoItem.Status.Done && !state.isSubmitting
    else
        titleOk && hasValidContent && !state.isSubmitting && !hasUploading

    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        uri?.let { vm.addImage(it) }
    }
    val videoPicker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        uri?.let { vm.addVideo(it) }
    }

    LaunchedEffect(state.success) {
        if (state.success) onPostSuccess()
    }

    Column(Modifier.fillMaxSize().background(AppBg)) {
        // 顶栏：玻璃圆钮返回 + 标题/专区名 + 右侧 MIUIX 主按钮「发布」
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopBarGlassButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "返回",
                onClick = onBack
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("发帖", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                if (zoneName.isNotEmpty())
                    Text(zoneName, fontSize = 11.sp, color = TextSecondary)
            }
            Button(
                onClick  = {
                    if (isVideoMode) vm.submitVideo(topicId, title, content)
                    else vm.submit(topicId, title, content)
                },
                enabled  = canSubmit,
                modifier = Modifier.height(48.dp),
                cornerRadius = 24.dp,
                colors   = ButtonDefaults.buttonColorsPrimary(),
                insideMargin = PaddingValues(horizontal = 20.dp)
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(
                        size        = 18.dp,
                        strokeWidth = 2.dp,
                        colors      = ProgressIndicatorDefaults.progressIndicatorColors(
                            foregroundColor = MiuixTheme.colorScheme.onPrimary,
                            backgroundColor = MiuixTheme.colorScheme.onPrimary.copy(alpha = 0.3f)
                        )
                    )
                } else {
                    Text(
                        "发布",
                        fontSize   = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color      = if (canSubmit) MiuixTheme.colorScheme.onPrimary
                                     else MiuixTheme.colorScheme.onPrimary.copy(0.45f)
                    )
                }
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            // 标题输入（MIUIX TextField，字数计数保留在卡内右下）
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    TextField(
                        value         = title,
                        onValueChange = { if (it.length <= 40) title = it },
                        modifier      = Modifier.fillMaxWidth(),
                        label         = "请输入标题（4-40个字）",
                        useLabelAsPlaceholder = true,
                        singleLine    = true
                    )
                    Box(Modifier.fillMaxWidth()) {
                        Text(
                            "${title.length}/40",
                            fontSize = 12.sp,
                            color    = if (title.length > 40) MiuixTheme.colorScheme.error else TextTertiary,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 视频卡片 + 类型（视频帖）
            if (video != null) {
                VideoCard(video = video, onRemove = { vm.removeVideo() })
                Spacer(Modifier.height(12.dp))
                CreationTypeRow(selected = state.creationType, onSelect = vm::setCreationType)
                Spacer(Modifier.height(12.dp))
            }

            // 正文 / 简介输入
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Box(Modifier.padding(16.dp)) {
                    TextField(
                        value         = content,
                        onValueChange = { content = it },
                        modifier      = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = if (isVideoMode) 90.dp else 280.dp),
                        label         = if (isVideoMode) "请输入简介（选填）" else "分享你的想法...",
                        useLabelAsPlaceholder = true
                    )
                }
            }

            // 图片缩略图条
            if (!isVideoMode && state.images.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    LazyRow(
                        modifier            = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.images, key = { it.uri }) { item ->
                            ImageThumbnailItem(item = item, onRemove = { vm.removeImage(item.uri) })
                        }
                    }
                }
            }

            // 错误提示
            state.error?.let { err ->
                Spacer(Modifier.height(12.dp))
                Text(
                    err,
                    color    = MiuixTheme.colorScheme.error,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LaunchedEffect(err) {
                    kotlinx.coroutines.delay(3000)
                    vm.clearError()
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        // 底部工具栏（原 Scaffold bottomBar）：图片/视频入口，逻辑不变
        Column {
            HorizontalDivider(thickness = 1.dp, color = DividerColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardBg)
                    // 键盘弹出时整条工具栏顶到键盘上方
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                    enabled = !isVideoMode   // 视频帖不混图片
                ) {
                    Icon(
                        Icons.Default.AddPhotoAlternate,
                        contentDescription = "添加图片",
                        tint = if (isVideoMode) TextTertiary.copy(0.4f) else TextSecondary
                    )
                }
                IconButton(
                    onClick = { videoPicker.launch(PickVisualMediaRequest(PickVisualMedia.VideoOnly)) },
                    enabled = !isVideoMode && state.images.isEmpty()   // 视频与图片互斥
                ) {
                    Icon(
                        Icons.Default.Videocam,
                        contentDescription = "添加视频",
                        tint = if (!isVideoMode && state.images.isEmpty()) TextSecondary else TextTertiary.copy(0.4f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ImageThumbnailItem(item: ImageItem, onRemove: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(RoundedCornerShape(8.dp))
    ) {
        AsyncImage(
            model              = item.uri,
            contentDescription = null,
            contentScale       = ContentScale.Crop,
            modifier           = Modifier.fillMaxSize()
        )
        when (item.status) {
            ImageItem.Status.Uploading -> Box(
                modifier            = Modifier.fillMaxSize().background(Color.Black.copy(0.45f)),
                contentAlignment    = Alignment.Center
            ) {
                CircularProgressIndicator(
                    size        = 28.dp,
                    strokeWidth = 2.dp,
                    colors      = ProgressIndicatorDefaults.progressIndicatorColors(
                        foregroundColor = Color.White,
                        backgroundColor = Color.White.copy(alpha = 0.3f)
                    )
                )
            }
            ImageItem.Status.Error -> Box(
                modifier         = Modifier.fillMaxSize().background(Color(0xAAFF0000)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = item.errorMsg,
                    tint               = Color.White,
                    modifier           = Modifier.size(28.dp)
                )
            }
            ImageItem.Status.Done -> Unit
        }
        // Remove / cancel button
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(20.dp)
                .background(Color.Black.copy(0.55f), CircleShape)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "删除",
                tint               = Color.White,
                modifier           = Modifier.size(13.dp)
            )
        }
    }
    if (item.status == ImageItem.Status.Error) {
        Text(
            text     = item.errorMsg ?: "上传失败",
            fontSize = 9.sp,
            color    = MiuixTheme.colorScheme.error,
            maxLines = 2,
            modifier = Modifier.widthIn(max = 80.dp)
        )
    }
    } // end Column
}

@Composable
private fun VideoCard(video: VideoItem, onRemove: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
    Column(Modifier.padding(16.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black)
        ) {
            if (video.coverUrl != null) {
                AsyncImage(
                    model              = video.coverUrl,
                    contentDescription = null,
                    contentScale       = ContentScale.Crop,
                    modifier           = Modifier.fillMaxSize()
                )
            }
            when (video.status) {
                VideoItem.Status.Uploading -> Box(
                    Modifier.fillMaxSize().background(Color.Black.copy(0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (video.progress > 0f) {
                            CircularProgressIndicator(
                                progress = video.progress,
                                size = 30.dp, strokeWidth = 2.dp,
                                colors = ProgressIndicatorDefaults.progressIndicatorColors(
                                    foregroundColor = Color.White,
                                    backgroundColor = Color.White.copy(alpha = 0.3f)
                                ))
                        } else {
                            CircularProgressIndicator(
                                size = 30.dp, strokeWidth = 2.dp,
                                colors = ProgressIndicatorDefaults.progressIndicatorColors(
                                    foregroundColor = Color.White,
                                    backgroundColor = Color.White.copy(alpha = 0.3f)
                                ))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (video.progress > 0f) "视频上传中 ${(video.progress * 100).toInt()}%"
                            else "视频上传中…",
                            color = Color.White, fontSize = 12.sp
                        )
                    }
                }
                VideoItem.Status.Error -> Box(
                    Modifier.fillMaxSize().background(Color(0xAA000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        video.errorMsg ?: "视频上传失败，点右上角移除后重试",
                        color = Color.White, fontSize = 12.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                VideoItem.Status.Done -> Icon(
                    Icons.Default.PlayCircle, contentDescription = null,
                    tint = Color.White.copy(0.9f),
                    modifier = Modifier.size(48.dp).align(Alignment.Center)
                )
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(24.dp)
                    .background(Color.Black.copy(0.55f), CircleShape)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, contentDescription = "移除视频",
                    tint = Color.White, modifier = Modifier.size(15.dp))
            }
        }
    }
    }
}

@Composable
private fun CreationTypeRow(selected: String, onSelect: (String) -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
    Row(
        Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("类型", fontSize = 14.sp, color = TextSecondary)
        Spacer(Modifier.width(16.dp))
        TypePill("转载", selected == "REPRINT") { onSelect("REPRINT") }
        Spacer(Modifier.width(10.dp))
        TypePill("原创", selected == "ORIGINAL") { onSelect("ORIGINAL") }
    }
    }
}

@Composable
private fun TypePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) AccentColor else BgGray)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        Text(
            label, fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) Color.White else TextSecondary
        )
    }
}
