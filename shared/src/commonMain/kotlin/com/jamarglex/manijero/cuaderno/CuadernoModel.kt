package com.jamarglex.manijero.cuaderno

/** The largest money amount kept anywhere in the cuaderno: 99 999 999.99 € in céntimos. */
internal const val MAX_CENTS: Long = 9_999_999_999L

/** The largest quantity, person-days, or weight in thousandths: 999 999.999. */
internal const val MAX_THOUSANDTHS: Long = 999_999_999L

/** The largest unit price or price per jornal in céntimos: 999 999.99 €. */
internal const val MAX_UNIT_PRICE_CENTS: Long = 99_999_999L

/** A percentage of oil per kilo of olives, in tenths of a percent: 0–100.0 %. */
internal const val MAX_RENDIMIENTO_TENTHS: Long = 1_000L

internal const val MAX_PRODUCT_NAME_LENGTH: Int = 60
internal const val MAX_UNIT_LENGTH: Int = 20
internal const val MAX_CATEGORY_NAME_LENGTH: Int = 40
internal const val MAX_DESCRIPTION_LENGTH: Int = 120

/**
 * One campaña: the agricultural year the cuaderno groups records by.
 *
 * The label is `YYYY/YYYY` with the second year one later, and the stored dates are the campaña's
 * real range, which the person may adjust. [datesAdjusted] is derived by comparing those dates with
 * the March defaults for the label, so it can never disagree with what is stored.
 *
 * Two campaigns may not share a label or overlap; that rule needs the other campaigns, so it is
 * checked by [CuadernoRepository] and by the store decoder, not here.
 */
data class Campaña(val id: String, val label: String, val start: CuadernoDate, val end: CuadernoDate) {
    private val labelYears: CampaignLabel = requireNotNull(CampaignLabel.parse(label)) {
        "A campaña label must be YYYY/YYYY with consecutive years"
    }

    init {
        require(id.isNotBlank()) { "A campaña needs its id" }
        require(start < end) { "A campaña must start before it ends" }
    }

    /** `true` when the stored dates are not the March defaults for [label]. */
    val datesAdjusted: Boolean
        get() = start != labelYears.defaultStart || end != labelYears.defaultEnd
}

/** One of the 18 categories every cuaderno always offers. Its label is UI copy. */
data class BuiltInGastoCategory(val id: String, val label: String)

/**
 * The built-in gasto categories, in the order the forms show them.
 *
 * They are code constants, never stored records, so a reinstall can never lose them and no rename
 * can break a stored gasto. Only ids are persisted.
 */
val BUILT_IN_GASTO_CATEGORIES: List<BuiltInGastoCategory> = listOf(
    BuiltInGastoCategory("recoleccion", "Recolección"),
    BuiltInGastoCategory("riegos", "Riegos"),
    BuiltInGastoCategory("fitosanitarios", "Fitosanitarios"),
    BuiltInGastoCategory("abonos", "Abonos"),
    BuiltInGastoCategory("poda", "Poda"),
    BuiltInGastoCategory("combustible", "Combustible"),
    BuiltInGastoCategory("transporte", "Transporte"),
    BuiltInGastoCategory("maquinaria_reparaciones", "Maquinaria y reparaciones"),
    BuiltInGastoCategory("mantenimiento_terreno", "Mantenimiento del terreno"),
    BuiltInGastoCategory("seguros", "Seguros"),
    BuiltInGastoCategory("impuestos_tasas", "Impuestos y tasas"),
    BuiltInGastoCategory("cuotas", "Cuotas (cooperativa, almazara, asociación)"),
    BuiltInGastoCategory("asesoria_servicios", "Asesoría y servicios profesionales"),
    BuiltInGastoCategory("energia_electricidad", "Energía y electricidad"),
    BuiltInGastoCategory("materiales_herramientas", "Materiales y herramientas"),
    BuiltInGastoCategory("analisis", "Análisis (suelo y aceite)"),
    BuiltInGastoCategory("alquiler_tierras", "Alquiler de tierras"),
    BuiltInGastoCategory("otros", "Otros"),
)

/** One of the seven categories every money received offers. Its label is UI copy; never custom. */
data class BuiltInIngresoCategory(val id: String, val label: String)

