# Despliegue académico Restaurant Fast

Estado del 22-nov-2026: `https://restaurantfast.40.233.20.55.sslip.io`, release
`/srv/restaurantfast/releases/20261122-r4`, enlace `/srv/restaurantfast/current`.
No es una migración de Railway. Se usa una base nueva de demostración autorizada.
La validación y hashes están en `../../docs/validation/2026-11-22-oracle.md`.

## Construir una release

1. Backend con Java17: `mvn package` (incluye tests). Copiar el JAR generado como
   `app.jar` junto a estos archivos. `Dockerfile.runtime` consume ese artefacto
   ya verificado; no ejecuta Maven en la VM compartida.
2. Web: `npm ci`, `npm run lint`, tests y build con `CI=true` y
   `REACT_APP_API_URL=https://<PUBLIC_HOST>`. Copiar el contenido de `build/` a
   `web/`. Conservar también el APK verificado en `web/downloads/` si se ofrece
   descarga. Nunca copiar archivos de accesos o firma a ese directorio.
3. Servidor Ubuntu con [Docker/Compose](https://docs.docker.com/engine/install/ubuntu/).
   Hostname público resolviendo a la IP, 80/443 disponibles y reglas de red sólo
   para el servicio web. En esta VM se agregó un NSG propio conservando los
   controles y servicios anteriores. MySQL no publica puertos; API sólo loopback.
4. Copiar `.env.example` a `.env`, modo 600, con secretos aleatorios propios.
   `PUBLIC_HOST` es sólo el hostname, sin https://. `RELEASE_ID` etiqueta la
   imagen. No reutilizar credenciales del otro proyecto alojado en la VM.
5. Crear la imagen y levantar base/API: `sudo docker compose build api` y
   `sudo docker compose up -d db api`. Verificar logs y `curl
   http://127.0.0.1:15454/api/food`. Los volúmenes preservan BD/uploads/reports.
6. Iniciar web con `sudo docker compose up -d web`. Caddy obtiene y renueva el
   certificado, según su [documentación HTTPS](https://caddyserver.com/docs/automatic-https).
   Verificar el certificado desde fuera de la VM, no sólo el proceso interno.

## Primera semilla, exclusivamente en una base nueva

Activar `DEMO_BOOTSTRAP_ENABLED=true` y proporcionar `APP_DEMO_PASSWORD` privada
de 12 caracteres o más. El perfil demo crea cuatro cuentas en el dominio
`restaurantfast.demo`: propietario, cliente, administrador y gerente. Son datos
de demostración; la clave no se guarda en Git ni se incorpora al APK.

La semilla crea un restaurante, una categoría, cinco alimentos y 14 órdenes
históricas ficticias, con pagos `DEMO_SYNTHETIC`. No se presenta su total como
ingreso real. Una base con datos ajenos a la semilla se rechaza. La transacción
y la identidad del propietario evitan una carga parcial o duplicada.

Para instalar las fotos originales versionadas y permitir nuevas cargas:

```sh
sudo docker compose exec --user 0 api mkdir -p /app/uploads/product-images
sudo docker compose cp demo-images/. api:/app/uploads/product-images/
sudo docker compose exec --user 0 api chown -R 10001:10001 /app/uploads/product-images
```

`demo-images/manifest.json` conserva URL de procedencia, referencia del proyecto
y SHA256. Las imágenes se copiaron de las fotografías ya usadas en el proyecto;
no se generaron para esta entrega.

Después de confirmar los cuatro roles, catálogo y relaciones, retirar el flag
(`false`) y vaciar `APP_DEMO_PASSWORD` de la configuración del servicio, conservando
la clave de acceso en la custodia privada del dueño. Reaplicar Compose y verificar
que las filas se mantienen. La release actual ya tiene la semilla desactivada.

## Comprobación y recuperación

Controles: HTTPS, cinco fotos descargables, 14 órdenes demo / $816.000 COP,
cliente/gerente sin permiso de demanda y propietario/admin autorizados. El
escenario de referencia devuelve 49.577291514433696. Probar también el menú del
panel sin filtros: los booleanos deben enviarse como false, nunca undefined.

Revisar `sudo docker compose ps`, logs, reinicios/OOM y memoria. Límites por
servicio: API 900 MiB / 0.75 CPU, BD 600 MiB / 0.4 CPU, Caddy 128 MiB / 0.1 CPU.
Esto no reemplaza comprobar que el otro sistema del host conserva su operación.

Antes de actualizar, respaldar la base mediante mysqldump con transacción única
y los uploads. El corte inicial está en
`/srv/restaurantfast/backups/demo-inicial-20261122.sql`, privado. Conservar los
bytes de la release anterior y cotejar hashes tras publicar. No ejecutar
`docker compose down -v` para actualizar: elimina datos. Una reversión de código
debe conservar el estado de la base y sus operaciones posteriores.

Stripe/SMTP requieren sus credenciales reales de prueba/configuración. No se
habilitó Ollama/MCP público ni el DW legado en esta VM. No dar por probadas esas
integraciones por haber aprobado el despliegue de catálogo y minería v2.
