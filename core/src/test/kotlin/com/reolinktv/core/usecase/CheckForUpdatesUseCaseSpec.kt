package com.reolinktv.core.usecase

import com.reolinktv.core.logging.FakeLogger
import com.reolinktv.core.update.AppReleaseProvider
import com.reolinktv.core.update.CheckForUpdatesUseCase
import com.reolinktv.core.update.model.ReleaseInfo
import com.reolinktv.core.update.model.UpdateCheckResult
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

private fun release(tag: String, prerelease: Boolean = false) = ReleaseInfo(
    version = tag.removePrefix("v"),
    tag = tag,
    name = tag,
    notes = "",
    apkUrl = "https://example.com/app-debug.apk",
    prerelease = prerelease,
    publishedAt = null,
)

private class FakeAppReleaseProvider(private val releases: List<ReleaseInfo>) : AppReleaseProvider {
    override suspend fun listReleases(): List<ReleaseInfo> = releases
}

class CheckForUpdatesUseCaseSpec : StringSpec({

    "reports an update when the latest release is newer" {
        val source = FakeAppReleaseProvider(listOf(release("v0.1.0"), release("v0.2.0")))
        val result = CheckForUpdatesUseCase(source, FakeLogger()).check("0.1.0")

        result.shouldBeInstanceOf<UpdateCheckResult.UpdateAvailable>()
        result.release.tag shouldBe "v0.2.0"
    }

    "reports up to date when the latest release is not newer" {
        val source = FakeAppReleaseProvider(listOf(release("v0.1.0")))
        CheckForUpdatesUseCase(
            source,
            FakeLogger()
        ).check("0.1.0") shouldBe UpdateCheckResult.UpToDate
    }

    "ignores prereleases when choosing the latest" {
        val source = FakeAppReleaseProvider(listOf(release("v0.1.0"), release("v0.2.0-rc1", prerelease = true)))
        val result = CheckForUpdatesUseCase(source, FakeLogger()).check("0.0.9")

        result.shouldBeInstanceOf<UpdateCheckResult.UpdateAvailable>()
        result.release.tag shouldBe "v0.1.0"
    }

    "reports no releases when the list is empty" {
        CheckForUpdatesUseCase(
            FakeAppReleaseProvider(emptyList()),
            FakeLogger()
        ).check("0.1.0") shouldBe
            UpdateCheckResult.NoReleases
    }
})
