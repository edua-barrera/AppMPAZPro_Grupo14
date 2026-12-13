package cl.duoc.appmpazpro_grupo14.model

enum class RolUsuario(
    val titulo: String,
    val descripcionPrivilegios: String,
    val puedeEditarLocal: Boolean,
    val puedeCrearRemoto: Boolean,
    val puedeValidarYEliminarRemoto: Boolean
) {
    ESTUDIANTE(
        titulo = "Estudiante 3.º Básico",
        descripcionPrivilegios = "Solo lectura de credencial, logros y compañeros Pokédex.",
        puedeEditarLocal = false,
        puedeCrearRemoto = false,
        puedeValidarYEliminarRemoto = false
    ),
    APODERADO(
        titulo = "Apoderado",
        descripcionPrivilegios = "Lectura de bitácora y edición de observaciones familiares en SQLite.",
        puedeEditarLocal = true,
        puedeCrearRemoto = false,
        puedeValidarYEliminarRemoto = false
    ),
    DOCENTE(
        titulo = "Docente de Aula",
        descripcionPrivilegios = "Gestiona bitácora local y envía nuevos registros al servidor (POST).",
        puedeEditarLocal = true,
        puedeCrearRemoto = true,
        puedeValidarYEliminarRemoto = false
    ),
    UTP(
        titulo = "Jefatura UTP",
        descripcionPrivilegios = "Control total CRUD: crea, valida oficialmente (PUT) y elimina (DELETE).",
        puedeEditarLocal = true,
        puedeCrearRemoto = true,
        puedeValidarYEliminarRemoto = true
    )
}

data class UsuarioUiState(
    val nombre: String = "",
    val correo: String = "",
    val clave: String = "",
    val direccion: String = "",
    val rol: RolUsuario = RolUsuario.ESTUDIANTE,
    val aceptaTerminos: Boolean = false,
    val errores: UsuarioErrores = UsuarioErrores()
)

data class UsuarioErrores(
    val nombre: String? = null,
    val correo: String? = null,
    val clave: String? = null,
    val direccion: String? = null
)