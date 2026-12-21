
package com.recallos.app

import android.os.Bundle
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import com.recallos.app.data.BackupDatabase

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                RecallApp()
            }
        }
    }
}

@Composable
fun RecallApp() {
    val context = LocalContext.current
    val database = remember { BackupDatabase(context) }

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                android.widget.Toast.makeText(
                    context,
                    "Recall OS notifications enabled",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }

    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            if (
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }


    val contactsPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) backupContacts(context, database)
        }

    var showSelection by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showMediaBackup by remember { mutableStateOf(false) }
    var showDocumentsBackup by remember { mutableStateOf(false) }
    var showRestoreBackup by remember { mutableStateOf(false) }
    var showContactsRestore by remember { mutableStateOf(false) }
    var showMessagesBackup by remember { mutableStateOf(false) }

    when {
        showMediaBackup -> {
            MediaBackupScreen(
                database = database,
                onBack = { showMediaBackup = false }
            )
        }

        showDocumentsBackup -> {
            DocumentBackupScreen(
                database = database,
                onBack = { showDocumentsBackup = false }
            )
        }

        showRestoreBackup -> {
            RestoreBackupScreen(
                database = database,
                onBack = { showRestoreBackup = false }
            )
        }

        showContactsRestore -> {
            ContactsRestoreScreen(
                database = database,
                onBack = { showContactsRestore = false }
            )
        }
        showMessagesBackup -> {
            MessagesBackupScreen(
                database = database,
                onBack = { showMessagesBackup = false }
            )
        }

        showHistory -> {
            BackupHistoryScreen(
                history = database.getBackupHistory(),
                onBack = { showHistory = false }
            )
        }
        showSelection -> {
            OneClickBackupScreen(
                database = database,
                onBack = { showSelection = false }
            )
        }


        else -> {
            RecallDashboard(
                onStartBackup = { showSelection = true },
                onShowHistory = { showHistory = true },
                onMediaBackup = { showMediaBackup = true },
                onDocumentsBackup = { showDocumentsBackup = true },
                onRestoreBackup = { showRestoreBackup = true },
                onContactsRestore = { showContactsRestore = true },
                onMessagesBackup = { showMessagesBackup = true },

                onSaveTestRecord = {
                    database.saveBackup(
                        category = "Test Record",
                        itemCount = 1,
                        backupDate = java.time.LocalDateTime.now().toString(),
                        status = "TEST ONLY"
                    )
                    showHistory = true
                },

                onBackupContacts = {
                    val granted =
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.READ_CONTACTS
                        ) == PackageManager.PERMISSION_GRANTED

                    if (granted) {
                        backupContacts(context, database)
                    } else {
                        contactsPermissionLauncher.launch(
                            Manifest.permission.READ_CONTACTS
                        )
                    }
                }
            )
        }
    }
}

@Composable
fun RecallDashboard(
    onStartBackup: () -> Unit,
    onShowHistory: () -> Unit,
    onSaveTestRecord: () -> Unit,
    onBackupContacts: () -> Unit,
    onMediaBackup: () -> Unit,
    onDocumentsBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onContactsRestore: () -> Unit,
    onMessagesBackup: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "RECALL OS",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Text("Your Personal Data Protection")

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("Protection Status", fontWeight = FontWeight.Bold)
                Text(
                    "Local Backup Available",
                    color = MaterialTheme.colorScheme.primary
                )
                Text("Check Backup History for saved records.")
            }
        }

        Text("Backup Categories", fontWeight = FontWeight.Bold)
        Text("📇 Contacts")
        Text("💬 Messages Backup")
        Text("📷 Photos & Videos")
        Text("📁 Documents")

        Button(
            onClick = onStartBackup,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Start Backup")
        }

        Button(
            onClick = onBackupContacts,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Backup Contacts")
        }

        Button(
            onClick = onMediaBackup,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Photos & Videos Backup")
        }

        Button(
            onClick = onDocumentsBackup,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Documents Backup")
        }
        Button(
            onClick = onMessagesBackup,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Messages Backup")
        }

        Button(
            onClick = onRestoreBackup,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Restore Backup")
        }

        Button(
            onClick = onContactsRestore,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Restore Contacts")
        }

        OutlinedButton(
            onClick = onShowHistory,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Backup History")
        }

        OutlinedButton(
            onClick = onSaveTestRecord,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Test Record")
        }
    }
}


fun backupContacts(
    context: Context,
    database: BackupDatabase
) {
    try {
        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            null
        )

        var count = 0

        cursor?.use {
            while (it.moveToNext()) {
                val name = it.getString(0) ?: "Unknown"
                val phone = it.getString(1) ?: ""

                if (phone.isNotBlank()) {
                    database.saveContact(name, phone)
                    count++
                }
            }
        }

        database.saveBackup(
            category = "Contacts",
            itemCount = count,
            backupDate = java.time.LocalDateTime.now().toString(),
            status = "LOCAL"
        )

        android.widget.Toast.makeText(
            context,
            "Contacts backed up: $count",
            android.widget.Toast.LENGTH_LONG
        ).show()

    } catch (e: Exception) {
        android.widget.Toast.makeText(
            context,
            "Backup failed: ${e.message}",
            android.widget.Toast.LENGTH_LONG
        ).show()
    }
}


fun getContactsCount(context: Context): Int {
    val cursor = context.contentResolver.query(
        ContactsContract.Contacts.CONTENT_URI,
        arrayOf(ContactsContract.Contacts._ID),
        null,
        null,
        null
    )

    return cursor?.use { it.count } ?: 0
}

@Composable
fun BackupSelectionScreen() {
    var contacts by remember { mutableStateOf(true) }
    var messages by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf(true) }
    var documents by remember { mutableStateOf(true) }
    var showNextScreen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Select Your Data",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Text("Choose what you want to protect.")

        Row {
            Checkbox(
                checked = contacts,
                onCheckedChange = { contacts = it }
            )
            Text("Contacts")
        }

        Row {
            Checkbox(
                checked = messages,
                onCheckedChange = { messages = it }
            )
            Text("Messages")
        }

        Row {
            Checkbox(
                checked = photos,
                onCheckedChange = { photos = it }
            )
            Text("Photos & Videos")
        }

        Row {
            Checkbox(
                checked = documents,
                onCheckedChange = { documents = it }
            )
            Text("Documents")
        }

        Button(
            onClick = { showNextScreen = true },
            enabled = contacts || messages || photos || documents,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Continue")
        }

        if (showNextScreen) {
            Text("Selected categories:")
            if (contacts) Text("Contacts")
            if (messages) Text("Messages - Not implemented")
            if (photos) Text("Photos & Videos")
            if (documents) Text("Documents")

            Text("Use the individual dashboard backup buttons to back up data.")
        }
    }
}
