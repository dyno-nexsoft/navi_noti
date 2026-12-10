package com.dyno.navi_noti

import com.dyno.navi_noti.data.diagnostics.DiagnosticsLog
import com.dyno.navi_noti.data.diagnostics.MapsNotificationSample
import org.junit.Assert.assertEquals
import org.junit.Test

class DiagnosticsLogTest {

    private fun sample(text: String, header: String = "h") = MapsNotificationSample(header = header, title = "100 m", text = text)

    @Test
    fun recordsNothingWhileDisabled() {
        val log = DiagnosticsLog(isEnabled = { false })
        log.record(sample("Rẽ trái"))
        assertEquals(0, log.size.value)
    }

    @Test
    fun skipsConsecutiveDuplicatesAndKeepsNewest() {
        val log = DiagnosticsLog(isEnabled = { true }, capacity = 2)
        log.record(sample("Rẽ trái", header = "a"))
        log.record(sample("Rẽ trái", header = "b")) // chỉ khác header: coi là trùng
        log.record(sample("Rẽ phải"))
        log.record(sample("Đi thẳng"))

        assertEquals(2, log.size.value)
        val exported = MapsNotificationSample.decodeAll(log.export("test"))
        assertEquals(listOf("Rẽ phải", "Đi thẳng"), exported.map { it.text })
    }

    @Test
    fun clearEmptiesLog() {
        val log = DiagnosticsLog(isEnabled = { true })
        log.record(sample("Rẽ trái"))
        log.clear()
        assertEquals(0, log.size.value)
        assertEquals(emptyList<MapsNotificationSample>(), MapsNotificationSample.decodeAll(log.export("x")))
    }
}
