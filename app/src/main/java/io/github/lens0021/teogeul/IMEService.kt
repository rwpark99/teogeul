package io.github.lens0021.teogeul

import android.content.Context
import android.hardware.input.InputManager
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.provider.Settings
import android.os.Looper
import android.util.Log
import android.widget.Toast
import android.view.InputDevice
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import io.github.lens0021.teogeul.config.SettingsDefaults
import io.github.lens0021.teogeul.config.SettingsRepository
import io.github.lens0021.teogeul.config.SettingsSnapshot
import io.github.lens0021.teogeul.config.settingsDataStore
import io.github.lens0021.teogeul.input.CommitComposingTextEvent
import io.github.lens0021.teogeul.input.InputEventBus
import io.github.lens0021.teogeul.input.InputKeyEvent
import io.github.lens0021.teogeul.input.InputTimeoutEvent
import io.github.lens0021.teogeul.input.KeyEventHandler
import io.github.lens0021.teogeul.input.KeyUpEvent
import io.github.lens0021.teogeul.input.ImeSwitchHelper
import io.github.lens0021.teogeul.input.ImeSwitchPolicy
import io.github.lens0021.teogeul.input.LanguageToggle
import io.github.lens0021.teogeul.input.LanguageToggleOptions
import io.github.lens0021.teogeul.input.LayoutConverter
import io.github.lens0021.teogeul.korean.EngineMode
import io.github.lens0021.teogeul.korean.HangulEngine
import io.github.lens0021.teogeul.korean.HangulEngine.FinishComposingEvent
import io.github.lens0021.teogeul.korean.HangulEngine.HangulEngineEvent
import io.github.lens0021.teogeul.korean.HangulEngine.HangulEngineListener
import io.github.lens0021.teogeul.korean.HangulEngine.SetComposingEvent
import io.github.lens0021.teogeul.model.KeyMappings
import io.github.lens0021.teogeul.model.KeyStroke
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class IMEService() :
    InputMethodService(),
    HangulEngineListener {
    companion object {
        private var instance: IMEService? = null

        @JvmStatic
        fun getInstance(): IMEService? = instance
    }

    protected var inputConnection: InputConnection? = null
    protected var directInputMode: Boolean = true

    private var consumeDownEvent: Boolean = false

    var hangulEngine: HangulEngine = HangulEngine()

    lateinit var currentEngineMode: EngineMode
    var currentLanguage: Int = EngineMode.LANG_KO

    var timeoutEnabled: Boolean = false

    var hardwareMoachigiEnabled: Boolean = false
    var fullMoachigiEnabled: Boolean = true
    var moachigiDelayMs: Int = 0

    var standardJamoEnabled: Boolean = false

    var alphabetLayout: String = "keyboard_alphabet_qwerty"

    var timeoutHandler: Handler? = null

    var hardwareLangKey: KeyStroke? = null // deprecated
    var keyMappings: KeyMappings = KeyMappings.EMPTY
    private val switchHandler = Handler(Looper.getMainLooper())
    private val noHardwareCheck = Runnable { runNoHardwareCheck() }
    private val inputDeviceListener =
        object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) {
                // 키보드가 다시 연결되면 대기 중인 전환을 취소합니다.
                switchHandler.removeCallbacks(noHardwareCheck)
            }

            override fun onInputDeviceChanged(deviceId: Int) = Unit

            override fun onInputDeviceRemoved(deviceId: Int) {
                scheduleNoHardwareCheck()
            }
        }
    var languageToggleOptions: LanguageToggleOptions = LanguageToggleOptions()
    var autoSwitchImeEnabled: Boolean = false
    var debugKeycodeEnabled: Boolean = false
    private var debugToast: Toast? = null

    private val layoutConverter = LayoutConverter()
    private val keyEventHandler by lazy {
        KeyEventHandler(
            layoutConverter = layoutConverter,
            inputConnectionProvider = { inputConnection },
            hangulEngineProvider = { hangulEngine },
            directInputModeProvider = { directInputMode },
            alphabetLayoutProvider = { alphabetLayout },
            hardLangKeyProvider = { hardwareLangKey },
            keyMappingsProvider = { keyMappings },
            currentLanguageProvider = { currentLanguage },
            toggleLanguage = { toggleLanguage() },
            resetCharComposition = { resetCharComposition() },
            currentInputEditorInfoProvider = { currentInputEditorInfo },
            sendDefaultEditorAction = { sendDefaultEditorAction(it) },
            markInput = {},
            sendKeyEvent = { keyEvent ->
                currentInputConnection?.sendKeyEvent(keyEvent)
            },
            openIMEPicker = {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            },
            languageToggleOptionsProvider = { languageToggleOptions },
        )
    }

    private val eventScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var eventJob: Job? = null
    private val settingsRepository by lazy { SettingsRepository(applicationContext.settingsDataStore) }

    init {
        instance = this

        hangulEngine.listener = this
    }

    constructor(context: Context) : this() {
        attachBaseContext(context)
    }

    override fun onCreate() {
        super.onCreate()
        (getSystemService(Context.INPUT_SERVICE) as InputManager?)
            ?.registerInputDeviceListener(inputDeviceListener, switchHandler)
        // 서비스가 다시 만들어져도 마지막 한/영 상태를 이어 갑니다.
        currentLanguage =
            LanguageToggle.restoreLanguage(
                runCatching { runBlocking { settingsRepository.snapshot() }.lastLanguage }.getOrNull(),
            )
        eventJob =
            eventScope.launch {
                InputEventBus.events.collect { event ->
                    when (event) {
                        is InputKeyEvent -> handleInputKey(event)
                        is KeyUpEvent -> handleKeyUp(event)
                        is InputTimeoutEvent -> handleInputTimeout(event)
                        is CommitComposingTextEvent -> handleCommitComposingText(event)
                    }
                }
            }
    }

    override fun onStartInputView(
        attribute: EditorInfo,
        restarting: Boolean,
    ) {
        resetCharComposition()
        super.onStartInputView(attribute, restarting)
        inputConnection = currentInputConnection
        setCandidatesViewShown(false)
        directInputMode = inputConnection == null
        applyPreferences(resetLanguage = true)
        handleNoHardwareOnStart()
    }

    override fun onStartInput(
        attribute: EditorInfo,
        restarting: Boolean,
    ) {
        super.onStartInput(attribute, restarting)
        inputConnection = currentInputConnection
        applyPreferences(resetLanguage = true)
    }

    override fun onFinishInput() {
        resetCharComposition()
        super.onFinishInput()
    }

    override fun onEvent(event: HangulEngineEvent) {
        when (event) {
            is FinishComposingEvent -> inputConnection?.finishComposingText()
            is SetComposingEvent -> inputConnection?.setComposingText(event.composing, 1)
        }
    }

    private fun handleKeyUp(
        @Suppress("UNUSED_PARAMETER") event: KeyUpEvent,
    ) {
        // Shift/Caps 키 상태는 시스템에서 처리합니다.
    }

    private fun handleInputTimeout(
        @Suppress("UNUSED_PARAMETER") event: InputTimeoutEvent,
    ) {
        if (timeoutEnabled) {
            resetCharComposition()
        }
    }

    private fun handleInputKey(event: InputKeyEvent) {
        val keyEvent = event.keyEvent
        // Shift/Caps 키 처리는 시스템에 위임합니다.
        val ret = keyEventHandler.processKeyEvent(keyEvent)
        event.isCancelled = ret
    }

    private fun handleCommitComposingText(
        @Suppress("UNUSED_PARAMETER") event: CommitComposingTextEvent,
    ) {
        currentInputConnection.finishComposingText()
    }

    private fun applyPreferences(resetLanguage: Boolean = false) {
        val snapshot = runBlocking { settingsRepository.snapshot() }
        hardwareMoachigiEnabled = snapshot.hardwareUseMoachigi
        fullMoachigiEnabled = snapshot.hardwareFullMoachigi
        moachigiDelayMs = snapshot.hardwareFullMoachigiDelay
        standardJamoEnabled = snapshot.systemUseStandardJamo
        if (resetLanguage) {
            applyStartLanguage(snapshot.systemStartHangulMode)
        }
        languageToggleOptions =
            LanguageToggleOptions(
                shiftSpaceToggle = snapshot.systemShiftSpaceToggle,
                rightAltToggle = snapshot.systemRightAltToggle,
            )
        autoSwitchImeEnabled = snapshot.systemAutoSwitchIme
        debugKeycodeEnabled = snapshot.systemDebugKeycode
        hardwareLangKey = KeyStroke.parse(snapshot.systemHardwareLangKeyStroke) // deprecated
        keyMappings = KeyMappings.parse(snapshot.systemKeyMappings)

        // 서브타입에서 레이아웃을 지정했다면 우선 적용하고, 없으면 앱 설정을 사용합니다.
        alphabetLayout = resolveAlphabetLayout(snapshot)

        val modeKey =
            if (currentLanguage == EngineMode.LANG_EN) {
                alphabetLayout
            } else {
                snapshot.hardwareHangulLayout
            }
        applyEngineMode(EngineMode.get(modeKey))
    }

    private fun applyStartLanguage(mode: String) {
        currentLanguage = LanguageToggle.startLanguage(mode, currentLanguage)
    }

    private fun applyEngineMode(mode: EngineMode) {
        currentEngineMode = mode
        if (mode == EngineMode.DIRECT) {
            directInputMode = true
            timeoutEnabled = false
            fullMoachigiEnabled = false
            hangulEngine.jamoTable = null
            hangulEngine.setCombinationTable(null)
            return
        }

        val prop = mode.properties
        directInputMode = prop.direct
        timeoutEnabled = prop.timeout
        fullMoachigiEnabled = prop.fullMoachigi
        if (mode.jamoset != null) {
            hangulEngine.jamoSet = mode.jamoset
        } else {
            hangulEngine.jamoTable = mode.layout
        }
        hangulEngine.setCombinationTable(mode.combination)
        hangulEngine.firstMidEnd = standardJamoEnabled
        hangulEngine.moachigi = hardwareMoachigiEnabled
        hangulEngine.fullMoachigi = fullMoachigiEnabled
        if (fullMoachigiEnabled) {
            timeoutEnabled = true
        }
    }

    private fun resetCharComposition() {
        hangulEngine.resetComposition()
    }

    private fun toggleLanguage() {
        currentLanguage = LanguageToggle.toggled(currentLanguage)
        applyPreferences()
        saveLastLanguage(currentLanguage)
    }

    private fun saveLastLanguage(language: Int) {
        ioScope.launch {
            runCatching { settingsRepository.saveLastLanguage(language) }
        }
    }

    private fun showKeyDebug(event: KeyEvent) {
        if (!debugKeycodeEnabled) return
        val action = if (event.action == KeyEvent.ACTION_DOWN) "down" else "up"
        val text =
            "${KeyEvent.keyCodeToString(event.keyCode)} (${event.keyCode}) $action\n" +
                "scan=${event.scanCode} meta=0x${Integer.toHexString(event.metaState)} " +
                "repeat=${event.repeatCount} dev=${event.deviceId}"
        Log.i("TeogeulKey", text.replace("\n", " "))
        debugToast?.cancel()
        debugToast = Toast.makeText(applicationContext, text, Toast.LENGTH_SHORT).also { it.show() }
    }

    override fun hideWindow() {
        super.hideWindow()
        // 물리 키보드가 연결되어 입력창이 숨겨져도 선택된 한글 배열을 유지합니다.
        // (이전에는 여기서 directInputMode를 켜서 영문 패스스루가 될 수 있었습니다.)
        hideStatusIcon()
    }

    override fun onDestroy() {
        super.onDestroy()
        switchHandler.removeCallbacks(noHardwareCheck)
        (getSystemService(Context.INPUT_SERVICE) as InputManager?)
            ?.unregisterInputDeviceListener(inputDeviceListener)
        eventJob?.cancel()
        eventScope.cancel()
        ioScope.cancel()
    }

    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        showKeyDebug(event)
        // 한/영 키는 키업도 항상 소비해 시스템에서 다시 처리(이중 전환)되지 않게 합니다.
        if (LanguageToggle.isToggleKeyUp(keyCode, languageToggleOptions) &&
            keyEventHandlerMappedNothing(keyCode)
        ) {
            consumeDownEvent = false
            return true
        }
        if (!consumeDownEvent) {
            return super.onKeyUp(keyCode, event)
        }
        InputEventBus.emitBlocking(KeyUpEvent(event))
        return true
    }

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        showKeyDebug(event)
        startTimeoutIfNeeded()
        val inputKeyEvent = InputKeyEvent(event)
        InputEventBus.emitBlocking(inputKeyEvent)
        consumeDownEvent = inputKeyEvent.isCancelled
        if (!consumeDownEvent) {
            return super.onKeyDown(keyCode, event)
        }
        return consumeDownEvent
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onEvaluateInputViewShown(): Boolean = super.onEvaluateInputViewShown()

    override fun requestHideSelf(flag: Int) {
        super.requestHideSelf(flag)
        hideWindow()
    }

    override fun setCandidatesViewShown(shown: Boolean) {
        super.setCandidatesViewShown(shown)
        if (shown) {
            showWindow(true)
        }
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        outInsets.contentTopInsets = outInsets.visibleTopInsets
    }

    private fun resolveAlphabetLayout(snapshot: SettingsSnapshot): String {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager?
        val currentSubtype = imm?.currentInputMethodSubtype
        val subtypeLayout =
            currentSubtype?.extraValue?.let { extraValue ->
                Regex("KeyboardLayoutSet=(\\w+)").find(extraValue)?.groupValues?.get(1)
            }
        return if (subtypeLayout != null &&
            subtypeLayout != SettingsDefaults.HARDWARE_ALPHABET_LAYOUT
        ) {
            subtypeLayout
        } else {
            snapshot.hardwareAlphabetLayout
        }
    }

    private fun keyEventHandlerMappedNothing(keyCode: Int): Boolean = keyMappings.mappings.none { it.physicalKey == keyCode }

    /**
     * 화면 키보드가 요청되었을 때(onStartInputView) 물리 키보드가 없는지 잠시 뒤 다시 확인합니다.
     * 입력창이 숨겨졌다는 이유만으로는 전환하지 않습니다.
     */
    private fun handleNoHardwareOnStart() {
        scheduleNoHardwareCheck()
    }

    private fun scheduleNoHardwareCheck() {
        switchHandler.removeCallbacks(noHardwareCheck)
        if (!autoSwitchImeEnabled) {
            return
        }
        switchHandler.postDelayed(noHardwareCheck, ImeSwitchPolicy.DEBOUNCE_MS)
    }

    private fun runNoHardwareCheck() {
        val enabled =
            runCatching { runBlocking { settingsRepository.snapshot() }.systemAutoSwitchIme }
                .getOrDefault(autoSwitchImeEnabled)
        autoSwitchImeEnabled = enabled
        if (ImeSwitchPolicy.shouldSwitchAway(
                autoSwitchEnabled = enabled,
                teogeulIsCurrentIme = isTeogeulCurrentIme(),
                keyboardAttached = isPhysicalKeyboardAttached(),
            )
        ) {
            switchAwayFromTeogeul()
        }
    }

    private fun isTeogeulCurrentIme(): Boolean {
        val id = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        return id != null && id.startsWith("$packageName/")
    }

    /**
     * 화면 키보드가 필요할 때 터글을 떠납니다.
     * 1) 시스템 API로 직전 입력기
     * 2) 기억된 직전 입력기 또는 삼성 키보드
     * 3) 다음 입력기
     */
    private fun switchAwayFromTeogeul() {
        if (switchToPreviousInputMethod()) {
            return
        }
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager?
        if (imm == null) {
            switchToNextInputMethod(false)
            return
        }
        val currentId = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        val enabled =
            imm.enabledInputMethodList.map { info ->
                ImeSwitchHelper.EnabledIme(info.id, info.packageName)
            }
        val fallbackId = ImeSwitchHelper.fallbackImeId(currentId, enabled)
        if (fallbackId != null) {
            try {
                switchInputMethod(fallbackId)
                return
            } catch (_: Exception) {
                // 폴백 ID로 전환에 실패하면 다음 입력기로 넘어갑니다.
            }
        }
        switchToNextInputMethod(false)
    }

    private fun isPhysicalKeyboardAttached(): Boolean {
        val devices =
            InputDevice
                .getDeviceIds()
                .toList()
                .mapNotNull { InputDevice.getDevice(it) }
                .map {
                    ImeSwitchPolicy.KeyboardDevice(
                        id = it.id,
                        isVirtual = it.isVirtual,
                        keyboardType = it.keyboardType,
                        sources = it.sources,
                    )
                }
        val config = resources.configuration
        return ImeSwitchPolicy.isPhysicalKeyboardAttached(
            devices,
            config.keyboard,
            config.hardKeyboardHidden,
        )
    }

    private fun startTimeoutIfNeeded() {
        if (timeoutHandler != null) {
            return
        }
        // 모아치기 입력 지연 타이머는 중복으로 등록하지 않습니다.
        timeoutHandler = Handler(Looper.getMainLooper())
        timeoutHandler?.postDelayed({
            InputEventBus.emitBlocking(InputTimeoutEvent())
            timeoutHandler = null
        }, moachigiDelayMs.toLong())
    }
}
