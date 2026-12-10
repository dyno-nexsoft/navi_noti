package com.dyno.navi_noti.service.parser

import com.dyno.navi_noti.data.locale.MapsPhrasebook
import com.dyno.navi_noti.data.model.ManeuverType
import com.dyno.navi_noti.data.model.NavigationStep
import java.util.Locale

/// Bộ phân tích notification điều hướng của Google Maps; ngôn ngữ hỗ trợ khai báo trong MapsPhrasebook
object GoogleMapsNotificationParser {

    // (?!\p{L}) để "1 min" (thời gian trong subText) không bị hiểu là "1 m"
    private val distanceRegex = Regex("""(?:in\s+)?(\d+(?:[.,]\d+)?)\s*(km|mét|m|ft|mi)(?!\p{L})""", RegexOption.IGNORE_CASE)

    // Cụm từ theo từng ngôn ngữ nằm trong MapsPhrasebook; parser chỉ chứa logic bóc tách
    private val roundaboutRegex get() = MapsPhrasebook.roundaboutRegex
    private val actionPrefixes get() = MapsPhrasebook.actionPrefixes
    private val towardPrefixes get() = MapsPhrasebook.towardPrefixes

    /// Phân tích title và text từ thông báo để trích xuất bước điều hướng chuẩn cho đồng hồ.
    /// [iconManeuver] là hướng đọc được từ icon mũi tên của Maps; dùng khi text không ghi rõ hướng rẽ
    /// (Live Update của Maps thường chỉ có khoảng cách + tên đường, hướng nằm ở icon).
    fun parse(
        title: String?,
        text: String?,
        subText: String? = null,
        additionalTexts: List<String> = emptyList(),
        iconManeuver: ManeuverType? = null
    ): NavigationStep? {
        val rawTitle = title?.trim() ?: ""
        val rawText = text?.trim() ?: ""
        val rawSubText = subText?.trim() ?: ""
        val rawAdditionalTexts = additionalTexts.map(String::trim).filter(String::isNotEmpty)
        if (rawTitle.isEmpty() && rawText.isEmpty() && rawSubText.isEmpty() &&
            rawAdditionalTexts.isEmpty()
        ) return null

        // subText là dòng ETA ("3 min · 900 m · 11:36 PM"): chỉ dùng để nhận biết đã đến nơi,
        // không lấy khoảng cách hay tên đường từ đó (đó là số liệu cả chuyến)
        val candidates = listOf(rawTitle, rawText) + rawAdditionalTexts
        val combined = (candidates + rawSubText).joinToString(" ").lowercase(Locale.ROOT)
        if (isArrival(combined)) {
            return NavigationStep.arrived(extractDestination(rawTitle, rawText, rawSubText))
        }

        val distanceInfo = extractDistance(candidates)
        val textResult = extractActionAndStreet(candidates, distanceInfo?.rawMatch)
        val actionAndStreet = applyIconManeuver(textResult, candidates, distanceInfo?.rawMatch, iconManeuver)

        val distanceMeters = distanceInfo?.meters
        val isApproaching = distanceMeters != null && distanceMeters <= APPROACHING_DISTANCE_METERS

        return NavigationStep(
            action = actionAndStreet.action,
            distanceText = distanceInfo?.displayText,
            streetName = actionAndStreet.streetName?.let(::stripToward),
            distanceMeters = distanceMeters,
            maneuver = actionAndStreet.maneuver ?: ManeuverType.fromText(actionAndStreet.action),
            isApproaching = isApproaching,
            eta = rawSubText.ifBlank { null }
        )
    }

    /// Kiểm tra xem thông báo có biểu thị sự kiện đã đến đích hay không
    private fun isArrival(text: String): Boolean =
        MapsPhrasebook.arrivalPhrases.any(text::contains) ||
            MapsPhrasebook.arrivalWordsRegex?.containsMatchIn(text) == true

    /// Trích xuất tên điểm đến nếu có trong thông báo hoàn thành
    private fun extractDestination(title: String, text: String, subText: String): String? {
        val full = "$title $text $subText"
        return MapsPhrasebook.destinationRegex.find(full)?.groupValues?.get(1)?.trim()
    }

    /// Trích xuất khoảng cách hiển thị và quy đổi sang mét để phát hiện mốc quan trọng
    private fun extractDistance(candidates: List<String>): DistanceResult? {
        val match = candidates.firstNotNullOfOrNull(distanceRegex::find) ?: return null
        val rawVal = match.groupValues[1].replace(',', '.')
        val unit = match.groupValues[2].lowercase(Locale.ROOT)
        val num = rawVal.toDoubleOrNull() ?: return null

        val meters = when (unit) {
            "km" -> (num * 1000).toInt()
            "mi" -> (num * 1609.34).toInt()
            "ft" -> (num * 0.3048).toInt()
            else -> num.toInt()
        }
        val displayText = "${match.groupValues[1]} $unit"
        return DistanceResult(displayText = displayText, meters = meters, rawMatch = match.value)
    }

