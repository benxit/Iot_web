<?php
// Estado de la barrera y control manual desde la app

// GET /api/barrera -> { estado, nodemcu_en_linea, ultimo_contacto, actualizado }
function estadoBarrera(): never
{
    usuarioActual();
    $b = fila(
        "SELECT estado, ultimo_contacto, actualizado,
                (ultimo_contacto IS NOT NULL AND ultimo_contacto > UTC_TIMESTAMP(3) - INTERVAL 15 SECOND) AS en_linea
           FROM barrera WHERE id = 1"
    );
    responder([
        'estado' => $b['estado'],
        'nodemcu_en_linea' => (bool) $b['en_linea'],
        'ultimo_contacto' => fechaIso($b['ultimo_contacto']),
        'actualizado' => fechaIso($b['actualizado']),
    ]);
}

// POST /api/barrera/abrir  (administrador y residentes)
function abrirBarrera(): never
{
    $yo = usuarioActual();
    enviarComando('ABRIR');
    registrarEvento([
        'id_usuario' => $yo['id_usuario'],
        'id_departamento' => $yo['id_departamento'],
        'tipo_evento' => 'APERTURA_MANUAL',
        'resultado' => 'PERMITIDO',
        'origen' => 'APP',
        'detalle' => 'Barrera abierta desde la app',
    ]);
    responder(['mensaje' => 'Abriendo barrera']);
}

// POST /api/barrera/cerrar
function cerrarBarrera(): never
{
    $yo = usuarioActual();
    enviarComando('CERRAR');
    registrarEvento([
        'id_usuario' => $yo['id_usuario'],
        'id_departamento' => $yo['id_departamento'],
        'tipo_evento' => 'CIERRE_MANUAL',
        'resultado' => 'PERMITIDO',
        'origen' => 'APP',
        'detalle' => 'Barrera cerrada desde la app',
    ]);
    responder(['mensaje' => 'Cerrando barrera']);
}
