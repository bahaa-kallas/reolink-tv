package com.reolinktv.core.domain.credentials

import com.reolinktv.core.domain.model.CredentialId
import com.reolinktv.core.domain.model.CredentialPair
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

private val c1 = CredentialPair(CredentialId("1"), "admin", "p1")
private val c2 = CredentialPair(CredentialId("2"), "admin", "p2")
private val c3 = CredentialPair(CredentialId("3"), "admin", "p3")

class CredentialOrderingSpec : StringSpec({

    "puts the previously successful credential first" {
        CredentialOrdering.order(listOf(c1, c2, c3), CredentialId("2")) shouldBe listOf(c2, c1, c3)
    }

    "keeps the original order when there is no known-working credential" {
        CredentialOrdering.order(listOf(c1, c2, c3), null) shouldBe listOf(c1, c2, c3)
    }

    "ignores a known-working id that is not in the list" {
        CredentialOrdering.order(listOf(c1, c2), CredentialId("missing")) shouldBe listOf(c1, c2)
    }
})
