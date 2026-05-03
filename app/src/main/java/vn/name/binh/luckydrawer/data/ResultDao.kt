package vn.name.binh.luckydrawer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ResultDao {
    @Query("SELECT * FROM results ORDER BY timestamp DESC")
    fun getAllResults(): Flow<List<ResultEntity>>

    @Insert
    suspend fun insertResult(result: ResultEntity)
}
