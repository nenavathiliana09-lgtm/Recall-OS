
package com.recallos.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.recallos.app.data.BackupDatabase
import com.recallos.app.data.BackupMessage

@Composable
fun MessagesBackupScreen(
    database: BackupDatabase,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var messages by remember {
        mutableStateOf(database.getAllBackedUpMessages())
    }

    var status by remember {
        mutableStateOf("Tap below to back up SMS messages.")
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                val count = backupSms(context, database)
                messages = database.getAllBackedUpMessages()
                status = "$count messages backed up."
            } else {
                status = "SMS permission denied."
            }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Text(
            "Messages Backup",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_SMS
                ) == PackageManager.PERMISSION_GRANTED

                if (granted) {
                    val count = backupSms(context, database)
                    messages = database.getAllBackedUpMessages()
                    status = "$count messages backed up."
                } else {
                    permissionLauncher.launch(
                        Manifest.permission.READ_SMS
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Backup Messages")
        }

        Spacer(Modifier.height(12.dp))

        Text(status)

        Text("Saved messages: ${messages.size}")

        Spacer(Modifier.height(12.dp))

        LazyColumn {
            items(messages) { message ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text("From: ${message.address}")
                        Text(message.body)
                        Text(
                            if (message.type == 1) "Received"
                            else "Sent"
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Back")
        }
    }
}

fun backupSms(
    context: Context,
    database: BackupDatabase
): Int {
    var count = 0

    try {
        val cursor = context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            arrayOf(
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.TYPE
            ),
            null,
            null,
            "${Telephony.Sms.DATE} DESC"
        )

        cursor?.use {
            while (it.moveToNext()) {
                val address = it.getString(0) ?: "Unknown"
                val body = it.getString(1) ?: ""
                val date = it.getLong(2)
                val type = it.getInt(3)

                database.saveMessage(
                    BackupMessage(
                        address = address,
                        body = body,
                        date = date,
                        type = type
                    )
                )

                count++
            }
        }

        database.saveBackup(
            category = "Messages",
            itemCount = count,
            backupDate = java.time.LocalDateTime.now().toString(),
            status = "LOCAL"
        )

    } catch (e: Exception) {
        android.widget.Toast.makeText(
            context,
            "SMS backup failed: ${e.message}",
            android.widget.Toast.LENGTH_LONG
        ).show()
    }

    return count
}
