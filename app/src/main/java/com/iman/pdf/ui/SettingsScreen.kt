package com.iman.pdf.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.iman.pdf.data.AppLock
import androidx.core.os.LocaleListCompat
import com.iman.pdf.data.UserPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Values must match what ViewerScreen / ViewerReading read.
private val themeOptions = listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark")
private val languageOptions = listOf(
    "system" to "System",
    "en" to "EN",
    "bn" to "বাংলা",
    "hi" to "हिन्दी"
)
private val readingOptions = listOf(
    "normal" to "Normal",
    "night" to "Night",
    "sepia" to "Sepia"
)
private val transitionOptions = listOf(
    "continuous" to "Continuous",
    "snap" to "Page by page"
)
// Index into the speed list in ViewerReading: 0.75x, 1x, 1.25x, 1.5x, 2x
private val speedOptions = listOf(
    0 to "0.75x",
    1 to "1x",
    2 to "1.25x",
    3 to "1.5x",
    4 to "2x"
)
// Index into the voice list in ViewerReading: system, en, hi, bn
private val voiceOptions = listOf(
    0 to "System",
    1 to "English",
    2 to "Hindi",
    3 to "Bengali"
)

private fun applyLocale(code: String) {
    val list = if (code == "system") {
        LocaleListCompat.getEmptyLocaleList()
    } else {
        LocaleListCompat.forLanguageTags(code)
    }
    AppCompatDelegate.setApplicationLocales(list)
}

private fun cacheSize(dir: File): Long =
    dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

private fun clearCache(dir: File) {
    dir.listFiles()?.forEach { it.deleteRecursively() }
}

