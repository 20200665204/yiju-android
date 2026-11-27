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
 * DB_VERSION = 2：严格使用幂等 ALTER TABLE ADD COLUMN 平滑升级，100% 保留 v1.0 / v2.0 用户已有数据！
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
                landlord_role TEXT NOT NULL DEFAULT '房东直租',
                landlord_group_id TEXT NOT NULL DEFAULT '',
                landlord_group_name TEXT NOT NULL DEFAULT '',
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
                caption TEXT NOT NULL DEFAULT '',
                sort_order INTEGER NOT NULL DEFAULT 0,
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
        // 无损平滑增量迁移：严禁删除任何旧表或旧行！
        if (oldVersion < 2) {
            addColumnIfMissing(db, "houses", "landlord_group_id", "TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "houses", "landlord_group_name", "TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "house_photos", "caption", "TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "house_photos", "sort_order", "INTEGER NOT NULL DEFAULT 0")
        }
    }

    private fun addColumnIfMissing(db: SQLiteDatabase, table: String, column: String, definition: String) {
        val exists = db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            val nameIdx = c.getColumnIndex("name")
            var found = false
            while (c.moveToNext()) {
                if (nameIdx >= 0 && c.getString(nameIdx).equals(column, ignoreCase = true)) {
                    found = true
                    break
                }
            }
            found
        }
        if (!exists) {
            db.execSQL("ALTER TABLE $table ADD COLUMN $column $definition")
        }
    }

    fun getAllHouses(): List<HouseRecord> {
        val db = readableDatabase
        val photosByHouse = mutableMapOf<Long, MutableList<HousePhoto>>()
        db.rawQuery("SELECT * FROM house_photos ORDER BY sort_order ASC, created_at ASC, id ASC", null).use { c ->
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
            "SELECT * FROM house_photos WHERE house_id = ? ORDER BY sort_order ASC, created_at ASC, id ASC",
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

    fun upsertHouse(record: HouseRecord): Long {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        var savedId = record.id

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
                put("landlord_group_id", record.landlordGroupId)
                put("landlord_group_name", record.landlordGroupName)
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

            record.photos.forEachIndexed { idx, photo ->
                val pcv = ContentValues().apply {
                    put("house_id", savedId)
                    put("zone", photo.zone.name)
                    put("file_path", photo.filePath)
                    put("caption", photo.caption)
                    put("sort_order", idx)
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

            // 如果这套房已属于某个同房东汇总组，且水电或联系方式有效，同步给同组其他房源保持一致
            if (record.landlordGroupId.isNotBlank()) {
                val syncCv = ContentValues().apply {
                    put("landlord_group_name", record.landlordGroupName)
                    putNullableDouble("electric_price", record.electricPrice)
                    putNullableDouble("water_price", record.waterPrice)
                    put("water_fixed_note", record.waterFixedNote)
                    put("management_fee", record.managementFee)
                    put("deposit_way", record.depositWay)
                    if (record.landlordPhone.isNotBlank()) put("landlord_phone", record.landlordPhone)
                    if (record.landlordWechat.isNotBlank()) put("landlord_wechat", record.landlordWechat)
                    put("updated_at", now)
                }
                db.update("houses", syncCv, "landlord_group_id = ? AND id != ?", arrayOf(record.landlordGroupId, savedId.toString()))
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }

        val keptPhotoPaths = record.photos.map { it.filePath }.toSet()
        (oldPhotoPaths - keptPhotoPaths).forEach { safeDeleteFile(it) }

        val keptAudioPaths = record.audios.map { it.filePath }.toSet()
        (oldAudioPaths - keptAudioPaths).forEach { safeDeleteFile(it) }

        return savedId
    }

    /**
     * 将勾选的多套房源合并为「同一房东汇总组」，并一键统一水电单价、杂费与电话
     */
    fun mergeHousesIntoLandlordGroup(houseIds: List<Long>, info: SharedLandlordInfo) {
        if (houseIds.isEmpty()) return
        val db = writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            val cv = ContentValues().apply {
                put("landlord_group_id", info.groupId)
                put("landlord_group_name", info.groupName.trim())
                putNullableDouble("electric_price", info.electricPrice)
                putNullableDouble("water_price", info.waterPrice)
                put("water_fixed_note", info.waterFixedNote.trim())
                put("management_fee", info.managementFee)
                put("internet_fee", 0)
                if (info.depositWay.isNotBlank()) put("deposit_way", info.depositWay)
                put("landlord_phone", info.landlordPhone.trim())
                put("landlord_wechat", info.landlordWechat.trim())
                put("updated_at", now)
            }
            houseIds.forEach { id ->
                db.update("houses", cv, "id = ?", arrayOf(id.toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * 更新某个同房东汇总组的共享水电与联系信息
     */
    fun updateLandlordGroupInfo(info: SharedLandlordInfo) {
        if (info.groupId.isBlank()) return
        val cv = ContentValues().apply {
            put("landlord_group_name", info.groupName.trim())
            putNullableDouble("electric_price", info.electricPrice)
            putNullableDouble("water_price", info.waterPrice)
            put("water_fixed_note", info.waterFixedNote.trim())
            put("management_fee", info.managementFee)
            put("internet_fee", 0)
            if (info.depositWay.isNotBlank()) put("deposit_way", info.depositWay)
            put("landlord_phone", info.landlordPhone.trim())
            put("landlord_wechat", info.landlordWechat.trim())
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.update("houses", cv, "landlord_group_id = ?", arrayOf(info.groupId))
    }

    /**
     * 单套移出同房东组（防点错纠错：恢复为普通独立房源，照片水电全保留）
     */
    fun removeHouseFromLandlordGroup(houseId: Long) {
        val db = writableDatabase
        val target = getHouseById(houseId) ?: return
        val oldGroupId = target.landlordGroupId
        val cv = ContentValues().apply {
            put("landlord_group_id", "")
            put("landlord_group_name", "")
            put("updated_at", System.currentTimeMillis())
        }
        db.update("houses", cv, "id = ?", arrayOf(houseId.toString()))

        // 如果原组移出后只剩不到 2 套房，可保留或自动解绑孤单的最后 1 套，让列表更干净
        if (oldGroupId.isNotBlank()) {
            val remainCount = db.rawQuery(
                "SELECT COUNT(*) FROM houses WHERE landlord_group_id = ?",
                arrayOf(oldGroupId)
            ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
            if (remainCount <= 1) {
                dissolveLandlordGroup(oldGroupId)
            }
        }
    }

    /**
     * 整组拆散：将该房东组下所有房源全部恢复为独立房源卡片
     */
    fun dissolveLandlordGroup(groupId: String) {
        if (groupId.isBlank()) return
        val cv = ContentValues().apply {
            put("landlord_group_id", "")
            put("landlord_group_name", "")
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.update("houses", cv, "landlord_group_id = ?", arrayOf(groupId))
    }

    /**
     * 详情页直接对照片列表进行增删、设封面重排或改单图备注
     */
    fun replaceHousePhotos(houseId: Long, updatedPhotos: List<HousePhoto>) {
        val existing = getHouseById(houseId) ?: return
        val oldPaths = existing.photos.map { it.filePath }.toSet()
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("house_photos", "house_id = ?", arrayOf(houseId.toString()))
            updatedPhotos.forEachIndexed { idx, p ->
                val pcv = ContentValues().apply {
                    put("house_id", houseId)
                    put("zone", p.zone.name)
                    put("file_path", p.filePath)
                    put("caption", p.caption)
                    put("sort_order", idx)
                    put("created_at", p.createdAt)
                }
                db.insertOrThrow("house_photos", null, pcv)
            }
            val hcv = ContentValues().apply { put("updated_at", System.currentTimeMillis()) }
            db.update("houses", hcv, "id = ?", arrayOf(houseId.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        val newPaths = updatedPhotos.map { it.filePath }.toSet()
        (oldPaths - newPaths).forEach { safeDeleteFile(it) }
    }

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

    fun updateAudioTitle(audioId: Long, newTitle: String) {
        val cv = ContentValues().apply { put("title", newTitle.trim()) }
        writableDatabase.update("house_audios", cv, "id = ?", arrayOf(audioId.toString()))
    }

    fun deleteHouse(houseId: Long) {
        val existing = getHouseById(houseId)
        val groupId = existing?.landlordGroupId.orEmpty()
        writableDatabase.delete("houses", "id = ?", arrayOf(houseId.toString()))
        existing?.photos?.forEach { safeDeleteFile(it.filePath) }
        existing?.audios?.forEach { safeDeleteFile(it.filePath) }
        if (groupId.isNotBlank()) {
            val remain = readableDatabase.rawQuery(
                "SELECT COUNT(*) FROM houses WHERE landlord_group_id = ?",
                arrayOf(groupId)
            ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
            if (remain <= 1) dissolveLandlordGroup(groupId)
        }
    }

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
                        badge = "⭐ 我的自定必问",
                        question = q,
                        subTip = tip,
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
            put("weight", 100)
            put("question", question.trim())
            put("sub_tip", subTip.trim())
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("custom_questions", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteCustomQuestion(questionId: String) {
        writableDatabase.delete("custom_questions", "id = ?", arrayOf(questionId))
    }

    private fun ContentValues.putNullableDouble(key: String, value: Double?) {
        if (value != null) put(key, value) else putNull(key)
    }

    private fun Cursor.getNullableDouble(colName: String): Double? {
        val idx = getColumnIndex(colName)
        return if (idx < 0 || isNull(idx)) null else getDouble(idx)
    }

    private fun Cursor.getNullableInt(colName: String): Int? {
        val idx = getColumnIndex(colName)
        return if (idx < 0 || isNull(idx)) null else getInt(idx)
    }

    private fun Cursor.getStringSafe(colName: String, defaultVal: String = ""): String {
        val idx = getColumnIndex(colName)
        return if (idx < 0 || isNull(idx)) defaultVal else getString(idx)
    }

    private fun Cursor.getIntSafe(colName: String, defaultVal: Int = 0): Int {
        val idx = getColumnIndex(colName)
        return if (idx < 0 || isNull(idx)) defaultVal else getInt(idx)
    }

    private fun Cursor.toHousePhoto(): HousePhoto = HousePhoto(
        id = getLong(getColumnIndexOrThrow("id")),
        houseId = getLong(getColumnIndexOrThrow("house_id")),
        zone = PhotoZone.fromNameOrDefault(getStringSafe("zone")),
        filePath = getString(getColumnIndexOrThrow("file_path")),
        caption = getStringSafe("caption", ""),
        sortOrder = getIntSafe("sort_order", 0),
        createdAt = getLong(getColumnIndexOrThrow("created_at"))
    )

    private fun Cursor.toHouseAudio(): HouseAudio = HouseAudio(
        id = getLong(getColumnIndexOrThrow("id")),
        houseId = getLong(getColumnIndexOrThrow("house_id")),
        zoneLabel = getStringSafe("zone_label"),
        title = getStringSafe("title"),
        filePath = getString(getColumnIndexOrThrow("file_path")),
        durationMs = getLong(getColumnIndexOrThrow("duration_ms")),
        createdAt = getLong(getColumnIndexOrThrow("created_at"))
    )

    private fun Cursor.toHouseRecord(
        photos: List<HousePhoto>,
        audios: List<HouseAudio>
    ): HouseRecord = HouseRecord(
        id = getLong(getColumnIndexOrThrow("id")),
        addressDetail = getStringSafe("address_detail"),
        gpsAddress = getStringSafe("gps_address"),
        wgsLat = getNullableDouble("wgs_lat"),
        wgsLng = getNullableDouble("wgs_lng"),
        gcjLat = getNullableDouble("gcj_lat"),
        gcjLng = getNullableDouble("gcj_lng"),
        monthlyRent = getIntSafe("monthly_rent", 0),
        rentWay = getStringSafe("rent_way", "一室一厅"),
        depositWay = getStringSafe("deposit_way", "押一付一"),
        waterPrice = getNullableDouble("water_price"),
        electricPrice = getNullableDouble("electric_price"),
        waterFixedNote = getStringSafe("water_fixed_note"),
        managementFee = getIntSafe("management_fee", 0),
        internetFee = getIntSafe("internet_fee", 0),
        hasElevator = getIntSafe("has_elevator", 1) == 1,
        floorNumber = getIntSafe("floor_number", 3),
        landlordPhone = getStringSafe("landlord_phone"),
        landlordWechat = getStringSafe("landlord_wechat"),
        landlordRole = getStringSafe("landlord_role", "房东直租"),
        landlordGroupId = getStringSafe("landlord_group_id", ""),
        landlordGroupName = getStringSafe("landlord_group_name", ""),
        firstRating = FirstRating.fromNameOrDefault(getStringSafe("first_rating", "BACKUP")),
        secondRating = SecondRating.fromNameOrDefault(getStringSafe("second_rating", "PENDING")),
        discussNote = getStringSafe("discuss_note"),
        finalRating = FinalRating.fromNameOrDefault(getStringSafe("final_rating", "NONE")),
        finalBargainPrice = getNullableInt("final_bargain_price"),
        finalBargainTerms = getStringSafe("final_bargain_terms"),
        prosConsTags = decodeStringList(getStringSafe("pros_cons_tags_json", "[]")),
        questionMarks = decodeQuestionMarks(getStringSafe("question_marks_json", "{}")),
        freeNote = getStringSafe("free_note"),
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
            if (v != QuestionMarkState.UNASKED) obj.put(k, v.name)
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
        private const val DB_VERSION = 2

        @Volatile
        private var INSTANCE: YiJuDatabase? = null

        fun getInstance(context: Context): YiJuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: YiJuDatabase(context).also { INSTANCE = it }
            }
        }
    }
}
