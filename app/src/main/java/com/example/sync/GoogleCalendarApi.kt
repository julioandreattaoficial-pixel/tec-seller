package com.example.sync

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class CalendarDateTimeDto(
    val date: String? = null,
    val dateTime: String? = null,
    val timeZone: String? = null,
)

@JsonClass(generateAdapter = true)
data class CalendarReminderOverrideDto(
    val method: String = "popup",
    val minutes: Int,
)

@JsonClass(generateAdapter = true)
data class CalendarRemindersDto(
    val useDefault: Boolean = false,
    val overrides: List<CalendarReminderOverrideDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class CalendarExtendedPropertiesDto(
    @Json(name = "private") val privateProps: Map<String, String> = emptyMap(),
)

@JsonClass(generateAdapter = true)
data class CalendarEventRequestDto(
    val summary: String,
    val description: String,
    val location: String? = null,
    val start: CalendarDateTimeDto,
    val end: CalendarDateTimeDto,
    val reminders: CalendarRemindersDto,
    val extendedProperties: CalendarExtendedPropertiesDto,
)

@JsonClass(generateAdapter = true)
data class CalendarEventResponseDto(
    val id: String,
    val summary: String? = null,
    val htmlLink: String? = null,
)

@JsonClass(generateAdapter = true)
data class CalendarEventsListResponseDto(
    val items: List<CalendarEventResponseDto> = emptyList(),
)

interface GoogleCalendarApi {
    @GET("calendars/primary/events")
    suspend fun findByExtendedProperty(
        @Header("Authorization") bearerAuth: String,
        @Query("privateExtendedProperty") privateExtendedProperty: String,
        @Query("maxResults") maxResults: Int = 1,
    ): Response<CalendarEventsListResponseDto>

    @POST("calendars/primary/events")
    suspend fun insertEvent(
        @Header("Authorization") bearerAuth: String,
        @Body body: CalendarEventRequestDto,
    ): Response<CalendarEventResponseDto>

    @PATCH("calendars/primary/events/{eventId}")
    suspend fun patchEvent(
        @Header("Authorization") bearerAuth: String,
        @Path("eventId") eventId: String,
        @Body body: CalendarEventRequestDto,
    ): Response<CalendarEventResponseDto>

    @DELETE("calendars/primary/events/{eventId}")
    suspend fun deleteEvent(
        @Header("Authorization") bearerAuth: String,
        @Path("eventId") eventId: String,
    ): Response<Unit>
}
