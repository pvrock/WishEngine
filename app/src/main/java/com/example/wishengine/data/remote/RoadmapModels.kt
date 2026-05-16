package com.example.wishengine.data.remote

// Data contract sent to the server when requesting a plan from a video
data class WishRequest(
    val userId: String,
    val localVideoPath: String // The server will match this tracking reference
)

// The schema matching the 6-10 sequential task roadmaps returned by Claude
data class TaskDto(
    val id: String,
    val taskOrder: Int,
    val title: String,
    val description: String,
    val points: Int
)

data class RoadmapResponse(
    val wishId: String,
    val success: Boolean,
    val tasks: List<TaskDto>
)