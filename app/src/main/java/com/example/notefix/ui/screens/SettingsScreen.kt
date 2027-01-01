package com.example.notefix.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Subscript
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.ViewSidebar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.notefix.data.ThemeMode
import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.OutputMode
import com.example.notefix.ui.theme.LocalNoteFixColors

@Composable
fun SettingsScreen(
    options: FixOptions,
    themeMode: ThemeMode,
    themeTransitionFromCenter: Boolean,
    verticalDockOnWide: Boolean,
    blockBorderEffectEnabled: Boolean,
    onChangeOptions: (FixOptions) -> Unit,
    onSelectThemeMode: (ThemeMode, Offset?) -> Unit,
    onToggleTransitionFromCenter: (Boolean) -> Unit,
    onToggleVerticalDockOnWide: (Boolean) -> Unit,
    onToggleBlockBorderEffect: (Boolean) -> Unit,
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
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 96.dp),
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
                    color = colors.textMuted,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    shadowElevation = 1.5.dp,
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
                    color = colors.textMuted,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    shadowElevation = 1.5.dp,
                    border = BorderStroke(1.dp, cs.outline),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ThemeModeSelectorRow(
                            selectedMode = themeMode,
                            onSelectMode = onSelectThemeMode,
                        )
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

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_section_navigation),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    shadowElevation = 1.5.dp,
                    border = BorderStroke(1.dp, cs.outline),
                ) {
                    SettingToggleRow(
                        icon = Icons.Outlined.ViewSidebar,
                        title = stringResource(R.string.settings_vertical_dock_title),
                        description = stringResource(R.string.settings_vertical_dock_desc),
                        checked = verticalDockOnWide,
                        testTag = "opt_vertical_dock_wide",
                        onToggle = {
                            onToggleVerticalDockOnWide(!verticalDockOnWide)
                        },
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_section_editor),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    shadowElevation = 1.5.dp,
                    border = BorderStroke(1.dp, cs.outline),
                ) {
                    SettingToggleRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = stringResource(R.string.settings_block_border_effect_title),
                        description = stringResource(R.string.settings_block_border_effect_desc),
                        checked = blockBorderEffectEnabled,
                        testTag = "opt_block_border_effect",
                        onToggle = {
                            onToggleBlockBorderEffect(!blockBorderEffectEnabled)
                        },
                    )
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
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (checked) cs.primaryContainer else cs.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (checked) cs.primary else colors.textMuted,
            )
        }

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
private fun ThemeModeSelectorRow(
    selectedMode: ThemeMode,
    onSelectMode: (ThemeMode, Offset?) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current

    val icon = when (selectedMode) {
        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
        ThemeMode.LIGHT -> Icons.Outlined.LightMode
        ThemeMode.DARK -> Icons.Outlined.DarkMode
    }
    val description = when (selectedMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_desc_system)
        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_desc_light)
        ThemeMode.DARK -> stringResource(R.string.settings_theme_desc_dark)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = cs.primary,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_theme_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }

        val options = listOf(
            Triple(ThemeMode.SYSTEM, R.string.settings_theme_mode_system, Icons.Outlined.BrightnessAuto),
            Triple(ThemeMode.LIGHT, R.string.settings_theme_mode_light, Icons.Outlined.LightMode),
            Triple(ThemeMode.DARK, R.string.settings_theme_mode_dark, Icons.Outlined.DarkMode),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(cs.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { (mode, labelRes, optionIcon) ->
                val isSelected = selectedMode == mode
                var segmentCenter by remember { mutableStateOf<Offset?>(null) }
                val tag = "theme_mode_${mode.name.lowercase()}"

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .onGloballyPositioned { coords ->
                            segmentCenter = coords.boundsInRoot().center
                        }
                        .semantics { selected = isSelected }
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(
                            role = Role.RadioButton,
                            onClick = { onSelectMode(mode, segmentCenter) },
                        )
                        .testTag(tag),
                    shape = RoundedCornerShape(9.dp),
                    color = if (isSelected) colors.segmentActive else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.dp, cs.outline) else null,
                    shadowElevation = if (isSelected) 1.dp else 0.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    ) {
                        Icon(
                            imageVector = optionIcon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isSelected) cs.onSurface else cs.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (isSelected) cs.onSurface else cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

