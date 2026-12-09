package com.fca.desarrollo.integracion;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;

import org.dbunit.Assertion;
import org.dbunit.DBTestCase;
import org.dbunit.IDatabaseTester;
import org.dbunit.JdbcDatabaseTester;
import org.dbunit.database.DatabaseConfig;
import org.dbunit.database.IDatabaseConnection;
import org.dbunit.dataset.Column;
import org.dbunit.dataset.DefaultTable;
import org.dbunit.dataset.IDataSet;
import org.dbunit.dataset.ITable;
import org.dbunit.dataset.datatype.DataType;
import org.dbunit.dataset.xml.FlatXmlDataSetBuilder;
import org.dbunit.ext.h2.H2DataTypeFactory;
import org.dbunit.operation.DatabaseOperation;

import com.fca.desarrollo.unitarias.unitcrud.dao.DAOUsuarioJDBC;
import com.fca.desarrollo.unitarias.unitcrud.dao.IDAOUsuario;
import com.fca.desarrollo.unitarias.unitcrud.dao.modelo.Usuario;
import com.fca.desarrollo.unitarias.unitcrud.servicio.UsuarioServicio;

/**
 * Pruebas de integración de {@link UsuarioServicio} contra una base de datos H2
 * en memoria administrada con DbUnit y {@link DBTestCase}.
 */
public class UsuarioServicioIntegrationTest extends DBTestCase {

    private static final String JDBC_URL = "jdbc:h2:mem:usuarios_dbunit;DB_CLOSE_DELAY=-1";
    private static final String JDBC_USER = "sa";
    private static final String JDBC_PASSWORD = "";
    private static final String JDBC_DRIVER = "org.h2.Driver";

    private UsuarioServicio usuarioServicio;

    public UsuarioServicioIntegrationTest(String name) {
        super(name);
    }

    @Override
    protected void setUp() throws Exception {
        inicializarEsquema();
        super.setUp();
        reiniciarSecuenciaIdentidad(3);

        IDAOUsuario dao = new DAOUsuarioJDBC(JDBC_URL, JDBC_USER, JDBC_PASSWORD);
        usuarioServicio = new UsuarioServicio(dao);
    }

    private void inicializarEsquema() throws Exception {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("schema.sql")) {
            assertNotNull("No se encontró schema.sql en test/resources", is);
            String sql = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection conn = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD);
                    Statement st = conn.createStatement()) {
                st.execute(sql);
            }
        }
    }

    private void reiniciarSecuenciaIdentidad(int siguienteId) throws Exception {
        try (Connection conn = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD);
                Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE usuarios ALTER COLUMN id RESTART WITH " + siguienteId);
        }
    }

    @Override
    protected IDatabaseTester newDatabaseTester() throws Exception {
        return new JdbcDatabaseTester(
                JDBC_DRIVER,
                JDBC_URL,
                JDBC_USER,
                JDBC_PASSWORD);
    }

    @Override
    protected void setUpDatabaseConfig(DatabaseConfig config) {
        config.setProperty(DatabaseConfig.PROPERTY_DATATYPE_FACTORY, new H2DataTypeFactory());
    }

    @Override
    protected IDataSet getDataSet() throws Exception {
        InputStream is = getClass().getClassLoader().getResourceAsStream("usuarios-dataset.xml");
        assertNotNull("No se encontró usuarios-dataset.xml en test/resources", is);
        return new FlatXmlDataSetBuilder().build(is);
    }

    @Override
    protected DatabaseOperation getSetUpOperation() {
        return DatabaseOperation.CLEAN_INSERT;
    }

    @Override
    protected DatabaseOperation getTearDownOperation() {
        return DatabaseOperation.DELETE_ALL;
    }

    private ITable obtenerTablaUsuarios() throws Exception {
        IDatabaseConnection dbConn = getConnection();
        try {
            return dbConn.createDataSet().getTable("usuarios");
        } finally {
            dbConn.close();
        }
    }

    private ITable cargarTablaEsperada(String resourceName) throws Exception {
        try (InputStream expectedStream = getClass().getClassLoader().getResourceAsStream(resourceName)) {
            assertNotNull("No se encontró " + resourceName + " en test/resources", expectedStream);
            IDataSet expectedDataSet = new FlatXmlDataSetBuilder().build(expectedStream);
            return expectedDataSet.getTable("usuarios");
        }
    }

    private ITable convertirResultadoATabla(List<Usuario> usuarios) throws Exception {
        Column[] columnas = new Column[] {
                new Column("id", DataType.VARCHAR),
                new Column("nombre", DataType.VARCHAR),
                new Column("email", DataType.VARCHAR),
                new Column("password", DataType.VARCHAR)
        };
        DefaultTable tabla = new DefaultTable("usuarios", columnas);
        for (Usuario u : usuarios) {
            tabla.addRow(new Object[] {
                    String.valueOf(u.getId()),
                    u.getNombre(),
                    u.getEmail(),
                    u.getPassword()
            });
        }
        return tabla;
    }

    public void testCreateUserPersisteNuevoRegistroEnBaseDeDatos() throws Exception {
        // Act
        usuarioServicio.createUser("Gerardo Suarez", "gerardo@correo.com", "password123");

        // Assert contra XML esperado mediante DbUnit
        ITable expectedTable = cargarTablaEsperada("usuarios-esperado-create.xml");
        ITable actualTable = obtenerTablaUsuarios();
        Assertion.assertEquals(expectedTable, actualTable);
    }

    public void testDeleteUser() throws Exception {
        // Act
        boolean eliminado = usuarioServicio.deleteUser(2);
        assertTrue("Debe eliminar el usuario existente", eliminado);

        // Assert contra XML esperado mediante DbUnit
        ITable expectedTable = cargarTablaEsperada("usuarios-esperado-delete.xml");
        ITable actualTable = obtenerTablaUsuarios();
        Assertion.assertEquals(expectedTable, actualTable);
    }

    public void testUpdateUserPassword() throws Exception {
        // Arrange: actualizar exclusivamente la contraseña del usuario id=1
        Usuario modificacion = new Usuario(null, "juan@correo.com", "claveNueva123");
        modificacion.setId(1);

        // Act
        usuarioServicio.updateUser(modificacion);

        // Assert contra XML esperado mediante DbUnit
        ITable expectedTable = cargarTablaEsperada("usuarios-esperado-update.xml");
        ITable actualTable = obtenerTablaUsuarios();
        Assertion.assertEquals(expectedTable, actualTable);
    }

    public void testFindUserByEmail() throws Exception {
        // Act
        Usuario encontrado = usuarioServicio.findUserByEmail("maria@correo.com");
        assertNotNull("Debe encontrar al usuario por correo", encontrado);

        // Assert contra XML esperado mediante DbUnit
        ITable expectedTable = cargarTablaEsperada("usuarios-esperado-find-email.xml");
        ITable actualTable = convertirResultadoATabla(List.of(encontrado));
        Assertion.assertEquals(expectedTable, actualTable);
    }

    public void testFindAllUsers() throws Exception {
        // Act
        List<Usuario> usuarios = usuarioServicio.findAllUsers();

        // Assert contra XML esperado mediante DbUnit
        ITable expectedTable = cargarTablaEsperada("usuarios-esperado-find-all.xml");
        ITable actualTable = convertirResultadoATabla(usuarios);
        Assertion.assertEquals(expectedTable, actualTable);
    }
}
