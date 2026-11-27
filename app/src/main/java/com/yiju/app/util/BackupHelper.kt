package com.yiju.app.util

import android.content.Context
import android.net.Uri
import com.yiju.app.data.FinalRating
import com.yiju.app.data.FirstRating
import com.yiju.app.data.HouseAudio
import com.yiju.app.data.HousePhoto
import com.yiju.app.data.HouseRecord
import com.yiju.app.data.HouseRepository
import com.yiju.app.data.PhotoZone
import com.yiju.app.data.QuestionMarkState
import com.yiju.app.data.SecondRating
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * 全量离线数据备份与恢复工具（将房源数据 + 所有照片 + 所有录音打包为单一 .zip 文件，换机或备份零丢失）
 */
object BackupHelper {

    suspend fun exportBackupZip(
        context: Context,
        houses: List<HouseRecord>,
        destUri: Uri
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val outStream = context.contentResolver.openOutputStream(destUri)
                ?: error("无法写入目标备份文件")

            ZipOutputStream(BufferedOutputStream(outStream)).use { zos ->
                val housesArr = JSONArray()
                val addedEntries = mutableSetOf<String>()

                houses.forEach { h ->
                    val hObj = JSONObject().apply {
                        put("addressDetail", h.addressDetail)
                        put("gpsAddress", h.gpsAddress)
                        if (h.wgsLat != null) put("wgsLat", h.wgsLat)
                        if (h.wgsLng != null) put("wgsLng", h.wgsLng)
                        if (h.gcjLat != null) put("gcjLat", h.gcjLat)
                        if (h.gcjLng != null) put("gcjLng", h.gcjLng)
                        put("monthlyRent", h.monthlyRent)
                        put("rentWay", h.rentWay)
                        put("depositWay", h.depositWay)
                        if (h.waterPrice != null) put("waterPrice", h.waterPrice)
                        if (h.electricPrice != null) put("electricPrice", h.electricPrice)
                        put("waterFixedNote", h.waterFixedNote)
                        put("managementFee", h.managementFee)
                        put("internetFee", h.internetFee)
                        put("hasElevator", h.hasElevator)
                        put("floorNumber", h.floorNumber)
                        put("landlordPhone", h.landlordPhone)
                        put("landlordWechat", h.landlordWechat)
                        put("landlordRole", h.landlordRole)
                        put("landlordGroupId", h.landlordGroupId)
                        put("landlordGroupName", h.landlordGroupName)
                        put("firstRating", h.firstRating.name)
                        put("secondRating", h.secondRating.name)
                        put("discussNote", h.discussNote)
                        put("finalRating", h.finalRating.name)
                        if (h.finalBargainPrice != null) put("finalBargainPrice", h.finalBargainPrice)
                        put("finalBargainTerms", h.finalBargainTerms)
                        put("freeNote", h.freeNote)
                        put("createdAt", h.createdAt)

                        val marksObj = JSONObject()
                        h.questionMarks.forEach { (k, v) -> marksObj.put(k, v.name) }
                        put("questionMarks", marksObj)

                        val pArr = JSONArray()
                        h.photos.forEachIndexed { idx, p ->
                            val f = File(p.filePath)
                            if (f.exists()) {
                                val entryName = "photos/${f.name}"
                                if (addedEntries.add(entryName)) {
                                    zos.putNextEntry(ZipEntry(entryName))
                                    FileInputStream(f).use { fis -> fis.copyTo(zos) }
                                    zos.closeEntry()
                                }
                                pArr.put(JSONObject().apply {
                                    put("entry", entryName)
                                    put("zone", p.zone.name)
                                    put("caption", p.caption)
                                    put("sortOrder", idx)
                                    put("createdAt", p.createdAt)
                                })
                            }
                        }
                        put("photos", pArr)

                        val aArr = JSONArray()
                        h.audios.forEach { a ->
                            val f = File(a.filePath)
                            if (f.exists()) {
                                val entryName = "audios/${f.name}"
                                if (addedEntries.add(entryName)) {
                                    zos.putNextEntry(ZipEntry(entryName))
                                    FileInputStream(f).use { fis -> fis.copyTo(zos) }
                                    zos.closeEntry()
                                }
                                aArr.put(JSONObject().apply {
                                    put("entry", entryName)
                                    put("zoneLabel", a.zoneLabel)
                                    put("title", a.title)
                                    put("durationMs", a.durationMs)
                                    put("createdAt", a.createdAt)
                                })
                            }
                        }
                        put("audios", aArr)
                    }
                    housesArr.put(hObj)
                }

                val root = JSONObject().apply {
                    put("backupVersion", 1)
                    put("exportedAt", System.currentTimeMillis())
                    put("houses", housesArr)
                }
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write(root.toString().toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            houses.size
        }
    }

    suspend fun importBackupZip(
        context: Context,
        sourceUri: Uri,
        repository: HouseRepository
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val inStream = context.contentResolver.openInputStream(sourceUri)
                ?: error("无法读取备份文件")

            val photosDir = File(context.filesDir, "house_photos").apply { mkdirs() }
            val audiosDir = File(context.filesDir, "house_audios").apply { mkdirs() }
            val entryPathMap = mutableMapOf<String, String>()
            var manifestJson = ""

            ZipInputStream(BufferedInputStream(inStream)).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory && !name.contains("..")) {
                        when {
                            name == "manifest.json" -> {
                                manifestJson = zis.readBytes().toString(Charsets.UTF_8)
                            }
                            name.startsWith("photos/") -> {
                                val target = File(
                                    photosDir,
                                    "imp_${UUID.randomUUID().toString().take(6)}_${File(name).name}"
                                )
                                FileOutputStream(target).use { fos -> zis.copyTo(fos) }
                                entryPathMap[name] = target.absolutePath
                            }
                            name.startsWith("audios/") -> {
                                val target = File(
                                    audiosDir,
                                    "imp_${UUID.randomUUID().toString().take(6)}_${File(name).name}"
                                )
                                FileOutputStream(target).use { fos -> zis.copyTo(fos) }
                                entryPathMap[name] = target.absolutePath
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            if (manifestJson.isBlank()) error("不是有效的意居备份文件")
            val root = JSONObject(manifestJson)
            val arr = root.getJSONArray("houses")
            var importedCount = 0

            for (i in 0 until arr.length()) {
                val h = arr.getJSONObject(i)
                val photos = buildList {
                    val pArr = h.optJSONArray("photos") ?: JSONArray()
                    for (j in 0 until pArr.length()) {
                        val p = pArr.getJSONObject(j)
                        val mappedPath = entryPathMap[p.optString("entry")] ?: continue
                        add(
                            HousePhoto(
                                zone = PhotoZone.fromNameOrDefault(p.optString("zone")),
                                filePath = mappedPath,
                                caption = p.optString("caption"),
                                sortOrder = p.optInt("sortOrder", j),
                                createdAt = p.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
                val audios = buildList {
                    val aArr = h.optJSONArray("audios") ?: JSONArray()
                    for (j in 0 until aArr.length()) {
                        val a = aArr.getJSONObject(j)
                        val mappedPath = entryPathMap[a.optString("entry")] ?: continue
                        add(
                            HouseAudio(
                                zoneLabel = a.optString("zoneLabel", "看房录音"),
                                title = a.optString("title", "看房录音"),
                                filePath = mappedPath,
                                durationMs = a.optLong("durationMs", 1000L),
                                createdAt = a.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }

                val marks = mutableMapOf<String, QuestionMarkState>()
                h.optJSONObject("questionMarks")?.let { mObj ->
                    val keys = mObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        marks[k] = QuestionMarkState.fromNameOrDefault(mObj.optString(k))
                    }
                }

                val record = HouseRecord(
                    addressDetail = h.optString("addressDetail"),
                    gpsAddress = h.optString("gpsAddress"),
                    wgsLat = if (h.has("wgsLat")) h.optDouble("wgsLat") else null,
                    wgsLng = if (h.has("wgsLng")) h.optDouble("wgsLng") else null,
                    gcjLat = if (h.has("gcjLat")) h.optDouble("gcjLat") else null,
                    gcjLng = if (h.has("gcjLng")) h.optDouble("gcjLng") else null,
                    monthlyRent = h.optInt("monthlyRent", 0),
                    rentWay = h.optString("rentWay", "一室一厅"),
                    depositWay = h.optString("depositWay", "押一付一"),
                    waterPrice = if (h.has("waterPrice")) h.optDouble("waterPrice") else null,
                    electricPrice = if (h.has("electricPrice")) h.optDouble("electricPrice") else null,
                    waterFixedNote = h.optString("waterFixedNote"),
                    managementFee = h.optInt("managementFee", 0),
                    internetFee = h.optInt("internetFee", 0),
                    hasElevator = h.optBoolean("hasElevator", true),
                    floorNumber = h.optInt("floorNumber", 3),
                    landlordPhone = h.optString("landlordPhone"),
                    landlordWechat = h.optString("landlordWechat"),
                    landlordRole = h.optString("landlordRole", "房东直租"),
                    landlordGroupId = h.optString("landlordGroupId"),
                    landlordGroupName = h.optString("landlordGroupName"),
                    firstRating = FirstRating.fromNameOrDefault(h.optString("firstRating")),
                    secondRating = SecondRating.fromNameOrDefault(h.optString("secondRating")),
                    discussNote = h.optString("discussNote"),
                    finalRating = FinalRating.fromNameOrDefault(h.optString("finalRating")),
                    finalBargainPrice = if (h.has("finalBargainPrice")) h.optInt("finalBargainPrice") else null,
                    finalBargainTerms = h.optString("finalBargainTerms"),
                    questionMarks = marks,
                    freeNote = h.optString("freeNote"),
                    photos = photos,
                    audios = audios,
                    createdAt = h.optLong("createdAt", System.currentTimeMillis())
                )
                repository.saveHouse(record)
                importedCount++
            }
            importedCount
        }
    }
}
