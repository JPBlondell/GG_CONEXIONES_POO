package com.inmobiliaria.web.security;

import com.inmobiliaria.dao.AsesorDao;
import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.service.ContextoAsesor;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Filtro stateless que valida el header Authorization: Bearer <JWT>, reconstruye el contexto del
 * asesor desde PostgreSQL en cada peticion y garantiza la limpieza del ThreadLocal en finally.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(JwtAuthFilter.class);
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final AsesorDao asesorDao;
    private final ContextoAsesor contextoAsesor;
    private final SesionWebAsesor sesionWebAsesor;

    public JwtAuthFilter(
            JwtService jwtService,
            AsesorDao asesorDao,
            ContextoAsesor contextoAsesor,
            SesionWebAsesor sesionWebAsesor) {
        this.jwtService = jwtService;
        this.asesorDao = asesorDao;
        this.contextoAsesor = contextoAsesor;
        this.sesionWebAsesor = sesionWebAsesor;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        try {
            String header = request.getHeader("Authorization");
            if (header != null && header.startsWith(BEARER_PREFIX)) {
                String token = header.substring(BEARER_PREFIX.length()).trim();
                Optional<String> idAsesorOpt = jwtService.validarYObtenerIdAsesor(token);
                if (idAsesorOpt.isPresent()) {
                    autenticarAsesor(idAsesorOpt.get());
                }
            }
            filterChain.doFilter(request, response);
        } finally {
            sesionWebAsesor.limpiar();
            SecurityContextHolder.clearContext();
        }
    }

    private void autenticarAsesor(String idAsesor) {
        try {
            Optional<Asesor> asesorOpt = asesorDao.buscarPorId(idAsesor);
            if (asesorOpt.isEmpty()) {
                return;
            }
            Asesor asesor = asesorOpt.get();
            asesor.activarSesion();
            contextoAsesor.cargar(asesor);
            sesionWebAsesor.establecer(asesor);

            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    asesor.getIdAsesor(),
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_ASESOR")));
            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (RuntimeException e) {
            LOG.warn("Error cargando contexto de asesor autenticado {}: {}", idAsesor, e.getMessage());
            sesionWebAsesor.limpiar();
            SecurityContextHolder.clearContext();
        }
    }
}
