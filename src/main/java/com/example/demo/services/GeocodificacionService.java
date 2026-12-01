package com.example.demo.services;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GeocodificacionService {
    private static final long INTERVALO_MINIMO = Duration.ofSeconds(1).toNanos();
    private static final long PAUSA_POR_LIMITE = Duration.ofMinutes(1).toNanos();
    private static final long VIGENCIA_CACHE = Duration.ofDays(1).toNanos();
    private static final int MAXIMO_CACHE = 1000;

    private final RestClient cliente;
    private final Map<String, EntradaCache> cache = new LinkedHashMap<>(16, 0.75f, true);
    private boolean consultaEnCurso;
    private Long ultimaConsulta;
    private long intervalo = INTERVALO_MINIMO;

    public GeocodificacionService(@Value("${geocodificacion.nominatim.url}") String url,
                                  @Value("${geocodificacion.nominatim.user-agent}") String identificador) {
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(3));
        fabrica.setReadTimeout(Duration.ofSeconds(5));
        cliente = RestClient.builder().requestFactory(fabrica).baseUrl(url)
                .defaultHeader(HttpHeaders.USER_AGENT, identificador)
                .defaultHeader(HttpHeaders.ACCEPT_LANGUAGE, "es")
                .build();
    }

    public List<Coincidencia> buscar(String direccion) {
        String consulta = direccion.strip().replaceAll("\\s+", " ");
        String clave = consulta.toLowerCase(Locale.ROOT);
        synchronized (cache) {
            long ahora = System.nanoTime();
            EntradaCache guardada = cache.get(clave);
            if (guardada != null && ahora - guardada.instante() < VIGENCIA_CACHE) {
                return guardada.coincidencias();
            }
            if (consultaEnCurso || (ultimaConsulta != null && ahora - ultimaConsulta < intervalo)) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
            }
            consultaEnCurso = true;
        }

        long pausa = INTERVALO_MINIMO;
        try {
            List<Coincidencia> coincidencias = consultarNominatim(consulta);
            synchronized (cache) {
                cache.put(clave, new EntradaCache(System.nanoTime(), coincidencias));
                if (cache.size() > MAXIMO_CACHE) cache.remove(cache.keySet().iterator().next());
            }
            return coincidencias;
        } catch (HttpClientErrorException.TooManyRequests error) {
            pausa = PAUSA_POR_LIMITE;
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        } catch (RestClientException error) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        } finally {
            synchronized (cache) {
                ultimaConsulta = System.nanoTime();
                intervalo = pausa;
                consultaEnCurso = false;
            }
        }
    }

    private List<Coincidencia> consultarNominatim(String direccion) {
        ResultadoNominatim[] resultados = cliente.get()
                .uri(constructor -> constructor.path("/search")
                        .queryParam("format", "jsonv2")
                        .queryParam("limit", 5)
                        .queryParam("q", "{direccion}")
                        .build(direccion))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(ResultadoNominatim[].class);
        if (resultados == null) throw new RestClientException("Respuesta vacía de Nominatim");
        return Arrays.stream(resultados).map(resultado -> {
            if (resultado == null || resultado.direccion() == null || resultado.direccion().isBlank()
                    || !enRango(resultado.latitud(), 90) || !enRango(resultado.longitud(), 180)) {
                throw new RestClientException("Coincidencia inválida de Nominatim");
            }
            return new Coincidencia(resultado.direccion(), resultado.latitud(), resultado.longitud());
        }).distinct().toList();
    }

    private boolean enRango(BigDecimal valor, int maximo) {
        return valor != null && valor.abs().compareTo(BigDecimal.valueOf(maximo)) <= 0;
    }

    public record Coincidencia(String direccion, BigDecimal latitud, BigDecimal longitud) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ResultadoNominatim(@JsonProperty("display_name") String direccion,
                                     @JsonProperty("lat") BigDecimal latitud,
                                     @JsonProperty("lon") BigDecimal longitud) {}

    private record EntradaCache(long instante, List<Coincidencia> coincidencias) {}
}
