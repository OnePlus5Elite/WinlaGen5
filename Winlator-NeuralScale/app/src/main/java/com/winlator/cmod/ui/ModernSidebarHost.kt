package com.winlator.cmod.ui

import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.Spinner
import android.widget.TextView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.winlator.cmod.R
import com.winlator.cmod.XServerDisplayActivity
import com.winlator.cmod.contents.AdrenotoolsManager
import com.winlator.cmod.ui.container.ContainerVulkanExtensionsV2
import com.winlator.cmod.ui.container.loadContainerGpuNamesV2
import com.winlator.cmod.ui.settings.SettingChoice
import com.winlator.cmod.ui.settings.SettingMappedChoice
import com.winlator.cmod.ui.settings.SettingToggle
import com.winlator.cmod.ui.settings.SettingsCard
import com.winlator.cmod.ui.settings.SettingsDivider
import com.winlator.cmod.ui.settings.readConfig
import com.winlator.cmod.ui.settings.writeConfig
import com.winlator.cmod.ui.theme.*
import com.winlator.cmod.widget.SeekBar as LegacySlider
import com.winlator.cmod.widget.WinlatorHUD
import com.winlator.cmod.widget.hud.AfterburnerStyle
import com.winlator.cmod.widget.hud.ClassicHudStyle
import com.winlator.cmod.widget.hud.HudStyleFactory
import com.winlator.cmod.widget.hud.MangoHudStyle
import com.winlator.cmod.widget.hud.MinimalStyle
import com.winlator.cmod.widget.hud.PillStyle
import com.winlator.cmod.widget.hud.RetroStyle

// WinLite's unified rail/panel presentation, adapted to Ludashi's existing rendering,
// HUD and input bindings. The native binding tree stays attached but hidden, so backend
// listeners and their autosave/renderer-specific visibility remain authoritative.
// Runtime diagnostics use a bounded background probe; renderer bindings stay authoritative.
class ModernSidebarController internal constructor(internal val activity: XServerDisplayActivity, private val root: ViewGroup) {
    internal var selected by mutableIntStateOf(R.id.LLSubFPS)
    internal var revision by mutableIntStateOf(0)
    internal var paused by mutableStateOf(false)
    internal var opened by mutableStateOf(false)
    internal val panelRoots = listOf(R.id.LLSubGraphics, R.id.LLSubScreen, R.id.LLSubInput, R.id.LLSubFPS, R.id.LLSubTaskManager)
        .associateWith { activity.findViewById<View>(it) }
    // Coalesce control updates into one UI snapshot after the legacy widgets
    // have applied their dependent visibility/selection changes.
    private var refreshPosted = false
    internal fun refresh() {
        if (refreshPosted) return
        refreshPosted = true
        root.post {
            refreshPosted = false
            revision++
        }
    }
    internal fun select(panel: Int) {
        selected = panel
        val button = when (panel) {
            R.id.LLSubGraphics -> R.id.BTItemGraphics
            R.id.LLSubScreen -> R.id.BTItemScreen
            R.id.LLSubInput -> R.id.BTItemInput
            R.id.LLSubTaskManager -> R.id.BTItemTaskManager
            else -> R.id.BTItemFPS
        }
        activity.findViewById<View>(button)?.performClick()
        if (opened && panel == R.id.LLSubGraphics) activity.requestSidebarRuntimeStatus()
        else activity.cancelSidebarRuntimeStatus()
        refresh()
    }
    fun onRuntimeStatusChanged() { revision++ }
    fun onLocaleChanged() { revision++ }
    fun onClosed() { opened = false; activity.cancelSidebarRuntimeStatus() }
    fun onOpened(isPaused: Boolean) { opened = true; paused = isPaused; select(selected) }
    internal fun pause() { activity.findViewById<View>(R.id.BTItemPause)?.performClick(); paused = !paused }
    internal fun exit() { activity.findViewById<View>(R.id.BTItemExit)?.performClick() }
}

object ModernSidebarHost {
    @JvmStatic fun attach(activity: XServerDisplayActivity): ModernSidebarController? {
        val root = activity.findViewById<ViewGroup>(R.id.IngameSidebarRoot) ?: return null
        val controller = ModernSidebarController(activity, root)
        // Hide the complete old presentation, rather than toggling individual descendants.
        // All its IDs/listeners remain available to the Activity and binding helpers.
        for (i in 0 until root.childCount) root.getChildAt(i).visibility = View.GONE
        val host = ComposeView(activity).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { WinZOverlayTheme { Sidebar(controller) } }
        }
        root.addView(host, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        return controller
    }
}

private data class Section(val id: Int, val icon: Int, val label: Int)
private val sections = listOf(
    Section(R.id.LLSubGraphics, R.drawable.ic_sidebar_gpu, R.string.ui_rendering),
    Section(R.id.LLSubScreen, R.drawable.ic_sidebar_effects, R.string.ui_screen),
    Section(R.id.LLSubInput, R.drawable.icon_mouse, R.string.ui_input),
    Section(R.id.LLSubFPS, R.drawable.ic_sidebar_performance, R.string.ui_hud),
    Section(R.id.LLSubTaskManager, R.drawable.ic_sidebar_task_manager, R.string.ui_task_manager)
)

