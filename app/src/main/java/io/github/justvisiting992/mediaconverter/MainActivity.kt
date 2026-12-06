package io.github.justvisiting992.mediaconverter

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.justvisiting992.mediaconverter.core.capability.DeviceCodecReport
import io.github.justvisiting992.mediaconverter.core.capability.HardwareCodecProbe
import io.github.justvisiting992.mediaconverter.core.queue.ConversionQueueViewModel
import io.github.justvisiting992.mediaconverter.core.locale.AppLocale
import io.github.justvisiting992.mediaconverter.core.locale.Strings
import io.github.justvisiting992.mediaconverter.core.update.UpdateController
import io.github.justvisiting992.mediaconverter.ui.capability.CapabilityScreen
import io.github.justvisiting992.mediaconverter.ui.about.AboutScreen
import io.github.justvisiting992.mediaconverter.ui.convert.ConvertScreen
import io.github.justvisiting992.mediaconverter.ui.queue.QueueScreen
import io.github.justvisiting992.mediaconverter.ui.settings.ModePrefs
import io.github.justvisiting992.mediaconverter.ui.settings.SettingsScreen
import io.github.justvisiting992.mediaconverter.ui.theme.MediaConverterTheme
import io.github.justvisiting992.mediaconverter.ui.theme.ThemeMode
import io.github.justvisiting992.mediaconverter.ui.theme.ThemePrefs
import io.github.justvisiting992.mediaconverter.ui.theme.ThemeTemplate
import io.github.justvisiting992.mediaconverter.ui.theme.VazirFamily
import io.github.justvisiting992.mediaconverter.ui.theme.floatingSurface
import io.github.justvisiting992.mediaconverter.ui.update.UpdateDialog
import io.github.justvisiting992.mediaconverter.ui.tour.FeatureTour
import io.github.justvisiting992.mediaconverter.ui.tour.TourKeys
import io.github.justvisiting992.mediaconverter.ui.tour.TourPrefs
import io.github.justvisiting992.mediaconverter.ui.tour.tourTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class Tab(@StringRes val titleRes: Int, val icon: ImageVector) {
    CONVERT(R.string.tab_convert, Icons.Filled.SwapHoriz),
    QUEUE(R.string.tab_queue, Icons.Filled.Queue),
    HARDWARE(R.string.tab_hardware, Icons.Filled.Memory),
    SETTINGS(R.string.tab_settings, Icons.Filled.Settings),
    ABOUT(R.string.tab_about, Icons.Filled.Info),
}

class MainActivity : ComponentActivity() {

    /**
     * The queue's view model, held at the activity so a share can
     * stage its files before the first frame. The screens' own
     * viewModel() calls resolve to this same instance: one store,
     * one staged batch.
     */
    private val queueViewModel: ConversionQueueViewModel by viewModels()

    /**
     * Bumped every time a share stages files, so the composition
     * can bring the Convert tab forward. Snapshot state, because
     * onNewIntent writes it outside the composition.
     */
    private var shareTick by mutableStateOf(0)

