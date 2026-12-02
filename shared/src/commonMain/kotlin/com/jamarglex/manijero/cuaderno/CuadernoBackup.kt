package com.jamarglex.manijero.cuaderno

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * The cuaderno part of one portable backup file: every campaña, the custom categories, gastos,
 * entregas, and ingresos in their stored order.
 *
 * This is the **external** contract of the cuaderno, deliberately separate from the private
 * `cuaderno-store-v3` codec: the private store may change shape without breaking files people keep.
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
     * The ids of every land this section's records name. A restore uses it
     * so a land the file mentions only in a record still counts as mentioned.
     */
    fun landIds(): Set<String> = buildSet {
        gastos.forEach { gasto -> gasto.shares.forEach { add(it.landId) } }
        entregas.forEach { add(it.landId) }
        ingresos.forEach { ingreso -> ingreso.shares.forEach { add(it.landId) } }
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
                portable.toGasto(
                    shares = portable.shares.map { LandShare(it.landId, it.cents, it.trees) },
                    split = SplitMode.valueOf(portable.split),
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
                    shares = portable.shares.map { LandShare(it.landId, it.cents, it.trees) },
                    split = SplitMode.valueOf(portable.split),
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
            gastos = snapshot.gastos.map { it.toPortable() },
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
                    shares = ingreso.shares.map { PortableShare(it.landId, it.cents, it.trees) },
                    split = ingreso.split.name,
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

/** One land's stored part of a portable record. [trees] is present only for a split by trees. */
@Serializable
data class PortableShare(
    val landId: String,
    val cents: Long,
    val trees: Int? = null,
)

/** One expenditure in the portable file: the lands it applies to, each with its stored part. */
@Serializable
data class PortableGasto(
    val id: String,
    val campaignId: String,
    val shares: List<PortableShare>,
    val split: String,
    val date: String,
    val categoryId: String,
    val description: String? = null,
    val amountCents: Long? = null,
    val productLines: List<PortableProductLine> = emptyList(),
    val jornales: PortableJornales? = null,
    /** Present only for a gasto spread over several campañas (`version: 5`); omitted otherwise. */
    val spread: PortableSpread? = null,
)

/** How a portable gasto is spread: [count] campañas, and [endedCampaign] (a label) when `Terminar` moved the rest. */
@Serializable
data class PortableSpread(
    val count: Int,
    val endedCampaign: String? = null,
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

/** One amount of money received in the portable file, for one or several lands. */
@Serializable
data class PortableIngreso(
    val id: String,
    val campaignId: String,
    val shares: List<PortableShare>,
    val split: String,
    val date: String,
    val amountCents: Long,
    val categoryId: String = DEFAULT_INGRESO_CATEGORY_ID,
)

/** The shape of a portable cuaderno section, one per file version. */
internal enum class CuadernoBackupShape {
    /** `version: 2`: a `landId` per gasto and ingreso (absent for a general gasto), no ingreso category. */
    NO_INGRESO_CATEGORY,

    /** `version: 3`: a `landId` per gasto and ingreso, an ingreso category on every ingreso. */
    ONE_LAND,

    /** `version: 4`: `shares` and `split` per gasto and ingreso, no spread. */
    SHARES,

    /** `version: 5`: as [SHARES], and a gasto may carry `spread`. */
    SPREAD,
}

/** A `version: 2` or `3` gasto, read only so it can be handed on in the current shape. */
@Serializable
private data class LegacyPortableGasto(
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

@Serializable
private data class LegacyPortableIngreso(
    val id: String,
    val campaignId: String,
    val landId: String,
    val date: String,
    val amountCents: Long,
    val categoryId: String = DEFAULT_INGRESO_CATEGORY_ID,
)

@Serializable
private data class LegacyCuadernoBackup(
    val campaigns: List<PortableCampaign> = emptyList(),
    val categories: List<PortableCategory> = emptyList(),
    val gastos: List<LegacyPortableGasto> = emptyList(),
    val entregas: List<PortableEntrega> = emptyList(),
    val ingresos: List<LegacyPortableIngreso> = emptyList(),
)

/**
 * The strict reader of the portable cuaderno section.
 *
 * A file this reader accepts holds no unknown key, no missing required key, no wrong value type, and
 * nothing this device could not store; anything else is `null`, never a partly read aggregate. Only
 * the section's own bytes are read here, so the land file stays the one envelope and this seam never
 * inspects a land: the older shapes are migrated with the [ShareLand]s the file's own land lists
 * give, and what is returned is always the current shape, so nothing downstream sees an old record.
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
     * The portable cuaderno [element] holds, in the current shape, or `null` when it is not exactly
     * one of [shape]: an unknown key, a missing one of the five lists, a record in another shape, or
     * any wrong value type refuses the whole section. An older shape is migrated with [lands]: a
     * general gasto is split equally over the lands [migrateGeneralShares] picks, and stays
     * unassigned when the file has no active land.
     */
    fun fromJson(element: JsonElement, shape: CuadernoBackupShape, lands: List<ShareLand>): CuadernoBackup? {
        val root = element as? JsonObject ?: return null
        if (root.keys != sectionKeys) return null
        val ingresos = root["ingresos"] as? JsonArray ?: return null
        val gastos = root["gastos"] as? JsonArray ?: return null
        // `version: 2` never had the ingreso category; later versions write it on every ingreso, so a
        // file that mixes the two is of neither shape.
        val allCarry = ingresos.all { (it as? JsonObject)?.containsKey("categoryId") == true }
        val noneCarry = ingresos.none { (it as? JsonObject)?.containsKey("categoryId") == true }
        if (shape == CuadernoBackupShape.NO_INGRESO_CATEGORY && !noneCarry) return null
        if (shape != CuadernoBackupShape.NO_INGRESO_CATEGORY && !allCarry) return null
        // Shares and split are all-or-nothing across both lists: a file mixing the old and the new
        // record shape is damaged.
        val records = (gastos + ingresos).map { it as? JsonObject ?: return null }
        val withShares = records.count { it.containsKey("shares") || it.containsKey("split") }
        val withLand = records.count { it.containsKey("landId") }
        if (shape == CuadernoBackupShape.SHARES || shape == CuadernoBackupShape.SPREAD) {
            if (withShares != records.size || withLand != 0) return null
            // `spread` belongs to `version: 5` only; an older file that carries it mixes the shapes.
            val anySpread = gastos.any { (it as? JsonObject)?.containsKey("spread") == true }
            if (shape == CuadernoBackupShape.SHARES && anySpread) return null
            return runCatching {
                strictJson.decodeFromJsonElement(CuadernoBackup.serializer(), element)
            }.getOrNull()
        }
        if (withShares != 0) return null
        val legacy = runCatching {
            strictJson.decodeFromJsonElement(LegacyCuadernoBackup.serializer(), element)
        }.getOrNull() ?: return null
        return migrate(legacy, lands)
    }

    private fun migrate(legacy: LegacyCuadernoBackup, lands: List<ShareLand>): CuadernoBackup? {
        val gastos = mutableListOf<PortableGasto>()
        for (old in legacy.gastos) {
            // The one-land constructor computes the total, so an out-of-range part refuses the file.
            val single = runCatching {
                Gasto(
                    id = old.id,
                    campaignId = old.campaignId,
                    landId = old.landId ?: "general",
                    date = requireNotNull(CuadernoDate.parse(old.date)),
                    categoryId = old.categoryId,
                    description = old.description,
                    amountCents = old.amountCents,
                    productLines = old.productLines.map { it.toProductLine() },
                    jornales = old.jornales?.toJornales(),
                )
            }.getOrNull() ?: return null
            val shares = if (old.landId == null) {
                migrateGeneralShares(single.totalCents, single.date, lands)
            } else {
                single.shares
            }
            gastos += single.copy(shares = shares).toPortable()
        }
        val ingresos = legacy.ingresos.map { old ->
            PortableIngreso(
                id = old.id,
                campaignId = old.campaignId,
                shares = listOf(PortableShare(old.landId, old.amountCents)),
                split = SplitMode.EQUAL.name,
                date = old.date,
                amountCents = old.amountCents,
                categoryId = old.categoryId,
            )
        }
        return CuadernoBackup(legacy.campaigns, legacy.categories, gastos, legacy.entregas, ingresos)
    }
}

/** The stored gasto this portable one holds, with [shares] already computed. */
private fun PortableGasto.toGasto(shares: List<LandShare>, split: SplitMode): Gasto = Gasto(
    id = id,
    campaignId = campaignId,
    shares = shares,
    split = split,
    date = requireNotNull(CuadernoDate.parse(date)),
    categoryId = categoryId,
    description = description,
    amountCents = amountCents,
    productLines = productLines.map { it.toProductLine() },
    jornales = jornales?.toJornales(),
    spread = spread?.let { SpreadPlan(it.count, it.endedCampaign) },
)

private fun PortableProductLine.toProductLine(): ProductLine = ProductLine(
    name = name,
    quantityMilli = quantityMilli,
    unit = unit,
    pricePerUnitCents = pricePerUnitCents,
)

private fun PortableJornales.toJornales(): Jornales = Jornales(personDaysMilli, pricePerJornalCents)

private fun Gasto.toPortable(): PortableGasto = PortableGasto(
    id = id,
    campaignId = campaignId,
    shares = shares.map { PortableShare(it.landId, it.cents, it.trees) },
    split = split.name,
    date = date.toIsoString(),
    categoryId = categoryId,
    description = description,
    amountCents = amountCents,
    productLines = productLines.map { line ->
        PortableProductLine(
            name = line.name,
            quantityMilli = line.quantityMilli,
            unit = line.unit,
            pricePerUnitCents = line.pricePerUnitCents,
        )
    },
    jornales = jornales?.let { jornal ->
        PortableJornales(
            personDaysMilli = jornal.personDaysMilli,
            pricePerJornalCents = jornal.pricePerJornalCents,
        )
    },
    spread = spread?.let { PortableSpread(it.count, it.endedCampaign) },
)

private fun overlaps(first: Campaña, second: Campaña): Boolean =
    first.start <= second.end && second.start <= first.end
