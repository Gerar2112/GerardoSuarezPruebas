package com.fca.desarrollo.unitarias;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fca.desarrollo.unitarias.unitcrud.dao.IDAOUsuario;
import com.fca.desarrollo.unitarias.unitcrud.dao.modelo.Usuario;
import com.fca.desarrollo.unitarias.unitcrud.servicio.UsuarioServicio;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UsuarioServicioTest {

    @Mock
    private IDAOUsuario dao;

    @InjectMocks
    private UsuarioServicio usuarioServicio;

    // HashMap que representa la Base de Datos en memoria
    private HashMap<Integer, Usuario> baseDeDatos;
    private int autoIncrementId;

    @BeforeEach
    void setUp() {
        // Inicializar la base de datos simulada
        baseDeDatos = new HashMap<>();
        autoIncrementId = 1;

        // Configuración de lenient().when().thenAnswer() para simular las operaciones
        // del DAO
        // sobre el HashMap sin lanzar UnnecessaryStubbingException

        // 1. Simulación de findUserByEmail: busca en el HashMap por email
        lenient().when(dao.findUserByEmail(anyString())).thenAnswer(invocation -> {
            String email = invocation.getArgument(0);
            if (email == null) {
                return null;
            }
            for (Usuario u : baseDeDatos.values()) {
                if (email.equalsIgnoreCase(u.getEmail())) {
                    return u;
                }
            }
            return null;
        });

        // 2. Simulación de save: asigna id auto-incremental y guarda en el HashMap
        lenient().when(dao.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            int nuevoId = autoIncrementId++;
            usuario.setId(nuevoId);
            baseDeDatos.put(nuevoId, usuario);
            return nuevoId;
        });

        // 3. Simulación de findById: busca directamente en el HashMap por clave (ID)
        lenient().when(dao.findById(anyInt())).thenAnswer(invocation -> {
            int id = invocation.getArgument(0);
            return baseDeDatos.get(id);
        });

        // 4. Simulación de findAll: retorna una copia de todos los valores del HashMap
        lenient().when(dao.findAll()).thenAnswer(invocation -> new ArrayList<>(baseDeDatos.values()));

        // 5. Simulación de update: actualiza el registro en el HashMap
        lenient().when(dao.update(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            baseDeDatos.put(usuario.getId(), usuario);
            return usuario;
        });

        // 6. Simulación de deleteById: remueve del HashMap si existe
        lenient().when(dao.deleteById(anyInt())).thenAnswer(invocation -> {
            int id = invocation.getArgument(0);
            return baseDeDatos.remove(id) != null;
        });
    }

    // =========================================================================
    // CAMINO FELIZ: CreateUser
    // =========================================================================

    @Test
    @DisplayName("Camino feliz: createUser crea exitosamente un usuario y lo almacena en el HashMap")
    void testCreateUserCaminoFeliz() {
        // Arrange
        String nombre = "Gerardo Suarez";
        String email = "gerardo@correo.com";
        String password = "password123";

        assertEquals(0, baseDeDatos.size(), "La base de datos (HashMap) debe iniciar vacía");

        // Act
        Usuario creado = usuarioServicio.createUser(nombre, email, password);

        // Assert
        assertNotNull(creado, "El usuario creado no debe ser nulo");
        assertEquals(1, creado.getId(), "El ID generado debe ser 1");
        assertEquals(nombre, creado.getNombre());
        assertEquals(email, creado.getEmail());
        assertEquals(password, creado.getPassword());

        // Verificar el estado de la base de datos simulada (HashMap)
        assertEquals(1, baseDeDatos.size(), "La base de datos (HashMap) debe contener 1 usuario");
        assertTrue(baseDeDatos.containsKey(creado.getId()), "El usuario debe existir en el HashMap con su ID");
        assertEquals("gerardo@correo.com", baseDeDatos.get(1).getEmail());

        // Verificar interacciones con el mock
        verify(dao, times(1)).findUserByEmail(email);
        verify(dao, times(1)).save(any(Usuario.class));
    }

    // =========================================================================
    // VALIDACIONES DE CreateUser
    // =========================================================================

    @Test
    @DisplayName("Validación: createUser retorna null si el nombre es nulo o vacío")
    void testCreateUserNombreInvalido() {
        Usuario userNull = usuarioServicio.createUser(null, "usuario@correo.com", "password123");
        Usuario userVacio = usuarioServicio.createUser("   ", "usuario@correo.com", "password123");

        assertNull(userNull, "Debe retornar null si el nombre es nulo");
        assertNull(userVacio, "Debe retornar null si el nombre está vacío");
        assertEquals(0, baseDeDatos.size(), "No se debe guardar nada en el HashMap");
        verify(dao, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Validación: createUser retorna null si el email es nulo o no contiene '@'")
    void testCreateUserEmailInvalido() {
        Usuario emailNull = usuarioServicio.createUser("Carlos", null, "password123");
        Usuario emailSinArroba = usuarioServicio.createUser("Carlos", "carloscorreo.com", "password123");

        assertNull(emailNull, "Debe retornar null si el email es nulo");
        assertNull(emailSinArroba, "Debe retornar null si el email no contiene '@'");
        assertEquals(0, baseDeDatos.size(), "No se debe guardar nada en el HashMap");
        verify(dao, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Validación: createUser retorna null si la contraseña tiene menos de 8 o más de 16 caracteres")
    void testCreateUserPasswordLongitudInvalida() {
        Usuario passCorta = usuarioServicio.createUser("Carlos", "carlos@correo.com", "1234567");
        Usuario passLarga = usuarioServicio.createUser("Carlos", "carlos@correo.com", "12345678901234567");
        Usuario passNull = usuarioServicio.createUser("Carlos", "carlos@correo.com", null);

        assertNull(passCorta, "Debe retornar null si el password tiene menos de 8 caracteres");
        assertNull(passLarga, "Debe retornar null si el password tiene más de 16 caracteres");
        assertNull(passNull, "Debe retornar null si el password es nulo");
        assertEquals(0, baseDeDatos.size(), "No se debe guardar nada en el HashMap");
        verify(dao, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Validación: createUser cuando el correo ya existe no genera cambios en la base de datos (HashMap)")
    void testCreateUserEmailYaExisteNoModificaBaseDeDatos() {
        // Arrange: Pre-poblar el HashMap con un usuario existente
        Usuario existente = new Usuario("Juan Pérez", "juan@correo.com", "passwordOriginal123");
        existente.setId(1);
        baseDeDatos.put(1, existente);

        // Guardar el estado inicial de la base de datos
        int cantidadInicial = baseDeDatos.size();

        // Act: Intentar registrar el mismo email con otros datos
        Usuario resultado = usuarioServicio.createUser("Nuevo Nombre", "juan@correo.com", "passwordNuevo999");

        // Assert:
        // 1. Debe retornar el usuario ya existente sin alterarlo
        assertNotNull(resultado, "El método debe retornar el usuario que ya existía");
        assertEquals(1, resultado.getId());
        assertEquals("Juan Pérez", resultado.getNombre(), "Debe conservar el nombre del usuario original");
        assertEquals("juan@correo.com", resultado.getEmail());
        assertEquals("passwordOriginal123", resultado.getPassword(),
                "Debe conservar la contraseña del usuario original");

        // 2. Verificar que la base de datos (HashMap) NO haya tenido cambios:
        assertEquals(cantidadInicial, baseDeDatos.size(),
                "La cantidad de registros en la base de datos no debe cambiar");
        assertTrue(baseDeDatos.containsKey(1), "El registro original con ID 1 debe seguir existiendo");
        assertFalse(baseDeDatos.containsKey(2), "No debe haberse insertado un nuevo registro en el HashMap");
        assertEquals("Juan Pérez", baseDeDatos.get(1).getNombre(), "El nombre en la base de datos no debe cambiar");
        assertEquals("juan@correo.com", baseDeDatos.get(1).getEmail(), "El email en la base de datos no debe cambiar");
        assertEquals("passwordOriginal123", baseDeDatos.get(1).getPassword(),
                "La contraseña en la base de datos no debe cambiar");

        // 3. Verificar que el DAO no haya ejecutado operaciones de escritura
        verify(dao, times(1)).findUserByEmail("juan@correo.com");
        verify(dao, never()).save(any(Usuario.class));
        verify(dao, never()).update(any(Usuario.class));
        verify(dao, never()).deleteById(anyInt());
    }

    // =========================================================================
    // PRUEBAS DE LÍMITES Y CAMINO TRISTE: CreateUser
    // =========================================================================

    @Test
    @DisplayName("Límite válido: createUser acepta contraseña de exactamente 8 caracteres y guarda en el HashMap")
    void testCreateUserPasswordLimiteInferiorValido8Caracteres() {
        // Arrange
        String nombre = "Ana López";
        String email = "ana@correo.com";
        String password8 = "12345678";
        assertEquals(8, password8.length(), "La contraseña de prueba debe tener exactamente 8 caracteres");

        // Act
        Usuario creado = usuarioServicio.createUser(nombre, email, password8);

        // Assert
        assertNotNull(creado, "createUser debe crear el usuario con contraseña de 8 caracteres");
        assertEquals(1, creado.getId());
        assertEquals(nombre, creado.getNombre());
        assertEquals(email, creado.getEmail());
        assertEquals(password8, creado.getPassword());

        assertEquals(1, baseDeDatos.size(), "El usuario debe almacenarse en el HashMap");
        assertTrue(baseDeDatos.containsKey(creado.getId()));
        assertEquals(password8, baseDeDatos.get(creado.getId()).getPassword());

        verify(dao, times(1)).findUserByEmail(email);
        verify(dao, times(1)).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Límite válido: createUser acepta contraseña de exactamente 16 caracteres y guarda en el HashMap")
    void testCreateUserPasswordLimiteSuperiorValido16Caracteres() {
        // Arrange
        String nombre = "Luis Gómez";
        String email = "luis@correo.com";
        String password16 = "1234567890123456";
        assertEquals(16, password16.length(), "La contraseña de prueba debe tener exactamente 16 caracteres");

        // Act
        Usuario creado = usuarioServicio.createUser(nombre, email, password16);

        // Assert
        assertNotNull(creado, "createUser debe crear el usuario con contraseña de 16 caracteres");
        assertEquals(1, creado.getId());
        assertEquals(nombre, creado.getNombre());
        assertEquals(email, creado.getEmail());
        assertEquals(password16, creado.getPassword());

        assertEquals(1, baseDeDatos.size(), "El usuario debe almacenarse en el HashMap");
        assertTrue(baseDeDatos.containsKey(creado.getId()));
        assertEquals(password16, baseDeDatos.get(creado.getId()).getPassword());

        verify(dao, times(1)).findUserByEmail(email);
        verify(dao, times(1)).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Límite inválido (camino triste): createUser retorna null con contraseña de 7 caracteres y no guarda en el HashMap")
    void testCreateUserPasswordLimiteInferiorInvalido7Caracteres() {
        // Arrange
        String password7 = "1234567";
        assertEquals(7, password7.length(), "La contraseña de prueba debe tener exactamente 7 caracteres");

        // Act
        Usuario resultado = usuarioServicio.createUser("Carlos", "carlos@correo.com", password7);

        // Assert
        assertNull(resultado, "createUser debe retornar null cuando la contraseña tiene 7 caracteres");
        assertTrue(baseDeDatos.isEmpty(), "No se debe guardar ningún usuario en el HashMap");
        verify(dao, never()).findUserByEmail(anyString());
        verify(dao, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Límite inválido (camino triste): createUser retorna null con contraseña de 17 caracteres y no guarda en el HashMap")
    void testCreateUserPasswordLimiteSuperiorInvalido17Caracteres() {
        // Arrange
        String password17 = "12345678901234567";
        assertEquals(17, password17.length(), "La contraseña de prueba debe tener exactamente 17 caracteres");

        // Act
        Usuario resultado = usuarioServicio.createUser("Carlos", "carlos@correo.com", password17);

        // Assert
        assertNull(resultado, "createUser debe retornar null cuando la contraseña tiene 17 caracteres");
        assertTrue(baseDeDatos.isEmpty(), "No se debe guardar ningún usuario en el HashMap");
        verify(dao, never()).findUserByEmail(anyString());
        verify(dao, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Camino triste: createUser retorna null ante entradas vacías sin consultar ni guardar en el HashMap")
    void testCreateUserCaminoTristeEntradasVacias() {
        Usuario nombreVacio = usuarioServicio.createUser("", "valido@correo.com", "12345678");
        Usuario emailVacio = usuarioServicio.createUser("Nombre Valido", "", "12345678");
        Usuario passwordVacia = usuarioServicio.createUser("Nombre Valido", "valido@correo.com", "");

        assertNull(nombreVacio, "Debe retornar null si el nombre es cadena vacía");
        assertNull(emailVacio, "Debe retornar null si el email es cadena vacía");
        assertNull(passwordVacia, "Debe retornar null si la contraseña es cadena vacía");
        assertEquals(0, baseDeDatos.size(), "El HashMap debe permanecer vacío");

        verify(dao, never()).findUserByEmail(anyString());
        verify(dao, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Camino triste: createUser con datos inválidos no altera registros existentes en el HashMap")
    void testCreateUserCaminoTristeNoAlteraRegistrosExistentes() {
        // Arrange: guardar un usuario válido previo en el HashMap
        Usuario existente = usuarioServicio.createUser("Usuario Base", "base@correo.com", "12345678");
        assertNotNull(existente);
        assertEquals(1, baseDeDatos.size());

        // Act: intentos inválidos (nombre nulo, email sin '@', password de 7, 17 y
        // null)
        assertNull(usuarioServicio.createUser(null, "otro@correo.com", "12345678"));
        assertNull(usuarioServicio.createUser("Otro", "otrocorreo.com", "12345678"));
        assertNull(usuarioServicio.createUser("Otro", "otro@correo.com", "1234567"));
        assertNull(usuarioServicio.createUser("Otro", "otro@correo.com", "12345678901234567"));
        assertNull(usuarioServicio.createUser("Otro", "otro@correo.com", null));

        // Assert: el HashMap mantiene exactamente el único registro previo intacto
        assertEquals(1, baseDeDatos.size(), "Los intentos inválidos no deben modificar el tamaño del HashMap");
        Usuario guardado = baseDeDatos.get(existente.getId());
        assertNotNull(guardado);
        assertEquals("Usuario Base", guardado.getNombre());
        assertEquals("base@correo.com", guardado.getEmail());
        assertEquals("12345678", guardado.getPassword());

        verify(dao, times(1)).save(any(Usuario.class));
    }

    // =========================================================================
    // PRUEBAS DE CONSULTA: findUserById, findUserByEmail, findAllUsers
    // =========================================================================

    @Test
    @DisplayName("Consulta: findUserById y findUserByEmail encuentran usuarios en el HashMap")
    void testBuscarUsuariosExistentes() {
        // Arrange: Insertar 2 usuarios en el HashMap
        Usuario u1 = usuarioServicio.createUser("Usuario 1", "u1@correo.com", "password123");
        Usuario u2 = usuarioServicio.createUser("Usuario 2", "u2@correo.com", "password456");

        // Act & Assert
        assertEquals(u1, usuarioServicio.findUserById(u1.getId()));
        assertEquals(u2, usuarioServicio.findUserByEmail("u2@correo.com"));
        assertNull(usuarioServicio.findUserById(999), "Debe retornar null si el ID no existe en el HashMap");
        assertNull(usuarioServicio.findUserByEmail("desconocido@correo.com"));
    }

    @Test
    @DisplayName("Consulta: findAllUsers retorna todos los usuarios almacenados en el HashMap")
    void testFindAllUsers() {
        // Con base de datos vacía
        List<Usuario> listaVacia = usuarioServicio.findAllUsers();
        assertNotNull(listaVacia);
        assertTrue(listaVacia.isEmpty());

        // Con registros
        usuarioServicio.createUser("User A", "a@correo.com", "password123");
        usuarioServicio.createUser("User B", "b@correo.com", "password456");

        List<Usuario> usuarios = usuarioServicio.findAllUsers();
        assertEquals(2, usuarios.size());
    }

    @Test
    @DisplayName("Camino triste: findAllUsers retorna lista vacía y no null cuando dao.findAll() devuelve null")
    void testFindAllUsersCuandoDaoRetornaNull() {
        // Arrange
        when(dao.findAll()).thenReturn(null);

        // Act
        List<Usuario> resultado = usuarioServicio.findAllUsers();

        // Assert
        assertNotNull(resultado, "findAllUsers nunca debe retornar null cuando dao.findAll() devuelve null");
        assertTrue(resultado.isEmpty(), "findAllUsers debe retornar una lista vacía");
        verify(dao, times(1)).findAll();
    }

    // =========================================================================
    // PRUEBAS DE ACTUALIZACIÓN: updateUser
    // =========================================================================

    @Test
    @DisplayName("Actualización: updateUser modifica datos en el HashMap para un usuario existente")
    void testUpdateUserExitoso() {
        // Arrange
        Usuario inicial = usuarioServicio.createUser("Nombre Viejo", "test@correo.com", "antiguoPass123");
        int id = inicial.getId();

        // Modificar
        Usuario modificado = new Usuario("Nombre Nuevo", "test@correo.com", "nuevoPass123");
        modificado.setId(id);

        // Act
        Usuario actualizado = usuarioServicio.updateUser(modificado);

        // Assert
        assertEquals("Nombre Nuevo", actualizado.getNombre());
        assertEquals("nuevoPass123", actualizado.getPassword());
        assertEquals("Nombre Nuevo", baseDeDatos.get(id).getNombre(), "Debe verse reflejado en el HashMap");
        assertEquals("nuevoPass123", baseDeDatos.get(id).getPassword(), "Debe verse reflejado en el HashMap");
    }

    @Test
    @DisplayName("Actualización: updateUser lanza IllegalArgumentException si el ID no existe en el HashMap")
    void testUpdateUserNoExisteLanzaExcepcion() {
        Usuario noRegistrado = new Usuario("Inexistente", "no@correo.com", "password123");
        noRegistrado.setId(999);

        assertThrows(IllegalArgumentException.class, () -> {
            usuarioServicio.updateUser(noRegistrado);
        });
    }

    @Test
    @DisplayName("Actualización parcial: updateUser conserva el nombre actual en el HashMap cuando el nuevo nombre es nulo o vacío")
    void testUpdateUserNombreNuloOVacioNoSobrescribe() {
        // Arrange
        Usuario inicial = usuarioServicio.createUser("Nombre Original", "parcial@correo.com", "passOriginal1");
        int id = inicial.getId();

        // Act 1: nombre null con contraseña válida
        Usuario conNombreNull = new Usuario(null, "parcial@correo.com", "nuevaPass123");
        conNombreNull.setId(id);
        Usuario resNull = usuarioServicio.updateUser(conNombreNull);

        assertEquals("Nombre Original", resNull.getNombre(), "No debe sobrescribir el nombre cuando es null");
        assertEquals("nuevaPass123", resNull.getPassword(), "Debe actualizar la contraseña válida");
        assertEquals("Nombre Original", baseDeDatos.get(id).getNombre(),
                "El HashMap debe conservar el nombre original");
        assertEquals("nuevaPass123", baseDeDatos.get(id).getPassword(),
                "El HashMap debe reflejar la nueva contraseña");

        // Act 2: nombre vacío ("") con contraseña válida
        Usuario conNombreVacio = new Usuario("", "parcial@correo.com", "otraPass1234");
        conNombreVacio.setId(id);
        Usuario resVacio = usuarioServicio.updateUser(conNombreVacio);

        assertEquals("Nombre Original", resVacio.getNombre(), "No debe sobrescribir el nombre cuando está vacío");
        assertEquals("otraPass1234", baseDeDatos.get(id).getPassword());

        // Act 3: nombre solo espacios ("   ")
        Usuario conNombreEspacios = new Usuario("   ", "parcial@correo.com", "otraPass1234");
        conNombreEspacios.setId(id);
        Usuario resEspacios = usuarioServicio.updateUser(conNombreEspacios);

        assertEquals("Nombre Original", resEspacios.getNombre(),
                "No debe sobrescribir el nombre cuando solo tiene espacios");
        assertEquals("Nombre Original", baseDeDatos.get(id).getNombre());

        verify(dao, times(3)).findById(id);
        verify(dao, times(3)).update(any(Usuario.class));
    }

    @Test
    @DisplayName("Actualización parcial (bordes 7 y 17): updateUser conserva la contraseña original en el HashMap si la longitud es inválida")
    void testUpdateUserPasswordLongitudInvalidaConservaOriginal() {
        // Arrange
        Usuario inicial = usuarioServicio.createUser("Nombre Inicial", "pass@correo.com", "passOriginal1");
        int id = inicial.getId();

        // Act 1: contraseña de 7 caracteres (borde inferior inválido)
        String pass7 = "1234567";
        assertEquals(7, pass7.length());
        Usuario conPass7 = new Usuario("Nombre Actualizado 1", "pass@correo.com", pass7);
        conPass7.setId(id);
        Usuario res7 = usuarioServicio.updateUser(conPass7);

        assertEquals("Nombre Actualizado 1", res7.getNombre(), "Debe actualizar el nombre válido");
        assertEquals("passOriginal1", res7.getPassword(),
                "Debe conservar la contraseña original ante password de 7 caracteres");
        assertEquals("passOriginal1", baseDeDatos.get(id).getPassword(),
                "El HashMap debe conservar la contraseña original");

        // Act 2: contraseña de 17 caracteres (borde superior inválido)
        String pass17 = "12345678901234567";
        assertEquals(17, pass17.length());
        Usuario conPass17 = new Usuario("Nombre Actualizado 2", "pass@correo.com", pass17);
        conPass17.setId(id);
        Usuario res17 = usuarioServicio.updateUser(conPass17);

        assertEquals("Nombre Actualizado 2", res17.getNombre(), "Debe actualizar el nombre válido");
        assertEquals("passOriginal1", res17.getPassword(),
                "Debe conservar la contraseña original ante password de 17 caracteres");
        assertEquals("passOriginal1", baseDeDatos.get(id).getPassword(),
                "El HashMap debe conservar la contraseña original");

        // Act 3: contraseña null y vacía
        Usuario conPassNull = new Usuario("Nombre Actualizado 3", "pass@correo.com", null);
        conPassNull.setId(id);
        usuarioServicio.updateUser(conPassNull);
        assertEquals("passOriginal1", baseDeDatos.get(id).getPassword(),
                "El HashMap debe conservar la contraseña original cuando password es null");

        Usuario conPassVacia = new Usuario("Nombre Actualizado 4", "pass@correo.com", "");
        conPassVacia.setId(id);
        usuarioServicio.updateUser(conPassVacia);
        assertEquals("passOriginal1", baseDeDatos.get(id).getPassword(),
                "El HashMap debe conservar la contraseña original cuando password está vacía");

        verify(dao, times(4)).findById(id);
        verify(dao, times(4)).update(any(Usuario.class));
    }

    @Test
    @DisplayName("Camino triste: updateUser lanza IllegalArgumentException si el usuario es null sin modificar el HashMap")
    void testUpdateUserUsuarioNullLanzaExcepcionSinModificarHashMap() {
        // Arrange: pre-poblar el HashMap para comprobar que permanece intacto
        Usuario existente = usuarioServicio.createUser("Usuario Intacto", "intacto@correo.com", "password123");
        int id = existente.getId();
        assertEquals(1, baseDeDatos.size());

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> {
            usuarioServicio.updateUser(null);
        });

        // Verificar que el HashMap y su contenido no sufrieron modificaciones
        assertEquals(1, baseDeDatos.size(), "El tamaño del HashMap no debe cambiar");
        assertEquals("Usuario Intacto", baseDeDatos.get(id).getNombre());
        assertEquals("intacto@correo.com", baseDeDatos.get(id).getEmail());
        assertEquals("password123", baseDeDatos.get(id).getPassword());

        verify(dao, never()).findById(anyInt());
        verify(dao, never()).update(any(Usuario.class));
    }

    // =========================================================================
    // PRUEBAS DE ELIMINACIÓN: deleteUser
    // =========================================================================

    @Test
    @DisplayName("Camino feliz: deleteUser elimina correctamente el usuario y reduce el tamaño de la base de datos (HashMap)")
    void testDeleteUserCaminoFelizVerificaTamanio() {
        // Arrange: Pre-poblar la base de datos con varios usuarios
        Usuario u1 = usuarioServicio.createUser("Usuario Uno", "uno@correo.com", "password123");
        Usuario u2 = usuarioServicio.createUser("Usuario Dos", "dos@correo.com", "password123");
        Usuario u3 = usuarioServicio.createUser("Usuario Tres", "tres@correo.com", "password123");

        int idAEliminar = u2.getId();
        int tamanioInicial = baseDeDatos.size();
        assertEquals(3, tamanioInicial, "La base de datos debe iniciar con 3 usuarios");
        assertTrue(baseDeDatos.containsKey(idAEliminar),
                "El usuario a eliminar debe existir previamente en el HashMap");

        // Act: Ejecutar la eliminación del usuario
        boolean resultado = usuarioServicio.deleteUser(idAEliminar);

        // Assert:
        // 1. Debe retornar true indicando que se eliminó con éxito
        assertTrue(resultado, "deleteUser debe retornar true cuando la eliminación es exitosa");

        // 2. Comprobar que el tamaño de la base de datos disminuyó en exactamente 1
        int tamanioFinal = baseDeDatos.size();
        assertEquals(tamanioInicial - 1, tamanioFinal,
                "El tamaño de la base de datos debe disminuir de 3 a 2 tras eliminar");
        assertEquals(2, tamanioFinal, "Deben quedar exactamente 2 registros en el HashMap");

        // 3. Confirmar que el usuario eliminado ya no existe en el HashMap
        assertFalse(baseDeDatos.containsKey(idAEliminar), "El usuario eliminado ya no debe encontrarse en el HashMap");

        // 4. Confirmar que los otros usuarios siguen intactos en la base de datos
        assertTrue(baseDeDatos.containsKey(u1.getId()), "El usuario 1 debe permanecer en la base de datos");
        assertTrue(baseDeDatos.containsKey(u3.getId()), "El usuario 3 debe permanecer en la base de datos");

        // 5. Verificar las interacciones con el Mock DAO
        verify(dao, times(1)).findById(idAEliminar);
        verify(dao, times(1)).deleteById(idAEliminar);
    }

    @Test
    @DisplayName("Eliminación: deleteUser retorna false si el usuario no existe en el HashMap")
    void testDeleteUserNoExiste() {
        boolean eliminado = usuarioServicio.deleteUser(999);

        assertFalse(eliminado);
        verify(dao, never()).deleteById(999);
    }

    @Test
    @DisplayName("Camino triste: deleteUser en doble eliminación retorna false la segunda vez sin alterar el HashMap")
    void testDeleteUserDobleEliminacionNoAlteraHashMap() {
        // Arrange: pre-poblar con 2 usuarios
        Usuario u1 = usuarioServicio.createUser("Usuario Uno", "uno@correo.com", "password123");
        Usuario u2 = usuarioServicio.createUser("Usuario Dos", "dos@correo.com", "password456");
        int idAEliminar = u1.getId();
        assertEquals(2, baseDeDatos.size());

        // Act 1: primera eliminación (exitosa)
        boolean primeraEliminacion = usuarioServicio.deleteUser(idAEliminar);
        assertTrue(primeraEliminacion, "La primera eliminación debe retornar true");
        assertEquals(1, baseDeDatos.size(), "Debe quedar 1 usuario en el HashMap");
        assertFalse(baseDeDatos.containsKey(idAEliminar));

        // Act 2: segunda eliminación del mismo ID (camino triste)
        boolean segundaEliminacion = usuarioServicio.deleteUser(idAEliminar);

        // Assert
        assertFalse(segundaEliminacion, "La segunda eliminación del mismo ID debe retornar false");
        assertEquals(1, baseDeDatos.size(), "El tamaño del HashMap no debe cambiar en la segunda eliminación");
        assertTrue(baseDeDatos.containsKey(u2.getId()), "El otro usuario debe permanecer intacto en el HashMap");
        assertEquals("Usuario Dos", baseDeDatos.get(u2.getId()).getNombre());

        verify(dao, times(2)).findById(idAEliminar);
        verify(dao, times(1)).deleteById(idAEliminar);
    }

    @Test
    @DisplayName("Camino triste: deleteUser con ID inexistente retorna false y no altera los registros del HashMap")
    void testDeleteUserNoExistenteNoAlteraHashMap() {
        // Arrange: pre-poblar con 2 usuarios
        Usuario u1 = usuarioServicio.createUser("Usuario Uno", "uno@correo.com", "password123");
        Usuario u2 = usuarioServicio.createUser("Usuario Dos", "dos@correo.com", "password456");
        assertEquals(2, baseDeDatos.size());

        // Act
        boolean resultado = usuarioServicio.deleteUser(999);

        // Assert
        assertFalse(resultado, "deleteUser debe retornar false para un ID inexistente");
        assertEquals(2, baseDeDatos.size(), "El HashMap debe conservar exactamente sus 2 registros");
        assertTrue(baseDeDatos.containsKey(u1.getId()));
        assertTrue(baseDeDatos.containsKey(u2.getId()));
        assertEquals("uno@correo.com", baseDeDatos.get(u1.getId()).getEmail());
        assertEquals("dos@correo.com", baseDeDatos.get(u2.getId()).getEmail());

        verify(dao, times(1)).findById(999);
        verify(dao, never()).deleteById(999);
    }
}
