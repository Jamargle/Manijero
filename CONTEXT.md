# CONTEXT.md — Project Glossary and Product Constraints

Use these terms consistently across product and engineering documents. This is a glossary and stable context, not a roadmap.

## Domain terms

| Term | Definition |
|---|---|
| Olive grower / land manager | Person who owns or manages one or more olive-growing lands |
| Land | A user-managed olive-growing area represented in the app; not necessarily a legal cadastral parcel |
| Zone / paraje | The plain-language place, path, or area that identifies where a land is; required on every saved land, never inferred |
| Variety | The olive variety chosen from the approved shortlist, a short custom `Otra` text, or not yet known |
| Surface | Optional user-entered land area in hectares; absent stays absent, never a zero or a guess |
| Tree count | Optional user-entered number of olive trees; a whole number of at least one |
| Annotated value | A value the person entered on a land. An absent value stays absent: the list summary says `Sin datos` and its caption states how many lands carried it, never `0 ha` or `0 olivos` |
| Land search | Text-only local filter of the saved lands over name, zone, municipality, variety (or custom `Otra` text), water regime and production method; never measures, ids, notes or timestamps, and it neither ranks nor reorders |
| Water regime | Whether a land is dryland, irrigated, mixed, or not yet known |
| Production method | Whether production is conventional, organic, mixed, or not yet known |
| Campaña | The agricultural year the cuaderno groups records by; by default March to March, with its dates adjustable per campaña. Every screen starts on the campaña containing today, else the newest stored by label, else today's March draft |
| Cuaderno | The per-land record of expenses, olive deliveries, and money received, with its campaña totals |
| Gasto | One dated expense under one category, on the whole operation (general) or with its land, optionally carrying a direct amount, product lines, and jornales; at least one of those must exist |
| Gasto general | An expense that belongs to no single land, such as shared machinery, tracks, or repairs; it counts only in the all-lands totals |
| Jornal | One person-day of work; its cost is the number of jornales times the price of one jornal |
| Entrega | One delivery of olives recorded with its weight in kg and its vuelo or suelo origin |
| Vuelo / Suelo | Olives picked from the tree (vuelo) versus collected from the ground (suelo) |
| Prueba (rendimiento) | The oil yield the cooperative reports as a percentage of oil per kg of olives; unknown until it arrives and never estimated by the app |
| Litros de aceite | The oil equivalent of an entrega: weight times rendimiento; absent while the prueba is pending |
| Ingreso | One amount of money received for a land in a campaña, with one of seven built-in categories (`Venta de aceituna` first; custom categories are expense-only); recorded separately from entregas, and several are allowed |
| Rentabilidad | An estimate only: total income minus total expenses in euros, always shown beside both totals |
| PAC | Common Agricultural Policy of the European Union |
| PEPAC | Spain's Strategic Plan for the PAC |
| Solicitud única | Annual application that combines direct aid and other PAC aid |
| SIGPAC | Geographic Information System for Agricultural Parcels |
| FEGA | Spanish Agricultural Guarantee Fund |
| MAPA | Spain's Ministry of Agriculture, Fisheries and Food |
| BOE / BOJA | Spain's Official State Gazette / Official Gazette of Andalusia |
| RAG | Retrieval-Augmented Generation: retrieve source passages, then generate a response grounded in them |
| Abstention | A clear response that the assistant cannot answer safely from available evidence |
| Source-anchored question | Evaluation question with a reviewed expected answer and authoritative source |
| Question glossary (glosario de preguntas) | Owner-approved pairs of a grower's everyday word and the official term; the official term is appended to the search query only, never in place of the grower's words |

## Users and interaction

- **Primary audience:** people with little computer or app experience who own or manage one or multiple olive lands.
- **Language:** user-facing MVP copy and assistant responses are Spanish, using plain everyday language. Project documentation is English.
- **Accessibility baseline:** readable text, high contrast, large controls, short steps, clear recovery, and no unexplained technical terms.
- **Land context:** use all active lands by default; ask the user to choose when the answer materially differs by land. Unknown attributes remain unknown.
- **Privacy:** no account is assumed for MVP. Land records are local by default. Send only the minimum land context needed for a query and exclude personal data from telemetry.

## Product and platform constraints

- **MVP platforms:** Android and Desktop (JVM).
- **Future platform:** iOS is outside MVP delivery; implement business logic and Compose UI in shared `commonMain` so both can be reused later. Keep only platform integrations and entry points platform-specific.
- **Client:** Kotlin Multiplatform + Compose Multiplatform; keep platform-specific services behind narrow boundaries.
- **Answer sources:** approved official material for regulatory claims. A non-official or unverified source must not be presented as legal authority.
- **Budget:** near-zero is a goal/constraint, not a guarantee of ongoing free service. Provider terms, privacy, limits, and migration paths must be reviewed.

## Response principles

- Use only retrieved, approved evidence for factual legal claims.
- Do not invent dates, deadlines, amounts, thresholds, eligibility, or article numbers.
- Cite sources in a way a non-technical user can open and understand.
- Clearly distinguish a general explanation from what is known about the user's specific lands.
- If evidence is absent, ambiguous, expired, conflicting, or not applicable, say what is unknown and suggest a suitable human contact such as the cooperative or Oficina Comarcal Agraria.
- Critical amounts and deadlines need prominent source excerpts and dates.

## Scope markers

- **In MVP:** grounded AI chat, source display, abstention, basic multiple-land create/read/update/delete, land-aware clarification, Android and Desktop, local land storage, the per-land cuaderno (expenses, olive deliveries with la prueba, money received, and estimated profitability per campaña, plus all-lands totals and general expenses), usability validation.
- **Out of MVP:** iOS release, account/cloud sync, shared ownership, precise parcel mapping, invoicing, VAT, payroll, and bank integration beyond the cuaderno, the assistant answering from cuaderno figures, issuing a DAT, document/photo upload, PAC aid calculations, voice input, and unreviewed autonomous content ingestion. The app may only *open* the official DAT tool; it never creates, signs, or validates a DAT.

Last reviewed: 2026-11-28
