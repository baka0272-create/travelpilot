package com.travelpilot.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TravelDao {

    @Query("SELECT * FROM trips ORDER BY isActive DESC, createdAt DESC")
    fun observeAllTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE isActive = 1 LIMIT 1")
    fun observeActiveTrip(): Flow<TripEntity?>

    @Query("SELECT COUNT(*) FROM trips")
    suspend fun getTripCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrip(trip: TripEntity): Long

    @Update
    suspend fun updateTrip(trip: TripEntity)

    @Query("UPDATE trips SET isActive = CASE WHEN id = :tripId THEN 1 ELSE 0 END")
    suspend fun setActiveTrip(tripId: Long)

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteTrip(tripId: Long)

    @Transaction
    suspend fun insertAndActivateTrip(trip: TripEntity): Long {
        val newId = insertTrip(trip.copy(isActive = true))
        setActiveTrip(newId)
        return newId
    }

    @Transaction
    suspend fun insertCompleteTrip(
        trip: TripEntity,
        stops: List<ItineraryItemEntity>,
        expenses: List<BudgetExpenseEntity>,
        watchedFlight: WatchedFlightEntity?
    ): Long {
        val tripId = insertAndActivateTrip(trip)
        if (stops.isNotEmpty()) {
            insertItineraryItems(stops.map { it.copy(tripId = tripId) })
        }
        expenses.forEach { expense ->
            insertExpense(expense.copy(tripId = tripId))
        }
        watchedFlight?.let { flight ->
            insertWatchedFlight(flight.copy(tripId = tripId))
        }
        return tripId
    }

    // Itinerary
    @Query("SELECT * FROM itinerary_items WHERE tripId = :tripId ORDER BY dayNumber ASC, timeSlot ASC, sortOrder ASC")
    fun observeItineraryForTrip(tripId: Long): Flow<List<ItineraryItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItineraryItem(item: ItineraryItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItineraryItems(items: List<ItineraryItemEntity>)

    @Update
    suspend fun updateItineraryItems(items: List<ItineraryItemEntity>)

    @Transaction
    suspend fun applyAlternativeStops(
        toUpdate: List<ItineraryItemEntity>,
        toInsert: List<ItineraryItemEntity>
    ) {
        if (toUpdate.isNotEmpty()) {
            updateItineraryItems(toUpdate)
        }
        if (toInsert.isNotEmpty()) {
            insertItineraryItems(toInsert)
        }
    }

    @Query("UPDATE itinerary_items SET isCompleted = :completed WHERE id = :itemId")
    suspend fun updateItineraryCompleted(itemId: Long, completed: Boolean)

    @Query("DELETE FROM itinerary_items WHERE id = :itemId")
    suspend fun deleteItineraryItem(itemId: Long)

    // Budget
    @Query("SELECT * FROM budget_expenses WHERE tripId = :tripId ORDER BY dayNumber ASC, createdAt DESC")
    fun observeExpensesForTrip(tripId: Long): Flow<List<BudgetExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: BudgetExpenseEntity): Long

    @Query("DELETE FROM budget_expenses WHERE id = :expenseId")
    suspend fun deleteExpense(expenseId: Long)

    // Watched Flights
    @Query("SELECT * FROM watched_flights WHERE tripId = :tripId ORDER BY addedAt DESC")
    fun observeWatchedFlights(tripId: Long): Flow<List<WatchedFlightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchedFlight(flight: WatchedFlightEntity): Long

    @Query("DELETE FROM watched_flights WHERE id = :flightId")
    suspend fun deleteWatchedFlight(flightId: Long)

    // Community
    @Query("SELECT * FROM community_posts ORDER BY createdAt DESC")
    fun observeCommunityPosts(): Flow<List<CommunityPostEntity>>

    @Query("SELECT COUNT(*) FROM community_posts")
    suspend fun getCommunityPostCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommunityPost(post: CommunityPostEntity): Long

    @Query("UPDATE community_posts SET isLiked = :liked, likeCount = :likeCount WHERE id = :postId")
    suspend fun updateCommunityPostLike(postId: Long, liked: Boolean, likeCount: Int)

    @Query("DELETE FROM community_posts WHERE id = :postId")
    suspend fun deleteCommunityPost(postId: Long)

    @Query("SELECT * FROM community_comments ORDER BY createdAt ASC")
    fun observeAllCommunityComments(): Flow<List<CommunityCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommunityComment(comment: CommunityCommentEntity): Long

    // Pixel Walk Stamp Book
    @Query("SELECT * FROM pixel_walk_stamps ORDER BY stampedAt ASC")
    fun observeAllStamps(): Flow<List<PixelWalkStampEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStamp(stamp: PixelWalkStampEntity)

    // Etiquette Academy Quiz Progress
    @Query("SELECT * FROM etiquette_progress ORDER BY completedAt ASC")
    fun observeAllEtiquetteProgress(): Flow<List<EtiquetteProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEtiquetteProgress(progress: EtiquetteProgressEntity)
}
