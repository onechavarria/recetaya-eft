package cl.recetaya.receta.controller;

import cl.recetaya.receta.service.RecetaService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.core.exception.SdkException;
import java.util.Map;

@RestController
@RequestMapping("/api/recetas")
public class EventoController {
    private final RecetaService service;
    private final String queueUrl;

    public EventoController(RecetaService service,
            @Value("${recetaya.queue.url:}") String queueUrl) {
        this.service = service;
        this.queueUrl = queueUrl;
    }

    @PostMapping("/{id}/notificar")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, String> notificar(@PathVariable Long id) {
        service.buscar(id);
        if (queueUrl.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Cola no configurada");
        }
        try (SqsClient sqs = SqsClient.create()) {
            String messageId = sqs.sendMessage(request -> request.queueUrl(queueUrl)
                    .messageBody("{\"tipo\":\"RECETA_EMITIDA\",\"recetaId\":" + id + "}")).messageId();
            return Map.of("messageId", messageId, "estado", "EN_COLA");
        } catch (SdkException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No fue posible publicar el evento", ex);
        }
    }
}
