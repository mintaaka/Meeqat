package com.ken.meeqat.data.masjid

import android.os.SystemClock
import com.ken.meeqat.domain.model.MasjidRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Which open map service found the list. */
enum class MasjidSource { OVERPASS, PHOTON }

/** A masjid near the user, with the straight-line distance from where the search was made. */
data class NearbyMasjid(
    /** OpenStreetMap id, such as "node/123" or "way/456". */
    val id: String,
    /** Null when the masjid has no name on the map. */
    val name: String?,
    val address: String?,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Double
)

sealed interface NearbyMasjidResult {
    data class Found(val masjids: List<NearbyMasjid>, val source: MasjidSource) : NearbyMasjidResult
    /** No service could be reached: no connection, DNS failure or timeout. */
    data object Offline : NearbyMasjidResult
    /** Services were reached but none returned usable data (busy, down or broken). */
    data class Failed(val detail: String?) : NearbyMasjidResult
}

/**
 * Finds the nearest masjids from OpenStreetMap data, with no API key, trying open services in turn:
 *
 * 1. **Overpass** (main server): places of worship tagged `religion=muslim` plus `building=mosque`.
 * 2. **Photon** by komoot, as a backup on separate servers: the nearest places of worship, then
 *    one **Nominatim** lookup to read their `religion` tag and keep only masjids.
 * 3. **Overpass mirrors**, as a last resort.
 *
 * With a [MasjidRange] of a set distance, one search returns every masjid within it. For the
 * nearest few, each search widens step by step until it has enough. A server that answers "200 OK"
 * with an HTML error page counts as a failure, so the next service is tried. After the main
 * Overpass server fails it is skipped for a few minutes, so refreshes go straight to the backup.
 * Only the search position (and, for the backup, the found places' ids) is sent anywhere.
 */
class NearbyMasjidRepository(httpClient: OkHttpClient) {

    // A healthy Overpass server answers in 1–3 s; don't let a stuck one delay the backup for long.
    private val client: OkHttpClient = httpClient.newBuilder()
        .callTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var overpassMainDownUntil = 0L

    // Nominatim's usage policy allows at most one request per second.
    private val nominatimGate = Mutex()
    private var lastNominatimAt = 0L

    suspend fun findNearby(
        latitude: Double,
        longitude: Double,
        preferUrdu: Boolean,
        range: MasjidRange = MasjidRange.NEAREST
    ): NearbyMasjidResult {
        val mainRecentlyDown = SystemClock.elapsedRealtime() < overpassMainDownUntil
        val plan = if (mainRecentlyDown) {
            listOf(Service.PHOTON, Service.OVERPASS_MIRRORS, Service.OVERPASS_MAIN)
        } else {
            listOf(Service.OVERPASS_MAIN, Service.PHOTON, Service.OVERPASS_MIRRORS)
        }

        var bestPartial: Attempt.Broken? = null
        var lastError: String? = null
        for (service in plan) {
            val attempt = when (service) {
                Service.OVERPASS_MAIN -> searchOverpass(listOf(OVERPASS_MAIN), latitude, longitude, preferUrdu, range)
                Service.PHOTON -> searchPhoton(latitude, longitude, preferUrdu, range)
                Service.OVERPASS_MIRRORS -> searchOverpass(OVERPASS_MIRRORS, latitude, longitude, preferUrdu, range)
            }
            when (attempt) {
                is Attempt.Done -> {
                    if (service == Service.OVERPASS_MAIN) overpassMainDownUntil = 0L
                    return NearbyMasjidResult.Found(attempt.masjids, attempt.source)
                }
                is Attempt.Broken -> {
                    if (service == Service.OVERPASS_MAIN) {
                        overpassMainDownUntil = SystemClock.elapsedRealtime() + SKIP_MAIN_AFTER_FAILURE_MS
                    }
                    if (attempt.partial.size > (bestPartial?.partial?.size ?: 0)) bestPartial = attempt
                    if (attempt.error != null) lastError = attempt.error
                }
            }
        }
        // Every service failed part-way: a short list is better than none.
        bestPartial?.let { return NearbyMasjidResult.Found(it.partial, it.source) }
        return lastError?.let { NearbyMasjidResult.Failed(it) } ?: NearbyMasjidResult.Offline
    }

    private enum class Service { OVERPASS_MAIN, PHOTON, OVERPASS_MIRRORS }

