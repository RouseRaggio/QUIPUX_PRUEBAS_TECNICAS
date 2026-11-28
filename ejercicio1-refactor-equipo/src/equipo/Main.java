package equipo;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        Equipo equipo = new Equipo("Equipo A", 5,
            List.of(new Jugador("Juan", Posicion.DELANTERO),
                    new Jugador("Pedro", Posicion.PORTERO),
                    new Jugador("Luis", Posicion.DEFENSA)),
            List.of(new Jugador("Mario", Posicion.MEDIOCAMPO),
                    new Jugador("Ana", Posicion.DELANTERO)));

        new ReporteEquipo().generar(equipo).forEach(System.out::println);
    }
}
