<?php
// Rutas que usa el NodeMCU (protegidas con la cabecera X-Device-Key)

function marcarContacto(): void
{
    ejecutar("UPDATE barrera SET ultimo_contacto = UTC_TIMESTAMP(3) WHERE id = 1");
}

// POST /api/dispositivo/validar  { uid } -> { permitido, motivo, nombre, departamento, id_evento }
function validarTarjeta(): never
{
    requiereDispositivo();
    $uid = normalizarUid(cuerpo()['uid'] ?? '');
    if (strlen($uid) < 4) error('UID no válido');
    marcarContacto();

    $s = fila(
        "SELECT s.*, u.nombre AS nombre_usuario, u.estado AS estado_usuario, d.numero, d.torre
           FROM sensores s
           LEFT JOIN usuarios u ON u.id_usuario = s.id_usuario
           JOIN departamentos d ON d.id_departamento = s.id_departamento
          WHERE s.codigo_sensor = ? AND s.fecha_baja IS NULL",
        [$uid]
    );

    $permitido = false;
    if ($s === null) {
        $motivo = 'Tarjeta no registrada';
    } elseif ($s['estado'] !== 'ACTIVO') {
        $motivo = 'Sensor ' . strtolower($s['estado']);
    } elseif ($s['id_usuario'] !== null && $s['estado_usuario'] !== 'ACTIVO') {
        $motivo = 'Usuario ' . strtolower($s['estado_usuario']);
    } else {
        $permitido = true;
        $motivo = 'Acceso válido';
    }

    $idEvento = registrarEvento([
        'id_sensor' => $s['id_sensor'] ?? null,
        'id_usuario' => $s['id_usuario'] ?? null,
        'id_departamento' => $s['id_departamento'] ?? null,
        'codigo_sensor' => $uid,
        'tipo_evento' => $permitido ? 'ACCESO_VALIDO' : 'ACCESO_RECHAZADO',
        'resultado' => $permitido ? 'PERMITIDO' : 'DENEGADO',
        'origen' => 'RFID',
        'detalle' => $motivo,
        'atendido' => $permitido ? 1 : 0,
    ]);

    if ($permitido) {
        ejecutar("UPDATE barrera SET estado = 'ABIERTA', actualizado = UTC_TIMESTAMP(3) WHERE id = 1");
    }

    responder([
        'permitido' => $permitido,
        'motivo' => $motivo,
        'nombre' => $s['nombre_usuario'] ?? null,
        'departamento' => $s !== null ? $s['torre'] . '-' . $s['numero'] : null,
        'id_evento' => $idEvento,
    ]);
}

// GET /api/dispositivo/comando -> { comando: null | ABRIR | CERRAR | PERMITIR | DENEGAR }
// La orden se entrega una sola vez y vence a los 15 segundos.
function comandoPendiente(): never
{
    requiereDispositivo();
    marcarContacto();
    $b = fila(
        "SELECT comando, comando_id FROM barrera
          WHERE id = 1 AND comando IS NOT NULL
            AND comando_en > UTC_TIMESTAMP(3) - INTERVAL 15 SECOND"
    );
    if ($b === null) {
        ejecutar("UPDATE barrera SET comando = NULL WHERE id = 1 AND comando IS NOT NULL");
        responder(['comando' => null]);
    }
    // Solo se borra si no llego otra orden entre medio
    $borradas = ejecutar("UPDATE barrera SET comando = NULL WHERE id = 1 AND comando_id = ?", [$b['comando_id']]);
    responder(['comando' => $borradas ? $b['comando'] : null, 'id' => $b['comando_id']]);
}

// POST /api/dispositivo/estado  { estado: ABIERTA | CERRADA }
function estadoDispositivo(): never
{
    requiereDispositivo();
    $estado = strtoupper((string) (cuerpo()['estado'] ?? ''));
    if (!in_array($estado, ['ABIERTA', 'CERRADA'], true)) error('Estado no válido');
    ejecutar(
        "UPDATE barrera SET estado = ?, ultimo_contacto = UTC_TIMESTAMP(3), actualizado = UTC_TIMESTAMP(3) WHERE id = 1",
        [$estado]
    );
    responder(['ok' => true]);
}
