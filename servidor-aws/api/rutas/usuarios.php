<?php
// Usuarios del departamento (solo ADMIN): listar, agregar, modificar y eliminar

const ESTADOS_USUARIO = ['ACTIVO', 'INACTIVO', 'BLOQUEADO'];

function usuarioDeMiDepto(array $yo, int $id): ?array
{
    return fila(
        "SELECT * FROM usuarios WHERE id_usuario = ? AND id_departamento = ?",
        [$id, $yo['id_departamento']]
    );
}

// GET /api/usuarios
function listarUsuarios(): never
{
    $yo = usuarioActual();
    soloAdmin($yo);
    responder(consulta(
        "SELECT u.id_usuario, u.nombre, u.email, u.rol, u.estado, u.telefono, u.rut,
                (SELECT COUNT(*) FROM sensores s
                  WHERE s.id_usuario = u.id_usuario AND s.fecha_baja IS NULL) AS sensores
           FROM usuarios u
          WHERE u.id_departamento = ?
          ORDER BY u.rol = 'ADMIN' DESC, u.nombre",
        [$yo['id_departamento']]
    ));
}

// POST /api/usuarios  { nombre, email, password, telefono?, rut? } -> crea un OPERADOR
function crearUsuario(): never
{
    $yo = usuarioActual();
    soloAdmin($yo);
    $d = cuerpo();
    $nombre = trim((string) ($d['nombre'] ?? ''));
    $email = strtolower(trim((string) ($d['email'] ?? '')));
    $password = (string) ($d['password'] ?? '');
    $telefono = trim((string) ($d['telefono'] ?? '')) ?: null;
    $rut = trim((string) ($d['rut'] ?? '')) ?: null;

    if (mb_strlen($nombre) < 2) error('Escribe el nombre');
    if (!correoValido($email)) error('Correo no válido');
    if (strlen($password) < 6) error('La contraseña debe tener al menos 6 caracteres');
    if (fila("SELECT id_usuario FROM usuarios WHERE email = ?", [$email])) {
        error('Ese correo ya está registrado', 409);
    }

    ejecutar(
        "INSERT INTO usuarios (id_departamento, nombre, email, password_hash, rol, estado, telefono, rut)
         VALUES (?, ?, ?, ?, 'OPERADOR', 'ACTIVO', ?, ?)",
        [$yo['id_departamento'], $nombre, $email, password_hash($password, PASSWORD_DEFAULT), $telefono, $rut]
    );
    responder(['id_usuario' => (int) db()->lastInsertId(), 'mensaje' => 'Usuario creado'], 201);
}

// PUT /api/usuarios/{id}  { nombre?, email?, telefono?, rut?, estado?, password? }
function editarUsuario(int $id): never
{
    $yo = usuarioActual();
    soloAdmin($yo);
    $u = usuarioDeMiDepto($yo, $id);
    if ($u === null) error('Usuario no encontrado', 404);

    $d = cuerpo();
    $nombre = array_key_exists('nombre', $d) ? trim((string) $d['nombre']) : $u['nombre'];
    $email = array_key_exists('email', $d) ? strtolower(trim((string) $d['email'])) : $u['email'];
    $telefono = array_key_exists('telefono', $d) ? (trim((string) $d['telefono']) ?: null) : $u['telefono'];
    $rut = array_key_exists('rut', $d) ? (trim((string) $d['rut']) ?: null) : $u['rut'];
    $estado = array_key_exists('estado', $d) ? strtoupper((string) $d['estado']) : $u['estado'];
    $password = (string) ($d['password'] ?? '');

    if (mb_strlen($nombre) < 2) error('Escribe el nombre');
    if (!correoValido($email)) error('Correo no válido');
    if (!in_array($estado, ESTADOS_USUARIO, true)) error('Estado no válido');
    if ($u['id_usuario'] === $yo['id_usuario'] && $estado !== 'ACTIVO') {
        error('No puedes desactivarte a ti mismo');
    }
    if ($password !== '' && strlen($password) < 6) {
        error('La contraseña debe tener al menos 6 caracteres');
    }
    if ($email !== $u['email'] && fila("SELECT id_usuario FROM usuarios WHERE email = ?", [$email])) {
        error('Ese correo ya está registrado', 409);
    }

    $hash = $password !== '' ? password_hash($password, PASSWORD_DEFAULT) : $u['password_hash'];
    ejecutar(
        "UPDATE usuarios SET nombre = ?, email = ?, telefono = ?, rut = ?, estado = ?, password_hash = ?
          WHERE id_usuario = ?",
        [$nombre, $email, $telefono, $rut, $estado, $hash, $u['id_usuario']]
    );
    if ($estado !== 'ACTIVO') {
        ejecutar("DELETE FROM sesiones WHERE id_usuario = ?", [$u['id_usuario']]);
    }
    responder(['mensaje' => 'Usuario actualizado']);
}

// DELETE /api/usuarios/{id}  -> sus sensores quedan inactivos y sin dueño
function eliminarUsuario(int $id): never
{
    $yo = usuarioActual();
    soloAdmin($yo);
    $u = usuarioDeMiDepto($yo, $id);
    if ($u === null) error('Usuario no encontrado', 404);
    if ($u['id_usuario'] === $yo['id_usuario']) error('No puedes eliminar tu propio usuario');

    ejecutar(
        "UPDATE sensores SET estado = 'INACTIVO', id_usuario = NULL
          WHERE id_usuario = ? AND fecha_baja IS NULL",
        [$u['id_usuario']]
    );
    ejecutar("DELETE FROM usuarios WHERE id_usuario = ?", [$u['id_usuario']]);
    responder(['mensaje' => 'Usuario eliminado']);
}
