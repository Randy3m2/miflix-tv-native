# Bruni Gastos

Página de finanzas personales en español para celular y computadora. Usa Supabase Auth y Postgres. El frontend es estático y no requiere instalación de paquetes.

## Cómo usarla

1. Entra con tu correo o pulsa **Probar con datos de ejemplo**. La prueba vive en memoria y se borra al recargar. Si usas una computadora compartida, desmarca **Recordarme en este dispositivo** y cierra sesión al terminar.
2. Selecciona el mes y RD$ o US$. Registra cada cobro como ingreso. El saldo del mes se calcula con los ingresos y gastos del período, sin arrastrar el mes anterior ni aplicar un tipo de cambio.
3. Añade un gasto, elige una categoría común o crea una con ícono y color. Desde Movimientos puedes filtrar, editar y eliminar.
4. En **Gastos fijos**, crea un pago mensual con primer vencimiento y último mes opcional. El día 31 se ajusta al último día disponible. Marca la casilla para registrar el pago. Ajusta el importe real y la fecha del mes si hace falta. Desmarcarlo retira el movimiento después de confirmar. Para terminar un gasto con historial, indica el último mes.
5. **Después de pagar** resta del saldo las obligaciones del mes aún pendientes. Un pago fijo se registra desde su casilla. Evita crear además una entrada manual para el mismo gasto.
6. Exporta el mes completo y la moneda activa en PDF, Excel o CSV. Los filtros del historial no limitan el reporte. Los pendientes sin pagar se quedan fuera de los movimientos. Los archivos incluyen los montos aunque la vista los oculte.

## Estructura y configuración

- El directorio `dist/` es la aplicación. Abre `dist/index.html` en un navegador moderno para probar la demo. Para desarrollo se puede servir también por HTTP en localhost.
- En Vercel se usa la raíz de esta aplicación (`bruni-gastos` en el repositorio compartido con BruniO) y la carpeta de salida `dist`. La configuración de publicación y cabeceras está en `vercel.json`.
- `dist/config.js` usa únicamente la URL y la clave publicable de Supabase. El navegador se comunica directamente con Auth y la Data API. No uses claves de servicio ni secretos en ese archivo.
- La base dedicada de Bruni Gastos ya tiene las tablas. `schema.sql` sirve para reproducir el esquema en **otro proyecto vacío**. No se debe volver a ejecutar en la base existente.
- Para cada dominio de producción, configura **Authentication → URL Configuration** en Supabase con la URL HTTPS final para que el enlace de confirmación regrese al sitio. Si replicas la app para otro proyecto, actualiza también el origen permitido en la política de contenido de Vercel.
- Las reglas de acceso se basan en el identificador de la cuenta. Cada registro tiene una revisión que permite detectar conflictos de edición. Un índice único impide repetir un pago fijo del mismo mes. Los importes se almacenan en centavos enteros.
- La sesión recordada usa el almacenamiento del navegador. Sin esta opción se mantiene en la pestaña. Las contraseñas no se almacenan en la aplicación. Los movimientos y las categorías se leen de Supabase al iniciar sesión, volver a la ventana o pulsar **Sincronizar ahora**.
- Para los correos de registro de clientes externos, revisa la configuración de envío de Supabase antes de abrir el servicio a más usuarios.

## Pruebas

Con Node.js 22 o posterior, ejecuta desde la carpeta de esta aplicación.

```sh
node tests/ledger.cjs
node tests/bills.cjs
node tests/session.cjs
```

La prueba de sesión simula HTTP sin usar credenciales. `tests/isolation.sql` verifica el aislamiento y la unicidad de los pagos en una transacción de prueba que finaliza con ROLLBACK. Está destinada a una base de pruebas de Supabase.

## Recursos

La marca Bruni Gastos se incluye en `dist/assets/bruni.png`. DM Sans y los íconos Lucide conservan sus licencias en la carpeta de recursos.

