package com.inmobiliaria.web.config;

import com.inmobiliaria.dao.AsesorDao;
import com.inmobiliaria.dao.DocumentoDao;
import com.inmobiliaria.dao.PersonaDao;
import com.inmobiliaria.dao.PropiedadDao;
import com.inmobiliaria.dao.Transaccion;
import com.inmobiliaria.dao.jdbc.AsesorDaoJdbc;
import com.inmobiliaria.dao.jdbc.ConexionJdbc;
import com.inmobiliaria.dao.jdbc.DocumentoDaoJdbc;
import com.inmobiliaria.dao.jdbc.PersonaDaoJdbc;
import com.inmobiliaria.dao.jdbc.PropiedadDaoJdbc;
import com.inmobiliaria.service.AsociacionService;
import com.inmobiliaria.service.ContextoAsesor;
import com.inmobiliaria.service.ExpedienteEvaluador;
import com.inmobiliaria.service.ExpedienteService;
import com.inmobiliaria.service.NotificadorCorreo;
import com.inmobiliaria.service.PropiedadService;
import com.inmobiliaria.service.PropietarioService;
import com.inmobiliaria.service.SesionAsesor;
import com.inmobiliaria.storage.AlmacenamientoDocumentos;
import com.inmobiliaria.storage.AlmacenamientoLocal;
import com.inmobiliaria.storage.AlmacenamientoSupabase;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.web.security.JwtService;
import com.inmobiliaria.web.security.SesionWebAsesor;
import com.inmobiliaria.web.service.AuthWebService;
import com.inmobiliaria.web.service.NotificadorSmtp;
import com.inmobiliaria.web.service.NotificadorWebhook;
import java.nio.file.Paths;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

/**
 * Raiz de composicion web: conecta los servicios de negocio y DAOs JDBC existentes sobre el
 * pool HikariCP de Spring Boot y la sesion stateless por peticion ({@link SesionWebAsesor}).
 */
@Configuration
public class AppBeansConfig {

    private static final Logger LOG = LoggerFactory.getLogger(AppBeansConfig.class);

    @Bean
    public ConexionJdbc conexionJdbc(DataSource dataSource) {
        return new ConexionJdbc(dataSource);
    }

    @Bean
    public AlmacenamientoDocumentos almacenamientoDocumentos(
            @Value("${inmobiliaria.storage.type:local}") String storageType,
            @Value("${inmobiliaria.storage.root:./storage/documentos_pdf}") String storageRoot,
            @Value("${inmobiliaria.storage.max-bytes:26214400}") long maxBytes,
            @Value("${inmobiliaria.storage.supabase.url:}") String supabaseUrl,
            @Value("${inmobiliaria.storage.supabase.service-key:}") String supabaseServiceKey,
            @Value("${inmobiliaria.storage.supabase.bucket:documentos-pdf}") String supabaseBucket) {
        String tipo = storageType == null ? "local" : storageType.trim().toLowerCase();
        if ("supabase".equals(tipo)) {
            LOG.info("Almacenamiento de PDFs activo: SUPABASE STORAGE (bucket: {})", supabaseBucket);
            return new AlmacenamientoSupabase(supabaseUrl, supabaseServiceKey, supabaseBucket, maxBytes);
        }
        LOG.info("Almacenamiento de PDFs activo: LOCAL ({})", storageRoot);
        return new AlmacenamientoLocal(Paths.get(storageRoot), maxBytes);
    }

    @Bean
    public DocumentoDao documentoDao(ConexionJdbc db) {
        return new DocumentoDaoJdbc(db);
    }

    @Bean
    public PersonaDao personaDao(ConexionJdbc db, DocumentoDao documentoDao) {
        return new PersonaDaoJdbc(db, documentoDao);
    }

    @Bean
    public PropiedadDao propiedadDao(ConexionJdbc db, DocumentoDao documentoDao) {
        return new PropiedadDaoJdbc(db, documentoDao);
    }

    @Bean
    public AsesorDao asesorDao(ConexionJdbc db) {
        return new AsesorDaoJdbc(db);
    }

    @Bean
    public ContextoAsesor contextoAsesor(PropiedadDao propiedadDao, PersonaDao personaDao) {
        return new ContextoAsesor(propiedadDao, personaDao);
    }

    @Bean
    public ExpedienteEvaluador expedienteEvaluador(PropiedadDao propiedadDao) {
        return new ExpedienteEvaluador(propiedadDao);
    }

    @Bean
    public SesionWebAsesor sesionWebAsesor() {
        return new SesionWebAsesor();
    }

    @Bean
    public NotificadorCorreo notificadorCorreo(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            ObjectMapper objectMapper,
            @Value("${inmobiliaria.mail.provider:smtp}") String mailProvider,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${inmobiliaria.mail.from:no-reply@ggconexiones.com}") String fromAddress,
            @Value("${inmobiliaria.mail.webhook.url:}") String webhookUrl,
            @Value("${inmobiliaria.mail.webhook.secret:}") String webhookSecret) {
        String proveedor = mailProvider == null ? "smtp" : mailProvider.trim().toLowerCase();
        if ("webhook".equals(proveedor)) {
            LOG.info("Notificador de correo activo: WEBHOOK HTTPS");
            return new NotificadorWebhook(webhookUrl, webhookSecret, objectMapper);
        }
        LOG.info("Notificador de correo activo: SMTP");
        return new NotificadorSmtp(mailSenderProvider, mailHost, fromAddress);
    }

    @Bean
    public AuthWebService authWebService(
            AsesorDao asesorDao,
            NotificadorCorreo notificadorCorreo,
            Transaccion transaccion,
            JwtService jwtService,
            SesionWebAsesor sesionWebAsesor) {
        return new AuthWebService(asesorDao, notificadorCorreo, transaccion, jwtService, sesionWebAsesor);
    }

    @Bean
    public PropiedadService propiedadService(
            SesionAsesor sesion,
            PropiedadDao propiedadDao,
            DocumentoDao documentoDao,
            AlmacenamientoDocumentos almacenamiento,
            Transaccion tx) {
        return new PropiedadService(sesion, propiedadDao, documentoDao, almacenamiento, tx);
    }

    @Bean
    public PropietarioService propietarioService(
            SesionAsesor sesion,
            PersonaDao personaDao,
            DocumentoDao documentoDao,
            AlmacenamientoDocumentos almacenamiento,
            Transaccion tx) {
        return new PropietarioService(sesion, personaDao, documentoDao, almacenamiento, tx);
    }

    @Bean
    public AsociacionService asociacionService(
            SesionAsesor sesion,
            PersonaDao personaDao,
            PropietarioService propietarioService,
            ExpedienteEvaluador evaluador,
            Transaccion tx) {
        return new AsociacionService(sesion, personaDao, propietarioService, evaluador, tx);
    }

    @Bean
    public ExpedienteService expedienteService(
            SesionAsesor sesion,
            DocumentoDao documentoDao,
            PersonaDao personaDao,
            AlmacenamientoDocumentos almacenamiento,
            ExpedienteEvaluador evaluador,
            Transaccion tx) {
        return new ExpedienteService(sesion, documentoDao, personaDao, almacenamiento, evaluador, tx);
    }
}
