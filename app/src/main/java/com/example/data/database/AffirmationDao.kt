package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AffirmationDao {
    @Query("SELECT * FROM affirmations ORDER BY dateString DESC, id DESC")
    fun getAllAffirmations(): Flow<List<Affirmation>>

    @Query("SELECT * FROM affirmations WHERE isFavorite = 1 ORDER BY dateString DESC, id DESC")
    fun getFavoriteAffirmations(): Flow<List<Affirmation>>

    @Query("SELECT * FROM affirmations WHERE dateString = :dateLimit ORDER BY id DESC LIMIT 1")
    suspend fun getAffirmationForDate(dateLimit: String): Affirmation?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAffirmation(affirmation: Affirmation): Long

    @Update
    suspend fun updateAffirmation(affirmation: Affirmation)

    @Query("DELETE FROM affirmations WHERE id = :id")
    suspend fun deleteAffirmation(id: Long)
}
