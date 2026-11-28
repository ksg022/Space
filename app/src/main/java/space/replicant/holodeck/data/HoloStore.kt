package space.replicant.holodeck.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonObject

private val Context.holoDataStore by preferencesDataStore(name = "replicant_holo_deck")

data class PersistedHoloData(
    val apiKey: String = "",
    val replicantCode: String = "",
    val travel: TravelState? = null,
    val friends: List<FriendEntry> = emptyList(),
    val forgeTarget: String = "mining_drone",
    val lastEventId: String? = null,
    val chatChannel: String = "#general",
    val deckOpen: Boolean = false,
    val starsCache: JsonObject? = null,
    val updateUrl: String = ""
)

class HoloStore(private val context: Context) {
    private object Keys {
        val API_KEY = stringPreferencesKey("key")
        val CODE = stringPreferencesKey("code")
        val TRAVEL = stringPreferencesKey("travel")
        val FRIENDS = stringPreferencesKey("friends")
        val FORGE_TARGET = stringPreferencesKey("forgeTarget")
        val LAST_EVENT_ID = stringPreferencesKey("lastEventId")
        val CHAT_CHANNEL = stringPreferencesKey("chatChannel")
        val DECK_OPEN = booleanPreferencesKey("deckOpen2")
        val STARS_CACHE = stringPreferencesKey("starsCache")
        val UPDATE_URL = stringPreferencesKey("updateUrl")
    }

    suspend fun load(): PersistedHoloData {
        val prefs = context.holoDataStore.data.first()
        val travel = prefs[Keys.TRAVEL]?.let {
            runCatching { holoJson.decodeFromString(TravelState.serializer(), it) }.getOrNull()
        }
        val friends = prefs[Keys.FRIENDS]?.let {
            runCatching { holoJson.decodeFromString(ListSerializer(FriendEntry.serializer()), it) }.getOrNull()
        } ?: emptyList()
        val stars = prefs[Keys.STARS_CACHE]?.let {
            runCatching { holoJson.parseToJsonElement(it) as? JsonObject }.getOrNull()
        }
        return PersistedHoloData(
            apiKey = prefs[Keys.API_KEY] ?: "",
            replicantCode = prefs[Keys.CODE] ?: "",
            travel = travel,
            friends = friends,
            forgeTarget = prefs[Keys.FORGE_TARGET] ?: "mining_drone",
            lastEventId = prefs[Keys.LAST_EVENT_ID],
            chatChannel = prefs[Keys.CHAT_CHANNEL] ?: "#general",
            deckOpen = prefs[Keys.DECK_OPEN] ?: false,
            starsCache = stars,
            updateUrl = prefs[Keys.UPDATE_URL] ?: ""
        )
    }

    suspend fun saveUpdateUrl(url: String) {
        context.holoDataStore.edit { it[Keys.UPDATE_URL] = url }
    }

    suspend fun saveApiKey(key: String) {
        context.holoDataStore.edit {
            if (key.isEmpty()) it.remove(Keys.API_KEY) else it[Keys.API_KEY] = key
        }
    }

    suspend fun saveCode(code: String) {
        context.holoDataStore.edit { it[Keys.CODE] = code }
    }

    suspend fun saveTravel(travel: TravelState?) {
        context.holoDataStore.edit {
            if (travel == null) it.remove(Keys.TRAVEL)
            else it[Keys.TRAVEL] = holoJson.encodeToString(TravelState.serializer(), travel)
        }
    }

    suspend fun saveFriends(friends: List<FriendEntry>) {
        context.holoDataStore.edit {
            it[Keys.FRIENDS] = holoJson.encodeToString(ListSerializer(FriendEntry.serializer()), friends)
        }
    }

    suspend fun saveForgeTarget(target: String) {
        context.holoDataStore.edit { it[Keys.FORGE_TARGET] = target }
    }

    suspend fun saveLastEventId(id: String?) {
        context.holoDataStore.edit {
            if (id == null) it.remove(Keys.LAST_EVENT_ID) else it[Keys.LAST_EVENT_ID] = id
        }
    }

    suspend fun saveChatChannel(channel: String) {
        context.holoDataStore.edit { it[Keys.CHAT_CHANNEL] = channel }
    }

    suspend fun saveDeckOpen(open: Boolean) {
        context.holoDataStore.edit { it[Keys.DECK_OPEN] = open }
    }

    suspend fun saveStarsCache(stars: JsonObject?) {
        context.holoDataStore.edit {
            if (stars == null) it.remove(Keys.STARS_CACHE)
            else it[Keys.STARS_CACHE] = stars.toString()
        }
    }
}
