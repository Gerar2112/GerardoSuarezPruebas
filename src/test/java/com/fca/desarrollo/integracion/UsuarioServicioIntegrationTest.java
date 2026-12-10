package com.fca.desarrollo.integracion;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import org.dbunit.AbstractDatabaseTester;
import org.dbunit.Assertion;
import org.dbunit.DBTestCase;
import org.dbunit.IDatabaseTester;
import org.dbunit.database.DatabaseConfig;
import org.dbunit.database.IDatabaseConnection;
import org.dbunit.dataset.Column;
import org.dbunit.dataset.DefaultTable;
import org.dbunit.dataset.IDataSet;
import org.dbunit.dataset.ITable;
import org.dbunit.dataset.SortedTable;
import org.dbunit.dataset.datatype.DataType;
import org.dbunit.dataset.xml.FlatXmlDataSetBuilder;
import org.dbunit.ext.mysql.MySqlConnection;
import org.dbunit.ext.mysql.MySqlDataTypeFactory;
import org.dbunit.ext.mysql.MySqlMetadataHandler;
import org.dbunit.operation.DatabaseOperation;

import com.fca.desarrollo.unitarias.unitcrud.dao.DAOUsuarioMySQL;
import com.fca.desarrollo.unitarias.unitcrud.dao.modelo.Usuario;
import com.fca.desarrollo.unitarias.unitcrud.servicio.UsuarioServicio;

/**
 * Pruebas de integración de {@link UsuarioServicio} contra la base de datos
 * MySQL {@code calidadSoftware2026} administrada con DbUnit y {@link DBTestCase}.
 */
public class UsuarioServicioIntegrationTest extends DBTestCase {

    private static final String SCHEMA_MYSQL = "calidadSoftware2026";
    private static final String TABLA_USUARIO = "Usuario";

    private DAOUsuarioMySQL dao;
    private UsuarioServicio usuarioServicio;

    public UsuarioServicioIntegrationTest(String name) {
        super(name);
    }

    @Override
    protected void setUp() throws Exception {
        inicializarEsquema();
        super.setUp();
        dao = new DAOUsuarioMySQL();
        usuarioServicio = new UsuarioServicio(dao);
    }

    @Override
    protected void tearDown() throws Exception {
        try {
            super.tearDown();
        } finally {
            if (dao != null) {
                dao.close();
            }
        }
    }

