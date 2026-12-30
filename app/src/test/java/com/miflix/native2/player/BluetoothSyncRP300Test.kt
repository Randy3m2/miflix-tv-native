package com.miflix.native2.player
import org.junit.Assert.assertEquals
import org.junit.Test
import com.miflix.native2.ui.HeadphoneKeysRP300
class BluetoothSyncRP300Test {
 @Test fun offset() {
  assertEquals(800_000L,BluetoothSyncRP300.positionUs(1_000_000L,200,false))
  assertEquals(1_200_000L,BluetoothSyncRP300.positionUs(1_000_000L,-200,false))
  assertEquals(1_000_000L,BluetoothSyncRP300.positionUs(1_000_000L,200,true))
  assertEquals(Long.MIN_VALUE,BluetoothSyncRP300.positionUs(Long.MIN_VALUE,200,false))
  assertEquals(0L,BluetoothSyncRP300.positionUs(50_000L,200,false))
  assertEquals(500L,BluetoothSyncRP300.clamp(900L))
 }
 @Test fun rewind() {
  assertEquals(20_000L,HeadphoneKeysRP300.target(30_000L))
  assertEquals(0L,HeadphoneKeysRP300.target(5_000L))
 }
}
