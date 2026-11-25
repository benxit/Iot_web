-- Control de acceso RFID - Base de datos MySQL 8 (instancia EC2 en AWS)

CREATE DATABASE IF NOT EXISTS control_acceso
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE control_acceso;

-- Departamentos
CREATE TABLE IF NOT EXISTS departamentos (
  id_departamento INT AUTO_INCREMENT PRIMARY KEY,
  numero          VARCHAR(10)  NOT NULL,
  torre           VARCHAR(10)  NOT NULL,
  piso            INT          NULL,
  condominio      VARCHAR(80)  NOT NULL DEFAULT 'Condominio Central',
  UNIQUE KEY uq_depto (torre, numero)
) ENGINE = InnoDB;

-- Usuarios: un solo ADMIN por departamento (indice uq_un_admin), el resto OPERADOR
CREATE TABLE IF NOT EXISTS usuarios (
  id_usuario      INT AUTO_INCREMENT PRIMARY KEY,
  id_departamento INT          NOT NULL,
  nombre          VARCHAR(80)  NOT NULL,
  email           VARCHAR(120) NOT NULL,
  password_hash   VARCHAR(100) NOT NULL,
  rol             ENUM('ADMIN','OPERADOR') NOT NULL DEFAULT 'OPERADOR',
  estado          ENUM('ACTIVO','INACTIVO','BLOQUEADO') NOT NULL DEFAULT 'ACTIVO',
  telefono        VARCHAR(20)  NULL,
  rut             VARCHAR(15)  NULL,
  creado_en       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  -- Vale el id del depto solo para ADMIN; al ser UNIQUE impide dos admins por depto
  admin_unico     INT GENERATED ALWAYS AS (IF(rol = 'ADMIN', id_departamento, NULL)) STORED,
  UNIQUE KEY uq_email (email),
  UNIQUE KEY uq_un_admin (admin_unico),
  CONSTRAINT fk_usuario_depto FOREIGN KEY (id_departamento)
    REFERENCES departamentos (id_departamento)
) ENGINE = InnoDB;

-- Sensores (tarjetas y llaveros RFID). codigo_sensor = UID / MAC
CREATE TABLE IF NOT EXISTS sensores (
  id_sensor       INT AUTO_INCREMENT PRIMARY KEY,
  codigo_sensor   VARCHAR(32)  NOT NULL,
  tipo            ENUM('TARJETA','LLAVERO') NOT NULL DEFAULT 'TARJETA',
  estado          ENUM('ACTIVO','INACTIVO','PERDIDO','BLOQUEADO') NOT NULL DEFAULT 'ACTIVO',
  id_departamento INT          NOT NULL,
  id_usuario      INT          NULL,
  descripcion     VARCHAR(80)  NULL,
  fecha_alta      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  fecha_baja      DATETIME     NULL,
  UNIQUE KEY uq_codigo (codigo_sensor),
  CONSTRAINT fk_sensor_depto FOREIGN KEY (id_departamento)
    REFERENCES departamentos (id_departamento),
  CONSTRAINT fk_sensor_usuario FOREIGN KEY (id_usuario)
    REFERENCES usuarios (id_usuario) ON DELETE SET NULL
) ENGINE = InnoDB;

-- Eventos de acceso (historial)
CREATE TABLE IF NOT EXISTS eventos_acceso (
  id_evento       BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_sensor       INT          NULL,
  id_usuario      INT          NULL,
  id_departamento INT          NULL,
  codigo_sensor   VARCHAR(32)  NULL,
  tipo_evento     ENUM('ACCESO_VALIDO','ACCESO_RECHAZADO','APERTURA_MANUAL','CIERRE_MANUAL') NOT NULL,
  resultado       ENUM('PERMITIDO','DENEGADO') NOT NULL,
  origen          ENUM('RFID','APP') NOT NULL DEFAULT 'RFID',
  detalle         VARCHAR(160) NULL,
  atendido        TINYINT(1)   NOT NULL DEFAULT 0,
  fecha_hora      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  INDEX ix_fecha (fecha_hora),
  INDEX ix_depto (id_departamento),
  CONSTRAINT fk_evento_sensor FOREIGN KEY (id_sensor)
    REFERENCES sensores (id_sensor) ON DELETE SET NULL,
  CONSTRAINT fk_evento_usuario FOREIGN KEY (id_usuario)
    REFERENCES usuarios (id_usuario) ON DELETE SET NULL,
  CONSTRAINT fk_evento_depto FOREIGN KEY (id_departamento)
    REFERENCES departamentos (id_departamento) ON DELETE SET NULL
) ENGINE = InnoDB;

-- Sesiones de la app (token que se envia en la cabecera Authorization)
CREATE TABLE IF NOT EXISTS sesiones (
  token           CHAR(64)     PRIMARY KEY,
  id_usuario      INT          NOT NULL,
  creada          DATETIME     NOT NULL,
  expira          DATETIME     NOT NULL,
  CONSTRAINT fk_sesion_usuario FOREIGN KEY (id_usuario)
    REFERENCES usuarios (id_usuario) ON DELETE CASCADE
) ENGINE = InnoDB;

-- Barrera (una fila): estado y comando pendiente que el NodeMCU consulta cada segundo
CREATE TABLE IF NOT EXISTS barrera (
  id              TINYINT      PRIMARY KEY,
  estado          ENUM('ABIERTA','CERRADA') NOT NULL DEFAULT 'CERRADA',
  comando         VARCHAR(12)  NULL,
  comando_id      INT          NOT NULL DEFAULT 0,
  comando_en      DATETIME(3)  NULL,
  ultimo_contacto DATETIME(3)  NULL,
  actualizado     DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
) ENGINE = InnoDB;

INSERT IGNORE INTO barrera (id, estado) VALUES (1, 'CERRADA');
