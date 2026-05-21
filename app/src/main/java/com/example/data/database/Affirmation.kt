package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "affirmations")
data class Affirmation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val dateString: String, // e.g., "2026-05-21"
    val isFavorite: Boolean = false,
    val luckPercent: Int = 77,
    val luckyColor: String = "Radiant Gold",
    val luckyNumber: Int = 7,
    val luckyHour: String = "08:15 AM",
    val luckyWish: String = "May your steps today be light and your heart full of joy."
)
