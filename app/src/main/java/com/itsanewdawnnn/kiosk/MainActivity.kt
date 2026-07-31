package com.itsanewdawnnn.kiosk

import android.Manifest
import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

class MainActivity : ComponentActivity() {

    companion object {
        private const val PREFS_NAME = "KioskPrefs"
        private const val KEY_URL = "kiosk_url"
        private const val KEY_PIN = "kiosk_pin"
        private const val KEY_AUTO_LAUNCH = "auto_launch"
        private const val KEY_STAY_AWAKE = "stay_awake"
        private const val DEFAULT_URL = "https://www.google.com"
        private const val REQUEST_CAMERA_CODE = 101
        const val ACTION_ACTIVATED = "com.itsanewdawnnn.kiosk.DEVICE_OWNER_ACTIVATED"
    }

    private val sharedPrefs by lazy { getSharedPreferences(PREFS_NAME, MODE_PRIVATE) }
    private val dpm by lazy { getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager }
    private val connectivityManager by lazy { getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    private var webView: WebView? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            runOnUiThread {
                Log.d("Kiosk", "Network available, reloading WebView")
                webView?.reload()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Lock hardware back button
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {}
        })

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemUI()

        // Persistent Immersive Mode Listener
        window.decorView.setOnApplyWindowInsetsListener { view, insets ->
            hideSystemUI()
            view.onApplyWindowInsets(insets)
        }

