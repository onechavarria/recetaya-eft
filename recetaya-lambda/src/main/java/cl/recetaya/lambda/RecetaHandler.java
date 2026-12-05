package cl.recetaya.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

public class RecetaHandler implements RequestHandler<SQSEvent, Void> {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final S3Client s3;
    private final String bucket;

    public RecetaHandler() {
        this(S3Client.create(), System.getenv("BUCKET"));
    }

    RecetaHandler(S3Client s3, String bucket) {
        this.s3 = s3;
        this.bucket = bucket;
    }

    @Override
    public Void handleRequest(SQSEvent evento, Context context) {
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalStateException("BUCKET no configurado");
        }

        for (SQSEvent.SQSMessage mensaje : evento.getRecords()) {
            JsonNode datos = validarEvento(mensaje.getBody());
            String clave = "recetas/" + datos.get("recetaId").longValue() + ".json";

            s3.putObject(solicitud -> solicitud.bucket(bucket)
                    .key(clave)
                    .contentType("application/json"),
                    RequestBody.fromString(datos.toString()));

            context.getLogger().log("Mensaje " + mensaje.getMessageId()
                    + " procesado: " + clave + "\n");
        }

        return null;
    }

    static JsonNode validarEvento(String contenido) {
        try {
            JsonNode datos = MAPPER.readTree(contenido);
            if (datos == null || !"RECETA_EMITIDA".equals(datos.path("tipo").asText())
                    || !datos.path("recetaId").isIntegralNumber()
                    || !datos.path("recetaId").canConvertToLong()
                    || datos.path("recetaId").longValue() <= 0) {
                throw new IllegalArgumentException("Evento inválido");
            }
            return datos;
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON inválido", e);
        }
    }
}