@Composable
private fun Sidebar(state: ModernSidebarController) {
    LaunchedEffect(state.opened, state.selected) {
        while (state.opened && (state.selected == R.id.LLSubGraphics || state.selected == R.id.LLSubFPS)) {
            kotlinx.coroutines.delay(500L)
            state.refresh()
        }
    }
    Surface(Modifier.fillMaxSize().padding(start = 6.dp, top = 10.dp, end = 10.dp, bottom = 10.dp).pointerInput(Unit) { },
        shape = WinZShapes.ExtraLarge, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, hairlineColor()), shadowElevation = 8.dp) {
        Row(Modifier.fillMaxSize()) {
            // Two independent tap buttons are always reachable; on short screens the rail scrolls.
            BoxWithConstraints(Modifier.width(58.dp).fillMaxHeight()) {
            val cellSize = minOf(44.dp, (maxHeight - 45.dp) / 7).coerceAtLeast(36.dp)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 5.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                sections.forEach { section ->
                    RailButton(state.selected == section.id, { state.select(section.id) }, cellSize) {
                        Icon(painterResource(section.icon), stringResource(section.label), Modifier.size(23.dp))
                    }
                }
                if (com.winlator.cmod.steam.SteamSocial.enabled(state.activity)) RailButton(state.selected == -310, { state.selected = -310 }, cellSize) {
                    Icon(Icons.Outlined.People, stringResource(R.string.steam_friends))
                }
                HorizontalDivider(Modifier.padding(vertical = 4.dp), color = dividerColor())
                RailButton(false, state::pause, cellSize) {
                    Icon(if (state.paused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause, stringResource(if (state.paused) R.string.ui_resume else R.string.ui_pause))
                }
                RailButton(false, state::exit, cellSize) { Icon(Icons.Outlined.PowerSettingsNew, stringResource(R.string.ui_exit), tint = MaterialTheme.colorScheme.error) }
            }
            }
            VerticalDivider(color = dividerColor())
            // Compose only the selected panel. Previously all five panels were
            // laid out simultaneously behind transparent graphics layers, even
            // though the legacy sidebar rendered just one visible ViewGroup.
            Box(Modifier.weight(1f).fillMaxHeight()) {
                val panel = state.selected
                val section = sections.firstOrNull { it.id == panel } ?: sections[3]
                val source = state.panelRoots[panel]
                Column(
                    Modifier.fillMaxSize()
                        .then(if (panel == R.id.LLSubTaskManager || panel == -310) Modifier
                              else Modifier.verticalScroll(rememberScrollState()))
                        .padding(if (panel == R.id.LLSubFPS) 10.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val revision = state.revision
                    if (panel == -310) { if (state.opened) com.winlator.cmod.steam.SteamFriendsScreen() } else if (panel == R.id.LLSubTaskManager && source != null) {
                        TaskManagerPanel(source, true)
                    } else {
                        Text(stringResource(section.label),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold)
                        if (panel == R.id.LLSubGraphics) {
                            Fsr4NpuCard(state, revision)
                            OptiScalerCard(state, revision)
                            RuntimeStatusCard(state.activity.sidebarRuntimeStatusRows)
                        }
                        if (panel == R.id.LLSubFPS) {
                            HudStyleCard(state, revision)
                            Fsr4NpuCard(state, revision)
                        }
                        if (panel == R.id.LLSubScreen) FullscreenModeSelector(state)
                        if (source is ViewGroup)
                            LegacyFields(source, revision, true, state::refresh,
                                stringResource(section.label),
                                if (panel == R.id.LLSubInput) state else null)
                        if (panel == R.id.LLSubGraphics) GraphicsAdvancedCard(state, revision)
                    }
                }
            }
        }
    }
}

@Composable
private fun RailButton(selected: Boolean, click: () -> Unit, cellSize: androidx.compose.ui.unit.Dp, icon: @Composable () -> Unit) {
    val fill by animateColorAsState(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface, WinZMotion.standard(150), label = "railSelection")
    Surface(click, Modifier.size(cellSize), shape = WinZShapes.Medium,
        color = fill,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface) {
        Box(contentAlignment = Alignment.Center) { icon() }
    }
}

@Composable
internal fun TaskManagerPanel(view: View, active: Boolean) {
    NativeBlock(view, active, Modifier.fillMaxSize())
}

@Composable
private fun NativeBlock(view: View, active: Boolean, modifier: Modifier = Modifier.fillMaxWidth()) {
    AndroidView(factory = {
        (view.parent as? ViewGroup)?.let { parent ->
            val index = parent.indexOfChild(view)
            val marker = View(view.context).apply { tag = view }
            parent.removeView(view)
            parent.addView(marker, index, ViewGroup.LayoutParams(0, 0))
        }
        view.visibility = View.VISIBLE
        view
    }, update = {
        it.importantForAccessibility = if (active) View.IMPORTANT_FOR_ACCESSIBILITY_AUTO else View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        (it as? ViewGroup)?.descendantFocusability = if (active) ViewGroup.FOCUS_AFTER_DESCENDANTS else ViewGroup.FOCUS_BLOCK_DESCENDANTS
        if (!active) it.clearFocus()
    }, modifier = modifier)
}

private fun labelOf(view: View): String {
    if (view is TextView && view.text.isNotBlank()) return view.text.toString()
    if (view is ViewGroup) for (i in 0 until view.childCount) {
        val text = labelOf(view.getChildAt(i))
        if (text.isNotBlank()) return text
    }
    return view.contentDescription?.toString().orEmpty()
}

