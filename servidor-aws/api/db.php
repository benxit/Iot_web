<?php
// Conexion a MySQL con PDO. Todas las fechas se guardan en UTC.

function db(): PDO
{
    static $pdo = null;
    if ($pdo === null) {
        $pdo = new PDO(
            'mysql:host=' . DB_HOST . ';dbname=' . DB_NOMBRE . ';charset=utf8mb4',
            DB_USUARIO,
            DB_CLAVE,
            [
                PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
                PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                PDO::ATTR_EMULATE_PREPARES => false,
                PDO::ATTR_STRINGIFY_FETCHES => false,
            ]
        );
        $pdo->exec("SET time_zone = '+00:00'");
    }
    return $pdo;
}

// SELECT que devuelve todas las filas
function consulta(string $sql, array $parametros = []): array
{
    $st = db()->prepare($sql);
    $st->execute($parametros);
    return $st->fetchAll();
}

// SELECT que devuelve una sola fila (o null)
function fila(string $sql, array $parametros = []): ?array
{
    $filas = consulta($sql, $parametros);
    return $filas[0] ?? null;
}

// INSERT / UPDATE / DELETE. Devuelve la cantidad de filas afectadas.
function ejecutar(string $sql, array $parametros = []): int
{
    $st = db()->prepare($sql);
    $st->execute($parametros);
    return $st->rowCount();
}