    /// Bóc tách hành vi điều hướng cốt lõi và tên đường, tránh nhầm lẫn giữa tên đường cũ và mới
    private fun extractActionAndStreet(candidates: List<String>, distanceStr: String?): ActionStreetResult {
        val cleanedCandidates = candidates.map { candidate ->
            distanceStr?.let { candidate.replace(it, "") }?.trim() ?: candidate.trim()
        }
        val parsedCandidates = cleanedCandidates.mapNotNull(::parseActionCandidate)
        val explicitManeuver = parsedCandidates.firstOrNull { it.maneuver.isTurn }
        if (explicitManeuver != null) {
            val street = explicitManeuver.result.streetName
                ?: cleanedCandidates.firstNotNullOfOrNull { candidate ->
                    if (ManeuverType.fromText(candidate) != ManeuverType.UNKNOWN) {
                        null
                    } else {
                        candidate.trim(' ', '-', '·', ':').takeIf(String::isNotBlank)
                    }
                }
            return explicitManeuver.result.copy(streetName = street)
        }

        val recognizedManeuver = parsedCandidates.firstOrNull { it.maneuver != ManeuverType.UNKNOWN }
        if (recognizedManeuver != null) return recognizedManeuver.result

        val cleanTitle = cleanedCandidates.firstOrNull().orEmpty()
        val cleanText = cleanedCandidates.getOrNull(1).orEmpty()
        return ActionStreetResult(
            action = cleanTitle.ifBlank { cleanText.ifBlank { "Tiếp tục" } },
            streetName = cleanText.ifBlank { null }
        )
    }

    /// Icon chỉ thay thế khi text không có hướng rẽ rõ ràng: text rẽ > icon > text đi thẳng/không rõ
    private fun applyIconManeuver(
        textResult: ActionStreetResult,
        candidates: List<String>,
        distanceStr: String?,
        iconManeuver: ManeuverType?
    ): ActionStreetResult {
        if (iconManeuver == null || iconManeuver == ManeuverType.UNKNOWN) return textResult
        val textManeuver = ManeuverType.fromText(textResult.action)
        val canOverride = when (textManeuver) {
            ManeuverType.UNKNOWN -> true
            ManeuverType.STRAIGHT -> iconManeuver.isTurn
            else -> false
        }
        if (!canOverride) return textResult

        val street = if (textManeuver == ManeuverType.UNKNOWN) {
            // Text không có thao tác thì dòng đầu tiên còn lại chính là tên đường sắp đi vào
            candidates.asSequence()
                .map { candidate -> distanceStr?.let { candidate.replace(it, "") } ?: candidate }
                .map { it.trim(' ', '-', '·', ':') }
                .firstOrNull { it.isNotBlank() && ManeuverType.fromText(it) == ManeuverType.UNKNOWN }
        } else {
            textResult.streetName
        }
        return ActionStreetResult(iconManeuver.defaultActionName, street, iconManeuver)
    }

    /// "after <địa danh> (on the left) onto Võ Văn Tần" -> "Võ Văn Tần": bỏ phần mô tả địa danh trước từ nối
    private fun streetAfterLandmark(street: String): String {
        val lastOnto = MapsPhrasebook.ontoRegex.findAll(street).lastOrNull() ?: return street
        return street.substring(lastOnto.range.last + 1).trim(' ', '-', '·', ':').ifBlank { street }
    }

    private fun stripToward(street: String): String? {
        val prefix = towardPrefixes.firstOrNull { street.startsWith(it, ignoreCase = true) }
        val cleaned = prefix?.let { street.substring(it.length) } ?: street
        return cleaned.trim(' ', '-', '·', ':').ifBlank { null }
    }

    private fun parseActionCandidate(candidate: String): ParsedAction? {
        if (candidate.isBlank()) return null

        val roundaboutMatch = roundaboutRegex.find(candidate)
        if (roundaboutMatch != null) {
            // "Tại vòng xuyến, đi theo lối ra thứ 3, rồi đi tiếp vào Lê Duẩn": cụm lối ra nằm giữa câu
            // nên viết hoa lại, và tên đường đứng sau từ nối cuối cùng chứ không liền sau cụm lối ra
            val action = roundaboutMatch.groupValues[1].trim().replaceFirstChar { it.uppercase() }
            val street = roundaboutMatch.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }
                ?: candidate.substring(roundaboutMatch.range.last + 1).let { rest ->
                    MapsPhrasebook.ontoRegex.findAll(rest).lastOrNull()?.let { rest.substring(it.range.last + 1) }
                }
            return ParsedAction(
                maneuver = ManeuverType.ROUNDABOUT,
                result = ActionStreetResult(action, street?.trim(' ', '-', '·', ':')?.ifBlank { null })
            )
        }

        for ((prefix, simplifiedAction) in actionPrefixes) {
            val index = candidate.indexOf(prefix, ignoreCase = true)
            if (index != -1) {
                val street = streetAfterLandmark(candidate.substring(index + prefix.length).trim(' ', '-', '·', ':'))
                val maneuver = ManeuverType.fromText(simplifiedAction)
                return ParsedAction(
                    maneuver = maneuver,
                    result = ActionStreetResult(simplifiedAction, street.ifBlank { null })
                )
            }
        }

        val maneuver = ManeuverType.fromText(candidate)
        if (maneuver == ManeuverType.UNKNOWN) return null
        return ParsedAction(
            maneuver = maneuver,
            result = ActionStreetResult(maneuver.defaultActionName, null)
        )
    }

    private data class ParsedAction(val maneuver: ManeuverType, val result: ActionStreetResult)
    private data class DistanceResult(val displayText: String, val meters: Int, val rawMatch: String)
    private data class ActionStreetResult(
        val action: String,
        val streetName: String?,
        val maneuver: ManeuverType? = null
    )

    private const val APPROACHING_DISTANCE_METERS = 100
}
