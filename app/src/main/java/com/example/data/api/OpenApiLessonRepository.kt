package com.example.data.api

import android.util.Log
import com.example.model.LearningCategory
import com.example.model.VocabularyItem
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class DatamuseWord(
    val word: String,
    val score: Int? = null
)

interface DatamuseApi {
    @GET("words")
    suspend fun getWordsForTopic(
        @Query("ml") topic: String,
        @Query("max") max: Int = 14
    ): List<DatamuseWord>
}

@JsonClass(generateAdapter = true)
data class WikidataSearchItem(
    val id: String? = null,
    val label: String? = null,
    val description: String? = null
)

@JsonClass(generateAdapter = true)
data class WikidataSearchResponse(
    val search: List<WikidataSearchItem>? = null
)

@JsonClass(generateAdapter = true)
data class WikidataLabelValue(
    val language: String? = null,
    val value: String? = null
)

@JsonClass(generateAdapter = true)
data class WikidataEntity(
    val id: String? = null,
    val labels: Map<String, WikidataLabelValue>? = null
)

@JsonClass(generateAdapter = true)
data class WikidataEntitiesResponse(
    val entities: Map<String, WikidataEntity>? = null
)

interface WikidataApi {
    @GET("w/api.php")
    suspend fun searchEntity(
        @Query("action") action: String = "wbsearchentities",
        @Query("search") search: String,
        @Query("language") language: String = "en",
        @Query("limit") limit: Int = 1,
        @Query("format") format: String = "json"
    ): WikidataSearchResponse

    @GET("w/api.php")
    suspend fun getEntityLabels(
        @Query("action") action: String = "wbgetentities",
        @Query("ids") ids: String,
        @Query("props") props: String = "labels",
        @Query("languages") languages: String = "en|es|fr|de|it|ja|ko|zh|vi",
        @Query("format") format: String = "json"
    ): WikidataEntitiesResponse
}

class OpenApiLessonRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "LumiLanguageApp/1.8 (Android; educational)")
                .build()
            chain.proceed(request)
        }
        .build()
) {
    private val moshi = Moshi.Builder().build()

    private val datamuseApi: DatamuseApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.datamuse.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(DatamuseApi::class.java)
    }

    private val wikidataApi: WikidataApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.wikidata.org/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WikidataApi::class.java)
    }

    // Complete 9-language offline packs for all preset topics & instant offline access
    private val curatedAiPacks = mapOf(
        "dinosaurs" to listOf(
            VocabularyItem("dino_t-rex", "T-Rex", LearningCategory.ANIMALS, "🦖", "tiː rɛks", "Roar!", mapOf("es" to "Tiranosaurio", "fr" to "T-Rex", "de" to "T-Rex", "it" to "Tirannosauro", "ja" to "ティラノサウルス", "ko" to "티라노사우루스", "zh" to "霸王龙", "en" to "T-Rex", "vi" to "Khủng long bạo chúa"), colorHex = 0xFFE64A19),
            VocabularyItem("dino_triceratops", "Triceratops", LearningCategory.ANIMALS, "🦕", "traɪˈsɛr.ə.tɒps", "Three horns!", mapOf("es" to "Triceratops", "fr" to "Tricératops", "de" to "Triceratops", "it" to "Triceratopo", "ja" to "トリケラトプス", "ko" to "트리케라톱스", "zh" to "三角龙", "en" to "Triceratops", "vi" to "Khủng long ba sừng"), colorHex = 0xFFF57C00),
            VocabularyItem("dino_fossil", "Fossil", LearningCategory.ANIMALS, "🦴", "ˈfɒs.əl", "Ancient bone!", mapOf("es" to "Fósil", "fr" to "Fossile", "de" to "Fossil", "it" to "Fossile", "ja" to "化石", "ko" to "화석", "zh" to "化石", "en" to "Fossil", "vi" to "Hóa thạch"), colorHex = 0xFF8D6E63),
            VocabularyItem("dino_egg", "Dino Egg", LearningCategory.ANIMALS, "🥚", "ˈdaɪ.nəʊ ɛɡ", "Crack open!", mapOf("es" to "Huevo de dino", "fr" to "Œuf de dino", "de" to "Dino-Ei", "it" to "Uovo di dino", "ja" to "恐竜のたまご", "ko" to "공룡 알", "zh" to "恐龙蛋", "en" to "Dino Egg", "vi" to "Trứng khủng long"), colorHex = 0xFFFFB74D),
            VocabularyItem("dino_pterodactyl", "Pterodactyl", LearningCategory.ANIMALS, "🦅", "ˌtɛr.əˈdæk.tɪl", "Flying dino!", mapOf("es" to "Pterodáctilo", "fr" to "Ptérodactyle", "de" to "Flugsaurier", "it" to "Pterodattilo", "ja" to "プテラノドン", "ko" to "프테라노돈", "zh" to "翼龙", "en" to "Pterodactyl", "vi" to "Thằn lằn bay"), colorHex = 0xFF009688),
            VocabularyItem("dino_volcano", "Volcano", LearningCategory.NATURE, "🌋", "vɒlˈkeɪ.nəʊ", "Lava boom!", mapOf("es" to "Volcán", "fr" to "Volcan", "de" to "Vulkan", "it" to "Vulcano", "ja" to "火山", "ko" to "화산", "zh" to "火山", "en" to "Volcano", "vi" to "Núi lửa"), colorHex = 0xFFD84315),
            VocabularyItem("dino_footprint", "Footprint", LearningCategory.ANIMALS, "🐾", "ˈfʊt.prɪnt", "Big stomp!", mapOf("es" to "Huella", "fr" to "Empreinte", "de" to "Fußabdruck", "it" to "Impronta", "ja" to "足跡", "ko" to "발자국", "zh" to "脚印", "en" to "Footprint", "vi" to "Dấu chân"), colorHex = 0xFF795548),
            VocabularyItem("dino_brachiosaurus", "Brachiosaurus", LearningCategory.ANIMALS, "🦕", "ˌbræk.i.əˈsɔː.rəs", "Long neck!", mapOf("es" to "Braquiosaurio", "fr" to "Brachiosaure", "de" to "Brachiosaurus", "it" to "Brachiosauro", "ja" to "ブラキオサウルス", "ko" to "브라키오사우루스", "zh" to "腕龙", "en" to "Brachiosaurus", "vi" to "Khủng long cổ dài"), colorHex = 0xFF4CAF50)
        ),
        "ocean" to listOf(
            VocabularyItem("ocean_dolphin", "Dolphin", LearningCategory.ANIMALS, "🐬", "ˈdɒl.fɪn", "Click click splash!", mapOf("es" to "Delfín", "fr" to "Dauphin", "de" to "Delfin", "it" to "Delfino", "ja" to "イルカ", "ko" to "돌고래", "zh" to "海豚", "en" to "Dolphin", "vi" to "Cá heo"), colorHex = 0xFF0288D1),
            VocabularyItem("ocean_whale", "Whale", LearningCategory.ANIMALS, "🐋", "weɪl", "Big blowhole!", mapOf("es" to "Ballena", "fr" to "Baleine", "de" to "Wal", "it" to "Balena", "ja" to "クジラ", "ko" to "고래", "zh" to "鲸鱼", "en" to "Whale", "vi" to "Cá voi"), colorHex = 0xFF1565C0),
            VocabularyItem("ocean_octopus", "Octopus", LearningCategory.ANIMALS, "🐙", "ˈɒk.tə.pəs", "Eight arms!", mapOf("es" to "Pulpo", "fr" to "Pieuvre", "de" to "Oktopus", "it" to "Polpo", "ja" to "タコ", "ko" to "문어", "zh" to "章鱼", "en" to "Octopus", "vi" to "Bạch tuộc"), colorHex = 0xFFE91E63),
            VocabularyItem("ocean_shark", "Shark", LearningCategory.ANIMALS, "🦈", "ʃɑːk", "Fin in the water!", mapOf("es" to "Tiburón", "fr" to "Requin", "de" to "Hai", "it" to "Squalo", "ja" to "サメ", "ko" to "상어", "zh" to "鲨鱼", "en" to "Shark", "vi" to "Cá mập"), colorHex = 0xFF546E7A),
            VocabularyItem("ocean_crab", "Crab", LearningCategory.ANIMALS, "🦀", "kræb", "Pinch pinch!", mapOf("es" to "Cangrejo", "fr" to "Crabe", "de" to "Krabbe", "it" to "Granchio", "ja" to "カニ", "ko" to "게", "zh" to "螃蟹", "en" to "Crab", "vi" to "Con cua"), colorHex = 0xFFFF5722),
            VocabularyItem("ocean_coral", "Coral", LearningCategory.NATURE, "🪸", "ˈkɒr.əl", "Reef home!", mapOf("es" to "Coral", "fr" to "Corail", "de" to "Koralle", "it" to "Corallo", "ja" to "サンゴ", "ko" to "산호", "zh" to "珊瑚", "en" to "Coral", "vi" to "San hô"), colorHex = 0xFFF06292),
            VocabularyItem("ocean_turtle", "Sea Turtle", LearningCategory.ANIMALS, "🐢", "siː ˈtɜː.təl", "Swim smooth!", mapOf("es" to "Tortuga marina", "fr" to "Tortue de mer", "de" to "Meeresschildkröte", "it" to "Tartaruga marina", "ja" to "ウミガメ", "ko" to "바다거북", "zh" to "海龟", "en" to "Sea Turtle", "vi" to "Rùa biển"), colorHex = 0xFF43A047),
            VocabularyItem("ocean_starfish", "Starfish", LearningCategory.ANIMALS, "⭐", "ˈstɑː.fɪʃ", "Ocean star!", mapOf("es" to "Estrella de mar", "fr" to "Étoile de mer", "de" to "Seestern", "it" to "Stella marina", "ja" to "ヒトデ", "ko" to "불가사리", "zh" to "海星", "en" to "Starfish", "vi" to "Sao biển"), colorHex = 0xFFFFD54F)
        ),
        "music" to listOf(
            VocabularyItem("music_piano", "Piano", LearningCategory.HOME, "🎹", "piˈæn.əʊ", "Black & white keys!", mapOf("es" to "Piano", "fr" to "Piano", "de" to "Klavier", "it" to "Pianoforte", "ja" to "ピアノ", "ko" to "피아노", "zh" to "钢琴", "en" to "Piano", "vi" to "Đàn piano"), colorHex = 0xFF37474F),
            VocabularyItem("music_guitar", "Guitar", LearningCategory.HOME, "🎸", "ɡɪˈtɑːr", "Strum the strings!", mapOf("es" to "Guitarra", "fr" to "Guitare", "de" to "Gitarre", "it" to "Chitarra", "ja" to "ギター", "ko" to "기타", "zh" to "吉他", "en" to "Guitar", "vi" to "Đàn ghi-ta"), colorHex = 0xFFFF8F00),
            VocabularyItem("music_drums", "Drums", LearningCategory.HOME, "🥁", "drʌmz", "Boom-tap-tap!", mapOf("es" to "Tambores", "fr" to "Batterie", "de" to "Trommeln", "it" to "Batteria", "ja" to "ドラム", "ko" to "드럼", "zh" to "架子鼓", "en" to "Drums", "vi" to "Bộ trống"), colorHex = 0xFFC62828),
            VocabularyItem("music_trumpet", "Trumpet", LearningCategory.HOME, "🎺", "ˈtrʌm.pɪt", "Toot toot!", mapOf("es" to "Trompeta", "fr" to "Trompette", "de" to "Trompete", "it" to "Tromba", "ja" to "トランペット", "ko" to "트럼펫", "zh" to "小号", "en" to "Trumpet", "vi" to "Kèn trumpet"), colorHex = 0xFFFFD600),
            VocabularyItem("music_violin", "Violin", LearningCategory.HOME, "🎻", "ˌvaɪəˈlɪn", "Sweet melodies!", mapOf("es" to "Violín", "fr" to "Violon", "de" to "Geige", "it" to "Violino", "ja" to "バイオリン", "ko" to "바이올린", "zh" to "小提琴", "en" to "Violin", "vi" to "Đàn vĩ cầm"), colorHex = 0xFF8D6E63),
            VocabularyItem("music_sax", "Saxophone", LearningCategory.HOME, "🎷", "ˈsæk.sə.fəʊn", "Smooth jazz!", mapOf("es" to "Saxofón", "fr" to "Saxophone", "de" to "Saxophon", "it" to "Sassofono", "ja" to "サックス", "ko" to "색소폰", "zh" to "萨克斯", "en" to "Saxophone", "vi" to "Kèn saxophone"), colorHex = 0xFFFFA000)
        ),
        "sports" to listOf(
            VocabularyItem("sport_soccer", "Soccer", LearningCategory.ACTIONS, "⚽", "ˈsɒk.ər", "Kick & score!", mapOf("es" to "Fútbol", "fr" to "Football", "de" to "Fußball", "it" to "Calcio", "ja" to "サッカー", "ko" to "축구", "zh" to "足球", "en" to "Soccer", "vi" to "Bóng đá"), colorHex = 0xFF43A047),
            VocabularyItem("sport_basketball", "Basketball", LearningCategory.ACTIONS, "🏀", "ˈbɑː.skɪt.bɔːl", "Swish hoop!", mapOf("es" to "Baloncesto", "fr" to "Basket-ball", "de" to "Basketball", "it" to "Pallacanestro", "ja" to "バスケットボール", "ko" to "농구", "zh" to "篮球", "en" to "Basketball", "vi" to "Bóng rổ"), colorHex = 0xFFEF6C00),
            VocabularyItem("sport_tennis", "Tennis", LearningCategory.ACTIONS, "🎾", "ˈtɛn.ɪs", "Swing the racket!", mapOf("es" to "Tenis", "fr" to "Tennis", "de" to "Tennis", "it" to "Tennis", "ja" to "テニス", "ko" to "테니스", "zh" to "网球", "en" to "Tennis", "vi" to "Quần vợt"), colorHex = 0xFFC0CA33),
            VocabularyItem("sport_swimming", "Swimming", LearningCategory.ACTIONS, "🏊", "ˈswɪm.ɪŋ", "Splash in the pool!", mapOf("es" to "Natación", "fr" to "Natation", "de" to "Schwimmen", "it" to "Nuoto", "ja" to "水泳", "ko" to "수영", "zh" to "游泳", "en" to "Swimming", "vi" to "Bơi lội"), colorHex = 0xFF039BE5),
            VocabularyItem("sport_cycling", "Cycling", LearningCategory.ACTIONS, "🚴", "ˈsaɪ.klɪŋ", "Pedal fast!", mapOf("es" to "Ciclismo", "fr" to "Cyclisme", "de" to "Radfahren", "it" to "Ciclismo", "ja" to "サイクリング", "ko" to "사이클링", "zh" to "骑行", "en" to "Cycling", "vi" to "Đạp xe"), colorHex = 0xFF8E24AA),
            VocabularyItem("sport_baseball", "Baseball", LearningCategory.ACTIONS, "⚾", "ˈbeɪs.bɔːl", "Home run!", mapOf("es" to "Béisbol", "fr" to "Baseball", "de" to "Baseball", "it" to "Baseball", "ja" to "野球", "ko" to "야구", "zh" to "棒球", "en" to "Baseball", "vi" to "Bóng chày"), colorHex = 0xFFE53935)
        ),
        "superheroes" to listOf(
            VocabularyItem("hero_cape", "Cape", LearningCategory.ACTIONS, "🦸", "keɪp", "Whoosh in the wind!", mapOf("es" to "Capa", "fr" to "Cape", "de" to "Umhang", "it" to "Mantello", "ja" to "マント", "ko" to "망토", "zh" to "披风", "en" to "Cape", "vi" to "Áo choàng"), colorHex = 0xFFE53935),
            VocabularyItem("hero_shield", "Shield", LearningCategory.ACTIONS, "🛡️", "ʃiːld", "Protect friends!", mapOf("es" to "Escudo", "fr" to "Bouclier", "de" to "Schild", "it" to "Scudo", "ja" to "盾", "ko" to "방패", "zh" to "盾牌", "en" to "Shield", "vi" to "Khiên"), colorHex = 0xFF1E88E5),
            VocabularyItem("hero_mask", "Mask", LearningCategory.ACTIONS, "🎭", "mɑːsk", "Secret identity!", mapOf("es" to "Máscara", "fr" to "Masque", "de" to "Maske", "it" to "Maschera", "ja" to "マスク", "ko" to "가면", "zh" to "面具", "en" to "Mask", "vi" to "Mặt nạ"), colorHex = 0xFF8E24AA),
            VocabularyItem("hero_lightning", "Lightning", LearningCategory.NATURE, "⚡", "ˈlaɪt.nɪŋ", "Super speed!", mapOf("es" to "Relámpago", "fr" to "Éclair", "de" to "Blitz", "it" to "Fulmine", "ja" to "稲妻", "ko" to "번개", "zh" to "闪电", "en" to "Lightning", "vi" to "Tia chớp"), colorHex = 0xFFFDD835),
            VocabularyItem("hero_power", "Power", LearningCategory.ACTIONS, "💪", "ˈpaʊ.ər", "Super strong!", mapOf("es" to "Poder", "fr" to "Pouvoir", "de" to "Kraft", "it" to "Potere", "ja" to "パワー", "ko" to "힘", "zh" to "力量", "en" to "Power", "vi" to "Sức mạnh"), colorHex = 0xFFFF7043),
            VocabularyItem("hero_rocket", "Rocket", LearningCategory.ACTIONS, "🚀", "ˈrɒk.ɪt", "Blast off!", mapOf("es" to "Cohete", "fr" to "Fusée", "de" to "Rakete", "it" to "Razzo", "ja" to "ロケット", "ko" to "로켓", "zh" to "火箭", "en" to "Rocket", "vi" to "Tên lửa"), colorHex = 0xFF3949AB)
        ),
        "weather" to listOf(
            VocabularyItem("weather_rainbow", "Rainbow", LearningCategory.NATURE, "🌈", "ˈreɪn.bəʊ", "Seven bright colors!", mapOf("es" to "Arcoíris", "fr" to "Arc-en-ciel", "de" to "Regenbogen", "it" to "Arcobaleno", "ja" to "虹", "ko" to "무지개", "zh" to "彩虹", "en" to "Rainbow", "vi" to "Cầu vồng"), colorHex = 0xFFEC407A),
            VocabularyItem("weather_cloud", "Cloud", LearningCategory.NATURE, "☁️", "klaʊd", "Fluffy sky pillow!", mapOf("es" to "Nube", "fr" to "Nuage", "de" to "Wolke", "it" to "Nuvola", "ja" to "雲", "ko" to "구름", "zh" to "云", "en" to "Cloud", "vi" to "Đám mây"), colorHex = 0xFF78909C),
            VocabularyItem("weather_rain", "Rain", LearningCategory.NATURE, "🌧️", "reɪn", "Pitter patter drops!", mapOf("es" to "Lluvia", "fr" to "Pluie", "de" to "Regen", "it" to "Pioggia", "ja" to "雨", "ko" to "비", "zh" to "雨", "en" to "Rain", "vi" to "Mưa"), colorHex = 0xFF0288D1),
            VocabularyItem("weather_snow", "Snow", LearningCategory.NATURE, "❄️", "snəʊ", "Chilly snowflakes!", mapOf("es" to "Nieve", "fr" to "Neige", "de" to "Schnee", "it" to "Neve", "ja" to "雪", "ko" to "눈", "zh" to "雪", "en" to "Snow", "vi" to "Tuyết"), colorHex = 0xFF29B6F6),
            VocabularyItem("weather_wind", "Wind", LearningCategory.NATURE, "💨", "wɪnd", "Whooshing breeze!", mapOf("es" to "Viento", "fr" to "Vent", "de" to "Wind", "it" to "Vento", "ja" to "風", "ko" to "바람", "zh" to "风", "en" to "Wind", "vi" to "Gió"), colorHex = 0xFF26A69A),
            VocabularyItem("weather_sunshine", "Sunshine", LearningCategory.NATURE, "☀️", "ˈsʌn.ʃaɪn", "Warm golden rays!", mapOf("es" to "Sol", "fr" to "Soleil", "de" to "Sonnenschein", "it" to "Sole", "ja" to "太陽", "ko" to "햇살", "zh" to "阳光", "en" to "Sunshine", "vi" to "Ánh nắng"), colorHex = 0xFFFFB300)
        )
    )

    suspend fun generateCustomAiLesson(topic: String): List<VocabularyItem> = withContext(Dispatchers.IO) {
        val cleanTopic = topic.lowercase().trim()

        // 1. Check curated 9-language offline packs first (avoid short-substring false matches like "eat" in "weather")
        if (cleanTopic.isBlank()) {
            return@withContext curatedAiPacks["dinosaurs"] ?: emptyList()
        }
        val topicWords = cleanTopic.split(Regex("\\s+")).filter { it.isNotBlank() }
        for ((key, items) in curatedAiPacks) {
            val matches = cleanTopic == key ||
                cleanTopic.contains(key) ||
                (cleanTopic.length >= 4 && key.contains(cleanTopic)) ||
                topicWords.any { it.length >= 4 && key.startsWith(it) }
            if (matches) {
                return@withContext items
            }
        }

        // 2. Query 100% free/open Datamuse API for related kid-friendly words
        try {
            val apiWords = datamuseApi.getWordsForTopic(cleanTopic, 14)
                .map { it.word.trim() }
                .filter { w -> w.length in 3..16 && w.all { it.isLetter() || it == ' ' } }
                .distinctBy { it.lowercase() }
                .take(8)

            if (apiWords.isNotEmpty()) {
                // 3. Resolve authentic multilingual labels via free/open Wikidata Action API
                val multilingualMap = fetchWikidataTranslations(apiWords)

                val generatedItems = apiWords.mapIndexed { index, rawWord ->
                    val capitalWord = rawWord.replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase() else it.toString()
                    }
                    val fetchedLabels = multilingualMap[rawWord.lowercase()].orEmpty()
                    val translations = mapOf(
                        "en" to (fetchedLabels["en"] ?: capitalWord),
                        "es" to (fetchedLabels["es"] ?: capitalWord),
                        "fr" to (fetchedLabels["fr"] ?: capitalWord),
                        "de" to (fetchedLabels["de"] ?: capitalWord),
                        "it" to (fetchedLabels["it"] ?: capitalWord),
                        "ja" to (fetchedLabels["ja"] ?: capitalWord),
                        "ko" to (fetchedLabels["ko"] ?: capitalWord),
                        "zh" to (fetchedLabels["zh"] ?: capitalWord),
                        "vi" to (fetchedLabels["vi"] ?: capitalWord)
                    )
                    VocabularyItem(
                        id = "ai_${cleanTopic.replace(" ", "_")}_$index",
                        englishWord = capitalWord,
                        category = LearningCategory.ACTIONS,
                        emoji = getEmojiForWord(rawWord),
                        phonetic = "",
                        soundPrompt = capitalWord,
                        translations = translations,
                        colorHex = 0xFF5C6BC0
                    )
                }
                if (generatedItems.isNotEmpty()) {
                    return@withContext generatedItems
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("OpenApiLessonRepository", "Open API generation error: ${e.message}")
        }

        // Offline fallback
        return@withContext curatedAiPacks["dinosaurs"] ?: emptyList()
    }

    /**
     * Resolves English words to Wikidata Q-IDs concurrently and fetches all 9 language labels
     * in a single free/open batch request (`wbgetentities`).
     */
    private suspend fun fetchWikidataTranslations(words: List<String>): Map<String, Map<String, String>> = coroutineScope {
        val wordToQid: Map<String, String> = words.map { word ->
            async {
                try {
                    val searchResp = wikidataApi.searchEntity(search = word)
                    val qid = searchResp.search?.firstOrNull()?.id
                    if (!qid.isNullOrBlank()) word.lowercase() to qid else null
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
        }.awaitAll().filterNotNull().toMap()

        if (wordToQid.isEmpty()) return@coroutineScope emptyMap()

        try {
            val qidsParam = wordToQid.values.distinct().joinToString("|")
            val entitiesResp = wikidataApi.getEntityLabels(ids = qidsParam)
            val entities = entitiesResp.entities.orEmpty()

            wordToQid.mapValues { (_, qid) ->
                val labels = entities[qid]?.labels.orEmpty()
                labels.mapNotNull { (lang, labelObj) ->
                    val text = labelObj.value?.trim()
                    if (!text.isNullOrBlank()) {
                        val capitalized = text.replaceFirstChar {
                            if (it.isLowerCase()) it.titlecase() else it.toString()
                        }
                        lang to capitalized
                    } else null
                }.toMap()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("OpenApiLessonRepository", "Wikidata batch translation error: ${e.message}")
            emptyMap()
        }
    }

    private fun getEmojiForWord(word: String): String {
        val w = word.lowercase()
        return when {
            w.contains("dino") || w.contains("rex") -> "🦖"
            w.contains("star") || w.contains("sun") || w.contains("solar") -> "⭐"
            w.contains("moon") || w.contains("planet") || w.contains("space") || w.contains("galaxy") -> "🪐"
            w.contains("rocket") || w.contains("astronaut") -> "🚀"
            w.contains("fish") || w.contains("water") || w.contains("sea") || w.contains("ocean") -> "🐟"
            w.contains("car") || w.contains("drive") || w.contains("bus") || w.contains("train") -> "🚗"
            w.contains("tree") || w.contains("plant") || w.contains("leaf") || w.contains("flower") -> "🌱"
            w.contains("fly") || w.contains("bird") || w.contains("wing") -> "🕊️"
            w.contains("cat") || w.contains("dog") || w.contains("animal") || w.contains("pet") -> "🐾"
            w.contains("food") || w.contains("cake") || w.contains("fruit") || w.contains("cook") -> "🍽️"
            w.contains("book") || w.contains("school") || w.contains("read") -> "📚"
            w.contains("music") || w.contains("song") || w.contains("play") -> "🎵"
            w.contains("ball") || w.contains("sport") || w.contains("game") -> "⚽"
            w.contains("rain") || w.contains("cloud") || w.contains("snow") || w.contains("storm") -> "🌤️"
            else -> "✨"
        }
    }
}