    /**
     * The stored language wraps the activity before the first frame,
     * so the app opens in the chosen language, never flashing the
     * system one first. The same wrap is reapplied live, through
     * LocalContext, when the user picks another language.
     */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Strings.bind(applicationContext)
        // A share is staged once, on the fresh create that carries
        // it. A recreation (rotation, a theme change) gets a saved
        // state and must not stage the same files a second time
        // over a batch the view model kept.
        if (savedInstanceState == null) {
            handleShareIntent(intent)
        }
        enableEdgeToEdge()
        requestHighestRefreshRate()
        setContent {
            var appearance by remember {
                mutableStateOf(ThemePrefs.load(applicationContext))
            }
            val (template, mode) = appearance
            fun update(newTemplate: ThemeTemplate, newMode: ThemeMode) {
                appearance = newTemplate to newMode
                ThemePrefs.save(applicationContext, newTemplate, newMode)
            }
            var pureBlack by remember {
                mutableStateOf(ThemePrefs.loadPureBlack(applicationContext))
            }
            fun changePureBlack(enabled: Boolean) {
                pureBlack = enabled
                ThemePrefs.savePureBlack(applicationContext, enabled)
            }
            var languageTag by remember {
                mutableStateOf(AppLocale.selectedTag(applicationContext))
            }
            val localizedContext = remember(languageTag) {
                // Wrap the ACTIVITY, never the application context: the
                // wrapped context must keep the activity in its chain, or
                // the activity-result registry owner is lost and the file
                // picker crashes the app (proven by the v0.3.1 crash log).
                AppLocale.wrap(this@MainActivity, languageTag)
            }
            val layoutDirection = if (AppLocale.isRtl(applicationContext, languageTag)) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }
            val fontFamily = if (AppLocale.isPersian(applicationContext, languageTag)) {
                VazirFamily
            } else {
                FontFamily.Default
            }
            fun changeLanguage(tag: String) {
                AppLocale.setTag(applicationContext, tag)
                Strings.bind(applicationContext)
                languageTag = tag
            }
            MediaConverterTheme(
                template = template,
                mode = mode,
                pureBlack = pureBlack,
                fontFamily = fontFamily,
            ) {
              CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalLayoutDirection provides layoutDirection,
                // Belt and braces for the same v0.3.1 crash: the result
                // registry owner is handed down explicitly, so the file
                // picker finds it no matter how contexts are wrapped.
                LocalActivityResultRegistryOwner provides this@MainActivity,
              ) {
                // The capability report is probed once here and shared:
                // the Convert tab builds its presets from the same report
                // the Hardware tab shows the user.
                val reportState = produceState<DeviceCodecReport?>(initialValue = null) {
                    value = withContext(Dispatchers.Default) { HardwareCodecProbe.probe() }
                }
                // The app's two faces: Easy Mode (the default) hides
                // the hardware tab and every technical detail; Expert
                // Mode is the full app. The switch lives in Settings.
                var expertMode by remember {
                    mutableStateOf(ModePrefs.expert(applicationContext))
                }
                var tab by remember { mutableStateOf(Tab.CONVERT) }
                fun changeExpertMode(on: Boolean) {
                    expertMode = on
                    ModePrefs.setExpert(applicationContext, on)
                    // The hardware tab does not exist in Easy Mode:
                    // the pager bridge below moves the user off a
                    // tab that stops being visible, never leaving
                    // them standing on a hidden one.
                }
                // The tabs the pill and the pager hold: one fewer
                // in Easy Mode, where the hardware tab hides.
                val visibleTabs = if (expertMode) {
                    Tab.entries
                } else {
                    Tab.entries.filter { it != Tab.HARDWARE }
                }
                // The pager is the tab body, and it is the single
                // source of truth for where the user is. The tab
                // state only ever mirrors the pager's current page:
                // one bridge, one direction. Navigation requests
                // (the pill, the tour, the Convert tab's Start)
                // animate the pager itself and write nothing, so
                // nothing can fight the animation. The old design
                // also wrote the tab on a tap and let a second
                // bridge scroll the pager to it, while the first
                // bridge rewrote the tab from every page the
                // animation crossed: each crossing retriggered the
                // scroll toward the page being crossed, and a tap
                // on Settings landed on Queue, one tab short.
                val pagerState = rememberPagerState(initialPage = 0) {
                    visibleTabs.size
                }
                val navScope = rememberCoroutineScope()
                fun goTo(target: Tab) {
                    val index = visibleTabs.indexOf(target)
                    if (index >= 0 && index != pagerState.currentPage) {
                        navScope.launch {
                            pagerState.animateScrollToPage(index)
                        }
                    }
                }
                // The bridge reads the tab list through an updated
                // state, never as an effect key: when Expert Mode
                // flips, the list changes under a pager whose page
                // is an index, and a bridge restarted by that
                // change would read the standing index through the
                // new list at once and land the user on another
                // tab (the Settings index is Hardware in the
                // expert list and About in the easy one, which is
                // exactly where the flip used to throw them).
                // Keyed on the pager alone, the bridge stays
                // silent until the page itself moves.
                val visibleTabsState = rememberUpdatedState(visibleTabs)
                LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.currentPage }.collect { page ->
                        visibleTabsState.value.getOrNull(page)?.let { landed ->
                            if (landed != tab) tab = landed
                        }
                    }
                }
                // A mode flip remaps every index, so the pager
                // snaps to the standing tab's new index and the
                // user stays exactly where they were: the flip
                // lives on the Settings tab, which must not move.
                // A tab that stops being visible (the hardware
                // tab when Expert Mode turns off) hands the user
                // to Convert.
                LaunchedEffect(visibleTabs) {
                    val index = visibleTabs.indexOf(tab)
                    if (index >= 0) {
                        if (index != pagerState.currentPage) {
                            pagerState.scrollToPage(index)
                        }
                    } else {
                        goTo(Tab.CONVERT)
                    }
                }
                // A share stages its files on the Convert tab:
                // bring the user to the batch it just made.
                LaunchedEffect(shareTick) {
                    if (shareTick > 0) goTo(Tab.CONVERT)
                }
                var tourOpen by remember {
                    mutableStateOf(!TourPrefs.seen(applicationContext))
                }
                // The update checker: created once, checked quietly
                // on launch (its own rules decide whether to run),
                // and shared with the About tab and the dialog.
                val updateController = remember {
                    UpdateController(applicationContext)
                }
                LaunchedEffect(Unit) { updateController.maybeAutoCheck() }
                // Floating chrome: content fills the screen and scrolls
                // under a floating navigation pill, instead of living
                // between two fixed bars. The screens pad their own
                // content clear of the pill.
                // The root Surface also provides the theme's content
                // color, without it, plain text falls back to black.
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize(),
                ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        when (visibleTabs[page]) {
                            Tab.CONVERT -> ConvertScreen(
                                reportState.value,
                                Modifier.fillMaxSize().statusBarsPadding(),
                                onStartPressed = { goTo(Tab.QUEUE) },
                                expertMode = expertMode,
                            )
                            Tab.QUEUE -> QueueScreen(
                                modifier = Modifier.fillMaxSize().statusBarsPadding(),
                                expertMode = expertMode,
                            )
                            Tab.HARDWARE -> CapabilityScreen(reportState.value, Modifier.fillMaxSize().statusBarsPadding())
                            Tab.SETTINGS -> SettingsScreen(
                                template = template,
                                mode = mode,
                                onTemplateChange = { update(it, mode) },
                                onModeChange = { update(template, it) },
                                languageTag = languageTag,
                                onLanguageChange = { changeLanguage(it) },
                                expertMode = expertMode,
                                onExpertModeChange = { changeExpertMode(it) },
                                pureBlack = pureBlack,
                                onPureBlackChange = { changePureBlack(it) },
                                modifier = Modifier.fillMaxSize().statusBarsPadding(),
                            )
                            Tab.ABOUT -> AboutScreen(
                                updateController = updateController,
                                onReplayTour = { tourOpen = true },
                                modifier = Modifier.fillMaxSize().statusBarsPadding(),
                            )
                        }
                    }
                    FloatingNavBar(
                        selected = tab,
                        onSelect = { goTo(it) },
                        expertMode = expertMode,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                    if (tourOpen) {
                        FeatureTour(
                            currentTab = tab,
                            onSelectTab = { goTo(it) },
                            expertMode = expertMode,
                            onFinish = {
                                TourPrefs.markSeen(applicationContext)
                                tourOpen = false
                            },
                        )
                    }
                    UpdateDialog(updateController)
                }
                }
              }
            }
        }
    }

    /** A share arriving while the app runs (singleTask) lands
     *  here instead of in a second instance. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    /**
     * The share target's whole job: stage the shared files into
     * the batch, exactly as if they had been picked, and nothing
     * more. No conversion is chosen, nothing starts, nothing is
     * shared back. Files that are not video, sound or photos are
     * refused in plain words; a share with no files at all is
     * answered the same way.
     */
    private fun handleShareIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_SEND &&
            action != Intent.ACTION_SEND_MULTIPLE
        ) {
            return
        }
        val uris = if (action == Intent.ACTION_SEND) {
            listOfNotNull(shareStreamUri(intent))
        } else {
            shareStreamUris(intent).orEmpty()
        }
        // The extras are consumed either way, so nothing in this
        // intent can stage the same files twice.
        intent.removeExtra(Intent.EXTRA_STREAM)
        if (uris.isEmpty()) {
            Toast.makeText(
                this, R.string.share_no_files, Toast.LENGTH_LONG,
            ).show()
            return
        }
        val accepted = mutableListOf<Uri>()
        var refused = false
        for (uri in uris) {
            val type = runCatching {
                contentResolver.getType(uri)
            }.getOrNull() ?: intent.type
            if (type != null &&
                (type.startsWith("video/") ||
                    type.startsWith("audio/") ||
                    type.startsWith("image/"))
            ) {
                accepted.add(uri)
            } else {
                refused = true
            }
        }
        if (accepted.isNotEmpty()) {
            queueViewModel.stage(this, accepted)
            shareTick++
        }
        if (refused) {
            Toast.makeText(
                this, R.string.share_unsupported, Toast.LENGTH_LONG,
            ).show()
        }
    }

    @Suppress("DEPRECATION")
    private fun shareStreamUri(intent: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
        }

    @Suppress("DEPRECATION")
    private fun shareStreamUris(intent: Intent): List<Uri>? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(
                Intent.EXTRA_STREAM, Uri::class.java,
            )
        } else {
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
        }

    /**
     * Ask the display for its fastest mode at the current resolution.
     * Phones with per-app refresh control (Xiaomi/HyperOS among them)
     * hold apps at 60 Hz unless the app requests a higher rate; this is
     * the platform's request mechanism. The system's per-app setting
     * can still override it, nothing app-side can outrank that, and
     * the app doesn't pretend otherwise.
     */
    private fun requestHighestRefreshRate() {
        val display: Display? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION") windowManager.defaultDisplay
            }
        val modes = display?.supportedModes ?: return
        val current = display.mode ?: return
        val fastest = modes
            .filter {
                it.physicalWidth == current.physicalWidth &&
                    it.physicalHeight == current.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: return
        if (fastest.refreshRate > current.refreshRate) {
            window.attributes = window.attributes.apply {
                preferredDisplayModeId = fastest.modeId
                preferredRefreshRate = fastest.refreshRate
            }
        }
    }
}

