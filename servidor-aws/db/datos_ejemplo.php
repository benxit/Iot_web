<?php
// Carga departamentos y usuarios de ejemplo.
// Uso (en la carpeta servidor-aws):  php db/datos_ejemplo.php

require __DIR__ . '/../api/config.php';
require __DIR__ . '/../api/db.php';

const CLAVE = 'Acceso2026';   // contraseña de todos los usuarios de ejemplo

$departamentos = [
    ['A', '101', 1],
    ['A', '102', 1],
    ['B', '201', 2],
];

$usuarios = [
    ['A', '101', 'Administrador 101', 'admin101@condominio.cl', 'ADMIN'],
    ['A', '101', 'Residente 101', 'residente101@condominio.cl', 'OPERADOR'],
    ['A', '102', 'Administrador 102', 'admin102@condominio.cl', 'ADMIN'],
    ['B', '201', 'Administrador 201', 'admin201@condominio.cl', 'ADMIN'],
];

foreach ($departamentos as [$torre, $numero, $piso]) {
    ejecutar("INSERT IGNORE INTO departamentos (torre, numero, piso) VALUES (?, ?, ?)", [$torre, $numero, $piso]);
}

$hash = password_hash(CLAVE, PASSWORD_DEFAULT);
foreach ($usuarios as [$torre, $numero, $nombre, $email, $rol]) {
    $d = fila("SELECT id_departamento FROM departamentos WHERE torre = ? AND numero = ?", [$torre, $numero]);
    ejecutar(
        "INSERT IGNORE INTO usuarios (id_departamento, nombre, email, password_hash, rol) VALUES (?, ?, ?, ?, ?)",
        [$d['id_departamento'], $nombre, $email, $hash, $rol]
    );
}
ejecutar("INSERT IGNORE INTO barrera (id, estado) VALUES (1, 'CERRADA')");

echo "Datos de ejemplo cargados. Contraseña de todos: " . CLAVE . PHP_EOL;
foreach ($usuarios as $u) {
    echo '  ' . str_pad($u[4], 9) . $u[3] . PHP_EOL;
}
