package com.miflix.native2.ui
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.miflix.native2.player.BluetoothSyncRP300
import com.miflix.native2.player.SubtitleTiming
import kotlinx.coroutines.delay

internal data class BluetoothRouteRP300(val label:String,val key:String)
private fun bluetoothRouteRP300(manager:AudioManager):BluetoothRouteRP300? = runCatching {
    val outputs=if(Build.VERSION.SDK_INT>=33) manager.getAudioDevicesForAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build())
        else manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
    val device=outputs.filter {it.type==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || (Build.VERSION.SDK_INT>=31 && it.type==AudioDeviceInfo.TYPE_BLE_HEADSET)}.singleOrNull() ?: return@runCatching null
    if(Build.VERSION.SDK_INT>=33 && outputs.size!=1) return@runCatching null
    val name=device.productName.toString().ifBlank {"Bluetooth"}
    val address=if(Build.VERSION.SDK_INT>=28) device.address.orEmpty() else ""
    val key=java.security.MessageDigest.getInstance("SHA-256").digest((device.type.toString()+"|"+name+"|"+address).toByteArray(Charsets.UTF_8)).joinToString("") {"%02x".format(it.toInt() and 255)}
    BluetoothRouteRP300(name,key)
}.getOrNull()

internal class BluetoothCalibrationRP300(context:Context,private val timing:SubtitleTiming) {
    private val prefs=context.getSharedPreferences("brunio_bt_sync",Context.MODE_PRIVATE)
    var route by mutableStateOf<BluetoothRouteRP300?>(null); private set
    var offset by mutableLongStateOf(0L); private set
    fun update(next:BluetoothRouteRP300?) {
        if(route==next)return
        route=next
        offset=next?.let {BluetoothSyncRP300.clamp(prefs.getLong(it.key,0L))} ?: 0L
        timing.bluetoothDelayMsRP300=offset
    }
    fun apply(value:Long) {
        val active=route ?: return
        offset=BluetoothSyncRP300.clamp(value)
        timing.bluetoothDelayMsRP300=offset
        prefs.edit().putLong(active.key,offset).apply()
    }
    fun reset() {timing.bluetoothDelayMsRP300=0L;route=null;offset=0L}
}
@Composable
internal fun rememberBluetoothCalibrationRP300(timing:SubtitleTiming,enabled:Boolean):BluetoothCalibrationRP300 {
    val context=LocalContext.current.applicationContext
    val calibration=remember(timing,context) {BluetoothCalibrationRP300(context,timing)}
    DisposableEffect(calibration,enabled) {
        val manager=context.getSystemService(AudioManager::class.java)
        val handler=Handler(Looper.getMainLooper())
        val callback=object:AudioDeviceCallback() {
            private fun refresh() {if(enabled && manager!=null) calibration.update(bluetoothRouteRP300(manager))}
            override fun onAudioDevicesAdded(addedDevices:Array<out AudioDeviceInfo>)=refresh()
            override fun onAudioDevicesRemoved(removedDevices:Array<out AudioDeviceInfo>)=refresh()
        }
        if(enabled && manager!=null) {calibration.update(bluetoothRouteRP300(manager));manager.registerAudioDeviceCallback(callback,handler)}
        else calibration.reset()
        onDispose {if(enabled && manager!=null) manager.unregisterAudioDeviceCallback(callback);calibration.reset()}
    }
    LaunchedEffect(calibration,enabled) {
        if(enabled && Build.VERSION.SDK_INT>=33) {
            val manager=context.getSystemService(AudioManager::class.java) ?: return@LaunchedEffect
            while(true) {delay(2500);calibration.update(bluetoothRouteRP300(manager))}
        }
    }
    return calibration
}
@Composable
internal fun BluetoothSyncDialogRP300(calibration:BluetoothCalibrationRP300,close:()->Unit) {
    val route=calibration.route
    TvSideRP287(tr("Sincronizar audio Bluetooth","Bluetooth audio sync"),close,width=390.dp) {first ->
        if(route==null) {
            Text(tr("Conecta tus audífonos Bluetooth.","Connect Bluetooth headphones."),color=Color.White,fontSize=18.sp)
            FocusButton(tr("Cerrar","Close"),Modifier.focusRequester(first),onClick=close)
        } else {
            Text(route.label,color=Color.White,fontSize=19.sp)
            Text((if(calibration.offset>0) "+" else "")+calibration.offset+" ms",color=Color.White,fontSize=30.sp)
            Text(tr("Si el sonido llega tarde, aumenta el valor. Si llega antes, redúcelo.","If sound is late, increase the value. If sound is early, reduce it."),color=Muted,fontSize=15.sp)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                FocusButton("−25 ms",Modifier.focusRequester(first)) {calibration.apply(calibration.offset-25)}
                FocusButton("+25 ms") {calibration.apply(calibration.offset+25)}
            }
            FocusButton(tr("Probar +200 ms","Try +200 ms")) {calibration.apply(200L)}
            FocusButton(tr("Restablecer (0 ms)","Reset (0 ms)")) {calibration.apply(0L)}
            FocusButton(tr("Listo","Done"),onClick=close)
        }
    }
}