@Composable
private fun LegacyFields(group: ViewGroup, revision: Int, active: Boolean, refresh: () -> Unit, heading: String,
                         sidebar: ModernSidebarController? = null) {
    // Accessing revision re-reads the existing bindings after an action, without reinitializing
    // the controls or triggering their listeners during composition.
    @Suppress("UNUSED_VARIABLE") val snapshot = revision
    for (i in 0 until group.childCount) {
        val view = group.getChildAt(i)
        if (view.visibility != View.VISIBLE) continue
        if (view is TextView && view.id == View.NO_ID &&
            listOf(heading, uiStr(R.string.ui_rendering), uiStr(R.string.ui_display_and_effects), uiStr(R.string.sidebar_controls), "HUD")
                .any { view.text.toString().trim().equals(it, ignoreCase = true) }) continue
        if (view.id == R.id.BTItemToggleFullscreen || view.id == R.id.BTItemSoftStretch) continue
        // Both fullscreen actions are represented by the display-mode selector.
        when {
            view.tag == "winz-hud-options-v2" && view is ViewGroup -> HudCheckboxGrid(view, revision, refresh)
            view.tag is FpsLimiterControl -> NativeBlock(view.tag as View, active)
            view is FpsLimiterControl -> NativeBlock(view, active)
            view is CompoundButton -> {
                Surface(shape = WinZShapes.Medium, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(view.text.toString(), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Switch(view.isChecked, { view.isChecked = it; refresh() }, enabled = view.isEnabled)
                    }
                }
            }
            view is Spinner -> {
                val adapter = view.adapter
                if (adapter != null && adapter.count > 0) {
                    var expanded by remember(view) { mutableStateOf(false) }
                    val options = (0 until adapter.count).map { adapter.getItem(it).toString() }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) {
                            OutlinedButton({ expanded = true }, Modifier.fillMaxWidth(), shape = WinZShapes.Small, enabled = view.isEnabled) {
                                Text(options.getOrElse(view.selectedItemPosition) { options.first() }, Modifier.weight(1f))
                                Icon(Icons.Outlined.KeyboardArrowDown, null)
                            }
                            DropdownMenu(expanded, { expanded = false }) {
                                options.forEachIndexed { index, text ->
                                    DropdownMenuItem(text = { Text(text) }, onClick = {
                                        expanded = false
                                        if (index != view.selectedItemPosition) {
                                            view.setSelection(index, false)
                                            // A hidden Spinner never lays itself out, so dispatch its real binding
                                            // explicitly. The binding remains responsible for saving and applying.
                                            view.onItemSelectedListener?.onItemSelected(view, null, index, adapter.getItemId(index))
                                            refresh()
                                        }
                                    })
                                }
                            }
                        }
                        if (view.id == R.id.SPInputControlsProfile) {
                            val edit = sidebar?.activity?.findViewById<View>(R.id.BTInputControlsSettings)
                            IconButton(enabled = edit?.isEnabled == true, onClick = { edit?.performClick(); refresh() }) {
                                Icon(Icons.Outlined.Settings, uiStr(R.string.controls_editor))
                            }
                        }
                    }
                }
            }
            view is LegacySlider -> {
                var value by remember(view, revision) { mutableFloatStateOf(view.value) }
                Slider(value.coerceIn(view.minValue, view.maxValue), {
                    value = it; view.value = it
                    view.onValueChangeListener?.onValueChangeListener(view, view.value, false)
                }, onValueChangeFinished = {
                    view.onValueChangeListener?.onValueChangeListener(view, view.value, true); refresh()
                }, valueRange = view.minValue..view.maxValue, enabled = view.isEnabled)
            }
            view is android.widget.SeekBar -> {
                var value by remember(view, revision) { mutableFloatStateOf(view.progress.toFloat()) }
                Slider(value, { value = it; view.progress = it.toInt() }, onValueChangeFinished = refresh,
                    valueRange = 0f..view.max.toFloat().coerceAtLeast(1f), enabled = view.isEnabled)
            }
            view.hasOnClickListeners() -> {
                val label = labelOf(view)
                if (label.isNotBlank()) OutlinedButton({ view.performClick(); refresh() }, Modifier.fillMaxWidth(), shape = WinZShapes.Medium, enabled = view.isEnabled) { Text(label) }
            }
            view is TextView -> if (view.text.isNotBlank()) Text(view.text.toString(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            view is ViewGroup -> LegacyFields(view, revision, active, refresh, heading, sidebar)
        }
    }
}

