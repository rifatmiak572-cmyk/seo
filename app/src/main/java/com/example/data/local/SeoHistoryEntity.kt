package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "seo_history")
data class SeoHistoryEntity(
    @PrimaryKey val id: String,
    val videoTopic: String,
    val targetCountry: String,
    val videoLanguage: String,
    val videoType: String,
    val overallScore: Int,
    val modelUsed: String,
    val createdAtMillis: Long,
    val reportJson: String
)
