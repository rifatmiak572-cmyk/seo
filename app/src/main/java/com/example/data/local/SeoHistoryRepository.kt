package com.example.data.local

import com.example.data.model.SeoReport
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SeoHistoryRepository(private val dao: SeoHistoryDao) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val reportAdapter = moshi.adapter(SeoReport::class.java)

    val historyReports: Flow<List<SeoReport>> = dao.observeAllHistory().map { entities ->
        entities.mapNotNull { entity ->
            runCatching { reportAdapter.fromJson(entity.reportJson) }.getOrNull()
        }
    }

    suspend fun saveReport(report: SeoReport) {
        val json = reportAdapter.toJson(report)
        val entity = SeoHistoryEntity(
            id = report.id,
            videoTopic = report.request.videoTopic,
            targetCountry = report.request.targetCountry,
            videoLanguage = report.request.videoLanguage,
            videoType = report.request.videoType.apiLabel,
            overallScore = report.scoreBreakdown.overallScore,
            modelUsed = report.modelUsed,
            createdAtMillis = report.createdAtMillis,
            reportJson = json
        )
        dao.upsertHistory(entity)
    }

    suspend fun deleteReport(id: String) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
