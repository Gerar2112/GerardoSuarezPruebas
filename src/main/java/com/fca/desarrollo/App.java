package com.fca.desarrollo;

import com.fca.desarrollo.unitarias.unitcrud.dao.DAOUsuarioMySQL;
import com.fca.desarrollo.unitarias.unitcrud.dao.IDAOUsuario;
import com.fca.desarrollo.unitarias.unitcrud.dao.modelo.Usuario;
import com.fca.desarrollo.unitarias.unitcrud.servicio.UsuarioServicio;

public class App {

    public static void main(String[] args) {
        IDAOUsuario dao = new DAOUsuarioMySQL();
        UsuarioServicio usuarioServicio = new UsuarioServicio(dao);

        try {
            Usuario usuario = usuarioServicio.createUser("Juan Perez", "juan@correo.com", "password123");

            if (usuario != null) {
                System.out.println("Usuario guardado en BD con id: " + usuario.getId());
                System.out.println("Nombre: " + usuario.getNombre());
                System.out.println("Email: " + usuario.getEmail());
            } else {
                System.out.println("No se pudo registrar el usuario: datos inválidos.");
            }
        } catch (Exception e) {
            System.err.println("Error al insertar el usuario en la base de datos: " + e.getMessage());
            e.printStackTrace();
        }
    }
}