/** The built-in ingreso categories, in the order the form shows them. Income has no custom ones. */
val BUILT_IN_INGRESO_CATEGORIES: List<BuiltInIngresoCategory> = listOf(
    BuiltInIngresoCategory("venta_aceituna", "Venta de aceituna"),
    BuiltInIngresoCategory("venta_aceite", "Venta de aceite"),
    BuiltInIngresoCategory("subvenciones_ayudas", "Subvenciones y ayudas"),
    BuiltInIngresoCategory("indemnizaciones_seguros", "Indemnizaciones y seguros"),
    BuiltInIngresoCategory("alquiler_tierras", "Alquiler de tierras"),
    BuiltInIngresoCategory("venta_otros_productos", "Venta de otros productos"),
    BuiltInIngresoCategory("otros_ingresos", "Otros ingresos"),
)

/** What a new ingreso starts on, and what a pre-category ingreso reads as. */
const val DEFAULT_INGRESO_CATEGORY_ID: String = "venta_aceituna"

/** A category the person added. Its [name] is trimmed, unique, and never a built-in label. */
data class GastoCategory(val id: String, val name: String) {
    init {
        require(id.isNotBlank()) { "A category needs its id" }
        require(name.isNotEmpty() && name == name.trim()) { "A category name is blank or untrimmed" }
        require(name.length <= MAX_CATEGORY_NAME_LENGTH) { "A category name is too long" }
    }
}

/**
 * One product line of a gasto: a quantity of something at a unit price.
 *
 * [totalCents] is rounded to whole céntimos on its own, so the total the person sees for a line is
 * always the amount the gasto total added.
 */
data class ProductLine(
    val name: String,
    val quantityMilli: Long,
    val unit: String,
    val pricePerUnitCents: Long,
) {
    init {
        require(name.isNotEmpty() && name == name.trim()) { "A product name is blank or untrimmed" }
        require(name.length <= MAX_PRODUCT_NAME_LENGTH) { "A product name is too long" }
        require(unit.isNotEmpty() && unit == unit.trim()) { "A unit is blank or untrimmed" }
        require(unit.length <= MAX_UNIT_LENGTH) { "A unit is too long" }
        require(quantityMilli in 1..MAX_THOUSANDTHS) { "A quantity is out of range" }
        require(pricePerUnitCents in 1..MAX_UNIT_PRICE_CENTS) { "A unit price is out of range" }
        require(totalCents >= 1) { "A product line has no amount" }
    }

    val totalCents: Long get() = (quantityMilli * pricePerUnitCents + 500) / 1_000
}

/** The work block of a gasto: person-days at a price per jornal. */
data class Jornales(val personDaysMilli: Long, val pricePerJornalCents: Long) {
    init {
        require(personDaysMilli in 1..MAX_THOUSANDTHS) { "The jornales are out of range" }
        require(pricePerJornalCents in 1..MAX_UNIT_PRICE_CENTS) { "The jornal price is out of range" }
        require(totalCents >= 1) { "The jornales have no amount" }
    }

    val totalCents: Long get() = (personDaysMilli * pricePerJornalCents + 500) / 1_000
}

/**
 * One expense of a campaña, general ([landId] `null`) or tied to one land.
 *
 * A saved gasto always has an amount: a direct amount, at least one product line, or the jornales
 * block. Every part is validated at construction, so a gasto with an unknown total can never be
 * stored and poison a campaña's totals.
 */
data class Gasto(
    val id: String,
    val campaignId: String,
    val landId: String?,
    val date: CuadernoDate,
    val categoryId: String,
    val description: String?,
    val amountCents: Long?,
    val productLines: List<ProductLine>,
    val jornales: Jornales?,
) {
    init {
        require(id.isNotBlank()) { "A gasto needs its id" }
        require(campaignId.isNotBlank()) { "A gasto needs its campaña" }
        require(landId == null || landId.isNotBlank()) { "A gasto has a blank land" }
        require(categoryId.isNotBlank()) { "A gasto needs its category" }
        require(
            description == null || (description.isNotEmpty() && description == description.trim()),
        ) { "A description is blank or untrimmed" }
        require(description == null || description.length <= MAX_DESCRIPTION_LENGTH) {
            "A description is too long"
        }
        require(amountCents == null || amountCents in 1..MAX_CENTS) { "The amount is out of range" }
        require(amountCents != null || productLines.isNotEmpty() || jornales != null) {
            "A gasto needs a direct amount, a product line, or jornales"
        }
    }

    /** The direct amount plus every whole-céntimo component total; never stored. */
    val totalCents: Long
        get() = (amountCents ?: 0L) +
            productLines.sumOf { it.totalCents } +
            (jornales?.totalCents ?: 0L)
}

