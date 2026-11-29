package com.jamarglex.manijero.cuaderno

/**
 * The local cuaderno store: one versioned aggregate with five always-written sections.
 *
 * ```text
 * cuaderno-store-v2
 * campaigns
 * id|label|startIso|endIso
 * categories
 * id|name
 * gastos
 * id|campaignId|landId|dateIso|categoryId|description|amountCents|jornalDaysMilli|jornalPriceCents|lineCount|lineName|lineQuantityMilli|lineUnit|linePriceCents|…
 * entregas
 * id|campaignId|landId|dateIso|weightGrams|rendimientoTenths|origin
 * ingresos
 * id|campaignId|landId|dateIso|categoryId|amountCents
 * ```
 *
 * Every marker is always written, even for an empty section, so an empty store is the six header
 * lines and a reader can tell a complete aggregate from a truncated one. A missing header, a missing
 * or repeated section marker, or markers out of order is not a `cuaderno-store-v2` value at all.
 * A `cuaderno-store-v1` value (ingresos without a category) is still read, with the default
 * category; it is never written again.
 *
 * A record line that cannot be decoded — wrong field count, an invalid date or number, a blank
 * required value, a gasto with no amount source — is skipped whole, as this format has always read.
 * A record whose campaña or category reference is missing is skipped for the same reason. With
 * `requireEveryRecord`, the mode the automatic copies use, one skipped line makes the whole value
 * unreadable, so a partial copy is never offered as a complete one.
 *
 * Absent optional fields are empty. `landId` empty means a general gasto, and `origin` is last so a
 * pending prueba never leaves a trailing empty field.
 */
internal object CuadernoStoreFormat {
    private const val HEADER = "cuaderno-store-v2"
    private const val HEADER_V1 = "cuaderno-store-v1"
    private const val CAMPAIGNS = "campaigns"
    private const val CATEGORIES = "categories"
    private const val GASTOS = "gastos"
    private const val ENTREGAS = "entregas"
    private const val INGRESOS = "ingresos"
    private const val SEPARATOR = "|"
    private const val GASTO_FIXED_FIELDS = 10
    private const val GASTO_LINE_FIELDS = 4
    private const val ENTREGA_FIELDS = 7
    private const val INGRESO_FIELDS = 6
    private const val INGRESO_FIELDS_V1 = 5
    private const val CAMPAIGN_FIELDS = 4
    private const val CATEGORY_FIELDS = 2

    private val MARKERS = listOf(CAMPAIGNS, CATEGORIES, GASTOS, ENTREGAS, INGRESOS)

    fun encode(snapshot: CuadernoSnapshot): String {
        val lines = mutableListOf(HEADER)
        lines += CAMPAIGNS
        snapshot.campaigns.forEach { lines += encodeLine(campaignFields(it)) }
        lines += CATEGORIES
        snapshot.categories.forEach { lines += encodeLine(listOf(it.id, it.name)) }
        lines += GASTOS
        snapshot.gastos.forEach { lines += encodeLine(gastoFields(it)) }
        lines += ENTREGAS
        snapshot.entregas.forEach { lines += encodeLine(entregaFields(it)) }
        lines += INGRESOS
        snapshot.ingresos.forEach { lines += encodeLine(ingresoFields(it)) }
        return lines.joinToString("\n")
    }

