package cl.ipss.coleccioname.model;

/**
 * Modos de procesamiento para la carga masiva atomica de laminas en un album.
 */
public enum ModoCargaLote {
    /** Crea la lamina si no existe, o suma la cantidad informada si ya existe en el album. */
    CREAR_O_SUMAR,
    /** Solo permite crear laminas nuevas; rechaza el lote si algun codigo ya existe. */
    SOLO_CREAR,
    /** Crea la lamina si no existe, o reemplaza su cantidad y metadatos si ya existe. */
    REEMPLAZAR_CANTIDAD
}