    private sealed interface Attempt {
        /** Finished: enough masjids, or every radius searched. */
        data class Done(val masjids: List<NearbyMasjid>, val source: MasjidSource) : Attempt
        /** Stopped by a failure; [error] is null when no server could be reached at all. */
        data class Broken(val partial: List<NearbyMasjid>, val source: MasjidSource, val error: String?) : Attempt
    }

    /** A place as a service returned it, before distance, sorting and de-duplication. */
    private data class RawPlace(
        val id: String,
        val name: String?,
        val address: String?,
        val latitude: Double,
        val longitude: Double
    )

    private sealed interface Fetch {
        data class Ok(val places: List<RawPlace>) : Fetch
        /** [error] is null when the server could not be reached. */
        data class Fail(val error: String?) : Fetch
    }

    // ---- Overpass -------------------------------------------------------------------------

    private suspend fun searchOverpass(
        endpoints: List<String>,
        latitude: Double,
        longitude: Double,
        preferUrdu: Boolean,
        range: MasjidRange
    ): Attempt {
        val within = range.meters
        if (within != null) {
            // Every masjid within the chosen distance: one search of exactly that radius.
            return when (val fetch = fetchOverpass(endpoints, latitude, longitude, within, preferUrdu)) {
                is Fetch.Ok -> Attempt.Done(
                    withinRange(toMasjids(fetch.places, latitude, longitude), within),
                    MasjidSource.OVERPASS
                )
                is Fetch.Fail -> Attempt.Broken(emptyList(), MasjidSource.OVERPASS, fetch.error)
            }
        }
        val limit = MasjidRange.NEAREST_COUNT
        var found: List<NearbyMasjid> = emptyList()
        for (radius in OVERPASS_RADII_METERS) {
            when (val fetch = fetchOverpass(endpoints, latitude, longitude, radius, preferUrdu)) {
                is Fetch.Ok -> {
                    found = toMasjids(fetch.places, latitude, longitude).take(limit)
                    if (found.size >= limit) break
                }
                is Fetch.Fail -> return Attempt.Broken(found, MasjidSource.OVERPASS, fetch.error)
            }
        }
        return Attempt.Done(found, MasjidSource.OVERPASS)
    }

    private suspend fun fetchOverpass(
        endpoints: List<String>,
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        preferUrdu: Boolean
    ): Fetch {
        val query = overpassQuery(latitude, longitude, radiusMeters)
        var lastError: String? = null
        for (endpoint in endpoints) {
            val request = Request.Builder()
                .url(endpoint)
                .header("User-Agent", USER_AGENT)
                .post(FormBody.Builder().add("data", query).build())
                .build()
            val (code, text) = execute(request) ?: continue // unreachable: next server
            if (code !in 200..299) {
                lastError = "OpenStreetMap server: HTTP $code"
                continue // busy (429), down (502) or timed out (504)
            }
            val response = withContext(Dispatchers.Default) {
                // A broken server can answer 200 with an HTML error page instead of JSON.
                if (!text.trimStart().startsWith("{")) return@withContext null
                runCatching { json.decodeFromString(OverpassResponse.serializer(), text) }.getOrNull()
            }
            if (response == null) {
                lastError = "OpenStreetMap server error"
                continue
            }
            val remark = response.remark
            if (remark != null && (remark.contains("error", ignoreCase = true) ||
                    remark.contains("timed out", ignoreCase = true) ||
                    remark.contains("timeout", ignoreCase = true))
            ) {
                lastError = "OpenStreetMap server: ${remark.take(80)}"
                continue // incomplete answer: try the next server
            }
            val places = response.elements.mapNotNull { element ->
                val lat = element.lat ?: element.center?.lat ?: return@mapNotNull null
                val lon = element.lon ?: element.center?.lon ?: return@mapNotNull null
                RawPlace(
                    id = "${element.type}/${element.id}",
                    name = nameFor(element.tags, preferUrdu),
                    address = addressFor(element.tags),
                    latitude = lat,
                    longitude = lon
                )
            }
            return Fetch.Ok(places)
        }
        return Fetch.Fail(lastError)
    }

    // ---- Photon + Nominatim backup ---------------------------------------------------------

