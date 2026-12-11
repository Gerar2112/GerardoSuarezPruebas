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
        // del DAO sobre el HashMap sin lanzar UnnecessaryStubbingException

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
    // 1 y 2. CREAR USUARIO: Camino feliz y correo existente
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

    @Test
    @DisplayName("Camino no feliz: createUser cuando el correo ya existe no genera cambios en la base de datos (HashMap)")
    void testCreateUserEmailYaExisteNoModificaBaseDeDatos() {
        // Arrange: Pre-poblar el HashMap con un usuario existente
        Usuario existente = new Usuario("Juan Pérez", "juan@correo.com", "passwordOriginal123");
        existente.setId(1);
        baseDeDatos.put(1, existente);

        int cantidadInicial = baseDeDatos.size();

        // Act: Intentar registrar el mismo email con otros datos
        Usuario resultado = usuarioServicio.createUser("Nuevo Nombre", "juan@correo.com", "passwordNuevo999");

        // Assert:
        assertNotNull(resultado, "El método debe retornar el usuario que ya existía");
        assertEquals(1, resultado.getId());
        assertEquals("Juan Pérez", resultado.getNombre(), "Debe conservar el nombre del usuario original");
        assertEquals("juan@correo.com", resultado.getEmail());
        assertEquals("passwordOriginal123", resultado.getPassword(),
                "Debe conservar la contraseña del usuario original");

        assertEquals(cantidadInicial, baseDeDatos.size(),
                "La cantidad de registros en la base de datos no debe cambiar");
        assertTrue(baseDeDatos.containsKey(1), "El registro original con ID 1 debe seguir existiendo");
        assertFalse(baseDeDatos.containsKey(2), "No debe haberse insertado un nuevo registro en el HashMap");

        verify(dao, times(1)).findUserByEmail("juan@correo.com");
        verify(dao, never()).save(any(Usuario.class));
        verify(dao, never()).update(any(Usuario.class));
        verify(dao, never()).deleteById(anyInt());
    }

    // =========================================================================
    // 7, 8 y 9. CONSULTAS: findUserByEmail, findUserById, findAllUsers
    // =========================================================================

    @Test
    @DisplayName("Consulta: findUserByEmail encuentra un usuario existente por correo y retorna null si no existe")
    void testFindUserByEmail() {
        // Arrange: preparar datos directamente en el HashMap sin usar createUser
        Usuario u1 = new Usuario("Usuario 1", "u1@correo.com", "password123");
        u1.setId(1);
        Usuario u2 = new Usuario("Usuario 2", "u2@correo.com", "password456");
        u2.setId(2);
        baseDeDatos.put(1, u1);
        baseDeDatos.put(2, u2);

        // Act & Assert
        assertEquals(u1, usuarioServicio.findUserByEmail("u1@correo.com"));
        assertEquals(u2, usuarioServicio.findUserByEmail("u2@correo.com"));
        assertNull(usuarioServicio.findUserByEmail("desconocido@correo.com"),
                "Debe retornar null si el correo no existe en el HashMap");

        verify(dao, times(1)).findUserByEmail("u1@correo.com");
        verify(dao, times(1)).findUserByEmail("u2@correo.com");
        verify(dao, times(1)).findUserByEmail("desconocido@correo.com");
        verify(dao, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Consulta: findUserById encuentra un usuario existente por ID y retorna null si no existe")
    void testFindUserById() {
        // Arrange: preparar usuario directamente en el HashMap sin usar createUser
        Usuario u1 = new Usuario("Usuario 1", "u1@correo.com", "password123");
        u1.setId(1);
        baseDeDatos.put(1, u1);

        // Act & Assert
        assertEquals(u1, usuarioServicio.findUserById(1));
        assertNull(usuarioServicio.findUserById(999),
                "Debe retornar null si el ID no existe en el HashMap");

        verify(dao, times(1)).findById(1);
        verify(dao, times(1)).findById(999);
        verify(dao, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Consulta: findAllUsers retorna todos los usuarios almacenados en el HashMap")
    void testFindAllUsers() {
        // Con base de datos vacía
        List<Usuario> listaVacia = usuarioServicio.findAllUsers();
        assertNotNull(listaVacia);
        assertTrue(listaVacia.isEmpty());

        // Arrange: insertar usuarios directamente en el HashMap sin usar createUser
        Usuario u1 = new Usuario("User A", "a@correo.com", "password123");
        u1.setId(1);
        Usuario u2 = new Usuario("User B", "b@correo.com", "password456");
        u2.setId(2);
        baseDeDatos.put(1, u1);
        baseDeDatos.put(2, u2);

        List<Usuario> usuarios = usuarioServicio.findAllUsers();
        assertEquals(2, usuarios.size());
        verify(dao, times(2)).findAll();
        verify(dao, never()).save(any(Usuario.class));
    }

    // =========================================================================
    // 5 y 6. ACTUALIZACIÓN: updateUser (camino feliz y no feliz)
    // =========================================================================

    @Test
    @DisplayName("Actualización: updateUser modifica exclusivamente la contraseña en el HashMap para un usuario existente")
    void testUpdateUserExitoso() {
        // Arrange: preparar usuario directamente en el HashMap sin usar createUser
        Usuario inicial = new Usuario("Nombre Original", "test@correo.com", "antiguoPass123");
        inicial.setId(1);
        baseDeDatos.put(1, inicial);

        // Modificar únicamente la contraseña (nombre nulo conserva el original)
        Usuario modificado = new Usuario(null, "test@correo.com", "nuevoPass123");
        modificado.setId(1);

        // Act
        Usuario actualizado = usuarioServicio.updateUser(modificado);

        // Assert
        assertEquals("Nombre Original", actualizado.getNombre(), "El nombre no debe cambiar");
        assertEquals("test@correo.com", actualizado.getEmail(), "El correo no debe cambiar");
        assertEquals("nuevoPass123", actualizado.getPassword(), "La contraseña debe actualizarse");
        assertEquals("Nombre Original", baseDeDatos.get(1).getNombre(),
                "El HashMap debe conservar el nombre original");
        assertEquals("test@correo.com", baseDeDatos.get(1).getEmail(),
                "El HashMap debe conservar el correo original");
        assertEquals("nuevoPass123", baseDeDatos.get(1).getPassword(),
                "Debe verse reflejado en el HashMap");

        verify(dao, times(1)).findById(1);
        verify(dao, times(1)).update(any(Usuario.class));
        verify(dao, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Actualización: updateUser lanza IllegalArgumentException al intentar actualizar contraseña de ID inexistente")
    void testUpdateUserNoExisteLanzaExcepcion() {
        Usuario noRegistrado = new Usuario(null, "no@correo.com", "nuevoPass123");
        noRegistrado.setId(999);

        assertThrows(IllegalArgumentException.class, () -> {
            usuarioServicio.updateUser(noRegistrado);
        });

        verify(dao, times(1)).findById(999);
        verify(dao, never()).update(any(Usuario.class));
    }

    // =========================================================================
    // 3 y 4. ELIMINACIÓN: deleteUser (camino feliz y no feliz)
    // =========================================================================

    @Test
    @DisplayName("Camino feliz: deleteUser elimina correctamente el usuario y reduce el tamaño de la base de datos (HashMap)")
    void testDeleteUserCaminoFelizVerificaTamanio() {
        // Arrange: Pre-poblar la base de datos directamente en el HashMap sin usar
        // createUser
        Usuario u1 = new Usuario("Usuario Uno", "uno@correo.com", "password123");
        u1.setId(1);
        Usuario u2 = new Usuario("Usuario Dos", "dos@correo.com", "password123");
        u2.setId(2);
        Usuario u3 = new Usuario("Usuario Tres", "tres@correo.com", "password123");
        u3.setId(3);
        baseDeDatos.put(1, u1);
        baseDeDatos.put(2, u2);
        baseDeDatos.put(3, u3);

        int idAEliminar = u2.getId();
        int tamanioInicial = baseDeDatos.size();
        assertEquals(3, tamanioInicial, "La base de datos debe iniciar con 3 usuarios");
        assertTrue(baseDeDatos.containsKey(idAEliminar),
                "El usuario a eliminar debe existir previamente en el HashMap");

        // Act: Ejecutar la eliminación del usuario
        boolean resultado = usuarioServicio.deleteUser(idAEliminar);

        // Assert:
        assertTrue(resultado, "deleteUser debe retornar true cuando la eliminación es exitosa");

        int tamanioFinal = baseDeDatos.size();
        assertEquals(tamanioInicial - 1, tamanioFinal,
                "El tamaño de la base de datos debe disminuir de 3 a 2 tras eliminar");
        assertEquals(2, tamanioFinal, "Deben quedar exactamente 2 registros en el HashMap");

        assertFalse(baseDeDatos.containsKey(idAEliminar), "El usuario eliminado ya no debe encontrarse en el HashMap");
        assertTrue(baseDeDatos.containsKey(u1.getId()), "El usuario 1 debe permanecer en la base de datos");
        assertTrue(baseDeDatos.containsKey(u3.getId()), "El usuario 3 debe permanecer en la base de datos");

        verify(dao, times(1)).findById(idAEliminar);
        verify(dao, times(1)).deleteById(idAEliminar);
        verify(dao, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Eliminación: deleteUser retorna false si el usuario no existe en el HashMap")
    void testDeleteUserNoExiste() {
        boolean eliminado = usuarioServicio.deleteUser(999);

        assertFalse(eliminado);
        verify(dao, times(1)).findById(999);
        verify(dao, never()).deleteById(999);
    }
}
