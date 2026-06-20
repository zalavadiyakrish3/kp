package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SocialMediaOutput(
    val reel: ReelOutput,
    val post: PostOutput,
    val seo: SeoOutput
)

@JsonClass(generateAdapter = true)
data class ReelOutput(
    val image_direction: String,
    val title: String,
    val points: List<String>,
    val cta: String
)

@JsonClass(generateAdapter = true)
data class PostOutput(
    val title: String,
    val paragraph: String
)

@JsonClass(generateAdapter = true)
data class SeoOutput(
    val keywords: List<String>,
    val hashtags: List<String>
)
