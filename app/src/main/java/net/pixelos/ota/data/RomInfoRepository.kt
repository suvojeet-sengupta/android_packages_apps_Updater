/*
 * SPDX-FileCopyrightText: 2026 PixelOS
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalSerializationApi::class)

package net.pixelos.ota.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonIgnoreUnknownKeys
import net.pixelos.ota.R
import net.pixelos.ota.deviceinfo.DeviceInfoUtils
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * What the maintainer publishes about the ROM next to the update feed: who
 * maintains it, where to donate, useful links and a notice. The screen shows
 * it whether or not an update is offered.
 */
@Suppress("PROVIDED_RUNTIME_TOO_LOW")
@Serializable
@JsonIgnoreUnknownKeys
data class RomInfo(
    @SerialName("maintainer") val maintainer: String = "",
    @SerialName("maintainer_url") val maintainerUrl: String = "",
    @SerialName("donate_url") val donateUrl: String = "",
    @SerialName("notice") val notice: String = "",
    @SerialName("links") val links: List<RomInfoLink> = emptyList(),
) {
    val isEmpty: Boolean
        get() = maintainer.isBlank() && donateUrl.isBlank() &&
                notice.isBlank() && links.isEmpty()
}

@Suppress("PROVIDED_RUNTIME_TOO_LOW")
@Serializable
@JsonIgnoreUnknownKeys
data class RomInfoLink(
    @SerialName("title") val title: String,
    @SerialName("url") val url: String,
)

class RomInfoRepository(private val context: Context) {
    private val client = OkHttpClient.Builder()
        .callTimeout(10, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchRomInfo(): RomInfo = withContext(Dispatchers.IO) {
        val device = DeviceInfoUtils.device
        val branch = DeviceInfoUtils.otaBranch
        require(device.isNotBlank()) { "Missing ro.custom.device" }
        require(branch.isNotBlank()) { "Missing net.pixelos.version" }

        val url = context.getString(R.string.rom_info_url)
            .replace("{branch}", branch)
            .replace("{device}", device)
        require(url.startsWith("https://")) { "ROM info URL must use HTTPS" }

        val body = client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            // No file published: nothing to show.
            if (response.code == 404) return@withContext RomInfo()
            if (!response.isSuccessful) {
                throw IOException("Unexpected ROM info HTTP status: ${response.code}")
            }
            val responseBody = response.body ?: throw IOException("Empty ROM info response")
            val source = responseBody.source()
            if (source.request(MAX_RESPONSE_BYTES + 1)) {
                throw IOException("ROM info exceeds $MAX_RESPONSE_BYTES bytes")
            }
            source.buffer.readByteArray().decodeToString()
        }

        json.decodeFromString<RomInfo>(body).sanitized()
    }

    // Only https links are opened; anything else in the file is dropped.
    private fun RomInfo.sanitized() = copy(
        maintainer = maintainer.trim(),
        maintainerUrl = maintainerUrl.trim().takeIf { isHttps(it) }.orEmpty(),
        donateUrl = donateUrl.trim().takeIf { isHttps(it) }.orEmpty(),
        notice = notice.trim(),
        links = links
            .filter { it.title.isNotBlank() && isHttps(it.url) }
            .map { it.copy(title = it.title.trim(), url = it.url.trim()) }
            .take(MAX_LINKS),
    )

    private fun isHttps(url: String) = runCatching {
        URI(url.trim()).scheme.equals("https", ignoreCase = true)
    }.getOrDefault(false)

    private companion object {
        const val MAX_RESPONSE_BYTES = 64L * 1024L
        const val MAX_LINKS = 6
    }
}
