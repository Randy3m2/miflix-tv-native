package com.miflix.native2.data
import org.junit.Assert.*
import org.junit.Test
class LidomMatchRP301Test {
    private val licey=LidomTeam("licey",1,"Tigres del Licey","Licey","","","")
    private val aguilas=LidomTeam("aguilas",2,"Águilas Cibaeñas","Águilas","","","")
    @Test fun exactMatch() {
        assertTrue(LidomMatchPolicyRP301.matches("EN VIVO: ÁGUILAS CIBAEÑAS VS TIGRES DEL LICEY",licey,aguilas))
        assertTrue(LidomMatchPolicyRP301.matches("Licey vs Aguilas",licey,aguilas))
        assertFalse(LidomMatchPolicyRP301.matches("Licey vs Toros",licey,aguilas))
        assertFalse(LidomMatchPolicyRP301.matches("Prevía Licey vs Águilas",licey,aguilas))
        assertFalse(LidomMatchPolicyRP301.matches("Repetición Licey vs Águilas",licey,aguilas))
    }
    @Test fun onlyGamesInProgress() {
        assertTrue(LidomMatchPolicyRP301.liveStatus("In Progress"))
        assertFalse(LidomMatchPolicyRP301.liveStatus("Scheduled"))
        assertFalse(LidomMatchPolicyRP301.liveStatus("Final"))
    }
    @Test fun selectsCorrectLiveCard() {
        val page="""<script>var ytInitialData = {"contents":[{"videoRenderer":{"videoId":"live1234567","title":{"simpleText":"Licey vs Toros"},"isLiveNow":true}},{"videoRenderer":{"videoId":"live7654321","title":{"simpleText":"Licey vs Aguilas"},"isLiveNow":true}}]};</script>"""
        assertEquals("live7654321",LidomYouTubeLive.find(page,accept={LidomMatchPolicyRP301.matches(it.title,licey,aguilas)})?.id)
    }
}
