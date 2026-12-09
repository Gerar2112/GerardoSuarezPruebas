
package com.fca.desarrollo.unitarias.unitcrud.servicio;

import com.fca.desarrollo.unitarias.unitcrud.dao.IDAOUsuario;
import com.fca.desarrollo.unitarias.unitcrud.dao.modelo.Usuario;

public class LoginService {

    private final IDAOUsuario dao;

    public LoginService(IDAOUsuario d) {
        this.dao = d;
    }

    public boolean login(String email, String pass) {

        Usuario u = dao.findUserByEmail(email);

        if (u == null) {
            return false;
        }

        if (u.getPassword() == null || pass == null || pass.isEmpty()) {
            return false;
        }

        return pass.equals(u.getPassword());
    }
}
