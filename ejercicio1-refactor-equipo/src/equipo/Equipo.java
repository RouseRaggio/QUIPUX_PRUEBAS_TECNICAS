package equipo;

import java.util.List;

public class Equipo {
    private final String nombre;
    private final int titulos;
    private final List<Jugador> titulares;
    private final List<Jugador> suplentes;

    public Equipo(String nombre, int titulos, List<Jugador> titulares, List<Jugador> suplentes) {
        this.nombre = nombre;
        this.titulos = titulos;
        this.titulares = titulares;
        this.suplentes = suplentes;
    }

    public String getNombre() { return nombre; }
    public int getTitulos() { return titulos; }
    public List<Jugador> getTitulares() { return titulares; }
    public List<Jugador> getSuplentes() { return suplentes; }

    public int totalJugadores() {
        return titulares.size() + suplentes.size();
    }
}
