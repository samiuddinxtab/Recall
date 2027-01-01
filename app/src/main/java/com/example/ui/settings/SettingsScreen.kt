package com.example.ui.settings

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoDelete
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Exposure
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.domain.AppSettings
import com.example.domain.DecimalPrecision
import com.example.domain.HistoryAutoDelete
import com.example.domain.OneHandedSide
import com.example.domain.SecondaryKeyAction
import com.example.domain.SeparatorStyle
import com.example.domain.ThemeMode
import com.example.ui.CalculatorAction
import com.example.ui.components.LocalTactileFeedback
import com.example.ui.components.SoundOutputStatus
import com.example.ui.components.TactileEffect
import com.example.ui.theme.ThemeSwatch
import com.example.ui.theme.themeSwatchFor

/**
 * Full-screen Material 3 Settings view covering appearance, feedback, formatting,
 * history behavior, and display options.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onAction: (CalculatorAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    applyWindowInsets: Boolean = true,
    onReplayTour: (() -> Unit)? = null,
    onOpenAbout: (() -> Unit)? = null
) {
    BackHandler(onBack = onNavigateBack)

    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showPrecisionDialog by rememberSaveable { mutableStateOf(false) }
    var showSeparatorDialog by rememberSaveable { mutableStateOf(false) }
    var showAutoDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showOneHandedSideDialog by rememberSaveable { mutableStateOf(false) }
    var showSecondaryKeyDialog by rememberSaveable { mutableStateOf(false) }

    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicColorAllowed = supportsDynamicColor && !settings.themeMode.isCuratedPalette
    val systemDark = isSystemInDarkTheme()
    val view = LocalView.current
    val tactile = LocalTactileFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var soundOutputStatus by remember(tactile, settings.soundEnabled) {
        mutableStateOf(tactile?.soundStatus() ?: SoundOutputStatus.READY)
    }

    DisposableEffect(lifecycleOwner, tactile, settings.soundEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                soundOutputStatus = tactile?.soundStatus() ?: SoundOutputStatus.READY
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentWindowInsets = if (applyWindowInsets) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.title_settings),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                actions = {
                    if (onOpenAbout != null) {
                        IconButton(
                            onClick = onOpenAbout,
                            modifier = Modifier.testTag("action_open_about")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.cd_open_about)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                windowInsets = if (applyWindowInsets) TopAppBarDefaults.windowInsets else WindowInsets(0, 0, 0, 0)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Appearance section
                SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                    SettingsChoiceRow(
                        icon = Icons.Outlined.Palette,
                        title = stringResource(R.string.setting_theme),
                        valueLabel = themeModeLabel(settings.themeMode),
                        onClick = { showThemeDialog = true },
                        tag = "setting_theme_row",
                        trailing = {
                            if (!settings.dynamicColor || settings.themeMode.isCuratedPalette) {
                                PaletteSwatchRow(
                                    swatch = themeSwatchFor(settings.themeMode, systemDark),
                                    dotSizeDp = 12
                                )
                            }
                        }
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.BrightnessAuto,
                        title = stringResource(R.string.setting_dynamic_color),
                        subtitle = when {
                            !supportsDynamicColor -> stringResource(R.string.setting_dynamic_color_unavailable)
                            settings.themeMode.isCuratedPalette -> stringResource(R.string.setting_dynamic_color_curated)
                            else -> stringResource(R.string.setting_dynamic_color_desc)
                        },
                        checked = settings.dynamicColor && dynamicColorAllowed,
                        enabled = dynamicColorAllowed,
                        onCheckedChange = { onAction(CalculatorAction.SetDynamicColor(it)) },
                        tag = "setting_dynamic_color_switch"
                    )
                }

                // Feedback section
                SettingsSection(title = stringResource(R.string.settings_section_feedback)) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Vibration,
                        title = stringResource(R.string.setting_haptics),
                        subtitle = stringResource(R.string.setting_haptics_desc),
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { enabled ->
                            onAction(CalculatorAction.SetHapticsEnabled(enabled))
                            if (enabled) {
                                tactile?.performHaptic(
                                    enabled = true,
                                    effect = TactileEffect.CLICK,
                                    fallbackView = view
                                )
                            }
                        },
                        tag = "setting_haptics_switch"
                    )
                    SettingsDivider()
                    val soundSubtitle = if (settings.soundEnabled) {
                        when (soundOutputStatus) {
                            SoundOutputStatus.RINGER_SILENT_OR_VIBRATE -> {
                                "${stringResource(R.string.setting_sound_desc)}\n${stringResource(R.string.setting_sound_hint_ringer_muted)}"
                            }
                            SoundOutputStatus.MEDIA_VOLUME_ZERO -> {
                                "${stringResource(R.string.setting_sound_desc)}\n${stringResource(R.string.setting_sound_hint_volume_zero)}"
                            }
                            SoundOutputStatus.READY -> stringResource(R.string.setting_sound_desc)
                        }
                    } else {
                        stringResource(R.string.setting_sound_desc)
                    }
                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Outlined.VolumeUp,
                        title = stringResource(R.string.setting_sound),
                        subtitle = soundSubtitle,
                        checked = settings.soundEnabled,
                        onCheckedChange = { enabled ->
                            onAction(CalculatorAction.SetSoundEnabled(enabled))
                            if (enabled) {
                                soundOutputStatus = tactile?.soundStatus() ?: SoundOutputStatus.READY
                                tactile?.playSound(enabled = true, accent = true)
                            }
                        },
                        tag = "setting_sound_switch"
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Animation,
                        title = stringResource(R.string.setting_memory_pulse),
                        subtitle = stringResource(R.string.setting_memory_pulse_desc),
                        checked = settings.memoryPulseEnabled,
                        onCheckedChange = { onAction(CalculatorAction.SetMemoryPulseEnabled(it)) },
                        tag = "setting_memory_pulse_switch"
                    )
                }

                // Formatting section
                SettingsSection(title = stringResource(R.string.settings_section_formatting)) {
                    SettingsChoiceRow(
                        icon = Icons.Outlined.Pin,
                        title = stringResource(R.string.setting_precision),
                        valueLabel = precisionLabel(settings.decimalPrecision),
                        onClick = { showPrecisionDialog = true },
                        tag = "setting_precision_row"
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        icon = Icons.Outlined.FormatListNumbered,
                        title = stringResource(R.string.setting_thousands_separator),
                        valueLabel = separatorLabel(settings.separatorStyle),
                        onClick = { showSeparatorDialog = true },
                        tag = "setting_separator_row"
                    )
                }

                // History section
                SettingsSection(title = stringResource(R.string.settings_section_history)) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.History,
                        title = stringResource(R.string.setting_history_enabled),
                        subtitle = stringResource(R.string.setting_history_enabled_desc),
                        checked = settings.historyEnabled,
                        onCheckedChange = { onAction(CalculatorAction.SetHistoryEnabled(it)) },
                        tag = "setting_history_enabled_switch"
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        icon = Icons.Outlined.AutoDelete,
                        title = stringResource(R.string.setting_auto_delete),
                        valueLabel = autoDeleteLabel(settings.historyAutoDelete),
                        onClick = { showAutoDeleteDialog = true },
                        tag = "setting_auto_delete_row"
                    )
                }

                // Display section
                SettingsSection(title = stringResource(R.string.settings_section_display)) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.LightMode,
                        title = stringResource(R.string.setting_keep_screen_on),
                        subtitle = stringResource(R.string.setting_keep_screen_on_desc),
                        checked = settings.keepScreenOn,
                        onCheckedChange = { onAction(CalculatorAction.SetKeepScreenOn(it)) },
                        tag = "setting_keep_screen_on_switch"
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        icon = Icons.Rounded.SwapHoriz,
                        title = stringResource(R.string.setting_one_handed_side),
                        valueLabel = oneHandedSideLabel(settings.oneHandedSide),
                        onClick = { showOneHandedSideDialog = true },
                        tag = "setting_one_handed_side_row"
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        icon = Icons.Outlined.Exposure,
                        title = stringResource(R.string.setting_secondary_key),
                        valueLabel = secondaryKeyLabel(settings.secondaryKeyAction),
                        onClick = { showSecondaryKeyDialog = true },
                        tag = "setting_secondary_key_row"
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Pin,
                        title = stringResource(R.string.setting_separate_decimal_key),
                        subtitle = stringResource(R.string.setting_separate_decimal_key_desc),
                        checked = settings.separateDecimalKey,
                        onCheckedChange = { onAction(CalculatorAction.SetSeparateDecimalKey(it)) },
                        tag = "setting_separate_decimal_key_switch"
                    )
                    SettingsDivider()
                    val isKeycapTheme = settings.themeMode == ThemeMode.TACTILE_KEYCAP
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Brush,
                        title = stringResource(R.string.setting_vector_keycap_glyphs),
                        subtitle = if (isKeycapTheme) {
                            stringResource(R.string.setting_vector_keycap_glyphs_desc)
                        } else {
                            stringResource(R.string.setting_vector_keycap_glyphs_inactive)
                        },
                        checked = settings.useVectorKeycapGlyphs,
                        enabled = isKeycapTheme,
                        onCheckedChange = { onAction(CalculatorAction.SetUseVectorKeycapGlyphs(it)) },
                        tag = "setting_vector_keycap_glyphs_switch"
                    )
                }

                if (onReplayTour != null) {
                    SettingsSection(title = stringResource(R.string.settings_section_guide)) {
                        SettingsChoiceRow(
                            icon = Icons.AutoMirrored.Outlined.HelpOutline,
                            title = stringResource(R.string.setting_replay_tour),
                            valueLabel = stringResource(R.string.setting_replay_tour_desc),
                            onClick = onReplayTour,
                            tag = "setting_replay_tour_row"
                        )
                    }
                }

                if (onOpenAbout != null) {
                    SettingsSection(title = stringResource(R.string.settings_section_about)) {
                        SettingsChoiceRow(
                            icon = Icons.Outlined.Info,
                            title = stringResource(R.string.setting_about),
                            valueLabel = stringResource(R.string.setting_about_desc),
                            onClick = onOpenAbout,
                            tag = "setting_about_row"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showThemeDialog) {
        ThemePickerDialog(
            selected = settings.themeMode,
            systemDark = systemDark,
            onSelect = {
                onAction(CalculatorAction.SetThemeMode(it))
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showPrecisionDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.setting_precision),
            options = DecimalPrecision.entries,
            selected = settings.decimalPrecision,
            labelFor = { precisionLabel(it) },
            optionTagFor = { "precision_option_${it.name.lowercase()}" },
            onSelect = {
                onAction(CalculatorAction.SetDecimalPrecision(it))
                showPrecisionDialog = false
            },
            onDismiss = { showPrecisionDialog = false }
        )
    }

    if (showSeparatorDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.setting_thousands_separator),
            options = SeparatorStyle.entries,
            selected = settings.separatorStyle,
            labelFor = { separatorLabel(it) },
            onSelect = {
                onAction(CalculatorAction.SetSeparatorStyle(it))
                showSeparatorDialog = false
            },
            onDismiss = { showSeparatorDialog = false }
        )
    }

    if (showAutoDeleteDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.setting_auto_delete),
            options = HistoryAutoDelete.entries,
            selected = settings.historyAutoDelete,
            labelFor = { autoDeleteLabel(it) },
            onSelect = {
                onAction(CalculatorAction.SetHistoryAutoDelete(it))
                showAutoDeleteDialog = false
            },
            onDismiss = { showAutoDeleteDialog = false }
        )
    }

    if (showOneHandedSideDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.setting_one_handed_side),
            options = OneHandedSide.entries,
            selected = settings.oneHandedSide,
            labelFor = { oneHandedSideLabel(it) },
            onSelect = {
                onAction(CalculatorAction.SetOneHandedSide(it))
                showOneHandedSideDialog = false
            },
            onDismiss = { showOneHandedSideDialog = false }
        )
    }

    if (showSecondaryKeyDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.setting_secondary_key),
            options = SecondaryKeyAction.entries,
            selected = settings.secondaryKeyAction,
            labelFor = { secondaryKeyLabel(it) },
            optionTagFor = { "secondary_key_option_${it.name.lowercase()}" },
            onSelect = {
                onAction(CalculatorAction.SetSecondaryKeyAction(it))
                showSecondaryKeyDialog = false
            },
            onDismiss = { showSecondaryKeyDialog = false }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 56.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    )
}

@Composable
private fun SettingsChoiceRow(
    icon: ImageVector,
    title: String,
    valueLabel: String,
    onClick: () -> Unit,
    tag: String,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            },
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                }
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                }
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled
        )
    }
}

@Composable
private fun <T> SingleChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelFor: @Composable (T) -> String,
    optionTagFor: ((T) -> String)? = null,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { option ->
                    val isSelected = option == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = isSelected,
                                onClick = { onSelect(option) },
                                role = Role.RadioButton
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .let { base ->
                                val tag = optionTagFor?.invoke(option)
                                if (tag != null) base.testTag(tag) else base
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = labelFor(option),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun PaletteSwatchRow(
    swatch: ThemeSwatch,
    dotSizeDp: Int = 11,
    modifier: Modifier = Modifier
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = swatch.canvas,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SwatchDot(color = swatch.digit, sizeDp = dotSizeDp, borderColor = borderColor)
            SwatchDot(color = swatch.operator, sizeDp = dotSizeDp, borderColor = borderColor)
            SwatchDot(color = swatch.clear, sizeDp = dotSizeDp, borderColor = borderColor)
            SwatchDot(color = swatch.equals, sizeDp = dotSizeDp, borderColor = borderColor)
        }
    }
}

@Composable
private fun SwatchDot(
    color: androidx.compose.ui.graphics.Color,
    sizeDp: Int,
    borderColor: androidx.compose.ui.graphics.Color
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(color)
            .border(0.75.dp, borderColor, CircleShape)
    )
}

@Composable
private fun ThemePickerDialog(
    selected: ThemeMode,
    systemDark: Boolean,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.setting_theme)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    val isSelected = mode == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .selectable(
                                selected = isSelected,
                                onClick = { onSelect(mode) },
                                role = Role.RadioButton
                            )
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                            .testTag("theme_option_${mode.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = themeModeLabel(mode),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = themeModeDescription(mode),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        PaletteSwatchRow(
                            swatch = themeSwatchFor(mode, systemDark),
                            dotSizeDp = 10
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun themeModeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
    ThemeMode.DARK -> stringResource(R.string.theme_dark)
    ThemeMode.AMOLED -> stringResource(R.string.theme_amoled)
    ThemeMode.BRAUN -> stringResource(R.string.theme_braun)
    ThemeMode.NORDIC_SLATE -> stringResource(R.string.theme_nordic_slate)
    ThemeMode.OBSIDIAN_AMBER -> stringResource(R.string.theme_obsidian_amber)
    ThemeMode.TACTILE_KEYCAP -> stringResource(R.string.theme_tactile_keycap)
}

@Composable
private fun themeModeDescription(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(R.string.theme_system_desc)
    ThemeMode.LIGHT -> stringResource(R.string.theme_light_desc)
    ThemeMode.DARK -> stringResource(R.string.theme_dark_desc)
    ThemeMode.AMOLED -> stringResource(R.string.theme_amoled_desc)
    ThemeMode.BRAUN -> stringResource(R.string.theme_braun_desc)
    ThemeMode.NORDIC_SLATE -> stringResource(R.string.theme_nordic_slate_desc)
    ThemeMode.OBSIDIAN_AMBER -> stringResource(R.string.theme_obsidian_amber_desc)
    ThemeMode.TACTILE_KEYCAP -> stringResource(R.string.theme_tactile_keycap_desc)
}

@Composable
private fun precisionLabel(precision: DecimalPrecision): String = when (precision) {
    DecimalPrecision.WHOLE -> stringResource(R.string.precision_whole)
    DecimalPrecision.UP_TO_2 -> stringResource(R.string.precision_up_to_2)
    DecimalPrecision.UP_TO_3 -> stringResource(R.string.precision_up_to_3)
    DecimalPrecision.FIXED_2 -> stringResource(R.string.precision_2)
    DecimalPrecision.FIXED_4 -> stringResource(R.string.precision_4)
    DecimalPrecision.FIXED_6 -> stringResource(R.string.precision_6)
    DecimalPrecision.FIXED_8 -> stringResource(R.string.precision_8)
    DecimalPrecision.AUTO -> stringResource(R.string.precision_auto)
}

@Composable
private fun separatorLabel(style: SeparatorStyle): String = when (style) {
    SeparatorStyle.INDIAN -> stringResource(R.string.separator_indian)
    SeparatorStyle.LOCALE -> stringResource(R.string.separator_locale)
    SeparatorStyle.COMMA -> stringResource(R.string.separator_comma)
    SeparatorStyle.SPACE -> stringResource(R.string.separator_space)
    SeparatorStyle.PERIOD -> stringResource(R.string.separator_period)
    SeparatorStyle.NONE -> stringResource(R.string.separator_none)
}

@Composable
private fun autoDeleteLabel(policy: HistoryAutoDelete): String = when (policy) {
    HistoryAutoDelete.NEVER -> stringResource(R.string.auto_delete_never)
    HistoryAutoDelete.DAYS_7 -> stringResource(R.string.auto_delete_7)
    HistoryAutoDelete.DAYS_30 -> stringResource(R.string.auto_delete_30)
}

@Composable
private fun oneHandedSideLabel(side: OneHandedSide): String = when (side) {
    OneHandedSide.RIGHT -> stringResource(R.string.one_handed_side_right)
    OneHandedSide.LEFT -> stringResource(R.string.one_handed_side_left)
}

@Composable
private fun secondaryKeyLabel(action: SecondaryKeyAction): String = when (action) {
    SecondaryKeyAction.PARENTHESES -> stringResource(R.string.secondary_key_parentheses)
    SecondaryKeyAction.PLUS_MINUS -> stringResource(R.string.secondary_key_plus_minus)
}
