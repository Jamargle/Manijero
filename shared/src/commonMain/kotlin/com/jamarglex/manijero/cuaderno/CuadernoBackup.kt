package com.jamarglex.manijero.cuaderno

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * The cuaderno part of one portable backup file: every campaña, the custom categories, gastos,
 * entregas, and ingresos in their stored order.
 *
 * This is the **external** contract of the cuaderno, deliberately separate from the private
 * `cuaderno-store-v2` codec: the private store may change shape without breaking files people keep.
 * It holds no chat history, request log, device identifier, or service data, and no derived figure —
 * every total is computed from these values again on each read.
 *
 * An absent optional value is omitted, never written as zero or as an empty string, and an enum is
 * kept as text so an unknown value is reported as invalid content instead of a parser failure.
 * [toSnapshotOrNull] applies every stored rule (globally unique ids, known campaña and category
 * references, in-range amounts, capped text, known enum names, valid dates) and returns the aggregate
 * only when the whole section is valid.
 */
@Serializable
data class CuadernoBackup(
    val campaigns: List<PortableCampaign> = emptyList(),
    val categories: List<PortableCategory> = emptyList(),
    val gastos: List<PortableGasto> = emptyList(),
    val entregas: List<PortableEntrega> = emptyList(),
    val ingresos: List<PortableIngreso> = emptyList(),
) {
    /** How many records of each kind travel in this section. */
    val counts: CuadernoBackupCounts
        get() = CuadernoBackupCounts(
            campaigns = campaigns.size,
            gastos = gastos.size,
            entregas = entregas.size,
            ingresos = ingresos.size,
        )

    /**
     * The ids of every land this section's records name, general gastos excluded. A restore uses it
     * so a land the file mentions only in a record still counts as mentioned.
     */
    fun landIds(): Set<String> = buildSet {
        gastos.forEach { gasto -> gasto.landId?.takeIf { it.isNotBlank() }?.let(::add) }
        entregas.forEach { add(it.landId) }
        ingresos.forEach { add(it.landId) }
    }

    /**
     * The whole aggregate this section holds, or `null` when any value breaks a rule every stored
     * record satisfies. A date outside its campaña's range is not a rule: the store allows it, so it
     * imports unchanged.
     */
    fun toSnapshotOrNull(): CuadernoSnapshot? {
        val ids = mutableSetOf<String>()

        val campaigns = mutableListOf<Campaña>()
        for (portable in this.campaigns) {
            val campaign = runCatching {
                Campaña(
                    id = portable.id,
                    label = portable.label,
                    start = requireNotNull(CuadernoDate.parse(portable.start)),
                    end = requireNotNull(CuadernoDate.parse(portable.end)),
                )
            }.getOrNull() ?: return null
            if (!ids.add(campaign.id)) return null
            if (campaigns.any { it.label == campaign.label || overlaps(it, campaign) }) return null
            campaigns += campaign
        }

        val categories = mutableListOf<GastoCategory>()
        for (portable in this.categories) {
            val category = runCatching { GastoCategory(portable.id, portable.name) }.getOrNull()
                ?: return null
            if (!ids.add(category.id)) return null
            if (BUILT_IN_GASTO_CATEGORIES.any { it.id == category.id }) return null
            if (categories.any { it.name.equals(category.name, ignoreCase = true) }) return null
            categories += category
        }

        val campaignIds = campaigns.mapTo(mutableSetOf()) { it.id }
        val categoryIds = BUILT_IN_GASTO_CATEGORIES.mapTo(mutableSetOf()) { it.id }
        categoryIds += categories.map { it.id }

        val gastos = mutableListOf<Gasto>()
        for (portable in this.gastos) {
            val gasto = runCatching {
                Gasto(
                    id = portable.id,
                    campaignId = portable.campaignId,
                    landId = portable.landId,
                    date = requireNotNull(CuadernoDate.parse(portable.date)),
                    categoryId = portable.categoryId,
                    description = portable.description,
                    amountCents = portable.amountCents,
                    productLines = portable.productLines.map { line ->
                        ProductLine(
                            name = line.name,
                            quantityMilli = line.quantityMilli,
                            unit = line.unit,
                            pricePerUnitCents = line.pricePerUnitCents,
                        )
                    },
                    jornales = portable.jornales?.let { jornal ->
                        Jornales(
                            personDaysMilli = jornal.personDaysMilli,
                            pricePerJornalCents = jornal.pricePerJornalCents,
                        )
                    },
                )
            }.getOrNull() ?: return null
            if (!ids.add(gasto.id)) return null
            if (gasto.campaignId !in campaignIds || gasto.categoryId !in categoryIds) return null
            gastos += gasto
        }

        val entregas = mutableListOf<Entrega>()
        for (portable in this.entregas) {
            val entrega = runCatching {
                Entrega(
                    id = portable.id,
                    campaignId = portable.campaignId,
                    landId = portable.landId,
                    date = requireNotNull(CuadernoDate.parse(portable.date)),
                    weightGrams = portable.weightGrams,
                    rendimientoTenths = portable.rendimientoTenths,
                    origin = requireNotNull(EntregaOrigin.entries.firstOrNull { it.name == portable.origin }),
                )
            }.getOrNull() ?: return null
            if (!ids.add(entrega.id)) return null
            if (entrega.campaignId !in campaignIds) return null
            entregas += entrega
        }

        val ingresos = mutableListOf<Ingreso>()
        for (portable in this.ingresos) {
            val ingreso = runCatching {
                Ingreso(
                    id = portable.id,
                    campaignId = portable.campaignId,
                    landId = portable.landId,
                    date = requireNotNull(CuadernoDate.parse(portable.date)),
                    categoryId = portable.categoryId,
                    amountCents = portable.amountCents,
                )
            }.getOrNull() ?: return null
            if (!ids.add(ingreso.id)) return null
            if (ingreso.campaignId !in campaignIds) return null
            if (BUILT_IN_INGRESO_CATEGORIES.none { it.id == ingreso.categoryId }) return null
            ingresos += ingreso
        }

        return CuadernoSnapshot(
            campaigns = campaigns,
            categories = categories,
            gastos = gastos,
            entregas = entregas,
            ingresos = ingresos,
        )
    }

    companion object {
        /** The portable section for [snapshot], active values only and in their stored order. */
        fun of(snapshot: CuadernoSnapshot): CuadernoBackup = CuadernoBackup(
            campaigns = snapshot.campaigns.map { campaign ->
                PortableCampaign(
                    id = campaign.id,
                    label = campaign.label,
                    start = campaign.start.toIsoString(),
                    end = campaign.end.toIsoString(),
                )
            },
            categories = snapshot.categories.map { PortableCategory(it.id, it.name) },
            gastos = snapshot.gastos.map { gasto ->
                PortableGasto(
                    id = gasto.id,
                    campaignId = gasto.campaignId,
                    landId = gasto.landId,
                    date = gasto.date.toIsoString(),
                    categoryId = gasto.categoryId,
                    description = gasto.description,
                    amountCents = gasto.amountCents,
                    productLines = gasto.productLines.map { line ->
                        PortableProductLine(
                            name = line.name,
                            quantityMilli = line.quantityMilli,
                            unit = line.unit,
                            pricePerUnitCents = line.pricePerUnitCents,
                        )
                    },
                    jornales = gasto.jornales?.let { jornal ->
                        PortableJornales(
                            personDaysMilli = jornal.personDaysMilli,
                            pricePerJornalCents = jornal.pricePerJornalCents,
                        )
                    },
                )
            },
            entregas = snapshot.entregas.map { entrega ->
                PortableEntrega(
                    id = entrega.id,
                    campaignId = entrega.campaignId,
                    landId = entrega.landId,
                    date = entrega.date.toIsoString(),
                    weightGrams = entrega.weightGrams,
                    rendimientoTenths = entrega.rendimientoTenths,
                    origin = entrega.origin.name,
                )
            },
            ingresos = snapshot.ingresos.map { ingreso ->
                PortableIngreso(
                    id = ingreso.id,
                    campaignId = ingreso.campaignId,
                    landId = ingreso.landId,
                    date = ingreso.date.toIsoString(),
                    categoryId = ingreso.categoryId,
                    amountCents = ingreso.amountCents,
                )
            },
        )
    }
}