private fun sizeLabel(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        kb < 1 -> "$bytes B"
        mb < 1 -> String.format("%.0f KB", kb)
        else -> String.format("%.1f MB", mb)
    }
}

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { UserPrefs(context) }

    val theme by prefs.themeMode.collectAsState(initial = "SYSTEM")
    val language by prefs.language.collectAsState(initial = "system")
    val photo by prefs.photoPath.collectAsState(initial = "")
    val reading by prefs.readingMode.collectAsState(initial = "normal")
    val transition by prefs.pageTransition.collectAsState(initial = "continuous")
    val speedIndex by prefs.ttsSpeedIndex.collectAsState(initial = 1)
    val voiceIndex by prefs.ttsVoiceIndex.collectAsState(initial = 0)
    val hideRecent by prefs.hideRecentDocuments.collectAsState(initial = false)
    var appLockEnabled by remember { mutableStateOf(AppLock.isEnabled(context)) }
    var appLockMode by remember { mutableStateOf(AppLock.mode(context)) }
    var biometricEnabled by remember { mutableStateOf(AppLock.biometricEnabled(context)) }
    var showPinSetup by remember { mutableStateOf(false) }
    var showPatternSetup by remember { mutableStateOf(false) }
    var showDisableLock by remember { mutableStateOf(false) }
    var pinEntry by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf<String?>(null) }
    var pinMessage by remember { mutableStateOf("Create a 4–8 digit PIN") }
    var disableEntry by remember { mutableStateOf("") }

    var nameField by remember { mutableStateOf("") }
    var cacheBytes by remember { mutableLongStateOf(0L) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = ProfilePhoto.save(context, uri)
                if (path != null) {
                    prefs.setPhotoPath(path)
                } else {
                    Toast.makeText(context, "Could not use this photo", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        nameField = prefs.userName.first()
        cacheBytes = withContext(Dispatchers.IO) { cacheSize(context.cacheDir) }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Profile
            SettingCard(icon = Icons.Outlined.Person, title = "Profile") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(
                        path = photo,
                        size = 72.dp,
                        modifier = Modifier.clickable { picker.launch("image/*") }
                    )
                    Column(modifier = Modifier.padding(start = 16.dp)) {
                        TextButton(
                            onClick = { picker.launch("image/*") },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                        ) {
                            Text(if (photo.isEmpty()) "Add photo" else "Change photo")
                        }
                        if (photo.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        prefs.setPhotoPath("")
                                        ProfilePhoto.clear(context)
                                    }
                                },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                            ) {
                                Text("Remove photo")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = nameField,
                    onValueChange = { nameField = it },
                    label = { Text("Your name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val value = nameField.trim()
                        if (value.isNotEmpty()) {
                            scope.launch { prefs.setUserName(value) }
                            Toast.makeText(context, "Name saved", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save name")
                }
            }

            // Reading
            SettingCard(icon = Icons.Outlined.MenuBook, title = "Default reading mode") {
                ChoiceRow(readingOptions, reading) { value ->
                    scope.launch { prefs.setReadingMode(value) }
                }
            }
            SettingCard(icon = Icons.Outlined.SwapHoriz, title = "Page transition") {
                ChoiceRow(transitionOptions, transition) { value ->
                    scope.launch { prefs.setPageTransition(value) }
                }
            }

            // Read aloud
            SettingCard(icon = Icons.Outlined.VolumeUp, title = "Read aloud: default speed") {
                ChoiceRow(speedOptions, speedIndex) { value ->
                    scope.launch { prefs.setTtsSpeedIndex(value) }
                }
            }
            SettingCard(icon = Icons.Outlined.Mic, title = "Read aloud: default voice") {
                ChoiceRow(voiceOptions, voiceIndex) { value ->
                    scope.launch { prefs.setTtsVoiceIndex(value) }
                }
            }

            // Storage
            SettingCard(icon = Icons.Outlined.Storage, title = "Storage") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Temporary files: " + sizeLabel(cacheBytes),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                withContext(Dispatchers.IO) { clearCache(context.cacheDir) }
                                cacheBytes = withContext(Dispatchers.IO) {
                                    cacheSize(context.cacheDir)
                                }
                                Toast.makeText(context, "Cache cleared", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null)
                        Text("Clear cache", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }

            // App lock — PRD FR-69: PIN, pattern and device biometrics.
            SettingCard(icon = Icons.Outlined.VisibilityOff, title = "App lock") {
                Text(
                    text = if (appLockEnabled) {
                        "Enabled • ${if (appLockMode == AppLock.MODE_PATTERN) "Pattern" else "PIN"}"
                    } else {
                        "Protect Iman with a PIN, pattern, or device biometric."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        firstPin = null
                        pinEntry = ""
                        pinMessage = "Create a 4–8 digit PIN"
                        showPinSetup = true
                    }, modifier = Modifier.weight(1f)) {
                        Text(if (appLockEnabled && appLockMode == AppLock.MODE_PIN) "Change PIN" else "Set PIN")
                    }
                    OutlinedButton(onClick = { showPatternSetup = true }, modifier = Modifier.weight(1f)) {
                        Text(if (appLockEnabled && appLockMode == AppLock.MODE_PATTERN) "Change pattern" else "Set pattern")
                    }
                }
                if (appLockEnabled) {
                    TextButton(onClick = {
                        disableEntry = ""
                        showDisableLock = true
                    }) { Text("Turn off app lock") }
                }
                val biometricAvailable = AppLock.canUseBiometric(context)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fingerprint / face unlock", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (biometricAvailable) "Uses biometrics enrolled on this device."
                            else "No supported biometric is enrolled on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = biometricEnabled,
                        enabled = appLockEnabled && biometricAvailable,
                        onCheckedChange = { enabled ->
                            val host = context as? FragmentActivity
                            if (!enabled) {
                                AppLock.setBiometric(context, false)
                                biometricEnabled = false
                            } else if (host != null) {
                                val prompt = BiometricPrompt(
                                    host,
                                    ContextCompat.getMainExecutor(host),
                                    object : BiometricPrompt.AuthenticationCallback() {
                                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                            AppLock.setBiometric(context, true)
                                            biometricEnabled = true
                                            Toast.makeText(context, "Biometric unlock enabled", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                val info = BiometricPrompt.PromptInfo.Builder()
                                    .setTitle("Enable biometric unlock")
                                    .setSubtitle("Confirm with your device fingerprint or face")
                                    .setNegativeButtonText("Cancel")
                                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                                    .build()
                                prompt.authenticate(info)
                            }
                        }
                    )
                }
            }

            // Theme
            SettingCard(icon = Icons.Outlined.Palette, title = "Theme") {
                ChoiceRow(themeOptions, theme) { value ->
                    scope.launch { prefs.setThemeMode(value) }
                }
            }

            // Language
            SettingCard(icon = Icons.Outlined.Language, title = "Language") {
                ChoiceRow(languageOptions, language) { value ->
                    scope.launch {
                        prefs.setLanguage(value)
                        applyLocale(value)
                    }
                }
            }

            // Privacy
            SettingCard(icon = Icons.Outlined.VisibilityOff, title = "Privacy") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hide recent documents", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Hides the Recent list. Starred and on-device files stay visible.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = hideRecent,
                        onCheckedChange = { value ->
                            scope.launch { prefs.setHideRecentDocuments(value) }
                        }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "ImAn PDF Reader • Version 1.0",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (showPinSetup) {
            AlertDialog(
                onDismissRequest = { showPinSetup = false },
                title = { Text("Set app PIN") },
                text = {
                    Column {
                        Text(pinMessage)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = pinEntry,
                            onValueChange = { value ->
                                if (value.length <= 8 && value.all(Char::isDigit)) pinEntry = value
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (pinEntry.length !in 4..8) {
                            pinMessage = "PIN must contain 4–8 digits"
                        } else if (firstPin == null) {
                            firstPin = pinEntry
                            pinEntry = ""
                            pinMessage = "Enter the same PIN again to confirm"
                        } else if (firstPin == pinEntry) {
                            AppLock.setPin(context, pinEntry, AppLock.MODE_PIN)
                            appLockEnabled = true
                            appLockMode = AppLock.MODE_PIN
                            biometricEnabled = AppLock.biometricEnabled(context)
                            showPinSetup = false
                            Toast.makeText(context, "App lock enabled", Toast.LENGTH_SHORT).show()
                        } else {
                            firstPin = null
                            pinEntry = ""
                            pinMessage = "PINs did not match. Create your PIN again"
                        }
                    }) { Text("Continue") }
                },
                dismissButton = { TextButton(onClick = { showPinSetup = false }) { Text("Cancel") } }
            )
        }

        if (showPatternSetup) {
            PatternSetupDialog(
                onSave = { code ->
                    AppLock.setPin(context, code, AppLock.MODE_PATTERN)
                    appLockEnabled = true
                    appLockMode = AppLock.MODE_PATTERN
                    showPatternSetup = false
                    Toast.makeText(context, "Pattern lock enabled", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showPatternSetup = false }
            )
        }

        if (showDisableLock) {
            AlertDialog(
                onDismissRequest = { showDisableLock = false },
                title = { Text("Turn off app lock?") },
                text = {
                    Column {
                        Text(if (appLockMode == AppLock.MODE_PATTERN) "Draw your current pattern to confirm." else "Enter your current PIN to confirm.")
                        if (appLockMode == AppLock.MODE_PATTERN) {
                            PatternPad(modifier = Modifier.fillMaxWidth().height(220.dp)) { code ->
                                if (AppLock.checkPin(context, code)) {
                                    AppLock.disable(context)
                                    appLockEnabled = false
                                    biometricEnabled = false
                                    showDisableLock = false
                                } else {
                                    Toast.makeText(context, "Incorrect pattern", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = disableEntry,
                                onValueChange = { value ->
                                    if (value.length <= 8 && value.all(Char::isDigit)) disableEntry = value
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                visualTransformation = PasswordVisualTransformation()
                            )
                        }
                    }
                },
                confirmButton = {
                    if (appLockMode != AppLock.MODE_PATTERN) {
                        TextButton(onClick = {
                            if (AppLock.checkPin(context, disableEntry)) {
                                AppLock.disable(context)
                                appLockEnabled = false
                                biometricEnabled = false
                                showDisableLock = false
                            } else {
                                disableEntry = ""
                                Toast.makeText(context, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                            }
                        }) { Text("Turn off") }
                    }
                },
                dismissButton = { TextButton(onClick = { showDisableLock = false }) { Text("Cancel") } }
            )
        }
    }
}

@Composable
private fun SettingCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = title,
                    modifier = Modifier.padding(start = 10.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ChoiceRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option.first == selected,
                onClick = { onSelect(option.first) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                label = {
                    Text(
                        text = option.second,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            )
        }
    }
}
