package com.skylake.skytv.jgorunner.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.skylake.skytv.jgorunner.data.SkySharedPref

@Composable
fun JTVThemeSelectorPopup(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onThemeSelected: (Int) -> Unit,
    preferenceManager: SkySharedPref,
    context: Context
) {
    if (isVisible) {
        AlertDialog(
            onDismissRequest = { onDismiss() },
            title = {
                Text(
                    text = "Theme Mode",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ModernOptionCard(
                        title = "Dark Mode",
                        description = "Always use dark color scheme.",
                        isSelected = true,
                        onClick = {}
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        preferenceManager.myPrefs.themeMode = 1
                        preferenceManager.myPrefs.darkMODE = true
                        preferenceManager.savePreferences()
                        onThemeSelected(1)
                        onDismiss()
                    }
                ) {
                    Text("OK")
                }
            },
            properties = DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        )
    }
}
