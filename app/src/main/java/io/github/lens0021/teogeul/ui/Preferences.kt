package io.github.lens0021.teogeul.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.inputmethod.InputMethodManager
import androidx.annotation.ArrayRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import io.github.lens0021.teogeul.R
import io.github.lens0021.teogeul.input.ImeStatusHelper
import io.github.lens0021.teogeul.model.KeyMapping
import io.github.lens0021.teogeul.model.KeyStroke
import io.github.lens0021.teogeul.model.VirtualKeyAction

// Utility

fun formatKeyCode(keyCode: Int): String {
    val raw = KeyEvent.keyCodeToString(keyCode)
    return if (raw.startsWith("KEYCODE_")) raw.removePrefix("KEYCODE_") else raw
}

data class ImeUiStatus(
    val teogeulEnabled: Boolean,
    val currentImeLabel: String?,
)

fun readImeUiStatus(context: Context): ImeUiStatus {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    val pm = context.packageManager
    fun toInstalled(list: List<android.view.inputmethod.InputMethodInfo>) =
        list.map { info ->
            ImeStatusHelper.InstalledIme(
                id = info.id,
                packageName = info.packageName,
                label = info.loadLabel(pm).toString(),
            )
        }
    val enabled = toInstalled(imm.enabledInputMethodList)
    val installed = toInstalled(imm.inputMethodList).ifEmpty { enabled }
    val currentId =
        Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
    return ImeUiStatus(
        teogeulEnabled = ImeStatusHelper.isImeEnabled(context.packageName, enabled),
        currentImeLabel = ImeStatusHelper.currentImeLabel(currentId, installed),
    )
}

@Composable
fun rememberImeUiStatus(): ImeUiStatus {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    var status by remember { mutableStateOf(readImeUiStatus(context)) }

    fun refresh() {
        status = readImeUiStatus(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    refresh()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    DisposableEffect(view) {
        val listener =
            ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
                if (hasFocus) {
                    refresh()
                }
            }
        view.viewTreeObserver.addOnWindowFocusChangeListener(listener)
        onDispose { view.viewTreeObserver.removeOnWindowFocusChangeListener(listener) }
    }
    return status
}

/** 제목 오른쪽에 현재 값을 강조색(또는 꺼짐일 때 흐린 색)으로 붙입니다. 긴 제목은 줄바꿈됩니다. */
@Composable
fun PreferenceTitleRow(
    title: String,
    value: String? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueHighlighted: Boolean = true,
) {
    val titleColor =
        if (enabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        }
    val valueColor =
        when {
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            valueHighlighted -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = titleColor,
            modifier = Modifier.weight(1f),
        )
        if (!value.isNullOrEmpty()) {
            Text(
                text = stringResource(R.string.preference_current_value, value),
                style = MaterialTheme.typography.bodyLarge,
                color = valueColor,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
fun stringArrayResource(
    @ArrayRes id: Int,
): Array<String> {
    val context = LocalContext.current
    return remember(id) { context.resources.getStringArray(id) }
}

// ===== Basic Preference Components =====

@Composable
fun PreferenceCategory(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
fun PreferenceItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    currentValue: String? = null,
    enabled: Boolean = true,
) {
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
        ) {
            PreferenceTitleRow(
                title = title,
                value = currentValue,
                enabled = enabled,
            )
            if (summary != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun CheckboxPreference(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
) {
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { onCheckedChange(!checked) },
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color =
                        if (enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        },
                )
                if (summary != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        }
    }
}

@Composable
fun ListPreference(
    title: String,
    entries: List<String>,
    entryValues: List<String>,
    selectedValue: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
) {
    var showDialog by remember { mutableStateOf(false) }

    val selectedLabel = entries.getOrNull(entryValues.indexOf(selectedValue)) ?: selectedValue

    PreferenceItem(
        title = title,
        summary = summary,
        currentValue = selectedLabel,
        onClick = { showDialog = true },
        enabled = enabled,
        modifier = modifier,
    )

    if (showDialog) {
        val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.9f).dp
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(title) },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = maxDialogHeight),
                ) {
                    itemsIndexed(entries) { index, entry ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onValueChange(entryValues[index])
                                        showDialog = false
                                    }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selectedValue == entryValues[index],
                                onClick = {
                                    onValueChange(entryValues[index])
                                    showDialog = false
                                },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = entry)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(stringResource(R.string.dialog_button_cancel))
                }
            },
        )
    }
}