    private suspend fun searchPhoton(
        latitude: Double,
        longitude: Double,
        preferUrdu: Boolean,
        range: MasjidRange
    ): Attempt {
        val within = range.meters
        if (within != null) {
            // Photon takes whole kilometres: search the smallest that covers the range, then trim.
            val radiusKm = ceil(within / 1_000.0).toInt().coerceAtLeast(1)
            return when (val fetch = fetchPhoton(latitude, longitude, radiusKm)) {
                is Fetch.Ok -> {
                    val masjids = keepMasjids(fetch.places, preferUrdu)
                    Attempt.Done(withinRange(toMasjids(masjids, latitude, longitude), within), MasjidSource.PHOTON)
                }
                is Fetch.Fail -> Attempt.Broken(emptyList(), MasjidSource.PHOTON, fetch.error)
            }
        }
        val limit = MasjidRange.NEAREST_COUNT
        var found: List<NearbyMasjid> = emptyList()
        for (radiusKm in PHOTON_RADII_KM) {
            when (val fetch = fetchPhoton(latitude, longitude, radiusKm)) {
                is Fetch.Ok -> {
                    val masjids = keepMasjids(fetch.places, preferUrdu)
                    found = toMasjids(masjids, latitude, longitude).take(limit)
                    if (found.size >= limit) break
                }
                is Fetch.Fail -> return Attempt.Broken(found, MasjidSource.PHOTON, fetch.error)
            }
        }
        return Attempt.Done(found, MasjidSource.PHOTON)
    }

    /** The nearest places of worship of any religion; [keepMasjids] narrows them down. */
    private suspend fun fetchPhoton(latitude: Double, longitude: Double, radiusKm: Int): Fetch {
        val url = PHOTON_REVERSE.toHttpUrl().newBuilder()
            .addQueryParameter("lat", coordinate(latitude))
            .addQueryParameter("lon", coordinate(longitude))
            .addQueryParameter("radius", radiusKm.toString())
            .addQueryParameter("limit", PHOTON_LIMIT.toString())
            .addQueryParameter("osm_tag", "amenity:place_of_worship")
            .build()
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).get().build()
        val (code, text) = execute(request) ?: return Fetch.Fail(null)
        if (code !in 200..299) return Fetch.Fail("Photon map service: HTTP $code")
        val response = withContext(Dispatchers.Default) {
            if (!text.trimStart().startsWith("{")) return@withContext null
            runCatching { json.decodeFromString(PhotonResponse.serializer(), text) }.getOrNull()
        } ?: return Fetch.Fail("Photon map service error")

