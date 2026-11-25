<?php
// Funciones comunes: respuestas JSON, sesion, permisos y eventos.

function responder($datos, int $codigo = 200): never
{
    http_response_code($codigo);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode($datos, JSON_UNESCAPED_UNICODE);
    exit;
}

function error(string $mensaje, int $codigo = 400): never
{
    responder(['error' => $mensaje], $codigo);
}

// Cuerpo JSON de la peticion como arreglo
function cuerpo(): array
{
    $texto = file_get_contents('php://input');
    if ($texto === false || trim($texto) === '') {
        return [];
    }
    $datos = json_decode($texto, true);
    if (!is_array($datos)) {
        error('JSON mal formado');
    }
    return $datos;
}

// Valor de una cabecera HTTP sin importar mayusculas
function encabezado(string $nombre): ?string
{
    if (function_exists('getallheaders')) {
        foreach (getallheaders() as $clave => $valor) {
            if (strcasecmp($clave, $nombre) === 0) {
                return $valor;
            }
        }
    }
    $clave = 'HTTP_' . strtoupper(str_replace('-', '_', $nombre));
    return $_SERVER[$clave] ?? $_SERVER['REDIRECT_' . $clave] ?? null;
}

// "2026-11-25 03:23:33.888" -> "2026-11-25T03:23:33.888Z" (formato que lee la app)
function fechaIso(?string $valor): ?string
{
    return $valor === null ? null : str_replace(' ', 'T', $valor) . 'Z';
}

function fechasIso(array $filas, array $campos): array
{
    foreach ($filas as &$f) {
        foreach ($campos as $c) {
            if (array_key_exists($c, $f)) {
                $f[$c] = fechaIso($f[$c]);
            }
        }
    }
    return $filas;
}

function normalizarUid($uid): string
{
    return preg_replace('/[^0-9A-F]/', '', strtoupper((string) $uid));
}

function correoValido(string $email): bool
{
    return filter_var($email, FILTER_VALIDATE_EMAIL) !== false;
}

// ---------- Sesion de la app ----------

function usuarioActual(): array
{
    $auth = encabezado('Authorization') ?? '';
    $token = str_starts_with($auth, 'Bearer ') ? substr($auth, 7) : '';
    if ($token === '') {
        error('Debes iniciar sesión', 401);
    }

    $u = fila(
        "SELECT u.id_usuario, u.nombre, u.email, u.rol, u.estado, u.telefono, u.rut,
                u.id_departamento, d.numero, d.torre, d.condominio
           FROM sesiones s
           JOIN usuarios u      ON u.id_usuario = s.id_usuario
           JOIN departamentos d ON d.id_departamento = u.id_departamento
          WHERE s.token = ? AND s.expira > UTC_TIMESTAMP()",
        [$token]
    );
    if ($u === null) {
        error('Sesión expirada, vuelve a ingresar', 401);
    }
    if ($u['estado'] !== 'ACTIVO') {
        error('Tu usuario está ' . strtolower($u['estado']), 403);
    }
    return $u;
}

function soloAdmin(array $u): void
{
    if ($u['rol'] !== 'ADMIN') {
        error('Solo el administrador del departamento puede hacer esto', 403);
    }
}

function requiereDispositivo(): void
{
    if (encabezado('X-Device-Key') !== DEVICE_KEY) {
        error('Clave de dispositivo incorrecta', 401);
    }
}

function usuarioPublico(array $u): array
{
    return [
        'id_usuario' => $u['id_usuario'],
        'nombre' => $u['nombre'],
        'email' => $u['email'],
        'rol' => $u['rol'],
        'estado' => $u['estado'],
        'telefono' => $u['telefono'],
        'rut' => $u['rut'],
        'id_departamento' => $u['id_departamento'],
        'departamento' => [
            'numero' => $u['numero'],
            'torre' => $u['torre'],
            'condominio' => $u['condominio'],
        ],
    ];
}

// ---------- Eventos y comandos ----------

function registrarEvento(array $e): int
{
    ejecutar(
        "INSERT INTO eventos_acceso
           (id_sensor, id_usuario, id_departamento, codigo_sensor, tipo_evento,
            resultado, origen, detalle, atendido, fecha_hora)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, UTC_TIMESTAMP(3))",
        [
            $e['id_sensor'] ?? null,
            $e['id_usuario'] ?? null,
            $e['id_departamento'] ?? null,
            $e['codigo_sensor'] ?? null,
            $e['tipo_evento'],
            $e['resultado'],
            $e['origen'] ?? 'RFID',
            $e['detalle'] ?? null,
            $e['atendido'] ?? 0,
        ]
    );
    return (int) db()->lastInsertId();
}

// Deja una orden pendiente; el NodeMCU la recoge en su siguiente consulta (~1 s)
function enviarComando(string $comando): void
{
    ejecutar(
        "UPDATE barrera
            SET comando = ?, comando_id = comando_id + 1, comando_en = UTC_TIMESTAMP(3)
          WHERE id = 1",
        [$comando]
    );
}

// Consulta base de eventos con nombres legibles
const SELECT_EVENTOS = "
  SELECT e.id_evento, e.tipo_evento, e.resultado, e.origen, e.detalle, e.atendido,
         e.fecha_hora, e.codigo_sensor, e.id_sensor, e.id_usuario,
         s.tipo   AS tipo_sensor,
         u.nombre AS nombre_usuario,
         CASE WHEN d.id_departamento IS NULL THEN NULL
              ELSE CONCAT('Torre ', d.torre, ' · Depto ', d.numero) END AS departamento
    FROM eventos_acceso e
    LEFT JOIN sensores s      ON s.id_sensor = e.id_sensor
    LEFT JOIN usuarios u      ON u.id_usuario = e.id_usuario
    LEFT JOIN departamentos d ON d.id_departamento = e.id_departamento";
