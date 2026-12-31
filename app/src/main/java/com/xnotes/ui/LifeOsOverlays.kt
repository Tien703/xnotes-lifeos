package com.xnotes.ui

import android.annotation.SuppressLint
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.xnotes.core.tools.Tool
import com.xnotes.platform.LifeOsClient
import com.xnotes.ui.icons.XnotesIcons
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.toComposeColor
import kotlin.math.roundToInt

/**
 * Floating quick tool palette opened by double-clicking the S Pen side button while hovering.
 * Styled to stay compact and appear right beside the pen tip (clamped inside screen bounds).
 */
@Composable
internal fun SPenQuickPalette(
    editor: Editor,
    anchorX: Float,
    anchorY: Float,
    queuedCount: Int,
    onDismiss: () -> Unit,
    onOpenLifeOs: () -> Unit,
) {
    val palette = LocalPalette.current
    val density = LocalDensity.current
    val isCanvas = editor.canvasOpen
    val activeTool = if (isCanvas) editor.infinite.tool else editor.tool

    fun select(tool: Tool) {
        if (isCanvas) editor.infinite.armTool(tool) else editor.selectTool(tool)
        onDismiss()
    }

    fun pasteImage() {
        if (isCanvas) editor.infinite.pasteClipboard() else editor.pasteImage()
        onDismiss()
    }

    fun undo() {
        if (isCanvas) editor.infinite.undo() else editor.undo()
        onDismiss()
    }

    fun redo() {
        if (isCanvas) editor.infinite.redo() else editor.redo()
        onDismiss()
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss,
            ),
    ) {
        val maxWPx = with(density) { maxWidth.toPx() }
        val maxHPx = with(density) { maxHeight.toPx() }
        val cardWPx = with(density) { 276.dp.toPx() }
        val cardHPx = with(density) { 142.dp.toPx() }
        val padPx = with(density) { 12.dp.toPx() }

        val targetX = (anchorX - cardWPx / 2f)
            .coerceIn(padPx, (maxWPx - cardWPx - padPx).coerceAtLeast(padPx))
        val targetY = (anchorY - cardHPx / 2f)
            .coerceIn(padPx, (maxHPx - cardHPx - padPx).coerceAtLeast(padPx))

        Column(
            modifier = Modifier
                .offset { IntOffset(targetX.roundToInt(), targetY.roundToInt()) }
                .width(276.dp)
                .floatingBar(RoundedCornerShape(20.dp))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {},
                )
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                QuickPaletteButton(
                    icon = XnotesIcons.edit,
                    label = "Bút",
                    selected = activeTool == Tool.PEN,
                ) { select(Tool.PEN) }
                QuickPaletteButton(
                    icon = XnotesIcons.highlight,
                    label = "Highlight",
                    selected = activeTool == Tool.HIGHLIGHTER,
                ) { select(Tool.HIGHLIGHTER) }
                QuickPaletteButton(
                    icon = XnotesIcons.eraser,
                    label = "Tẩy",
                    selected = activeTool == Tool.ERASER,
                ) { select(Tool.ERASER) }
                QuickPaletteButton(
                    icon = XnotesIcons.lasso,
                    label = "Lasso",
                    selected = activeTool == Tool.LASSO,
                ) { select(Tool.LASSO) }
                QuickPaletteButton(
                    icon = XnotesIcons.scissors,
                    label = if (isCanvas) "Pan" else "Chụp",
                    selected = if (isCanvas) activeTool == Tool.PAN else activeTool == Tool.SCREENSHOT,
                ) { select(if (isCanvas) Tool.PAN else Tool.SCREENSHOT) }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuickPalettePill(XnotesIcons.undo, "Undo", Modifier.weight(1f)) { undo() }
                QuickPalettePill(XnotesIcons.redo, "Redo", Modifier.weight(1f)) { redo() }
                QuickPalettePill(XnotesIcons.image, "Dán ảnh", Modifier.weight(1.25f)) { pasteImage() }
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accent.toComposeColor().copy(alpha = 0.2f))
                        .border(1.dp, palette.accent.toComposeColor().copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onOpenLifeOs()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            XnotesIcons.magicWand,
                            contentDescription = "LifeOS AI",
                            tint = palette.accent.toComposeColor(),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (queuedCount > 0) "AI ($queuedCount)" else "AI",
                            color = palette.accent.toComposeColor(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPaletteButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    val accent = palette.accent.toComposeColor()
    val bg = if (selected) accent.copy(alpha = 0.22f) else Color.Transparent
    val fg = if (selected) accent else palette.text.toComposeColor()
    Column(
        modifier = Modifier
            .width(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
        Text(label, color = fg, fontSize = 9.5.sp, maxLines = 1)
    }
}

@Composable
private fun QuickPalettePill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    val fg = palette.text.toComposeColor()
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.text.toComposeColor().copy(alpha = 0.08f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(15.dp))
            Text(label, color = fg, fontSize = 10.5.sp, maxLines = 1)
        }
    }
}

