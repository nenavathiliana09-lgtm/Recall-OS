
package com.recallos.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.recallos.app.data.BackupDatabase

@Composable
fun OneClickBackupScreen(
    database: BackupDatabase,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var contacts by remember { mutableStateOf(true) }
    var messages by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf(true) }
    var documents by remember { mutableStateOf(true) }

    var running by remember { mutableStateOf(false) }
    var step by remember { mutableIntStateOf(0) }
    var completed by remember { mutableStateOf(false) }

    var contactResult by remember { mutableStateOf("Not started") }
    var messageResult by remember { mutableStateOf("Not started") }
    var photoResult by remember { mutableStateOf("Not started") }
    var documentResult by remember { mutableStateOf("Not started") }

    val contactsPermission =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                backupContacts(context, database)
                contactResult = "Backup attempted"
            } else {
                contactResult = "Permission denied"
            }
            step = 1
        }

    val smsPermission =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                val count = backupSms(context, database)
                messageResult = "$count messages backed up"
            } else {
                messageResult = "Permission denied"
            }
            step = 2
        }

    val mediaPicker =
        rememberLauncherForActivityResult(
            ActivityResultContracts.PickMultipleVisualMedia()
        ) { uris ->
            var photoCount = 0
            var videoCount = 0

            uris.forEach { uri ->
                val mime = context.contentResolver.getType(uri) ?: ""
                val category = when {
                    mime.startsWith("image/") -> "Photos"
                    mime.startsWith("video/") -> "Videos"
                    else -> return@forEach
                }

                val name = getMediaName(context, uri)
                val savedUri =
                    copyMediaToAppStorage(context, uri, name)

                if (savedUri != null) {
                    database.saveFile(name, savedUri, category)
                    if (category == "Photos") photoCount++
                    else videoCount++
                }
            }

            if (photoCount > 0) {
                database.saveBackup(
                    "Photos",
                    photoCount,
                    java.time.LocalDateTime.now().toString(),
                    "LOCAL"
                )
            }

            if (videoCount > 0) {
                database.saveBackup(
                    "Videos",
                    videoCount,
                    java.time.LocalDateTime.now().toString(),
                    "LOCAL"
                )
            }

            photoResult =
                "Photos: $photoCount, Videos: $videoCount"
            step = 3
        }

    val documentPicker =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) { uris ->
            var count = 0

            uris.forEach { uri ->
                val name = getMediaName(context, uri)
                val savedUri =
                    copyMediaToAppStorage(context, uri, name)

                if (savedUri != null) {
                    database.saveFile(name, savedUri, "Documents")
                    count++
                }
            }

            if (count > 0) {
                database.saveBackup(
                    "Documents",
                    count,
                    java.time.LocalDateTime.now().toString(),
                    "LOCAL"
                )
            }

            documentResult = "$count documents backed up"
            step = 4
        }

    LaunchedEffect(running, step) {
        if (!running) return@LaunchedEffect

        when (step) {
            0 -> {
                if (!contacts) {
                    contactResult = "Skipped"
                    step = 1
                } else {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_CONTACTS
                    ) == PackageManager.PERMISSION_GRANTED

                    if (granted) {
                        backupContacts(context, database)
                        contactResult = "Backup attempted"
                        step = 1
                    } else {
                        contactsPermission.launch(
                            Manifest.permission.READ_CONTACTS
                        )
                    }
                }
            }

            1 -> {
                if (!messages) {
                    messageResult = "Skipped"
                    step = 2
                } else {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_SMS
                    ) == PackageManager.PERMISSION_GRANTED

                    if (granted) {
                        val count = backupSms(context, database)
                        messageResult = "$count messages backed up"
                        step = 2
                    } else {
                        smsPermission.launch(
                            Manifest.permission.READ_SMS
                        )
                    }
                }
            }

            2 -> {
                if (!photos) {
                    photoResult = "Skipped"
                    step = 3
                } else {
                    mediaPicker.launch(
                        PickVisualMediaRequest(
                            ActivityResultContracts
                                .PickVisualMedia.ImageAndVideo
                        )
                    )
                }
            }

            3 -> {
                if (!documents) {
                    documentResult = "Skipped"
                    step = 4
                } else {
                    documentPicker.launch(arrayOf("*/*"))
                }
            }

            4 -> {
                running = false
                completed = true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "One-Click Backup",
            style = MaterialTheme.typography.headlineMedium
        )

        if (!running && !completed) {
            Text("Choose categories to back up.")

            Row {
                Checkbox(contacts, { contacts = it })
                Text("Contacts")
            }

            Row {
                Checkbox(messages, { messages = it })
                Text("Messages")
            }

            Row {
                Checkbox(photos, { photos = it })
                Text("Photos & Videos")
            }

            Row {
                Checkbox(documents, { documents = it })
                Text("Documents")
            }

            Button(
                onClick = {
                    contactResult = "Not selected"
                    messageResult = "Not selected"
                    photoResult = "Not selected"
                    documentResult = "Not selected"
                    completed = false
                    step = 0
                    running = true
                },
                enabled = contacts || messages || photos || documents,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continue - Start Backup")
            }
        }

        if (running) {
            CircularProgressIndicator()
            Text("Backup process in progress...")
            Text("Please complete each file selection when asked.")
        }

        if (completed) {
            Text(
                "Backup Results",
                style = MaterialTheme.typography.titleLarge
            )
            Text("Contacts: $contactResult")
            Text("Messages: $messageResult")
            Text("Photos & Videos: $photoResult")
            Text("Documents: $documentResult")

            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Done")
            }
        }

        if (!running && !completed) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Back")
            }
        }
    }
}

