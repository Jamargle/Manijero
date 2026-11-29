package com.jamarglex.manijero.cuaderno

/**
 * What a form hands to the repository: the values as the person typed them.
 *
 * Numeric fields stay text so a comma or a dot is accepted and so an invalid entry is refused with
 * its own message instead of being replaced by a default. [GastoDraft.landId] is `null` only for a
 * general gasto; a blank id is invalid, never general.
 */
data class CampaignDraft(
    val label: String,
    val start: CuadernoDate,
    val end: CuadernoDate,
)

/** A new custom category name, as typed. */
data class CategoryDraft(val name: String)

/** One product line, as typed: quantity as units and price as euros per unit. */
data class ProductLineDraft(
    val name: String,
    val quantity: String,
    val unit: String,
    val pricePerUnit: String,
)

/** The jornales block, as typed: person-days and euros per jornal. */
data class JornalesDraft(val personDays: String, val pricePerJornal: String)

/** One gasto, as typed. [date] is the day the expense happened, not a campaña range check. */
data class GastoDraft(
    val campaignId: String,
    val date: CuadernoDate,
    val categoryId: String,
    val landId: String? = null,
    val description: String? = null,
    val amount: String? = null,
    val productLines: List<ProductLineDraft> = emptyList(),
    val jornales: JornalesDraft? = null,
)

/** One entrega, as typed: weight in kilos and the prueba percentage when it is known. */
data class EntregaDraft(
    val campaignId: String,
    val landId: String,
    val date: CuadernoDate,
    val weightKilos: String,
    val origin: EntregaOrigin,
    val rendimiento: String? = null,
)

/** One ingreso, as typed: the amount in euros. */
data class IngresoDraft(
    val campaignId: String,
    val landId: String,
    val date: CuadernoDate,
    val categoryId: String,
    val amount: String,
)

/** The stored campaña for [this] draft under [id], refusing a malformed label or an empty range. */
internal fun CampaignDraft.toCampaña(id: String): Campaña = Campaña(
    id = id,
    label = label.trim(),
    start = start,
    end = end,
)

/** The stored custom category for [this] draft under [id], refusing a built-in's label. */
internal fun CategoryDraft.toCategory(id: String): GastoCategory {
    val trimmed = name.trim()
    require(trimmed.isNotEmpty()) { "A category name must not be blank" }
    require(BUILT_IN_GASTO_CATEGORIES.none { it.label.equals(trimmed, ignoreCase = true) }) {
        "That category already exists"
    }
    return GastoCategory(id = id, name = trimmed)
}

private fun ProductLineDraft.toProductLine(): ProductLine = ProductLine(
    name = name.trim(),
    quantityMilli = CuadernoNumbers.requireScaled(quantity, 3, 1, MAX_THOUSANDTHS),
    unit = unit.trim(),
    pricePerUnitCents = CuadernoNumbers.requireScaled(pricePerUnit, 2, 1, MAX_UNIT_PRICE_CENTS),
)

private fun JornalesDraft.toJornales(): Jornales = Jornales(
    personDaysMilli = CuadernoNumbers.requireScaled(personDays, 3, 1, MAX_THOUSANDTHS),
    pricePerJornalCents = CuadernoNumbers.requireScaled(pricePerJornal, 2, 1, MAX_UNIT_PRICE_CENTS),
)

/** The stored gasto for [this] draft under [id]; every invalid value throws before any write. */
internal fun GastoDraft.toGasto(id: String): Gasto = Gasto(
    id = id,
    campaignId = requireReference(campaignId, "campaña"),
    landId = landId?.let { requireReference(it, "terreno") },
    date = date,
    categoryId = requireReference(categoryId, "categoría"),
    description = description?.trim()?.ifEmpty { null },
    amountCents = CuadernoNumbers.parseScaled(amount, 2, 1, MAX_CENTS),
    productLines = productLines.map { it.toProductLine() },
    jornales = jornales?.toJornales(),
)

/** The stored entrega for [this] draft under [id]; the prueba is absent when it is not typed. */
internal fun EntregaDraft.toEntrega(id: String): Entrega = Entrega(
    id = id,
    campaignId = requireReference(campaignId, "campaña"),
    landId = requireReference(landId, "terreno"),
    date = date,
    weightGrams = CuadernoNumbers.requireScaled(weightKilos, 3, 1, MAX_THOUSANDTHS),
    rendimientoTenths = CuadernoNumbers.parseScaled(rendimiento, 1, 0, MAX_RENDIMIENTO_TENTHS),
    origin = origin,
)

/** The stored ingreso for [this] draft under [id]. */
internal fun IngresoDraft.toIngreso(id: String): Ingreso = Ingreso(
    id = id,
    campaignId = requireReference(campaignId, "campaña"),
    landId = requireReference(landId, "terreno"),
    date = date,
    categoryId = requireReference(categoryId, "categoría"),
    amountCents = CuadernoNumbers.requireScaled(amount, 2, 1, MAX_CENTS),
)

/** An id reference that must be present: a blank one is refused, never defaulted away. */
private fun requireReference(value: String, what: String): String {
    require(value.isNotBlank()) { "A record needs its $what" }
    return value
}
