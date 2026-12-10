package com.focusguard.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "website_pauses", indices = [Index("domain"), Index("startedAt")])
data class WebsitePauseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    // Epoch millis.
    val startedAt: Long,
    val endsAt: Long,
)
