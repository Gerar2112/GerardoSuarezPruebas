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

/**
 * Implementación JDBC de {@link IDAOUsuario} respaldada por una base de datos SQL.
 */
public class DAOUsuarioJDBC implements IDAOUsuario {

    private final String url;
    private final String username;
    private final String password;

    public DAOUsuarioJDBC(String url, String username, String password) {
        this.url = url;
        this.username = username;
        this.password = password;
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    private Usuario mapRow(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.setId(rs.getInt("id"));
        u.setNombre(rs.getString("nombre"));
        u.setEmail(rs.getString("email"));
        u.setPassword(rs.getString("password"));
        return u;
    }

    private Usuario findSingleByColumn(String column, String value) {
        if (value == null) {
            return null;
        }
        String sql = "SELECT id, nombre, email, password FROM usuarios WHERE LOWER(" + column + ") = LOWER(?)";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error consultando usuario por " + column, e);
        }
    }

    @Override
    public Usuario findUserByEmail(String email) {
        return findSingleByColumn("email", email);
    }

    @Override
    public Usuario findUserEmail(String email) {
        return findUserByEmail(email);
    }

    @Override
    public Usuario findByUserName(String name) {
        return findSingleByColumn("nombre", name);
    }

    @Override
    public int save(Usuario u) {
        String sql = "INSERT INTO usuarios (nombre, email, password) VALUES (?, ?, ?)";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getNombre());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPassword());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    u.setId(id);
                    return id;
                }
            }
            throw new IllegalStateException("No se generó ID al guardar el usuario");
        } catch (SQLException e) {
            throw new IllegalStateException("Error guardando usuario", e);
        }
    }

    @Override
    public List<Usuario> findAll() {
        String sql = "SELECT id, nombre, email, password FROM usuarios ORDER BY id";
        List<Usuario> usuarios = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                usuarios.add(mapRow(rs));
            }
            return usuarios;
        } catch (SQLException e) {
            throw new IllegalStateException("Error listando usuarios", e);
        }
    }

    @Override
    public Usuario findById(int id) {
        String sql = "SELECT id, nombre, email, password FROM usuarios WHERE id = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error buscando usuario por id: " + id, e);
        }
    }

    @Override
    public boolean delateById(int id) {
        return deleteById(id);
    }

    @Override
    public boolean deleteById(int id) {
        String sql = "DELETE FROM usuarios WHERE id = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Error eliminando usuario por id: " + id, e);
        }
    }

    @Override
    public Usuario update(Usuario u) {
        String sql = "UPDATE usuarios SET nombre = ?, email = ?, password = ? WHERE id = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, u.getNombre());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPassword());
            ps.setInt(4, u.getId());
            int updated = ps.executeUpdate();
            if (updated == 0) {
                return null;
            }
            return findById(u.getId());
        } catch (SQLException e) {
            throw new IllegalStateException("Error actualizando usuario con id: " + u.getId(), e);
        }
    }
}
