
package com.recallos.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.recallos.app.data.BackupDatabase

@Composable
fun DocumentBackupScreen(
    database: BackupDatabase,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var message by remember {
        mutableStateOf("Select documents to back up")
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
                    category = "Documents",
                    itemCount = count,
                    backupDate = java.time.LocalDateTime.now().toString(),
                    status = "LOCAL"
                )
            }

            message = "$count documents backed up successfully"
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Button(onClick = onBack) {
            Text("Back")
        }

        Text(
            "Documents Backup",
            style = MaterialTheme.typography.headlineSmall
        )

        Button(
            onClick = {
                documentPicker.launch(arrayOf("*/*"))
            }
        ) {
            Text("Select Documents")
        }

        Text(message)
    }
}