    private void inicializarEsquema() throws Exception {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("schema.sql")) {
            assertNotNull("No se encontró schema.sql en test/resources", is);
            String sql = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            try (DAOUsuarioMySQL daoInit = new DAOUsuarioMySQL();
                 Statement st = daoInit.getConnection().createStatement()) {
                st.execute(sql);
            }
        }
    }

    @Override
    protected IDatabaseTester newDatabaseTester() throws Exception {
        AbstractDatabaseTester tester = new AbstractDatabaseTester() {
            @Override
            public IDatabaseConnection getConnection() throws Exception {
                Connection jdbcConn = new DAOUsuarioMySQL().getConnection();
                jdbcConn.setCatalog(SCHEMA_MYSQL);
                IDatabaseConnection dbConn = new MySqlConnection(jdbcConn, SCHEMA_MYSQL);
                setUpDatabaseConfig(dbConn.getConfig());
                return dbConn;
            }
        };
        tester.setSchema(SCHEMA_MYSQL);
        return tester;
    }

    @Override
    protected void setUpDatabaseConfig(DatabaseConfig config) {
        config.setProperty(DatabaseConfig.PROPERTY_DATATYPE_FACTORY, new MySqlDataTypeFactory());
        config.setProperty(DatabaseConfig.PROPERTY_METADATA_HANDLER, new MySqlMetadataHandler());
        config.setProperty(DatabaseConfig.FEATURE_QUALIFIED_TABLE_NAMES, false);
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

    private ITable obtenerTablaUsuariosOrdenada() throws Exception {
        IDatabaseConnection dbConn = getConnection();
        try {
            return dbConn.createQueryTable(
                    TABLA_USUARIO,
                    "SELECT id, nombre, email, password FROM " + TABLA_USUARIO + " ORDER BY id");
        } finally {
            dbConn.close();
        }
    }

    private ITable cargarTablaEsperada(String resourceName) throws Exception {
        try (InputStream expectedStream = getClass().getClassLoader().getResourceAsStream(resourceName)) {
            assertNotNull("No se encontró " + resourceName + " en test/resources", expectedStream);
            IDataSet expectedDataSet = new FlatXmlDataSetBuilder().build(expectedStream);
            return expectedDataSet.getTable(TABLA_USUARIO);
        }
    }

    private ITable convertirResultadoATabla(List<Usuario> usuarios) throws Exception {
        Column[] columnas = new Column[] {
                new Column("id", DataType.VARCHAR),
                new Column("nombre", DataType.VARCHAR),
                new Column("email", DataType.VARCHAR),
                new Column("password", DataType.VARCHAR)
        };
        DefaultTable tabla = new DefaultTable(TABLA_USUARIO, columnas);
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

    private void assertTablaIgualIgnorandoId(ITable expectedTable, ITable actualTable) throws Exception {
        ITable expectedOrdenada = new SortedTable(expectedTable, new String[] { "email" });
        ITable actualOrdenada = new SortedTable(actualTable, new String[] { "email" });
        Assertion.assertEqualsIgnoreCols(expectedOrdenada, actualOrdenada, new String[] { "id" });
    }

    public void testCreateUserPersisteNuevoRegistroEnBaseDeDatos() throws Exception {
        // Act
        usuarioServicio.createUser("Gerardo Suarez", "gerardo@correo.com", "password123");

        // Assert contra XML esperado ignorando únicamente el id autogenerado y con orden consistente
        ITable expectedTable = cargarTablaEsperada("usuarios-esperado-create.xml");
        ITable actualTable = obtenerTablaUsuariosOrdenada();
        assertTablaIgualIgnorandoId(expectedTable, actualTable);
    }

    public void testDeleteUser() throws Exception {
        // Arrange: localizar dinámicamente el usuario a eliminar por su correo
        Usuario aEliminar = usuarioServicio.findUserByEmail("maria@correo.com");
        assertNotNull("Debe existir el usuario de prueba a eliminar", aEliminar);

        // Act
        boolean eliminado = usuarioServicio.deleteUser(aEliminar.getId());
        assertTrue("Debe eliminar el usuario existente", eliminado);

        // Assert contra XML esperado mediante DbUnit
        ITable expectedTable = cargarTablaEsperada("usuarios-esperado-delete.xml");
        ITable actualTable = obtenerTablaUsuariosOrdenada();
        assertTablaIgualIgnorandoId(expectedTable, actualTable);
    }

    public void testUpdateUserPassword() throws Exception {
        // Arrange: localizar por correo y actualizar exclusivamente la contraseña
        Usuario existente = usuarioServicio.findUserByEmail("juan@correo.com");
        assertNotNull("Debe existir el usuario de prueba a actualizar", existente);

        Usuario modificacion = new Usuario(null, existente.getEmail(), "claveNueva123");
        modificacion.setId(existente.getId());

        // Act
        usuarioServicio.updateUser(modificacion);

        // Assert contra XML esperado mediante DbUnit
        ITable expectedTable = cargarTablaEsperada("usuarios-esperado-update.xml");
        ITable actualTable = obtenerTablaUsuariosOrdenada();
        assertTablaIgualIgnorandoId(expectedTable, actualTable);
    }

    public void testFindUserByEmail() throws Exception {
        // Act
        Usuario encontrado = usuarioServicio.findUserByEmail("maria@correo.com");
        assertNotNull("Debe encontrar al usuario por correo", encontrado);

        // Assert contra XML esperado mediante DbUnit
        ITable expectedTable = cargarTablaEsperada("usuarios-esperado-find-email.xml");
        ITable actualTable = convertirResultadoATabla(List.of(encontrado));
        assertTablaIgualIgnorandoId(expectedTable, actualTable);
    }

    public void testFindAllUsers() throws Exception {
        // Act
        List<Usuario> usuarios = usuarioServicio.findAllUsers();

        // Assert contra XML esperado mediante DbUnit
        ITable expectedTable = cargarTablaEsperada("usuarios-esperado-find-all.xml");
        ITable actualTable = convertirResultadoATabla(usuarios);
        assertTablaIgualIgnorandoId(expectedTable, actualTable);
    }
}
