package com.prueba.playlist.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.prueba.playlist.domain.Cancion;
import com.prueba.playlist.domain.ListaReproduccion;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

/**
 * S5 (T5b), H4: persistencia real contra H2 (DECISIONES.md §4): cascada, orden (@OrderColumn), orphanRemoval,
 * borrado en cascada y UNIQUE del nombre. Cada test corre en su propia transaccion (revertida al final).
 * Se usa em.clear() para obligar a releer de la base y no del contexto de persistencia.
 */
@DataJpaTest
@ActiveProfiles("test")
class ListaReproduccionRepositoryTest {

    @Autowired
    private ListaReproduccionRepository repositorio;

    @PersistenceContext
    private EntityManager em;

    private static Cancion cancion(String titulo) {
        return new Cancion(titulo, "artista " + titulo, "album " + titulo, "2000", "genero " + titulo);
    }

    private void guardar(String nombre, String... titulos) {
        List<Cancion> canciones = new ArrayList<>();
        for (String t : titulos) {
            canciones.add(cancion(t));
        }
        repositorio.saveAndFlush(new ListaReproduccion(nombre, "desc", canciones));
        em.clear();
    }

    private long contarCanciones() {
        return em.createQuery("select count(c) from Cancion c", Long.class).getSingleResult();
    }

    @Test
    void guardarLaListaGuardaSusCancionesEnCascadaConTodosLosCampos() {
        guardar("lista cascada", "uno", "dos", "tres");

        ListaReproduccion leida = repositorio.findByNombre("lista cascada").orElseThrow();

        assertThat(contarCanciones()).isEqualTo(3);
        assertThat(leida.getCanciones()).hasSize(3);
        Cancion primera = leida.getCanciones().get(0);
        assertThat(primera.getId()).isNotNull();
        assertThat(primera.getTitulo()).isEqualTo("uno");
        assertThat(primera.getArtista()).isEqualTo("artista uno");
        assertThat(primera.getAlbum()).isEqualTo("album uno");
        assertThat(primera.getAnno()).isEqualTo("2000");
        assertThat(primera.getGenero()).isEqualTo("genero uno");
    }

    @Test
    void elOrdenDeLasCancionesSeConservaYSeGuardaEnLaColumnaPosicion() {
        // Orden deliberadamente no alfabetico para que ningun orden "natural" lo explique por casualidad.
        guardar("lista orden", "zeta", "alfa", "mu");

        ListaReproduccion leida = repositorio.findByNombre("lista orden").orElseThrow();
        assertThat(leida.getCanciones()).extracting(Cancion::getTitulo).containsExactly("zeta", "alfa", "mu");

        @SuppressWarnings("unchecked")
        List<Object[]> filas = em.createNativeQuery(
                "select titulo, posicion from cancion order by posicion").getResultList();
        assertThat(filas).extracting(f -> f[0] + ":" + f[1]).containsExactly("zeta:0", "alfa:1", "mu:2");
    }

    @Test
    void insertarAlPrincipioCambiaElOrdenPersistido() {
        guardar("lista reordenada", "b", "c");

        ListaReproduccion gestionada = repositorio.findByNombre("lista reordenada").orElseThrow();
        gestionada.getCanciones().add(0, cancion("a"));
        repositorio.saveAndFlush(gestionada);
        em.clear();

        assertThat(repositorio.findByNombre("lista reordenada").orElseThrow().getCanciones())
                .extracting(Cancion::getTitulo).containsExactly("a", "b", "c");
    }

    @Test
    void quitarUnaCancionDeLaListaLaBorraDeLaBaseYReindexaLasPosiciones() {
        guardar("lista huerfana", "p", "q", "r");
        assertThat(contarCanciones()).isEqualTo(3);

        ListaReproduccion gestionada = repositorio.findByNombre("lista huerfana").orElseThrow();
        gestionada.getCanciones().remove(1);
        repositorio.saveAndFlush(gestionada);
        em.clear();

        assertThat(contarCanciones()).isEqualTo(2);
        assertThat(repositorio.findByNombre("lista huerfana").orElseThrow().getCanciones())
                .extracting(Cancion::getTitulo).containsExactly("p", "r");
    }

    @Test
    void borrarLaListaBorraSusCancionesEnCascada() {
        guardar("lista a borrar", "x", "y");
        guardar("lista que se queda", "z");
        assertThat(contarCanciones()).isEqualTo(3);

        repositorio.delete(repositorio.findByNombre("lista a borrar").orElseThrow());
        repositorio.flush();
        em.clear();

        assertThat(repositorio.findByNombre("lista a borrar")).isEmpty();
        assertThat(contarCanciones()).isEqualTo(1);
        assertThat(repositorio.findByNombre("lista que se queda").orElseThrow().getCanciones())
                .extracting(Cancion::getTitulo).containsExactly("z");
    }

    @Test
    void dosListasConElMismoNombreViolanLaRestriccionUniqueNombrada() {
        guardar("lista unica");

        assertThatThrownBy(() -> repositorio.saveAndFlush(new ListaReproduccion("lista unica", null, List.of())))
                .isInstanceOf(DataIntegrityViolationException.class)
                .satisfies(e -> {
                    StringBuilder mensajes = new StringBuilder();
                    for (Throwable t = e; t != null; t = t.getCause()) {
                        mensajes.append(t.getMessage()).append('\n');
                    }
                    assertThat(mensajes.toString().toLowerCase(Locale.ROOT)).contains(ListaReproduccion.UK_NOMBRE);
                });
    }

    @Test
    void nombresQueSoloDifierenEnMayusculasSonDistintos() {
        guardar("Lista Mayus");
        guardar("lista mayus");

        assertThat(repositorio.existsByNombre("Lista Mayus")).isTrue();
        assertThat(repositorio.existsByNombre("lista mayus")).isTrue();
        assertThat(repositorio.existsByNombre("LISTA MAYUS")).isFalse();
        assertThat(repositorio.findAll()).hasSize(2);
    }
}
