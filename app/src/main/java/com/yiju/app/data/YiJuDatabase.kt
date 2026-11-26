package com.yiju.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 「意居」本地离线 SQLite 数据库
 * 包含四张核心表：houses（房源主表）、house_photos（分部位照片表）、house_audios（现场录音存档表）、custom_questions（自定义必问表）
 */
class YiJuDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE houses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                address_detail TEXT NOT NULL DEFAULT '',
                gps_address TEXT NOT NULL DEFAULT '',
                wgs_lat REAL,
                wgs_lng REAL,
                gcj_lat REAL,
                gcj_lng REAL,
                monthly_rent INTEGER NOT NULL DEFAULT 0,
                rent_way TEXT NOT NULL DEFAULT '一室一厅',
                deposit_way TEXT NOT NULL DEFAULT '押一付一',
                water_price REAL,
                electric_price REAL,
                water_fixed_note TEXT NOT NULL DEFAULT '',
                management_fee INTEGER NOT NULL DEFAULT 0,
                internet_fee INTEGER NOT NULL DEFAULT 0,
                has_elevator INTEGER NOT NULL DEFAULT 1,
                floor_number INTEGER NOT NULL DEFAULT 3,
                landlord_phone TEXT NOT NULL DEFAULT '',
                landlord_wechat TEXT NOT NULL DEFAULT '',
                landlord_role TEXT NOT NULL DEFAULT '一手房东',
                first_rating TEXT NOT NULL DEFAULT 'BACKUP',
                second_rating TEXT NOT NULL DEFAULT 'PENDING',
                discuss_note TEXT NOT NULL DEFAULT '',
                final_rating TEXT NOT NULL DEFAULT 'NONE',
                final_bargain_price INTEGER,
                final_bargain_terms TEXT NOT NULL DEFAULT '',
                pros_cons_tags_json TEXT NOT NULL DEFAULT '[]',
                question_marks_json TEXT NOT NULL DEFAULT '{}',
                free_note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE house_photos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                house_id INTEGER NOT NULL,
                zone TEXT NOT NULL,
                file_path TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                FOREIGN KEY (house_id) REFERENCES houses(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_photos_house_id ON house_photos(house_id)")

        db.execSQL(
            """
            CREATE TABLE house_audios (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                house_id INTEGER NOT NULL,
                zone_label TEXT NOT NULL,
                title TEXT NOT NULL,
                file_path TEXT NOT NULL,
                duration_ms INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                FOREIGN KEY (house_id) REFERENCES houses(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_audios_house_id ON house_audios(house_id)")

        db.execSQL(
            """
            CREATE TABLE custom_questions (
                id TEXT PRIMARY KEY,
                zone TEXT NOT NULL,
                weight INTEGER NOT NULL DEFAULT 96,
                question TEXT NOT NULL,
                sub_tip TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // 预留平滑升级扩展点
    }

    fun getAllHouses(): List<HouseRecord> {
        val db = readableDatabase
        val photosByHouse = mutableMapOf<Long, MutableList<HousePhoto>>()
        db.rawQuery("SELECT * FROM house_photos ORDER BY created_at ASC, id ASC", null).use { c ->
            while (c.moveToNext()) {
                val photo = c.toHousePhoto()
                photosByHouse.getOrPut(photo.houseId) { mutableListOf() }.add(photo)
            }
        }

        val audiosByHouse = mutableMapOf<Long, MutableList<HouseAudio>>()
        db.rawQuery("SELECT * FROM house_audios ORDER BY created_at ASC, id ASC", null).use { c ->
            while (c.moveToNext()) {
                val audio = c.toHouseAudio()
                audiosByHouse.getOrPut(audio.houseId) { mutableListOf() }.add(audio)
            }
        }

        val houses = mutableListOf<HouseRecord>()
        db.rawQuery("SELECT * FROM houses ORDER BY created_at DESC, id DESC", null).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(c.getColumnIndexOrThrow("id"))
                houses.add(
                    c.toHouseRecord(
                        photos = photosByHouse[id] ?: emptyList(),
                        audios = audiosByHouse[id] ?: emptyList()
                    )
                )
            }
        }
        return houses
    }

    fun getHouseById(houseId: Long): HouseRecord? {
        val db = readableDatabase
        val photos = mutableListOf<HousePhoto>()
        db.rawQuery(
            "SELECT * FROM house_photos WHERE house_id = ? ORDER BY created_at ASC, id ASC",
            arrayOf(houseId.toString())
        ).use { c ->
            while (c.moveToNext()) photos.add(c.toHousePhoto())
        }

        val audios = mutableListOf<HouseAudio>()
        db.rawQuery(
            "SELECT * FROM house_audios WHERE house_id = ? ORDER BY created_at ASC, id ASC",
            arrayOf(houseId.toString())
        ).use { c ->
            while (c.moveToNext()) audios.add(c.toHouseAudio())
        }

        db.rawQuery("SELECT * FROM houses WHERE id = ?", arrayOf(houseId.toString())).use { c ->
            if (c.moveToFirst()) {
                return c.toHouseRecord(photos = photos, audios = audios)
            }
        }
        return null
    }

    /**
     * 新增或编辑保存房源（含照片列表与录音列表同步，并自动清理被移除的孤儿媒体文件）
     */
    fun upsertHouse(record: HouseRecord): Long {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        var savedId = record.id

        // 先查出旧照片与旧录音文件路径，用于对比删除被用户移除的文件
        val oldPhotoPaths = mutableSetOf<String>()
        val oldAudioPaths = mutableSetOf<String>()
        if (savedId > 0L) {
            getHouseById(savedId)?.let { existing ->
                existing.photos.mapTo(oldPhotoPaths) { it.filePath }
                existing.audios.mapTo(oldAudioPaths) { it.filePath }
            }
        }

        db.beginTransaction()
        try {
            val cv = ContentValues().apply {
                put("address_detail", record.addressDetail)
                put("gps_address", record.gpsAddress)
                putNullableDouble("wgs_lat", record.wgsLat)
                putNullableDouble("wgs_lng", record.wgsLng)
                putNullableDouble("gcj_lat", record.gcjLat)
                putNullableDouble("gcj_lng", record.gcjLng)
                put("monthly_rent", record.monthlyRent)
                put("rent_way", record.rentWay)
                put("deposit_way", record.depositWay)
                putNullableDouble("water_price", record.waterPrice)
                putNullableDouble("electric_price", record.electricPrice)
                put("water_fixed_note", record.waterFixedNote)
                put("management_fee", record.managementFee)
                put("internet_fee", record.internetFee)
                put("has_elevator", if (record.hasElevator) 1 else 0)
                put("floor_number", record.floorNumber)
                put("landlord_phone", record.landlordPhone)
                put("landlord_wechat", record.landlordWechat)
                put("landlord_role", record.landlordRole)
                put("first_rating", record.firstRating.name)
                put("second_rating", record.secondRating.name)
                put("discuss_note", record.discussNote)
                put("final_rating", record.finalRating.name)
                if (record.finalBargainPrice != null && record.finalBargainPrice > 0) {
                    put("final_bargain_price", record.finalBargainPrice)
                } else {
                    putNull("final_bargain_price")
                }
                put("final_bargain_terms", record.finalBargainTerms)
                put("pros_cons_tags_json", encodeStringList(record.prosConsTags))
                put("question_marks_json", encodeQuestionMarks(record.questionMarks))
                put("free_note", record.freeNote)
                put("updated_at", now)
            }

            if (savedId <= 0L) {
                cv.put("created_at", record.createdAt.takeIf { it > 0 } ?: now)
                savedId = db.insertOrThrow("houses", null, cv)
            } else {
                db.update("houses", cv, "id = ?", arrayOf(savedId.toString()))
                db.delete("house_photos", "house_id = ?", arrayOf(savedId.toString()))
                db.delete("house_audios", "house_id = ?", arrayOf(savedId.toString()))
            }

            record.photos.forEach { photo ->
                val pcv = ContentValues().apply {
                    put("house_id", savedId)
                    put("zone", photo.zone.name)
                    put("file_path", photo.filePath)
                    put("created_at", photo.createdAt)
                }
                db.insertOrThrow("house_photos", null, pcv)
            }

            record.audios.forEach { audio ->
                val acv = ContentValues().apply {
                    put("house_id", savedId)
                    put("zone_label", audio.zoneLabel)
                    put("title", audio.title)
                    put("file_path", audio.filePath)
                    put("duration_ms", audio.durationMs)
                    put("created_at", audio.createdAt)
                }
                db.insertOrThrow("house_audios", null, acv)
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }

        // 事务成功后清理不再引用的磁盘文件
        val keptPhotoPaths = record.photos.map { it.filePath }.toSet()
        (oldPhotoPaths - keptPhotoPaths).forEach { safeDeleteFile(it) }

        val keptAudioPaths = record.audios.map { it.filePath }.toSet()
        (oldAudioPaths - keptAudioPaths).forEach { safeDeleteFile(it) }

        return savedId
    }

    /**
     * 详情页边商量边实时更新三阶评级与商议备注（无需进入完整编辑页）
     */
    fun updateRatingsQuickly(
        houseId: Long,
        firstRating: FirstRating,
        secondRating: SecondRating,
        discussNote: String,
        finalRating: FinalRating,
        finalBargainPrice: Int?,
        finalBargainTerms: String
    ) {
        val cv = ContentValues().apply {
            put("first_rating", firstRating.name)
            put("second_rating", secondRating.name)
            put("discuss_note", discussNote)
            put("final_rating", finalRating.name)
            if (finalBargainPrice != null && finalBargainPrice > 0) {
                put("final_bargain_price", finalBargainPrice)
            } else {
                putNull("final_bargain_price")
            }
            put("final_bargain_terms", finalBargainTerms)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.update("houses", cv, "id = ?", arrayOf(houseId.toString()))
    }

    /**
     * 修改某段现场录音的备注标题
     */
    fun updateAudioTitle(audioId: Long, newTitle: String) {
        val cv = ContentValues().apply {
            put("title", newTitle.trim())
        }
        writableDatabase.update("house_audios", cv, "id = ?", arrayOf(audioId.toString()))
    }

    /**
     * 删除整套房源，并清理其名下所有照片与录音文件
     */
    fun deleteHouse(houseId: Long) {
        val existing = getHouseById(houseId)
        writableDatabase.delete("houses", "id = ?", arrayOf(houseId.toString()))
        existing?.photos?.forEach { safeDeleteFile(it.filePath) }
        existing?.audios?.forEach { safeDeleteFile(it.filePath) }
    }

    // ==================== 自定义必问词库 ====================

    fun getCustomQuestions(): List<PitfallQuestion> {
        val list = mutableListOf<PitfallQuestion>()
        readableDatabase.rawQuery("SELECT * FROM custom_questions ORDER BY created_at DESC", null).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(c.getColumnIndexOrThrow("id"))
                val zone = QuestionZone.fromNameOrDefault(c.getString(c.getColumnIndexOrThrow("zone")))
                val weight = c.getInt(c.getColumnIndexOrThrow("weight"))
                val q = c.getString(c.getColumnIndexOrThrow("question"))
                val tip = c.getString(c.getColumnIndexOrThrow("sub_tip"))
                list.add(
                    PitfallQuestion(
                        id = id,
                        zone = zone,
                        weight = weight,
                        badge = "⭐ 我的专属必问",
                        question = q,
                        subTip = tip.ifBlank { "自定义重点关注项" },
                        isCustom = true
                    )
                )
            }
        }
        return list
    }

    fun addCustomQuestion(zone: QuestionZone, question: String, subTip: String) {
        val id = "custom_${System.currentTimeMillis()}"
        val cv = ContentValues().apply {
            put("id", id)
            put("zone", zone.name)
            put("weight", 98) // 用户自定义问题默认排在最前提醒
            put("question", question.trim())
            put("sub_tip", subTip.trim())
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("custom_questions", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteCustomQuestion(questionId: String) {
        writableDatabase.delete("custom_questions", "id = ?", arrayOf(questionId))
    }

    // ==================== 内部序列化辅助 ====================

    private fun ContentValues.putNullableDouble(key: String, value: Double?) {
        if (value != null) put(key, value) else putNull(key)
    }

    private fun Cursor.getNullableDouble(colName: String): Double? {
        val idx = getColumnIndexOrThrow(colName)
        return if (isNull(idx)) null else getDouble(idx)
    }

    private fun Cursor.getNullableInt(colName: String): Int? {
        val idx = getColumnIndexOrThrow(colName)
        return if (isNull(idx)) null else getInt(idx)
    }

    private fun Cursor.toHousePhoto(): HousePhoto = HousePhoto(
        id = getLong(getColumnIndexOrThrow("id")),
        houseId = getLong(getColumnIndexOrThrow("house_id")),
        zone = PhotoZone.fromNameOrDefault(getString(getColumnIndexOrThrow("zone"))),
        filePath = getString(getColumnIndexOrThrow("file_path")),
        createdAt = getLong(getColumnIndexOrThrow("created_at"))
    )

    private fun Cursor.toHouseAudio(): HouseAudio = HouseAudio(
        id = getLong(getColumnIndexOrThrow("id")),
        houseId = getLong(getColumnIndexOrThrow("house_id")),
        zoneLabel = getString(getColumnIndexOrThrow("zone_label")),
        title = getString(getColumnIndexOrThrow("title")),
        filePath = getString(getColumnIndexOrThrow("file_path")),
        durationMs = getLong(getColumnIndexOrThrow("duration_ms")),
        createdAt = getLong(getColumnIndexOrThrow("created_at"))
    )

    private fun Cursor.toHouseRecord(
        photos: List<HousePhoto>,
        audios: List<HouseAudio>
    ): HouseRecord = HouseRecord(
        id = getLong(getColumnIndexOrThrow("id")),
        addressDetail = getString(getColumnIndexOrThrow("address_detail")),
        gpsAddress = getString(getColumnIndexOrThrow("gps_address")),
        wgsLat = getNullableDouble("wgs_lat"),
        wgsLng = getNullableDouble("wgs_lng"),
        gcjLat = getNullableDouble("gcj_lat"),
        gcjLng = getNullableDouble("gcj_lng"),
        monthlyRent = getInt(getColumnIndexOrThrow("monthly_rent")),
        rentWay = getString(getColumnIndexOrThrow("rent_way")),
        depositWay = getString(getColumnIndexOrThrow("deposit_way")),
        waterPrice = getNullableDouble("water_price"),
        electricPrice = getNullableDouble("electric_price"),
        waterFixedNote = getString(getColumnIndexOrThrow("water_fixed_note")),
        managementFee = getInt(getColumnIndexOrThrow("management_fee")),
        internetFee = getInt(getColumnIndexOrThrow("internet_fee")),
        hasElevator = getInt(getColumnIndexOrThrow("has_elevator")) == 1,
        floorNumber = getInt(getColumnIndexOrThrow("floor_number")),
        landlordPhone = getString(getColumnIndexOrThrow("landlord_phone")),
        landlordWechat = getString(getColumnIndexOrThrow("landlord_wechat")),
        landlordRole = getString(getColumnIndexOrThrow("landlord_role")),
        firstRating = FirstRating.fromNameOrDefault(getString(getColumnIndexOrThrow("first_rating"))),
        secondRating = SecondRating.fromNameOrDefault(getString(getColumnIndexOrThrow("second_rating"))),
        discussNote = getString(getColumnIndexOrThrow("discuss_note")),
        finalRating = FinalRating.fromNameOrDefault(getString(getColumnIndexOrThrow("final_rating"))),
        finalBargainPrice = getNullableInt("final_bargain_price"),
        finalBargainTerms = getString(getColumnIndexOrThrow("final_bargain_terms")),
        prosConsTags = decodeStringList(getString(getColumnIndexOrThrow("pros_cons_tags_json"))),
        questionMarks = decodeQuestionMarks(getString(getColumnIndexOrThrow("question_marks_json"))),
        freeNote = getString(getColumnIndexOrThrow("free_note")),
        photos = photos,
        audios = audios,
        createdAt = getLong(getColumnIndexOrThrow("created_at")),
        updatedAt = getLong(getColumnIndexOrThrow("updated_at"))
    )

    private fun encodeStringList(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeStringList(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeQuestionMarks(marks: Map<String, QuestionMarkState>): String {
        val obj = JSONObject()
        marks.forEach { (k, v) ->
            if (v != QuestionMarkState.UNASKED) {
                obj.put(k, v.name)
            }
        }
        return obj.toString()
    }

    private fun decodeQuestionMarks(json: String): Map<String, QuestionMarkState> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val result = mutableMapOf<String, QuestionMarkState>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                result[k] = QuestionMarkState.fromNameOrDefault(obj.optString(k))
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun safeDeleteFile(path: String) {
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    companion object {
        private const val DB_NAME = "yiju_houses.db"
        private const val DB_VERSION = 1

        @Volatile
        private var INSTANCE: YiJuDatabase? = null

        fun getInstance(context: Context): YiJuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: YiJuDatabase(context).also { INSTANCE = it }
            }
        }
    }
}
