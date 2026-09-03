package com.reolinktv.adapter.video

import com.reolinktv.core.credentials.CredentialPair
import java.net.URLEncoder

object RtspStreams {

    const val RTSP_PORT = 554

    /**
     * Returns a playable RTSP URL. When [credential] is null (an open camera)
     * the URL is returned unchanged; otherwise the username/password is injected
     * into the URL's userinfo.
     */
    fun withCredentials(url: String, credential: CredentialPair?): String {
        if (credential == null) return url
        val user = URLEncoder.encode(credential.username, Charsets.UTF_8.name())
        val pass = URLEncoder.encode(credential.password, Charsets.UTF_8.name())
        return url.replaceFirst("rtsp://", "rtsp://$user:$pass@")
    }
}
