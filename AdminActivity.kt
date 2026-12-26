package com.v2ray.ang.ui.mobile.v2rexo

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.v2ray.ang.AppConfig
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL

/** پنل مدیریت: آپلود فایل آپدیت روی سرور (پسورد سمت سرور چک می‌شه، نه داخل اپ). */
class AdminActivity : BaseComponentActivity() {
    @Composable
    override fun ScreenContent() {
        AdminScreen(onBack = { finish() })
    }
}

private fun displayName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        } ?: "update.apk"
    } catch (e: Exception) {
        "update.apk"
    }
}

private fun checkPassword(server: String, password: String): Pair<Boolean, String>? {
    val conn = URL("$server/admin/check").openConnection() as HttpURLConnection
    return try {
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")
        conn.outputStream.use {
            it.write(("password=" + java.net.URLEncoder.encode(password, "UTF-8")).toByteArray(Charsets.UTF_8))
        }
        val code = conn.responseCode
        if (code in 200..299) {
            null
        } else {
            val body = conn.errorStream?.bufferedReader()?.use { r -> r.readText() } ?: ""
            val msg = try { JSONObject(body).optString("error") } catch (e: Exception) { "" }
            Pair(false, "❌ " + msg.ifEmpty { "خطای سرور ($code)" })
        }
    } catch (e: Exception) {
        Pair(false, "❌ اتصال به سرور نشد: " + (e.message ?: e.javaClass.simpleName))
    } finally {
        conn.disconnect()
    }
}

private fun uploadUpdate(
    context: Context,
    uri: Uri,
    password: String,
    versionName: String,
    notes: String,
): Pair<Boolean, String> {
    val server = AppConfig.UPDATE_SERVER.trimEnd('/')
    checkPassword(server, password)?.let { return it }
    val boundary = "----V2Rexo" + System.currentTimeMillis()
    val conn = URL("$server/admin/upload").openConnection() as HttpURLConnection
    return try {
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.connectTimeout = 15000
        conn.readTimeout = 180000
        conn.setChunkedStreamingMode(64 * 1024)
        conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        DataOutputStream(conn.outputStream).use { out ->
            fun field(name: String, value: String) {
                out.writeBytes("--$boundary\r\n")
                out.writeBytes("Content-Disposition: form-data; name=\"$name\"\r\n\r\n")
                out.write(value.toByteArray(Charsets.UTF_8))
                out.writeBytes("\r\n")
            }
            // پسورد اول می‌ره تا سرور قبل از دریافت فایل ردش کنه
            field("password", password)
            field("version_name", versionName)
            field("notes", notes)
            out.writeBytes("--$boundary\r\n")
            out.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"update.apk\"\r\n")
            out.writeBytes("Content-Type: application/vnd.android.package-archive\r\n\r\n")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                }
            } ?: return Pair(false, "فایل خونده نشد")
            out.writeBytes("\r\n--$boundary--\r\n")
            out.flush()
        }
        val code = conn.responseCode
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() } ?: ""
        val json = try { JSONObject(body) } catch (e: Exception) { null }
        if (code in 200..299 && json?.optBoolean("ok") == true) {
            Pair(true, "✅ آپلود شد. نسخه‌ی " + json.optString("version_name") + " الان تو «چک آپدیت» میاد.")
        } else {
            Pair(false, "❌ " + (json?.optString("error")?.takeIf { it.isNotEmpty() } ?: "خطای سرور ($code)"))
        }
    } catch (e: Exception) {
        Pair(false, "❌ اتصال به سرور نشد: " + (e.message ?: e.javaClass.simpleName))
    } finally {
        conn.disconnect()
    }
}

@Composable
fun AdminScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var password by rememberSaveable { mutableStateOf("") }
    var version by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var fileUri by remember { mutableStateOf<Uri?>(null) }
    var fileName by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            fileUri = uri
            fileName = displayName(context, uri)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { AppTopBar(title = "پنل مدیریت", onBackClick = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = "سرور: " + AppConfig.UPDATE_SERVER,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "نسخه‌ی نصب‌شده: " + BuildConfig.VERSION_NAME + " (نسخه‌ی جدید باید بالاتر باشه)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("پسورد مدیر") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = version,
                onValueChange = { version = it.trim() },
                label = { Text("شماره‌ی نسخه (مثل 1.0.1)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("توضیحات آپدیت") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
            OutlinedButton(
                onClick = { picker.launch(arrayOf("*/*")) },
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            ) {
                Text(if (fileName.isEmpty()) "انتخاب فایل APK" else fileName)
            }
            Button(
                onClick = {
                    val uri = fileUri ?: return@Button
                    busy = true
                    status = "در حال آپلود… (صفحه رو نبند)"
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            uploadUpdate(context, uri, password, version, notes)
                        }
                        busy = false
                        status = result.second
                        if (result.first) password = ""
                    }
                },
                enabled = !busy && fileUri != null && password.isNotEmpty() && version.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                Text("آپلود و انتشار آپدیت")
            }
            if (busy) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )
            }
            if (status.isNotEmpty()) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }
}
