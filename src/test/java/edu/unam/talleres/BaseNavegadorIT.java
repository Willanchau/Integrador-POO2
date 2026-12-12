package edu.unam.talleres;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/**
 * Base de las pruebas de navegador. El servidor corre en un puerto aleatorio y
 * cada prueba usa un contexto de navegador nuevo.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(RelojFijo.class)
public abstract class BaseNavegadorIT extends LimpiezaBase {

    protected static Playwright playwright;

    protected static Browser navegador;

    @LocalServerPort
    protected int puerto;

    protected BrowserContext contexto;

    protected Page pagina;

    @BeforeAll
    static void iniciarNavegador() {
        playwright = Playwright.create();
        navegador = playwright.chromium().launch();
    }

    @AfterAll
    static void cerrarNavegador() {
        if (navegador != null) {
            navegador.close();
        }
        if (playwright != null) {
            playwright.close();
        }
    }

    @BeforeEach
    void abrirPagina() {
        contexto = navegador.newContext();
        pagina = contexto.newPage();
    }

    @AfterEach
    void cerrarPagina() {
        if (contexto != null) {
            contexto.close();
        }
    }

    protected String url(String ruta) {
        return "http://localhost:" + puerto + ruta;
    }

    protected void irA(String ruta) {
        pagina.navigate(url(ruta));
    }
}
