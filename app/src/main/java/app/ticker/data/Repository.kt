package app.ticker.data

import app.ticker.data.dao.CatalogDao
import app.ticker.data.dao.ProgressDao
import app.ticker.data.entity.Part

class Repository(
    private val catalog: CatalogDao,
    private val progress: ProgressDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun series() = catalog.series()
    fun episodes(seriesId: String) = catalog.episodeProgress(seriesId)
    fun episode(id: Long) = catalog.episode(id)
    fun parts(episodeId: Long) = catalog.parts(episodeId)

    suspend fun setListened(part: Part, listened: Boolean) = progress.setListened(part.id, listened, clock())
    suspend fun markUpTo(part: Part) = progress.markUpTo(part.episodeId, part.index, clock())
    suspend fun markEpisode(episodeId: Long) = progress.markAll(episodeId, clock())
    suspend fun resetEpisode(episodeId: Long) = progress.reset(episodeId)
}
