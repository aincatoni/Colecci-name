-- Script de preparacion de base de datos MySQL para ColeccionaMe
CREATE DATABASE IF NOT EXISTS coleccioname_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE coleccioname_db;

-- Consultas utiles de verificacion post-arranque:
-- SHOW TABLES;
-- SELECT id, nombre, editorial, fecha_lanzamiento, tipo_laminas FROM albumes;
-- SELECT id, album_id, codigo, nombre, tipo_lamina, cantidad FROM laminas ORDER BY album_id, id;
-- SELECT id, accion, entidad, entidad_id, album_id, usuario_responsable, origen, fecha_hora FROM auditoria_eventos ORDER BY fecha_hora DESC;
