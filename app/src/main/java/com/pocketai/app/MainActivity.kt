package com.pocketai.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.pocketai.app.ui.PocketRoot
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleOAuth(intent)
        if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        val container = (application as PocketApp).container
        val startRoute = intent?.getStringExtra("route")
        setContent { PocketRoot(container, startRoute) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleOAuth(intent)
    }

    /** pocketai://oauth/openrouter?code=… comes back here after "Sign in with OpenRouter". */
    private fun handleOAuth(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != "pocketai" || data.host != "oauth") return
        val c = (application as PocketApp).container
        lifecycleScope.launch {
            val result = c.openRouter.complete(data)
            Toast.makeText(
                this@MainActivity,
                result.fold({ "OpenRouter connected — free models ready" }, { it.message ?: "Sign-in failed" }),
                Toast.LENGTH_LONG,
            ).show()
        }
    }
}
