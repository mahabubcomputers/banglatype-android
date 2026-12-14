package com.banglatype.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SmartPredictor(private val context: Context) {

    private val userWordsFile = File(context.filesDir, "user_custom_dict.json")
    private val userWords = mutableSetOf<String>()

    // সাধারণ বাংলা বাক্যের পরবর্তী শব্দ অনুমান (Bigram Prediction)
    private val nextWordMap = mapOf(
        "আমি" to listOf("ভালো", "বাংলাদেশ", "এখন"),
        "কেমন" to listOf("আছেন", "আছো", "আছে"),
        "ভালো" to listOf("আছি", "আছেন", "লাগছে"),
        "ধন্যবাদ" to listOf("ভাই", "আপনাকে", "বন্ধু"),
        "আসসালামু" to listOf("আলাইকুম"),
        "বাংলাদেশ" to listOf("আমার", "জিন্দাবাদ", "একটি"),
        "How" to listOf("are", "is", "much"),
        "Thank" to listOf("you", "you!"),
        "Good" to listOf("morning", "night", "job")
    )

    init {
        loadUserDictionary()
    }

    // স্পেস চাপার পর আগের শব্দের ওপর ভিত্তি করে পরবর্তী শব্দ সাজেস্ট করবে
    fun predictNextWords(previousWord: String): List<String> {
        val clean = previousWord.trim()
        return nextWordMap[clean] ?: listOf("আমি", "ধন্যবাদ", "ভালো")
    }

    // ইউজারের টাইপ করা নতুন শব্দ ডিকশনারিতে যোগ ও সেভ করা
    fun addUserWord(word: String) {
        val clean = word.trim()
        if (clean.length > 1 && userWords.add(clean)) {
            saveUserDictionary()
        }
    }

    fun getAllUserWords(): List<String> = userWords.toList().sorted()

    fun deleteUserWord(word: String) {
        if (userWords.remove(word)) {
            saveUserDictionary()
        }
    }

    private fun saveUserDictionary() {
        try {
            val arr = JSONArray()
            userWords.forEach { arr.put(it) }
            userWordsFile.writeText(arr.toString())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadUserDictionary() {
        try {
            if (userWordsFile.exists()) {
                val arr = JSONArray(userWordsFile.readText())
                for (i in 0 until arr.length()) {
                    userWords.add(arr.getString(i))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
