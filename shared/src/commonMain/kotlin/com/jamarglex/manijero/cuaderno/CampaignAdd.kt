package com.jamarglex.manijero.cuaderno

/** Why the first year typed for a new campaña cannot become a label. */
enum class NewCampaignLabelProblem {
    /** Blank, not four digits, or outside the label range. */
    YEAR,

    /** A campaña with this label is already stored. */
    TAKEN,
}

/** The result of reading the typed first year of a new campaña. */
sealed interface ParsedNewCampaignYear {
    data class Label(val label: CampaignLabel) : ParsedNewCampaignYear
    data class Problem(val problem: NewCampaignLabelProblem) : ParsedNewCampaignYear
}

/**
 * The first year the add form starts with: the label year of [today], moved forward past every
 * stored label. `null` when no free year is left up to [CampaignLabel.MAX_FIRST_YEAR].
 */
fun suggestedNewCampaignYear(campaigns: List<Campaña>, today: CuadernoDate): Int? {
    val stored = campaigns.map { it.label }.toSet()
    var year = CampaignLabel.forDate(today).firstYear
    while (year <= CampaignLabel.MAX_FIRST_YEAR) {
        if (CampaignLabel(year).text !in stored) return year
        year += 1
    }
    return null
}

/** Reads [text] as a four-digit first year; a stored label is [NewCampaignLabelProblem.TAKEN]. */
fun parseNewCampaignYear(text: String, campaigns: List<Campaña>): ParsedNewCampaignYear {
    val trimmed = text.trim()
    val problem = ParsedNewCampaignYear.Problem(NewCampaignLabelProblem.YEAR)
    if (trimmed.length != 4 || trimmed.any { it !in '0'..'9' }) return problem
    val year = trimmed.toInt()
    if (year !in CuadernoDate.MIN_YEAR..CampaignLabel.MAX_FIRST_YEAR) return problem
    val label = CampaignLabel(year)
    return if (campaigns.any { it.label == label.text }) {
        ParsedNewCampaignYear.Problem(NewCampaignLabelProblem.TAKEN)
    } else {
        ParsedNewCampaignYear.Label(label)
    }
}
