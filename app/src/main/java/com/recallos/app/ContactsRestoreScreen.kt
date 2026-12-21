
package com.recallos.app

import android.Manifest
import android.content.ContentProviderOperation
import android.content.pm.PackageManager
import android.provider.ContactsContract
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

@Composable
fun ContactsRestoreScreen(
    database: BackupDatabase,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val savedContacts = remember {
        database.getAllBackedUpContacts()
    }

    var message by remember { mutableStateOf("") }
    var showConfirmation by remember { mutableStateOf(false) }
    var restoreRequested by remember { mutableStateOf(false) }

    fun restoreContacts() {
        try {
            val existingNumbers = mutableSetOf<String>()

            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                null,
                null,
                null
            )

            cursor?.use {
                while (it.moveToNext()) {
                    val number = it.getString(0) ?: ""
                    existingNumbers.add(number.filter { ch -> ch.isDigit() })
                }
            }

            var restored = 0
            var skipped = 0
            var failed = 0

            for (contact in savedContacts) {
                val normalized = contact.phone.filter { it.isDigit() }

                if (normalized.isBlank() || normalized in existingNumbers) {
                    skipped++
                    continue
                }

                try {
                    val operations = ArrayList<ContentProviderOperation>()

                    operations.add(
                        ContentProviderOperation.newInsert(
                            ContactsContract.RawContacts.CONTENT_URI
                        )
                            .withValue(
                                ContactsContract.RawContacts.ACCOUNT_TYPE,
                                null
                            )
                            .withValue(
                                ContactsContract.RawContacts.ACCOUNT_NAME,
                                null
                            )
                            .build()
                    )

                    operations.add(
                        ContentProviderOperation.newInsert(
                            ContactsContract.Data.CONTENT_URI
                        )
                            .withValueBackReference(
                                ContactsContract.Data.RAW_CONTACT_ID,
                                0
                            )
                            .withValue(
                                ContactsContract.Data.MIMETYPE,
                                ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
                            )
                            .withValue(
                                ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME,
                                contact.name
                            )
                            .build()
                    )

                    operations.add(
                        ContentProviderOperation.newInsert(
                            ContactsContract.Data.CONTENT_URI
                        )
                            .withValueBackReference(
                                ContactsContract.Data.RAW_CONTACT_ID,
                                0
                            )
                            .withValue(
                                ContactsContract.Data.MIMETYPE,
                                ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                            )
                            .withValue(
                                ContactsContract.CommonDataKinds.Phone.NUMBER,
                                contact.phone
                            )
                            .withValue(
                                ContactsContract.CommonDataKinds.Phone.TYPE,
                                ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                            )
                            .build()
                    )

                    context.contentResolver.applyBatch(
                        ContactsContract.AUTHORITY,
                        operations
                    )

                    existingNumbers.add(normalized)
                    restored++

                } catch (e: Exception) {
                    failed++
                }
            }

            message = "Restore completed!\nRestored: $restored\nSkipped duplicates: $skipped\nFailed: $failed"

        } catch (e: Exception) {
            message = "Restore failed: ${e.message}"
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && restoreRequested) {
            restoreContacts()
        } else {
            message = "Contacts permission denied."
        }
        restoreRequested = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Button(onClick = onBack) {
            Text("Back")
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Restore Contacts",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text("Saved contacts: ${savedContacts.size}")

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f)
        ) {
            items(savedContacts) { contact ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(contact.name)
                        Text(contact.phone)
                    }
                }
            }
        }

        Button(
            onClick = {
                if (savedContacts.isEmpty()) {
                    message = "No backed-up contacts found."
                } else {
                    showConfirmation = true
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Restore Contacts")
        }

        if (message.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(message)
        }
    }

    if (showConfirmation) {
        AlertDialog(
            onDismissRequest = {
                showConfirmation = false
            },
            title = {
                Text("Confirm Restore")
            },
            text = {
                Text("Restore ${savedContacts.size} saved contact records to this phone? Existing matching phone numbers will be skipped.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmation = false
                        restoreRequested = true

                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.WRITE_CONTACTS
                        ) == PackageManager.PERMISSION_GRANTED

                        if (granted) {
                            restoreContacts()
                            restoreRequested = false
                        } else {
                            permissionLauncher.launch(
                                Manifest.permission.WRITE_CONTACTS
                            )
                        }
                    }
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showConfirmation = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