/** The number of records of each kind a cuaderno holds, for the backup preview. */
data class CuadernoBackupCounts(
    val campaigns: Int,
    val gastos: Int,
    val entregas: Int,
    val ingresos: Int,
) {
    /** Every apunte: gastos, entregas, and ingresos. Campañas are counted apart. */
    val records: Int get() = gastos + entregas + ingresos

    /** `true` when the section holds no campaña and no apunte at all. */
    val isEmpty: Boolean get() = campaigns == 0 && records == 0

    companion object {
        /** The counts of one stored aggregate, exactly as its lists are read. */
        fun of(snapshot: CuadernoSnapshot): CuadernoBackupCounts = CuadernoBackupCounts(
            campaigns = snapshot.campaigns.size,
            gastos = snapshot.gastos.size,
            entregas = snapshot.entregas.size,
            ingresos = snapshot.ingresos.size,
        )
    }
}

/** One campaña in the portable file. [start] and [end] are ISO `YYYY-MM-DD`. */
@Serializable
data class PortableCampaign(
    val id: String,
    val label: String,
    val start: String,
    val end: String,
)

/** One custom gasto category in the portable file. */
@Serializable
data class PortableCategory(
    val id: String,
    val name: String,
)

/** One expenditure in the portable file; [landId] absent means a general gasto. */
@Serializable
data class PortableGasto(
    val id: String,
    val campaignId: String,
    val landId: String? = null,
    val date: String,
    val categoryId: String,
    val description: String? = null,
    val amountCents: Long? = null,
    val productLines: List<PortableProductLine> = emptyList(),
    val jornales: PortableJornales? = null,
)

