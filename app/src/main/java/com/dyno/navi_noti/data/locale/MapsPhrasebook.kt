package com.dyno.navi_noti.data.locale

import com.dyno.navi_noti.data.model.ManeuverType

/// Cụm từ Google Maps dùng trong notification dẫn đường của một ngôn ngữ.
/// Thêm ngôn ngữ mới = thêm một [MapsLanguage] vào [MapsPhrasebook.languages] (kèm mẫu notification thật
/// trong app/src/test/resources/fixtures/), không phải sửa logic parser.
data class MapsLanguage(
    val tag: String,
    /// Tiền tố câu hướng dẫn -> hành động rút gọn. Câu dài/cụ thể phải đứng trước câu ngắn hơn.
    val actionPrefixes: List<Pair<String, String>>,
    /// Regex câu "đi theo lối ra" của vòng xoay (không chứa nhóm bắt)
    val exitPatterns: List<String>,
    /// Từ nối trước tên đường sắp đi vào ("vào", "onto")
    val ontoWords: List<String>,
    /// Tiền tố chỉ hướng cần bỏ khỏi tên đường ("về phía", "toward")
    val towardPrefixes: List<String>,
    /// Cụm từ báo đã đến nơi, so khớp chuỗi con trên văn bản viết thường
    val arrivalPhrases: List<String>,
    /// Cụm từ báo đã đến nơi cần khớp nguyên từ (regex, đặt trong \b...\b)
    val arrivalWords: List<String> = emptyList(),
    /// Từ đứng trước tên điểm đến trong câu "đã đến ..." ("tại", "at")
    val destinationMarkers: List<String>,
    /// Từ khoá nhận diện loại thao tác; thứ tự xét giữa các loại do [MapsPhrasebook.maneuverMatchOrder] quyết định
    val maneuverKeywords: Map<ManeuverType, List<String>>
)

object MapsPhrasebook {

