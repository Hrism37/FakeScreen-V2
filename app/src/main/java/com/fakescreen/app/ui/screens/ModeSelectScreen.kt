package com.fakescreen.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fakescreen.app.core.ScreenMode
import com.fakescreen.app.ui.components.Motion
import com.fakescreen.app.ui.components.PrimaryButton
import com.fakescreen.app.ui.components.pressScale
import com.fakescreen.app.ui.components.SectionCard
import com.fakescreen.app.ui.components.TopBar
import com.fakescreen.app.ui.theme.Accent
import com.fakescreen.app.ui.theme.Ink
import com.fakescreen.app.ui.theme.Line
import com.fakescreen.app.ui.theme.Panel
import com.fakescreen.app.ui.theme.TextPrimary
import com.fakescreen.app.ui.theme.TextSecondary
import com.fakescreen.app.ui.theme.Warn

@Composable
fun ModeSelectScreen(
    current: ScreenMode,
    onSelect: (ScreenMode) -> Unit,
    onBack: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            TopBar(title = "默认模式", onBack = onBack)
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "修改只影响下一次会话。",
                    color = TextSecondary,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(18.dp))
                ModeCard(
                    mode = ScreenMode.PURE_BLACK,
                    tag = "OLED",
                    description = "全屏纯黑，OLED 黑色像素不发光。不修改系统亮度。",
                    bullets = listOf(
                        "只需悬浮窗权限",
                        "保持进入前的亮度",
                        "适合所有屏幕",
                    ),
                    selected = current == ScreenMode.PURE_BLACK,
                    onClick = { onSelect(ScreenMode.PURE_BLACK) },
                )
                Spacer(Modifier.height(14.dp))
                ModeCard(
                    mode = ScreenMode.DIM,
                    tag = "LCD / OLED",
                    description = "纯黑基础上尽可能降低亮度，减少背光漏光。",
                    bullets = listOf(
                        "优先窗口级亮度",
                        "退出时恢复原值",
                        "失败自动降级为纯黑",
                    ),
                    selected = current == ScreenMode.DIM,
                    onClick = { onSelect(ScreenMode.DIM) },
                )
                Spacer(Modifier.height(14.dp))
                ModeCard(
                    mode = ScreenMode.TRUE_OFF,
                    tag = "SHIZUKU",
                    description = "通过 Shizuku 执行系统电源键，真正熄灭屏幕。",
                    bullets = listOf(
                        "需要 Shizuku 已授权",
                        "锁屏仍由系统管理",
                        "不可用时降级为纯黑",
                    ),
                    selected = current == ScreenMode.TRUE_OFF,
                    onClick = { onSelect(ScreenMode.TRUE_OFF) },
                )
                Spacer(Modifier.height(18.dp))
                SectionCard {
                    Text(
                        text = "亮度最低不会设为 0：窗口 1%，系统最低 4/255。",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }
                Spacer(Modifier.height(22.dp))
                PrimaryButton(text = "完成", onClick = onBack)
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}

@Composable
private fun ModeCard(
    mode: ScreenMode,
    tag: String,
    description: String,
    bullets: List<String>,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val borderColor by animateColorAsState(
        targetValue = if (selected) Accent else Line,
        animationSpec = tween(Motion.FADE_MS),
        label = "border",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 1.5.dp else 1.dp,
        animationSpec = tween(Motion.FADE_MS),
        label = "borderWidth",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) Panel else Panel.copy(alpha = 0.75f))
            .border(
                width = borderWidth,
                color = borderColor,
                shape = RoundedCornerShape(22.dp),
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = mode.title,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.size(10.dp))
                    Text(
                        text = tag,
                        color = Accent,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Accent.copy(alpha = 0.12f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = description,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }
            Spacer(Modifier.size(14.dp))
            SelectionMark(selected)
        }
        Spacer(Modifier.height(14.dp))
        bullets.forEach { bullet ->
            Row(
                modifier = Modifier.padding(vertical = 3.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    Modifier
                        .padding(top = 6.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (selected) Accent else TextSecondary)
                )
                Spacer(Modifier.size(9.dp))
                Text(
                    text = bullet,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            }
        }
        if (mode == ScreenMode.DIM) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "部分机型会忽略窗口亮度，可在设置里开启系统级备用。",
                color = Warn,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
        }
    }
}

@Composable
private fun SelectionMark(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .border(1.5.dp, if (selected) Accent else Line, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.animation.AnimatedVisibility(visible = selected) {
            Box(
                Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(Accent)
            )
        }
    }
}
