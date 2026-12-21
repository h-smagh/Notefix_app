package com.example.notefix.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.data.ClipboardHelper
import com.example.notefix.engine.NotePresets
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import com.example.notefix.ui.theme.LocalNoteFixColors
import kotlinx.coroutines.delay

@Composable
fun FixGuideScreen(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    var promptCopied by remember { mutableStateOf(false) }

    LaunchedEffect(promptCopied) {
        if (promptCopied) {
            delay(2000)
            promptCopied = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.fix_guide_title),
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onBackground,
            )
            Text(
                text = stringResource(R.string.fix_guide_intro),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = cs.onSurfaceVariant,
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 760.dp

            val tipsColumn: @Composable (Modifier) -> Unit = { mod ->
                Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    GuideTipBlock(
                        title = stringResource(R.string.fix_tip_1_title),
                        body = stringResource(R.string.fix_tip_1_body),
                    )
                    HorizontalDivider(color = cs.outline, thickness = 1.dp)
                    GuideTipBlock(
                        title = stringResource(R.string.fix_tip_2_title),
                        body = stringResource(R.string.fix_tip_2_body),
                    )
                    HorizontalDivider(color = cs.outline, thickness = 1.dp)
                    GuideTipBlock(
                        title = stringResource(R.string.fix_tip_3_title),
                        body = stringResource(R.string.fix_tip_3_body),
                    )
                }
            }

            val promptCard: @Composable (Modifier) -> Unit = { mod ->
                Surface(
                    modifier = mod,
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outline),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.prevention_prompt_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                            )
                            OutlinedButton(
                                onClick = {
                                    if (ClipboardHelper.copyPlainText(
                                            context,
                                            NotePresets.PREVENTION_PROMPT,
                                            "NoteFix Prevention Prompt",
                                        )
                                    ) {
                                        promptCopied = true
                                    }
                                },
                                border = BorderStroke(1.dp, cs.outline),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("copy_prompt_button"),
                            ) {
                                Icon(
                                    imageVector = if (promptCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (promptCopied) cs.primary else cs.onSurface,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (promptCopied) R.string.copied_prompt else R.string.copy_prompt
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (promptCopied) cs.primary else cs.onSurface,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.mathBlockBg)
                                .border(1.dp, cs.outline, RoundedCornerShape(8.dp))
                                .padding(14.dp),
                        ) {
                            Text(
                                text = NotePresets.PREVENTION_PROMPT,
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 20.sp,
                                    color = cs.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    tipsColumn(Modifier.weight(1f))
                    promptCard(Modifier.weight(1f))
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    tipsColumn(Modifier.fillMaxWidth())
                    promptCard(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun GuideTipBlock(
    title: String,
    body: String,
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = cs.onSurface,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            color = cs.onSurfaceVariant,
        )
    }
}