    /** The whole aggregate [value] holds, or `null` when it is not one complete store. */
    fun decode(value: String?, requireEveryRecord: Boolean = false): CuadernoSnapshot? {
        if (value.isNullOrEmpty()) return null
        val lines = value.lineSequence().toList()
        val legacy = lines.firstOrNull() == HEADER_V1
        if (lines.firstOrNull() != HEADER && !legacy) return null
        val positions = MARKERS.map { marker ->
            val found = lines.indices.filter { lines[it] == marker }
            if (found.size != 1) return null
            found.single()
        }
        if (positions != positions.sorted()) return null
        if (positions.first() != 1) return null
        val sections = positions.mapIndexed { index, start ->
            val end = positions.getOrNull(index + 1) ?: lines.size
            val section = lines.subList(start + 1, end)
            if (section.any { it in MARKERS }) return null
            section
        }

        var skipped = false
        val decodedCampaigns = sections[0].map(::decodeCampaign)
        skipped = skipped || decodedCampaigns.any { it == null }
        val campaigns = mutableListOf<Campaña>()
        decodedCampaigns.filterNotNull().forEach { campaign ->
            val clashes = campaigns.any { stored ->
                stored.label == campaign.label || overlaps(stored, campaign)
            }
            if (clashes) skipped = true else campaigns += campaign
        }
        val campaignIds = campaigns.map { it.id }.toSet()

        val decodedCategories = sections[1].map(::decodeCategory)
        skipped = skipped || decodedCategories.any { it == null }
        val categories = mutableListOf<GastoCategory>()
        decodedCategories.filterNotNull().forEach { category ->
            if (categories.any { it.id == category.id }) skipped = true else categories += category
        }
        val categoryIds = BUILT_IN_GASTO_CATEGORIES.map { it.id }.toSet() + categories.map { it.id }

        val decodedGastos = sections[2].map(::decodeGasto)
        skipped = skipped || decodedGastos.any { it == null }
        val gastos = decodedGastos.filterNotNull().filter { gasto ->
            val kept = gasto.campaignId in campaignIds && gasto.categoryId in categoryIds
            if (!kept) skipped = true
            kept
        }

        val decodedEntregas = sections[3].map(::decodeEntrega)
        skipped = skipped || decodedEntregas.any { it == null }
        val entregas = decodedEntregas.filterNotNull().filter { entrega ->
            val kept = entrega.campaignId in campaignIds
            if (!kept) skipped = true
            kept
        }

        val decodedIngresos = sections[4].map { decodeIngreso(it, legacy) }
        skipped = skipped || decodedIngresos.any { it == null }
        val ingresos = decodedIngresos.filterNotNull().filter { ingreso ->
            val kept = ingreso.campaignId in campaignIds &&
                BUILT_IN_INGRESO_CATEGORIES.any { it.id == ingreso.categoryId }
            if (!kept) skipped = true
            kept
        }

        if (requireEveryRecord && skipped) return null
        return CuadernoSnapshot(
            campaigns = campaigns,
            categories = categories,
            gastos = gastos,
            entregas = entregas,
            ingresos = ingresos,
        )
    }

    private fun overlaps(first: Campaña, second: Campaña): Boolean =
        first.start <= second.end && second.start <= first.end

    private fun encodeLine(fields: List<String>): String =
        fields.joinToString(SEPARATOR, transform = ::escapeToken)

    private fun campaignFields(campaign: Campaña): List<String> = listOf(
        campaign.id,
        campaign.label,
        campaign.start.toIsoString(),
        campaign.end.toIsoString(),
    )

    private fun gastoFields(gasto: Gasto): List<String> = buildList {
        add(gasto.id)
        add(gasto.campaignId)
        add(gasto.landId.orEmpty())
        add(gasto.date.toIsoString())
        add(gasto.categoryId)
        add(gasto.description.orEmpty())
        add(gasto.amountCents?.toString().orEmpty())
        add(gasto.jornales?.personDaysMilli?.toString().orEmpty())
        add(gasto.jornales?.pricePerJornalCents?.toString().orEmpty())
        add(gasto.productLines.size.toString())
        gasto.productLines.forEach { line ->
            add(line.name)
            add(line.quantityMilli.toString())
            add(line.unit)
            add(line.pricePerUnitCents.toString())
        }
    }

    private fun entregaFields(entrega: Entrega): List<String> = listOf(
        entrega.id,
        entrega.campaignId,
        entrega.landId,
        entrega.date.toIsoString(),
        entrega.weightGrams.toString(),
        entrega.rendimientoTenths?.toString().orEmpty(),
        entrega.origin.name,
    )

