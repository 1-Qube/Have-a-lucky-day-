package com.example.data.utils

import com.example.data.database.Affirmation

object AffirmationTemplates {
    val affirmations = listOf(
        "I am capable of achieving greatness and handling whatever today brings.",
        "Today is a fresh beginning, and I welcome all the peace and joy it has to offer.",
        "My potential is limitless, and I choose to focus on progress, not perfection.",
        "I attract positivity, abundance, and warm-hearted connections today.",
        "I am gentle with myself and trust the natural timing of my life.",
        "Every challenge today is a hidden stepping stone toward my resilience.",
        "I deserve safe spaces, beautiful dreams, and unhurried laughter.",
        "Today, I choose to believe in my capabilities and celebrate my unique journey.",
        "I radiate light, kindness, and self-compassion to everyone I meet.",
        "My heart is open to inspiration, serendipity, and gentle breakthroughs."
    )

    val colors = listOf("Sunflower Golden", "Peach Glow", "Azure Sky", "Amber Sunrise", "Emerald Fortune", "Soft Lavender", "Cherry Blossom Pink", "Ocean Teal")
    val hours = listOf("07:30 AM", "08:15 AM", "09:00 AM", "09:45 AM", "10:15 AM", "11:00 AM")
    val wishes = listOf(
        "May today surprise you with a quiet moment of absolute peace and golden luck.",
        "May your morning launch path clear gracefully, bringing unexpected positive smiles.",
        "Wishing you a sunny morning! Trust that things are aligning behind the scenes.",
        "May every small plan today thrive under a protective blanket of simple good luck.",
        "May your heart remain warm, and may you recognize the small daily miracles today.",
        "Step forward in courage today; prosperity and comforting conversations await you."
    )

    fun getRandomAffirmation(dateString: String): Affirmation {
        val hash = dateString.hashCode()
        val affIdx = kotlin.math.abs(hash) % affirmations.size
        val colIdx = kotlin.math.abs(hash + 1) % colors.size
        val hrIdx = kotlin.math.abs(hash + 2) % hours.size
        val wishIdx = kotlin.math.abs(hash + 3) % wishes.size
        val luckP = 60 + (kotlin.math.abs(hash + 4) % 41) // 60 to 100% luck!
        val luckyNum = 1 + (kotlin.math.abs(hash + 5) % 9)

        return Affirmation(
            text = affirmations[affIdx],
            dateString = dateString,
            luckPercent = luckP,
            luckyColor = colors[colIdx],
            luckyNumber = luckyNum,
            luckyHour = hours[hrIdx],
            luckyWish = wishes[wishIdx]
        )
    }
}
