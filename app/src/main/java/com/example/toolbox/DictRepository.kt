package com.example.toolbox

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class DictRepository(private val dbFile: File) {

    fun handleWebRequest(tag: String, req: JSONObject): String {
        return when (tag) {
            "dict-en" -> handleDictEnReq(req)
            else -> handleDictCnReq(req)
        }
    }

    private fun <T> withDb(block: (SQLiteDatabase) -> T): T {
        val db = SQLiteDatabase.openDatabase(
            dbFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )
        try {
            return block(db)
        } finally {
            db.close()
        }
    }

    private fun addPercentSign(keyword: String?): String {
        if (keyword.isNullOrEmpty()) {
            return "%"
        }
        val sb = StringBuilder("%")
        for (c in keyword) {
            sb.append(c)
            sb.append('%')
        }
        return sb.toString()
    }

    private fun addOneRow(cursor: Cursor, rows: JSONArray): JSONObject {
        val row = JSONObject()
        for (i in 0 until cursor.columnCount) {
            val name = cursor.getColumnName(i)
            val value: Any = when (cursor.getType(i)) {
                Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i)
                Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(i)
                Cursor.FIELD_TYPE_STRING -> cursor.getString(i)
                Cursor.FIELD_TYPE_BLOB -> Base64.encodeToString(
                    cursor.getBlob(i),
                    Base64.NO_WRAP
                )
                else -> cursor.getString(i)
            }
            row.put(name, value)
        }
        rows.put(row)
        return row
    }

    private fun handleDictEnReq(req: JSONObject): String {
        val rows = JSONArray()
        val keyword = req.optString("Keyword", "")
        val isChn = req.optBoolean("IsChn", false)
        val paramValue = addPercentSign(keyword)
        val searchColumn = if (isChn) "translation" else "word"

        val query =
            "SELECT word, phonetic, exchange, translation FROM en WHERE $searchColumn LIKE ?"

        withDb { db ->
            db.rawQuery(query, arrayOf(paramValue)).use { cursor ->
                while (cursor.moveToNext()) {
                    addOneRow(cursor, rows)
                }
            }
        }

        return rows.toString()
    }

    private fun handleDictCnReq(req: JSONObject): String {
        val rows = JSONArray()
        val keyword = req.optString("Keyword", "")
        val paramValue = addPercentSign(keyword)

        withDb { db ->
            if (req.optBoolean("Include-Word", false)) {
                val queryWord =
                    "SELECT word, oldword, pinyin, radicals, strokes, explanation FROM word " +
                        "WHERE INSTR(?, word) > 0 ORDER BY INSTR(?, word) ASC"

                db.rawQuery(queryWord, arrayOf(keyword, keyword)).use { cursor ->
                    while (cursor.moveToNext()) {
                        val row = addOneRow(cursor, rows)
                        row.put("table", "word")
                    }
                }
            }

            if (req.optBoolean("Include-Idiom", false)) {
                val queryIdiom =
                    "SELECT word, pinyin, derivation, explanation, example FROM idiom " +
                        "WHERE word LIKE ?"

                db.rawQuery(queryIdiom, arrayOf(paramValue)).use { cursor ->
                    while (cursor.moveToNext()) {
                        val row = addOneRow(cursor, rows)
                        row.put("table", "idiom")
                    }
                }
            }

            if (req.optBoolean("Include-Xhy", false)) {
                val queryXhy =
                    "SELECT riddle, answer FROM xiehouyu " +
                        "WHERE (riddle LIKE ? OR answer LIKE ?)"

                db.rawQuery(queryXhy, arrayOf(paramValue, paramValue)).use { cursor ->
                    while (cursor.moveToNext()) {
                        val row = addOneRow(cursor, rows)
                        row.put("table", "xhy")
                    }
                }
            }
        }

        return rows.toString()
    }
}