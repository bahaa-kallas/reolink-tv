package com.reolinktv.core.update

import com.reolinktv.core.update.model.ReleaseInfo

/**
 * Lists available app releases. Implementation owns the remote source.
 */
interface AppReleaseProvider {
    suspend fun listReleases(): List<ReleaseInfo>
}