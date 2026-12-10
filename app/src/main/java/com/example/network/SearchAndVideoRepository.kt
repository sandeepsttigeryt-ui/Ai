package com.example.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class WebSearchResult(
  val title: String,
  val snippet: String,
  val url: String,
  val source: String
)

data class VideoSearchResult(
  val id: String,
  val title: String,
  val channel: String,
  val thumbnailUrl: String,
  val durationText: String,
  val watchUrl: String,
  val playableStreamUrl: String?,
  val sourceLabel: String
)

class SearchAndVideoRepository {

  private val client = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .build()

  suspend fun searchWeb(query: String): Result<List<WebSearchResult>> = withContext(Dispatchers.IO) {
    val cleanQuery = query.trim()
    if (cleanQuery.isBlank()) return@withContext Result.success(emptyList())

    val results = mutableListOf<WebSearchResult>()
    var lastException: Throwable? = null

    // 1. DuckDuckGo Instant Answer API (real online answers & related topics)
    runCatching {
      val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
      val req = Request.Builder()
        .url("https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1")
        .header("User-Agent", "CUTE-AI-Android/1.0")
        .build()
      client.newCall(req).execute().use { resp ->
        if (resp.isSuccessful) {
          val json = JSONObject(resp.body?.string().orEmpty())
          val abstractText = json.optString("AbstractText").trim()
          val abstractUrl = json.optString("AbstractURL").trim()
          val heading = json.optString("Heading").trim()
          if (abstractText.isNotBlank() && abstractUrl.isNotBlank()) {
            results += WebSearchResult(
              title = heading.ifBlank { cleanQuery },
              snippet = abstractText,
              url = abstractUrl,
              source = json.optString("AbstractSource").ifBlank { "DuckDuckGo" }
            )
          }
          val related = json.optJSONArray("RelatedTopics")
          if (related != null) {
            for (i in 0 until minOf(related.length(), 6)) {
              val obj = related.optJSONObject(i) ?: continue
              val text = obj.optString("Text").trim()
              val firstUrl = obj.optString("FirstURL").trim()
              if (text.isNotBlank() && firstUrl.isNotBlank()) {
                results += WebSearchResult(
                  title = text.substringBefore(" - ").take(72),
                  snippet = text,
                  url = firstUrl,
                  source = "DuckDuckGo"
                )
              }
            }
          }
        }
      }
    }.onFailure { lastException = it }

    // 2. Wikipedia Live OpenSearch & Query API (always provides rich factual articles & links)
    runCatching {
      val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
      val req = Request.Builder()
        .url("https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&srlimit=8&utf8=&format=json")
        .header("User-Agent", "CUTE-AI-Android/1.0")
        .build()
      client.newCall(req).execute().use { resp ->
        if (resp.isSuccessful) {
          val json = JSONObject(resp.body?.string().orEmpty())
          val arr = json.optJSONObject("query")?.optJSONArray("search") ?: JSONArray()
          for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val title = item.optString("title").trim()
            val rawSnippet = item.optString("snippet")
              .replace(Regex("<[^>]*>"), "")
              .replace("&quot;", "\"")
              .replace("&amp;", "&")
              .trim()
            if (title.isNotBlank()) {
              val wikiSlug = URLEncoder.encode(title.replace(" ", "_"), "UTF-8")
              results += WebSearchResult(
                title = title,
                snippet = rawSnippet.ifBlank { "Wikipedia article on $title" },
                url = "https://en.wikipedia.org/wiki/$wikiSlug",
                source = "Wikipedia"
              )
            }
          }
        }
      }
    }.onFailure { lastException = it }

    // 3. HackerNews Algolia Search for tech/Android/app queries
    runCatching {
      val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
      val req = Request.Builder()
        .url("https://hn.algolia.com/api/v1/search?query=$encoded&tags=story&hitsPerPage=5")
        .header("User-Agent", "CUTE-AI-Android/1.0")
        .build()
      client.newCall(req).execute().use { resp ->
        if (resp.isSuccessful) {
          val hits = JSONObject(resp.body?.string().orEmpty()).optJSONArray("hits") ?: JSONArray()
          for (i in 0 until hits.length()) {
            val hit = hits.optJSONObject(i) ?: continue
            val title = hit.optString("title").trim()
            val url = hit.optString("url").trim()
              .ifBlank { "https://news.ycombinator.com/item?id=${hit.optString("objectID")}" }
            val author = hit.optString("author")
            val points = hit.optInt("points")
            if (title.isNotBlank()) {
              results += WebSearchResult(
                title = title,
                snippet = "Tech discussion by $author · $points points",
                url = url,
                source = "Tech News"
              )
            }
          }
        }
      }
    }.onFailure { if (lastException == null) lastException = it }

