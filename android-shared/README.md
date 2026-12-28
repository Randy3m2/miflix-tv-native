# Android shared source

Este directorio es la única fuente de Android compartida por TV y móvil: código Kotlin/Java, recursos, assets, bibliotecas nativas si existen, y pruebas unitarias. No es un módulo APK autónomo; Gradle lo incorpora desde `tv/build.gradle` y `mobile/build.gradle`. No copiar estos archivos a otros directorios ni mantener espejos.
