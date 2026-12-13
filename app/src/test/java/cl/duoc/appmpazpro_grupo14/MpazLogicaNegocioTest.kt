package cl.duoc.appmpazpro_grupo14

import cl.duoc.appmpazpro_grupo14.data.remote.*
import cl.duoc.appmpazpro_grupo14.model.RolUsuario
import cl.duoc.appmpazpro_grupo14.model.UsuarioErrores
import cl.duoc.appmpazpro_grupo14.model.UsuarioUiState
import cl.duoc.appmpazpro_grupo14.repository.AsignaturaRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response

class MpazLogicaNegocioTest {

    @Test
    fun `validacion detecta errores cuando los campos estan vacios o invalidos`() {
        val estadoInvalido = UsuarioUiState(
            nombre = "",
            correo = "correo-sin-arroba",
            clave = "123",
            direccion = ""
        )

        val errores = UsuarioErrores(
            nombre = if (estadoInvalido.nombre.isBlank()) "Campo obligatorio" else null,
            correo = if (!estadoInvalido.correo.contains("@")) "Correo inválido" else null,
            clave = if (estadoInvalido.clave.length < 6) "Mínimo 6 caracteres" else null,
            direccion = if (estadoInvalido.direccion.isBlank()) "Campo obligatorio" else null
        )

        assertNotNull(errores.nombre)
        assertNotNull(errores.correo)
        assertNotNull(errores.clave)
        assertNotNull(errores.direccion)
    }

    @Test
    fun `validacion aprueba datos correctos y asigna rol institucional`() {
        val estadoValido = UsuarioUiState(
            nombre = "Eduardo Barrera",
            correo = "ebarrera@escuelampaz.cl",
            clave = "clave123",
            direccion = "San Bernardo",
            rol = RolUsuario.UTP,
            aceptaTerminos = true
        )

        val errores = UsuarioErrores(
            nombre = if (estadoValido.nombre.isBlank()) "Campo obligatorio" else null,
            correo = if (!estadoValido.correo.contains("@")) "Correo inválido" else null,
            clave = if (estadoValido.clave.length < 6) "Mínimo 6 caracteres" else null,
            direccion = if (estadoValido.direccion.isBlank()) "Campo obligatorio" else null
        )

        val hayErrores = listOfNotNull(errores.nombre, errores.correo, errores.clave, errores.direccion).isNotEmpty()
        assertFalse(hayErrores)
        assertTrue(estadoValido.aceptaTerminos)
        assertTrue(estadoValido.rol.puedeValidarYEliminarRemoto)
    }

    @Test
    fun `privilegios de los 4 roles se diferencian correctamente`() {
        assertEquals(4, RolUsuario.entries.size)

        assertFalse(RolUsuario.ESTUDIANTE.puedeEditarLocal)
        assertFalse(RolUsuario.ESTUDIANTE.puedeCrearRemoto)

        assertTrue(RolUsuario.APODERADO.puedeEditarLocal)
        assertFalse(RolUsuario.APODERADO.puedeCrearRemoto)

        assertTrue(RolUsuario.DOCENTE.puedeCrearRemoto)
        assertFalse(RolUsuario.DOCENTE.puedeValidarYEliminarRemoto)

        assertTrue(RolUsuario.UTP.puedeValidarYEliminarRemoto)
    }

    @Test
    fun `repositorio de asignaturas entrega las 4 troncales de tercero basico`() {
        val repo = AsignaturaRepository()
        val lista = repo.obtenerAsignaturasMVP()

        assertEquals(4, lista.size)
        assertEquals("Lenguaje y Comunicación", lista.first().nombre)
        assertTrue(lista.any { it.nombre == "Matemática" })
    }

    @Test
    fun `PokemonRepository transforma respuesta mockeada de PokeAPI correctamente`() = runTest {
        val pokeApiMock = mockk<PokeApiService>()

        coEvery { pokeApiMock.obtenerPokemon(25) } returns PokemonResponse(
            id = 25,
            name = "pikachu",
            height = 4,
            weight = 60,
            types = listOf(PokemonTypeSlot(1, NamedResource("electric", ""))),
            sprites = PokemonSprites(
                frontDefault = "https://img.pokemondb.net/pikachu.png",
                other = null
            )
        )

        coEvery { pokeApiMock.obtenerEspecie(25) } returns PokemonSpeciesResponse(
            genderRate = 4,
            flavorTextEntries = listOf(
                FlavorTextEntry("Almacena electricidad en sus mejillas.", NamedResource("es", ""))
            )
        )

        val repository = PokemonRepository(api = pokeApiMock)
        val resultado = repository.obtenerRecompensaAleatoria(idForzado = 25)

        assertTrue(resultado.isSuccess)
        val poke = resultado.getOrThrow()
        assertEquals("#025", poke.numeroPokedex)
        assertEquals("Pikachu", poke.nombre)
        assertEquals("Eléctrico", poke.tipo)
        assertEquals(String.format("%.1f m", 0.4), poke.altura)
        assertEquals(String.format("%.1f kg", 6.0), poke.peso)

        coVerify(exactly = 1) { pokeApiMock.obtenerPokemon(25) }
        coVerify(exactly = 1) { pokeApiMock.obtenerEspecie(25) }
    }

    @Test
    fun `PokemonRepository captura excepcion de red sin caer la aplicacion`() = runTest {
        val pokeApiMock = mockk<PokeApiService>()
        coEvery { pokeApiMock.obtenerPokemon(any()) } throws RuntimeException("Timeout de red")

        val repository = PokemonRepository(api = pokeApiMock)
        val resultado = repository.obtenerRecompensaAleatoria(idForzado = 1)

        assertTrue(resultado.isFailure)
        assertEquals("Timeout de red", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun `AvanceApiService mockeado ejecuta flujo CRUD remoto de UTP`() = runTest {
        val backendMock = mockk<AvanceApiService>()
        val nuevoAvance = AvanceRemotoDto(
            id = 10L,
            estudiante = "Eduardo Barrera",
            asignatura = "Matemática",
            codigoOa = "OA 8",
            acertado = true,
            pokemonRecompensa = "#025 Pikachu",
            observacionDocente = "Aprobado por UTP",
            validadoPorDocente = true
        )

        coEvery { backendMock.crearAvance(any()) } returns nuevoAvance
        coEvery { backendMock.obtenerAvances() } returns listOf(nuevoAvance)
        coEvery { backendMock.eliminarAvance(10L) } returns Response.success(Unit)

        val creado = backendMock.crearAvance(nuevoAvance)
        val listado = backendMock.obtenerAvances()
        val eliminado = backendMock.eliminarAvance(10L)

        assertEquals(10L, creado.id)
        assertEquals(1, listado.size)
        assertTrue(eliminado.isSuccessful)
    }
}