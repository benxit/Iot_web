<?php
// Sensores RFID (tarjetas y llaveros).
// Listar: todos los usuarios del depto. Agregar / cambiar estado / eliminar: solo ADMIN.

const ESTADOS_SENSOR = ['ACTIVO', 'INACTIVO', 'PERDIDO', 'BLOQUEADO'];
const TIPOS_SENSOR = ['TARJETA', 'LLAVERO'];

function sensorDeMiDepto(array $yo, int $id): ?array
{
    return fila(
        "SELECT * FROM sensores WHERE id_sensor = ? AND id_departamento = ? AND fecha_baja IS NULL",
        [$id, $yo['id_departamento']]
    );
}

function usuarioEnDepto(array $yo, int $idUsuario): bool
{
    return fila(
        "SELECT id_usuario FROM usuarios WHERE id_usuario = ? AND id_departamento = ?",
        [$idUsuario, $yo['id_departamento']]
    ) !== null;
}

// GET /api/sensores
function listarSensores(): never
{
    $yo = usuarioActual();
    $filas = consulta(
        "SELECT s.id_sensor, s.codigo_sensor, s.tipo, s.estado, s.descripcion,
                s.fecha_alta, s.id_usuario, u.nombre AS nombre_usuario
           FROM sensores s LEFT JOIN usuarios u ON u.id_usuario = s.id_usuario
          WHERE s.id_departamento = ? AND s.fecha_baja IS NULL
          ORDER BY s.fecha_alta DESC, s.id_sensor DESC",
        [$yo['id_departamento']]
    );
    responder(fechasIso($filas, ['fecha_alta']));
}

// GET /api/sensores/ultimo-leido -> ultimo UID no registrado que paso por el lector
function ultimoLeido(): never
{
    $yo = usuarioActual();
    soloAdmin($yo);
    $f = fila(
        "SELECT codigo_sensor, fecha_hora FROM eventos_acceso
          WHERE origen = 'RFID' AND id_sensor IS NULL AND codigo_sensor IS NOT NULL
            AND fecha_hora > UTC_TIMESTAMP(3) - INTERVAL 10 MINUTE
          ORDER BY id_evento DESC LIMIT 1"
    );
    if ($f === null) {
        error('Pasa la tarjeta nueva por el lector y vuelve a intentar', 404);
    }
    $f['fecha_hora'] = fechaIso($f['fecha_hora']);
    responder($f);
}

// POST /api/sensores  { codigo_sensor, tipo, estado, id_usuario?, descripcion? }
function crearSensor(): never
{
    $yo = usuarioActual();
    soloAdmin($yo);
    $d = cuerpo();
    $codigo = normalizarUid($d['codigo_sensor'] ?? '');
    $tipo = strtoupper((string) ($d['tipo'] ?? 'TARJETA'));
    $estado = strtoupper((string) ($d['estado'] ?? 'ACTIVO'));
    $descripcion = trim((string) ($d['descripcion'] ?? '')) ?: null;
    $idUsuario = !empty($d['id_usuario']) ? (int) $d['id_usuario'] : $yo['id_usuario'];

    if (strlen($codigo) < 4 || strlen($codigo) > 32) error('Código (UID) no válido. Ej: A1B2C3D4');
    if (!in_array($tipo, TIPOS_SENSOR, true)) error('Tipo no válido');
    if (!in_array($estado, ESTADOS_SENSOR, true)) error('Estado no válido');
    if (!usuarioEnDepto($yo, $idUsuario)) error('El usuario no pertenece a tu departamento');

    $existe = fila("SELECT * FROM sensores WHERE codigo_sensor = ?", [$codigo]);
    if ($existe !== null && $existe['fecha_baja'] === null) {
        error('Ese sensor ya está registrado', 409);
    }

    if ($existe !== null) {
        // Estaba dado de baja: se reutiliza el registro
        ejecutar(
            "UPDATE sensores SET tipo = ?, estado = ?, id_departamento = ?, id_usuario = ?,
                    descripcion = ?, fecha_alta = UTC_TIMESTAMP(), fecha_baja = NULL
              WHERE id_sensor = ?",
            [$tipo, $estado, $yo['id_departamento'], $idUsuario, $descripcion, $existe['id_sensor']]
        );
        responder(['id_sensor' => $existe['id_sensor'], 'mensaje' => 'Sensor registrado'], 201);
    }

    ejecutar(
        "INSERT INTO sensores (codigo_sensor, tipo, estado, id_departamento, id_usuario, descripcion, fecha_alta)
         VALUES (?, ?, ?, ?, ?, ?, UTC_TIMESTAMP())",
        [$codigo, $tipo, $estado, $yo['id_departamento'], $idUsuario, $descripcion]
    );
    responder(['id_sensor' => (int) db()->lastInsertId(), 'mensaje' => 'Sensor registrado'], 201);
}

// PATCH /api/sensores/{id}/estado  { estado }
function cambiarEstadoSensor(int $id): never
{
    $yo = usuarioActual();
    soloAdmin($yo);
    $estado = strtoupper((string) (cuerpo()['estado'] ?? ''));
    if (!in_array($estado, ESTADOS_SENSOR, true)) error('Estado no válido');
    $s = sensorDeMiDepto($yo, $id);
    if ($s === null) error('Sensor no encontrado', 404);
    ejecutar("UPDATE sensores SET estado = ? WHERE id_sensor = ?", [$estado, $s['id_sensor']]);
    responder(['mensaje' => 'Estado actualizado']);
}

// PUT /api/sensores/{id}  { tipo?, id_usuario?, descripcion? }
function editarSensor(int $id): never
{
    $yo = usuarioActual();
    soloAdmin($yo);
    $s = sensorDeMiDepto($yo, $id);
    if ($s === null) error('Sensor no encontrado', 404);
    $d = cuerpo();
    $tipo = !empty($d['tipo']) ? strtoupper((string) $d['tipo']) : $s['tipo'];
    $descripcion = array_key_exists('descripcion', $d) ? (trim((string) $d['descripcion']) ?: null) : $s['descripcion'];
    $idUsuario = !empty($d['id_usuario']) ? (int) $d['id_usuario'] : $s['id_usuario'];
    if (!in_array($tipo, TIPOS_SENSOR, true)) error('Tipo no válido');
    if ($idUsuario !== null && !usuarioEnDepto($yo, $idUsuario)) error('El usuario no pertenece a tu departamento');
    ejecutar(
        "UPDATE sensores SET tipo = ?, descripcion = ?, id_usuario = ? WHERE id_sensor = ?",
        [$tipo, $descripcion, $idUsuario, $s['id_sensor']]
    );
    responder(['mensaje' => 'Sensor actualizado']);
}

// DELETE /api/sensores/{id}  -> baja (se mantiene en el historial)
function eliminarSensor(int $id): never
{
    $yo = usuarioActual();
    soloAdmin($yo);
    $s = sensorDeMiDepto($yo, $id);
    if ($s === null) error('Sensor no encontrado', 404);
    ejecutar(
        "UPDATE sensores SET estado = 'INACTIVO', fecha_baja = UTC_TIMESTAMP() WHERE id_sensor = ?",
        [$s['id_sensor']]
    );
    responder(['mensaje' => 'Sensor eliminado']);
}
