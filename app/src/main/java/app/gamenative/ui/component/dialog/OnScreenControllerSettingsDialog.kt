package app.gamenative.ui.component.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.gamenative.R
import app.gamenative.PluviaApp
import app.gamenative.PrefManager
import com.winlator.inputcontrols.ControlElement
import com.winlator.inputcontrols.NexusTouchTuning
import com.winlator.inputcontrols.NexusHaptics
import app.gamenative.ui.util.SnackbarManager
import kotlin.math.roundToInt
import com.winlator.widget.InputControlsView
import app.gamenative.ui.component.RingIconButton
import app.gamenative.ui.component.focusOnOpen
import com.winlator.inputcontrols.ControlsProfile
import java.util.Locale

internal val DEFAULT_MOUSE_SPEED = ControlsProfile.DEFAULT_CURSOR_SPEED
internal const val MIN_MOUSE_SPEED = 0.1f
internal const val MAX_MOUSE_SPEED = 3.0f

internal fun mouseSpeedOrDefault(value: Float): Float {
    return value.takeIf { it.isFinite() && it > 0f } ?: DEFAULT_MOUSE_SPEED
}

internal fun mouseSpeedForSlider(value: Float): Float {
    return mouseSpeedOrDefault(value).coerceIn(MIN_MOUSE_SPEED, MAX_MOUSE_SPEED)
}