    val vietnamese = MapsLanguage(
        tag = "vi",
        actionPrefixes = listOf(
            "Rẽ trái vào" to "Rẽ trái",
            "Rẽ phải vào" to "Rẽ phải",
            "Rẽ chếch sang trái vào" to "Rẽ chếch sang trái",
            "Rẽ chếch sang phải vào" to "Rẽ chếch sang phải",
            "Đi chếch sang trái vào" to "Rẽ chếch sang trái",
            "Đi chếch sang phải vào" to "Rẽ chếch sang phải",
            // Maps 26.49: "Chếch sang phải vào Phạm Ngũ Lão"
            "Chếch sang trái vào" to "Rẽ chếch sang trái",
            "Chếch sang phải vào" to "Rẽ chếch sang phải",
            "Rẽ gắt sang trái vào" to "Rẽ gắt sang trái",
            "Rẽ gắt sang phải vào" to "Rẽ gắt sang phải",
            "Quay đầu tại" to "Quay đầu",
            "Quay đầu vào" to "Quay đầu",
            "Giữ bên trái vào" to "Giữ bên trái",
            "Giữ bên phải vào" to "Giữ bên phải",
            "Đi thẳng về phía" to "Đi thẳng",
            "Đi tiếp trên" to "Đi thẳng",
            "Đi thẳng trên" to "Đi thẳng",
            "Đi về hướng" to "Đi thẳng",
            // Maps 26.49 qua vòng xoay có tên: "Tại Công Trường Quách Thị Trang, tiếp tục vào Trần Hưng Đạo"
            "Tiếp tục vào" to "Đi thẳng",
            "Nhập làn vào" to "Nhập làn",
            // Maps 26.49 chèn địa danh: "Rẽ trái sau <địa danh> (ở bên trái) vào Võ Văn Tần"
            "Rẽ trái" to "Rẽ trái",
            "Rẽ phải" to "Rẽ phải",
            // Bước đầu chuyến đi: "Hướng về Nguyễn Du". Đặt sau các tiền tố rẽ vì được tìm ở bất kỳ vị trí nào
            "Hướng về" to "Đi thẳng",
            "Đã đến nơi" to "Đã đến nơi",
            "Bạn đã đến" to "Đã đến nơi"
        ),
        exitPatterns = listOf("""Đi theo lối ra(?:\s+thứ\s+\d+)?"""),
        // "Đi về hướng Tây Nam lên Đ. Hàn Thuyên": "lên" nối hướng đi với tên đường
        ontoWords = listOf("vào", "lên"),
        towardPrefixes = listOf("về phía", "hướng về"),
        // Maps 26.49 kết thúc chuyến bằng "Đang đến" + "<địa chỉ>" và giữ nguyên notification đó
        arrivalPhrases = listOf("đã đến nơi", "bạn đã đến", "đến đích", "đã tới nơi", "đang đến"),
        destinationMarkers = listOf("đến", "đích", "tại"),
        maneuverKeywords = mapOf(
            ManeuverType.DESTINATION to listOf("đến nơi", "đích"),
            ManeuverType.U_TURN to listOf("quay đầu", "quay lại"),
            ManeuverType.ROUNDABOUT to listOf("vòng xuyến", "vòng xoay", "lối ra"),
            ManeuverType.SLIGHT_LEFT to listOf("chếch sang trái", "chếch trái", "rẽ nhẹ sang trái"),
            ManeuverType.SLIGHT_RIGHT to listOf("chếch sang phải", "chếch phải", "rẽ nhẹ sang phải"),
            ManeuverType.SHARP_LEFT to listOf("gắt sang trái", "gắt trái", "rẽ ngoặt trái"),
            ManeuverType.SHARP_RIGHT to listOf("gắt sang phải", "gắt phải", "rẽ ngoặt phải"),
            ManeuverType.KEEP_LEFT to listOf("giữ bên trái", "đi bên trái", "đi về bên trái", "giữ làn trái"),
            ManeuverType.KEEP_RIGHT to listOf("giữ bên phải", "đi bên phải", "đi về bên phải", "giữ làn phải"),
            ManeuverType.TURN_LEFT to listOf("trái"),
            ManeuverType.TURN_RIGHT to listOf("phải"),
            ManeuverType.STRAIGHT to listOf("thẳng", "tiếp tục", "đi tiếp"),
            ManeuverType.WAITING to listOf("chờ")
        )
    )

    val english = MapsLanguage(
        tag = "en",
        actionPrefixes = listOf(
            "Turn left onto" to "Turn left",
            "Turn right onto" to "Turn right",
            "Turn left" to "Turn left",
            "Turn right" to "Turn right",
            "Slight left onto" to "Slight left",
            "Slight right onto" to "Slight right",
            "Sharp left onto" to "Sharp left",
            "Sharp right onto" to "Sharp right",
            "Make a U-turn onto" to "U-turn",
            "Make a U-turn at" to "U-turn",
            "Keep left onto" to "Keep left",
            "Keep right onto" to "Keep right",
            "Continue onto" to "Continue straight",
            "Continue on" to "Continue straight",
            "Head south on" to "Continue straight",
            "Head north on" to "Continue straight",
            "Head east on" to "Continue straight",
            "Head west on" to "Continue straight",
            "Head northeast on" to "Continue straight",
            "Head northwest on" to "Continue straight",
            "Head southeast on" to "Continue straight",
            "Head southwest on" to "Continue straight",
            // Bước đầu chuyến đi trong Maps 26.49: "Head toward Lê Thánh Tôn"
            "Head toward" to "Continue straight",
            "Merge onto" to "Merge",
            "You have arrived" to "Arrived",
            "Arrived at" to "Arrived"
        ),
        exitPatterns = listOf("""Take exit(?:\s+\d+)?""", """Take the\s+\w+\s+exit"""),
        ontoWords = listOf("onto"),
        towardPrefixes = listOf("toward", "towards"),
        arrivalPhrases = emptyList(),
        // Maps 26.49 kết thúc chuyến bằng "Arriving" + "at <địa chỉ>" và giữ nguyên notification đó,
        // không bao giờ chuyển sang "You have arrived"
        arrivalWords = listOf("arrived", "you've arrived", "you arrived", "destination reached", "arriving"),
        destinationMarkers = listOf("at"),
        maneuverKeywords = mapOf(
            ManeuverType.DESTINATION to listOf("arrived", "destination"),
            ManeuverType.U_TURN to listOf("u-turn", "u turn", "make a u"),
            ManeuverType.ROUNDABOUT to listOf("roundabout", "exit"),
            ManeuverType.SLIGHT_LEFT to listOf("slight left", "bear left"),
            ManeuverType.SLIGHT_RIGHT to listOf("slight right", "bear right"),
            ManeuverType.SHARP_LEFT to listOf("sharp left"),
            ManeuverType.SHARP_RIGHT to listOf("sharp right"),
            ManeuverType.KEEP_LEFT to listOf("keep left"),
            ManeuverType.KEEP_RIGHT to listOf("keep right"),
            ManeuverType.TURN_LEFT to listOf("left"),
            ManeuverType.TURN_RIGHT to listOf("right"),
            ManeuverType.STRAIGHT to listOf("straight", "continue", "head "),
            ManeuverType.WAITING to listOf("waiting")
        )
    )