    val distinct = results.distinctBy { it.url }
    if (distinct.isEmpty() && lastException != null) {
      Result.failure(lastException!!)
    } else {
      Result.success(distinct)
    }
  }

  suspend fun searchVideos(query: String): Result<List<VideoSearchResult>> = withContext(Dispatchers.IO) {
    val cleanQuery = query.trim()
    if (cleanQuery.isBlank()) return@withContext Result.success(emptyList())

    val videos = mutableListOf<VideoSearchResult>()
    var lastError: Throwable? = null
    val encoded = URLEncoder.encode(cleanQuery, "UTF-8")

    // 1. Dailymotion Public Video Search API (real titles, thumbnails, channels, durations, watch links)
    runCatching {
      val req = Request.Builder()
        .url("https://api.dailymotion.com/videos?search=$encoded&fields=id,title,thumbnail_480_url,duration,owner.screenname,url&limit=8")
        .header("User-Agent", "CUTE-AI-Android/1.0")
        .build()
      client.newCall(req).execute().use { resp ->
        if (resp.isSuccessful) {
          val list = JSONObject(resp.body?.string().orEmpty()).optJSONArray("list") ?: JSONArray()
          for (i in 0 until list.length()) {
            val v = list.optJSONObject(i) ?: continue
            val id = v.optString("id")
            val title = v.optString("title")
            val thumb = v.optString("thumbnail_480_url")
            val sec = v.optInt("duration", 0)
            val channel = v.optString("owner.screenname").ifBlank { "Dailymotion Creator" }
            val watchUrl = v.optString("url").ifBlank { "https://www.dailymotion.com/video/$id" }
            if (id.isNotBlank() && title.isNotBlank()) {
              videos += VideoSearchResult(
                id = "dm_$id",
                title = title,
                channel = channel,
                thumbnailUrl = thumb,
                durationText = formatDuration(sec),
                watchUrl = watchUrl,
                playableStreamUrl = null,
                sourceLabel = "Dailymotion"
              )
            }
          }
        }
      }
    }.onFailure { lastError = it }

    // 2. Internet Archive Public Video Collection (provides direct playable MP4 streams!)
    runCatching {
      val archiveQuery = URLEncoder.encode("($cleanQuery) AND mediatype:movies", "UTF-8")
      val req = Request.Builder()
        .url("https://archive.org/advancedsearch.php?q=$archiveQuery&fl[]=identifier&fl[]=title&fl[]=creator&rows=6&output=json")
        .header("User-Agent", "CUTE-AI-Android/1.0")
        .build()
      client.newCall(req).execute().use { resp ->
        if (resp.isSuccessful) {
          val docs = JSONObject(resp.body?.string().orEmpty())
            .optJSONObject("response")
            ?.optJSONArray("docs") ?: JSONArray()
          for (i in 0 until minOf(docs.length(), 4)) {
            val doc = docs.optJSONObject(i) ?: continue
            val identifier = doc.optString("identifier")
            val title = doc.optString("title").ifBlank { identifier }
            val creator = doc.optString("creator").ifBlank { "Internet Archive" }
            if (identifier.isNotBlank()) {
              val mp4Url = resolveArchiveMp4(identifier)
              videos += VideoSearchResult(
                id = "ia_$identifier",
                title = title,
                channel = creator,
                thumbnailUrl = "https://archive.org/services/img/$identifier",
                durationText = if (mp4Url != null) "Playable MP4" else "Archive",
                watchUrl = "https://archive.org/details/$identifier",
                playableStreamUrl = mp4Url,
                sourceLabel = "Internet Archive"
              )
            }
          }
        }
      }
    }.onFailure { if (lastError == null) lastError = it }

    // 3. iTunes Public Video Previews (direct playable .m4v/.mp4 streams for music/media queries)
    runCatching {
      val req = Request.Builder()
        .url("https://itunes.apple.com/search?term=$encoded&media=musicVideo&limit=5")
        .header("User-Agent", "CUTE-AI-Android/1.0")
        .build()
      client.newCall(req).execute().use { resp ->
        if (resp.isSuccessful) {
          val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("results") ?: JSONArray()
          for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val trackId = item.optLong("trackId")
            val title = item.optString("trackName")
            val artist = item.optString("artistName").ifBlank { "Apple Music Video" }
            val thumb = item.optString("artworkUrl100").replace("100x100bb", "480x360bb")
            val preview = item.optString("previewUrl").takeIf { it.isNotBlank() }
            val viewUrl = item.optString("trackViewUrl").ifBlank { preview.orEmpty() }
            val millis = item.optInt("trackTimeMillis", 0)
            if (title.isNotBlank() && preview != null) {
              videos += VideoSearchResult(
                id = "itunes_$trackId",
                title = title,
                channel = artist,
                thumbnailUrl = thumb,
                durationText = formatDuration(millis / 1000),
                watchUrl = viewUrl,
                playableStreamUrl = preview,
                sourceLabel = "In-App Video"
              )
            }
          }
        }
      }
    }.onFailure { if (lastError == null) lastError = it }

    if (videos.isEmpty() && lastError != null) {
      Result.failure(lastError!!)
    } else {
      // Put directly playable in-app streams first so integrated playback shines immediately
      Result.success(videos.sortedByDescending { it.playableStreamUrl != null })
    }
  }

  private fun resolveArchiveMp4(identifier: String): String? {
    return runCatching {
      val req = Request.Builder()
        .url("https://archive.org/metadata/$identifier/files")
        .header("User-Agent", "CUTE-AI-Android/1.0")
        .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@runCatching null
        val files = JSONObject(resp.body?.string().orEmpty()).optJSONArray("result") ?: return@runCatching null
        for (i in 0 until files.length()) {
          val f = files.optJSONObject(i) ?: continue
          val name = f.optString("name")
          if (name.endsWith(".mp4", ignoreCase = true)) {
            val encodedName = URLEncoder.encode(name, "UTF-8").replace("+", "%20")
            return@runCatching "https://archive.org/download/$identifier/$encodedName"
          }
        }
        null
      }
    }.getOrNull()
  }

  private fun formatDuration(totalSeconds: Int): String {
    if (totalSeconds <= 0) return "Video"
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%d:%02d".format(mins, secs)
  }
}
