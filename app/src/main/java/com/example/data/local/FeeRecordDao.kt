package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.FeeRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface FeeRecordDao {
    @Query("SELECT * FROM fee_records WHERE studentId = :studentId AND academicYear = :year ORDER BY monthIndex ASC")
    fun getFeeRecordsForStudent(studentId: Long, year: String): Flow<List<FeeRecord>>

    @Query("SELECT * FROM fee_records WHERE studentId = :studentId AND academicYear = :year ORDER BY monthIndex ASC")
    suspend fun getFeeRecordsForStudentDirect(studentId: Long, year: String): List<FeeRecord>

    @Query("SELECT * FROM fee_records WHERE studentId = :studentId ORDER BY academicYear DESC, monthIndex ASC")
    fun getAllFeeRecordsForStudent(studentId: Long): Flow<List<FeeRecord>>

    @Query("SELECT * FROM fee_records WHERE academicYear = :year")
    fun getAllFeeRecordsForYear(year: String): Flow<List<FeeRecord>>

    @Query("SELECT * FROM fee_records")
    fun getAllFeeRecords(): Flow<List<FeeRecord>>

    @Query("SELECT * FROM fee_records")
    suspend fun getAllFeeRecordsDirect(): List<FeeRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeeRecords(records: List<FeeRecord>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeeRecord(record: FeeRecord): Long

    @Update
    suspend fun updateFeeRecord(record: FeeRecord)

    @Query("DELETE FROM fee_records WHERE studentId = :studentId")
    suspend fun deleteFeeRecordsByStudent(studentId: Long)
}
