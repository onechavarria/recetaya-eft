package cl.recetaya.usuario;

import cl.recetaya.usuario.model.*;
import cl.recetaya.usuario.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MsvcUsuarioApplicationTests {
    @Autowired UsuarioService service;

    @Test
    void registraConsultaYRechazaDuplicados() {
        Usuario usuario = new Usuario();
        usuario.setNombre("Medico Demo");
        usuario.setEmail("medico.test@example.com");
        usuario.setRol(Rol.MEDICO);
        Long id = service.guardar(usuario).getId();
        assertEquals("Medico Demo", service.buscar(id).getNombre());
        Usuario duplicado = new Usuario();
        duplicado.setNombre("Otro usuario");
        duplicado.setEmail("medico.test@example.com");
        duplicado.setRol(Rol.MEDICO);
        var error = assertThrows(ResponseStatusException.class, () -> service.guardar(duplicado));
        assertEquals(409, error.getStatusCode().value());
        service.eliminar(id);
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.buscar(id)).getStatusCode().value());
    }
}
