# BruniO

Repositorio de las cuatro aplicaciones BruniO. Las versiones de cada plataforma se mantienen independientes; móvil y TV comparten el código Android que realmente utilizan ambos builds.

## Estructura

| Plataforma | Carpeta | Entrada / compilación |
| --- | --- | --- |
| Android TV / Fire TV | [tv/](tv/) | Gradle `:app`; manifiesto y punto de entrada TV |
| Android móvil | [mobile/](mobile/) | Gradle `:mobile`; manifiesto y punto de entrada móvil |
| Web | [web/](web/) | `index.html`, PWA, reproductor; páginas de pairing/party en `web/pairing-pages/` |
| Windows PC | [pc/](pc/) | `brunio-desktop2`: Compose Desktop (MSI); `brunio-pc`: cliente Python/Qt legado, compartido como fuente de recursos por el build actual |
| Android compartido | [android-shared/](android-shared/) | UI, datos, reproducción, recursos, assets y tests utilizados por las dos apps Android |
| Backend compartido | [supabase/](supabase/) | Edge Functions, configuración y SQL manual/optativo |
| Verificación | [tests/](tests/), [verification/](verification/) | Pruebas y herramientas de regresión; CI en `.github/workflows/` |
| Documentación | [documentation/](documentation/) | Guías, historial necesario de migraciones, fuentes y licencias |

[Bruni Gastos](bruni-gastos/) es un proyecto independiente dentro del mismo repositorio y no forma parte de BruniO.

## Compilar y probar

- TV: desde la raíz, `gradle :app:testDebugUnitTest :app:assembleDebug` (Android SDK 36, Gradle 8.13, Java 17). El nombre lógico `:app` y el APK de salida se conservaron; su carpeta ahora es `tv/`.
- Móvil: `gradle :mobile:testDebugUnitTest :mobile:assembleDebug`.
- Web: `node --test tests/web/home39.test.mjs`; servir `web/` con un servidor HTTP local.
- PC: [guía Compose Desktop](pc/brunio-desktop2/README.md) y [guía del cliente Qt](pc/brunio-pc/README.md). En GitHub Actions, **BruniO Desktop integration candidate** genera el MSI.
- Para releases Android se usan los mismos secretos y certificado permanente. Véase la [guía de firma](documentation/guides/RC17_SETUP.md). No se deben publicar APK debug; un cambio de versión requiere aumentar `versionCode`.
- Las builds de Android en PR son de validación. En main, un push solo publica cuando sube el versionCode; un lanzamiento manual debe ser intencional.
- SQL en `supabase/manual-sql/` y `supabase/optional-sql/` conserva los nombres y contenido de las migraciones históricas. **No se ejecuta automáticamente**; consultar las [notas correspondientes](documentation/migration-notes/).

## Descargas

Se conservan los mismos application IDs, canales y URLs de release; cada build extrae su versión de su propio manifiesto/configuración.

- [TV — native-latest](https://github.com/Randy3m2/miflix-tv-native/releases/tag/native-latest)
- [Móvil — mobile-latest](https://github.com/Randy3m2/miflix-tv-native/releases/tag/mobile-latest)
- [PC — releases Windows](https://github.com/Randy3m2/miflix-tv-native/releases)
- GitHub Pages publica únicamente `web/pairing-pages/` para conservar las URLs públicas `/pair/` y `/party/`.

Las notas de versiones antiguas y snapshots descartados permanecen recuperables en el historial de Git y en sus releases. No se ha reescrito el historial, eliminado tags, modificado la base de datos ni cambiado los binarios publicados.

## Licencias y créditos

Consultar [atribuciones y licencia GPLv3 derivada de NuvioTV](documentation/attribution/RP200_NUVIO_ATTRIBUTION.md), [licencia de PC y terceros](pc/brunio-pc/THIRD_PARTY_NOTICES.md) y [fuentes de assets](documentation/attribution/). El cliente Desktop2 utiliza un upstream Nuvio fijado; se mantienen los avisos de licencia y obligaciones de distribución documentadas en su README.
