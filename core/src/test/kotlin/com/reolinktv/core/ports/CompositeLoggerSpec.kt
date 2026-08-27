package com.reolinktv.core.ports

import com.reolinktv.core.logging.CompositeLogger
import com.reolinktv.core.logging.LogObserver
import com.reolinktv.core.logging.model.LogEntry
import com.reolinktv.core.logging.model.LogLevel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlin.time.Clock
import kotlin.time.TestTimeSource
import kotlin.time.asClock

class CompositeLoggerSpec : StringSpec({
    // TODO, replace with a fixed timestamp
    val clock = TestTimeSource().asClock(Clock.System.now())

    "broadcasts each call to every registered observer" {
        val logger = CompositeLogger(clock)
        val received = mutableListOf<LogEntry>()
        logger.register { received += it }

        logger.info("T", "hello")
        logger.error("T", "boom", RuntimeException("x"))

        received.map { it.level } shouldContainExactly listOf(LogLevel.INFO, LogLevel.ERROR)
        received[0].tag shouldBe "T"
        received[0].message shouldBe "hello"
        received[1].throwable?.message shouldBe "x"
    }

    "stops broadcasting to an unregistered observer" {
        val logger = CompositeLogger(clock)
        val received = mutableListOf<LogEntry>()
        val observer = LogObserver { received += it }
        logger.register(observer)
        logger.unregister(observer)

        logger.debug("T", "ignored")

        received shouldBe emptyList<LogEntry>()
    }

    "keeps broadcasting when one observer throws" {
        val logger = CompositeLogger(clock)
        val received = mutableListOf<LogEntry>()
        logger.register { throw IllegalStateException("sink broken") }
        logger.register { received += it }

        logger.info("T", "still logged")

        received.single().message shouldBe "still logged"
    }
})
