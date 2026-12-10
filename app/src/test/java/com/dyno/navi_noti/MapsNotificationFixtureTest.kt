package com.dyno.navi_noti

import com.dyno.navi_noti.data.diagnostics.MapsNotificationSample
import com.dyno.navi_noti.service.parser.GoogleMapsNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/// Chạy parser qua mọi mẫu notification thật trong resources/fixtures. Khi Maps đổi format, thêm mẫu mới
/// (lấy từ log chẩn đoán) vào file fixture thay vì viết thêm test bằng tay.
class MapsNotificationFixtureTest {

    private val samples: List<MapsNotificationSample> by lazy {
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream(FIXTURE)) { "Thiếu $FIXTURE" }
        MapsNotificationSample.decodeAll(stream.bufferedReader(Charsets.UTF_8).use { it.readText() })
    }

    @Test
    fun fixtureFileIsNotEmpty() {
        assertTrue(samples.size >= 10)
    }

    @Test
    fun parserMatchesEveryFixture() {
        val failures = samples.mapNotNull { sample ->
            val step = GoogleMapsNotificationParser.parse(
                sample.title,
                sample.text,
                sample.subText,
                sample.extras,
                sample.iconManeuver
            )
            val actual = MapsNotificationSample.Expectation.of(step)
            val expected = sample.expected
            val mismatches = listOfNotNull(
                mismatch("maneuver", expected.maneuver, actual.maneuver),
                mismatch("action", expected.action, actual.action),
                mismatch("distance", expected.distance, actual.distance),
                mismatch("street", expected.street, actual.street),
                mismatch("destination", expected.destination, actual.destination)
            )
            mismatches.takeIf { it.isNotEmpty() }?.joinToString(prefix = "[${sample.header}] ")
        }
        assertEquals("Fixture lệch:\n" + failures.joinToString("\n"), emptyList<String>(), failures)
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val encoded = samples.joinToString("\n") { it.encode() }
        assertEquals(samples, MapsNotificationSample.decodeAll(encoded))
    }

    private fun mismatch(field: String, expected: Any?, actual: Any?): String? =
        if (expected != null && expected != actual) "$field: kỳ vọng '$expected' nhưng là '$actual'" else null

    private companion object {
        const val FIXTURE = "fixtures/maps_notifications.txt"
    }
}
