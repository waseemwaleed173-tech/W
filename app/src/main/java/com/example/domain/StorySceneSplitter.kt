package com.example.domain

import kotlin.math.ceil

data class StoryTemplate(
    val title: String,
    val category: String,
    val minutes: Int,
    val ratio: String,
    val mood: VoiceMood,
    val story: String
)

object StorySceneSplitter {
    const val MAX_STORY_LENGTH = 20_000
    const val MAX_CATEGORY_LENGTH = 100
    const val CLIP_DURATION_SECONDS = 8

    val supportedMinutes = listOf(1, 5, 10, 15, 20, 25, 30)
    val supportedRatios = listOf("9:16", "16:9")

    val suggestedCategories = listOf(
        "Storytelling",
        "Islamic History",
        "Moral Story",
        "Funny Comedy",
        "Horror Mystery",
        "Emotional Drama",
        "Documentary",
        "Kids Kahani"
    )

    val starterTemplates = listOf(
        StoryTemplate(
            title = "Mazedar Kahani (Story)",
            category = "Storytelling",
            minutes = 30,
            ratio = "9:16",
            mood = VoiceMood.STORYTELLING,
            story = "Assalam o Alaikum dosto! Aaj hum aik bohat hi mazedar kahani dekhnay ja rahay hain. Video ko end tak zaroor dekhna! Lahore ki purani galiyon mein raat ke waqt halki barish ho rahi thi. Zain apni chhoti si chai ki dukan par khara tha aur muskura kar bola, 'Aaj mausam kuch khaas paigham laya hai.' Achanak uske bachpan ka dost Bilal wahan pohanch gaya aur dono ne purani yaadein taaza ki."
        ),
        StoryTemplate(
            title = "Purani Haveli (Horror)",
            category = "Horror Mystery",
            minutes = 30,
            ratio = "16:9",
            mood = VoiceMood.HORROR,
            story = "Assalam o Alaikum dosto! Aaj ki raat aik aisi purani haveli ki kahani hai jahan koi wapas nahi gaya. Andheri raat mein hawa tez chal rahi thi aur darwaza khud ba khud khul gaya. Hamza ne apni torch jalayi aur kaanpti awaz mein kaha, 'Yahan koi hai kya?' Upar wali manzil se qadmon ki ahat aayi aur har kamre mein khamoshi chha gayi."
        ),
        StoryTemplate(
            title = "Imandari Ka Phal (Islamic)",
            category = "Islamic History",
            minutes = 30,
            ratio = "9:16",
            mood = VoiceMood.ISLAMIC,
            story = "Assalam o Alaikum dosto! Aaj hum imandari aur sabr ki aik khoobsurat Islami kahani sunain gay. Ek nek tajir rozana fajr ke baad apni dukan kholta tha aur hamesha sach bolta tha. Usne apne bete se kaha, 'Beta, rizq mein barkat sirf imandari aur Allah par bharosay se aati hai.' Uski sachai ne poore shehar ke dilon ko jeet liya."
        )
    )

    fun clipCountForMinutes(minutes: Int): Int {
        val totalSeconds = minutes * 60
        return ceil(totalSeconds.toDouble() / CLIP_DURATION_SECONDS).toInt()
    }

    /**
     * Mirrors the backend `splitStory(story, count)` algorithm:
     * Splits sentences on [.!?] and distributes them modulo `count`.
     */
    fun previewScenes(story: String, minutes: Int): List<String> {
        val trimmed = story.trim()
        if (trimmed.isEmpty()) return emptyList()

        val count = clipCountForMinutes(minutes)
        val regex = Regex("[^.!?]+[.!?]?")
        val sentences = regex.findAll(trimmed)
            .map { it.value.trim() }
            .filter { it.isNotEmpty() }
            .toList()
            .ifEmpty { listOf(trimmed) }

        val buckets = Array(count) { mutableListOf<String>() }
        sentences.forEachIndexed { index, sentence ->
            buckets[index % count].add(sentence)
        }

        return buckets.mapIndexed { index, list ->
            val body = list.joinToString(" ").ifBlank { "(Scene visual continuation in Roman Urdu)" }
            "Scene ${index + 1} of $count: $body"
        }
    }
}
