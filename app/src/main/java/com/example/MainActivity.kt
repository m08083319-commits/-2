package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dataStore = AlphaDataStore(this)
        dataStore.initializeFakeKeysIfNeeded()

        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AlphaApp(
                        modifier = Modifier.padding(innerPadding),
                        dataStore = dataStore
                    )
                }
            }
        }
    }
}

enum class TabState { TEXT, FILES, SELF_DESTRUCT }

@Composable
fun AlphaApp(modifier: Modifier = Modifier, dataStore: AlphaDataStore) {
    var isUnlocked by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableStateOf(0) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            shakeOffset.animateTo(20f, animationSpec = tween(50))
            shakeOffset.animateTo(-20f, animationSpec = tween(50))
            shakeOffset.animateTo(10f, animationSpec = tween(50))
            shakeOffset.animateTo(-10f, animationSpec = tween(50))
            shakeOffset.animateTo(0f, animationSpec = tween(50))
        }
    }

    if (!isUnlocked) {
        LockScreen(
            modifier = modifier.graphicsLayer { translationX = shakeOffset.value },
            onUnlockSuccess = {
                isUnlocked = true
                dataStore.logAction("Master PIN accepted. App unlocked.")
            },
            onUnlockFail = {
                shakeTrigger++
                dataStore.logAction("Failed Master PIN attempt.")
            }
        )
    } else {
        AppContainer(modifier, dataStore) {
            isUnlocked = false
        }
    }
}

@Composable
fun LockScreen(modifier: Modifier, onUnlockSuccess: () -> Unit, onUnlockFail: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var errorVisible by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BlackBackground)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "ALPHA", 
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 48.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    letterSpacing = (-2).sp
                ), 
                color = Color(0xFFE2E8F0) // slate-200 equivalent
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("// ACCESS REQUIRED", color = AmberEncrypt, style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = pin,
                onValueChange = { 
                    if (it.length <= 16) {
                        pin = it
                        if (pin.length == 16) {
                            if (pin == "2884357125994435") {
                                errorVisible = false
                                onUnlockSuccess()
                            } else {
                                errorVisible = true
                                onUnlockFail()
                                pin = ""
                            }
                        }
                    }
                },
                modifier = modifier.width(300.dp),
                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, letterSpacing = 8.sp, fontSize = 24.sp),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = InputSurface,
                    unfocusedContainerColor = InputSurface,
                    focusedTextColor = TextLight,
                    unfocusedTextColor = TextLight,
                    cursorColor = AmberEncrypt,
                    focusedIndicatorColor = if (errorVisible) ErrorRed else Color.Transparent,
                    unfocusedIndicatorColor = BorderColor
                )
            )

            if (errorVisible) {
                Spacer(modifier = Modifier.height(16.dp))
                Text("[DENIED] INVALID ACCESS CODE", color = ErrorRed, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AppContainer(modifier: Modifier, dataStore: AlphaDataStore, onLock: () -> Unit) {
    var currentTab by remember { mutableStateOf(TabState.TEXT) }
    var showVault by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    var showStealth by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        Toast.makeText(context, "⚠ تحذير: لا تغلق المتصفح أثناء عمليات التشفير. بياناتك لا تغادر جهازك.", Toast.LENGTH_LONG).show()
    }

    if (showStealth) {
        StealthOverlay { showStealth = false }
        return
    }

    Column(modifier = modifier.fillMaxSize().background(BlackBackground)) {
        // Status Bar Fake
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ALPHA-OS v4.0.2", color = TextColor.copy(alpha = 0.6f), fontSize = 10.sp, letterSpacing = 2.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.size(6.dp).background(Color(0xFF22C55E), shape = androidx.compose.foundation.shape.CircleShape))
                Text("SECURE CONNECTION", color = TextColor.copy(alpha = 0.6f), fontSize = 10.sp, letterSpacing = 2.sp)
                Text("12:44", color = TextColor.copy(alpha = 0.6f), fontSize = 10.sp, letterSpacing = 2.sp)
            }
        }

        // Main Header
        Row(
            modifier = Modifier.fillMaxWidth().background(DarkSurface).padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ALPHA", 
                style = MaterialTheme.typography.titleLarge.copy(
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    letterSpacing = (-1).sp
                ), 
                color = Color(0xFFE2E8F0) // slate-200 approximation for gradient
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                HeaderButton("🛡️", "VAULT") { showVault = true }
                HeaderButton("🧮", "STEALTH") { showStealth = true }
                HeaderButton("📜", "LOG") { showLog = true }
            }
        }
        Divider(color = BorderColor)

        // Tabs
        Row(
            modifier = Modifier.fillMaxWidth().background(DarkerSurface).padding(8.dp), 
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TabButton("TEXT", currentTab == TabState.TEXT, Modifier.weight(1f)) { currentTab = TabState.TEXT }
            TabButton("FILES", currentTab == TabState.FILES, Modifier.weight(1f)) { currentTab = TabState.FILES }
            TabButton("SELF-DESTRUCT", currentTab == TabState.SELF_DESTRUCT, Modifier.weight(1f)) { currentTab = TabState.SELF_DESTRUCT }
        }
        Divider(color = BorderDark)

        // Main Content Area
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (currentTab) {
                TabState.TEXT -> TextTab(dataStore, onLock)
                TabState.FILES -> FilesTab(dataStore)
                TabState.SELF_DESTRUCT -> SelfDestructTab(dataStore)
            }
        }

        // Security Footer Message
        Divider(color = InputSurface)
        Row(
            modifier = Modifier.fillMaxWidth().background(Color.Black).padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(modifier = Modifier.size(8.dp).background(ErrorRed, shape = androidx.compose.foundation.shape.CircleShape))
            Column {
                Text("WARNING: DO NOT CLOSE BROWSER DURING ENCRYPTION.", color = Color(0xFF71717A), fontSize = 9.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp)
                Text("DATA PROCESSED LOCALLY ON DEVICE - ZERO SERVER INTERACTION.", color = Color(0xFF71717A), fontSize = 9.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp)
            }
        }
    }

    if (showVault) {
        VaultModal(dataStore, onDismiss = { showVault = false })
    }
    if (showLog) {
        LogModal(dataStore, onDismiss = { showLog = false })
    }
}

@Composable
fun HeaderButton(icon: String, text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clickable(onClick = onClick)
            .background(Color(0xFF252525), shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .border(1.dp, BorderLight, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .padding(8.dp)
            .defaultMinSize(minWidth = 54.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(icon, fontSize = 14.sp)
            Text(text, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextColor)
        }
    }
}

@Composable
fun TabButton(text: String, isSelected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSelected) AmberEncrypt else Color.Transparent,
            contentColor = if (isSelected) Color.Black else TextMuted
        ),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(vertical = 8.dp),
        modifier = modifier
    ) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    }
}
