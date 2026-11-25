<?php
// Historial de accesos y respuesta a intentos rechazados (Permitir / Denegar)

const TIPOS_EVENTO = ['ACCESO_VALIDO', 'ACCESO_RECHAZADO', 'APERTURA_MANUAL', 'CIERRE_MANUAL'];

// Un usuario ve los eventos de su departamento y los de tarjetas no registradas
const EVENTO_VISIBLE = '(e.id_departamento = ? OR e.id_departamento IS NULL)';

// GET /api/eventos?desde_id=0&limite=50&tipo=ACCESO_RECHAZADO
function listarEventos(): never
{
    $yo = usuarioActual();
    $desde = (int) ($_GET['desde_id'] ?? 0);
    $limite = min(max((int) ($_GET['limite'] ?? 50), 1), 200);
    $tipo = strtoupper((string) ($_GET['tipo'] ?? ''));

    $condiciones = [EVENTO_VISIBLE, 'e.id_evento > ?'];
    $parametros = [$yo['id_departamento'], $desde];
    if (in_array($tipo, TIPOS_EVENTO, true)) {
        $condiciones[] = 'e.tipo_evento = ?';
        $parametros[] = $tipo;
    }

    $filas = consulta(
        SELECT_EVENTOS . ' WHERE ' . implode(' AND ', $condiciones) .
        " ORDER BY e.id_evento DESC LIMIT $limite",
        $parametros
    );
    responder(fechasIso($filas, ['fecha_hora']));
}

function eventoVisible(array $yo, int $id): ?array
{
    return fila(
        'SELECT e.* FROM eventos_acceso e WHERE e.id_evento = ? AND ' . EVENTO_VISIBLE,
        [$id, $yo['id_departamento']]
    );
}

// POST /api/eventos/{id}/permitir -> aro verde y barrera arriba 10 s
function permitirIntento(int $id): never
{
    $yo = usuarioActual();
    $ev = eventoVisible($yo, $id);
    if ($ev === null) error('Evento no encontrado', 404);
    if ($ev['tipo_evento'] !== 'ACCESO_RECHAZADO') error('Solo se puede responder a un acceso rechazado');
    if ($ev['atendido']) error('Otro usuario ya respondió este intento', 409);

    enviarComando('PERMITIR');
    ejecutar("UPDATE eventos_acceso SET atendido = 1 WHERE id_evento = ?", [$ev['id_evento']]);
    registrarEvento([
        'id_sensor' => $ev['id_sensor'],
        'id_usuario' => $yo['id_usuario'],
        'id_departamento' => $yo['id_departamento'],
        'codigo_sensor' => $ev['codigo_sensor'],
        'tipo_evento' => 'APERTURA_MANUAL',
        'resultado' => 'PERMITIDO',
        'origen' => 'APP',
        'detalle' => 'Acceso permitido desde la app (intento #' . $ev['id_evento'] . ')',
        'atendido' => 1,
    ]);
    responder(['mensaje' => 'Acceso permitido: barrera levantada']);
}

// POST /api/eventos/{id}/denegar -> aro rojo, la barrera no se mueve
function denegarIntento(int $id): never
{
    $yo = usuarioActual();
    $ev = eventoVisible($yo, $id);
    if ($ev === null) error('Evento no encontrado', 404);
    if ($ev['tipo_evento'] !== 'ACCESO_RECHAZADO') error('Solo se puede responder a un acceso rechazado');

    enviarComando('DENEGAR');
    ejecutar(
        "UPDATE eventos_acceso SET atendido = 1, detalle = CONCAT(IFNULL(detalle, ''), ' · Denegado por ', ?)
          WHERE id_evento = ?",
        [$yo['nombre'], $ev['id_evento']]
    );
    responder(['mensaje' => 'Acceso denegado']);
}
