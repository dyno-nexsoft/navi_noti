package com.dyno.navi_noti.data.diagnostics

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/// Ghi lại các notification Maps gần nhất khi người dùng bật chẩn đoán, để gửi kèm khi báo lỗi.
/// Chỉ giữ trong bộ nhớ (mất khi tắt app), không tự gửi đi đâu; người dùng chủ động chia sẻ.
class DiagnosticsLog(
    private val isEnabled: () -> Boolean,
    private val capacity: Int = DEFAULT_CAPACITY
) {

    private val samples = ArrayDeque<MapsNotificationSample>()
    private val _size = MutableStateFlow(0)
    val size: StateFlow<Int> = _size.asStateFlow()

    /// Bỏ qua mẫu trùng với mẫu ngay trước (Maps gửi lại cùng nội dung rất thường xuyên)
    @Synchronized
    fun record(sample: MapsNotificationSample) {
        if (!isEnabled()) return
        val last = samples.lastOrNull()
        if (last != null && last.copy(header = null) == sample.copy(header = null)) return
        samples.addLast(sample)
        while (samples.size > capacity) samples.removeFirst()
        _size.value = samples.size
    }

    @Synchronized
    fun export(header: String): String = buildString {
        // Khối đầu chỉ có chú thích nên decodeAll() bỏ qua, các khối sau là mẫu dùng được làm fixture
        appendLine("# $header")
        appendLine(MapsNotificationSample.SEPARATOR)
        samples.forEach { appendLine(it.encode()) }
    }

    @Synchronized
    fun clear() {
        samples.clear()
        _size.value = 0
    }

    private companion object {
        const val DEFAULT_CAPACITY = 60
    }
}
