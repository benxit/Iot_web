# Control de Acceso RFID

Sistema de control de acceso para un condominio con NodeMCU, lector RFID, base de datos en AWS y una aplicación Android.

Componentes:

- **App Android** (`AndroidApp/`): proyecto de Android Studio (Kotlin y Jetpack Compose).
- **NodeMCU V3** (`NodeMCU/control_acceso/control_acceso.ino`): lee tarjetas y llaveros con el RC522 y controla el aro LED, el servo y el buzzer.
- **Servidor** (`servidor-aws/`): API REST en **PHP** con base de datos **MySQL** y **phpMyAdmin**, sobre **Apache** en una instancia EC2.
- **Diagrama de conexiones**: `conexion_nodemcu.png`.
- **Capturas de la app**: carpeta `capturas/`.
- **APK compilado**: `ControlAcceso.apk`.

Funcionamiento general:

1. El NodeMCU lee el UID de la tarjeta y lo envía a la API en PHP.
2. La API revisa en MySQL si el sensor está activo y responde.
3. Si es válido, el aro se pone verde y la barrera sube por 10 segundos. Si no, el aro se pone rojo.
4. Cada lectura queda registrada y la app la muestra en pocos segundos.
5. Desde la app se registran tarjetas, se abre o cierra la barrera y se permite o deniega un intento rechazado.

---

## 1. Servidor en AWS (Apache + PHP + MySQL)

### Archivos del servidor

| Archivo | Contenido |
|---|---|
| `api/index.php` | Recibe todas las peticiones `/api/...` y llama a la función que corresponde |
| `api/rutas/*.php` | Funciones de cada parte: sesión, usuarios, sensores, eventos, barrera y NodeMCU |
| `api/config.php` | Datos de conexión a MySQL y clave del NodeMCU |
| `api/.htaccess` | Reglas de Apache para las rutas de la API |
| `db/schema.sql` | Base de datos y tablas |
| `db/datos_ejemplo.php` | Departamentos y usuarios de ejemplo |
| `instalar_ec2.sh` | Instala todo en Ubuntu, incluido phpMyAdmin |
| `instalar_amazon_linux.sh` | Instala todo en Amazon Linux 2023, incluido phpMyAdmin |

### Instancia

- IP elástica: `52.54.38.176`
- Llave: `Descargas\Iot_key.pem`
- Sistema: **Amazon Linux 2023** (usuario `ec2-user`) o Ubuntu 24.04 (usuario `ubuntu`)
- Security group: deben estar abiertos **SSH (22)** y **HTTP (80)** con origen `0.0.0.0/0`

### Instalación rápida en Amazon Linux (usuario ec2-user)

En la consola de AWS: **EC2 → Instances → Connect → EC2 Instance Connect → Connect**, y pegar:

```bash
sudo dnf install -y git && git clone https://github.com/benxit/Iot_web.git && cd Iot_web/servidor-aws && chmod +x *.sh && ./instalar_amazon_linux.sh
```

Instala Apache, PHP, MariaDB (compatible con MySQL), phpMyAdmin y la API.

### Subir e instalar

En PowerShell (en Windows la carpeta Descargas se llama `Downloads`):

```bash
cd $env:USERPROFILE\Downloads
```
```bash
icacls .\Iot_key.pem /inheritance:r
```
```bash
icacls .\Iot_key.pem /grant:r "$($env:USERNAME):(R)"
```
```bash
scp -i .\Iot_key.pem -r "$env:USERPROFILE\Desktop\appmoviloitarduino\servidor-aws" ubuntu@52.54.38.176:~
```
```bash
ssh -i .\Iot_key.pem ubuntu@52.54.38.176
```

Si el proyecto ya está en GitHub (repositorio público), en vez de `scp` se puede descargar directo en la instancia con `git clone https://github.com/benxit/Iot_web.git` y entrar a `Iot_web/servidor-aws`.

Dentro de la instancia:

```bash
cd servidor-aws
```
```bash
sed -i 's/\r$//' instalar_ec2.sh && chmod +x instalar_ec2.sh
```
```bash
./instalar_ec2.sh
```

