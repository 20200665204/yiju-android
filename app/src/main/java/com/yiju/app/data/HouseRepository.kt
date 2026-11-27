package com.yiju.app.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HouseRepository private constructor(context: Context) {

    private val db = YiJuDatabase.getInstance(context)
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _houses = MutableStateFlow<List<HouseRecord>>(emptyList())
    val houses: StateFlow<List<HouseRecord>> = _houses.asStateFlow()

    private val _customQuestions = MutableStateFlow<List<PitfallQuestion>>(emptyList())
    val customQuestions: StateFlow<List<PitfallQuestion>> = _customQuestions.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        repoScope.launch {
            _houses.value = db.getAllHouses()
            _customQuestions.value = db.getCustomQuestions()
        }
    }

    suspend fun getHouseById(houseId: Long): HouseRecord? = withContext(Dispatchers.IO) {
        db.getHouseById(houseId)
    }

    suspend fun saveHouse(record: HouseRecord): Long = withContext(Dispatchers.IO) {
        val id = db.upsertHouse(record)
        _houses.value = db.getAllHouses()
        id
    }

    suspend fun mergeHousesIntoLandlordGroup(houseIds: List<Long>, info: SharedLandlordInfo) =
        withContext(Dispatchers.IO) {
            db.mergeHousesIntoLandlordGroup(houseIds, info)
            _houses.value = db.getAllHouses()
        }

    suspend fun updateLandlordGroupInfo(info: SharedLandlordInfo) = withContext(Dispatchers.IO) {
        db.updateLandlordGroupInfo(info)
        _houses.value = db.getAllHouses()
    }

    suspend fun removeHouseFromLandlordGroup(houseId: Long) = withContext(Dispatchers.IO) {
        db.removeHouseFromLandlordGroup(houseId)
        _houses.value = db.getAllHouses()
    }

    suspend fun dissolveLandlordGroup(groupId: String) = withContext(Dispatchers.IO) {
        db.dissolveLandlordGroup(groupId)
        _houses.value = db.getAllHouses()
    }

    suspend fun replaceHousePhotos(houseId: Long, updatedPhotos: List<HousePhoto>) =
        withContext(Dispatchers.IO) {
            db.replaceHousePhotos(houseId, updatedPhotos)
            _houses.value = db.getAllHouses()
        }

    suspend fun updateRatingsQuickly(
        houseId: Long,
        firstRating: FirstRating,
        secondRating: SecondRating,
        discussNote: String,
        finalRating: FinalRating,
        finalBargainPrice: Int?,
        finalBargainTerms: String
    ) = withContext(Dispatchers.IO) {
        db.updateRatingsQuickly(
            houseId = houseId,
            firstRating = firstRating,
            secondRating = secondRating,
            discussNote = discussNote,
            finalRating = finalRating,
            finalBargainPrice = finalBargainPrice,
            finalBargainTerms = finalBargainTerms
        )
        _houses.value = db.getAllHouses()
    }

    suspend fun renameAudio(audioId: Long, newTitle: String) = withContext(Dispatchers.IO) {
        db.updateAudioTitle(audioId, newTitle)
        _houses.value = db.getAllHouses()
    }

    suspend fun deleteHouse(houseId: Long) = withContext(Dispatchers.IO) {
        db.deleteHouse(houseId)
        _houses.value = db.getAllHouses()
    }

    suspend fun addCustomQuestion(zone: QuestionZone, question: String, subTip: String) =
        withContext(Dispatchers.IO) {
            db.addCustomQuestion(zone, question, subTip)
            _customQuestions.value = db.getCustomQuestions()
        }

    suspend fun deleteCustomQuestion(questionId: String) = withContext(Dispatchers.IO) {
        db.deleteCustomQuestion(questionId)
        _customQuestions.value = db.getCustomQuestions()
    }

    companion object {
        @Volatile
        private var INSTANCE: HouseRepository? = null

        fun getInstance(context: Context): HouseRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: HouseRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