        val places = response.features.mapNotNull { feature ->
            val props = feature.properties
            val osmType = when (props.osmType) {
                "N" -> "node"
                "W" -> "way"
                "R" -> "relation"
                else -> return@mapNotNull null
            }
            val osmId = props.osmId ?: return@mapNotNull null
            val coordinates = feature.geometry?.coordinates ?: return@mapNotNull null
            if (coordinates.size < 2) return@mapNotNull null
            RawPlace(
                id = "$osmType/$osmId",
                name = props.name?.trim()?.takeIf { it.isNotEmpty() },
                address = listOfNotNull(props.street, props.district ?: props.locality, props.city)
                    .map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                    .takeIf { it.isNotEmpty() }?.joinToString(", "),
                latitude = coordinates[1],
                longitude = coordinates[0]
            )
        }
        return Fetch.Ok(places)
    }

    /**
     * Keeps the masjids among [places]. Nominatim's lookup gives each place's tags: keep
     * `religion=muslim` or `building=mosque`, drop other religions. A place Nominatim can't
     * describe (or every place, if Nominatim is down) is judged by its name instead.
     */
    private suspend fun keepMasjids(places: List<RawPlace>, preferUrdu: Boolean): List<RawPlace> {
        if (places.isEmpty()) return places
        val details = lookupNominatim(places.map { it.id })
        return places.mapNotNull { place ->
            val detail = details?.get(place.id)
            val tags = detail?.extratags.orEmpty()
            val religion = tags["religion"]
            when {
                religion == "muslim" || tags["building"] == "mosque" ->
                    place.copy(name = detail?.namedetails?.let { nameFor(it, preferUrdu) } ?: place.name)
                religion != null -> null // tagged as another religion
                looksLikeMasjid(place.name) -> place
                else -> null
            }
        }
    }

    /** Tags and names for up to 50 OpenStreetMap ids, or null when Nominatim can't be used. */
    private suspend fun lookupNominatim(ids: List<String>): Map<String, NominatimPlace>? {
        val osmIds = ids.take(50).mapNotNull { id ->
            val type = id.substringBefore('/')
            val number = id.substringAfter('/')
            val letter = when (type) {
                "node" -> "N"
                "way" -> "W"
                "relation" -> "R"
                else -> return@mapNotNull null
            }
            "$letter$number"
        }
        if (osmIds.isEmpty()) return null
        val url = NOMINATIM_LOOKUP.toHttpUrl().newBuilder()
            .addQueryParameter("osm_ids", osmIds.joinToString(","))
            .addQueryParameter("format", "jsonv2")
            .addQueryParameter("extratags", "1")
            .addQueryParameter("namedetails", "1")
            .build()
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).get().build()

        val (code, text) = nominatimGate.withLock {
            val wait = NOMINATIM_MIN_GAP_MS - (SystemClock.elapsedRealtime() - lastNominatimAt)
            if (wait > 0) delay(wait)
            lastNominatimAt = SystemClock.elapsedRealtime()
            execute(request)
        } ?: return null
        if (code !in 200..299 || !text.trimStart().startsWith("[")) return null
        val list = withContext(Dispatchers.Default) {
            runCatching { json.decodeFromString(ListSerializer(NominatimPlace.serializer()), text) }.getOrNull()
        } ?: return null
        return list.associateBy { "${it.osmType}/${it.osmId}" }
    }

    // ---- Shared ---------------------------------------------------------------------------

    /** The masjids (already nearest first) no farther than [meters], up to [RANGE_LIMIT]. */
    private fun withinRange(masjids: List<NearbyMasjid>, meters: Int): List<NearbyMasjid> =
        masjids.filter { it.distanceMeters <= meters }.take(RANGE_LIMIT)

    /** Adds distances, sorts nearest first and merges places mapped twice. */
    private suspend fun toMasjids(
        places: List<RawPlace>,
        originLat: Double,
        originLon: Double
    ): List<NearbyMasjid> = withContext(Dispatchers.Default) {
        val candidates = places.map { place ->
            NearbyMasjid(
                id = place.id,
                name = place.name,
                address = place.address,
                latitude = place.latitude,
                longitude = place.longitude,
                distanceMeters = distanceMeters(originLat, originLon, place.latitude, place.longitude)
            )
        }.sortedWith(compareBy<NearbyMasjid> { it.distanceMeters }.thenBy { it.name == null })

        // The same masjid is often mapped twice (a point plus its building outline): keep one.
        val kept = ArrayList<NearbyMasjid>(candidates.size)
        for (masjid in candidates) {
            val duplicateIndex = kept.indexOfFirst { other ->
                distanceMeters(other.latitude, other.longitude, masjid.latitude, masjid.longitude) < DUPLICATE_METERS &&
                    (other.name == null || masjid.name == null || other.name.equals(masjid.name, ignoreCase = true))
            }
            when {
                duplicateIndex < 0 -> kept += masjid
                // Prefer the copy that has a name.
                kept[duplicateIndex].name == null && masjid.name != null -> kept[duplicateIndex] = masjid
            }
        }
        kept
    }

    /** Status code and body, or null when the server could not be reached. */
    private suspend fun execute(request: Request): Pair<Int, String>? = try {
        client.newCall(request).await().use { response ->
            response.code to withContext(Dispatchers.IO) { response.body?.string().orEmpty() }
        }
    } catch (@Suppress("UNUSED_PARAMETER") e: IOException) {
        null
    }

    private suspend fun Call.await(): Response = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { runCatching { cancel() } }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) continuation.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                if (continuation.isActive) continuation.resume(response) else response.close()
            }
        })
    }

    companion object {
        /** The most a range search lists, so a dense city centre stays a readable list. */
        private const val RANGE_LIMIT = 40
        private const val DUPLICATE_METERS = 40.0
        private const val SKIP_MAIN_AFTER_FAILURE_MS = 3 * 60 * 1000L
        private const val NOMINATIM_MIN_GAP_MS = 1_100L

        private val OVERPASS_RADII_METERS = intArrayOf(1_500, 5_000, 15_000, 50_000)
        private const val OVERPASS_MAIN = "https://overpass-api.de/api/interpreter"
        private val OVERPASS_MIRRORS = listOf(
            "https://overpass.private.coffee/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter"
        )

        private val PHOTON_RADII_KM = intArrayOf(2, 10, 50)
        private const val PHOTON_LIMIT = 50
        private const val PHOTON_REVERSE = "https://photon.komoot.io/reverse"
        private const val NOMINATIM_LOOKUP = "https://nominatim.openstreetmap.org/lookup"

        // The services ask clients to identify themselves.
        private const val USER_AGENT = "Meeqat/1.0 (Android prayer times app)"
        private val json = Json { ignoreUnknownKeys = true }

        /** Words that mark a place of worship of another faith, for places without a religion tag. */
        private val OTHER_FAITH_WORDS = listOf(
            "temple", "mandir", "mandar", "church", "chapel", "cathedral", "gurudwara", "gurdwara",
            "gurudawara", "gompa", "gonpa", "monastery", "vihara", "stupa", "chorten", "ashram", "synagogue"
        )

        private fun looksLikeMasjid(name: String?): Boolean {
            if (name.isNullOrBlank()) return false
            val lower = name.lowercase(Locale.ROOT)
            return OTHER_FAITH_WORDS.none { lower.contains(it) }
        }

        private fun coordinate(value: Double): String = String.format(Locale.US, "%.6f", value)

        private fun overpassQuery(latitude: Double, longitude: Double, radiusMeters: Int): String {
            val around = "(around:$radiusMeters,${coordinate(latitude)},${coordinate(longitude)})"
            return "[out:json][timeout:12];(" +
                "nwr[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"]$around;" +
                "nwr[\"building\"=\"mosque\"]$around;" +
                ");out center;"
        }

        private fun nameFor(tags: Map<String, String>, preferUrdu: Boolean): String? {
            val order = if (preferUrdu) {
                listOf("name:ur", "name", "name:en", "official_name", "alt_name")
            } else {
                listOf("name:en", "name", "official_name", "alt_name", "name:ur")
            }
            return order.firstNotNullOfOrNull { key -> tags[key]?.trim()?.takeIf { it.isNotEmpty() } }
        }

        private fun addressFor(tags: Map<String, String>): String? {
            val parts = listOfNotNull(
                tags["addr:street"],
                tags["addr:suburb"] ?: tags["addr:neighbourhood"],
                tags["addr:city"] ?: tags["addr:town"] ?: tags["addr:village"] ?: tags["addr:place"]
            ).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
        }

        /** Great-circle (straight-line) distance in metres. */
        fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val earthRadius = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
            return earthRadius * 2 * atan2(sqrt(a), sqrt(1 - a))
        }
    }
}

