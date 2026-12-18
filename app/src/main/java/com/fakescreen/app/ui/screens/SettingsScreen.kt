package com.fakescreen.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fakescreen.app.BuildConfig
import com.fakescreen.app.core.AppConstants
import com.fakescreen.app.core.AppSettings
import com.fakescreen.app.device.DeviceCompatibility
import com.fakescreen.app.shizuku.ShizukuManager
import com.fakescreen.app.ui.components.ClickableRow
import com.fakescreen.app.ui.components.SectionCard
import com.fakescreen.app.ui.components.SectionLabel
import com.fakescreen.app.ui.components.SwitchRow
import com.fakescreen.app.ui.components.TopBar
import com.fakescreen.app.ui.theme.Accent
import com.fakescreen.app.ui.theme.Bad
import com.fakescreen.app.ui.theme.Good
import com.fakescreen.app.ui.theme.Ink
import com.fakescreen.app.ui.theme.Line
import com.fakescreen.app.ui.theme.Panel
import com.fakescreen.app.ui.theme.TextPrimary
import com.fakescreen.app.ui.theme.TextSecondary
import com.fakescreen.app.ui.theme.Warn

@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasPin: Boolean,
    shizukuStatus: ShizukuManager.Status,
    shizukuDetail: String,
    deviceInfo: DeviceCompatibility.Info,
    onBack: () -> Unit,
    onOpenModes: () -> Unit,
    onChangePin: () -> Unit,
    onMaxSessionChange: (Int) -> Unit,
    onNoMaxSessionChange: (Boolean) -> Unit,
    onAutoRestoreChange: (Boolean) -> Unit,
    onVolumeShortcutStartChange: (Boolean) -> Unit,
    onVolumeShortcutStopChange: (Boolean) -> Unit,
    onFloatingBallChange: (Boolean) -> Unit,
    onOpenAccessibility: () -> Unit,
    onExperimentalAudioChange: (Boolean) -> Unit,
    coverModeSync: Boolean,
    coverKeyLabel: String?,
    onCoverModeSyncChange: (Boolean) -> Unit,
    onGlobalBrightnessChange: (Boolean) -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onOpenNotificationPermission: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onOpenBattery: () -> Unit,
    onRequestShizuku: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onOpenCompatibility: () -> Unit,
) {
    var showEmergency by remember { mutableStateOf(false) }
    var timeoutText by remember { mutableStateOf(settings.maxSessionMinutes.toString()) }
    var timeoutFocused by remember { mutableStateOf(false) }

    fun commitTimeout() {
        val minutes = timeoutText.toLongOrNull()
            ?.coerceIn(0L, Int.MAX_VALUE.toLong())
            ?.toInt() ?: 0
        timeoutText = minutes.toString()
        onMaxSessionChange(minutes)
    }

    LaunchedEffect(settings.maxSessionMinutes) {
        if (!timeoutFocused) {
            timeoutText = settings.maxSessionMinutes.toString()
        }
    }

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
            TopBar(
                title = "设置",
                onBack = {
                    commitTimeout()
                    onBack()
                },
            )
            Column(Modifier.padding(horizontal = 20.dp)) {

                SectionLabel("会话")
                SectionCard {
                    ClickableRow(
                        title = "默认模式",
                        subtitle = settings.defaultMode.title,
                        value = "修改",
                        onClick = onOpenModes,
                    )
                    HorizontalDivider(color = Line.copy(alpha = 0.6f))
                    ClickableRow(
                        title = "PIN 密码",
                        subtitle = if (hasPin) "修改需要先验证当前 PIN" else "尚未设置",
                        value = if (hasPin) "修改" else "设置",
                        valueColor = if (hasPin) TextSecondary else Warn,
                        onClick = onChangePin,
                    )
                    HorizontalDivider(color = Line.copy(alpha = 0.6f))
                    Column(Modifier.padding(vertical = 12.dp)) {
                        Text(
                            text = "最长会话时长",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = timeoutText,
                            onValueChange = { raw ->
                                timeoutText = raw.filter { it.isDigit() }.take(10)
                            },
                            enabled = !settings.noMaxSessionDuration,
                            singleLine = true,
                            label = { Text("分钟") },
                            placeholder = { Text("0 表示不自动结束") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { commitTimeout() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { state ->
                                    if (!state.isFocused && timeoutFocused) {
                                        commitTimeout()
                                    }
                                    timeoutFocused = state.isFocused
                                },
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (settings.noMaxSessionDuration) {
                                "不会自动结束。"
                            } else {
                                "单位分钟；0 表示不自动结束。"
                            },
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        SwitchRow(
                            title = "无最大会话时长",
                            subtitle = "忽略上面的分钟数。",
                            checked = settings.noMaxSessionDuration,
                            onCheckedChange = onNoMaxSessionChange,
                        )
                    }
                    HorizontalDivider(color = Line.copy(alpha = 0.6f))
                    SwitchRow(
                        title = "异常后自动恢复亮度",
                        subtitle = "重启后检查未完成会话；只恢复本应用写入的亮度。",
                        checked = settings.autoRestoreOnLaunch,
                        onCheckedChange = onAutoRestoreChange,
                    )
                }

                Spacer(Modifier.height(20.dp))
                SectionLabel("快捷操作")
                SectionCard {
                    SwitchRow(
                        title = "音量键开启",
                        subtitle = "同时按音量加和音量减。应用外生效需无障碍服务。",
                        checked = settings.volumeShortcutStartEnabled,
                        onCheckedChange = onVolumeShortcutStartChange,
                    )
                    HorizontalDivider(color = Line.copy(alpha = 0.6f))
                    SwitchRow(
                        title = "音量键关闭",
                        subtitle = "结束会话，不验证 PIN。",
                        checked = settings.volumeShortcutStopEnabled,
                        onCheckedChange = onVolumeShortcutStopChange,
                    )
                    HorizontalDivider(color = Line.copy(alpha = 0.6f))
                    ClickableRow(
                        title = "无障碍服务（应用外生效）",
                        subtitle = "只监听音量键，不读取屏幕内容。",
                        value = if (deviceInfo.volumeAccessibilityEnabled) "已开启" else "去开启",
                        valueColor = if (deviceInfo.volumeAccessibilityEnabled) Good else Warn,
                        onClick = onOpenAccessibility,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "两个开关都用同一个组合键。关闭动作不需要 PIN。",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }

                Spacer(Modifier.height(20.dp))
                SectionLabel("悬浮球")
                SectionCard {
                    SwitchRow(
                        title = "悬浮窗快捷开关",
                        subtitle = if (deviceInfo.overlayGranted) {
                            "显示在所有应用上方的悬浮球，点按开始模拟息屏；模拟息屏期间自动隐藏。"
                        } else {
                            "需要悬浮窗权限，授权后自动打开。"
                        },
                        checked = settings.floatingBallEnabled,
                        onCheckedChange = onFloatingBallChange,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "可拖动，位置会记住。开启后有常驻通知，可在通知里关闭。",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }

                Spacer(Modifier.height(20.dp))
                SectionLabel("屏幕与亮度")
                SectionCard {
                    Text(
                        text = "默认只改窗口亮度，不写系统设置。",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    SwitchRow(
                        title = "系统级亮度备用",
                        subtitle = "部分机型窗口亮度无效时使用；退出会恢复原值。",
                        checked = settings.allowGlobalBrightnessFallback,
                        onCheckedChange = onGlobalBrightnessChange,
                    )
                    if (!deviceInfo.writeSettingsGranted) {
                        HorizontalDivider(color = Line.copy(alpha = 0.6f))
                        ClickableRow(
                            title = "修改系统设置权限",
                            subtitle = "亮度备用需要",
                            value = "去授权",
                            valueColor = Warn,
                            onClick = onOpenWriteSettings,
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                SectionLabel("防自动息屏")
                SectionCard {
                    Text(
                        text = "会话期间保持屏幕点亮，因此比系统息屏耗电。",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    SwitchRow(
                        title = "实验性静音音频保活",
                        subtitle = "默认关闭；可能增加耗电，不保证生效。",
                        checked = settings.experimentalAudioKeepAwake,
                        onCheckedChange = onExperimentalAudioChange,
                    )
                }

                Spacer(Modifier.height(20.dp))
                SectionLabel("皮套模式联动")
                SectionCard {
                    SwitchRow(
                        title = "开始会话时取消皮套模式",
                        subtitle = if (coverKeyLabel != null) {
                            "结束会话时自动恢复。开关键：$coverKeyLabel"
                        } else {
                            "结束会话时自动恢复；需要 Shizuku。"
                        },
                        checked = coverModeSync,
                        onCheckedChange = onCoverModeSyncChange,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "每次打开应用都会重置为关闭。",
                        color = TextSecondary,
                        fontSize = 12.sp,
                    )
                }

                Spacer(Modifier.height(20.dp))
                SectionLabel("系统权限")
                SectionCard {
                    ClickableRow(
                        title = "悬浮窗权限",
                        subtitle = "全屏黑色覆盖层必需",
                        value = if (deviceInfo.overlayGranted) "已授权" else "去授权",
                        valueColor = if (deviceInfo.overlayGranted) Good else Bad,
                        onClick = onOpenOverlayPermission,
                    )
                    HorizontalDivider(color = Line.copy(alpha = 0.6f))
                    ClickableRow(
                        title = "通知权限",
                        subtitle = "前台服务通知",
                        value = if (deviceInfo.notificationsEnabled) "已授权" else "去授权",
                        valueColor = if (deviceInfo.notificationsEnabled) Good else Warn,
                        onClick = onOpenNotificationPermission,
                    )
                    HorizontalDivider(color = Line.copy(alpha = 0.6f))
                    ClickableRow(
                        title = "电池优化",
                        subtitle = "降低后台被清理的概率",
                        value = if (deviceInfo.batteryOptimizationIgnored) "已忽略" else "去设置",
                        valueColor = if (deviceInfo.batteryOptimizationIgnored) Good else TextSecondary,
                        onClick = onOpenBattery,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "荣耀 / MagicOS：应用启动管理 → FakeScreen → 关闭自动管理，允许自启动与后台活动。",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }

                Spacer(Modifier.height(20.dp))
                SectionLabel("Shizuku（可选）")
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "状态",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = shizukuStatus.label,
                            color = shizukuColor(shizukuStatus),
                            fontSize = 13.sp,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = shizukuDetail,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (shizukuStatus == ShizukuManager.Status.NO_PERMISSION) {
                            OutlinedButton(onClick = onRequestShizuku) {
                                Text("授权 Shizuku", fontSize = 13.sp)
                            }
                        }
                        if (shizukuStatus == ShizukuManager.Status.NOT_RUNNING ||
                            shizukuStatus == ShizukuManager.Status.NOT_INSTALLED
                        ) {
                            OutlinedButton(onClick = onOpenShizukuApp) {
                                Text("打开 Shizuku", fontSize = 13.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "用途：真熄屏、PIN 错误过多时熄屏、皮套模式开关。核心功能不依赖 Shizuku。",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }

                Spacer(Modifier.height(20.dp))
                SectionLabel("设备与兼容性")
                SectionCard {
                    ClickableRow(
                        title = deviceInfo.manufacturer + " " + deviceInfo.model,
                        subtitle = "Android ${deviceInfo.androidRelease} · API ${deviceInfo.sdkInt}" +
                            (deviceInfo.magicOsVersion?.let { " · MagicOS $it" } ?: ""),
                        value = null,
                    )
                    HorizontalDivider(color = Line.copy(alpha = 0.6f))
                    ClickableRow(
                        title = "兼容性报告",
                        subtitle = "权限、Shizuku、已知限制",
                        value = "查看",
                        onClick = onOpenCompatibility,
                    )
                }

                Spacer(Modifier.height(20.dp))
                SectionLabel("安全")
                SectionCard {
                    ClickableRow(
                        title = "紧急退出方式",
                        subtitle = "忘记 PIN 时如何退出",
                        value = "查看",
                        onClick = { showEmergency = true },
                    )
                    HorizontalDivider(color = Line.copy(alpha = 0.6f))
                    ClickableRow(
                        title = "关于 FakeScreen",
                        subtitle = "版本 ${BuildConfig.VERSION_NAME} · 不收集数据",
                        value = null,
                    )
                }

                Spacer(Modifier.height(30.dp))
            }
        }
    }

    if (showEmergency) {
        AlertDialog(
            onDismissRequest = { showEmergency = false },
            containerColor = Panel,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("紧急退出方式") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. 同时按音量加和音量减（需开启“音量键关闭”），可直接结束会话，不验证 PIN。")
                    Text("2. 长按电源键关机或重启。系统电源键始终有效，模拟息屏不会拦截。")
                    Text("3. 连接电脑执行：adb shell am force-stop com.fakescreen.app。下次打开应用时会自动检查并恢复亮度。")
                    Text("4. 等待“最长会话时长”到期，应用会自动退出并恢复亮度。")
                    Text("5. PIN 连续错误 10 次时，若 Shizuku 可用，应用会调用系统电源键真正熄屏。")
                    Text(
                        "通知栏不再提供免 PIN 的“紧急结束”，避免任何拿到通知栏的人都能绕过密码。",
                        color = TextPrimary,
                    )
                    Text(
                        "FakeScreen 不是系统锁屏，不会拦截来电、闹钟或紧急呼叫。",
                        color = TextPrimary,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showEmergency = false }) {
                    Text("知道了", color = Accent)
                }
            },
        )
    }
}

private fun shizukuColor(status: ShizukuManager.Status): Color = when (status) {
    ShizukuManager.Status.READY -> Good
    ShizukuManager.Status.NO_PERMISSION -> Warn
    ShizukuManager.Status.ERROR -> Bad
    else -> TextSecondary
}
