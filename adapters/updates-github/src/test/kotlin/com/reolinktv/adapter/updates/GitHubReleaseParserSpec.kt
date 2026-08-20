package com.reolinktv.adapter.updates

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class GitHubReleaseParserSpec : StringSpec({

    "parses releases and picks the apk asset" {
        val body = """
            [
              {
                "tag_name": "v0.2.0",
                "name": "v0.2.0",
                "body": "new features",
                "prerelease": false,
                "draft": false,
                "published_at": "2025-08-20T12:00:00Z",
                "assets": [
                  { "name": "app-debug.apk", "browser_download_url": "https://example.com/app-debug.apk" }
                ]
              },
              {
                "tag_name": "v0.1.0",
                "name": null,
                "body": null,
                "prerelease": false,
                "draft": false,
                "published_at": "2025-08-01T12:00:00Z",
                "assets": [
                  { "name": "app-debug.apk", "browser_download_url": "https://example.com/old.apk" }
                ]
              }
            ]
        """.trimIndent()

        val releases = GitHubReleaseParser.parse(body)

        releases.map { it.tag } shouldBe listOf("v0.2.0", "v0.1.0")
        releases[0].version shouldBe "0.2.0"
        releases[0].apkUrl shouldBe "https://example.com/app-debug.apk"
        releases[0].notes shouldBe "new features"
        releases[0].publishedAt shouldBe "2025-08-20T12:00:00Z"
    }

    "skips drafts and releases without an apk" {
        val body = """
            [
              { "tag_name": "v0.1.0", "draft": true, "assets": [
                  { "name": "app-debug.apk", "browser_download_url": "https://example.com/a.apk" }
                ] },
              { "tag_name": "v0.2.0", "draft": false, "assets": [] },
              { "tag_name": "v0.3.0", "draft": false, "assets": [
                  { "name": "app-debug.apk", "browser_download_url": "https://example.com/b.apk" }
                ] }
            ]
        """.trimIndent()

        GitHubReleaseParser.parse(body).map { it.tag } shouldBe listOf("v0.3.0")
    }

    "returns an empty list for invalid json" {
        GitHubReleaseParser.parse("not json").shouldBe(emptyList())
    }
})
