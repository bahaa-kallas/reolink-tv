package com.reolinktv.adapter.updates

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class GitHubReleaseParserSpec : StringSpec({

    "parses a release with versionCode, single apk asset and digest" {
        val body = """
            {
              "tag_name": "v0.3.4",
              "name": "v0.3.4",
              "body": "Android-Version-Code: 8\nAndroid-Version-Name: 0.3.4\n\nsome human notes",
              "prerelease": false,
              "draft": false,
              "published_at": "2025-08-20T12:00:00Z",
              "assets": [
                { "name": "reolink-tv-v0.3.4.apk", "browser_download_url": "https://example.com/reolink-tv-v0.3.4.apk", "digest": "sha256:abc123" }
              ]
            }
        """.trimIndent()

        val release = GitHubReleaseParser.parseRelease(body)!!

        release.tag shouldBe "v0.3.4"
        release.version shouldBe "0.3.4"
        release.versionCode shouldBe 8L
        release.apkUrl shouldBe "https://example.com/reolink-tv-v0.3.4.apk"
        release.apkSha256 shouldBe "abc123"
        release.notes shouldBe "some human notes"
        release.publishedAt shouldBe "2025-08-20T12:00:00Z"
    }

    "returns null when the body has no versionCode" {
        val body = """
            { "tag_name": "v0.3.4", "draft": false, "body": "no metadata", "assets": [
              { "name": "a.apk", "browser_download_url": "https://example.com/a.apk" }
            ] }
        """.trimIndent()

        GitHubReleaseParser.parseRelease(body) shouldBe null
    }

    "returns null for a draft release" {
        val body = """
            { "tag_name": "v0.3.4", "draft": true, "body": "Android-Version-Code: 8", "assets": [
              { "name": "a.apk", "browser_download_url": "https://example.com/a.apk" }
            ] }
        """.trimIndent()

        GitHubReleaseParser.parseRelease(body) shouldBe null
    }

    "returns null for a prerelease" {
        val body = """
            { "tag_name": "v0.4.0-rc1", "prerelease": true, "draft": false, "body": "Android-Version-Code: 9", "assets": [
              { "name": "a.apk", "browser_download_url": "https://example.com/a.apk" }
            ] }
        """.trimIndent()

        GitHubReleaseParser.parseRelease(body) shouldBe null
    }

    "returns null when there is no apk asset" {
        val body =
            """{ "tag_name": "v0.3.4", "draft": false, "body": "Android-Version-Code: 8", "assets": [] }"""

        GitHubReleaseParser.parseRelease(body) shouldBe null
    }

    "returns null when there is more than one apk asset" {
        val body = """
            { "tag_name": "v0.3.4", "draft": false, "body": "Android-Version-Code: 8", "assets": [
              { "name": "a.apk", "browser_download_url": "https://example.com/a.apk" },
              { "name": "b.apk", "browser_download_url": "https://example.com/b.apk" }
            ] }
        """.trimIndent()

        GitHubReleaseParser.parseRelease(body) shouldBe null
    }

    "returns null for invalid json" {
        GitHubReleaseParser.parseRelease("not json") shouldBe null
    }
})
