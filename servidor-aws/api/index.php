<?php
// API REST del control de acceso RFID (Apache + PHP + MySQL en EC2).
// Todas las peticiones a /api/... llegan a este archivo (ver .htaccess).

require __DIR__ . '/config.php';
require __DIR__ . '/db.php';
require __DIR__ . '/funciones.php';
require __DIR__ . '/rutas/auth.php';
require __DIR__ . '/rutas/usuarios.php';
require __DIR__ . '/rutas/sensores.php';
require __DIR__ . '/rutas/eventos.php';
require __DIR__ . '/rutas/barrera.php';
require __DIR__ . '/rutas/dispositivo.php';

header('Access-Control-Allow-Origin: *');

set_exception_handler(function (Throwable $e) {
    error_log((string) $e);
    if ($e instanceof PDOException && $e->getCode() == 23000) {
        error('Ese dato ya existe', 409);
    }
    error('Error interno del servidor', 500);
});

$metodo = $_SERVER['REQUEST_METHOD'];
$ruta = parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH);
$inicio = strpos($ruta, '/api/');
$ruta = rtrim($inicio === false ? $ruta : substr($ruta, $inicio), '/');

$rutas = [
    ['GET',    '#^/api/salud$#',                     'salud'],
    ['POST',   '#^/api/auth/login$#',                'login'],
    ['GET',    '#^/api/auth/yo$#',                   'yo'],

    ['GET',    '#^/api/usuarios$#',                  'listarUsuarios'],
    ['POST',   '#^/api/usuarios$#',                  'crearUsuario'],
    ['PUT',    '#^/api/usuarios/(\d+)$#',            'editarUsuario'],
    ['DELETE', '#^/api/usuarios/(\d+)$#',            'eliminarUsuario'],

    ['GET',    '#^/api/sensores$#',                  'listarSensores'],
    ['GET',    '#^/api/sensores/ultimo-leido$#',     'ultimoLeido'],
    ['POST',   '#^/api/sensores$#',                  'crearSensor'],
    ['PATCH',  '#^/api/sensores/(\d+)/estado$#',     'cambiarEstadoSensor'],
    ['PUT',    '#^/api/sensores/(\d+)$#',            'editarSensor'],
    ['DELETE', '#^/api/sensores/(\d+)$#',            'eliminarSensor'],

    ['GET',    '#^/api/eventos$#',                   'listarEventos'],
    ['POST',   '#^/api/eventos/(\d+)/permitir$#',    'permitirIntento'],
    ['POST',   '#^/api/eventos/(\d+)/denegar$#',     'denegarIntento'],

    ['GET',    '#^/api/barrera$#',                   'estadoBarrera'],
    ['POST',   '#^/api/barrera/abrir$#',             'abrirBarrera'],
    ['POST',   '#^/api/barrera/cerrar$#',            'cerrarBarrera'],

    ['POST',   '#^/api/dispositivo/validar$#',       'validarTarjeta'],
    ['GET',    '#^/api/dispositivo/comando$#',       'comandoPendiente'],
    ['POST',   '#^/api/dispositivo/estado$#',        'estadoDispositivo'],
];

foreach ($rutas as [$m, $patron, $funcion]) {
    if ($m === $metodo && preg_match($patron, $ruta, $partes)) {
        $funcion(...array_map('intval', array_slice($partes, 1)));
    }
}

error('Ruta no encontrada', 404);
