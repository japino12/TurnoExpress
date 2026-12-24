-- Esquema inicial de TurnoExpress. No elimina datos existentes.
USE turnoexpress;

CREATE TABLE negocio (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    zona_horaria VARCHAR(64) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE usuario (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    correo VARCHAR(254) NOT NULL UNIQUE,
    clave_hash VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE membresia (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    negocio_id BIGINT UNSIGNED NOT NULL,
    usuario_id BIGINT UNSIGNED NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (negocio_id, usuario_id),
    UNIQUE (id, negocio_id),
    FOREIGN KEY (negocio_id) REFERENCES negocio(id),
    FOREIGN KEY (usuario_id) REFERENCES usuario(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE rol (
    id SMALLINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(40) NOT NULL UNIQUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE membresia_rol (
    membresia_id BIGINT UNSIGNED NOT NULL,
    rol_id SMALLINT UNSIGNED NOT NULL,
    PRIMARY KEY (membresia_id, rol_id),
    FOREIGN KEY (membresia_id) REFERENCES membresia(id),
    FOREIGN KEY (rol_id) REFERENCES rol(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE empleado (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    negocio_id BIGINT UNSIGNED NOT NULL,
    membresia_id BIGINT UNSIGNED NOT NULL UNIQUE,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (id, negocio_id),
    FOREIGN KEY (membresia_id, negocio_id) REFERENCES membresia(id, negocio_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE servicio (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    negocio_id BIGINT UNSIGNED NOT NULL,
    nombre VARCHAR(150) NOT NULL,
    duracion_minutos SMALLINT UNSIGNED NOT NULL,
    precio DECIMAL(10,2) NOT NULL,
    moneda CHAR(3) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (id, negocio_id),
    FOREIGN KEY (negocio_id) REFERENCES negocio(id),
    CHECK (duracion_minutos > 0),
    CHECK (precio >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE empleado_servicio (
    empleado_id BIGINT UNSIGNED NOT NULL,
    servicio_id BIGINT UNSIGNED NOT NULL,
    negocio_id BIGINT UNSIGNED NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (empleado_id, servicio_id),
    FOREIGN KEY (empleado_id, negocio_id) REFERENCES empleado(id, negocio_id),
    FOREIGN KEY (servicio_id, negocio_id) REFERENCES servicio(id, negocio_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE horario_semanal (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    negocio_id BIGINT UNSIGNED NOT NULL,
    empleado_id BIGINT UNSIGNED NOT NULL,
    dia_semana TINYINT UNSIGNED NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    UNIQUE (empleado_id, dia_semana, hora_inicio),
    FOREIGN KEY (empleado_id, negocio_id) REFERENCES empleado(id, negocio_id),
    CHECK (dia_semana BETWEEN 1 AND 7),
    CHECK (hora_inicio < hora_fin)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE bloqueo (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    negocio_id BIGINT UNSIGNED NOT NULL,
    empleado_id BIGINT UNSIGNED NOT NULL,
    inicio_utc DATETIME(6) NOT NULL,
    fin_utc DATETIME(6) NOT NULL,
    INDEX (empleado_id, inicio_utc, fin_utc),
    FOREIGN KEY (empleado_id, negocio_id) REFERENCES empleado(id, negocio_id),
    CHECK (inicio_utc < fin_utc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE cita (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    negocio_id BIGINT UNSIGNED NOT NULL,
    cliente_id BIGINT UNSIGNED NOT NULL,
    empleado_id BIGINT UNSIGNED NOT NULL,
    servicio_id BIGINT UNSIGNED NOT NULL,
    inicio_utc DATETIME(6) NOT NULL,
    fin_utc DATETIME(6) NOT NULL,
    estado VARCHAR(20) NOT NULL,
    precio DECIMAL(10,2) NOT NULL,
    moneda CHAR(3) NOT NULL,
    duracion_minutos SMALLINT UNSIGNED NOT NULL,
    INDEX (empleado_id, inicio_utc, fin_utc),
    FOREIGN KEY (cliente_id) REFERENCES usuario(id),
    FOREIGN KEY (empleado_id, negocio_id) REFERENCES empleado(id, negocio_id),
    FOREIGN KEY (servicio_id, negocio_id) REFERENCES servicio(id, negocio_id),
    FOREIGN KEY (empleado_id, servicio_id) REFERENCES empleado_servicio(empleado_id, servicio_id),
    CHECK (inicio_utc < fin_utc),
    CHECK (precio >= 0),
    CHECK (duracion_minutos > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- La disponibilidad, los permisos y la concurrencia deberán validarse en el servidor.