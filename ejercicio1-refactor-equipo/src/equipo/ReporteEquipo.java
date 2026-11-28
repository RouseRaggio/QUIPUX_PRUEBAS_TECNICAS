package equipo;

import java.util.ArrayList;
import java.util.List;

public class ReporteEquipo {
    public List<String> generar(Equipo equipo) {
        List<String> lineas = new ArrayList<>();
        lineas.add(equipo.getNombre() + " - Titulos: " + equipo.getTitulos()
            + " - Total jugadores: " + equipo.totalJugadores());
        agregarJugadores(lineas, "Titular", equipo.getTitulares());
        agregarJugadores(lineas, "Suplente", equipo.getSuplentes());
        return lineas;
    }

    private void agregarJugadores(List<String> lineas, String rol, List<Jugador> jugadores) {
        for (Jugador j : jugadores) {
            lineas.add(rol + ": " + j.nombre() + " (" + j.posicion().etiqueta() + ")");
        }
    }
}
