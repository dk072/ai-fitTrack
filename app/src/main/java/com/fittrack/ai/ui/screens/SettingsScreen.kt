package com.fittrack.ai.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.fittrack.ai.BuildConfig
import com.fittrack.ai.ui.components.*
import com.fittrack.ai.ui.viewmodel.SettingsViewModel
import com.fittrack.ai.ui.viewmodel.UpdateViewModel

val openRouterModelsList = listOf(
    "openai/gpt-4o-mini",
    "google/gemini-2.5-flash",
    "meta-llama/llama-3.1-8b-instruct:free",
    "mistralai/mistral-7b-instruct:free",
    "anthropic/claude-3.5-haiku"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: SettingsViewModel = viewModel(),
    updateViewModel: UpdateViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val updateState by updateViewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    var expandedModelDropdown by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Preferences", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(scrollState)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // SECTION 1: ACCOUNT
            SectionHeader(title = "ACCOUNT")
            AppCard(elevation = 1.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("User Profile & Health Targets", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text("Update BMR, TDEE, height, weight, and fitness goals", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = { navController.navigate("profile_setup") },
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text("Edit Profile")
                    }
                }
            }

            // SECTION 2: AI CONFIGURATION
            SectionHeader(title = "AI CONFIGURATION")
            AppCard(elevation = 2.dp) {
                Text("OpenRouter AI Integration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Keys are securely encrypted on-device using Android EncryptedSharedPreferences.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = state.apiKey,
                    onValueChange = { viewModel.updateApiKey(it) },
                    label = { Text("OpenRouter API Key") },
                    placeholder = { Text("sk-or-v1-xxxxxxxx...") },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Model Selector Dropdown
                ExposedDropdownMenuBox(
                    expanded = expandedModelDropdown,
                    onExpandedChange = { expandedModelDropdown = !expandedModelDropdown },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = state.selectedModel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Selected AI Model") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedModelDropdown) },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedModelDropdown,
                        onDismissRequest = { expandedModelDropdown = false }
                    ) {
                        openRouterModelsList.forEach { model ->
                            DropdownMenuItem(
                                text = { Text(model) },
                                onClick = {
                                    viewModel.updateSelectedModel(model)
                                    expandedModelDropdown = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrimaryButton(
                        text = "Save Key",
                        onClick = {
                            viewModel.saveApiKey()
                            Toast.makeText(context, "API Key Saved Securely!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    )

                    SecondaryButton(
                        text = if (state.isTestingConnection) "Testing..." else "Test Connection",
                        onClick = { viewModel.testConnection() },
                        enabled = !state.isTestingConnection,
                        modifier = Modifier.weight(1f)
                    )
                }

                state.connectionResult?.let { result ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (state.isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isError) Icons.Default.Error else Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (state.isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = result,
                                color = if (state.isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        viewModel.deleteApiKey()
                        Toast.makeText(context, "API Key Deleted", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear Saved API Key")
                }
            }

            // SECTION 3: APP UPDATES
            SectionHeader(title = "APP UPDATES")
            AppCard(elevation = 2.dp) {
                Text("GitHub In-App Updates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Installed Version: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text("Last Checked: ${updateState.lastCheckTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Check for updates automatically", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = updateState.autoCheckEnabled,
                        onCheckedChange = { updateViewModel.toggleAutoCheck(it) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                PrimaryButton(
                    text = if (updateState.isChecking) "Checking GitHub..." else "Check for Updates",
                    onClick = { updateViewModel.checkForUpdates(isManual = true) },
                    isLoading = updateState.isChecking
                )
            }

            // SECTION 4: APPEARANCE
            SectionHeader(title = "APPEARANCE")
            AppCard(elevation = 1.dp) {
                Text("Theme Preference", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text("App adapts automatically to system Light / Dark mode settings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // SECTION 5: DATA MANAGEMENT
            SectionHeader(title = "DATA MANAGEMENT")
            AppCard(elevation = 1.dp) {
                Button(
                    onClick = {
                        viewModel.clearAllData {
                            Toast.makeText(context, "All Local Food & Weight History Cleared", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear All Local Data & History")
                }
            }

            // SECTION 6: ABOUT & DISCLAIMER
            SectionHeader(title = "ABOUT & DISCLAIMER")
            AppCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Text("Medical Disclaimer 🩺", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "AI FitTrack estimates BMR, TDEE, and macros using Mifflin-St Jeor formulas. AI vision and meal plans are recommendations and not medical advice. Consult a healthcare professional before starting any major calorie deficit or surplus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Modal Update Bottom Sheet Dialog
    if (updateState.showDialog) {
        UpdateDialog(
            releaseInfo = updateState.releaseInfo,
            downloadStatus = updateState.downloadStatus,
            errorMessage = updateState.errorMessage,
            onUpdateClick = { updateViewModel.startDownloadAndInstall() },
            onOpenSettingsClick = { updateViewModel.openSettingsForInstallPermission() },
            onDismiss = { updateViewModel.dismissDialog() }
        )
    }
}