// ===== Custom Preference Components =====

@Composable
fun KeyboardListPreference(
    title: String,
    summary: String,
    entries: List<String>,
    entryValues: List<String>,
    selectedValue: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ListPreference(
        title = title,
        summary = summary,
        entries = entries,
        entryValues = entryValues,
        selectedValue = selectedValue,
        onValueChange = onValueChange,
        modifier = modifier,
    )
}

@Composable
fun IntEditTextPreference(
    title: String,
    summary: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var showDialog by remember { mutableStateOf(false) }

    PreferenceItem(
        title = title,
        summary = summary,
        currentValue = value.toString(),
        onClick = { showDialog = true },
        enabled = enabled,
        modifier = modifier,
    )

    if (showDialog) {
        var textValue by remember { mutableStateOf(value.toString()) }
        val isError = textValue.toIntOrNull() == null

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(title) },
            text = {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = isError,
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        textValue.toIntOrNull()?.let {
                            onValueChange(it)
                            showDialog = false
                        }
                    },
                    enabled = !isError,
                ) {
                    Text(stringResource(R.string.dialog_button_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(stringResource(R.string.dialog_button_cancel))
                }
            },
        )
    }
}

@Composable
fun KeystrokePreference(
    title: String,
    summary: String,
    keystrokeValue: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by remember { mutableStateOf(false) }

    val currentLabel =
        keystrokeValue.toIntOrNull()?.let { formatKeyCode(it) } ?: keystrokeValue

    PreferenceItem(
        title = title,
        summary = summary,
        currentValue = currentLabel,
        onClick = { showDialog = true },
        modifier = modifier,
    )

    if (showDialog) {
        val stroke = remember(keystrokeValue) { KeyStroke.parse(keystrokeValue) }
        var keyCode by remember { mutableStateOf(stroke.keyCode) }

        Dialog(onDismissRequest = { showDialog = false }) {
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Key display
                    OutlinedTextField(
                        value = KeyEvent.keyCodeToString(keyCode),
                        onValueChange = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Key capture view
                    AndroidView(
                        factory = { context ->
                            View(context).apply {
                                isFocusable = true
                                isFocusableInTouchMode = true
                                setOnKeyListener { _, kc, event ->
                                    if (event.action == KeyEvent.ACTION_DOWN) {
                                        keyCode = kc
                                    }
                                    true
                                }
                                requestFocus()
                            }
                        },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { showDialog = false }) {
                            Text(stringResource(R.string.dialog_button_cancel))
                        }
                        TextButton(
                            onClick = {
                                val newStroke = KeyStroke(keyCode)
                                onValueChange(newStroke.serialize())
                                showDialog = false
                            },
                        ) {
                            Text(stringResource(R.string.dialog_button_ok))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EnableInputMethodPreference(
    title: String,
    summary: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val status = rememberImeUiStatus()
    val currentValue =
        if (status.teogeulEnabled) {
            stringResource(R.string.preference_ime_enabled)
        } else {
            stringResource(R.string.preference_ime_disabled)
        }

    PreferenceItem(
        title = title,
        summary = summary,
        currentValue = currentValue,
        onClick = {
            context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        },
        modifier = modifier,
    )
}

@Composable
fun PickInputMethodPreference(
    title: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val status = rememberImeUiStatus()
    val currentLabel =
        status.currentImeLabel ?: stringResource(R.string.preference_current_ime_unknown)

    PreferenceItem(
        title = title,
        currentValue = currentLabel,
        onClick = {
            val inputMethodManager = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            inputMethodManager.showInputMethodPicker()
        },
        modifier = modifier,
    )
}

/** 알림을 보내는 버튼입니다(대체 수단). 알림 권한(Android 13+)이 없으면 요청합니다. */
@Composable
fun NotifyPickInputMethodPreference(
    title: String,
    summary: String,
    showToast: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    fun sendOrExplain() {
        if (PickerNotification.canPost(context)) {
            PickerNotification.send(context, showToast)
            PhonePicker.toast(context, true, R.string.picker_toast_notification_sent)
        } else {
            PhonePicker.toast(context, true, R.string.picker_toast_notification_denied)
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                sendOrExplain()
            } else {
                PhonePicker.toast(context, true, R.string.picker_toast_notification_denied)
            }
        }

    PreferenceItem(
        title = title,
        summary = summary,
        onClick = {
            if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                PhonePicker.toast(context, true, R.string.picker_toast_asking_permission)
                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } else {
                sendOrExplain()
            }
        },
        modifier = modifier,
    )
}

/**
 * 추천 버튼: 휴대폰 화면이 켜져 있으면 선택 창을 바로 휴대폰에 띄우고,
 * 꺼져 있거나 잠겨 있으면 알림을 보냅니다(알림 권한이 없으면 선택 창을 직접 띄웁니다).
 */
@Composable
fun SmartPhonePickerPreference(
    title: String,
    summary: String,
    showToast: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    PreferenceItem(
        title = title,
        summary = summary,
        onClick = { PhonePicker.smartLaunch(context, showToast) },
        modifier = modifier,
    )
}

/**
 * Samsung DeX 확장 화면에서는 선택 창에 삼성 키보드만 보이는 경우가 있어,
 * 휴대폰(기본 디스플레이) 화면에서 선택 창을 띄우는 우회 버튼입니다.
 */
@Composable
fun PickInputMethodOnPhonePreference(
    title: String,
    summary: String,
    showToast: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    PreferenceItem(
        title = title,
        summary = summary,
        onClick = { PhonePicker.launchDirect(context, showToast, R.string.picker_toast_direct) },
        modifier = modifier,
    )
}

@Composable
fun KeyMappingsPreference(
    title: String,
    mappings: List<KeyMapping>,
    onMappingsChange: (List<KeyMapping>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    var editingIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = modifier) {
        // Header with "Add new item" button
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        editingIndex = null
                        showDialog = true
                    },
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    PreferenceTitleRow(
                        title = title,
                        value =
                            if (mappings.isEmpty()) {
                                stringResource(R.string.preference_current_none)
                            } else {
                                mappings.joinToString(", ") { mapping ->
                                    "${formatKeyCode(mapping.physicalKey)} → ${VirtualKeyAction.getDisplayName(mapping.virtualAction, context)}"
                                }
                            },
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text =
                            if (mappings.isEmpty()) {
                                stringResource(R.string.key_mappings_empty)
                            } else {
                                stringResource(R.string.key_mappings_add)
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = {
                        editingIndex = null
                        showDialog = true
                    },
                ) {
                    Text(stringResource(R.string.key_mappings_add))
                }
            }
        }

        // List of existing mappings
        mappings.forEachIndexed { index, mapping ->
            Surface(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            editingIndex = index
                            showDialog = true
                        },
            ) {
                Row(
                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = KeyEvent.keyCodeToString(mapping.physicalKey),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "→ ${VirtualKeyAction.getDisplayName(mapping.virtualAction, context)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            val newMappings = mappings.toMutableList()
                            newMappings.removeAt(index)
                            onMappingsChange(newMappings)
                        },
                    ) {
                        Text("✕", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }

    if (showDialog) {
        val initialMapping =
            editingIndex?.let { index ->
                mappings.getOrNull(index)
            }
        KeyMappingDialog(
            onDismiss = {
                showDialog = false
                editingIndex = null
            },
            onConfirm = { newMapping ->
                val newMappings = mappings.toMutableList()
                if (editingIndex != null && editingIndex in newMappings.indices) {
                    newMappings[editingIndex ?: 0] = newMapping
                } else {
                    newMappings.add(newMapping)
                }
                onMappingsChange(newMappings)
                showDialog = false
                editingIndex = null
            },
            initialMapping = initialMapping,
        )
    }
}

@Composable
private fun KeyMappingDialog(
    onDismiss: () -> Unit,
    onConfirm: (KeyMapping) -> Unit,
    initialMapping: KeyMapping? = null,
) {
    val context = LocalContext.current
    var physicalKeyCode by remember { mutableStateOf(initialMapping?.physicalKey) }
    var selectedAction by remember { mutableStateOf(initialMapping?.virtualAction) }
    var useDropdown by
        remember {
            mutableStateOf(
                when (val action = initialMapping?.virtualAction) {
                    is VirtualKeyAction.SendKeyEvent ->
                        action.keyCode == KeyEvent.KEYCODE_LANGUAGE_SWITCH
                    else -> true
                },
            )
        }
    var showActionDropdown by remember { mutableStateOf(false) }

    // Available predefined actions
    val predefinedActions =
        remember {
            listOf(
                VirtualKeyAction.ToggleLanguage,
                VirtualKeyAction.SendKeyEvent(KeyEvent.KEYCODE_LANGUAGE_SWITCH),
                VirtualKeyAction.OpenIMEPicker,
            )
        }

    val isValid = physicalKeyCode != null && selectedAction != null

    Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.key_mapping_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Physical key section
                Text(
                    text = stringResource(R.string.key_mapping_physical_key),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))

                KeyCaptureField(
                    value =
                        physicalKeyCode?.let { KeyEvent.keyCodeToString(it) }
                            ?: stringResource(R.string.key_mapping_press_key),
                    onKeyCaptured = { physicalKeyCode = it },
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Virtual action section
                Text(
                    text = stringResource(R.string.key_mapping_virtual_action),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Dropdown / Direct input toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.key_mapping_use_dropdown),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = useDropdown,
                        onCheckedChange = { useDropdown = it },
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (useDropdown) {
                    // Dropdown selection
                    OutlinedTextField(
                        value =
                            selectedAction?.let { VirtualKeyAction.getDisplayName(it, context) }
                                ?: stringResource(R.string.key_mapping_select_action),
                        onValueChange = {},
                        enabled = false,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { showActionDropdown = true },
                    )

                    DropdownMenu(
                        expanded = showActionDropdown,
                        onDismissRequest = { showActionDropdown = false },
                    ) {
                        predefinedActions.forEach { action ->
                            DropdownMenuItem(
                                text = { Text(VirtualKeyAction.getDisplayName(action, context)) },
                                onClick = {
                                    selectedAction = action
                                    showActionDropdown = false
                                },
                            )
                        }
                    }
                } else {
                    val virtualKeyText =
                        (selectedAction as? VirtualKeyAction.SendKeyEvent)
                            ?.keyCode
                            ?.let { KeyEvent.keyCodeToString(it) }
                            ?: stringResource(R.string.key_mapping_press_virtual_key)

                    KeyCaptureField(
                        value = virtualKeyText,
                        onKeyCaptured = { selectedAction = VirtualKeyAction.SendKeyEvent(it) },
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.dialog_button_cancel))
                    }
                    TextButton(
                        onClick = {
                            val pkc = physicalKeyCode
                            val sa = selectedAction
                            if (pkc != null && sa != null) {
                                onConfirm(KeyMapping(pkc, sa))
                            }
                        },
                        enabled = isValid,
                    ) {
                        Text(stringResource(R.string.dialog_button_ok))
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyCaptureField(
    value: String,
    onKeyCaptured: (Int) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = {},
        enabled = false,
        modifier = Modifier.fillMaxWidth(),
    )

    Spacer(modifier = Modifier.height(8.dp))

    AndroidView(
        factory = { ctx ->
            View(ctx).apply {
                isFocusable = true
                isFocusableInTouchMode = true
                setOnKeyListener { _, kc, event ->
                    if (event.action == KeyEvent.ACTION_DOWN) {
                        onKeyCaptured(kc)
                    }
                    true
                }
                requestFocus()
            }
        },
        modifier =
            Modifier
                .fillMaxWidth()
                .height(50.dp),
    )
}
