package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SourcePickerGroupingRP259Test {
    private val base = "https://authorized.example/manifest.json"
    private val configured = "https://authorized.example/alternate/manifest.json"
    private val id = AddonPriorityRP2.id(base)
    private val secondId = AddonPriorityRP2.id(configured)
    private fun row(label:String,number:Int,source:String=id) =
        StreamChoice("Video","https://video.example/clip-$number","Authorized sample",
            addonName=label,sourceAddonId=source)
    @Test fun metadataArrivalDoesNotHidePreviouslyReturnedRows() {
        val rows=listOf(row("authorized.example · 1",1))
        val before=SourcePickerGroupingRP259.groups(listOf(InstalledSourceAddonRP2(id,"authorized.example · 1","authorized.example")),rows)
        val after=SourcePickerGroupingRP259.groups(listOf(InstalledSourceAddonRP2(id,"Configured Source · 1","authorized.example")),rows)
        assertEquals(1,before.size)
        assertEquals(1,after.size)
        assertEquals(before.single().id,after.single().id)
        assertEquals("Configured Source · 1",after.single().label)
        assertEquals(rows,SourcePickerGroupingRP259.filtered(rows,before.single().id))
    }
    @Test fun sameHostConfigsRemainDistinctAndPaginationSurvivesLabelChange() {
        val rows=listOf(row("Generic · 1",1),row("Configured · 1",2),row("Generic · 2",1,secondId))
        val installed=listOf(InstalledSourceAddonRP2(id,"Configured · 1","authorized.example"),InstalledSourceAddonRP2(secondId,"Configured · 2","authorized.example"))
        val groups=SourcePickerGroupingRP259.groups(installed,rows)
        assertEquals(2,groups.size)
        assertEquals(rows.take(2),SourcePickerGroupingRP259.filtered(rows,groups.first().id))
        assertEquals(rows.takeLast(1),SourcePickerGroupingRP259.filtered(rows,groups.last().id))
        val sizes=mapOf(groups.first().id to 1,groups.last().id to 1)
        val pages=mapOf(groups.first().id to 1)
        assertEquals(listOf(rows[0],rows[2]),SourcePaginationRP12.visible(rows,sizes,pages,groupBy=SourcePickerGroupingRP259::rowKey))
        assertNotEquals(SourcePaginationRP12.key(rows[0]),SourcePaginationRP12.key(rows[2]))
        assertEquals(SourcePaginationRP12.key(rows[0]),SourcePaginationRP12.key(rows[0].copy(addonName="Renamed")))
    }
    @Test fun unconfiguredSourcesKeepTheirOwnDisplayGroup() {
        val rows=listOf(row("Authorized external",1,""))
        val group=SourcePickerGroupingRP259.groups(emptyList(),rows).single()
        assertEquals("Authorized external",group.label)
        assertEquals(rows,SourcePickerGroupingRP259.filtered(rows,group.id))
    }
    @Test fun repositoryRowsStayInTheirGroupWhenManifestIsInspectedLater()=runBlocking {
        val repo=StreamRepository(base) {url,_ ->
            if(url.endsWith("/manifest.json")) """{"name":"Authorized Source","resources":["stream"]}"""
            else """{"streams":[{"name":"Video","title":"Authorized sample","url":"https://video.example/clip.mp4"}]}"""
        }
        val rows=repo.resolve("tt1234567","movie") {}
        assertEquals(id,rows.single().sourceAddonId)
        val before=SourcePickerGroupingRP259.groups(repo.sourceAddons(),rows).single()
        repo.inspectSourceAddons()
        val after=SourcePickerGroupingRP259.groups(repo.sourceAddons(),rows).single()
        assertEquals(before.id,after.id)
        assertEquals("Authorized Source · 1",after.label)
        assertEquals(rows,SourcePickerGroupingRP259.filtered(rows,after.id))
    }
}
