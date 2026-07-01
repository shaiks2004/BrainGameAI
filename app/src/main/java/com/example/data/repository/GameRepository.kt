package com.example.data.repository

import android.util.Log
import com.example.BuildConfig
import com.example.data.api.GeminiContent
import com.example.data.api.GeminiGameDataset
import com.example.data.api.GeminiGenerationConfig
import com.example.data.api.GeminiPart
import com.example.data.api.GeminiRequest
import com.example.data.api.RetrofitClient
import com.example.data.db.UserStats
import com.example.data.db.UserStatsDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.random.Random

class GameRepository(private val userStatsDao: UserStatsDao) {

    val userStatsFlow: Flow<UserStats?> = userStatsDao.getUserStatsFlow()

    suspend fun getUserStats(): UserStats {
        return userStatsDao.getUserStats() ?: UserStats().also {
            userStatsDao.insertOrUpdate(it)
        }
    }

    suspend fun updateStats(stats: UserStats) {
        userStatsDao.insertOrUpdate(stats)
    }

    suspend fun fetchWordsForLevel(level: Int): GeminiGameDataset = withContext(Dispatchers.IO) {
        val wordCount = when (level) {
            1 -> 10
            2 -> 25
            3 -> 50
            else -> 10
        }
        val decoyCount = when (level) {
            1 -> 10
            2 -> 15
            3 -> 25
            else -> 10
        }

        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w("GameRepository", "Gemini API key is not configured or placeholder. Falling back to offline dataset.")
            return@withContext getOfflineDataset(level, wordCount, decoyCount)
        }

        val themes = listOf("Sci-Fi Frontier", "Cyberpunk Hackers", "90s Nostalgia Toys", "Deep Sea Abyss", "Magic & Sorcery", "Prehistoric Dinosaurs", "Post-Apocalyptic Wasteland")
        val randomTheme = themes.random()

