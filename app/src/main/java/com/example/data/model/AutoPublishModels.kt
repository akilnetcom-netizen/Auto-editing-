package com.example.data.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class SocialPlatform(val id: String, val label: String) {
    YOUTUBE("youtube", "YouTube"),
    FACEBOOK("facebook", "Facebook Page")
}

enum class YouTubePrivacy(val apiValue: String) {
    PUBLIC("public"),
    UNLISTED("unlisted"),
    PRIVATE("private")
}

data class FacebookPageOption(
    val pageId: String,
    val pageName: String,
    val pageAccessToken: String,
    val pictureUrl: String? = null
)

data class AutoPublishSettings(
    val quickSendYouTubeApp: Boolean = false,
    val quickSendFacebookApp: Boolean = false,
    val youTubeConnected: Boolean = false,
    val youTubeChannelName: String? = null,
    val youTubeChannelId: String? = null,
    val facebookConnected: Boolean = false,
    val facebookPageName: String? = null,
    val facebookPageId: String? = null,
    val autoPublishYouTube: Boolean = false,
    val autoPublishFacebook: Boolean = false,
    val skipGallerySave: Boolean = false,
    val deleteTempAfterPublish: Boolean = true,
    val youTubePrivacy: YouTubePrivacy = YouTubePrivacy.PUBLIC,
    val titlePrefix: String = ""
) {
    val hasAnyAutoPublishTarget: Boolean
        get() = (autoPublishYouTube && youTubeConnected) || (autoPublishFacebook && facebookConnected)

    val hasAnyQuickSendTarget: Boolean
        get() = quickSendYouTubeApp || quickSendFacebookApp

    val shouldSkipGallerySave: Boolean
        get() = skipGallerySave && (hasAnyAutoPublishTarget || hasAnyQuickSendTarget)
}

enum class UploadJobState {
    QUEUED,
    UPLOADING,
    PUBLISHED,
    FAILED
}

data class SocialUploadJobStatus(
    val jobId: String,
    val platform: SocialPlatform,
    val clipTitle: String,
    val progressPercent: Int = 0,
    val state: UploadJobState = UploadJobState.QUEUED,
    val publishedUrl: String? = null,
    val errorMessage: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
)

object SocialUploadStatusBus {
    private val _jobs = MutableStateFlow<List<SocialUploadJobStatus>>(emptyList())
    val jobs: StateFlow<List<SocialUploadJobStatus>> = _jobs.asStateFlow()

    fun upsertJob(status: SocialUploadJobStatus) {
        _jobs.update { current ->
            val filtered = current.filterNot { it.jobId == status.jobId }
            (listOf(status) + filtered).take(8)
        }
    }

    fun dismissCompleted() {
        _jobs.update { current ->
            current.filter { it.state == UploadJobState.QUEUED || it.state == UploadJobState.UPLOADING }
        }
    }
}