/**
 * Compact floating button at bottom-end so the user can open LifeOS Study & Wiki anytime by tap.
 */
@Composable
internal fun LifeOsFloatingButton(
    queuedCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val accent = palette.accent.toComposeColor()
    Row(
        modifier = modifier
            .floatingBar(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(XnotesIcons.magicWand, contentDescription = "LifeOS AI", tint = accent, modifier = Modifier.size(17.dp))
        Text(
            text = if (queuedCount > 0) "AI ($queuedCount)" else "AI",
            color = palette.text.toComposeColor(),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * In-app WebView overlay loading LifeOS Study & Wiki (?embed=study) without leaving xnotes.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun LifeOsWebViewOverlay(
    apiUrl: String,
    apiKey: String,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalPalette.current
    val needsKey = apiKey.isBlank() && !LifeOsClient.isLocalUrl(apiUrl)
    val url = remember(apiUrl, apiKey) { LifeOsClient.studyEmbedUrl(apiUrl, apiKey) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClose,
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(palette.desk.toComposeColor())
                .border(1.dp, palette.border.toComposeColor(), RoundedCornerShape(20.dp))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {},
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panel.toComposeColor())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    XnotesIcons.magicWand,
                    contentDescription = null,
                    tint = palette.accent.toComposeColor(),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "LifeOS Study & Wiki",
                    color = palette.text.toComposeColor(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { reloadNonce++ }, modifier = Modifier.size(38.dp)) {
                    Icon(XnotesIcons.sync, contentDescription = "Reload", tint = palette.text.toComposeColor(), modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { onClose(); onOpenSettings() }, modifier = Modifier.size(38.dp)) {
                    Icon(XnotesIcons.settings, contentDescription = "Settings", tint = palette.text.toComposeColor(), modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onClose, modifier = Modifier.size(38.dp)) {
                    Icon(XnotesIcons.close, contentDescription = "Close", tint = palette.text.toComposeColor(), modifier = Modifier.size(20.dp))
                }
            }

            if (needsKey) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            "Chưa nhập LIFEOS_API_KEY",
                            color = palette.text.toComposeColor(),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Mở Preferences → Sync → LifeOS AI & S Pen để điền API URL và LIFEOS_API_KEY từ .env.local.",
                            color = palette.textDim.toComposeColor(),
                            fontSize = 13.sp,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accent.toComposeColor())
                                .clickable { onClose(); onOpenSettings() }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                        ) {
                            Text("Mở cài đặt", color = palette.onAccent.toComposeColor(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            webViewClient = WebViewClient()
                            tag = 0
                            loadUrl(url)
                        }
                    },
                    update = { webView ->
                        val prev = webView.tag as? Int ?: 0
                        if (prev != reloadNonce) {
                            webView.tag = reloadNonce
                            webView.loadUrl(url)
                        }
                    },
                )
            }
        }
    }
}
