package com.flxrs.dankchat.preferences.tools

import com.flxrs.dankchat.data.toUserNames
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class ToolsSettings(
    val uploaderConfig: ImageUploaderConfig = ImageUploaderConfig.DEFAULT,
    val ttsEnabled: Boolean = false,
    val ttsPlayMode: TTSPlayMode = TTSPlayMode.Queue,
    val ttsMessageFormat: TTSMessageFormat = TTSMessageFormat.UserAndMessage,
    val ttsForceEnglish: Boolean = false,
    val ttsIgnoreUrls: Boolean = false,
    val ttsIgnoreEmotes: Boolean = false,
    val ttsIgnoreCommands: Boolean = false,
    val ttsIgnoreUserNameNumbers: Boolean = false,
    val ttsVolume: Float = 1.0f,
    val ttsAudioDucking: Boolean = false,
    val ttsUserIgnoreList: Set<String> = emptySet(),
) {
    @Transient
    val ttsUserNameIgnores = ttsUserIgnoreList.toUserNames()
}

@Serializable
data class ImageUploaderConfig(
    val uploadUrl: String,
    val formField: String,
    val headers: String?,
    val imageLinkPattern: String?,
    val deletionLinkPattern: String?,
) {
    @Transient
    val parsedHeaders: List<Pair<String, String>> =
        headers
            ?.split(";")
            ?.mapNotNull {
                val splits =
                    runCatching {
                        it.split(":", limit = 2)
                    }.getOrElse { return@mapNotNull null }

                when {
                    splits.size != 2 -> null
                    else -> Pair(splits[0].trim(), splits[1].trim())
                }
            }.orEmpty()

    val isCustom: Boolean
        get() = this != DEFAULT

    companion object {
        val DEFAULT =
            ImageUploaderConfig(
                uploadUrl = "https://kappalol.com/api/upload",
                formField = "file",
                headers = null,
                imageLinkPattern = "{link}",
                deletionLinkPattern = "{delete}",
            )
    }
}

enum class TTSPlayMode {
    Queue,
    Newest,
}

enum class TTSMessageFormat {
    Message,
    UserAndMessage,
}
