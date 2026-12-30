package com.miflix.native2.data

/** Only auto-tune games confirmed as live; a scheduled or completed game never
 * opens today's unrelated broadcast. Both clubs must appear in the live title. */
internal data class LidomMatchRP301(val id:String,val home:LidomTeam,val away:LidomTeam)
internal object LidomMatchPolicyRP301 {
    fun liveStatus(status:String):Boolean = status.trim().lowercase(java.util.Locale.ROOT) in
        setOf("in progress","live","manager challenge","mound visit","en vivo","en progreso")
    private val aliases=mapOf(
        "licey" to listOf("Licey","Tigres"),
        "aguilas" to listOf("Águilas","Aguilas Cibaeñas","AC"),
        "escogido" to listOf("Escogido","Leones"),
        "gigantes" to listOf("Gigantes","Gigantes del Cibao"),
        "toros" to listOf("Toros","Toros del Este"),
        "estrellas" to listOf("Estrellas","Estrellas Orientales")
    )
    fun matches(title:String,home:LidomTeam,away:LidomTeam):Boolean {
        fun club(team:LidomTeam)=(listOf(team.short,team.name)+aliases[team.id].orEmpty())
            .filter {it.length>=4}.any {LidomUrlPolicy.matchesStation(title,it)}
        val excluded=listOf("previa","pre juego","pregame","post juego","postgame","post partido","resumen","highlights","repetición","replay","rueda de prensa","entrevista","análisis","podcast")
        return home.id!=away.id && club(home) && club(away) && excluded.none {LidomUrlPolicy.matchesStation(title,it)}
    }
}
internal fun LidomGame.liveMatchRP301():LidomMatchRP301? =
    if(LidomMatchPolicyRP301.liveStatus(status)) LidomMatchRP301(id.toString(),home,away) else null
