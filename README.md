# Crocanti Chicken · App CLIENTE

Aplicación Android para que el cliente explore el catálogo, arme su carrito,
elija delivery o recojo, pague con QR, siga su pedido y califique la entrega.

Parte del sistema **Crocanti Chicken**, compuesto por tres apps Android, un
backend REST con Neon PostgreSQL y un CRM web.

## Arquitectura

Patrón **MVVM + Offline-First** con Kotlin y Jetpack Compose:

```text
Compose Screen
     │
     ▼
ViewModel (StateFlow / mutableStateOf)
     │
     ▼
Repository ──────────────► Retrofit + JWT ──────► API REST
     │                                              │
     ▼                                              ▼
Room (caché, carrito, pedidos, cola)          Neon PostgreSQL
     │
     ▼
SyncWorker (WorkManager) ──► POST /api/sync ──► reintentos idempotentes
```

Capas principales:

- `ui/screens` → pantallas Compose.
- `viewmodel` → estado de UI y acciones.
- `data/repository` → reglas de negocio y sincronización.
- `data/local` → Room: productos, carrito, pedidos, usuarios y operaciones pendientes.
- `data/remote` → Retrofit, DTOs e interceptor JWT.
- `data/mapper` → DTO ↔ entidad Room ↔ modelo.
- `util` → cálculos puros: delivery, totales, zona de 5 km, QR, estados.
- `worker` → sincronización periódica y manual.

### Flujo offline

1. El pedido se guarda en Room con un `uuidOperation`.
2. Se encola en `operaciones_pendientes`.
3. `SyncWorker` reintenta con el **mismo UUID** cuando hay red.
4. El backend aplica `ON CONFLICT (uuid_operation)` para no duplicar.
5. La app marca el pedido como `SINCRONIZADO` y guarda el `idRemoto`.

## Funcionalidades

- Catálogo con categorías y promociones.
- Carrito con cantidades y subtotales.
- Delivery con validación de zona de **5 km** o recojo en tienda.
- Pago QR y confirmación del abono por el banco.
- Seguimiento del pedido, ETA y mapa del repartidor.
- Historial, cancelación hasta `EN_COCINA` y calificación de 1 a 5 estrellas.
- Login con JWT y acceso offline a usuarios ya autenticados.
- Sincronización manual y automática con estados `PENDIENTE`, `ENVIANDO`, `SINCRONIZADO` y `ERROR`.

## Requisitos

- Android Studio reciente.
- JDK 17 o 21.
- Android SDK 37 (`compileSdk 37`, `targetSdk 37`, `minSdk 24`).
- Backend Crocanti disponible por HTTPS (Render) o local.
- Google Maps API key (opcional; sin ella se muestra un aviso).

## Cómo ejecutar

```powershell
git clone https://github.com/46855344-ux/WallpaCrocante_Cliente.git
cd WallpaCrocante_Cliente
```

Crea `local.properties` con tu SDK y, si usarás mapas, tu clave local
(**no lo subas al repositorio**):

```properties
sdk.dir=C:\\Users\\TU_USUARIO\\AppData\\Local\\Android\\Sdk
MAPS_API_KEY=TU_CLAVE_AQUI
```

Compila contra Render (valor por defecto):

```powershell
.\gradlew.bat :app:assembleDebug
```

O contra el backend local:

```powershell
.\gradlew.bat :app:assembleDebug -PbaseUrl=http://127.0.0.1:3000/
adb reverse tcp:3000 tcp:3000
```

Instala el APK:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

### Pruebas

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Cubren estados, totales, cálculo de zona, QR, pago, cancelación y mapeo del catálogo.

## Capturas

Pedido creado con conexión:

![Pedido online](docs/capturas/01_pedido_online.png)

Pedido guardado sin conexión:

![Pedido offline](docs/capturas/02_pedido_offline.png)

Sincronización completada:

![Sincronización](docs/capturas/03_sync_sincronizado.png)

Icono de la app:

<img src="docs/capturas/icono.png" alt="Icono CLIENTE" width="120">

## Estructura del proyecto

```text
app/src/main/java/com/example/crocanti_chiken_s5/
├── data/
│   ├── local/          # Room, DAOs, entidades, sesión
│   ├── remote/         # Retrofit, DTOs, TokenStore
│   ├── mapper/
│   └── repository/
├── di/                 # AppContainer
├── model/
├── ui/                 # screens, components, navigation, theme
├── util/               # reglas puras y testeables
├── viewmodel/
└── worker/             # SyncWorker
```

## Seguridad

- No se versionan `.env`, `local.properties`, keystores ni claves.
- La `MAPS_API_KEY` se inyecta desde `local.properties` en tiempo de compilación.
- El JWT se envía como `Authorization: Bearer <token>`.
- Las contraseñas locales se almacenan con PBKDF2 + sal.

## Repositorios relacionados

- [ADMIN](https://github.com/46855344-ux/S8_ADMIN)
- [REPARTIDOR](https://github.com/46855344-ux/REPARTIDOR_APP)
- [Backend + CRM](https://github.com/46855344-ux/crocanti_ML_ETA_PBI)
