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
import org.dbunit.dataset.IDataSet;
import org.dbunit.dataset.ITable;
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

    public void testCreateUserPersisteNuevoRegistroEnBaseDeDatos() throws Exception {
        // Act
        Usuario creado = usuarioServicio.createUser("Gerardo Suarez", "gerardo@correo.com", "password123");

        // Assert sobre el objeto retornado
        assertNotNull("Debe crearse el usuario", creado);
        assertEquals(3, creado.getId());

        // Comparar tabla resultante en H2 contra el XML esperado mediante DbUnit
        try (InputStream expectedStream = getClass().getClassLoader().getResourceAsStream("usuarios-esperado-create.xml")) {
            assertNotNull("No se encontró usuarios-esperado-create.xml en test/resources", expectedStream);
            IDataSet expectedDataSet = new FlatXmlDataSetBuilder().build(expectedStream);
            ITable expectedTable = expectedDataSet.getTable("usuarios");
            ITable actualTable = obtenerTablaUsuarios();

            Assertion.assertEquals(expectedTable, actualTable);
        }
    }

    public void testDeleteUser() throws Exception {
        // Act
        boolean eliminado = usuarioServicio.deleteUser(2);

        // Assert
        assertTrue("Debe eliminar el usuario existente", eliminado);
        assertNull(usuarioServicio.findUserById(2));

        ITable actualTable = obtenerTablaUsuarios();
        assertEquals(1, actualTable.getRowCount());
        assertEquals(1, Integer.parseInt(actualTable.getValue(0, "id").toString()));
    }

    public void testUpdateUserPassword() throws Exception {
        // Arrange
        Usuario modificacion = new Usuario("Juan Perez", "juan@correo.com", "claveNueva123");
        modificacion.setId(1);

        // Act
        Usuario actualizado = usuarioServicio.updateUser(modificacion);

        // Assert
        assertNotNull(actualizado);
        assertEquals("claveNueva123", actualizado.getPassword());

        ITable actualTable = obtenerTablaUsuarios();
        assertEquals(2, actualTable.getRowCount());
        assertEquals("claveNueva123", actualTable.getValue(0, "password"));
    }

    public void testFindUserByEmail() {
        Usuario encontrado = usuarioServicio.findUserByEmail("maria@correo.com");

        assertNotNull(encontrado);
        assertEquals(2, encontrado.getId());
        assertEquals("Maria Lopez", encontrado.getNombre());
        assertEquals("maria@correo.com", encontrado.getEmail());

        assertNull(usuarioServicio.findUserByEmail("inexistente@correo.com"));
    }

    public void testFindAllUsers() {
        List<Usuario> usuarios = usuarioServicio.findAllUsers();

        assertNotNull(usuarios);
        assertEquals(2, usuarios.size());
        assertEquals("juan@correo.com", usuarios.get(0).getEmail());
        assertEquals("maria@correo.com", usuarios.get(1).getEmail());
    }
}
