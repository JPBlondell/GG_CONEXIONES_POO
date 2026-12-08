-- =====================================================================
-- Sistema inmobiliario - Esquema (MySQL 8.0.16+, InnoDB, utf8mb4)
-- Herencia: Class Table Inheritance (tabla base + tablas hijas PK=FK)
-- PDFs: viven en una carpeta local gestionada; aqui solo se guarda su metadato
-- Estados de documento alineados con el UML: por procesar / en proceso / procesado
-- =====================================================================

CREATE DATABASE IF NOT EXISTS inmobiliaria
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE inmobiliaria;

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- ASESOR
-- ---------------------------------------------------------------------
CREATE TABLE asesor (
  id_asesor       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  nombres         VARCHAR(100)    NOT NULL,
  apellidos       VARCHAR(100)    NOT NULL,
  correo          VARCHAR(150)    NOT NULL,
  contrasena_hash VARCHAR(255)    NOT NULL COMMENT 'PBKDF2 (formato pbkdf2$iter$salt$hash), nunca texto plano',
  nro_telefono    VARCHAR(30)     NULL,
  activo          BOOLEAN         NOT NULL DEFAULT TRUE,
  created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_asesor),
  UNIQUE KEY uq_asesor_correo (correo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- PERSONA (base) + hijas
-- ---------------------------------------------------------------------
CREATE TABLE persona (
  id_persona         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  tipo_persona       VARCHAR(10)     NOT NULL COMMENT 'Discriminador: NATURAL | JURIDICA',
  doc_identidad      VARCHAR(30)     NOT NULL,
  nro_telefono       VARCHAR(30)     NULL,
  id_asesor_registro BIGINT UNSIGNED NULL COMMENT 'Asesor que registro al propietario',
  created_at         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_persona),
  UNIQUE KEY uq_persona_doc_identidad (doc_identidad),
  KEY idx_persona_tipo (tipo_persona),
  KEY idx_persona_asesor (id_asesor_registro),
  CONSTRAINT chk_persona_tipo CHECK (tipo_persona IN ('NATURAL','JURIDICA')),
  CONSTRAINT fk_persona_asesor FOREIGN KEY (id_asesor_registro)
    REFERENCES asesor (id_asesor) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE persona_natural (
  id_persona BIGINT UNSIGNED NOT NULL,
  nombres    VARCHAR(100)    NOT NULL,
  apellidos  VARCHAR(100)    NOT NULL,
  rif        VARCHAR(20)     NOT NULL,
  PRIMARY KEY (id_persona),
  UNIQUE KEY uq_persona_natural_rif (rif),
  KEY idx_persona_natural_nombre (apellidos, nombres),
  CONSTRAINT fk_persona_natural_persona FOREIGN KEY (id_persona)
    REFERENCES persona (id_persona) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE persona_juridica (
  id_persona                 BIGINT UNSIGNED NOT NULL,
  nombre_empresa             VARCHAR(150)    NOT NULL,
  nombre_representante_legal VARCHAR(150)    NOT NULL,
  PRIMARY KEY (id_persona),
  KEY idx_persona_juridica_empresa (nombre_empresa),
  CONSTRAINT fk_persona_juridica_persona FOREIGN KEY (id_persona)
    REFERENCES persona (id_persona) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- acta_conjuntiva y acta_asambleas se guardan en documento_pdf (categorias ACTA_*)

-- ---------------------------------------------------------------------
-- PROPIEDAD (base) + hijas
-- ---------------------------------------------------------------------
CREATE TABLE propiedad (
  id_propiedad      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  tipo_propiedad    VARCHAR(20)     NOT NULL COMMENT 'Discriminador',
  tipo_operacion    VARCHAR(20)     NOT NULL,
  mts2              DECIMAL(12,2)   NOT NULL,
  precio            DECIMAL(15,2)   NOT NULL,
  direccion         VARCHAR(255)    NOT NULL,
  descripcion       TEXT            NULL,
  estado            VARCHAR(20)     NOT NULL DEFAULT 'EN_REVISION',
  estado_expediente VARCHAR(10)     NOT NULL DEFAULT 'PENDIENTE' COMMENT 'Registrado al validar el expediente',
  id_asesor         BIGINT UNSIGNED NOT NULL COMMENT 'Asesor responsable',
  created_at        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_propiedad),
  KEY idx_propiedad_busqueda (tipo_propiedad, tipo_operacion, estado),
  KEY idx_propiedad_precio (precio),
  KEY idx_propiedad_asesor (id_asesor),
  CONSTRAINT chk_propiedad_tipo CHECK (tipo_propiedad IN
    ('CASA','APARTAMENTO','OFICINA','TERRENO','LOCAL_COMERCIAL')),
  CONSTRAINT chk_propiedad_operacion CHECK (tipo_operacion IN ('VENTA','ALQUILER')),
  CONSTRAINT chk_propiedad_estado CHECK (estado IN
    ('EN_REVISION','DISPONIBLE','RESERVADA','CERRADA','INACTIVA')),
  CONSTRAINT chk_propiedad_expediente CHECK (estado_expediente IN ('PENDIENTE','COMPLETO')),
  CONSTRAINT chk_propiedad_mts2 CHECK (mts2 > 0),
  CONSTRAINT chk_propiedad_precio CHECK (precio >= 0),
  CONSTRAINT fk_propiedad_asesor FOREIGN KEY (id_asesor)
    REFERENCES asesor (id_asesor)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE casa (
  id_propiedad         BIGINT UNSIGNED NOT NULL,
  urbanizacion_cerrada BOOLEAN         NOT NULL DEFAULT FALSE,
  tipo_de_casa         VARCHAR(50)     NOT NULL,
  PRIMARY KEY (id_propiedad),
  CONSTRAINT fk_casa_propiedad FOREIGN KEY (id_propiedad)
    REFERENCES propiedad (id_propiedad) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE apartamento (
  id_propiedad            BIGINT UNSIGNED   NOT NULL,
  tipo_apto               VARCHAR(50)       NOT NULL,
  piso                    VARCHAR(10)       NOT NULL,
  nro_apto                VARCHAR(10)       NOT NULL,
  puestos_estacionamiento SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  tiene_maletero          BOOLEAN           NOT NULL DEFAULT FALSE,
  PRIMARY KEY (id_propiedad),
  CONSTRAINT fk_apartamento_propiedad FOREIGN KEY (id_propiedad)
    REFERENCES propiedad (id_propiedad) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE oficina (
  id_propiedad            BIGINT UNSIGNED   NOT NULL,
  tipo_edificacion        VARCHAR(50)       NOT NULL,
  puestos_estacionamiento SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  control_de_acceso       BOOLEAN           NOT NULL DEFAULT FALSE,
  PRIMARY KEY (id_propiedad),
  CONSTRAINT fk_oficina_propiedad FOREIGN KEY (id_propiedad)
    REFERENCES propiedad (id_propiedad) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE terreno (
  id_propiedad       BIGINT UNSIGNED NOT NULL,
  var_urbana_terreno VARCHAR(100)    NOT NULL,
  topografia         VARCHAR(50)     NOT NULL,
  PRIMARY KEY (id_propiedad),
  CONSTRAINT fk_terreno_propiedad FOREIGN KEY (id_propiedad)
    REFERENCES propiedad (id_propiedad) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE local_comercial (
  id_propiedad    BIGINT UNSIGNED NOT NULL,
  ubicacion_local VARCHAR(150)    NOT NULL,
  PRIMARY KEY (id_propiedad),
  CONSTRAINT fk_local_comercial_propiedad FOREIGN KEY (id_propiedad)
    REFERENCES propiedad (id_propiedad) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- DOCUMENTO_PDF (metadato de los PDFs guardados en la carpeta local)
-- Cada documento pertenece a UNA propiedad o a UNA persona juridica.
-- ---------------------------------------------------------------------
CREATE TABLE documento_pdf (
  id_documento              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_propiedad              BIGINT UNSIGNED NULL,
  id_persona_juridica       BIGINT UNSIGNED NULL,
  categoria                 VARCHAR(30)     NOT NULL,
  ruta_relativa             VARCHAR(500)    NOT NULL COMMENT 'Relativa a la raiz de la carpeta de documentos',
  nombre_archivo_almacenado VARCHAR(100)    NOT NULL COMMENT 'Nombre en disco (UUID.pdf)',
  nombre_original           VARCHAR(255)    NOT NULL,
  mime_type                 VARCHAR(50)     NOT NULL DEFAULT 'application/pdf',
  tamano_bytes              BIGINT UNSIGNED NOT NULL,
  hash_sha256               CHAR(64)        NOT NULL COMMENT 'Integridad / deteccion de duplicados',
  estado                    VARCHAR(20)     NOT NULL DEFAULT 'POR_PROCESAR',
  motivo_rechazo            VARCHAR(255)    NULL,
  fecha_subida              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  fecha_revision            DATETIME        NULL,
  fecha_vencimiento         DATE            NULL COMMENT 'Para actas/documentos con vigencia',
  es_vigente                BOOLEAN         NOT NULL DEFAULT TRUE COMMENT 'FALSE = version reemplazada (historial)',
  PRIMARY KEY (id_documento),
  UNIQUE KEY uq_documento_ruta (ruta_relativa),
  UNIQUE KEY uq_documento_nombre_almacenado (nombre_archivo_almacenado),
  KEY idx_documento_propiedad (id_propiedad, categoria, es_vigente),
  KEY idx_documento_juridica (id_persona_juridica, categoria, es_vigente),
  KEY idx_documento_estado (estado),
  KEY idx_documento_hash (hash_sha256),
  CONSTRAINT chk_documento_categoria CHECK (categoria IN
    ('DOC_PROPIEDAD','FICHA_CATASTRAL','IMPUESTO_MUNICIPAL','OPCIONAL',
     'ACTA_CONJUNTIVA','ACTA_ASAMBLEAS')),
  CONSTRAINT chk_documento_estado CHECK (estado IN
    ('POR_PROCESAR','EN_PROCESO','PROCESADO','RECHAZADO','VENCIDO')),
  CONSTRAINT chk_documento_mime CHECK (mime_type = 'application/pdf'),
  CONSTRAINT chk_documento_unico_dueno CHECK (
    (id_propiedad IS NOT NULL AND id_persona_juridica IS NULL AND categoria IN
      ('DOC_PROPIEDAD','FICHA_CATASTRAL','IMPUESTO_MUNICIPAL','OPCIONAL'))
    OR
    (id_propiedad IS NULL AND id_persona_juridica IS NOT NULL AND categoria IN
      ('ACTA_CONJUNTIVA','ACTA_ASAMBLEAS'))
  ),
  CONSTRAINT fk_documento_propiedad FOREIGN KEY (id_propiedad)
    REFERENCES propiedad (id_propiedad),
  CONSTRAINT fk_documento_persona_juridica FOREIGN KEY (id_persona_juridica)
    REFERENCES persona_juridica (id_persona)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- DOC_OPCIONAL: "ranura" de documento opcional de una propiedad.
-- El archivo, estado y fecha de subida viven en documento_pdf (sin duplicar).
-- ---------------------------------------------------------------------
CREATE TABLE doc_opcional (
  id_doc_opcional  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_propiedad     BIGINT UNSIGNED NOT NULL,
  nombre_doc       VARCHAR(150)    NOT NULL,
  id_documento_pdf BIGINT UNSIGNED NULL,
  created_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_doc_opcional),
  UNIQUE KEY uq_doc_opcional_documento (id_documento_pdf),
  KEY idx_doc_opcional_propiedad (id_propiedad),
  CONSTRAINT fk_doc_opcional_propiedad FOREIGN KEY (id_propiedad)
    REFERENCES propiedad (id_propiedad),
  CONSTRAINT fk_doc_opcional_documento FOREIGN KEY (id_documento_pdf)
    REFERENCES documento_pdf (id_documento) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- PERSONA_PROPIEDAD: relacion muchos-a-muchos (copropiedad)
-- ---------------------------------------------------------------------
CREATE TABLE persona_propiedad (
  id_persona               BIGINT UNSIGNED NOT NULL,
  id_propiedad             BIGINT UNSIGNED NOT NULL,
  porcentaje_participacion DECIMAL(5,2)    NOT NULL DEFAULT 100.00,
  fecha_asociacion         DATE            NOT NULL DEFAULT (CURRENT_DATE),
  PRIMARY KEY (id_persona, id_propiedad),
  KEY idx_persona_propiedad_propiedad (id_propiedad),
  CONSTRAINT chk_persona_propiedad_pct CHECK (porcentaje_participacion > 0 AND porcentaje_participacion <= 100),
  CONSTRAINT fk_pp_persona FOREIGN KEY (id_persona)
    REFERENCES persona (id_persona) ON DELETE CASCADE,
  CONSTRAINT fk_pp_propiedad FOREIGN KEY (id_propiedad)
    REFERENCES propiedad (id_propiedad) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
