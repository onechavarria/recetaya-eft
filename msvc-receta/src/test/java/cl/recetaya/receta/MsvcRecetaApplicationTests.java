package cl.recetaya.receta;

import cl.recetaya.receta.model.*;
import cl.recetaya.receta.repository.RecetaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MsvcRecetaApplicationTests {
    @Autowired RecetaRepository repository;

    @Test
    void persisteRecetaConDetalles() {
        Receta receta = new Receta();
        receta.setMedicoId(1L);
        receta.setSucursal("Santiago");
        DetalleReceta item = new DetalleReceta();
        item.setMedicamentoId(10L);
        item.setCantidad(2);
        receta.setDetalles(List.of(item));
        Long id = repository.saveAndFlush(receta).getId();
        Receta guardada = repository.findById(id).orElseThrow();
        assertEquals(1, guardada.getDetalles().size());
        assertNotNull(guardada.getDetalles().getFirst().getId());
        assertEquals(2, guardada.getDetalles().getFirst().getCantidad());
        repository.deleteById(id);
        assertFalse(repository.existsById(id));
    }
}
