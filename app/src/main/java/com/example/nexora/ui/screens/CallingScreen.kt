package com.example.nexora.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nexora.calling.CallingManager
import com.example.nexora.data.ContactAliasEntity
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.NexoraSubScreenHeader
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors

@Composable
fun CallingScreen(
    vm: NexoraViewModel,
    aliases: List<ContactAliasEntity>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    var dialNumber by remember { mutableStateOf("") }
    var contactSearch by remember { mutableStateOf("") }
    var speakerOn by remember { mutableStateOf(false) }
    var showAddAlias by remember { mutableStateOf(false) }

    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val hasContacts = CallingManager.hasContactsPermission(context)
    val isDialerRole = CallingManager.isDefaultDialer(context)

    val contactsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.searchContacts(contactSearch)
        else vm.showBanner("Contacts permission denied.")
    }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        vm.showBanner("Default dialer role check refreshed.")
    }

    LaunchedEffect(hasContacts, contactSearch) {
        if (hasContacts) vm.searchContacts(contactSearch)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        NexoraSubScreenHeader(
            title = "Calling Center",
            subtitle = "Contact aliases, confirmed dialing & Telecom role",
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Direct Dialer Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Quick Dial", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = dialNumber,
                    onValueChange = { dialNumber = it },
                    placeholder = { Text("Enter phone number...") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Dialpad, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dial_number_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (dialNumber.isNotBlank()) vm.requestCallApproval("Number", dialNumber)
                            else CallingManager.openDialer(context)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("call_number_button")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null)
                        Spacer(modifier = Modifier.padding(3.dp))
                        Text("Call")
                    }
                    OutlinedButton(
                        onClick = { CallingManager.openDialer(context, dialNumber) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Open Dialer")
                    }
                    OutlinedButton(
                        onClick = {
                            speakerOn = !speakerOn
                            CallingManager.toggleSpeakerphone(context, speakerOn)
                            vm.showBanner(if (speakerOn) "Speakerphone ON" else "Speakerphone OFF")
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Toggle speaker",
                            tint = if (speakerOn) sem.cyan else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Contact Aliases
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Voice Contact Aliases", style = MaterialTheme.typography.titleMedium)
                    IconButton(
                        onClick = { showAddAlias = true },
                        modifier = Modifier.testTag("add_alias_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add alias", tint = sem.cyan)
                    }
                }
                Text(
                    "Save aliases like \"বাবা\" or \"Mom\" so voice commands resolve instantly without internet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (aliases.isEmpty()) {
                    Text("No aliases added yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    aliases.forEach { alias ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, sem.glassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("\"${alias.alias}\" → ${alias.contactName}", style = MaterialTheme.typography.titleSmall)
                                    Text(alias.phoneNumber, style = MaterialTheme.typography.labelMedium, color = sem.cyan)
                                }
                                IconButton(onClick = { vm.requestCallApproval(alias.contactName, alias.phoneNumber) }) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call alias", tint = sem.success)
                                }
                                IconButton(onClick = { vm.deleteAlias(alias) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete alias", tint = sem.danger)
                                }
                            }
                        }
                    }
                }
            }

            // Device Contact Search
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Device Contacts", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                if (!hasContacts) {
                    Text(
                        "Grant Contacts permission to search your phonebook securely.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS) }) {
                        Text("Allow Contacts")
                    }
                } else {
                    OutlinedTextField(
                        value = contactSearch,
                        onValueChange = { contactSearch = it },
                        placeholder = { Text("Search name or number...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    contacts.take(15).forEach { c ->
                        Surface(
                            onClick = { vm.requestCallApproval(c.name, c.phoneNumber) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.name, style = MaterialTheme.typography.bodyMedium)
                                    Text(c.phoneNumber, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Rounded.Call, contentDescription = "Call", tint = sem.cyan)
                            }
                        }
                    }
                }
            }

            // Telecom Role Transparency
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Default Dialer Role", style = MaterialTheme.typography.titleMedium)
                    StatusPill(
                        label = if (isDialerRole) "ACTIVE" else "OPTIONAL",
                        dotColor = if (isDialerRole) sem.success else sem.warning
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Answering or ending incoming calls programmatically requires Android's Default Dialer role (Telecom API). Bhabona Ai never performs secret call recording or unauthorized monitoring.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val intent = CallingManager.buildRequestDefaultDialerIntent(context)
                        if (intent != null) roleLauncher.launch(intent)
                        else vm.showBanner("Role already held or unavailable on this device.")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Configure Default Dialer Role")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showAddAlias) {
        var alias by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddAlias = false },
            title = { Text("Add Contact Alias") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = alias, onValueChange = { alias = it }, label = { Text("Alias (e.g., বাবা / Mom)") }, singleLine = true)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Contact Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (alias.isNotBlank() && phone.isNotBlank()) {
                            vm.addAlias(alias, name.ifBlank { alias }, phone)
                            showAddAlias = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = { OutlinedButton(onClick = { showAddAlias = false }) { Text("Cancel") } }
        )
    }
}
