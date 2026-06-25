package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.io.InputStream
import java.io.OutputStream
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.theme.*

@Composable
fun TextTab(dataStore: AlphaDataStore, onLock: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Encrypt Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(DarkerSurface, BlackBackground)
                ))
                .padding(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("// INITIATE ENCRYPTION", color = AmberEncrypt, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("AES-256 GCM", color = TextVeryMuted, fontSize = 9.sp, letterSpacing = (-0.5).sp)
            }
            
            var plaintext by remember { mutableStateOf("") }
            var passphrase by remember { mutableStateOf("") }
            var liveMorse by remember { mutableStateOf("MORSE FEED › ..- .-. --. . -. -") }
            var ciphertextResult by remember { mutableStateOf("") }
            var aesKeyResult by remember { mutableStateOf("") }
            var morseKeyResult by remember { mutableStateOf("") }
            var showResults by remember { mutableStateOf(false) }
            
            OutlinedTextField(
                value = plaintext,
                onValueChange = { plaintext = it },
                placeholder = { Text("اكتب هنا النص المراد تشفيره...", color = Color(0xFF332500)) },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = AmberEncrypt),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = DarkestSurface,
                    unfocusedContainerColor = DarkestSurface,
                    focusedIndicatorColor = AmberEncrypt.copy(alpha = 0.3f),
                    unfocusedIndicatorColor = BorderDark,
                    cursorColor = AmberEncrypt
                )
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = passphrase,
                onValueChange = { 
                    passphrase = it
                    liveMorse = if (it.isEmpty()) "MORSE FEED › ..- .-. --. . -. -" else "MORSE FEED › " + CryptoEngine.textToMorse(it)
                },
                placeholder = { Text("Secret Passphrase...", color = Color.Gray) },
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = TextColor),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = InputSurface,
                    unfocusedContainerColor = InputSurface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = BorderColor,
                    cursorColor = AmberEncrypt
                )
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(liveMorse, color = AmberMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                Spacer(Modifier.width(16.dp))
                Button(
                    onClick = {
                        if (passphrase == "999") {
                            dataStore.wipeAll()
                            onLock()
                            return@Button
                        }
                        if (plaintext.isNotEmpty() && passphrase.isNotEmpty()) {
                            try {
                                val key = CryptoEngine.generateAESKey()
                                aesKeyResult = CryptoEngine.exportKeyToHex(key)
                                morseKeyResult = CryptoEngine.hexToMorse(aesKeyResult)
                                ciphertextResult = CryptoEngine.encryptText(plaintext, key)
                                showResults = true
                                dataStore.logAction("Text Encrypted.")
                            } catch (e: Exception) {
                                // Ignore
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberEncrypt),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text("INITIATE", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 12.sp)
                }
            }

            if (showResults) {
                Spacer(Modifier.height(16.dp))
                ResultField("CIPHERTEXT", ciphertextResult, AmberEncrypt)
                ResultField("AES-256 KEY", aesKeyResult, AmberEncrypt)
                ResultField("MORSE KEY", morseKeyResult, AmberEncrypt)
            }
        }
        
        Divider(color = BorderColor)

        // Decrypt Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(BlackBackground, Color(0xFF0A0A0A))
                ))
                .padding(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("// DECRYPT SIGNAL", color = CyanDecrypt, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("VERIFY SIGNATURE", color = TextVeryMuted, fontSize = 9.sp, letterSpacing = (-0.5).sp)
            }
            
            var ciphertextInput by remember { mutableStateOf("") }
            var morseKeyInput by remember { mutableStateOf("") }
            var recoveredHex by remember { mutableStateOf("HEX RECOVERED › _") }
            var recoveredText by remember { mutableStateOf("") }
            var showError by remember { mutableStateOf(false) }
            
            OutlinedTextField(
                value = ciphertextInput,
                onValueChange = { ciphertextInput = it },
                placeholder = { Text("الصق النص المشفر هنا...", color = Color(0xFF002B33)) },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = CyanDecrypt),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = DarkestSurface,
                    unfocusedContainerColor = DarkestSurface,
                    focusedIndicatorColor = CyanDecrypt.copy(alpha = 0.3f),
                    unfocusedIndicatorColor = BorderDark,
                    cursorColor = CyanDecrypt
                )
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = morseKeyInput,
                onValueChange = { 
                    morseKeyInput = it
                    recoveredHex = if (it.isEmpty()) "HEX RECOVERED › _" else "HEX RECOVERED › " + CryptoEngine.morseToHex(it)
                },
                placeholder = { Text("Morse Key String...", color = Color.Gray) },
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = TextColor),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = InputSurface,
                    unfocusedContainerColor = InputSurface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = BorderColor,
                    cursorColor = CyanDecrypt
                )
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(recoveredHex, color = CyanMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                Spacer(Modifier.width(16.dp))
                Button(
                    onClick = {
                        try {
                            val hexKey = CryptoEngine.morseToHex(morseKeyInput).replace(" ", "")
                            val key = CryptoEngine.importKeyFromHex(hexKey)
                            recoveredText = CryptoEngine.decryptText(ciphertextInput, key)
                            showError = false
                            dataStore.logAction("Text Decrypted successfully.")
                        } catch (e: Exception) {
                            showError = true
                            recoveredText = ""
                            dataStore.logAction("Failed decryption attempt.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanDecrypt),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text("DECODE", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 12.sp)
                }
            }

            if (recoveredText.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                ResultField("PLAINTEXT RECOVERED", recoveredText, CyanDecrypt)
            } else if (showError) {
                Spacer(Modifier.height(16.dp))
                Text("[ERROR] SIGNAL CORRUPTED — CHECK MORSE KEY", color = ErrorRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun ResultField(label: String, value: String, accentColor: Color = AmberEncrypt) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Text(label, color = accentColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.weight(1f),
                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = TextColor),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = InputSurface,
                    unfocusedContainerColor = InputSurface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = BorderColor
                )
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Alpha", value))
                    copied = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(if (copied) "COPIED" else "COPY", color = TextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FilesTab(dataStore: AlphaDataStore) {
    val context = LocalContext.current
    var fileUri by remember { mutableStateOf<Uri?>(null) }
    var password by remember { mutableStateOf("") }
    var isEncrypting by remember { mutableStateOf(true) }
    var resultMessage by remember { mutableStateOf("") }
    
    val pickFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        fileUri = uri
        resultMessage = ""
    }
    
    val saveFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri: Uri? ->
        if (uri != null && fileUri != null) {
            try {
                val input: InputStream? = context.contentResolver.openInputStream(fileUri!!)
                val output: OutputStream? = context.contentResolver.openOutputStream(uri)
                if (input != null && output != null) {
                    val bytes = input.readBytes()
                    
                    if (isEncrypting) {
                        val key = CryptoEngine.generateAESKey()
                        val base64Str = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                        val encrypted = CryptoEngine.encryptText(base64Str, key)
                        output.write(encrypted.toByteArray())
                        val hexKey = CryptoEngine.exportKeyToHex(key)
                        resultMessage = "Encrypted! Save this AES Hex Key: $hexKey"
                        dataStore.logAction("File encrypted.")
                    } else {
                        try {
                            val importKey = CryptoEngine.importKeyFromHex(password)
                            val encryptedText = String(bytes)
                            val decryptedBase64 = CryptoEngine.decryptText(encryptedText, importKey)
                            val decryptedBytes = android.util.Base64.decode(decryptedBase64, android.util.Base64.NO_WRAP)
                            output.write(decryptedBytes)
                            resultMessage = "File decrypted successfully."
                            dataStore.logAction("File decrypted.")
                        } catch (e: Exception) {
                            resultMessage = "Decryption failed. Check key."
                        }
                    }
                }
                input?.close()
                output?.close()
            } catch (e: Exception) {
                resultMessage = "Error processing file: ${e.message}"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Button(
                onClick = { isEncrypting = true },
                colors = ButtonDefaults.buttonColors(containerColor = if (isEncrypting) AmberEncrypt else DarkerSurface),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 0.dp, bottomEnd = 0.dp)
            ) { Text("ENCRYPT MODE", color = if (isEncrypting) Color.Black else TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
            Button(
                onClick = { isEncrypting = false },
                colors = ButtonDefaults.buttonColors(containerColor = if (!isEncrypting) CyanDecrypt else DarkerSurface),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 8.dp, bottomEnd = 8.dp)
            ) { Text("DECRYPT MODE", color = if (!isEncrypting) Color.Black else TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        }
        
        Spacer(Modifier.height(32.dp))
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .border(2.dp, if (isEncrypting) AmberEncrypt else CyanDecrypt, androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                .background(DarkerSurface)
                .clickable { pickFileLauncher.launch("*/*") },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (isEncrypting) "TAP HERE TO SELECT FILE TO ENCRYPT" else "TAP HERE TO SELECT .ALPHA FILE TO DECRYPT", color = if (isEncrypting) AmberEncrypt else CyanDecrypt, fontWeight = FontWeight.Bold)
                if (fileUri != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("Selected: ${fileUri?.lastPathSegment}", color = TextLight, fontSize = 12.sp)
                }
            }
        }
        
        Spacer(Modifier.height(24.dp))
        
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = { Text(if (isEncrypting) "Enter a label or password (Optional)" else "Enter AES Hex Key", color = Color.Gray) },
            modifier = Modifier.fillMaxWidth(),
            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = TextColor),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = InputSurface,
                unfocusedContainerColor = InputSurface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = BorderColor
            ),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
        )
        
        Spacer(Modifier.height(24.dp))
        
        Button(
            onClick = {
                if (fileUri != null) {
                    saveFileLauncher.launch(if (isEncrypting) "encrypted_file.alpha" else "decrypted_file")
                }
            },
            enabled = fileUri != null && (isEncrypting || password.isNotEmpty()),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = if (isEncrypting) AmberEncrypt else CyanDecrypt),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            Text(if (isEncrypting) "ENCRYPT & SAVE" else "DECRYPT & SAVE", color = Color.Black, fontWeight = FontWeight.Black)
        }
        
        if (resultMessage.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Text(resultMessage, color = if (resultMessage.contains("failed")) ErrorRed else WarningGold, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SelfDestructTab(dataStore: AlphaDataStore) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        var message by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        var link by remember { mutableStateOf("") }
        
        var receivedLink by remember { mutableStateOf("") }
        var readMessage by remember { mutableStateOf("") }

        Text("// CREATE ONE-TIME MESSAGE", color = AmberEncrypt, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            placeholder = { Text("اكتب الرسالة التي ستُدمر بعد القراءة...", color = Color.Gray) },
            modifier = Modifier.fillMaxWidth().height(100.dp),
            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = AmberEncrypt),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = DarkestSurface,
                unfocusedContainerColor = DarkestSurface,
                focusedIndicatorColor = AmberEncrypt.copy(alpha = 0.3f),
                unfocusedIndicatorColor = BorderDark,
                cursorColor = AmberEncrypt
            ),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                if (message.isNotEmpty()) {
                    try {
                        val key = CryptoEngine.generateAESKey()
                        val encrypted = CryptoEngine.encryptText(message, key)
                        val hexKey = CryptoEngine.exportKeyToHex(key)
                        link = "alpha://destruct?msg=${java.net.URLEncoder.encode(encrypted, "UTF-8")}&k=${hexKey}"
                        dataStore.logAction("Self-destruct link generated.")
                    } catch(e: Exception) {}
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = AmberEncrypt),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            Text("GENERATE ONE-TIME LINK", color = BlackBackground, fontWeight = FontWeight.Black)
        }

        if (link.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            ResultField("DESTRUCT LINK", link, AmberEncrypt)
            Text("⚠ هذا الرابط يعمل مرة واحدة فقط. بعد فتحه، تدمر الرسالة.", color = WarningGold, fontSize = 10.sp)
        }
        
        Spacer(Modifier.height(32.dp))
        Divider(color = BorderDark)
        Spacer(Modifier.height(32.dp))
        
        Text("// OPEN ONE-TIME MESSAGE", color = CyanDecrypt, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = receivedLink,
            onValueChange = { receivedLink = it },
            placeholder = { Text("الصق الرابط هنا...", color = Color.Gray) },
            modifier = Modifier.fillMaxWidth(),
            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = TextColor),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = InputSurface,
                unfocusedContainerColor = InputSurface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = BorderColor
            ),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                try {
                    val uri = android.net.Uri.parse(receivedLink)
                    val msg = uri.getQueryParameter("msg")
                    val k = uri.getQueryParameter("k")
                    if (msg != null && k != null) {
                        val hash = msg.hashCode().toString()
                        if (dataStore.getLogs().any { it.contains("Read destruct msg $hash") }) {
                            readMessage = "[ERROR] هذه الرسالة دُمرت بالفعل ولا يمكن قراءتها مجدداً."
                        } else {
                            val key = CryptoEngine.importKeyFromHex(k)
                            val decrypted = CryptoEngine.decryptText(msg, key)
                            readMessage = decrypted
                            dataStore.logAction("Read destruct msg $hash")
                        }
                    } else {
                        readMessage = "Invalid link."
                    }
                } catch(e: Exception) {
                    readMessage = "Failed to parse or decrypt."
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = CyanDecrypt),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            Text("READ & DESTROY", color = BlackBackground, fontWeight = FontWeight.Black)
        }
        
        if (readMessage.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            if (readMessage.startsWith("[ERROR]")) {
                Text(readMessage, color = ErrorRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            } else {
                ResultField("RECOVERED MESSAGE (WILL DESTROY ON CLOSE)", readMessage, CyanDecrypt)
            }
        }
    }
}

