package com.toonflix

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.loadExtractor
import org.jsoup.nodes.Element

class ToonFlixProvider : MainAPI() {
    override var mainUrl = "https://toonflix.in"
    override var name = "ToonFlix"
    override val hasMainPage = true
    override var lang = "hi"
    override val hasDownloadSupport = true
    override val supportedTypes = setOf(TvType.Anime, TvType.Cartoon)

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val doc = app.get("$mainUrl/page/$page/").document
        val list = doc.select("article").mapNotNull { it.toSearch() }
        return newHomePageResponse(request.name, list)
    }

    private fun Element.toSearch(): SearchResponse? {
        val title = this.selectFirst("h2 a")?.text() ?: return null
        val href = this.selectFirst("h2 a")?.attr("href") ?: return null
        val poster = this.selectFirst("img")?.attr("src")
        return newAnimeSearchResponse(title, fixUrl(href), TvType.Anime) {
            this.posterUrl = poster
        }
    }

    override suspend fun search(query: String): List<SearchResponse> {
        val doc = app.get("$mainUrl/?s=$query").document
        return doc.select("article").mapNotNull { it.toSearch() }
    }

    override suspend fun load(url: String): LoadResponse {
        val doc = app.get(url).document
        val title = doc.selectFirst("h1")?.text() ?: "ToonFlix"
        val poster = doc.selectFirst("article img")?.attr("src")
        val plot = doc.selectFirst(".entry-content p")?.text()
        val episodes = doc.select("a").filter {
            it.text().contains("Episode", true) || it.text().contains("EP", true)
        }.mapIndexed { index, a ->
            newEpisode(fixUrl(a.attr("href"))) {
                this.name = a.text()
                this.episode = index + 1
            }
        }
        return newTvSeriesLoadResponse(title, url, TvType.Anime, episodes) {
            this.posterUrl = poster
            this.plot = plot
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val doc = app.get(data).document
        val links = doc.select("a[href], iframe[src]").mapNotNull {
            it.attr("href").ifEmpty { it.attr("src") }
        }
        links.forEach { link ->
            loadExtractor(fixUrl(link), data, subtitleCallback, callback)
        }
        return true
    }
}
