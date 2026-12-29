package com.miflix.native2.ui

import com.miflix.native2.data.SourceProviderReport
import com.miflix.native2.data.SourceProviderReport.State
import com.miflix.native2.data.SourcePickerGroupingRP259.Group

internal fun sourceProviderStatus(
    selection: SourceSelection,
    groupId: String,
    groups: List<Group>,
    visible: Int
): String {
    if (selection.loading) return tr("Buscando enlaces…", "Looking for links…")
    val reports = selection.providerReports
    if (groupId.isNotEmpty()) {
        val report = reports[groupId]
        if (report != null) return report.describe()
        if (reports.isNotEmpty() && visible == 0) {
            return tr("Esta fuente no se consultó.", "This source was not queried.")
        }
    } else {
        val failed = groups.filter { reports[it.id]?.failed == true }
        if (failed.isNotEmpty()) {
            val first = failed.first()
            val more = if (failed.size > 1) " (+${failed.size - 1})" else ""
            return first.label + " · " + reports.getValue(first.id).describe() + more
        }
    }
    if (selection.incomplete) return tr("Búsqueda incompleta. Actualiza los enlaces.",
        "Incomplete search. Refresh links.")
    if (visible == 0) return tr("Sin enlaces disponibles. Selecciona una fuente para ver el detalle.",
        "No links available. Select a source for details.")
    return ""
}

private fun SourceProviderReport.describe(): String {
    val result = when (state) {
        State.READY -> when {
            direct == 0 && torrents > 0 -> tr("Sin enlaces directos · $torrents torrents omitidos",
                "No direct links · $torrents torrents skipped")
            direct == 0 -> tr("La fuente respondió sin enlaces directos.", "The source returned no direct links.")
            else -> tr("$accepted de $direct enlaces pasaron los filtros.", "$accepted of $direct links passed the filters.")
        }
        State.HTTP -> "HTTP $httpCode"
        State.DNS -> tr("No se pudo resolver el servidor (DNS).", "Server name lookup failed (DNS).")
        State.TIMEOUT -> tr("Se agotó el tiempo de la petición.", "The request timed out.")
        State.NETWORK -> tr("Falló la conexión.", "Connection failed.")
        State.INVALID -> tr("Respuesta de enlaces inválida.", "Invalid link response.")
        State.TOO_LARGE -> tr("La respuesta supera los 6 MB.", "Response exceeds 6 MB.")
        State.DEADLINE -> tr("Se alcanzó el límite de búsqueda de 40 s.", "Search reached its 40 s limit.")
        State.PENDING -> tr("Consultando la fuente…", "Contacting source…")
        State.FAILED -> tr("Falló la consulta.", "Source lookup failed.")
    }
    return if (attempts > 1) result + tr(" · 2 intentos", " · 2 attempts") else result
}
