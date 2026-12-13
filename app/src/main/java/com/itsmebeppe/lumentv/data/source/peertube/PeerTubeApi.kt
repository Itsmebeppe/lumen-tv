package com.itsmebeppe.lumentv.data.source.peertube

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** API REST publique PeerTube : https://docs.joinpeertube.org/api-rest-reference.html */
interface PeerTubeApi {
    @GET("api/v1/videos")
    suspend fun videos(
        @Query("sort") sort: String,
        @Query("start") start: Int = 0,
        @Query("count") count: Int = 24,
        @Query("nsfw") nsfw: String = "false",
        @Query("isLive") isLive: Boolean = false,
    ): PtPage<PtVideo>

    @GET("api/v1/search/videos")
    suspend fun search(
        @Query("search") query: String,
        @Query("start") start: Int = 0,
        @Query("count") count: Int = 24,
        @Query("nsfw") nsfw: String = "false",
    ): PtPage<PtVideo>

    @GET("api/v1/videos/{id}")
    suspend fun video(@Path("id") id: String): PtVideoDetails

    @GET("api/v1/videos/{id}/captions")
    suspend fun captions(@Path("id") id: String): PtPage<PtCaption>

    @GET("api/v1/video-channels/{handle}")
    suspend fun channel(@Path("handle") handle: String): PtChannel

    @GET("api/v1/video-channels/{handle}/videos")
    suspend fun channelVideos(
        @Path("handle") handle: String,
        @Query("sort") sort: String = "-publishedAt",
        @Query("start") start: Int = 0,
        @Query("count") count: Int = 48,
    ): PtPage<PtVideo>
}