        val systemPrompt = """
            You are an expert game master content generator. 
            Generate a dataset for a word memory recall game. 
            You must choose the theme: "$randomTheme".
            Generate EXACTLY $wordCount unique positive target words and EXACTLY $decoyCount unique decoy words.
            The decoy words must be related to the theme but completely distinct from the positive target words.
            The output MUST be a valid JSON object matching this schema:
            {
              "theme": "$randomTheme",
              "words": ["word1", "word2", ...],
              "decoys": ["decoy1", "decoy2", ...]
            }
            Do not include any markdown styling like ```json or anything else. Only output the raw JSON string.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(GeminiPart(text = "Generate the memory game dataset for $randomTheme."))
                )
            ),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.8
            ),
            systemInstruction = GeminiContent(
                parts = listOf(GeminiPart(text = systemPrompt))
            )
        )

        try {
            val response = RetrofitClient.apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                val cleanJson = cleanJsonString(jsonText)
                val dataset = RetrofitClient.datasetAdapter.fromJson(cleanJson)
                if (dataset != null && dataset.words.isNotEmpty() && dataset.decoys.isNotEmpty()) {
                    return@withContext dataset
                }
            }
            Log.e("GameRepository", "Failed to parse dataset from API response. Falling back.")
        } catch (e: Exception) {
            Log.e("GameRepository", "Error fetching from Gemini API: ${e.message}", e)
        }

        return@withContext getOfflineDataset(level, wordCount, decoyCount)
    }

    private fun cleanJsonString(raw: String): String {
        var clean = raw.trim()
        if (clean.startsWith("```json")) {
            clean = clean.removePrefix("```json")
        }
        if (clean.endsWith("```")) {
            clean = clean.removeSuffix("```")
        }
        return clean.trim()
    }

    private fun getOfflineDataset(level: Int, wordCount: Int, decoyCount: Int): GeminiGameDataset {
        val themes = listOf(
            OfflineTheme(
                themeName = "Cyberpunk Neo-Tokyo",
                allWords = listOf(
                    "hologram", "implants", "cyberware", "neon", "netrunner", "megacorp", "synthwave", "glitch", "mainframe", "android",
                    "rebel", "nanotech", "datahaven", "jack-in", "monowire", "deck", "neuroport", "console", "virtual", "chromatic",
                    "subdermal", "braindance", "grid", "neural", "cyberspace", "hacker", "reboot", "firewall", "darkweb", "overclock",
                    "tactical", "visor", "proxy", "firmware", "protocol", "glitch", "upgrade", "vector", "terminal", "quantum",
                    "laser", "biometrics", "drone", "artificial", "retina", "cybernetic", "augment", "bandwidth", "database", "encryption"
                ),
                allDecoys = listOf(
                    "computer", "keyboard", "battery", "mouse", "monitor", "cable", "printer", "router", "silicon", "hardware",
                    "desktop", "laptop", "electricity", "voltage", "copper", "network", "server", "website", "email", "folder",
                    "icon", "cursor", "software", "program", "binary", "calculating", "digital", "system", "screen", "pixel"
                )
            ),
            OfflineTheme(
                themeName = "Ancient Egyptian Secrets",
                allWords = listOf(
                    "pharaoh", "pyramid", "sphinx", "mummy", "hieroglyph", "sarcophagus", "papyrus", "anubis", "scarab", "obelisk",
                    "temple", "cleopatra", "tutankhamun", "nile", "dynasty", "amulet", "embalm", "deity", "cartouche", "gods",
                    "tomb", "giza", "canopic", "ra", "isis", "osiris", "horus", "nefertiti", "desert", "shabti",
                    "artifact", "nomad", "covenant", "chariot", "monolith", "crypt", "relic", "gilded", "altar", "sculpture",
                    "oasis", "bas-relief", "hieratic", "vizier", "dynasty", "scribe", "alabaster", "lapis-lazuli", "khufu", "canopy"
                ),
                allDecoys = listOf(
                    "camel", "sand", "heat", "water", "river", "boat", "sun", "gold", "stone", "brick",
                    "palm", "date", "wheat", "bread", "fish", "crocodile", "jackal", "falcon", "cat", "beetle",
                    "palace", "crown", "scepter", "spear", "shield", "statue", "temple", "mountain", "valley", "star"
                )
            ),
            OfflineTheme(
                themeName = "90s Retro Toys & Games",
                allWords = listOf(
                    "tamagotchi", "gameboy", "furby", "bopit", "pogs", "beanie-babies", "super-soaker", "view-master", "sky-dancers", "troll-doll",
                    "stretch-armstrong", "polly-pocket", "mighty-max", "tickle-me-elmo", "fushigi", "giga-pets", "gargoyles", "biker-mice", "micro-machines", "knex",
                    "lite-brite", "creepy-crawlers", "easy-bake", "slinky", "yo-yo", "street-sharks", "power-rangers", "nanopets", "pokedex", "gamegear",
                    "segagenesis", "nintendo64", "pokemon-red", "dreamcast", "virtualboy", "furreal", "floam", "gack", "yak-bak", "hitclips",
                    "skip-it", "sock-em-boppers", "talkboy", "razor-scooter", "furbish", "webkinz", "beast-wars", "nerf-blaster", "tech-deck", "scalextric"
                ),
                allDecoys = listOf(
                    "bicycle", "skateboard", "football", "dollhouse", "lego", "teddybear", "marbles", "puzzle", "cards", "dice",
                    "blocks", "chalk", "crayons", "paint", "clay", "balloon", "bubble", "whistle", "train", "car",
                    "helicopter", "airplane", "rocket", "soldier", "knight", "robot", "dinosaur", "puppy", "kitten", "rabbit"
                )
            )
        )

        val selectedTheme = themes.random()
        val finalWords = selectedTheme.allWords.shuffled().take(wordCount)
        val finalDecoys = selectedTheme.allDecoys.shuffled().take(decoyCount)

        return GeminiGameDataset(
            theme = selectedTheme.themeName,
            words = finalWords,
            decoys = finalDecoys
        )
    }

    private data class OfflineTheme(
        val themeName: String,
        val allWords: List<String>,
        val allDecoys: List<String>
    )
}