// Keep all display modes in one selector.
@Composable
private fun FullscreenModeSelector(state: ModernSidebarController) {
    val mode = remember(state.revision) { state.activity.sidebarDisplayMode }
    val entries = listOf(
        0 to uiStr(R.string.sidebar_fit),
        1 to uiStr(R.string.sidebar_stretch),
        2 to uiStr(R.string.sidebar_soft_stretch),
        3 to uiStr(R.string.sidebar_integer_scaling)
    )
    Surface(shape = WinZShapes.Medium, color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(uiStr(R.string.ui_display_mode), style = MaterialTheme.typography.labelLarge)
            entries.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    row.forEach { (selectedMode, label) ->
                        FilterChip(
                            selected = mode == selectedMode,
                            onClick = { state.activity.setSidebarDisplayMode(selectedMode); state.refresh() },
                            enabled = selectedMode < 2 || state.activity.isSidebarSoftStretchSupported,
                            label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptiScalerCard(state: ModernSidebarController, revision: Int) {
    val enabled = remember(revision) { state.activity.isOptiScalerEnabled() }
    val loader = remember(revision) { state.activity.getOptiScalerLoader() }
    val upscaler = remember(revision) { state.activity.getOptiScalerUpscaler() }
    val frameGen = remember(revision) { state.activity.isOptiScalerFrameGen() }
    val quality = remember(revision) { state.activity.getOptiScalerQuality() }
    val staged = remember(revision) { state.activity.isOptiScalerStaged() }
    val fsr4Active = remember(revision) { state.activity.fsr4NpuSavedMode != com.winlator.cmod.core.Fsr4NpuManager.MODE_OFF }
    val detected = remember(revision) { state.activity.getOptiScalerDetectedGame() }
    var showSupportedGames by remember { mutableStateOf(false) }

    if (showSupportedGames) {
        OptiScalerSupportedGamesSheet(onDismiss = { showSupportedGames = false })
    }

    Surface(
        shape = WinZShapes.Medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, hairlineColor())
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("OptiScaler", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (enabled) (if (staged) "Установлен в папку игры" else "Будет установлен при запуске") else "Выкл.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (enabled && staged) Color(0xFF81C995) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = enabled, enabled = !fsr4Active, onCheckedChange = {
                    state.activity.setOptiScalerEnabled(it)
                    state.refresh()
                })
            }

            detected?.let { game ->
                val rec = if (game.notes.contains("dxgi.dll", true)) "dxgi.dll"
                    else if (game.notes.contains("winmm.dll", true)) "winmm.dll"
                    else "dxgi.dll"
                Text(
                    uiStr(R.string.optiscaler_game_tested, rec) + " (${game.name})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedButton(onClick = { showSupportedGames = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.ListAlt, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(uiStr(R.string.optiscaler_supported_games))
            }

            if (fsr4Active) {
                Text(
                    "Отключите FSR4 NPU/Upscaler для использования OptiScaler.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            Text("Загрузчик DLL (game folder)", style = MaterialTheme.typography.labelSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("dxgi.dll", "d3d11.dll", "d3d12.dll", "winmm.dll", "version.dll").forEach { id ->
                    FilterChip(
                        selected = loader == id,
                        enabled = !fsr4Active,
                        onClick = { state.activity.setOptiScalerLoader(id); state.refresh() },
                        label = { Text(id.removeSuffix(".dll"), maxLines = 1, fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text("Апскейлер", style = MaterialTheme.typography.labelSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    com.winlator.cmod.core.OptiScalerManager.UPSCALER_AUTO to "Auto",
                    com.winlator.cmod.core.OptiScalerManager.UPSCALER_DLSS to "DLSS",
                    com.winlator.cmod.core.OptiScalerManager.UPSCALER_FSR to "FSR",
                    com.winlator.cmod.core.OptiScalerManager.UPSCALER_XESS to "XeSS"
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = upscaler == id,
                        enabled = !fsr4Active,
                        onClick = { state.activity.setOptiScalerUpscaler(id); state.refresh() },
                        label = { Text(label, maxLines = 1, fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Frame Generation", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Text("Применяется в OptiScaler.ini", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = frameGen, enabled = enabled && !fsr4Active, onCheckedChange = {
                    state.activity.setOptiScalerFrameGen(it)
                    state.refresh()
                })
            }

            Text("Качество", style = MaterialTheme.typography.labelSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    com.winlator.cmod.core.OptiScalerManager.QUALITY_PERFORMANCE to "Perf",
                    com.winlator.cmod.core.OptiScalerManager.QUALITY_BALANCED to "Bal",
                    com.winlator.cmod.core.OptiScalerManager.QUALITY_QUALITY to "Qual"
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = quality == id,
                        enabled = enabled && !fsr4Active,
                        onClick = { state.activity.setOptiScalerQuality(id); state.refresh() },
                        label = { Text(label, maxLines = 1, fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(
                "Изменения ini применяются сразу; для смены loader/DLL может потребоваться перезапуск игры.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptiScalerSupportedGamesSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val allGames = remember { com.winlator.cmod.core.OptiScalerCompatibility.load(context) }
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, allGames) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allGames else allGames.filter {
            it.name.lowercase().contains(q) || it.inputs.any { i -> i.lowercase().contains(q) } || it.notes.lowercase().contains(q)
        }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(uiStr(R.string.optiscaler_supported_games), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(uiStr(R.string.optiscaler_supported_games_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(uiStr(R.string.optiscaler_search_games)) },
                leadingIcon = { Icon(Icons.Outlined.Search, null) }
            )
            if (filtered.isEmpty()) {
                Text(uiStr(R.string.optiscaler_no_games_found), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.name }) { game ->
                        Surface(shape = WinZShapes.Medium, color = MaterialTheme.colorScheme.surfaceVariant) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(game.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    game.inputs.forEach { input ->
                                        AssistChip(onClick = {}, label = { Text(input, maxLines = 1) })
                                    }
                                }
                                if (game.notes.isNotBlank()) {
                                    Text(game.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun HudStyleCard(state: ModernSidebarController, revision: Int) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(WinlatorHUD.PREFS, android.content.Context.MODE_PRIVATE) }
    var styleId by remember(revision) {
        mutableStateOf(HudStyleFactory.normalize(
            prefs.getString(HudStyleFactory.KEY_STYLE, HudStyleFactory.DEFAULT_STYLE)))
    }
    val entries = remember { HudStyleFactory.entries() }
    Surface(
        shape = WinZShapes.Large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(uiStr(R.string.hud_style_title), style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold)
            Text(uiStr(R.string.hud_style_hint), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            HudStylePreview(styleId)
            entries.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { entry ->
                        FilterChip(
                            selected = entry.id == styleId,
                            onClick = {
                                prefs.edit().putString(HudStyleFactory.KEY_STYLE, entry.id).apply()
                                styleId = entry.id
                                val master = state.activity.findViewById<android.widget.Switch>(R.id.SWHudMaster)
                                if (master?.isChecked == true) {
                                    val mode = state.activity.findViewById<Spinner>(R.id.SPHudStyle)
                                    if (mode != null && mode.adapter != null && mode.selectedItemPosition != 1) {
                                        mode.setSelection(1, false)
                                        mode.onItemSelectedListener?.onItemSelected(
                                            mode, null, 1, mode.adapter.getItemId(1))
                                    }
                                }
                                state.refresh()
                            },
                            label = { Text(uiStr(entry.titleRes), maxLines = 1,
                                style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HudStylePreview(styleId: String) {
    val mono = FontFamily.Monospace
    val sample = MaterialTheme.typography.labelSmall.copy(fontFamily = mono, fontSize = 10.sp, lineHeight = 12.sp)
    val green = Color(0xFF7CFC00)
    val yellow = Color(0xFFFFD54F)
    val red = Color(0xFFFF5252)
    Box(
        Modifier.fillMaxWidth().height(88.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF07090C))
            .padding(10.dp)
    ) {
        when (styleId) {
            AfterburnerStyle.ID -> Column(Modifier.align(Alignment.CenterEnd), horizontalAlignment = Alignment.End) {
                Row { Text("GPU ", color = Color(0xFFB3B3B3), style = sample); Text("71%", color = Color.White, style = sample) }
                Row { Text("CPU ", color = Color(0xFFB3B3B3), style = sample); Text("38% 52°C", color = Color.White, style = sample) }
                Row { Text("RAM ", color = Color(0xFFB3B3B3), style = sample); Text("54%", color = Color.White, style = sample) }
                Row { Text("FPS ", color = Color(0xFFB3B3B3), style = sample); Text("144", color = Color.White, style = sample) }
            }
            MangoHudStyle.ID -> Row(Modifier.align(Alignment.CenterStart), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("GPU ", color = Color(0xFF9AA5B1), style = sample); Text("71%", color = green, style = sample)
                Text("CPU ", color = Color(0xFF9AA5B1), style = sample); Text("38%", color = yellow, style = sample)
                Text("BAT ", color = Color(0xFF9AA5B1), style = sample); Text("82°C", color = red, style = sample)
                Text("FPS ", color = Color(0xFF9AA5B1), style = sample); Text("144", color = green, style = sample)
            }
            MinimalStyle.ID -> Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.Bottom) {
                Text("144", color = green, style = sample.copy(fontSize = 42.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold))
                Text("FPS", color = Color(0xFFB8FFB8), style = sample, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
            }
            PillStyle.ID -> Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Color(0xD90D1117))
                    .border(1.dp, Color(0xFF3A4554), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(green, yellow, red).forEachIndexed { index, color ->
                    Box(Modifier.size(12.dp).clip(RoundedCornerShape(50)).background(color))
                    Text(listOf("71%", "38%", "144")[index], color = Color(0xFFF5F7FA), style = sample)
                }
            }
            RetroStyle.ID -> Column(Modifier.fillMaxSize().border(1.dp, Color(0xFF2ECC20))) {
                Text("> GPU    71%", color = green, style = sample)
                Text("> CPU    38% 52C", color = green, style = sample)
                Text("> FPS    144", color = green, style = sample)
            }
            else -> Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xB4000000))
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Vulkan", color = Color(0xFFFFEA00), style = sample)
                Text("GPU ", color = Color(0xFFE040FB), style = sample); Text("71%", color = Color.White, style = sample)
                Text("CPU ", color = Color(0xFF00E5FF), style = sample); Text("38%", color = Color.White, style = sample)
                Text("FPS ", color = Color(0xFF76FF03), style = sample); Text("144", color = Color.White, style = sample)
            }
        }
    }
}

@Composable
private fun GraphicsAdvancedCard(state: ModernSidebarController, revision: Int) {
    val container = state.activity.container ?: return
    @Suppress("UNUSED_VARIABLE") val snapshot = revision
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val gpuNames = remember { loadContainerGpuNamesV2(context) }
    val rendererDrivers = remember {
        val result = linkedMapOf("system" to "System")
        runCatching {
            val manager = AdrenotoolsManager(context)
            manager.enumerateRendererDrivers().forEach { id ->
                val label = listOf(manager.getDriverName(id), manager.getDriverVersion(id))
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { id }
                result[id] = label
            }
        }
        result
    }
    fun saveGraphics(key: String, value: String) {
        container.graphicsDriverConfig = writeConfig(container.graphicsDriverConfig, key, value, ';')
        container.saveData()
        state.refresh()
    }
    fun saveContainer(update: () -> Unit) {
        update()
        container.saveData()
        state.refresh()
    }

    val config = container.graphicsDriverConfig
    val driverVersion = readConfig(config, "version", ';').ifBlank { "System" }
    val vulkanVersion = readConfig(config, "vulkanVersion", ';').ifBlank { "1.3" }
    val gpuName = readConfig(config, "gpuName", ';').ifBlank { "Device" }
    val maxMemory = readConfig(config, "maxDeviceMemory", ';').ifBlank { "0" }
    val driverPresentMode = readConfig(config, "presentMode", ';').ifBlank { "mailbox" }
    val resourceType = readConfig(config, "resourceType", ';').ifBlank { "auto" }
    val bcnEmulation = readConfig(config, "bcnEmulation", ';').ifBlank { "auto" }
    val bcnType = readConfig(config, "bcnEmulationType", ';').ifBlank { "compute" }
    val bcnCache = readConfig(config, "bcnEmulationCache", ';') == "1"
    val blacklistedExtensions = readConfig(config, "blacklistedExtensions", ';')
    val surfaceFormat = container.surfaceFormat
    val rendererPresentMode = container.rendererPresentMode
    val rendererDriver = container.rendererDriverId
    val filterMode = container.rendererFilterMode
    val filters = if (container.isRendererNative()) listOf("Bilinear", "Nearest neighbor")
    else listOf(
        "Bilinear",
        "Nearest neighbor",
        "Snapdragon Super Resolution",
        "AMD FidelityFX Super Resolution",
        "Lanczos 2 (16-tap)",
        "Color Boost"
    )

    SettingsCard {
        Surface(
            onClick = { expanded = !expanded },
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        uiStr(R.string.advanced),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        uiStr(R.string.ui_driver_version_vulkan_resource_and_bcn_settings),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
                Icon(
                    if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    null
                )
            }
        }
        if (expanded) {
            SettingsDivider()
            SettingChoice(
                uiStr(R.string.ui_surface_format),
                if (surfaceFormat == "bgra8") "BGRA" else "RGBA",
                listOf("RGBA", "BGRA")
            ) { value ->
                saveContainer { container.surfaceFormat = if (value == "BGRA") "bgra8" else "rgba8" }
            }
            SettingsDivider()
            SettingChoice(
                uiStr(R.string.ui_present_mode),
                rendererPresentMode,
                listOf("mailbox", "fifo")
            ) { value ->
                saveContainer { container.rendererPresentMode = value }
            }
            SettingsDivider()
            SettingMappedChoice(
                uiStr(R.string.ui_renderer_driver),
                rendererDriver,
                rendererDrivers
            ) { value ->
                saveContainer { container.rendererDriverId = value }
            }
            SettingsDivider()
            SettingChoice(
                uiStr(R.string.ui_texture_filter),
                filters.getOrElse(filterMode) { filters.first() },
                filters
            ) { value ->
                saveContainer { container.rendererFilterMode = filters.indexOf(value).coerceAtLeast(0) }
            }
            SettingsDivider()
            ContainerVulkanExtensionsV2(context, driverVersion, blacklistedExtensions) {
                saveGraphics("blacklistedExtensions", it)
            }
            SettingsDivider()
            SettingChoice(
                uiStr(R.string.graphics_driver_vulkan_version),
                vulkanVersion,
                listOf("1.1", "1.2", "1.3")
            ) { value ->
                saveGraphics("vulkanVersion", value)
            }
            SettingsDivider()
            SettingChoice(uiStr(R.string.gpu_name), gpuName, gpuNames) { value ->
                saveGraphics("gpuName", value)
            }
            SettingsDivider()
            SettingChoice(
                uiStr(R.string.max_device_memory),
                maxMemory,
                listOf("0", "512", "1024", "2048", "4096", "8192", "12288", "16384")
            ) { value ->
                saveGraphics("maxDeviceMemory", value)
            }
            SettingsDivider()
            SettingChoice(
                uiStr(R.string.ui_driver_present_mode),
                driverPresentMode,
                listOf("mailbox", "fifo", "immediate", "relaxed")
            ) { value ->
                saveGraphics("presentMode", value)
            }
            SettingsDivider()
            SettingChoice(
                uiStr(R.string.ui_resource_type),
                resourceType,
                listOf("auto", "dmabuf", "ahb", "opaque")
            ) { value ->
                saveGraphics("resourceType", value)
            }
            SettingsDivider()
            SettingChoice(
                uiStr(R.string.ui_bcn_emulation),
                bcnEmulation,
                listOf("none", "partial", "full", "auto")
            ) { value ->
                saveGraphics("bcnEmulation", value)
            }
            SettingsDivider()
            SettingChoice(
                uiStr(R.string.ui_bcn_emulation_type),
                bcnType,
                listOf("software", "compute")
            ) { value ->
                saveGraphics("bcnEmulationType", value)
            }
            SettingsDivider()
            SettingToggle(uiStr(R.string.ui_bcn_emulation_cache), bcnCache) { enabled ->
                saveGraphics("bcnEmulationCache", if (enabled) "1" else "0")
            }
        }
    }
}

@Composable
private fun Fsr4NpuCard(state: ModernSidebarController, revision: Int) {
    val mgr = com.winlator.cmod.core.Fsr4NpuManager::class.java
    @Suppress("UNUSED_VARIABLE") val _keep = mgr
    val status = remember(revision) { state.activity.fsr4NpuLiveStatus }
    val launchMode = remember(revision) { state.activity.fsr4NpuSessionLaunchMode }
    val savedMode = remember(revision) { state.activity.fsr4NpuSavedMode }
    val sessionActive = launchMode != "off"
    val spoofSavedOn = com.winlator.cmod.core.Fsr4NpuManager.usesNvidiaSpoof(savedMode)
    val launchUsesNv = com.winlator.cmod.core.Fsr4NpuManager.usesNvidiaSpoof(launchMode)
    val needsRestart = launchMode != savedMode
    val isNpuBackend = com.winlator.cmod.core.Fsr4NpuManager.isNpuBackend(status.engine)
    val isXess3 = status.engine == com.winlator.cmod.core.Fsr4NpuManager.BACKEND_XESS3_GPU
    val isFallback = status.backendTag.contains("fallback", ignoreCase = true) ||
        status.backendTag.contains("warmup", ignoreCase = true)
    val optiScalerActive = remember(revision) { state.activity.isOptiScalerEnabled() }

    val badgeText: String
    val badgeColor: Color
    when {
        !sessionActive || !status.enabled -> {
            badgeText = "OFF"
            badgeColor = MaterialTheme.colorScheme.onSurfaceVariant
        }
        status.active && !isFallback -> {
            badgeText = "ON \u2022 ${status.backendTag}"
            badgeColor = Color(0xFF81C995)
        }
        status.active -> {
            badgeText = "FALLBACK \u2022 ${status.backendTag}"
            badgeColor = MaterialTheme.colorScheme.tertiary
        }
        else -> {
            badgeText = "STANDBY \u2022 ${status.backendTag}"
            badgeColor = MaterialTheme.colorScheme.tertiary
        }
    }

    val backendRows = listOf(
        listOf(
            com.winlator.cmod.core.Fsr4NpuManager.BACKEND_FSR3_GPU to "FSR 3.1",
            com.winlator.cmod.core.Fsr4NpuManager.BACKEND_XESS3_GPU to "XeSS 3.0",
            com.winlator.cmod.core.Fsr4NpuManager.BACKEND_FSR4_0_NPU to "4.0 NPU"
        ),
        listOf(
            com.winlator.cmod.core.Fsr4NpuManager.BACKEND_FSR4_1_LITE_GPU to "4.1 Lite GPU",
            com.winlator.cmod.core.Fsr4NpuManager.BACKEND_FSR4_1_FULL_GPU to "4.1 Full GPU",
            com.winlator.cmod.core.Fsr4NpuManager.BACKEND_FSR4_1_LITE_NPU to "4.1 Lite NPU"
        )
    )

    Surface(
        shape = WinZShapes.Medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, hairlineColor())
    ) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Upscaler \u2022 ${com.winlator.cmod.core.Fsr4NpuManager.backendDisplayName(status.engine)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeColor
                    )
                }
                Switch(
                    checked = sessionActive && status.enabled,
                    enabled = sessionActive && !optiScalerActive,
                    onCheckedChange = { enabled ->
                        state.activity.setFsr4NpuLiveEnabled(enabled)
                        state.refresh()
                    }
                )
            }
            if (optiScalerActive) {
                Text(
                    "Отключите OptiScaler для использования FSR4 NPU/Upscaler.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            // Live mid-game multi-backend switcher
            backendRows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { (id, label) ->
                        val selected = status.engine == id ||
                            (id == com.winlator.cmod.core.Fsr4NpuManager.BACKEND_FSR4_1_LITE_NPU &&
                                status.engine == com.winlator.cmod.core.Fsr4NpuManager.BACKEND_FSR4_1_FULL_NPU)
                        FilterChip(
                            selected = selected,
                            enabled = !optiScalerActive,
                            onClick = {
                                state.activity.setFsr4NpuLiveEngine(id)
                                state.refresh()
                            },
                            label = { Text(label, maxLines = 1, fontSize = 10.sp, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Live NPU Sync vs Async selector (shown for NPU backends)
            if (isNpuBackend) {
                val isSync = status.npuSync == com.winlator.cmod.core.Fsr4NpuManager.SYNC_SYNC
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = isSync,
                        enabled = !optiScalerActive,
                        onClick = {
                            state.activity.setFsr4NpuLiveSync(com.winlator.cmod.core.Fsr4NpuManager.SYNC_SYNC)
                            state.refresh()
                        },
                        label = { Text("NPU Sync (Low Lat)", maxLines = 1, fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !isSync,
                        enabled = !optiScalerActive,
                        onClick = {
                            state.activity.setFsr4NpuLiveSync(com.winlator.cmod.core.Fsr4NpuManager.SYNC_ASYNC)
                            state.refresh()
                        },
                        label = { Text("NPU Async (Pipe)", maxLines = 1, fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Live RCAS Sharpness slider (FSR 3.1 / FSR 4.0 / FSR 4.1)
            if (sessionActive && !isXess3) {
                var sharpUi by remember(status.sharpnessPct) { mutableFloatStateOf(status.sharpnessPct.toFloat()) }
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("RCAS Sharpness", style = MaterialTheme.typography.labelSmall)
                        Text(
                            if (sharpUi.toInt() == 0) "Off" else "${sharpUi.toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = sharpUi,
                        enabled = !optiScalerActive,
                        onValueChange = { sharpUi = it },
                        onValueChangeFinished = {
                            state.activity.setFsr4LiveSharpnessPct(sharpUi.toInt())
                            state.refresh()
                        },
                        valueRange = 0f..100f
                    )
                }
            }

            HorizontalDivider(color = hairlineColor())

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "NVIDIA / DLSS Spoof",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        when {
                            needsRestart && !spoofSavedOn -> "No NVIDIA Spoof (XeSS/FSR 2/3) \u2022 relaunch game"
                            needsRestart && spoofSavedOn -> "RTX 2060 / DLSS Spoof saved \u2022 relaunch game"
                            launchUsesNv -> "RTX 2060 / DLSS Device (Active)"
                            sessionActive -> "No GPU Spoof (XeSS / FSR 2/3 Active)"
                            else -> "Normal Device Mode (No Spoofing)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (needsRestart) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = spoofSavedOn,
                    enabled = !optiScalerActive,
                    onCheckedChange = { enableSpoof ->
                        state.activity.setFsr4NpuSpoofEnabled(enableSpoof)
                        state.refresh()
                    }
                )
            }

            if (!sessionActive) {
                Text(
                    if (spoofSavedOn) "DLSS Spoof enabled \u2014 relaunch game to unlock DLSS & multi-backend upscaler."
                    else if (savedMode != "off") "XeSS / FSR 2/3 upscaler saved \u2014 relaunch game."
                    else "Running in Normal Device Mode (no GPU/DLSS spoofing).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Live Telemetry HUD rows
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Backend", Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall)
                    Text(
                        if (!status.enabled) "Off (Bypassed)" else status.backendTag,
                        Modifier.weight(1.7f),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            !status.enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                            status.active && !isFallback -> Color(0xFF81C995)
                            else -> MaterialTheme.colorScheme.tertiary
                        }
                    )
                }

                if (status.active && status.renderRes.isNotBlank() && status.outputRes.isNotBlank()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Scale", Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${status.renderRes} \u2192 ${status.outputRes}",
                            Modifier.weight(1.7f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (status.active) {
                    val timingParts = mutableListOf<String>()
                    if (status.gpuUs > 0) timingParts.add(String.format(java.util.Locale.ENGLISH, "GPU %.2f ms", status.gpuUs / 1000.0f))
                    if (status.htpUs > 0) timingParts.add(String.format(java.util.Locale.ENGLISH, "NPU %.2f ms", status.htpUs / 1000.0f))
                    val timingText = if (timingParts.isNotEmpty()) timingParts.joinToString(" \u2022 ")
                    else if (status.npuActive) "NPU Active" else "GPU Active"
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Time", Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall)
                        Text(
                            timingText,
                            Modifier.weight(1.7f),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF81C995)
                        )
                    }
                }

                val qualityText = if (!status.enabled) {
                    "Off (Bypassed)"
                } else if (status.active && status.quality.isNotBlank()) {
                    status.quality
                } else {
                    "Standby (enable DLSS / XeSS / FSR in game)"
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Preset", Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall)
                    Text(
                        qualityText,
                        Modifier.weight(1.7f),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status.active && status.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.tertiary
                    )
                }

                if (status.active && status.api.isNotBlank() && status.api != "None") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Hook", Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall)
                        Text(
                            status.api,
                            Modifier.weight(1.7f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val layerText = if (status.layerLoaded) {
                    val drv = if (status.driverName.isNotBlank()) status.driverName else "Vulkan"
                    val ahb = when (status.ahbMode) {
                        "zc", "zc_avail" -> "ZC"
                        "staging", "staging_avail" -> "Staging"
                        "gpu_only" -> "GPU"
                        else -> ""
                    }
                    if (ahb.isNotEmpty()) "$drv \u2022 $ahb" else drv
                } else {
                    "Not loaded yet"
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Layer", Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall)
                    Text(
                        layerText,
                        Modifier.weight(1.7f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (status.layerLoaded) Color(0xFF81C995) else MaterialTheme.colorScheme.tertiary
                    )
                }

                if (status.active && isFallback && status.reason.isNotBlank()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Note", Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall)
                        Text(
                            status.reason,
                            Modifier.weight(1.7f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                } else if (!status.active && status.layerLoaded && status.npuState.isNotBlank() && isNpuBackend) {
                    val npuHint = when (status.npuState) {
                        "ready" -> "Ready"
                        "cached" -> "Cached (ready)"
                        "compiling" -> "Compiling HTP graph (one-time)..."
                        "ready_to_compile" -> "Ready (compiles on 1st use)"
                        "failed" -> "Init failed (${status.reason})"
                        else -> status.npuState
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("NPU", Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall)
                        Text(
                            npuHint,
                            Modifier.weight(1.7f),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (status.npuState == "failed") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuntimeStatusCard(rows: Array<out Array<out String>>) {
    Surface(shape = WinZShapes.Medium, color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, hairlineColor())) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(uiStr(R.string.ui_runtime_status), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(row[0], Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    Text(row[1], Modifier.weight(1.6f), style = MaterialTheme.typography.bodySmall,
                        color = when (row[2]) {
                            "active" -> Color(0xFF81C995)
                            "warning" -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        })
                }
            }
        }
    }
}

/** Compact metric grid: the full cell is the tap target, not an oversized checkbox. */
@Composable
private fun HudCheckboxGrid(group: ViewGroup, revision: Int, refresh: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val snapshot = revision
    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            for (i in 0 until group.childCount) {
                val row = group.getChildAt(i)
                if (row is android.widget.Switch) {
                    HorizontalDivider(Modifier.padding(top = 4.dp, bottom = 6.dp), color = dividerColor())
                    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp)
                        .toggleable(row.isChecked, role = Role.Switch, onValueChange = {
                            row.isChecked = it; refresh()
                        }), verticalAlignment = Alignment.CenterVertically) {
                        Text(row.text.toString(), Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        // Scale only the track; the enclosing row remains an easy tap target.
                        Box(Modifier.width(42.dp), contentAlignment = Alignment.Center) {
                            Switch(row.isChecked, null, Modifier.graphicsLayer { scaleX = .75f; scaleY = .75f })
                        }
                    }
                } else {
                    val fields = if (row is ViewGroup)
                        (0 until row.childCount).map { row.getChildAt(it) }
                    else listOf(row)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fields.filterIsInstance<android.widget.CheckBox>().forEach { field ->
                            HudMetricCell(field, field.isChecked, Modifier.weight(1f), refresh)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudMetricCell(field: android.widget.CheckBox, checked: Boolean, modifier: Modifier, refresh: () -> Unit) {
    Row(modifier.heightIn(min = 44.dp)
        .toggleable(checked, enabled = field.isEnabled, role = Role.Checkbox,
            onValueChange = { field.isChecked = it; refresh() }),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Checkbox(checked, null, Modifier.size(20.dp), enabled = field.isEnabled,
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.onSurface,
                checkmarkColor = MaterialTheme.colorScheme.surface,
                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant))
        Text(field.text.toString(), Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
            softWrap = field.text.contains(' '), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