    private fun ingresoFields(ingreso: Ingreso): List<String> = listOf(
        ingreso.id,
        ingreso.campaignId,
        ingreso.landId,
        ingreso.date.toIsoString(),
        ingreso.categoryId,
        ingreso.amountCents.toString(),
    )

    private fun decodeCampaign(line: String): Campaña? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size == CAMPAIGN_FIELDS)
        Campaña(
            id = fields[0],
            label = fields[1],
            start = requireNotNull(CuadernoDate.parse(fields[2])),
            end = requireNotNull(CuadernoDate.parse(fields[3])),
        )
    }.getOrNull()

    private fun decodeCategory(line: String): GastoCategory? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size == CATEGORY_FIELDS)
        val category = GastoCategory(id = fields[0], name = fields[1])
        require(BUILT_IN_GASTO_CATEGORIES.none { it.id == category.id }) { "A built-in id is not a custom category" }
        category
    }.getOrNull()

    private fun decodeGasto(line: String): Gasto? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size >= GASTO_FIXED_FIELDS)
        val lineCount = fields[9].toInt()
        require(lineCount >= 0)
        require(fields.size == GASTO_FIXED_FIELDS + lineCount * GASTO_LINE_FIELDS)
        val jornalDays = fields[7].ifEmpty { null }
        val jornalPrice = fields[8].ifEmpty { null }
        require((jornalDays == null) == (jornalPrice == null)) { "Incomplete jornales" }
        val productLines = (0 until lineCount).map { index ->
            val start = GASTO_FIXED_FIELDS + index * GASTO_LINE_FIELDS
            ProductLine(
                name = fields[start],
                quantityMilli = fields[start + 1].toLong(),
                unit = fields[start + 2],
                pricePerUnitCents = fields[start + 3].toLong(),
            )
        }
        Gasto(
            id = fields[0],
            campaignId = fields[1],
            landId = fields[2].ifEmpty { null },
            date = requireNotNull(CuadernoDate.parse(fields[3])),
            categoryId = fields[4],
            description = fields[5].ifEmpty { null },
            amountCents = fields[6].ifEmpty { null }?.toLong(),
            productLines = productLines,
            jornales = if (jornalDays == null) {
                null
            } else {
                Jornales(
                    personDaysMilli = jornalDays.toLong(),
                    pricePerJornalCents = requireNotNull(jornalPrice).toLong(),
                )
            },
        )
    }.getOrNull()

    private fun decodeEntrega(line: String): Entrega? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size == ENTREGA_FIELDS)
        Entrega(
            id = fields[0],
            campaignId = fields[1],
            landId = fields[2],
            date = requireNotNull(CuadernoDate.parse(fields[3])),
            weightGrams = fields[4].toLong(),
            rendimientoTenths = fields[5].ifEmpty { null }?.toLong(),
            origin = EntregaOrigin.valueOf(fields[6]),
        )
    }.getOrNull()

    /** A v1 store line has five fields and reads as the default category; v2 has six, strictly. */
    private fun decodeIngreso(line: String, legacy: Boolean): Ingreso? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size == if (legacy) INGRESO_FIELDS_V1 else INGRESO_FIELDS)
        Ingreso(
            id = fields[0],
            campaignId = fields[1],
            landId = fields[2],
            date = requireNotNull(CuadernoDate.parse(fields[3])),
            categoryId = if (legacy) DEFAULT_INGRESO_CATEGORY_ID else fields[4],
            amountCents = fields[if (legacy) 4 else 5].toLong(),
        )
    }.getOrNull()

    /** Escapes one field/identifier of the line format. Shared with the durable purge marker. */
    internal fun escapeToken(value: String): String = value
        .replace("%", "%25")
        .replace(SEPARATOR, "%7C")
        .replace("\n", "%0A")
        .replace("\r", "%0D")

    internal fun unescapeToken(value: String): String = value
        .replace("%0D", "\r")
        .replace("%0A", "\n")
        .replace("%7C", SEPARATOR)
        .replace("%25", "%")
}