/** Where the olives of an entrega were picked from. */
enum class EntregaOrigin { VUELO, SUELO }

/**
 * One olive delivery: weight, origin, and the cooperative's prueba when it has arrived.
 *
 * [rendimientoTenths] is `null` while the prueba is pending and is never estimated. [litresTenths]
 * is derived from the stored values only, so a pending prueba reads as "no data" instead of zero.
 */
data class Entrega(
    val id: String,
    val campaignId: String,
    val landId: String,
    val date: CuadernoDate,
    val weightGrams: Long,
    val rendimientoTenths: Long?,
    val origin: EntregaOrigin,
) {
    init {
        require(id.isNotBlank()) { "An entrega needs its id" }
        require(campaignId.isNotBlank()) { "An entrega needs its campaña" }
        require(landId.isNotBlank()) { "An entrega needs its land" }
        require(weightGrams in 1..MAX_THOUSANDTHS) { "The weight is out of range" }
        require(rendimientoTenths == null || rendimientoTenths in 0..MAX_RENDIMIENTO_TENTHS) {
            "The prueba is out of range"
        }
    }

    /** Litres of oil in tenths, or `null` while the prueba is pending. Never stored. */
    val litresTenths: Long?
        get() = rendimientoTenths?.let { (weightGrams * it + 50_000) / 100_000 }
}

/** One amount of money received for a land's olives in a campaña. Several are ordinary. */
data class Ingreso(
    val id: String,
    val campaignId: String,
    val landId: String,
    val date: CuadernoDate,
    val categoryId: String,
    val amountCents: Long,
) {
    init {
        require(id.isNotBlank()) { "An ingreso needs its id" }
        require(categoryId.isNotBlank()) { "An ingreso needs its category" }
        require(campaignId.isNotBlank()) { "An ingreso needs its campaña" }
        require(landId.isNotBlank()) { "An ingreso needs its land" }
        require(amountCents in 1..MAX_CENTS) { "The amount is out of range" }
    }
}

/**
 * The whole local cuaderno: every campaña, the custom categories, and every record, each list in its
 * stored order. Built-in categories are not here because they are code constants.
 *
 * Every derived figure — a product line total, litres, campaña totals — is computed from these
 * values on each read; nothing derived is stored.
 */
data class CuadernoSnapshot(
    val campaigns: List<Campaña> = emptyList(),
    val categories: List<GastoCategory> = emptyList(),
    val gastos: List<Gasto> = emptyList(),
    val entregas: List<Entrega> = emptyList(),
    val ingresos: List<Ingreso> = emptyList(),
)

/** What the cuaderno suggests about the campaña to work in on [CuadernoDate]-day, without writing. */
sealed interface CampaignAdvice {
    /** A stored campaña whose adjusted dates contain today. */
    data class Containing(val campaign: Campaña) : CampaignAdvice

    /** No stored campaña contains today; this is the stored one with the greatest label. */
    data class Newest(val campaign: Campaña) : CampaignAdvice

    /** Nothing is stored; these are the March defaults for today. Nothing is created. */
    data class Suggested(val label: String, val start: CuadernoDate, val end: CuadernoDate) : CampaignAdvice
}

/**
 * The campaña to suggest for [today], pure over [campaigns]: a stored campaña that contains today,
 * else the stored one with the greatest label (compared as text, never by dates or insertion
 * order), else today's March draft. It never creates a campaña and never moves a record.
 */
fun adviseCampaign(campaigns: List<Campaña>, today: CuadernoDate): CampaignAdvice {
    campaigns.firstOrNull { today in it.start..it.end }?.let { return CampaignAdvice.Containing(it) }
    campaigns.maxByOrNull { it.label }?.let { return CampaignAdvice.Newest(it) }
    val label = CampaignLabel.forDate(today)
    return CampaignAdvice.Suggested(label.text, label.defaultStart, label.defaultEnd)
}
