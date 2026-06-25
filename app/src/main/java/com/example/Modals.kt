package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.theme.*

@Composable
fun VaultModal(dataStore: AlphaDataStore, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .border(1.dp, WarningGold, CutCornerShape(8.dp))
                .padding(24.dp)
        ) {
            val hasPin = dataStore.vaultPin != null
            var isUnlocked by remember { mutableStateOf(false) }

            if (!hasPin) {
                VaultSetup(dataStore, onDismiss)
            } else if (!isUnlocked) {
                VaultUnlock(dataStore, onUnlock = { isUnlocked = true }, onDismiss)
            } else {
                VaultContent(dataStore, onDismiss)
            }
        }
    }
}

@Composable
fun VaultSetup(dataStore: AlphaDataStore, onDismiss: () -> Unit) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Column {
        Text("CREATE VAULT PIN", color = WarningGold, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = pin1, onValueChange = { if(it.length <= 8) pin1 = it },
            placeholder = { Text("أنشئ رمز 8 أرقام", color = Color.Gray) },
            visualTransformation = PasswordVisualTransformation(),
            colors = alphaTextFieldColors(), modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = pin2, onValueChange = { if(it.length <= 8) pin2 = it },
            placeholder = { Text("أكد الرمز", color = Color.Gray) },
            visualTransformation = PasswordVisualTransformation(),
            colors = alphaTextFieldColors(), modifier = Modifier.fillMaxWidth()
        )
        if (error) {
            Text("الرموز غير متطابقة أو أقل من 8", color = ErrorRed)
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (pin1 == pin2 && pin1.length == 8) {
                    dataStore.vaultPin = pin1
                    dataStore.logAction("Vault PIN created.")
                    onDismiss()
                } else {
                    error = true
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = WarningGold),
            modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
        ) {
            Text("LOCK VAULT", color = BlackBackground, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun VaultUnlock(dataStore: AlphaDataStore, onUnlock: () -> Unit, onDismiss: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Column {
        Text("UNLOCK VAULT", color = WarningGold, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = pin, onValueChange = { if(it.length <= 8) pin = it },
            placeholder = { Text("أدخل رمز الخزنة", color = Color.Gray) },
            visualTransformation = PasswordVisualTransformation(),
            colors = alphaTextFieldColors(), modifier = Modifier.fillMaxWidth()
        )
        if (error) {
            Text("رمز خاطئ", color = ErrorRed)
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (pin == dataStore.vaultPin) {
                    dataStore.logAction("Vault unlocked (Real).")
                    onUnlock()
                } else if (dataStore.duressEnabled) {
                    dataStore.logAction("Vault unlocked (Duress).")
                    onUnlock() // Duress mode allows entry but shows fake keys
                } else {
                    error = true
                    dataStore.logAction("Failed Vault Unlock.")
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = WarningGold),
            modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
        ) {
            Text("UNLOCK", color = BlackBackground, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun VaultContent(dataStore: AlphaDataStore, onDismiss: () -> Unit) {
    var keys by remember { mutableStateOf(dataStore.getSavedKeys(dataStore.duressEnabled)) }
    var newNickname by remember { mutableStateOf("") }
    var newKey by remember { mutableStateOf("") }

    Column {
        Text(if (dataStore.duressEnabled) "🔐 SECURE VAULT" else "🔐 SECURE VAULT", color = WarningGold, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        LazyColumn(modifier = Modifier.height(200.dp)) {
            items(keys) { key ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(key.nickname, color = TextLight, fontWeight = FontWeight.Bold)
                        Text(key.key.take(8) + "...", color = TextColor, fontSize = 12.sp)
                    }
                    Button(onClick = {
                        dataStore.deleteKey(key.nickname, dataStore.duressEnabled)
                        keys = dataStore.getSavedKeys(dataStore.duressEnabled)
                        dataStore.logAction("Key deleted.")
                    }, colors = ButtonDefaults.buttonColors(containerColor = ErrorRed), shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)) {
                        Text("DELETE", color = Color.White)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = newNickname, onValueChange = { newNickname = it },
            placeholder = { Text("اسم للمفتاح الجديد...", color = Color.Gray) },
            colors = alphaTextFieldColors(), modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = newKey, onValueChange = { newKey = it },
            placeholder = { Text("المفتاح (Hex)...", color = Color.Gray) },
            colors = alphaTextFieldColors(), modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (newNickname.isNotEmpty() && newKey.isNotEmpty()) {
                    dataStore.saveKey(newNickname, newKey, dataStore.duressEnabled)
                    keys = dataStore.getSavedKeys(dataStore.duressEnabled)
                    newNickname = ""
                    newKey = ""
                    dataStore.logAction("New key saved to vault.")
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = WarningGold),
            modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
        ) {
            Text("SAVE CURRENT KEY TO VAULT", color = BlackBackground, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = DarkerSurface), shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)) {
            Text("CLOSE VAULT", color = TextLight)
        }
    }
}

@Composable
fun LogModal(dataStore: AlphaDataStore, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .border(1.dp, BorderColor, CutCornerShape(8.dp))
                .padding(24.dp)
        ) {
            val logs = dataStore.getLogs()
            Column {
                Text("📜 AUDIT LOG", color = TextLight, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    items(logs.reversed()) { log ->
                        Text(log, color = CyanDecrypt, fontSize = 12.sp, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = DarkerSurface), shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)) {
                    Text("CLOSE", color = TextLight)
                }
            }
        }
    }
}

@Composable
fun DuressModal(dataStore: AlphaDataStore, onDismiss: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .border(1.dp, ErrorRed, CutCornerShape(8.dp))
                .padding(24.dp)
        ) {
            Column {
                Text("⚠ DURESS MODE", color = ErrorRed, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("في وضع الإكراه، أي رمز يتم إدخاله سيفتح خزنة وهمية. ضع الرمز الحقيقي في مكان آمن.", color = TextLight, fontSize = 12.sp)
                Spacer(Modifier.height(16.dp))
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable Duress Mode", color = TextLight, modifier = Modifier.weight(1f))
                    Switch(
                        checked = dataStore.duressEnabled,
                        onCheckedChange = { isChecked ->
                            if (!isChecked) {
                                dataStore.duressEnabled = false
                                dataStore.logAction("Duress mode disabled.")
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = ErrorRed, checkedTrackColor = ErrorRed.copy(alpha=0.5f))
                    )
                }
                
                if (!dataStore.duressEnabled) {
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = pin, onValueChange = { if(it.length <= 8) pin = it },
                        placeholder = { Text("أدخل رمز الخزنة الحقيقي لتفعيل الوضع", color = Color.Gray) },
                        visualTransformation = PasswordVisualTransformation(),
                        colors = alphaTextFieldColors(), modifier = Modifier.fillMaxWidth()
                    )
                    if (error) {
                        Text("رمز خاطئ", color = ErrorRed)
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (pin == dataStore.vaultPin) {
                                dataStore.duressEnabled = true
                                dataStore.logAction("Duress mode enabled.")
                                pin = ""
                                error = false
                            } else {
                                error = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                        modifier = Modifier.fillMaxWidth(),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                    ) {
                        Text("ACTIVATE DURESS", color = BlackBackground, fontWeight = FontWeight.Bold)
                    }
                }
                
                Spacer(Modifier.height(16.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = DarkerSurface), shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)) {
                    Text("CLOSE", color = TextLight)
                }
            }
        }
    }
}

@Composable
fun StealthOverlay(onExit: () -> Unit) {
    Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFFE5E7EB))) { // gray-200
            var display by remember { mutableStateOf("0") }
            
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Button(onClick = onExit, modifier = Modifier.padding(top = 16.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)) {
                    Text("🔐", fontSize = 24.sp)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = display, 
                    fontSize = 64.sp, 
                    color = Color.Black, 
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), 
                    textAlign = TextAlign.End,
                    maxLines = 1
                )
                Spacer(Modifier.height(32.dp))
                
                val buttons = listOf(
                    listOf("C", "±", "%", "÷"),
                    listOf("7", "8", "9", "×"),
                    listOf("4", "5", "6", "-"),
                    listOf("1", "2", "3", "+"),
                    listOf("0", ".", "=")
                )
                
                for (row in buttons) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (btn in row) {
                            Button(
                                onClick = { 
                                    if (btn == "C") display = "0"
                                    else if (btn == "=") display = "Error"
                                    else {
                                        if (display == "0" || display == "Error") display = btn
                                        else display += btn
                                    }
                                },
                                modifier = Modifier.weight(if (btn == "0") 2f else 1f).aspectRatio(if (btn == "0") 2f else 1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD1D5DB)), // gray-300
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(32.dp)
                            ) {
                                Text(btn, fontSize = 28.sp, color = Color.Black)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}
@Composable
fun alphaTextFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = InputSurface,
    unfocusedContainerColor = InputSurface,
    focusedTextColor = TextColor,
    unfocusedTextColor = TextColor,
    cursorColor = AmberEncrypt,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = BorderColor
)
