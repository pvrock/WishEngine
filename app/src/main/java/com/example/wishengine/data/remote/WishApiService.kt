package com.example.wishengine.data.remote

import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface WishApiService {

    @POST("api/wishes/generate-roadmap")
    suspend fun generateRoadmap(
        @Header("Authorization") bearerToken: String,
        @Body request: WishRequest
    ): RoadmapResponse
}