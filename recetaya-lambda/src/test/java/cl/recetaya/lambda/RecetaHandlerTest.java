package cl.recetaya.lambda;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecetaHandlerTest {

    @Test
    void aceptaEventoDeReceta() {
        assertEquals(1L, RecetaHandler.validarEvento(
                "{\"tipo\":\"RECETA_EMITIDA\",\"recetaId\":1}").get("recetaId").longValue());
    }

    @Test
    void rechazaEventoInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> RecetaHandler.validarEvento("{\"tipo\":\"OTRO\",\"recetaId\":1}"));
        assertThrows(IllegalArgumentException.class,
                () -> RecetaHandler.validarEvento("{\"tipo\":\"RECETA_EMITIDA\",\"recetaId\":\"1\"}"));
    }
}
