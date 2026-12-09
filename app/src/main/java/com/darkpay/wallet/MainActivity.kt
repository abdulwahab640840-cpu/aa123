package com.darkpay.wallet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val SUPABASE_URL = "https://muwgrekfrkjsbvvefaqf.supabase.co"
private const val SUPABASE_KEY = "sb_publishable_Vnw5bWBRVKdl7KspTIlgvQ_9ykB7Atf"
private val ink = Color(0xFF080B12)
private val panel = Color(0xFF151B27)
private val lime = Color(0xFFB8F36B)
private val muted = Color(0xFF9BA7B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("darkpay_session", MODE_PRIVATE)
        setContent {
            var access by remember { mutableStateOf(prefs.getString("access", null)) }
            var userId by remember { mutableStateOf(prefs.getString("uid", null)) }
            var phone by remember { mutableStateOf("") }
            var password by remember { mutableStateOf("") }
            var username by remember { mutableStateOf("") }
            var isRegister by remember { mutableStateOf(false) }
            var balance by remember { mutableStateOf("0.00") }
            var displayName by remember { mutableStateOf("Wallet") }
            var message by remember { mutableStateOf("") }
            var busy by remember { mutableStateOf(false) }

            MaterialTheme(colorScheme = darkColorScheme(primary = lime, background = ink, surface = panel, onPrimary = ink, onBackground = Color.White, onSurface = Color.White)) {
                Surface(Modifier.fillMaxSize(), color = ink) {
                    if (access == null || userId == null) {
                        AuthScreen(isRegister, { isRegister = it }, phone, { phone = it }, password, { password = it },
                            username, { username = it }, busy, message) {
                            busy = true; message = ""
                            Thread {
                                val result = SupabaseApi.auth(phone.trim(), password, username.trim(), isRegister)
                                runOnUiThread {
                                    busy = false
                                    if (result.optString("access_token").isNotBlank()) {
                                        access = result.optString("access_token")
                                        userId = result.optJSONObject("user")?.optString("id")
                                        prefs.edit().putString("access", access).putString("uid", userId).apply()
                                        displayName = username.ifBlank { phone }
                                    } else message = result.optString("error", "Check your details and try again.")
                                }
                            }.start()
                        }
                    } else {
                        Dashboard(displayName, balance, message, onRefresh = {
                            busy = true
                            Thread {
                                val p = SupabaseApi.profile(access!!, userId!!)
                                runOnUiThread {
                                    busy = false
                                    if (p != null) {
                                        balance = p.optString("balance", "0.00")
                                        displayName = p.optString("username", displayName)
                                        message = ""
                                    } else message = "Wallet profile is not available yet. Contact support."
                                }
                            }.start()
                        }, onLogout = {
                            prefs.edit().clear().apply(); access = null; userId = null; balance = "0.00"; message = ""
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthScreen(isRegister: Boolean, toggle: (Boolean) -> Unit, phone: String, setPhone: (String) -> Unit,
    password: String, setPassword: (String) -> Unit, username: String, setUsername: (String) -> Unit,
    busy: Boolean, message: String, onSubmit: () -> Unit) {
    Column(Modifier.fillMaxSize().background(ink).padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("DARK PAY", color = lime, fontSize = 31.sp, fontWeight = FontWeight.Black)
        Text("YOUR MONEY. YOUR CONTROL.", color = muted, fontSize = 11.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(38.dp))
        Text(if (isRegister) "Create account" else "Welcome back", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Secure wallet access", color = muted)
        Spacer(Modifier.height(22.dp))
        if (isRegister) { Field("Username", username, setUsername); Spacer(Modifier.height(12.dp)) }
        Field("Phone number", phone, setPhone, KeyboardType.Phone)
        Spacer(Modifier.height(12.dp))
        Field("Password", password, setPassword, secret = true)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onSubmit, enabled = !busy && phone.isNotBlank() && password.length >= 8 && (!isRegister || username.isNotBlank()),
            modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = lime, contentColor = ink)) {
            if (busy) CircularProgressIndicator(color = ink, modifier = Modifier.size(22.dp))
            else Text(if (isRegister) "CREATE ACCOUNT" else "SIGN IN", fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = { toggle(!isRegister) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(if (isRegister) "Already registered? Sign in" else "New to DARK PAY? Create account", color = lime)
        }
        if (message.isNotBlank()) Text(message, color = Color(0xFFFF8A80), modifier = Modifier.padding(top = 12.dp))
        Text("OTP delivery depends on your Supabase phone provider configuration.", color = muted, fontSize = 11.sp, modifier = Modifier.padding(top = 24.dp))
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, type: KeyboardType = KeyboardType.Text, secret: Boolean = false) {
    OutlinedTextField(value, onChange, modifier = Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else type),
        visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = lime, unfocusedBorderColor = Color(0xFF354052),
            focusedLabelColor = lime, unfocusedLabelColor = muted, focusedTextColor = Color.White, unfocusedTextColor = Color.White))
}

@Composable
private fun Dashboard(name: String, balance: String, message: String, onRefresh: () -> Unit, onLogout: () -> Unit) {
    Column(Modifier.fillMaxSize().background(ink).padding(22.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column { Text("DARK PAY", color = lime, fontSize = 25.sp, fontWeight = FontWeight.Black); Text("Wallet", color = muted) }
            TextButton(onClick = onLogout) { Text("LOG OUT", color = muted) }
        }
        Spacer(Modifier.height(30.dp))
        Text("Hello, $name", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(16.dp))
        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp)) {
                Text("AVAILABLE BALANCE", color = muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(12.dp))
                Text("Rs. $balance", color = lime, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Text("PKR wallet balance", color = muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRefresh, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = lime, contentColor = ink)) { Text("REFRESH WALLET") }
        Spacer(Modifier.height(24.dp))
        Card(colors = CardDefaults.cardColors(containerColor = panel), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("Your DARK PAY account", color = Color.White)
                Text("No sample balance or sample transactions are displayed.", color = muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
        if (message.isNotBlank()) Text(message, color = Color(0xFFFF8A80), modifier = Modifier.padding(top = 16.dp))
        Spacer(Modifier.weight(1f))
        Text("DARK PAY • Secure wallet", color = muted, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

private object SupabaseApi {
    private val client = OkHttpClient.Builder().callTimeout(25, TimeUnit.SECONDS).build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    fun auth(phone: String, password: String, username: String, register: Boolean): JSONObject {
        return try {
            val path = if (register) "/auth/v1/signup" else "/auth/v1/token?grant_type=password"
            val body = JSONObject().put("phone", phone).put("password", password)
            if (register) body.put("data", JSONObject().put("username", username).put("full_name", username))
            val request = Request.Builder().url(SUPABASE_URL + path).addHeader("apikey", SUPABASE_KEY)
                .addHeader("Content-Type", "application/json").post(body.toString().toRequestBody(jsonType)).build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val obj = JSONObject(raw.ifBlank { "{}" })
                if (!response.isSuccessful) JSONObject().put("error", obj.optString("msg", obj.optString("message", "Authentication failed: " + response.code)))
                else if (register && obj.optString("access_token").isBlank()) JSONObject().put("error", "Registration submitted. Verify the OTP sent to your phone, then sign in.")
                else obj
            }
        } catch (e: Exception) { JSONObject().put("error", e.message ?: "Network error") }
    }
    fun profile(token: String, uid: String): JSONObject? {
        return try {
            val request = Request.Builder().url("$SUPABASE_URL/rest/v1/darkpay_profiles?id=eq.$uid&select=balance,username")
                .addHeader("apikey", SUPABASE_KEY).addHeader("Authorization", "Bearer $token").get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val arr = org.json.JSONArray(response.body?.string().orEmpty())
                if (arr.length() == 0) null else arr.getJSONObject(0)
            }
        } catch (_: Exception) { null }
    }
}