        checkCameraPermission()
        setContent { KioskRoot() }
    }

    @Composable
    private fun KioskRoot() {
        val scope = rememberCoroutineScope()

        var urlState by remember { mutableStateOf(sharedPrefs.getString(KEY_URL, DEFAULT_URL) ?: DEFAULT_URL) }
        var pinState by remember { mutableStateOf(sharedPrefs.getString(KEY_PIN, "") ?: "") }
        var isDeviceOwner by remember { mutableStateOf(dpm.isDeviceOwnerApp(packageName)) }
        var isKioskActive by remember { mutableStateOf(isKioskModeActive()) }
        val autoLaunchActive by remember { mutableStateOf(sharedPrefs.getBoolean(KEY_AUTO_LAUNCH, true)) }
        var stayAwakeActive by remember { mutableStateOf(sharedPrefs.getBoolean(KEY_STAY_AWAKE, true)) }

        var isPinPromptVisible by remember { mutableStateOf(false) }
        var isAdminPanelVisible by remember { mutableStateOf(false) }
        var isUrlEditVisible by remember { mutableStateOf(false) }
        var isPinEditVisible by remember { mutableStateOf(false) }

        // Sync Stay Awake flag
        LaunchedEffect(stayAwakeActive) {
            if (stayAwakeActive) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        // Real-time synchronization (Broadcast & Polling)
        DisposableEffect(Unit) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    isDeviceOwner = dpm.isDeviceOwnerApp(packageName)
                    if (isDeviceOwner) {
                        enableKioskMode()
                        scope.launch { 
                            delay(1.seconds)
                            isKioskActive = isKioskModeActive() 
                        }
                    }
                }
            }
            
            val filter = IntentFilter(ACTION_ACTIVATED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                registerReceiver(receiver, filter)
            }

            // Polling fallback (Check every 3 seconds if not yet device owner)
            val job = scope.launch {
                while (!isDeviceOwner) {
                    delay(3.seconds)
                    if (dpm.isDeviceOwnerApp(packageName)) {
                        isDeviceOwner = true
                        enableKioskMode()
                        delay(1.seconds)
                        isKioskActive = isKioskModeActive()
                    }
                }
            }
            onDispose { 
                unregisterReceiver(receiver)
                job.cancel() 
            }
        }

        // Auto-enable kiosk mode if app is device owner
        LaunchedEffect(isDeviceOwner) {
            if (isDeviceOwner && !isKioskActive) {
                enableKioskMode()
                delay(1.seconds)
                isKioskActive = isKioskModeActive()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            KioskWebView(url = urlState, onWebViewCreated = { webView = it }, modifier = Modifier.fillMaxSize())

            // Floating Admin Trigger
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.05f), CircleShape)
                    .clickable { if (pinState.isEmpty()) isAdminPanelVisible = true else isPinPromptVisible = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Settings, null, tint = Color.White.copy(alpha = 0.3f))
            }

            if (isPinPromptVisible) {
                PinPromptModal(pinState, { isPinPromptVisible = false }, { isPinPromptVisible = false; isAdminPanelVisible = true })
            }

            if (isUrlEditVisible) {
                UrlEditModal(urlState, { isUrlEditVisible = false }, {
                    var f = it.trim()
                    if (f.isNotEmpty()) {
                        if (!f.startsWith("http")) f = "https://$f"
                        urlState = f
                        sharedPrefs.edit { putString(KEY_URL, f) }
                        webView?.loadUrl(f)
                        Toast.makeText(this@MainActivity, "URL updated", Toast.LENGTH_SHORT).show()
                    }
                    isUrlEditVisible = false
                })
            }

            if (isPinEditVisible) {
                PinEditModal({ isPinEditVisible = false }, {
                    sharedPrefs.edit { putString(KEY_PIN, it) }
                    pinState = it
                    isPinEditVisible = false
                    Toast.makeText(this@MainActivity, "PIN updated successfully", Toast.LENGTH_SHORT).show()
                })
            }

            AnimatedVisibility(isAdminPanelVisible, enter = fadeIn(), exit = fadeOut()) {
                VibrantAdminPanel(
                    url = urlState, 
                    owner = isDeviceOwner, 
                    kiosk = isKioskActive, 
                    auto = autoLaunchActive, 
                    awake = stayAwakeActive,
                    onAwakeChange = { 
                        stayAwakeActive = it
                        sharedPrefs.edit { putBoolean(KEY_STAY_AWAKE, it) }
                    },
                    onAutoChange = { 
                        sharedPrefs.edit { putBoolean(KEY_AUTO_LAUNCH, it) }
                    },
                    onUrl = { isUrlEditVisible = true }, 
                    onPin = { isPinEditVisible = true },
                    onKiosk = {
                        if (isDeviceOwner) {
                            if (isKioskActive) disableKioskMode() else enableKioskMode()
                            scope.launch { 
                                delay(1.seconds)
                                isKioskActive = isKioskModeActive() 
                            }
                        }
                    },
                    onDeactivate = {
                        try {
                            @Suppress("DEPRECATION")
                            dpm.clearDeviceOwnerApp(packageName)
                            isDeviceOwner = false
                            disableKioskMode()
                            isKioskActive = false
                            Toast.makeText(this@MainActivity, "Device owner removed successfully", Toast.LENGTH_SHORT).show()
                        } catch (ex: Exception) { 
                            Toast.makeText(this@MainActivity, "Removal failed: ${ex.message}", Toast.LENGTH_SHORT).show() 
                        }
                    },
                    onClose = { 
                        isAdminPanelVisible = false
                        hideSystemUI() 
                    }
                )
            }
        }
    }

    private fun isKioskModeActive(): Boolean {
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        return am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
    }

    private fun hideSystemUI() {
        try {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } catch (ex: Exception) { 
            Log.e("Kiosk", "UI Error: ${ex.message}") 
        }
    }

    private fun enableKioskMode() {
        if (dpm.isDeviceOwnerApp(packageName)) {
            try {
                val adminName = ComponentName(this, DeviceAdminReceiver::class.java)
                dpm.setLockTaskPackages(adminName, arrayOf(packageName))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    dpm.setLockTaskFeatures(adminName, DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS)
                }
                dpm.setKeyguardDisabled(adminName, true)
                dpm.setStatusBarDisabled(adminName, true)
                if (!isKioskModeActive()) startLockTask()
                hideSystemUI()
            } catch (ex: Exception) { 
                Log.e("Kiosk", "Enable Error: ${ex.message}") 
            }
        }
    }

    private fun disableKioskMode() {
        try {
            stopLockTask()
            val adminName = ComponentName(this, DeviceAdminReceiver::class.java)
            if (dpm.isDeviceOwnerApp(packageName)) {
                dpm.setKeyguardDisabled(adminName, false)
                dpm.setStatusBarDisabled(adminName, false)
            }
        } catch (ex: Exception) { 
            Log.e("Kiosk", "Disable Error: ${ex.message}") 
        }
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA_CODE)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemUI()
            // Re-check owner status when focus returns
            val currentOwner = dpm.isDeviceOwnerApp(packageName)
            if (currentOwner && !isKioskModeActive()) enableKioskMode()
        }
    }

    override fun onResume() { 
        super.onResume()
        hideSystemUI()
        val networkRequest = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(networkRequest, networkCallback)
    }

    override fun onPause() {
        super.onPause()
        connectivityManager.unregisterNetworkCallback(networkCallback)
    }

    override fun onDestroy() {
        webView?.let { 
            it.loadUrl("about:blank")
            it.destroy() 
        }
        super.onDestroy()
    }
}

// UI COMPONENTS

