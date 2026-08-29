package com.reolinktv.adapter.updates

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.io.File

class Sha256Spec : StringSpec({

    "hashes file contents" {
        val file = File.createTempFile("sha256", ".tmp")
        try {
            file.writeText("hello")
            Sha256.of(file) shouldBe "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824"
        } finally {
            file.delete()
        }
    }
})
