package com.example.data.repository

import com.example.data.database.Affirmation
import com.example.data.database.AffirmationDao
import kotlinx.coroutines.flow.Flow

class AffirmationRepository(private val affirmationDao: AffirmationDao) {
    val allAffirmations: Flow<List<Affirmation>> = affirmationDao.getAllAffirmations()
    val favoriteAffirmations: Flow<List<Affirmation>> = affirmationDao.getFavoriteAffirmations()

    suspend fun getAffirmationForDate(dateString: String): Affirmation? {
        return affirmationDao.getAffirmationForDate(dateString)
    }

    suspend fun insertAffirmation(affirmation: Affirmation): Long {
        return affirmationDao.insertAffirmation(affirmation)
    }

    suspend fun updateAffirmation(affirmation: Affirmation) {
        affirmationDao.updateAffirmation(affirmation)
    }

    suspend fun deleteAffirmation(id: Long) {
        affirmationDao.deleteAffirmation(id)
    }
}