/** One product line of a portable gasto. */
@Serializable
data class PortableProductLine(
    val name: String,
    val quantityMilli: Long,
    val unit: String,
    val pricePerUnitCents: Long,
)

/** The work block of a portable gasto. */
@Serializable
data class PortableJornales(
    val personDaysMilli: Long,
    val pricePerJornalCents: Long,
)

/** One olive delivery in the portable file; [rendimientoTenths] absent means a pending prueba. */
@Serializable
data class PortableEntrega(
    val id: String,
    val campaignId: String,
    val landId: String,
    val date: String,
    val weightGrams: Long,
    val rendimientoTenths: Long? = null,
    val origin: String,
)

/** One amount of money received in the portable file. */
@Serializable
data class PortableIngreso(
    val id: String,
    val campaignId: String,
    val landId: String,
    val date: String,
    val amountCents: Long,
    val categoryId: String = DEFAULT_INGRESO_CATEGORY_ID,
)

/**
 * The strict reader of the portable cuaderno section.
 *
 * A file this reader accepts holds no unknown key, no missing required key, no wrong value type, and
 * nothing this device could not store; anything else is `null`, never a partly read aggregate. Only
 * the section's own bytes are read here, so the land file stays the one envelope and this seam never
 * inspects a land.
 */
internal object CuadernoBackupFormat {
    private val sectionKeys = setOf("campaigns", "categories", "gastos", "entregas", "ingresos")

    private val strictJson = Json {
        ignoreUnknownKeys = false
        isLenient = false
        explicitNulls = false
        allowSpecialFloatingPointValues = false
    }

    /**
     * The portable cuaderno [element] holds, or `null` when it is not exactly one: an unknown key, a
     * missing one of the five lists, or any wrong value type refuses the whole section.
     */
    fun fromJson(element: JsonElement, withIngresoCategory: Boolean = true): CuadernoBackup? {
        val root = element as? kotlinx.serialization.json.JsonObject ?: return null
        if (root.keys != sectionKeys) return null
        // `version: 3` writes the category on every ingreso; `version: 2` never had the key, so one
        // that appears (or goes missing) is a file of neither shape.
        val ingresos = root["ingresos"] as? kotlinx.serialization.json.JsonArray ?: return null
        val allCarry = ingresos.all { (it as? kotlinx.serialization.json.JsonObject)?.containsKey("categoryId") == true }
        val noneCarry = ingresos.none { (it as? kotlinx.serialization.json.JsonObject)?.containsKey("categoryId") == true }
        if (withIngresoCategory && !allCarry) return null
        if (!withIngresoCategory && !noneCarry) return null
        return runCatching {
            strictJson.decodeFromJsonElement(CuadernoBackup.serializer(), element)
        }.getOrNull()
    }
}

private fun overlaps(first: Campaña, second: Campaña): Boolean =
    first.start <= second.end && second.start <= first.end
