package com.example.manyak

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.Charset

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BrotherPrintScreen()
                }
            }
        }
    }
}

@Composable
fun BrotherPrintScreen() {
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var ipAddress by remember { mutableStateOf("192.168.1.100") }
    var portText by remember { mutableStateOf("9100") }
    var textToPrint by remember {
        mutableStateOf(
            "Brother HL-L1232W Test Ciktisi\n" +
            "Tarih: 16.12.2026\n" +
            "Turkce karakter testi: cgisuöCGISUÖ\n"
        )
    }
    var statusMessage by remember { mutableStateOf("Hazir. Yazici ile ayni agda oldugunuzdan emin olun.") }
    var isSending by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Brother HL-L1232W Yazdirma",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = ipAddress,
            onValueChange = { ipAddress = it.trim() },
            label = { Text("Yazici IP Adresi") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = portText,
            onValueChange = { portText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Port (Varsayilan: 9100)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = textToPrint,
            onValueChange = { textToPrint = it },
            label = { Text("Yazdirilacak Metin") },
            minLines = 5,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val port = portText.toIntOrNull() ?: 9100
                val normalizedText = textToPrint
                    .replace("\r\n", "\n")
                    .replace("\n", "\r\n") + "\u000C"

                isSending = true
                statusMessage = "$ipAddress:$port adresine gonderiliyor..."

                scope.launch {
                    val result = sendRawSocketPrint(
                        host = ipAddress,
                        port = port,
                        payload = normalizedText
                    )
                    isSending = false
                    statusMessage = result
                }
            },
            enabled = !isSending && ipAddress.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isSending) "Gonderiliyor..." else "Yazdir")
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Text(
                text = statusMessage,
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

private suspend fun sendRawSocketPrint(
    host: String,
    port: Int,
    payload: String
): String = withContext(Dispatchers.IO) {
    try {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), 5000)
            socket.soTimeout = 5000
            val charset: Charset = Charsets.ISO_8859_1
            OutputStreamWriter(socket.getOutputStream(), charset).use { writer ->
                writer.write(payload)
                writer.flush()
            }
        }
        "Basarili: Yazdirma verisi $host:$port adresine gonderildi."
    } catch (e: Exception) {
        "Hata: ${e.localizedMessage ?: e.javaClass.simpleName}"
    }
}