// ---- Overpass JSON ----

@Serializable
internal data class OverpassResponse(
    val elements: List<OverpassElement> = emptyList(),
    /** Set when the server hit a problem, e.g. "runtime error: Query timed out". */
    val remark: String? = null
)

@Serializable
internal data class OverpassElement(
    val type: String = "",
    val id: Long = 0L,
    val lat: Double? = null,
    val lon: Double? = null,
    /** Centre point, given for ways and relations by `out center`. */
    val center: OverpassCenter? = null,
    val tags: Map<String, String> = emptyMap()
)

@Serializable
internal data class OverpassCenter(val lat: Double, val lon: Double)

// ---- Photon JSON (GeoJSON) ----

@Serializable
internal data class PhotonResponse(val features: List<PhotonFeature> = emptyList())

@Serializable
internal data class PhotonFeature(
    val properties: PhotonProperties = PhotonProperties(),
    val geometry: PhotonGeometry? = null
)

@Serializable
internal data class PhotonProperties(
    /** "N", "W" or "R". */
    @SerialName("osm_type") val osmType: String? = null,
    @SerialName("osm_id") val osmId: Long? = null,
    val name: String? = null,
    val street: String? = null,
    val district: String? = null,
    val locality: String? = null,
    val city: String? = null
)

@Serializable
internal data class PhotonGeometry(
    /** Longitude, latitude. */
    val coordinates: List<Double> = emptyList()
)

// ---- Nominatim lookup JSON ----

@Serializable
internal data class NominatimPlace(
    /** "node", "way" or "relation". */
    @SerialName("osm_type") val osmType: String = "",
    @SerialName("osm_id") val osmId: Long = 0L,
    val extratags: Map<String, String>? = null,
    val namedetails: Map<String, String>? = null
)
