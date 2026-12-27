package pk.nivala.core.domain.body

import kotlinx.coroutines.flow.Flow
import pk.nivala.core.domain.util.DataError
import pk.nivala.core.domain.util.EmptyResult
import java.time.LocalDate

data class WeightEntry(val date: LocalDate, val kg: Double)

/** Weigh-ins and water, both stored on the phone. */
interface BodyDataSource {
    fun observeWeights(): Flow<List<WeightEntry>>

    suspend fun setWeight(entry: WeightEntry): EmptyResult<DataError.Local>

    suspend fun deleteWeight(date: LocalDate): EmptyResult<DataError.Local>

    fun observeWaterMl(date: LocalDate): Flow<Int>

    suspend fun addWater(date: LocalDate, deltaMl: Int): EmptyResult<DataError.Local>
}
