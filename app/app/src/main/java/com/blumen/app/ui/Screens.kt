package com.blumen.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blumen.app.AppViewModel
import com.blumen.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Pad = 20.dp
private val AlertShape = RoundedCornerShape(20.dp)

@Composable
private fun ErrorText(vm: AppViewModel) {
    vm.errorRes?.let {
        Text(stringResource(it), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp))
    }
}

@Composable
fun LoginScreen(vm: AppViewModel) {
    var register by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Pad),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(48.dp))
        Text(stringResource(R.string.login_title), fontSize = 28.sp, fontWeight = FontWeight.Bold)
        if (register) {
            OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.name)) }, modifier = Modifier.fillMaxWidth())
        }
        OutlinedTextField(
            email, { email = it }, label = { Text(stringResource(R.string.email)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            password, { password = it }, label = { Text(stringResource(R.string.password)) },
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
        )
        if (register) {
            OutlinedTextField(
                pin, { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
                label = { Text(stringResource(R.string.pin_label)) },
                supportingText = { Text(stringResource(R.string.pin_hint)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        ErrorText(vm)
        Button(
            onClick = { vm.signIn(name, email, password, pin, register) },
            enabled = !vm.busy,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text(stringResource(if (register) R.string.create_account else R.string.sign_in)) }
        TextButton(onClick = { register = !register; vm.clearError() }, modifier = Modifier.height(48.dp)) {
            Text(stringResource(if (register) R.string.switch_to_login else R.string.switch_to_register))
        }
    }
}

@Composable
fun HomeScreen(vm: AppViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Pad),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.home_safety), fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Button(
            onClick = { vm.startCountdown() },
            shape = AlertShape,
            colors = ButtonDefaults.buttonColors(containerColor = BlumenColors.AlertRed),
            modifier = Modifier.fillMaxWidth().height(110.dp),
        ) { Text(stringResource(R.string.send_alert), fontSize = 26.sp, fontWeight = FontWeight.Bold) }
        Text(stringResource(R.string.location_note), color = BlumenColors.Muted, fontSize = 14.sp)
        ErrorText(vm)

        Card(colors = CardDefaults.cardColors(containerColor = BlumenColors.Surface), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.next_session), fontWeight = FontWeight.Medium)
                Text(stringResource(R.string.no_session), color = BlumenColors.Muted)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(R.string.walk_home, R.string.fake_call, R.string.circles).forEach { label ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = BlumenColors.Surface),
                    modifier = Modifier.weight(1f).height(96.dp),
                ) {
                    Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(label), textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
                        Text(stringResource(R.string.coming_soon), fontSize = 12.sp, color = BlumenColors.Muted)
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = BlumenColors.Surface), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.helper_switch), fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Switch(checked = vm.helperOptIn, onCheckedChange = { vm.setHelper(it) })
                }
                Text(stringResource(R.string.helper_note), color = BlumenColors.Muted, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun CountdownScreen(vm: AppViewModel) {
    var seconds by remember { mutableIntStateOf(7) }
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        while (seconds > 0) { delay(1000); seconds = maxOf(0, seconds - 1) }
        vm.sendAlert()
    }

    Column(
        Modifier.fillMaxSize().padding(Pad),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(stringResource(R.string.countdown_title), fontSize = 22.sp)
        Text(seconds.toString(), fontSize = 120.sp, fontWeight = FontWeight.Bold, color = BlumenColors.AlertRed)
        Button(
            onClick = { seconds = 0 },
            shape = AlertShape,
            colors = ButtonDefaults.buttonColors(containerColor = BlumenColors.AlertRed),
            modifier = Modifier.fillMaxWidth().height(80.dp),
        ) { Text(stringResource(R.string.send_now), fontSize = 22.sp, fontWeight = FontWeight.Bold) }

        Text(stringResource(R.string.enter_pin))
        OutlinedTextField(
            pin,
            { if (it.length <= 4 && it.all(Char::isDigit)) { pin = it; wrong = false } },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            isError = wrong,
            supportingText = { if (wrong) Text(stringResource(R.string.wrong_pin)) },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            onClick = {
                scope.launch {
                    if (vm.checkPin(pin)) vm.cancelCountdown() else { wrong = true; pin = "" }
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text(stringResource(R.string.cancel_with_pin)) }
    }
}

@Composable
fun SentScreen(vm: AppViewModel) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().padding(Pad),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(stringResource(R.string.sent_title), fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.phones_notified, vm.notified), fontSize = 20.sp)
        Text(stringResource(R.string.on_the_way, vm.onTheWay), fontSize = 20.sp, fontWeight = FontWeight.Medium)
        ErrorText(vm)
        Button(
            onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))) },
            shape = AlertShape,
            colors = ButtonDefaults.buttonColors(containerColor = BlumenColors.AlertRed),
            modifier = Modifier.fillMaxWidth().height(80.dp),
        ) { Text(stringResource(R.string.call_112), fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        OutlinedButton(onClick = { vm.endAlert() }, modifier = Modifier.fillMaxWidth().height(64.dp)) {
            Text(stringResource(R.string.im_safe), fontSize = 18.sp)
        }
    }
}

@Composable
fun LightWaveScreen(vm: AppViewModel) {
    Box(Modifier.fillMaxSize().background(BlumenColors.Surface).border(BorderStroke(14.dp, BlumenColors.AlertRed))) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        ) {
            Text(stringResource(R.string.lightwave_title), fontSize = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Button(
                onClick = { vm.openHelper() },
                shape = AlertShape,
                modifier = Modifier.fillMaxWidth().height(88.dp),
            ) { Text(stringResource(R.string.ill_help), fontSize = 24.sp, fontWeight = FontWeight.Bold) }
            OutlinedButton(onClick = { vm.dismissHelper() }, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text(stringResource(R.string.stop_alarm), fontSize = 18.sp)
            }
        }
    }
}

@Composable
fun HelperScreen(vm: AppViewModel) {
    val compass = stringArrayResource(R.array.compass)
    Column(
        Modifier.fillMaxSize().padding(Pad),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(stringResource(R.string.helper_title), fontSize = 28.sp, fontWeight = FontWeight.Bold)
        if (vm.alertEnded) {
            Text(stringResource(R.string.alert_over), fontSize = 20.sp)
            OutlinedButton(onClick = { vm.dismissHelper() }, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text(stringResource(R.string.cant_now))
            }
        } else {
            val d = vm.distanceMeters
            Text(
                if (d != null) stringResource(R.string.distance_away, d, compass[vm.compassIndex])
                else stringResource(R.string.distance_unknown),
                fontSize = 22.sp,
            )
            if (vm.thanked) {
                Text(stringResource(R.string.coming_thanks), fontSize = 18.sp, color = BlumenColors.Primary)
                OutlinedButton(onClick = { vm.dismissHelper() }, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                    Text(stringResource(R.string.cant_now))
                }
            } else {
                Button(
                    onClick = { vm.respond(true) },
                    shape = AlertShape,
                    modifier = Modifier.fillMaxWidth().height(88.dp),
                ) { Text(stringResource(R.string.im_coming), fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = { vm.respond(false) }, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                    Text(stringResource(R.string.cant_now), fontSize = 18.sp)
                }
            }
        }
        ErrorText(vm)
    }
}
