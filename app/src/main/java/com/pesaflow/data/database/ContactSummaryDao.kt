package com.pesaflow.data.database

import androidx.room.*
import com.pesaflow.data.models.ContactSummary
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactSummaryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(contactSummary: ContactSummary): Long

    @Update
    suspend fun update(contactSummary: ContactSummary)

    @Delete
    suspend fun delete(contactSummary: ContactSummary)

    @Query("SELECT * FROM contact_summaries ORDER BY name ASC")
    fun getAllContacts(): Flow<List<ContactSummary>>

    @Query("SELECT * FROM contact_summaries WHERE phoneNumber = :phoneNumber LIMIT 1")
    suspend fun getContactByPhone(phoneNumber: String): ContactSummary?

    @Query("SELECT * FROM contact_summaries WHERE id = :id LIMIT 1")
    suspend fun getContactById(id: Long): ContactSummary?

    @Query("""
        SELECT * FROM contact_summaries 
        WHERE name LIKE '%' || :query || '%' 
           OR phoneNumber LIKE '%' || :query || '%'
        ORDER BY name ASC
    """)
    fun searchContacts(query: String): Flow<List<ContactSummary>>

    @Query("SELECT COUNT(*) FROM contact_summaries")
    fun getContactCount(): Flow<Int>

    @Query("""
        SELECT COALESCE(SUM(totalSent), 0) FROM contact_summaries
    """)
    fun getTotalSentAcrossAll(): Flow<Double>

    @Query("""
        SELECT COALESCE(SUM(totalReceived), 0) FROM contact_summaries
    """)
    fun getTotalReceivedAcrossAll(): Flow<Double>

    @Query("SELECT * FROM contact_summaries ORDER BY totalReceived DESC LIMIT :limit")
    fun getTopReceivedContacts(limit: Int = 5): Flow<List<ContactSummary>>

    @Query("SELECT * FROM contact_summaries ORDER BY totalSent DESC LIMIT :limit")
    fun getTopSentContacts(limit: Int = 5): Flow<List<ContactSummary>>

    @Query("SELECT * FROM contact_summaries ORDER BY transactionCount DESC LIMIT :limit")
    fun getMostActiveContacts(limit: Int = 5): Flow<List<ContactSummary>>

    @Query("DELETE FROM contact_summaries")
    suspend fun deleteAll()
}
