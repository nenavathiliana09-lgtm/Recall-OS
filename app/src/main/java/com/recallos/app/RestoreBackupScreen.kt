
package com.recallos.app

import android.net.Uri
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
import com.recallos.app.data.BackupDatabase
import com.recallos.app.data.BackupFile

@Composable
fun RestoreBackupScreen(
    database: BackupDatabase,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val files = remember { database.getAllBackupFileRecords() }

    var selectedFile by remember {
        mutableStateOf<BackupFile?>(null)
    }

    var message by remember {
        mutableStateOf("Select a backup file to restore")
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { destinationUri ->

        val file = selectedFile

        if (destinationUri != null && file != null) {
            try {
                val sourceUri = Uri.parse(file.fileUri)

                val input = context.contentResolver
                    .openInputStream(sourceUri)

                val output = context.contentResolver
                    .openOutputStream(destinationUri)

                if (input != null && output != null) {
                    input.use { source ->
                        output.use { destination ->
                            source.copyTo(destination)
                        }
                    }
                    message = "${file.fileName} restored successfully"
                } else {
                    input?.close()
                    output?.close()
                    message = "Unable to open backup file"
                }

            } catch (e: Exception) {
                message = "Restore failed: ${e.message}"
            }
        } else {
            message = "Restore cancelled"
        }

        selectedFile = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Button(onClick = onBack) {
            Text("Back")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "Restore Backup",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(message)

        Spacer(modifier = Modifier.height(16.dp))

        if (files.isEmpty()) {
            Text("No local backup files found")
        } else {
            LazyColumn {
                items(files) { file ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text("File: ${file.fileName}")
                            Text("Category: ${file.category}")

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    selectedFile = file
                                    restoreLauncher.launch(file.fileName)
                                }
                            ) {
                                Text("Restore")
                            }
                        }
                    }
                }
            }
        }
    }
}


