package com.blumen.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.blumen.app.AppViewModel
import com.blumen.app.Screen

@Composable
fun BlumenApp(vm: AppViewModel) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (vm.screen) {
            Screen.Login -> LoginScreen(vm)
            Screen.Home -> HomeScreen(vm)
            Screen.Countdown -> CountdownScreen(vm)
            Screen.Sent -> SentScreen(vm)
            Screen.Helper -> HelperScreen(vm)
            Screen.LightWave -> LightWaveScreen(vm)
        }
    }
}
