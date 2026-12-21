
package com.recallos.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.recallos.app.data.BackupDatabase
import java.io.File
import java.util.UUID

@Composable
fun MediaBackupScreen(
    database: BackupDatabase,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var message by remember { mutableStateOf("Select photos and videos to back up") }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            var photoCount = 0
            var videoCount = 0

            uris.forEach { uri ->
                val mimeType = context.contentResolver.getType(uri) ?: ""
                val category = when {
                    mimeType.startsWith("image/") -> "Photos"
                    mimeType.startsWith("video/") -> "Videos"
                    else -> return@forEach
                }

                val name = getMediaName(context, uri)
                val savedUri = copyMediaToAppStorage(context, uri, name)

                if (savedUri != null) {
                    database.saveFile(name, savedUri, category)
                    if (category == "Photos") photoCount++
                    else videoCount++
                }
            }

            if (photoCount > 0) {
                database.saveBackup(
                    "Photos", photoCount,
                    java.time.LocalDateTime.now().toString(), "LOCAL"
                )
            }

            if (videoCount > 0) {
                database.saveBackup(
                    "Videos", videoCount,
                    java.time.LocalDateTime.now().toString(), "LOCAL"
                )
            }

            message = "Photos: $photoCount | Videos: $videoCount backed up"
        } else {
            message = "No files selected"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Button(onClick = onBack) {
            Text("Back")
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            "Photos & Videos Backup",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                picker.launch(
                    PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageAndVideo
                    )
                )
            }
        ) {
            Text("Select Photos & Videos")
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(message)
    }
}

fun getMediaName(context: Context, uri: Uri): String {
    var name = "media_${System.currentTimeMillis()}"

    context.contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null, null, null
    )?.use { cursor ->
        if (cursor.moveToFirst()) {
            name = cursor.getString(0) ?: name
        }
    }

    return name
}

fun copyMediaToAppStorage(
    context: Context,
    uri: Uri,
    originalName: String
): String? {
    return try {
        val folder = File(context.filesDir, "media_backups")
        if (!folder.exists()) folder.mkdirs()

        val safeName = originalName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destination = File(folder, "${UUID.randomUUID()}_$safeName")

        context.contentResolver.openInputStream(uri)?.use { input ->
            destination.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null

        Uri.fromFile(destination).toString()
    } catch (e: Exception) {
        null
    }
}


