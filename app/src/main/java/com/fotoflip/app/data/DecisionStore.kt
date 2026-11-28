package com.fotoflip.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/**
 * Guarda localmente (SQLite) o que o usuário decidiu para cada foto.
 *
 * É isso que permite lembrar o progresso quando o app é fechado: a próxima foto exibida é sempre
 * a primeira da galeria que ainda não tem decisão.
 *
 * Todas as operações rodam em uma única thread, na ordem em que foram pedidas.
 */
class DecisionStore(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    private val dispatcher = Executors
        .newSingleThreadExecutor { runnable ->
            Thread(runnable, "fotoflip-decisions").apply { isDaemon = true }
        }
        .asCoroutineDispatcher()

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE (" +
                "media_id INTEGER PRIMARY KEY, " +
                "state TEXT NOT NULL, " +
                "decided_at INTEGER NOT NULL)",
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Versão 1: nada a migrar ainda.
    }

    suspend fun loadAll(): Map<Long, DecisionEntry> = withContext(dispatcher) {
        val result = HashMap<Long, DecisionEntry>()
        readableDatabase.query(
            TABLE,
            arrayOf("media_id", "state", "decided_at"),
            null, null, null, null, null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val state = Decision.entries.firstOrNull { it.name == cursor.getString(1) }
                if (state != null) {
                    result[cursor.getLong(0)] = DecisionEntry(state, cursor.getLong(2))
                }
            }
        }
        result
    }

    suspend fun putAll(ids: Collection<Long>, state: Decision, decidedAt: Long): Unit =
        withContext(dispatcher) {
            if (ids.isNotEmpty()) {
                val db = writableDatabase
                db.beginTransaction()
                try {
                    val values = ContentValues()
                    for (id in ids) {
                        values.clear()
                        values.put("media_id", id)
                        values.put("state", state.name)
                        values.put("decided_at", decidedAt)
                        db.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE)
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
            Unit
        }

    suspend fun removeAll(ids: Collection<Long>): Unit = withContext(dispatcher) {
        if (ids.isNotEmpty()) {
            val db = writableDatabase
            db.beginTransaction()
            try {
                for (id in ids) {
                    db.delete(TABLE, "media_id = ?", arrayOf(id.toString()))
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        Unit
    }

    suspend fun clear(): Unit = withContext(dispatcher) {
        writableDatabase.delete(TABLE, null, null)
        Unit
    }

    private companion object {
        const val DB_NAME = "fotoflip.db"
        const val DB_VERSION = 1
        const val TABLE = "decisions"
    }
}