El script instala Apache, PHP, MySQL y **phpMyAdmin**, crea la base de datos `control_acceso`, copia la API a `/var/www/html/api` y carga los datos de ejemplo.

Para comprobarlo:

- API: `http://52.54.38.176/api/salud` debe responder `{"ok":true,...}`
- phpMyAdmin: `http://52.54.38.176/phpmyadmin`, usuario `admin`, clave `AdminIot2026`

En phpMyAdmin, la base `control_acceso` muestra las tablas `sensores`, `usuarios`, `eventos_acceso`, etc. Al registrar una tarjeta en la app aparece una fila nueva en `sensores`.

Las claves se pueden cambiar al inicio de `instalar_ec2.sh` (`DB_PASS` y `ADMIN_PASS`) antes de ejecutarlo.

### Usuarios de ejemplo

Contraseña de todos: `Acceso2026`

| Correo | Rol | Departamento |
|---|---|---|
| admin101@condominio.cl | Administrador | Torre A, 101 |
| residente101@condominio.cl | Residente | Torre A, 101 |
| admin102@condominio.cl | Administrador | Torre A, 102 |
| admin201@condominio.cl | Administrador | Torre B, 201 |


---

## 2. NodeMCU

### Conexiones

| Componente | Pin | NodeMCU |
|---|---|---|
| RC522 | SDA | D8 |
| | SCK | D5 |
| | MOSI | D7 |
| | MISO | D6 |
| | RST | D3 |
| | GND | G |
| | 3.3V | 3V (no conectar a 5V) |
| Aro LED 12 | DIN | D2 |
| | 5V / GND | línea + / línea − |
| Servo | señal | D1 |
| | rojo / café | línea + / línea − |
| Buzzer (opcional) | S / − | D0 / línea − |
| Alimentación | VU / G | línea + / línea − |

VU entrega 5V solo cuando el NodeMCU está conectado por USB.

### Arduino IDE

1. En **Preferencias → Gestor de URLs Adicionales de Tarjetas**, agregar:
   `http://arduino.esp8266.com/stable/package_esp8266com_index.json`
2. En el **Gestor de tarjetas**, instalar **esp8266**.
3. Instalar las librerías **MFRC522**, **Adafruit NeoPixel** y **ArduinoJson** (versión 7).
4. Seleccionar la placa **NodeMCU 1.0 (ESP-12E Module)**.

### Configuración

En `control_acceso.ino`, cambiar:

```cpp
const char* WIFI_SSID  = "NOMBRE_DE_TU_WIFI";
const char* WIFI_CLAVE = "CLAVE_DE_TU_WIFI";
const char* API_URL    = "http://52.54.38.176";
const char* DEVICE_KEY = "nodemcu-clave-secreta-2026";
```

`API_URL` es la IP pública de la instancia, sin `/` al final. `DEVICE_KEY` debe ser igual a la de `api/config.php`. El ESP8266 solo se conecta a redes WiFi de 2.4 GHz.

Después de subir el código, el Monitor Serie (115200 baudios) muestra si el lector y el WiFi funcionan. En espera, el aro queda en azul tenue.

---

## 3. App Android

1. En Android Studio, abrir la carpeta `AndroidApp` (**File → Open**) y esperar a que termine Gradle Sync.
2. Conectar el teléfono con la depuración USB activada y presionar **Run**.
3. En la pantalla de ingreso, escribir el servidor (`http://IP`), el correo y la contraseña.

También se puede instalar directamente `ControlAcceso.apk`.

### Pantallas

| Pantalla | Función |
|---|---|
| Inicio | Estado de la barrera, botones Abrir y Cerrar, resumen del día y últimos accesos |
| Historial | Registro de accesos con filtros |
| Sensores | Registrar sensores y cambiar su estado (activo, inactivo, perdido, bloqueado) |
| Usuarios | Agregar, modificar y eliminar usuarios del departamento (solo administrador) |
| Perfil | Datos del usuario, del servidor y cierre de sesión |

Cuando un sensor es rechazado, la app muestra un aviso con los datos del intento y los botones **Permitir** y **Denegar**.

---

## 4. Prueba completa

