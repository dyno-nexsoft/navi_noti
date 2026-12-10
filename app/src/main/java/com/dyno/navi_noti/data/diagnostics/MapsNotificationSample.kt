package com.dyno.navi_noti.data.diagnostics

import com.dyno.navi_noti.data.model.ManeuverType
import com.dyno.navi_noti.data.model.NavigationStep

/// Một notification Google Maps đã bóc text, kèm kết quả parser kỳ vọng.
/// Cùng một định dạng văn bản dùng cho log chẩn đoán (người dùng gửi khi báo lỗi) và fixture unit test,
/// nên log thật dán thẳng vào app/src/test/resources/fixtures/ là thành test hồi quy.
data class MapsNotificationSample(
    val header: String? = null,
    val title: String? = null,
    val text: String? = null,
    val subText: String? = null,
    val extras: List<String> = emptyList(),
    val iconManeuver: ManeuverType? = null,
    val expected: Expectation = Expectation()
) {
    data class Expectation(
        val maneuver: ManeuverType? = null,
        val action: String? = null,
        val distance: String? = null,
        val street: String? = null,
        val destination: Boolean? = null
    ) {
        companion object {
            fun of(step: NavigationStep?): Expectation = Expectation(
                maneuver = step?.maneuver,
                action = step?.action,
                distance = step?.distanceText,
                street = step?.streetName,
                destination = step?.isDestination
            )
        }
    }

    fun encode(): String = buildString {
        header?.let { appendLine("# ${escape(it)}") }
        title?.let { appendLine("title: ${escape(it)}") }
        text?.let { appendLine("text: ${escape(it)}") }
        subText?.let { appendLine("subText: ${escape(it)}") }
        extras.forEach { appendLine("extra: ${escape(it)}") }
        iconManeuver?.let { appendLine("icon: ${it.name}") }
        expected.maneuver?.let { appendLine("expect.maneuver: ${it.name}") }
        expected.action?.let { appendLine("expect.action: ${escape(it)}") }
        expected.distance?.let { appendLine("expect.distance: ${escape(it)}") }
        expected.street?.let { appendLine("expect.street: ${escape(it)}") }
        expected.destination?.let { appendLine("expect.destination: $it") }
        append(SEPARATOR)
    }

    companion object {
        const val SEPARATOR = "---"

        /// Đọc nhiều mẫu cách nhau bởi dòng "---"; dòng trống và khoá lạ được bỏ qua
        fun decodeAll(source: String): List<MapsNotificationSample> =
            source.lines()
                .fold(mutableListOf(mutableListOf<String>())) { blocks, line ->
                    if (line.trim() == SEPARATOR) blocks.add(mutableListOf()) else blocks.last().add(line)
                    blocks
                }
                .mapNotNull(::decodeBlock)

        private fun decodeBlock(lines: List<String>): MapsNotificationSample? {
            var sample = MapsNotificationSample()
            var expected = Expectation()
            var hasContent = false
            for (raw in lines) {
                val line = raw.trimEnd()
                if (line.isBlank()) continue
                if (line.startsWith("#")) {
                    sample = sample.copy(header = sample.header ?: unescape(line.removePrefix("#").trim()))
                    continue
                }
                val (key, value) = line.split(':', limit = 2).takeIf { it.size == 2 } ?: continue
                val v = unescape(value.removePrefix(" "))
                hasContent = true
                when (key.trim()) {
                    "title" -> sample = sample.copy(title = v)
                    "text" -> sample = sample.copy(text = v)
                    "subText" -> sample = sample.copy(subText = v)
                    "extra" -> sample = sample.copy(extras = sample.extras + v)
                    "icon" -> sample = sample.copy(iconManeuver = maneuverOf(v))
                    "expect.maneuver" -> expected = expected.copy(maneuver = maneuverOf(v))
                    "expect.action" -> expected = expected.copy(action = v)
                    "expect.distance" -> expected = expected.copy(distance = v)
                    "expect.street" -> expected = expected.copy(street = v)
                    "expect.destination" -> expected = expected.copy(destination = v.toBooleanStrictOrNull())
                }
            }
            return sample.copy(expected = expected).takeIf { hasContent }
        }

        private fun maneuverOf(name: String) = ManeuverType.entries.firstOrNull { it.name == name.trim() }

        private fun escape(value: String) = value.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "")

        private fun unescape(value: String): String {
            val out = StringBuilder(value.length)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '\\' && i + 1 < value.length) {
                    out.append(if (value[i + 1] == 'n') '\n' else value[i + 1])
                    i += 2
                } else {
                    out.append(c)
                    i++
                }
            }
            return out.toString()
        }
    }
}
