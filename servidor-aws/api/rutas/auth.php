<?php
// Inicio de sesion de la app

function salud(): never
{
    responder(['ok' => true, 'servicio' => 'control-acceso', 'hora' => gmdate('Y-m-d\TH:i:s\Z')]);
}

// POST /api/auth/login  { email, password }
function login(): never
{
    $datos = cuerpo();
    $email = strtolower(trim((string) ($datos['email'] ?? '')));
    $password = (string) ($datos['password'] ?? '');
    if ($email === '' || $password === '') {
        error('Ingresa tu correo y contraseña');
    }

    $u = fila(
        "SELECT u.*, d.numero, d.torre, d.condominio
           FROM usuarios u JOIN departamentos d ON d.id_departamento = u.id_departamento
          WHERE u.email = ?",
        [$email]
    );
    if ($u === null || !password_verify($password, $u['password_hash'])) {
        error('Correo o contraseña incorrectos', 401);
    }
    if ($u['estado'] !== 'ACTIVO') {
        error('Tu usuario está ' . strtolower($u['estado']), 403);
    }

    $token = bin2hex(random_bytes(32));
    ejecutar(
        "INSERT INTO sesiones (token, id_usuario, creada, expira)
         VALUES (?, ?, UTC_TIMESTAMP(), UTC_TIMESTAMP() + INTERVAL " . DIAS_SESION . " DAY)",
        [$token, $u['id_usuario']]
    );
    ejecutar("DELETE FROM sesiones WHERE expira < UTC_TIMESTAMP()");

    responder(['token' => $token, 'usuario' => usuarioPublico($u)]);
}

// GET /api/auth/yo
function yo(): never
{
    responder(usuarioPublico(usuarioActual()));
}