/**
 * The floating navigation pill: all five tabs in a plain row that
 * hugs its content. It is deliberately not a lazy list and has no
 * fixed width: as a scrollable list it animated a scroll to the
 * selected tab on every change, on top of the label's own expand
 * animation and the pill's recentering, and the three motions
 * together read as a stutter before the bar settled. Now the only
 * motion when the selection changes is the selected label itself
 * expanding or shrinking on its single tween, and the pill is
 * exactly as wide as its tabs make it, on every tab. It is not
 * scrollable either: as a scrollable row it kept whatever offset
 * a wide moment left behind, with the first tab left half cut at
 * the edge after the animation had already settled.
 */
@Composable
private fun FloatingNavBar(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    expertMode: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(percent = 50)
    // Easy Mode has no hardware tab: the pill simply holds one
    // entry fewer.
    val visibleTabs = if (expertMode) {
        Tab.entries
    } else {
        Tab.entries.filter { it != Tab.HARDWARE }
    }
    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .floatingSurface(shape)
            .clip(shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        visibleTabs.forEach { entry ->
            NavPillItem(
                entry = entry,
                selected = entry == selected,
                onClick = { onSelect(entry) },
                tourKey = when (entry) {
                    Tab.QUEUE -> TourKeys.NAV_QUEUE
                    Tab.SETTINGS -> TourKeys.NAV_SETTINGS
                    else -> null
                },
            )
        }
    }
}

