<?php
// Configuracion de la API. El instalador (instalar_ec2.sh) completa la clave de MySQL.

const DB_HOST    = '127.0.0.1';
const DB_NOMBRE  = 'control_acceso';
const DB_USUARIO = 'acceso';
const DB_CLAVE   = 'CambiaEstaClave123';

// Clave que envia el NodeMCU en la cabecera X-Device-Key (igual a DEVICE_KEY en el .ino)
const DEVICE_KEY = 'nodemcu-clave-secreta-2026';

// Duracion de la sesion de la app, en dias
const DIAS_SESION = 7;