1. Pasar la tarjeta blanca por el lector: aparece como acceso denegado porque todavía no está registrada.
2. En **Sensores → Agregar**, usar **"Usar la última tarjeta leída"**, elegir estado *Activo* y **Guardar**. La tarjeta queda guardada en MySQL.
3. Pasar la tarjeta de nuevo: el aro se pone verde, la barrera sube y baja a los 10 segundos.
4. Pasar el llavero sin registrar: el aro se pone rojo y la app muestra el aviso para permitir o denegar.
5. Probar **Abrir barrera** y **Cerrar barrera** desde la pantalla de inicio.
6. Cambiar el estado de un sensor a *Bloqueado* y comprobar que ya no abre la barrera.

---

## Requisitos de la evaluación

| Requisito | Implementación |
|---|---|
| Varios usuarios por departamento | Tabla `usuarios` y pantalla Usuarios |
| Un administrador por departamento | Índice único `uq_un_admin` en MySQL |
| Permisos del operador | `soloAdmin()` en la API y opciones ocultas en la app |
| Registro de sensores (UID y estado inicial) | `POST /api/sensores` (`crearSensor` en `rutas/sensores.php`) |
| Activar, desactivar, perdido, bloqueado | `PATCH /api/sensores/{id}/estado` |
| Validación con el estado actual | `POST /api/dispositivo/validar` consulta MySQL en cada lectura |
| Abrir y cerrar barrera desde la app | `POST /api/barrera/abrir` y `/cerrar` |
| Registro de aperturas y cierres manuales | Eventos `APERTURA_MANUAL` y `CIERRE_MANUAL` |
| Base de datos en AWS | MySQL en EC2: `departamentos`, `usuarios`, `sensores`, `eventos_acceso`, `sesiones`, `barrera` |
| Acceso válido: verde, barrera arriba 10 s | `abrirBarrera(true)` en el NodeMCU |
| Acceso inválido: rojo y registro | `mostrarDenegado()` y evento `ACCESO_RECHAZADO` |
| Eventos visibles en la app | Consulta automática cada 2 segundos |
| Permitir o denegar un intento | `POST /api/eventos/{id}/permitir` y `/denegar` |

---

## Problemas frecuentes

| Problema | Solución |
|---|---|
| La app no se conecta al servidor | Revisar la IP y que el puerto 80 (HTTP) esté abierto. Probar `http://IP/api/salud` |
| `http://IP/api/salud` responde "Not Found" | Volver a ejecutar `./instalar_ec2.sh` (activa las reglas de Apache) |
| "No se detecta el lector RC522" | Revisar 3.3V y los pines D3, D5, D6, D7 y D8 |
| El NodeMCU no se conecta al WiFi | Usar una red de 2.4 GHz y revisar nombre y clave |
| `API POST ... -> 401` en el Monitor Serie | `DEVICE_KEY` distinta entre el NodeMCU y `/var/www/html/api/config.php` |
| El NodeMCU se reinicia al mover el servo | Usar un cargador de 5V/2A o bajar `BRILLO` |
| Ver errores de PHP | En la instancia: `sudo tail -f /var/log/apache2/error.log` |

---

## Rutas de la API

| Método | Ruta | Uso |
|---|---|---|
| POST | `/api/auth/login` | Inicio de sesión (entrega un token) |
| GET | `/api/barrera` | Estado de la barrera y del NodeMCU |
| POST | `/api/barrera/abrir`, `/api/barrera/cerrar` | Control manual |
| GET | `/api/eventos` | Historial (`desde_id`, `tipo`, `limite`) |
| POST | `/api/eventos/{id}/permitir`, `/denegar` | Respuesta a un intento |
| GET, POST | `/api/sensores` | Listar y registrar sensores |
| GET | `/api/sensores/ultimo-leido` | Último UID no registrado leído por el lector |
| PATCH | `/api/sensores/{id}/estado` | Cambiar estado |
| DELETE | `/api/sensores/{id}` | Dar de baja |
| GET, POST, PUT, DELETE | `/api/usuarios` | Gestión de usuarios (administrador) |
| POST | `/api/dispositivo/validar` | Validación de UID (NodeMCU) |
| GET | `/api/dispositivo/comando` | Órdenes pendientes (NodeMCU) |
| POST | `/api/dispositivo/estado` | Estado de la barrera (NodeMCU) |