internal fun mouseSpeedForSave(initialValue: Float, editedValue: Float, wasEdited: Boolean): Float {
    return if (wasEdited) mouseSpeedForSlider(editedValue) else mouseSpeedOrDefault(initialValue)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnScreenControllerSettingsDialog(
    initialCursorSpeed: Float,
    onDismiss: () -> Unit,
    onSave: (Float) -> Unit,
) {
    var cursorSpeed by remember(initialCursorSpeed) {
        mutableFloatStateOf(mouseSpeedForSlider(initialCursorSpeed))
    }
    var cursorSpeedWasEdited by remember(initialCursorSpeed) { mutableStateOf(false) }
    val locale = Locale.getDefault()
    val context = LocalContext.current
    val controlsView = PluviaApp.inputControlsView
    val profile = controlsView?.profile
    val initialTuning = remember(profile) { NexusTouchTuning.load(context, profile) }
    var touchSensitivity by remember(profile) { mutableFloatStateOf(initialTuning.sensitivity) }
    var deadzone by remember(profile) { mutableFloatStateOf(initialTuning.deadzone) }
    var dpadThreshold by remember(profile) { mutableFloatStateOf(initialTuning.dpadThreshold) }
    var touchEdited by remember(profile) { mutableStateOf(false) }
    var sizeMultiplier by remember(profile) { mutableFloatStateOf(1f) }
    var verticalOffset by remember(profile) { mutableFloatStateOf(0f) }
    var hapticLevel by remember { mutableFloatStateOf(NexusHaptics.level(context).toFloat()) }
    var opacity by remember { mutableFloatStateOf(controlsView?.overlayOpacity ?: InputControlsView.DEFAULT_OVERLAY_OPACITY) }
    var opacityEdited by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.on_screen_controller_settings),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    navigationIcon = {
                        RingIconButton(onClick = onDismiss, modifier = Modifier.focusOnOpen()) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                        }
                    },
                    actions = {
                        RingIconButton(
                            onClick = {
                                cursorSpeed = DEFAULT_MOUSE_SPEED
                                cursorSpeedWasEdited = true
                                touchSensitivity = 1f
                                deadzone = 0.15f
                                dpadThreshold = 0.30f
                                touchEdited = true
                                sizeMultiplier = 1f
                                verticalOffset = 0f
                                hapticLevel = 2f
                                opacity = InputControlsView.DEFAULT_OVERLAY_OPACITY
                                opacityEdited = true
                            },
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.reset_mouse_speed),
                            )
                        }
                        RingIconButton(
                            onClick = {
                                if (profile != null && controlsView != null) {
                                    if (sizeMultiplier != 1f || verticalOffset != 0f) {
                                        val elements = profile.elements.filter {
                                            it.type in setOf(ControlElement.Type.BUTTON, ControlElement.Type.D_PAD, ControlElement.Type.STICK)
                                        }
                                        val snapshot = elements.map { Triple(it, it.scale, it.y.toInt()) }
                                        val height = controlsView.height
                                        if (height <= 0) {
                                            SnackbarManager.show(context.getString(R.string.nexus_layout_save_failed))
                                            return@RingIconButton
                                        }
                                        if (sizeMultiplier != 1f) elements.forEach {
                                            it.scale = (it.scale * sizeMultiplier).coerceIn(0.25f, 3f)
                                        }
                                        if (verticalOffset != 0f && elements.isNotEmpty()) {
                                            val top = elements.minOf { it.boundingBox.top }
                                            val bottom = elements.maxOf { it.boundingBox.bottom }
                                            val minShift = -top
                                            val maxShift = height - bottom
                                            val delta = if (minShift <= maxShift) (height * verticalOffset).roundToInt().coerceIn(minShift, maxShift) else 0
                                            elements.forEach { it.setY(it.y.toInt() + delta) }
                                        }
                                        if (!profile.save()) {
                                            snapshot.forEach { (element, scale, y) -> element.scale = scale; element.setY(y) }
                                            controlsView.invalidate()
                                            SnackbarManager.show(context.getString(R.string.nexus_layout_save_failed))
                                            return@RingIconButton
                                        }
                                        controlsView.onControlsProfileContentChanged(false)
                                    }
                                    if (touchEdited) NexusTouchTuning.save(context, profile, touchSensitivity, deadzone, dpadThreshold)
                                    if (opacityEdited) {
                                        PrefManager.setFloat("controls_opacity", opacity)
                                        controlsView.setOverlayOpacity(opacity)
                                    }
                                    controlsView.invalidate()
                                }
                                NexusHaptics.save(context, hapticLevel.roundToInt())
                                onSave(mouseSpeedForSave(initialCursorSpeed, cursorSpeed, cursorSpeedWasEdited))
                            },
                        ) {
                            Icon(Icons.Default.Check, contentDescription = stringResource(R.string.save))
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(bottom = 16.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (profile != null) {
                    SettingsDialogSectionHeader(stringResource(R.string.nexus_touch_title))
                    SettingsSliderBlock(
                        title = stringResource(R.string.nexus_touch_size),
                        subtitle = stringResource(R.string.nexus_touch_size_desc),
                        value = sizeMultiplier,
                        valueRange = 0.60f..1.40f,
                        valueText = multiplierText(sizeMultiplier, locale),
                        onValueChange = { sizeMultiplier = it },
                    )
                    SettingsSliderBlock(
                        title = stringResource(R.string.nexus_touch_vertical),
                        subtitle = stringResource(R.string.nexus_touch_vertical_desc),
                        value = verticalOffset,
                        valueRange = -0.2f..0.2f,
                        valueText = "${(verticalOffset * 100).roundToInt()}%",
                        onValueChange = { verticalOffset = it },
                    )
                    SettingsSliderBlock(
                        title = stringResource(R.string.nexus_touch_opacity),
                        subtitle = stringResource(R.string.nexus_touch_opacity_desc),
                        value = opacity,
                        valueRange = 0.15f..1f,
                        valueText = "${(opacity * 100).toInt()}%",
                        onValueChange = { opacity = it; opacityEdited = true },
                    )
                    SettingsSliderBlock(
                        title = stringResource(R.string.nexus_touch_sensitivity),
                        subtitle = stringResource(R.string.nexus_touch_sensitivity_desc),
                        value = touchSensitivity,
                        valueRange = 0.5f..2f,
                        valueText = multiplierText(touchSensitivity, locale),
                        onValueChange = { touchSensitivity = it; touchEdited = true },
                    )
                    SettingsSliderBlock(
                        title = stringResource(R.string.nexus_touch_deadzone),
                        subtitle = stringResource(R.string.nexus_touch_deadzone_desc),
                        value = deadzone,
                        valueRange = 0f..0.4f,
                        valueText = "${(deadzone * 100).toInt()}%",
                        onValueChange = { deadzone = it; touchEdited = true },
                    )
                    SettingsSliderBlock(
                        title = stringResource(R.string.nexus_touch_dpad),
                        subtitle = stringResource(R.string.nexus_touch_dpad_desc),
                        value = dpadThreshold,
                        valueRange = 0.10f..0.60f,
                        valueText = "${(dpadThreshold * 100).toInt()}%",
                        onValueChange = { dpadThreshold = it; touchEdited = true },
                    )
                }

                SettingsDialogSectionHeader(stringResource(R.string.nexus_haptics_title))
                SettingsSliderBlock(
                    title = stringResource(R.string.nexus_haptics_level),
                    subtitle = stringResource(R.string.nexus_haptics_desc),
                    value = hapticLevel,
                    valueRange = 0f..3f,
                    valueText = stringResource(when (hapticLevel.roundToInt()) {
                        0 -> R.string.nexus_haptics_off
                        1 -> R.string.nexus_haptics_light
                        2 -> R.string.nexus_haptics_normal
                        else -> R.string.nexus_haptics_strong
                    }),
                    onValueChange = { hapticLevel = it.roundToInt().toFloat() },
                )
                SettingsDialogSectionHeader(stringResource(R.string.mouse))

                SettingsSliderBlock(
                    title = stringResource(R.string.mouse_speed),
                    subtitle = stringResource(R.string.mouse_speed_subtitle),
                    value = cursorSpeed,
                    valueRange = MIN_MOUSE_SPEED..MAX_MOUSE_SPEED,
                    valueText = multiplierText(
                        mouseSpeedForSave(initialCursorSpeed, cursorSpeed, cursorSpeedWasEdited),
                        locale,
                    ),
                    onValueChange = {
                        cursorSpeed = it
                        cursorSpeedWasEdited = true
                    },
                )
            }
        }
    }
}
