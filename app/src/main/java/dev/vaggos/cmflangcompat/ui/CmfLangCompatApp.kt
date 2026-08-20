package dev.vaggos.cmflangcompat.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.vaggos.cmflangcompat.R
import dev.vaggos.cmflangcompat.settings.SettingsRepository
import dev.vaggos.cmflangcompat.packages.AppPackage
import kotlinx.coroutines.launch

private data class Destination(val label: Int)

@Composable
fun CmfLangCompatApp(
    repository: SettingsRepository,
    appPackages: List<AppPackage>,
    openListenerSettings: () -> Unit,
    requestNotificationPermission: () -> Unit,
    sendTestNotification: () -> Unit,
) {
    val destinations = listOf(
        Destination(R.string.home), Destination(R.string.notifications), Destination(R.string.contacts),
        Destination(R.string.settings), Destination(R.string.about),
    )
    var selected by remember { mutableIntStateOf(0) }
    var packageQuery by remember { mutableStateOf("") }
    val settings by repository.settings.collectAsState(initial = dev.vaggos.cmflangcompat.settings.CompatibilitySettings())
    val scope = rememberCoroutineScope()
    MaterialTheme {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    destinations.forEachIndexed { index, destination ->
                        NavigationBarItem(
                            selected = selected == index,
                            onClick = { selected = index },
                            icon = { Text((index + 1).toString()) },
                            label = { Text(stringResource(destination.label)) },
                        )
                    }
                }
            },
        ) { padding ->
            Screen(padding) {
                when (selected) {
                    0 -> {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                        Text(stringResource(R.string.local_privacy_summary))
                        Text(stringResource(R.string.nothing_x_setup))
                        Button(onClick = openListenerSettings) { Text(stringResource(R.string.notification_access)) }
                    }
                    1 -> {
                        Text(stringResource(R.string.notifications), style = MaterialTheme.typography.headlineMedium)
                        Text(stringResource(R.string.fixer_enabled))
                        Switch(settings.fixerEnabled, { scope.launch { repository.setFixerEnabled(it) } })
                        Button(onClick = requestNotificationPermission) { Text(stringResource(R.string.allow_notifications)) }
                        Button(onClick = sendTestNotification) { Text(stringResource(R.string.send_greek_test)) }
                        OutlinedTextField(packageQuery, { packageQuery = it }, label = { Text(stringResource(R.string.search_apps)) })
                        appPackages.filter { packageQuery.isBlank() || it.label.contains(packageQuery, true) }.forEach { app ->
                            Row {
                                Checkbox(
                                    checked = app.packageName in settings.selectedPackages,
                                    onCheckedChange = { checked ->
                                        scope.launch {
                                            repository.setSelectedPackages(
                                                if (checked) settings.selectedPackages + app.packageName else settings.selectedPackages - app.packageName,
                                            )
                                        }
                                    },
                                )
                                Text(app.label, modifier = Modifier.padding(top = 12.dp))
                            }
                        }
                        Text(stringResource(R.string.emoji_test_warning))
                        Text("1. 😂  2. 👍🏽  3. ❤️  4. 👨‍👩‍👧‍👦")
                    }
                    2 -> {
                        Text(stringResource(R.string.contacts), style = MaterialTheme.typography.headlineMedium)
                        Text(stringResource(R.string.contacts_p1_message))
                    }
                    3 -> {
                        Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium)
                        Text(stringResource(R.string.greek_mode_readable))
                        Text("Γιώργος → Giorgos")
                        Text(stringResource(R.string.emoji_safe_default))
                    }
                    else -> {
                        Text(stringResource(R.string.about), style = MaterialTheme.typography.headlineMedium)
                        Text(stringResource(R.string.project_description))
                        Text(stringResource(R.string.unofficial_disclaimer))
                        Text(stringResource(R.string.local_only_detail))
                        Text(stringResource(R.string.nothing_x_role))
                        Text(stringResource(R.string.tested_target))
                    }
                }
            }
        }
    }
}

@Composable
private fun Screen(padding: PaddingValues, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}