    /// Các ngôn ngữ parser hiểu. Notification được thử với tất cả, nên không phụ thuộc ngôn ngữ máy.
    val languages: List<MapsLanguage> = listOf(vietnamese, english)

    /// Thứ tự xét từ cụ thể đến chung để "chếch trái" không bị nhận thành "rẽ trái"
    val maneuverMatchOrder: List<ManeuverType> = listOf(
        ManeuverType.DESTINATION,
        ManeuverType.U_TURN,
        ManeuverType.ROUNDABOUT,
        ManeuverType.SLIGHT_LEFT,
        ManeuverType.SLIGHT_RIGHT,
        ManeuverType.SHARP_LEFT,
        ManeuverType.SHARP_RIGHT,
        ManeuverType.KEEP_LEFT,
        ManeuverType.KEEP_RIGHT,
        ManeuverType.TURN_LEFT,
        ManeuverType.TURN_RIGHT,
        ManeuverType.STRAIGHT,
        ManeuverType.WAITING
    )

    val actionPrefixes: List<Pair<String, String>> = languages.flatMap { it.actionPrefixes }
    val towardPrefixes: List<String> = languages.flatMap { it.towardPrefixes }
    val arrivalPhrases: List<String> = languages.flatMap { it.arrivalPhrases }

    private val maneuverKeywords: Map<ManeuverType, List<String>> = maneuverMatchOrder.associateWith { type ->
        languages.flatMap { it.maneuverKeywords[type].orEmpty() }
    }

    fun keywordsFor(type: ManeuverType): List<String> = maneuverKeywords[type].orEmpty()

    val arrivalWordsRegex: Regex? = languages.flatMap { it.arrivalWords }
        .takeIf { it.isNotEmpty() }
        ?.let { words -> Regex("""\b(${words.joinToString("|") { Regex.escape(it) }})\b""") }

    val roundaboutRegex: Regex = Regex(
        "(" + languages.flatMap { it.exitPatterns }.joinToString("|") + ")" +
            """(?:\s+(?:""" + languages.flatMap { it.ontoWords }.joinToString("|") { Regex.escape(it) } +
            """)\s+(.+))?""",
        RegexOption.IGNORE_CASE
    )

    /// Từ nối đứng ngay trước tên đường ("onto", "vào"). Maps 26.49 chèn địa danh trước nó:
    /// "Turn left after <địa danh> (on the left) onto Võ Văn Tần" nên tên đường là phần sau từ nối cuối cùng.
    val ontoRegex: Regex = Regex(
        """(?:^|\s)(?:""" + languages.flatMap { it.ontoWords }.joinToString("|") { Regex.escape(it) } + """)\s+""",
        RegexOption.IGNORE_CASE
    )

    val destinationRegex: Regex = Regex(
        "(?:" + languages.flatMap { it.destinationMarkers }.joinToString("|") { Regex.escape(it) } + """)\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )
}
