package com.deepseek.worklist.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.deepseek.worklist.data.Task

/**
 * 「下一步」：为这条活接一个新阶段，风格与柔光通透大圆角卡片与悬浮输入岛完全统一。
 */
@Composable
fun NextStepDialog(
    current: Task,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var text by rememberSaveable(current.id) { mutableStateOf("") }
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    fun submit() {
        if (text.isBlank()) return
        onCreate(text)
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerLowest,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f)),
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "下一步",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.primary.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = "第 " + (current.stage + 1) + " 步",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // 柔和引用条：标明承接自哪一条任务
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = colors.surfaceContainer.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(14.dp)
                                .background(colors.primary, RoundedCornerShape(3.dp)),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // 柔和圆角输入区（与底部悬浮输入岛统一）
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceContainer.copy(alpha = 0.85f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (focused) {
                                colors.primary.copy(alpha = 0.55f)
                            } else {
                                colors.outlineVariant.copy(alpha = 0.65f)
                            },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 84.dp)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            if (text.isEmpty()) {
                                Text(
                                    text = "写下接下来要做什么…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                                )
                            }
                            BasicTextField(
                                value = text,
                                onValueChange = { text = it },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 4,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(colors.primary),
                                interactionSource = interactionSource,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { submit() }),
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "新建的这一条会落在今天；原来那条退到「全流程」里，不再占列表。",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                    )
                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(
                                text = "取消",
                                color = colors.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        val enabled = text.isNotBlank()
                        Surface(
                            onClick = { submit() },
                            enabled = enabled,
                            shape = RoundedCornerShape(999.dp),
                            color = if (enabled) colors.primary else colors.surfaceContainer,
                            contentColor = if (enabled) colors.onPrimary else colors.onSurfaceVariant.copy(alpha = 0.45f),
                        ) {
                            Text(
                                text = "创建",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
