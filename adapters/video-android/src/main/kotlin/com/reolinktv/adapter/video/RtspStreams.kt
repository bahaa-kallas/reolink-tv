package com.reolinktv.adapter.video

import com.reolinktv.core.domain.model.CredentialPair
import java.net.URLEncoder

object RtspStreams {

    const val RTSP_PORT = 554

    private const val STREAM_PATH = "/h264Preview_01_sub"

    /** Builds the RTSP URL for a Reolink camera's sub (low-resolution) stream. */
    fun streamUrl(ip: String, credential: CredentialPair): String {
        val user = URLEncoder.encode(credential.username, Charsets.UTF_8.name())
        val pass = URLEncoder.encode(credential.password, Charsets.UTF_8.name())
        return "rtsp://$user:$pass@$ip:$RTSP_PORT$STREAM_PATH"
    }

    /** Credential-free URL for logging only — never contains username/password. */
    fun streamUrlForLogging(ip: String): String =
        "rtsp://$ip:$RTSP_PORT$STREAM_PATH"
}