@Composable
fun KioskWebView(url: String, onWebViewCreated: (WebView) -> Unit, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.apply { 
                    @Suppress("SetJavaScriptEnabled")
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    useWideViewPort = true
                    loadWithOverviewMode = true 
                    mediaPlaybackRequiresUserGesture = false
                }
                
                webChromeClient = object : WebChromeClient() {
                    override fun onPermissionRequest(request: PermissionRequest) {
                        request.grant(request.resources)
                    }
                }

                webViewClient = WebViewClient()
                onWebViewCreated(this)
                loadUrl(url)
            }
        },
        update = { it.loadUrl(url) },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinPromptModal(storedPin: String, onDismiss: () -> Unit, onPinCorrect: () -> Unit) {
    var p by remember { mutableStateOf("") }
    var err by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(24.dp)) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Admin PIN", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                TextField(
                    value = p, 
                    onValueChange = { 
                        p = it
                        err = false 
                    }, 
                    visualTransformation = PasswordVisualTransformation(), 
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), 
                    isError = err
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { if (p == storedPin) onPinCorrect() else err = true }, modifier = Modifier.fillMaxWidth()) { Text("Enter") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UrlEditModal(currentUrl: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var u by remember { mutableStateOf(currentUrl) }
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(24.dp)) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("Edit URL", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                TextField(value = u, onValueChange = { u = it }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { onSave(u) }, modifier = Modifier.fillMaxWidth()) { Text("Save") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinEditModal(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var p1 by remember { mutableStateOf("") }
    var p2 by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(24.dp)) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("Set PIN", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                TextField(value = p1, onValueChange = { p1 = it.filter { c -> c.isDigit() } }, label = { Text("New PIN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                Spacer(Modifier.height(8.dp))
                TextField(value = p2, onValueChange = { p2 = it.filter { c -> c.isDigit() } }, label = { Text("Confirm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                Spacer(Modifier.height(16.dp))
                Button(onClick = { if (p1 == p2 && p1.length >= 4) onSave(p1) }, enabled = p1 == p2 && p1.length >= 4, modifier = Modifier.fillMaxWidth()) { Text("Save PIN") }
            }
        }
    }
}

@Composable
fun VibrantAdminPanel(
    url: String, owner: Boolean, kiosk: Boolean, auto: Boolean, awake: Boolean,
    onAwakeChange: (Boolean) -> Unit, onAutoChange: (Boolean) -> Unit,
    onUrl: () -> Unit, onPin: () -> Unit,
    onKiosk: () -> Unit, onDeactivate: () -> Unit, onClose: () -> Unit
) {
    Box(modifier = Modifier
        .fillMaxSize()
        .background(Color(0xFFF8F9FF))
        .statusBarsPadding()
        .navigationBarsPadding()) {
        Column(modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)) {
            Text("Control Center", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(24.dp))
            Card(modifier = Modifier
                .fillMaxWidth()
                .clickable { onUrl() }) {
                Column(modifier = Modifier.padding(16.dp)) { 
                    Text("KIOSK URL", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(url, maxLines = 1, overflow = TextOverflow.Ellipsis) 
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(modifier = Modifier
                    .weight(1f)
                    .clickable { onKiosk() }) {
                    Column(modifier = Modifier.padding(16.dp)) { 
                        Text("KIOSK")
                        Text(if (kiosk) "ACTIVE" else "INACTIVE", color = if (kiosk) Color(0xFF006A6A) else Color.Red, fontWeight = FontWeight.Bold) 
                    }
                }
                Card(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) { 
                        Text("OWNER")
                        Text(if (owner) "YES" else "NO", fontWeight = FontWeight.Bold) 
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { 
                        Text("Stay Awake", Modifier.weight(1f))
                        Switch(awake, onAwakeChange) 
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) { 
                        Text("Auto-Launch", Modifier.weight(1f))
                        Switch(auto, onAutoChange) 
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text("Change PIN", modifier = Modifier
                        .clickable { onPin() }
                        .padding(vertical = 8.dp), color = Color(0xFF6750A4), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("KIOSK ACTIVATION GUIDE", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("1. Remove all accounts (Settings > Accounts).", fontSize = 12.sp)
                    Text("2. Download Remote ADB and establish a connection until the device is successfully connected..", fontSize = 12.sp)
                    Text("3. Run this command on PC terminal:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier
                        .background(Color(0xFFF1F3F4), RoundedCornerShape(8.dp))
                        .padding(12.dp)) {
                        Text(
                            "adb shell dpm set-device-owner com.itsanewdawnnn.kiosk/.DeviceAdminReceiver",
                            fontSize = 10.sp,
                            color = Color.Black
                        )
                    }
                }
            }

            if (owner) {
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = onDeactivate, 
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFDAD6), contentColor = Color(0xFF410002)), 
                    modifier = Modifier.fillMaxWidth()
                ) { 
                    Text("REMOVE DEVICE OWNER") 
                }
            }
            Spacer(modifier = Modifier.height(100.dp))
        }
        Button(
            onClick = onClose, 
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(24.dp)
                .height(56.dp)
        ) { 
            Text("CLOSE") 
        }
    }
}
