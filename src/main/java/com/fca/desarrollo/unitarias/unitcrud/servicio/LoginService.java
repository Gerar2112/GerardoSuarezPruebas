package com.fca.desarrollo.unitarias.unitcrud.servicio;

import com.fca.desarrollo.unitarias.unitcrud.dao.IDAOUsuario;
import com.fca.desarrollo.unitarias.unitcrud.dao.modelo.Usuario;

public class LoginService {
    IDAOUsuario dao;

    public LoginService(IDAOUsuario d) {
        dao = d;
    }

    public boolean login(String email, String pass) {
        Usuario u = dao.findByUserName(email);
        if (u != null) {
            if (u.getPassword() != null && (u.getPassword().equals(pass) || u.getPassword() == pass)) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }
}

