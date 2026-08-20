package com.reolinktv.core.domain.version

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class VersionSpec : StringSpec({

    "compares numeric segments numerically" {
        (Version("0.10.0") > Version("0.2.0")) shouldBe true
        (Version("1.0.0") > Version("0.9.9")) shouldBe true
        (Version("1.2.3") > Version("1.2.2")) shouldBe true
    }

    "treats missing trailing segments as zero" {
        (Version("1.2").compareTo(Version("1.2.0"))) shouldBe 0
    }

    "strips a leading v from tags" {
        Version.fromTag("v0.1.0").value shouldBe "0.1.0"
        (Version.fromTag("v0.2.0") > Version.fromTag("v0.1.0")) shouldBe true
    }
})
