package com.fca.desarrollo.funcionales;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Pruebas funcionales automatizadas con Selenium WebDriver 4.54.0 (Selenium
 * Manager)
 * sobre https://mern-crud-mpfr.onrender.com/
 */
public class UsuarioSeleniumTest {

        private static final String BASE_URL = "https://mern-crud-mpfr.onrender.com/";
        private static final Path EVIDENCIAS_DIR = Paths.get("target", "selenium-evidencias");

        private WebDriver driver;
        private WebDriverWait wait;

        @BeforeEach
        void setUp() throws IOException {
                Files.createDirectories(EVIDENCIAS_DIR);

                ChromeOptions options = new ChromeOptions();
                options.addArguments(
                                "--headless=new",
                                "--no-sandbox",
                                "--disable-dev-shm-usage",
                                "--disable-gpu",
                                "--window-size=1920,1080");

                // Selenium Manager gestiona automáticamente ChromeDriver
                driver = new ChromeDriver(options);
                wait = new WebDriverWait(driver, Duration.ofSeconds(60));
        }

        @AfterEach
        void tearDown() {
                if (driver != null) {
                        driver.quit();
                }
        }

        private void abrirFormularioNuevoUsuario() {
                WebElement addNewBtn = wait.until(
                                ExpectedConditions.elementToBeClickable(
                                                By.xpath("//button[normalize-space()='Add New']")));
                addNewBtn.click();
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("form.ui.form")));
        }

        private void llenarYEnviarFormulario(String nombre, String email, String edad) {
                WebElement nameInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("name")));
                nameInput.clear();
                nameInput.sendKeys(nombre);

                WebElement emailInput = driver.findElement(By.name("email"));
                emailInput.clear();
                emailInput.sendKeys(email);

                WebElement ageInput = driver.findElement(By.name("age"));
                ageInput.clear();
                ageInput.sendKeys(edad);

                WebElement genderDropdown = driver.findElement(By.cssSelector("form div.ui.selection.dropdown"));
                genderDropdown.click();
                WebElement primeraOpcionGenero = wait.until(
                                ExpectedConditions
                                                .elementToBeClickable(By.cssSelector(
                                                                "form div.ui.selection.dropdown div.menu div.item")));
                primeraOpcionGenero.click();

                WebElement submitBtn = wait.until(
                                ExpectedConditions.elementToBeClickable(
                                                By.xpath("//form//button[normalize-space()='Add']")));
                submitBtn.click();
        }

        private void cerrarModalSiSigueAbierto() {
                List<WebElement> closeIcons = driver.findElements(By.cssSelector("div.ui.modal i.close.icon"));
                if (!closeIcons.isEmpty() && closeIcons.get(0).isDisplayed()) {
                        closeIcons.get(0).click();
                        wait.until(ExpectedConditions
                                        .invisibilityOfElementLocated(By.cssSelector("div.ui.modal.visible")));
                }
        }

        private WebElement esperarMensajeRegistroExitoso() {
                WebElement mensaje = wait.until(
                                ExpectedConditions.visibilityOfElementLocated(
                                                By.cssSelector("div.ui.green.success.message")));
                String texto = mensaje.getText();
                assertTrue(texto.contains("Nice one!") && texto.contains("Successfully added!"),
                                "El mensaje de registro debe indicar 'Nice one!' y 'Successfully added!', pero fue: "
                                                + texto);
                return mensaje;
        }

        private Path tomarCaptura(String nombreArchivo) throws IOException {
                Path destino = EVIDENCIAS_DIR.resolve(nombreArchivo);
                Path origen = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath();
                Files.copy(origen, destino, StandardCopyOption.REPLACE_EXISTING);
                return destino;
        }

        @Test
        @DisplayName("Camino feliz: registrar un usuario con datos válidos y correo único en MERN CRUD")
        void testRegistrarUsuarioCaminoFeliz() throws IOException {
                String nombre = "Selenium User " + UUID.randomUUID().toString().substring(0, 6);
                String emailUnico = "selenium_" + UUID.randomUUID().toString().substring(0, 8) + "@correo.com";

                driver.get(BASE_URL);
                abrirFormularioNuevoUsuario();
                llenarYEnviarFormulario(nombre, emailUnico, "25");

                // Esperar mensaje exacto de éxito en el formulario
                WebElement mensajeExito = esperarMensajeRegistroExitoso();
                String textoMensaje = mensajeExito.getText();
                System.out.println("Mensaje camino feliz: " + textoMensaje);
                tomarCaptura("01_camino_feliz_mensaje.png");

                cerrarModalSiSigueAbierto();

                // Verificar que el usuario aparece en la tabla de la aplicación
                // Esperar hasta que el nombre y el correo aparezcan juntos en una fila
                Boolean usuarioEncontrado = wait.until(driver -> {
                        List<WebElement> filas = driver.findElements(By.cssSelector("table tbody tr"));

                        return filas.stream().anyMatch(fila -> {
                                String contenido = fila.getText();
                                return contenido.toLowerCase().contains(nombre.toLowerCase())
                                                && contenido.contains(emailUnico);
                        });
                });

                assertTrue(usuarioEncontrado,
                                "El usuario no apareció correctamente en la tabla. Nombre: "
                                                + nombre + ", correo: " + emailUnico);

                System.out.println("Usuario verificado en la tabla: " + nombre + " - " + emailUnico);

                tomarCaptura("02_camino_feliz_tabla.png");
        }

        @Test
        @DisplayName("Camino triste: rechazar registro cuando el correo electrónico ya existe")
        void testRegistrarUsuarioCorreoDuplicado() throws IOException {
                String nombreOriginal = "Usuario Original " + UUID.randomUUID().toString().substring(0, 6);
                String emailDuplicado = "duplicado_" + UUID.randomUUID().toString().substring(0, 8) + "@correo.com";

                // 1. Registrar el primer usuario para garantizar que el correo ya exista
                driver.get(BASE_URL);
                abrirFormularioNuevoUsuario();
                llenarYEnviarFormulario(nombreOriginal, emailDuplicado, "28");
                esperarMensajeRegistroExitoso();
                cerrarModalSiSigueAbierto();

                // 2. Intentar registrar otro usuario con el mismo correo
                abrirFormularioNuevoUsuario();
                llenarYEnviarFormulario("Usuario Duplicado", emailDuplicado, "30");

                WebElement mensajeError = wait.until(
                                ExpectedConditions.visibilityOfElementLocated(
                                                By.cssSelector("div.ui.yellow.warning.message")));
                String textoError = mensajeError.getText();
                System.out.println("Mensaje correo duplicado: " + textoError);

                assertTrue(mensajeError.isDisplayed(), "Debe mostrarse un mensaje de rechazo por correo duplicado");
                assertTrue(textoError.contains("Woah!") && textoError.contains("That email is already taken."),
                                "El mensaje debe indicar 'Woah!' y 'That email is already taken.', pero fue: "
                                                + textoError);

                tomarCaptura("03_correo_duplicado_error.png");
        }

        @Test
        @DisplayName("Camino feliz: editar un usuario existente y verificar los cambios en la tabla")
        void testEditarUsuarioCorrectamente() throws IOException {
                String sufijo = UUID.randomUUID().toString().substring(0, 8);
                String nombreOriginal = "Usuario Editar " + sufijo;
                String emailOriginal = "editar_" + sufijo + "@correo.com";

                String nuevoNombre = "Usuario Editado " + sufijo;
                String nuevoEmail = "editado_" + sufijo + "@correo.com";
                String nuevaEdad = "32";

                // 1. Crear usuario previo con correo único
                driver.get(BASE_URL);
                abrirFormularioNuevoUsuario();
                llenarYEnviarFormulario(nombreOriginal, emailOriginal, "25");
                esperarMensajeRegistroExitoso();
                cerrarModalSiSigueAbierto();

                // 2. Localizar su fila en la tabla y hacer clic en Edit
                WebElement editBtn = wait.until(ExpectedConditions.elementToBeClickable(
                                By.xpath("//table//tbody//tr[contains(., '" + emailOriginal
                                                + "')]//button[normalize-space()='Edit']")));
                editBtn.click();

                wait.until(ExpectedConditions
                                .visibilityOfElementLocated(By.cssSelector("div.ui.modal.visible form.ui.form")));
                wait.until(ExpectedConditions.attributeToBe(By.name("email"), "value", emailOriginal));

                // 3. Modificar los datos y guardar con Save
                WebElement nameInput = driver.findElement(By.name("name"));
                nameInput.clear();
                nameInput.sendKeys(nuevoNombre);

                WebElement emailInput = driver.findElement(By.name("email"));
                emailInput.clear();
                emailInput.sendKeys(nuevoEmail);

                WebElement ageInput = driver.findElement(By.name("age"));
                ageInput.clear();
                ageInput.sendKeys(nuevaEdad);

                WebElement genderDropdown = driver.findElement(By.cssSelector("form div.ui.selection.dropdown"));
                genderDropdown.click();
                WebElement opcionFemale = wait.until(ExpectedConditions.elementToBeClickable(
                                By.xpath("//form//div[contains(@class,'dropdown')]//div[contains(@class,'item') and normalize-space()='Female']")));
                opcionFemale.click();

                WebElement saveBtn = wait.until(ExpectedConditions.elementToBeClickable(
                                By.xpath("//form//button[normalize-space()='Save']")));
                saveBtn.click();

                // 4. Verificar mensaje exacto de éxito y cerrar modal
                WebElement mensajeExito = wait.until(
                                ExpectedConditions.visibilityOfElementLocated(
                                                By.cssSelector("div.ui.green.success.message")));
                String textoMensaje = mensajeExito.getText();
                System.out.println("Mensaje edición exitosa: " + textoMensaje);
                assertTrue(mensajeExito.isDisplayed(), "Debe mostrarse el mensaje de éxito al editar");
                assertTrue(textoMensaje.contains("Nice one!") && textoMensaje.contains("Successfully updated!"),
                                "El mensaje debe indicar 'Nice one!' y 'Successfully updated!', pero fue: "
                                                + textoMensaje);
                tomarCaptura("04_editar_usuario_mensaje.png");

                cerrarModalSiSigueAbierto();

                // 5. Verificar que los cambios aparezcan en la tabla
                Boolean usuarioActualizadoEnTabla = wait.until(d -> {
                        List<WebElement> filas = d.findElements(By.cssSelector("table tbody tr"));
                        return filas.stream().anyMatch(fila -> {
                                String contenido = fila.getText();
                                return contenido.toLowerCase().contains(nuevoNombre.toLowerCase())
                                                && contenido.contains(nuevoEmail)
                                                && contenido.contains(nuevaEdad);
                        });
                });

                assertTrue(usuarioActualizadoEnTabla,
                                "Los datos actualizados no aparecieron en la tabla: " + nuevoNombre + " / "
                                                + nuevoEmail);
                tomarCaptura("05_editar_usuario_tabla.png");
        }

        @Test
        @DisplayName("Camino triste: rechazar actualización cuando el correo tiene formato inválido (validación HTML5)")
        void testRechazarActualizacionCorreoInvalido() throws IOException {
                String sufijo = UUID.randomUUID().toString().substring(0, 8);
                String nombreOriginal = "Usuario Validar " + sufijo;
                String emailOriginal = "valido_" + sufijo + "@correo.com";
                String emailInvalido = "correo-invalido";

                // 1. Registrar usuario previo con correo válido único
                driver.get(BASE_URL);
                abrirFormularioNuevoUsuario();
                llenarYEnviarFormulario(nombreOriginal, emailOriginal, "27");
                esperarMensajeRegistroExitoso();
                cerrarModalSiSigueAbierto();

                // 2. Abrir modal Edit del usuario creado
                WebElement editBtn = wait.until(ExpectedConditions.elementToBeClickable(
                                By.xpath("//table//tbody//tr[contains(., '" + emailOriginal
                                                + "')]//button[normalize-space()='Edit']")));
                editBtn.click();

                wait.until(ExpectedConditions
                                .visibilityOfElementLocated(By.cssSelector("div.ui.modal.visible form.ui.form")));
                wait.until(ExpectedConditions.attributeToBe(By.name("email"), "value", emailOriginal));

                // 3. Ingresar correo con formato inválido e intentar guardar
                WebElement emailInput = driver.findElement(By.name("email"));
                emailInput.clear();
                emailInput.sendKeys(emailInvalido);

                WebElement saveBtn = wait.until(ExpectedConditions.elementToBeClickable(
                                By.xpath("//form//button[normalize-space()='Save']")));
                saveBtn.click();

                // 4. Comprobar que la validación HTML5 del navegador rechaza el formulario
                String validationMessage = emailInput.getAttribute("validationMessage");

                // La validación HTML5 se comprueba por su estado, no por el texto,
                // porque Chrome puede mostrar el mensaje en inglés o español.
                Boolean esEmailValido = (Boolean) ((JavascriptExecutor) driver)
                                .executeScript("return arguments[0].checkValidity();", emailInput);

                Boolean tieneErrorDeFormato = (Boolean) ((JavascriptExecutor) driver)
                                .executeScript("return arguments[0].validity.typeMismatch;", emailInput);

                System.out.println("Mensaje validación HTML5: " + validationMessage);

                assertFalse(Boolean.TRUE.equals(esEmailValido),
                                "La validación HTML5 debe marcar el correo como inválido");

                assertTrue(Boolean.TRUE.equals(tieneErrorDeFormato),
                                "El navegador debe identificar el correo como un error de formato. Correo: "
                                                + emailInvalido + ". Mensaje: " + validationMessage);

                // No usar findElement aquí: si el mensaje no existe, provocaría
                // NoSuchElementException en lugar de comprobar correctamente el resultado.
                List<WebElement> mensajesExito = driver.findElements(
                                By.cssSelector("div.ui.green.success.message"));

                assertTrue(mensajesExito.isEmpty() || mensajesExito.stream().noneMatch(WebElement::isDisplayed),
                                "No debe mostrarse mensaje de éxito cuando el correo es inválido");

                tomarCaptura("06_editar_correo_invalido_rechazo.png");

                // 5. Cerrar modal y confirmar que el correo original permanece sin cambios en
                // la tabla
                cerrarModalSiSigueAbierto();
                String textoTabla = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("table")))
                                .getText();
                assertTrue(textoTabla.contains(emailOriginal),
                                "El correo original debe permanecer intacto en la tabla");
                assertFalse(textoTabla.contains(emailInvalido),
                                "El correo inválido no debe guardarse en la tabla");
        }

        @Test
        @DisplayName("Camino feliz: eliminar un usuario existente y verificar que desaparezca de la tabla")
        void testEliminarUsuario() throws IOException {
                String sufijo = UUID.randomUUID().toString().substring(0, 8);
                String nombre = "Usuario Eliminar " + sufijo;
                String emailUnico = "eliminar_" + sufijo + "@correo.com";

                // 1. Registrar un usuario previo con correo único
                driver.get(BASE_URL);
                abrirFormularioNuevoUsuario();
                llenarYEnviarFormulario(nombre, emailUnico, "29");
                esperarMensajeRegistroExitoso();
                cerrarModalSiSigueAbierto();

                // 2. Localizar su fila en la tabla y hacer clic en Delete
                WebElement deleteBtn = wait.until(ExpectedConditions.elementToBeClickable(
                                By.xpath("//table//tbody//tr[contains(., '" + emailUnico
                                                + "')]//button[normalize-space()='Delete']")));
                deleteBtn.click();

                // 3. Confirmar eliminación en el modal Delete User
                WebElement confirmModal = wait.until(
                                ExpectedConditions.visibilityOfElementLocated(By.cssSelector("div.ui.modal.visible")));
                String textoModal = confirmModal.getText();
                assertTrue(textoModal.contains("Delete User") && textoModal.contains("Are you sure you want to delete"),
                                "El modal de confirmación debe mostrar el encabezado y mensaje esperado, pero fue: "
                                                + textoModal);

                WebElement yesBtn = wait.until(ExpectedConditions.elementToBeClickable(
                                By.cssSelector("div.ui.modal.visible div.actions button.ui.red.button")));
                yesBtn.click();

                wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector("div.ui.modal.visible")));

                // 4. Verificar que el usuario ya no aparezca en la tabla
                Boolean usuarioEliminado = wait.until(d -> {
                        List<WebElement> filas = d.findElements(By.cssSelector("table tbody tr"));
                        return filas.stream().noneMatch(fila -> fila.getText().contains(emailUnico));
                });

                assertTrue(usuarioEliminado,
                                "El usuario eliminado no debe aparecer en la tabla: " + emailUnico);
                tomarCaptura("07_eliminar_usuario_tabla.png");
        }

        @Test
        @DisplayName("Camino feliz: buscar un usuario en la tabla y verificar su nombre y correo")
        void testBuscarUsuarioEnTabla() throws IOException {
                String sufijo = UUID.randomUUID().toString().substring(0, 8);
                String nombre = "Usuario Buscar " + sufijo;
                String emailUnico = "buscar_" + sufijo + "@correo.com";

                // 1. Registrar usuario de prueba con correo único
                driver.get(BASE_URL);
                abrirFormularioNuevoUsuario();
                llenarYEnviarFormulario(nombre, emailUnico, "24");
                esperarMensajeRegistroExitoso();
                cerrarModalSiSigueAbierto();

                // 2. Localizar el registro en table tbody tr mediante WebDriverWait
                WebElement filaEncontrada = wait.until(d -> d.findElements(By.cssSelector("table tbody tr")).stream()
                                .filter(fila -> fila.getText().contains(emailUnico))
                                .findFirst()
                                .orElse(null));

                assertTrue(filaEncontrada != null && filaEncontrada.isDisplayed(),
                                "Debe localizarse la fila del usuario en la tabla para el correo: " + emailUnico);

                String textoFila = filaEncontrada.getText();
                System.out.println("Usuario encontrado en tabla: " + textoFila);
                assertTrue(textoFila.toLowerCase().contains(nombre.toLowerCase()),
                                "La fila localizada debe mostrar el nombre del usuario: " + nombre);
                assertTrue(textoFila.contains(emailUnico),
                                "La fila localizada debe mostrar el correo del usuario: " + emailUnico);

                ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});",
                                filaEncontrada);
                tomarCaptura("08_buscar_usuario_tabla.png");
        }
}
