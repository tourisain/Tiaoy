package com.tourisain.tiaoy

import android.Manifest
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.tourisain.tiaoy.audio.MetronomeEngine
import com.tourisain.tiaoy.audio.TunerEngine
import com.tourisain.tiaoy.model.Music
import com.tourisain.tiaoy.model.SettingsStore
import com.tourisain.tiaoy.ui.BottomTabs
import com.tourisain.tiaoy.ui.InstrumentPicker
import com.tourisain.tiaoy.ui.LimeBackground
import com.tourisain.tiaoy.ui.LimeWhite
import com.tourisain.tiaoy.ui.MetronomeScreen
import com.tourisain.tiaoy.ui.SettingsPanel
import com.tourisain.tiaoy.ui.TopBar
import com.tourisain.tiaoy.ui.TunerScreen
import kotlinx.coroutines.delay

private enum class Sheet {
    SETTINGS,
    INSTRUMENT
}

@Composable
fun TiaoyApp() {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val backdrop = rememberLayerBackdrop()
    val tuner = remember { TunerEngine() }
    val metronome = remember { MetronomeEngine(context) }

    var mode by rememberSaveable { mutableIntStateOf(0) }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var reading by remember { mutableStateOf<TunerEngine.Reading?>(null) }
    var listening by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var currentBeat by remember { mutableIntStateOf(-1) }
    var microphoneBlocked by remember { mutableStateOf(false) }
    var permissionRequests by remember { mutableIntStateOf(0) }
    var tunerNotice by remember { mutableStateOf<String?>(null) }
    var metronomeNotice by remember { mutableStateOf<String?>(null) }
    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    val instrument = Music.instrument(store.instrumentId)
    val tuning = instrument.tunings.getOrElse(store.tuningIndex) {
        instrument.tunings.first()
    }

    fun stopListening() {
        if (listening || tuner.isRunning) {
            tuner.stop()
            reading = null
            listening = false
        }
        tunerNotice = null
    }

    fun startListening() {
        if (listening || tuner.isRunning) return
        if (playing || metronome.isRunning) {
            metronome.stop()
            playing = false
            currentBeat = -1
        }
        sheet = null
        reading = null
        tunerNotice = null
        listening = true
        tuner.start(
            onReading = { value ->
                if (tuner.isRunning) reading = value
            },
            onError = { message ->
                tunerNotice = message
                listening = false
                reading = null
            }
        )
    }

    fun stopMetronome() {
        if (playing || metronome.isRunning) {
            metronome.stop()
            playing = false
            currentBeat = -1
        }
        metronomeNotice = null
    }

    fun startMetronome() {
        if (playing || metronome.isRunning) return
        stopListening()
        metronomeNotice = null
        val muted = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 ||
            audioManager.isStreamMute(AudioManager.STREAM_MUSIC)
        if (muted) {
            metronomeNotice = "TURN UP MEDIA VOLUME"
        }
        metronome.start(
            initialBpm = store.bpm,
            initialBeatsPerBar = store.beatsPerBar,
            onBeat = { beat -> currentBeat = beat % store.beatsPerBar },
            onError = { message ->
                metronomeNotice = message
                playing = false
                currentBeat = -1
            }
        )
        playing = true
    }

    fun stopAll() {
        stopListening()
        stopMetronome()
    }

    fun toggleMetronome() {
        if (playing || metronome.isRunning) stopMetronome() else startMetronome()
    }

    fun openAppSettings() {
        try {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
            )
        } catch (_: Exception) {
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            microphoneBlocked = false
            startListening()
        } else {
            microphoneBlocked = true
        }
    }

    fun onListenClick() {
        if (listening) {
            stopListening()
            return
        }
        val granted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        when {
            granted -> startListening()
            microphoneBlocked && permissionRequests >= 2 -> openAppSettings()
            else -> {
                permissionRequests++
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    fun selectMode(next: Int) {
        if (next == mode) return
        stopAll()
        mode = next
    }

    LaunchedEffect(playing, metronomeNotice) {
        if (!playing || metronomeNotice != "TURN UP MEDIA VOLUME") return@LaunchedEffect
        while (playing) {
            val stillMuted =
                audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 ||
                    audioManager.isStreamMute(AudioManager.STREAM_MUSIC)
            if (!stillMuted) {
                metronomeNotice = null
                break
            }
            delay(500)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { stopAll() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            microphoneBlocked = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            tuner.stop()
            metronome.stop()
        }
    }

    val view = LocalView.current
    LaunchedEffect(listening, playing) {
        view.keepScreenOn = listening || playing
    }
    DisposableEffect(Unit) {
        onDispose { view.keepScreenOn = false }
    }

    BackHandler(enabled = sheet != null) { sheet = null }

    Box(Modifier.fillMaxSize().background(LimeWhite)) {
        LimeBackground(backdrop = backdrop)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            TopBar(
                backdrop = backdrop,
                onSettings = { sheet = Sheet.SETTINGS },
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (mode == 0) {
                    TunerScreen(
                        backdrop = backdrop,
                        instrument = instrument,
                        tuning = tuning,
                        a4 = store.a4,
                        reading = reading,
                        listening = listening,
                        microphoneBlocked = microphoneBlocked,
                        notice = tunerNotice,
                        onListenClick = ::onListenClick
                    )
                } else {
                    MetronomeScreen(
                        backdrop = backdrop,
                        bpm = store.bpm,
                        beatsPerBar = store.beatsPerBar,
                        playing = playing,
                        currentBeat = currentBeat,
                        notice = metronomeNotice,
                        onBpmChange = { value ->
                            store.updateBpm(value)
                            metronome.updateTempo(store.bpm)
                        },
                        onBeatsChange = { value ->
                            store.updateBeatsPerBar(value)
                            metronome.updateBeatsPerBar(store.beatsPerBar)
                            currentBeat = -1
                        },
                        onToggle = ::toggleMetronome
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                BottomTabs(
                    backdrop = backdrop,
                    selected = mode,
                    onSelect = ::selectMode
                )
            }
        }

        if (sheet != null) {
            val scrimInteraction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.10f))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null
                    ) { sheet = null }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                when (sheet) {
                    Sheet.SETTINGS -> SettingsPanel(
                        backdrop = backdrop,
                        a4 = store.a4,
                        instrumentName = instrument.name,
                        tuningName = tuning.name,
                        versionName = BuildConfig.VERSION_NAME,
                        onInstrumentClick = { sheet = Sheet.INSTRUMENT },
                        onA4Change = { store.updateA4(it) },
                        onClose = { sheet = null }
                    )

                    Sheet.INSTRUMENT -> InstrumentPicker(
                        backdrop = backdrop,
                        instrument = instrument,
                        tuning = tuning,
                        onInstrument = { id -> store.setInstrument(id, 0) },
                        onTuning = { index ->
                            store.setTuning(index)
                            sheet = Sheet.SETTINGS
                        },
                        onClose = { sheet = Sheet.SETTINGS }
                    )

                    null -> Unit
                }
            }
        }
    }
}