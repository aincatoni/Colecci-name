package cl.ipss.coleccioname.model;

/**
 * Acciones auditables registradas en la bitacora del sistema.
 */
public enum AccionAuditoria {
    /** Creacion de un nuevo recurso (album o lamina). */
    CREAR,
    /** Actualizacion de atributos de un recurso existente. */
    ACTUALIZAR,
    /** Eliminacion de un recurso. */
    ELIMINAR,
    /** Carga masiva atomica de un listado de laminas. */
    CARGA_MASIVA,
    /** Ajuste rapido de cantidad de ejemplares de una lamina. */
    ACTUALIZAR_CANTIDAD,
    /** Subida o reemplazo de imagen opcional. */
    SUBIR_FOTO,
    /** Eliminacion de la imagen opcional asociada a una lamina. */
    ELIMINAR_FOTO
}
