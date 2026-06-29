package com.company.prices.infrastructure.api;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class FriendlyErrorController {

  /**
   * Devuelve una pagina HTML amigable para errores en navegador.
   *
   * @param request request HTTP con atributos del error.
   * @return HTML amigable para mostrar el error.
   */
  @RequestMapping(value = "/friendly-error", produces = MediaType.TEXT_HTML_VALUE)
  @ResponseBody
  public String errorPage(HttpServletRequest request) {
    int statusCode = resolveStatusCode(request);
    String message = resolveMessage(statusCode);

    return """
        <!doctype html>
        <html lang=\"es\">
        <head>
          <meta charset=\"UTF-8\" />
          <meta name=\"viewport\" content=\"width=device-width,initial-scale=1\" />
          <title>Error %d</title>
          <style>
            body { font-family: Segoe UI, Tahoma, sans-serif; margin: 0; background: #f4f6fb; color: #1e293b; }
            .wrap { min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 24px; }
            .card { max-width: 680px; width: 100%%; background: #fff; border-radius: 14px; padding: 28px; box-shadow: 0 10px 30px rgba(15,23,42,.10); }
            h1 { margin: 0 0 8px 0; font-size: 30px; }
            p { margin: 0 0 14px 0; line-height: 1.5; }
            .meta { color: #475569; font-size: 14px; }
            a { display: inline-block; margin-top: 10px; color: #0f766e; text-decoration: none; font-weight: 600; }
          </style>
        </head>
        <body>
          <main class=\"wrap\">
            <section class=\"card\">
              <h1>Error %d</h1>
              <p>%s</p>
              <p class=\"meta\">Si estabas probando la API, revisa la ruta y parametros. Para este proyecto usa <strong>/api/prices</strong>.</p>
              <a href=\"/h2-console\">Ir a H2 Console</a>
            </section>
          </main>
        </body>
        </html>
        """
        .formatted(statusCode, statusCode, message);
  }

  private int resolveStatusCode(HttpServletRequest request) {
    Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
    if (status instanceof Integer code) {
      return code;
    }
    return HttpStatus.INTERNAL_SERVER_ERROR.value();
  }

  private String resolveMessage(int statusCode) {
    if (statusCode == HttpStatus.NOT_FOUND.value()) {
      return "No se encontro el recurso solicitado.";
    }
    if (statusCode == HttpStatus.BAD_REQUEST.value()) {
      return "La solicitud es invalida o contiene parametros incorrectos.";
    }
    return "Se ha producido un error inesperado.";
  }
}
