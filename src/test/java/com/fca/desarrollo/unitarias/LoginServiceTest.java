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
import com.fca.desarrollo.unitarias.unitcrud.servicio.LoginService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class LoginServiceTest {

    @Mock
    private IDAOUsuario dao;

    @InjectMocks
    private LoginService loginService;

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = new Usuario();
        usuario.setId(1);
        usuario.setNombre("Juan Pérez");
        usuario.setEmail("juan@correo.com");
        usuario.setPassword("secreto123");
    }

    @Test
    @DisplayName("Prueba 1: Login exitoso cuando el usuario existe y la contraseña es correcta")
    void testLoginExitoso() {
        // Arrange (Configurar el mock para retornar el usuario esperado)
        when(dao.findByUserName("juan@correo.com")).thenReturn(usuario);

        // Act (Ejecutar el método bajo prueba)
        boolean resultado = loginService.login("juan@correo.com", "secreto123");

        // Assert (Verificar el resultado y la interacción con el DAO)
        assertTrue(resultado, "El login debería retornar true cuando las credenciales son válidas");
        verify(dao, times(1)).findByUserName("juan@correo.com");
    }

    @Test
    @DisplayName("Prueba 2: Login fallido cuando la contraseña es incorrecta")
    void testLoginPasswordIncorrecto() {
        // Arrange (El usuario existe en la BD)
        when(dao.findByUserName("juan@correo.com")).thenReturn(usuario);

        // Act (Se envía una contraseña errónea)
        boolean resultado = loginService.login("juan@correo.com", "passwordInvalido");

        // Assert (Debe rechazar el acceso)
        assertFalse(resultado, "El login debería retornar false cuando la contraseña no coincide");
        verify(dao, times(1)).findByUserName("juan@correo.com");
    }

    @Test
    @DisplayName("Prueba 3: Login fallido cuando el usuario no existe en la base de datos")
    void testLoginUsuarioNoExiste() {
        // Arrange (El DAO retorna null porque el correo no está registrado)
        when(dao.findByUserName("noexiste@correo.com")).thenReturn(null);

        // Act
        boolean resultado = loginService.login("noexiste@correo.com", "secreto123");

        // Assert
        assertFalse(resultado, "El login debería retornar false cuando el usuario no existe");
        verify(dao, times(1)).findByUserName("noexiste@correo.com");
    }

    @Test
    @DisplayName("Prueba 4: Login fallido cuando la contraseña ingresada es nula o vacía")
    void testLoginPasswordInvalidoONulo() {
        // Arrange
        when(dao.findByUserName("juan@correo.com")).thenReturn(usuario);

        // Act
        boolean resultadoNull = loginService.login("juan@correo.com", null);
        boolean resultadoVacio = loginService.login("juan@correo.com", "");

        // Assert
        assertFalse(resultadoNull, "El login debería retornar false si el password es null");
        assertFalse(resultadoVacio, "El login debería retornar false si el password está vacío");
        verify(dao, times(2)).findByUserName("juan@correo.com");
    }

    @Test
    @DisplayName("Prueba 5: Verificación de interacción exacta con el DAO y sin llamadas adicionales")
    void testLoginVerificaInteraccionesDao() {
        // Arrange
        when(dao.findByUserName("juan@correo.com")).thenReturn(usuario);

        // Act
        loginService.login("juan@correo.com", "secreto123");

        // Assert
        verify(dao, times(1)).findByUserName("juan@correo.com");
        verifyNoMoreInteractions(dao);
    }
}