@Composable
private fun NavPillItem(
    entry: Tab,
    selected: Boolean,
    onClick: () -> Unit,
    tourKey: String? = null,
) {
    val shape = RoundedCornerShape(percent = 50)
    // One motion language for the whole switch: a single 200 ms tween
    // drives the colors and the label width together. The label width
    // is animated by hand, not with AnimatedVisibility: an AV size
    // animation does not land on the resting layout size, so the last
    // piece of the distance lands in a single frame when the
    // transition completes, and the neighbouring icons hop at the
    // settle (measured on a 90 fps device recording). Here the label
    // is measured once, a tween drives the width of a permanent
    // clipped box to exactly that measure or to exactly zero, and
    // nothing is added or removed when the animation ends.
    val background by animateColorAsState(
        if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0f)
        },
        animationSpec = tween(200),
        label = "navItemBackground",
    )
    val contentColor by animateColorAsState(
        if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(200),
        label = "navItemContent",
    )
    val labelText = stringResource(entry.titleRes)
    val labelStyle = MaterialTheme.typography.labelLarge.copy(
        fontWeight = FontWeight.SemiBold,
    )
    val textMeasurer = rememberTextMeasurer()
    val labelWidth = with(LocalDensity.current) {
        textMeasurer.measure(labelText, labelStyle).size.width.toDp()
    }
    // The 6 dp between icon and label lives inside the animated box
    // as the label's start padding, so an unselected pill is exactly
    // icon plus its own padding, with no phantom gap after the icon.
    val labelBoxWidth by animateDpAsState(
        targetValue = if (selected) labelWidth + 6.dp else 0.dp,
        animationSpec = tween(200),
        label = "navLabelWidth",
    )
    val labelAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(200),
        label = "navLabelAlpha",
    )
    Row(
        modifier = Modifier
            .then(if (tourKey != null) Modifier.tourTarget(tourKey) else Modifier)
            .height(48.dp)
            .clip(shape)
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            entry.icon,
            contentDescription = stringResource(entry.titleRes),
            tint = contentColor,
        )
        Box(
            modifier = Modifier
                .width(labelBoxWidth)
                .clipToBounds(),
        ) {
            // One line, never wrapping, measured without the box's
            // width constraint: the box clips the label to the
            // animated width while the text keeps its full measure,
            // the same reveal the expand animation gave, with the
            // resting width under the animation's own control. The
            // icon already names the tab, so the label stays out of
            // the semantics tree.
            Text(
                labelText,
                style = labelStyle,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .wrapContentWidth(unbounded = true)
                    .graphicsLayer { alpha = labelAlpha }
                    .clearAndSetSemantics {},
            )
        }
    }
}
