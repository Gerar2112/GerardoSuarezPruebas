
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

            connection = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/calidadSoftware2026",
                    "root",
                    "Gerardo123");

        } catch (Exception e) {
            throw new RuntimeException(
                    "Error al conectar con MySQL", e);
        }
    }

    // Mapea un registro de la BD a un objeto Usuario
    private Usuario mapRow(ResultSet rs) throws SQLException {
    Usuario usuario = new Usuario(
            rs.getString("nombre"),
            rs.getString("email"),
            rs.getString("password"));

    usuario.setId(rs.getInt("id"));

    return usuario;
}

    // Buscar por correo electrÃ³nico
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

    // MÃ©todo compatible con la interfaz existente
    @Override
    public Usuario findUserEmail(String email) {
        return findUserByEmail(email);
    }

    // Buscar por nombre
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

    // Guardar usuario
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

        throw new RuntimeException("No se generÃ³ el ID del usuario");
    }

    // Obtener todos los usuarios
    @Override
    public List<Usuario> findAll() {
        String sql = "SELECT id, nombre, email, password FROM Usuario";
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

    // Buscar por ID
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

    // Eliminar por ID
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

    // Compatibilidad con el nombre anterior que tiene un error tipogrÃ¡fico
    @Override
    public boolean delateById(int id) {
        return deleteById(id);
    }

    // Actualizar usuario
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

    public Connection getConnection() {
        return connection;
    }

    // Cerrar conexión con MySQL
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

