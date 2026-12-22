package com.example.notefix.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Subscript
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.OutputMode
import com.example.notefix.ui.components.ThemeTransitionVariant
import com.example.notefix.ui.theme.LocalNoteFixColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SettingsScreen(
    options: FixOptions,
    themeTransitionVariant: ThemeTransitionVariant,
    themeTransitionFromCenter: Boolean,
    onChangeOptions: (FixOptions) -> Unit,
    onSelectTransitionVariant: (ThemeTransitionVariant) -> Unit,
    onToggleTransitionFromCenter: (Boolean) -> Unit,
    onResetOptions: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val resetMessage = stringResource(R.string.snackbar_options_reset)

    val isDefault = options.outputMode == OutputMode.UNICODE &&
        options.convertScripts &&
        options.stripCitations &&
        options.formatTables &&
        options.preserveBoldItalic

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = cs.onBackground,
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_section_conversion),
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outline),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingToggleRow(
                            icon = Icons.Outlined.Subscript,
                            title = stringResource(R.string.option_scripts),
                            description = stringResource(R.string.option_scripts_desc),
                            checked = options.convertScripts,
                            testTag = "opt_scripts",
                            onToggle = {
                                onChangeOptions(options.copy(convertScripts = !options.convertScripts))
                            },
                        )
                        HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                        SettingToggleRow(
                            icon = Icons.Outlined.CleaningServices,
                            title = stringResource(R.string.option_citations),
                            description = stringResource(R.string.option_citations_desc),
                            checked = options.stripCitations,
                            testTag = "opt_citations",
                            onToggle = {
                                onChangeOptions(options.copy(stripCitations = !options.stripCitations))
                            },
                        )
                        HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                        SettingToggleRow(
                            icon = Icons.Outlined.TableChart,
                            title = stringResource(R.string.option_tables),
                            description = stringResource(R.string.option_tables_desc),
                            checked = options.formatTables,
                            testTag = "opt_tables",
                            onToggle = {
                                onChangeOptions(options.copy(formatTables = !options.formatTables))
                            },
                        )
                        HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                        SettingToggleRow(
                            icon = Icons.Outlined.FormatBold,
                            title = stringResource(R.string.option_bold_italic),
                            description = stringResource(R.string.option_bold_italic_desc),
                            checked = options.preserveBoldItalic,
                            testTag = "opt_bold_italic",
                            onToggle = {
                                onChangeOptions(options.copy(preserveBoldItalic = !options.preserveBoldItalic))
                            },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_section_appearance),
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outline),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_transition_shape),
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ThemeTransitionVariant.entries.forEach { variant ->
                                    TransitionVariantChip(
                                        variant = variant,
                                        selected = variant == themeTransitionVariant,
                                        onClick = { onSelectTransitionVariant(variant) },
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

                        SettingToggleRow(
                            icon = Icons.Outlined.CenterFocusWeak,
                            title = stringResource(R.string.settings_transition_center),
                            description = stringResource(R.string.settings_transition_center_desc),
                            checked = themeTransitionFromCenter,
                            testTag = "opt_transition_center",
                            onToggle = {
                                onToggleTransitionFromCenter(!themeTransitionFromCenter)
                            },
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onResetOptions()
                        onShowMessage(resetMessage)
                    },
                    enabled = !isDefault,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (!isDefault) cs.outline else colors.borderSubtle,
                    ),
                    modifier = Modifier.testTag("reset_options_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.reset_sample_options),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Text(
                    text = stringResource(R.string.footer_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    testTag: String,
    onToggle: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(role = Role.Switch, onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = if (checked) cs.primary else colors.textMuted,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = cs.onPrimary,
                checkedTrackColor = cs.primary,
                checkedBorderColor = cs.primary,
                uncheckedThumbColor = cs.onSurfaceVariant,
                uncheckedTrackColor = cs.surfaceVariant,
                uncheckedBorderColor = cs.outline,
            ),
        )
    }
}

@Composable
private fun TransitionVariantChip(
    variant: ThemeTransitionVariant,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(9.dp)
    val contentColor = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant

    Surface(
        shape = shape,
        color = if (selected) cs.primaryContainer else cs.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) cs.primary.copy(alpha = 0.5f) else cs.outline,
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("transition_shape_${variant.name.lowercase()}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            MiniShapeGlyph(
                variant = variant,
                color = contentColor,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = variant.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MiniShapeGlyph(
    variant: ThemeTransitionVariant,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.42f
        val stroke = Stroke(width = 1.5.dp.toPx())

        when (variant) {
            ThemeTransitionVariant.CIRCLE -> {
                drawCircle(color = color, radius = r, center = Offset(cx, cy), style = stroke)
            }
            ThemeTransitionVariant.SQUARE -> {
                val side = r * 1.75f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cx - side / 2f, cy - side / 2f),
                    size = Size(side, side),
                    cornerRadius = CornerRadius(1.5.dp.toPx()),
                    style = stroke,
                )
            }
            ThemeTransitionVariant.RECTANGLE -> {
                val rw = w * 0.88f
                val rh = h * 0.62f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cx - rw / 2f, cy - rh / 2f),
                    size = Size(rw, rh),
                    cornerRadius = CornerRadius(1.5.dp.toPx()),
                    style = stroke,
                )
            }
            ThemeTransitionVariant.TRIANGLE -> {
                val p = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r * 0.96f, cy + r * 0.78f)
                    lineTo(cx - r * 0.96f, cy + r * 0.78f)
                    close()
                }
                drawPath(path = p, color = color, style = stroke)
            }
            ThemeTransitionVariant.DIAMOND -> {
                val p = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                drawPath(path = p, color = color, style = stroke)
            }
            ThemeTransitionVariant.HEXAGON -> {
                val p = Path().apply {
                    for (i in 0 until 6) {
                        val a = -PI / 2.0 + (i * PI) / 3.0
                        val x = cx + (r * cos(a)).toFloat()
                        val y = cy + (r * sin(a)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(path = p, color = color, style = stroke)
            }
            ThemeTransitionVariant.STAR -> {
                val p = Path().apply {
                    for (i in 0 until 5) {
                        val outerA = -PI / 2.0 + (i * 2.0 * PI) / 5.0
                        val ox = cx + (r * 1.08f * cos(outerA)).toFloat()
                        val oy = cy + (r * 1.08f * sin(outerA)).toFloat()
                        if (i == 0) moveTo(ox, oy) else lineTo(ox, oy)
                        val innerA = outerA + PI / 5.0
                        val ix = cx + (r * 0.45f * cos(innerA)).toFloat()
                        val iy = cy + (r * 0.45f * sin(innerA)).toFloat()
                        lineTo(ix, iy)
                    }
                    close()
                }
                drawPath(path = p, color = color, style = stroke)
            }
        }
    }
}
