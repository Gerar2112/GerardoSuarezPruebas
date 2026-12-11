
package com.fca.desarrollo.unitarias.unitcrud.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.fca.desarrollo.unitarias.unitcrud.dao.modelo.Usuario;

public class DAOUsuarioMySQL implements IDAOUsuario, AutoCloseable {

    private Connection connection;

    public DAOUsuarioMySQL() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

            // Leer la configuración desde variables de entorno.
            String url = System.getenv("DB_URL");
            String usuario = System.getenv("DB_USER");
            String password = System.getenv("DB_PASSWORD");

            // Valores predeterminados para ejecución local.
            if (url == null || url.isBlank()) {
                url = "jdbc:mysql://localhost:3306/calidadSoftware2026";
            }

            if (usuario == null || usuario.isBlank()) {
                usuario = "root";
            }

            if (password == null) {
                throw new IllegalStateException(
                        "Falta la variable de entorno DB_PASSWORD.");
            }

            connection = DriverManager.getConnection(url, usuario, password);

        } catch (Exception e) {
            throw new RuntimeException("Error al conectar con MySQL", e);
        }
    }

    // Obtener la conexión para las pruebas de integración.
    public Connection getConnection() {
        return connection;
    }

    // Convertir un registro de MySQL en un objeto Usuario.
    private Usuario mapRow(ResultSet rs) throws SQLException {

        Usuario usuario = new Usuario(
                rs.getString("nombre"),
                rs.getString("email"),
                rs.getString("password"));

        usuario.setId(rs.getInt("id"));

        return usuario;
    }

    // Buscar por correo electrónico.
    @Override
    public Usuario findUserByEmail(String email) {

        String sql = "SELECT id, nombre, email, password FROM Usuario WHERE email = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al buscar por email", e);
        }

        return null;
    }

    // Método compatible con la interfaz.
    @Override
    public Usuario findUserEmail(String email) {
        return findUserByEmail(email);
    }

    // Buscar por nombre.
    @Override
    public Usuario findByUserName(String name) {

        String sql = "SELECT id, nombre, email, password FROM Usuario WHERE nombre = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, name);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al buscar por nombre", e);
        }

        return null;
    }

    // Insertar usuario.
    @Override
    public int save(Usuario u) {

        String sql = "INSERT INTO Usuario (nombre, email, password) VALUES (?, ?, ?)";

        try (PreparedStatement ps = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, u.getNombre());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPassword());

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al guardar usuario", e);
        }

        throw new RuntimeException("No se generó el ID del usuario");
    }

    // Consultar todos los usuarios.
    @Override
    public List<Usuario> findAll() {

        String sql = "SELECT id, nombre, email, password FROM Usuario ORDER BY id";

        List<Usuario> lista = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapRow(rs));
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar usuarios", e);
        }

        return lista;
    }

    // Buscar por ID.
    @Override
    public Usuario findById(int id) {

        String sql = "SELECT id, nombre, email, password FROM Usuario WHERE id = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al buscar por ID", e);
        }

        return null;
    }

    // Eliminar por ID.
    @Override
    public boolean deleteById(int id) {

        String sql = "DELETE FROM Usuario WHERE id = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setInt(1, id);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar usuario", e);
        }
    }

    // Compatibilidad con el método anterior.
    @Override
    public boolean delateById(int id) {
        return deleteById(id);
    }

    // Actualizar usuario.
    @Override
    public Usuario update(Usuario u) {

        String sql = "UPDATE Usuario SET nombre = ?, password = ? WHERE id = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, u.getNombre());
            ps.setString(2, u.getPassword());
            ps.setInt(3, u.getId());

            int filas = ps.executeUpdate();

            if (filas == 0) {
                throw new RuntimeException(
                        "No existe usuario con ID: " + u.getId());
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar usuario", e);
        }

        return findById(u.getId());
    }

    // Cerrar conexión con MySQL.
    @Override
    public void close() {

        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al cerrar conexión MySQL", e);
        }
    }
}
