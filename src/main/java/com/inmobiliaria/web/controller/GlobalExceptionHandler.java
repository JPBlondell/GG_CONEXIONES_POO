package com.inmobiliaria.web.controller;

import com.inmobiliaria.excepcion.AlmacenamientoException;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.excepcion.PersistenciaException;
import com.inmobiliaria.web.dto.WebDtos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/** Traduce excepciones del dominio y de Spring a respuestas JSON limpias sin filtrar stack traces. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<WebDtos.ErrorResponse> handleNegocio(NegocioException ex) {
        String msg = ex.getMessage() == null ? "Operacion no permitida." : ex.getMessage();
        HttpStatus status = msg.toLowerCase().contains("autorizacion")
                ? HttpStatus.FORBIDDEN
                : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(new WebDtos.ErrorResponse(msg, null));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<WebDtos.ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new WebDtos.ErrorResponse(ex.getMessage(), null));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<WebDtos.ErrorResponse> handleMaxUpload(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(new WebDtos.ErrorResponse("El archivo PDF supera el tamano maximo permitido (25 MB).", null));
    }

    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        MissingServletRequestParameterException.class,
        MissingServletRequestPartException.class
    })
    public ResponseEntity<WebDtos.ErrorResponse> handleBadRequest(Exception ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new WebDtos.ErrorResponse("Solicitud invalida o incompleta.", ex.getMessage()));
    }

    @ExceptionHandler({PersistenciaException.class, AlmacenamientoException.class})
    public ResponseEntity<WebDtos.ErrorResponse> handleInfra(RuntimeException ex) {
        LOG.error("Error de infraestructura: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new WebDtos.ErrorResponse("Error interno al procesar la operacion.", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<WebDtos.ErrorResponse> handleUnexpected(Exception ex) {
        LOG.error("Error inesperado en API REST", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new WebDtos.ErrorResponse("Ocurrio un error inesperado en el servidor.", null));
    }
}
