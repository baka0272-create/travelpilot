package com.travelpilot.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val destinationCity: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val startDate: String,
    val endDate: String,
    val totalDays: Int,
    val totalBudgetKrw: Long,
    val bannerKey: String = "tokyo",
    val notes: String = "",
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "itinerary_items",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tripId")]
)
data class ItineraryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tripId: Long,
    val dayNumber: Int,
    val timeSlot: String,
    val title: String,
    val placeName: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val estimatedCostKrw: Long = 0L,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "budget_expenses",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tripId")]
)
data class BudgetExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tripId: Long,
    val title: String,
    val category: String,
    val amountKrw: Long,
    val dayNumber: Int = 1,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "watched_flights",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tripId")]
)
data class WatchedFlightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tripId: Long,
    val callsign: String,
    val routeLabel: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "community_posts")
data class CommunityPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val authorName: String,
    val authorBadge: String,
    val category: String,
    val destinationCity: String,
    val bannerKey: String = "tokyo",
    val title: String,
    val content: String,
    val sharedPrompt: String? = null,
    val tripDays: Int = 3,
    val tripBudgetKrw: Long = 0L,
    val likeCount: Int = 0,
    val isLiked: Boolean = false,
    val isMine: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "community_comments",
    foreignKeys = [
        ForeignKey(
            entity = CommunityPostEntity::class,
            parentColumns = ["id"],
            childColumns = ["postId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("postId")]
)
data class CommunityCommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val postId: Long,
    val authorName: String,
    val content: String,
    val isMine: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pixel_walk_stamps")
data class PixelWalkStampEntity(
    @PrimaryKey val objectId: String,
    val roomId: String,
    val stampedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "etiquette_progress")
data class EtiquetteProgressEntity(
    @PrimaryKey val scenarioId: String,
    val roomId: String,
    val isPassed: Boolean,
    val bestScore: Int,
    val completedAt: Long = System.currentTimeMillis()
)
