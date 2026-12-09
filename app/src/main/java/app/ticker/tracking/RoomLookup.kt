package app.ticker.tracking

import app.ticker.data.dao.CatalogDao

class RoomLookup(private val dao: CatalogDao) : CatalogLookup {
    override suspend fun series() = dao.seriesOnce()
    override suspend fun partByTrackId(trackId: String) = dao.partByTrackId(trackId)
    override suspend fun episodeByNumber(seriesId: String, number: Int) = dao.episodeByNumber(seriesId, number)
    override suspend fun episodes(seriesId: String) = dao.episodesOnce(seriesId)
    override suspend fun parts(episodeId: Long) = dao.partsOnce(episodeId)
}
