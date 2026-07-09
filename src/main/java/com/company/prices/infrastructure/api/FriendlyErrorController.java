package com.company.prices.infrastructure.api;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FriendlyErrorController {

  private static final String DEFAULT_MESSAGE = "Se ha producido un error inesperado.";

  private static final Map<Integer, String> ERROR_MESSAGES = Map.of(
      HttpStatus.NOT_FOUND.value(), "No se encontro el recurso solicitado.",
      HttpStatus.BAD_REQUEST.value(), "La solicitud es invalida o contiene parametros incorrectos.");

  private final String htmlTemplate;

  public FriendlyErrorController() {
    try {
      this.htmlTemplate = StreamUtils.copyToString(
          new ClassPathResource("templates/error-page.html").getInputStream(),
          StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException("No se pudo cargar la plantilla de error", e);
    }
  }

  @RequestMapping(value = "/friendly-error", produces = MediaType.TEXT_HTML_VALUE)
  public String errorPage(HttpServletRequest request) {
    int statusCode = resolveStatusCode(request);
    String message = ERROR_MESSAGES.getOrDefault(statusCode, DEFAULT_MESSAGE);
    return htmlTemplate
        .replace("{statusCode}", String.valueOf(statusCode))
        .replace("{message}", message);
  }

  private int resolveStatusCode(HttpServletRequest request) {
    Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
    if (status instanceof Integer code) {
      return code;
    }
    return HttpStatus.INTERNAL_SERVER_ERROR.value();
  }
}
