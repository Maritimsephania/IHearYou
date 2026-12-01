package com.alisephania.ihearyou

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.alisephania.ihearyou.ui.theme.IHearYouScreen
import com.alisephania.ihearyou.ui.theme.IHearYouTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IHearYouTheme {
                Surface {
                    MicrophonePermissionGate()
                }
            }
        }
    }
}

/** Shows IHearYou once microphone access is allowed; otherwise explains and asks for it. */
@Composable
fun MicrophonePermissionGate() {
    val context = LocalContext.current

    var isMicrophoneGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }

    val microphonePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { wasGranted ->
        isMicrophoneGranted = wasGranted
    }

    if (isMicrophoneGranted) {
        IHearYouScreen()
    } else {
        MicrophonePermissionRequest(
            onAllowClick = { microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        )
    }
}

/** Explains why the microphone is needed, with a button to allow it. */
@Composable
private fun MicrophonePermissionRequest(onAllowClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "IHearYou listens for the words \"Blue\" and \"Red\".\n" +
                    "Please allow microphone access to continue.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onAllowClick) {
            Text("Allow microphone")
        }
    }
}