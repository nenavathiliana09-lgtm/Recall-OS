
package com.recallos.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.content.ContentValues

data class BackupFile(
    val fileName: String,
    val fileUri: String,
    val category: String
)

data class BackupContact(
    val name: String,
    val phone: String
)

data class BackupMessage(
    val address: String,
    val body: String,
    val date: Long,
    val type: Int
)

class BackupDatabase(context: Context) :
    SQLiteOpenHelper(context, "RecallOS.db", null, 4) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE backup_history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                category TEXT NOT NULL,
                item_count INTEGER NOT NULL,
                backup_date TEXT NOT NULL,
                status TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE backed_up_contacts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                contact_name TEXT NOT NULL,
                phone_number TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE backed_up_files (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                file_name TEXT NOT NULL,
                file_uri TEXT NOT NULL,
                category TEXT NOT NULL
            )
        """.trimIndent())

        createMessagesTable(db)
    }

    private fun createMessagesTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS backed_up_messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                address TEXT NOT NULL,
                body TEXT NOT NULL,
                message_date INTEGER NOT NULL,
                message_type INTEGER NOT NULL
            )
        """.trimIndent())
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        if (oldVersion < 2) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS backed_up_contacts (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    contact_name TEXT NOT NULL,
                    phone_number TEXT NOT NULL
                )
            """.trimIndent())
        }

        if (oldVersion < 3) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS backed_up_files (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    file_name TEXT NOT NULL,
                    file_uri TEXT NOT NULL,
                    category TEXT NOT NULL
                )
            """.trimIndent())
        }

        if (oldVersion < 4) {
            createMessagesTable(db)
        }
    }

    fun saveBackup(
        category: String,
        itemCount: Int,
        backupDate: String,
        status: String
    ) {
        val values = ContentValues().apply {
            put("category", category)
            put("item_count", itemCount)
            put("backup_date", backupDate)
            put("status", status)
        }

        writableDatabase.insert("backup_history", null, values)
    }

    fun getBackupHistory(): List<String> {
        val history = mutableListOf<String>()

        val cursor = readableDatabase.rawQuery(
            "SELECT * FROM backup_history ORDER BY id DESC",
            null
        )

        cursor.use {
            while (it.moveToNext()) {
                val category = it.getString(1)
                val count = it.getInt(2)
                val date = it.getString(3)
                val status = it.getString(4)

                history.add("$category - $count items - $date - $status")
            }
        }

        return history
    }

    fun saveContact(name: String, phone: String) {
        val cursor = readableDatabase.rawQuery(
            """
            SELECT COUNT(*) FROM backed_up_contacts
            WHERE contact_name = ? AND phone_number = ?
            """.trimIndent(),
            arrayOf(name, phone)
        )

        val exists = cursor.use {
            it.moveToFirst() && it.getInt(0) > 0
        }

        if (!exists) {
            val values = ContentValues().apply {
                put("contact_name", name)
                put("phone_number", phone)
            }

            writableDatabase.insert(
                "backed_up_contacts", null, values
            )
        }
    }

    fun getAllBackedUpContacts(): List<BackupContact> {
        val contacts = mutableListOf<BackupContact>()

        val cursor = readableDatabase.rawQuery(
            """
            SELECT contact_name, phone_number
            FROM backed_up_contacts
            ORDER BY id DESC
            """.trimIndent(),
            null
        )

        cursor.use {
            while (it.moveToNext()) {
                contacts.add(
                    BackupContact(
                        name = it.getString(0),
                        phone = it.getString(1)
                    )
                )
            }
        }

        return contacts
    }

    fun saveFile(
        fileName: String,
        fileUri: String,
        category: String
    ) {
        val values = ContentValues().apply {
            put("file_name", fileName)
            put("file_uri", fileUri)
            put("category", category)
        }

        writableDatabase.insert(
            "backed_up_files", null, values
        )
    }

    fun getBackedUpFiles(category: String): List<String> {
        val files = mutableListOf<String>()

        val cursor = readableDatabase.rawQuery(
            "SELECT file_name FROM backed_up_files WHERE category = ?",
            arrayOf(category)
        )

        cursor.use {
            while (it.moveToNext()) {
                files.add(it.getString(0))
            }
        }

        return files
    }

    fun getAllBackupFileRecords(): List<BackupFile> {
        val files = mutableListOf<BackupFile>()

        val cursor = readableDatabase.rawQuery(
            """
            SELECT file_name, file_uri, category
            FROM backed_up_files ORDER BY id DESC
            """.trimIndent(),
            null
        )

        cursor.use {
            while (it.moveToNext()) {
                files.add(
                    BackupFile(
                        fileName = it.getString(0),
                        fileUri = it.getString(1),
                        category = it.getString(2)
                    )
                )
            }
        }

        return files
    }

    // MESSAGES BACKUP METHODS

    fun saveMessage(message: BackupMessage) {
        val values = ContentValues().apply {
            put("address", message.address)
            put("body", message.body)
            put("message_date", message.date)
            put("message_type", message.type)
        }

        writableDatabase.insert(
            "backed_up_messages", null, values
        )
    }

    fun getAllBackedUpMessages(): List<BackupMessage> {
        val messages = mutableListOf<BackupMessage>()

        val cursor = readableDatabase.rawQuery(
            """
            SELECT address, body, message_date, message_type
            FROM backed_up_messages
            ORDER BY message_date DESC
            """.trimIndent(),
            null
        )

        cursor.use {
            while (it.moveToNext()) {
                messages.add(
                    BackupMessage(
                        address = it.getString(0),
                        body = it.getString(1),
                        date = it.getLong(2),
                        type = it.getInt(3)
                    )
                )
            }
        }

        return messages
    }
}
