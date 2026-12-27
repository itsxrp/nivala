package pk.nivala.core.data.body

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pk.nivala.core.data.diary.local
import pk.nivala.core.database.dao.DiaryDao
import pk.nivala.core.database.entity.WaterEntity
import pk.nivala.core.database.entity.WeightEntity
import pk.nivala.core.domain.body.BodyDataSource
import pk.nivala.core.domain.body.WeightEntry
import pk.nivala.core.domain.util.DataError
import pk.nivala.core.domain.util.EmptyResult
import java.time.LocalDate

class RoomBodyDataSource(private val dao: DiaryDao) : BodyDataSource {

    override fun observeWeights(): Flow<List<WeightEntry>> =
        dao.observeWeights().map { rows -> rows.map { WeightEntry(LocalDate.parse(it.date), it.kg) } }

    override suspend fun setWeight(entry: WeightEntry): EmptyResult<DataError.Local> =
        local { dao.upsertWeight(WeightEntity(entry.date.toString(), entry.kg)) }

    override suspend fun deleteWeight(date: LocalDate): EmptyResult<DataError.Local> =
        local { dao.deleteWeight(date.toString()) }

    override fun observeWaterMl(date: LocalDate): Flow<Int> = dao.observeWater(date.toString()).map { it ?: 0 }

    override fun observeWaterRange(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, Int>> =
        dao.observeWaterRange(from.toString(), to.toString()).map { rows -> rows.associate { LocalDate.parse(it.date) to it.ml } }

    override suspend fun waterMl(date: LocalDate): Int = dao.water(date.toString()) ?: 0

    override suspend fun addWater(date: LocalDate, deltaMl: Int): EmptyResult<DataError.Local> = local {
        val key = date.toString()
        val now = dao.water(key) ?: 0
        dao.upsertWater(WaterEntity(key, (now + deltaMl).coerceIn(0, 10_000)))
    }
}
