package me.eternal.purrfect.ui.setup.screens.impl

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.eternal.purrfect.common.TargetApp
import me.eternal.purrfect.ui.setup.screens.SetupScreen
import me.eternal.purrfect.ui.setup.SetupPreferences

object SnapchatSupport {
    // ضيف هنا إصدارات سناب المجرّبة بتاعتك، الأحدث في الآخر، مثلاً "13.20.0.35"
    val KNOWN_GOOD: List<String> = listOf()

    fun isKnownGood(versionName: String?): Boolean =
        versionName != null && KNOWN_GOOD.any { versionName == it || versionName.startsWith("$it.") }

    fun recommended(): String? = KNOWN_GOOD.lastOrNull()
}

class RootInstallSnapchatScreen(
    @Suppress("UNUSED_PARAMETER") selectedAppsProvider: () -> Set<TargetApp> = { setOf(TargetApp.SNAPCHAT) },
    @Suppress("UNUSED_PARAMETER") allowInstalledTarget: Boolean = false
) : SetupScreen() {

    private data class SnapState(val installed: Boolean, val versionName: String?, val versionCode: Long)

    private fun readSnap(): SnapState {
        val info = runCatching {
            context.androidContext.packageManager.getPackageInfo(SNAP_PKG, 0)
        }.getOrNull() ?: return SnapState(false, null, 0L)
        return SnapState(true, info.versionName, info.longVersionCode)
    }

    private fun openUrl(url: String) {
        runCatching {
            context.androidContext.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun finishStep() {
        SetupPreferences.addCompletedTarget(context.sharedPreferences, TargetApp.SNAPCHAT)
        context.setActiveTargetApp(TargetApp.SNAPCHAT)
        goNext()
    }

    @Composable
    override fun Content() {
        var state by remember { mutableStateOf(readSnap()) }
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
        val good = SnapchatSupport.isKnownGood(state.versionName)
        val recommended = SnapchatSupport.recommended()

        LaunchedEffect(Unit) { allowNext(false) }

        SetupCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Snapchat check", style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
                Text("Device ABI: $abi")

                when {
                    !state.installed -> {
                        Text("Snapchat is not installed. Install it, then press Re-check.")
                        Button(onClick = { openUrl("market://details?id=$SNAP_PKG") }) { Text("Open Play Store") }
                    }
                    good -> {
                        Text("Found Snapchat ${state.versionName} (code ${state.versionCode}). This version is supported.")
                        Button(onClick = { finishStep() }) { Text("Continue") }
                    }
                    else -> {
                        Text("Found Snapchat ${state.versionName} (code ${state.versionCode}). This version is not verified yet; mapping may fail.")
                        if (recommended != null) {
                            Text("Recommended version for your device: $recommended")
                            OutlinedButton(onClick = {
                                openUrl("https://www.google.com/search?q=Snapchat+$recommended+apk+$abi")
                            }) { Text("Find $recommended") }
                        }
                        Button(onClick = { finishStep() }) { Text("Continue anyway") }
                    }
                }
                OutlinedButton(onClick = { state = readSnap() }) { Text("Re-check") }
            }
        }
    }

    companion object {
        private const val SNAP_PKG = "com.snapchat.android"
    }
}
