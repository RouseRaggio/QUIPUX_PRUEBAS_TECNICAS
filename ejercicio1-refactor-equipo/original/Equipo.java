import java.util.*;

public class Equipo {
    public static void main(String[] args) {
        String nombre = "Equipo A";
        String estadio = "Estadio Central";
        int titulos = 5;
        String[] titulares = {"Juan-Delantero", "Pedro-Portero", "Luis-Defensa"};
        String[] suplentes = {"Mario-Mediocampo", "Ana-Delantero"};

        // Reporte básico
        System.out.println(nombre + " - Titulos: " + titulos +
            " - Total jugadores: " + (titulares.length + suplentes.length));

        // Reporte detallado
        for (int i = 0; i < titulares.length; i++) {
            String[] p = titulares[i].split("-");
            System.out.println("Titular: " + p[0] + " (" + p[1] + ")");
        }
        for (int i = 0; i < suplentes.length; i++) {
            String[] p = suplentes[i].split("-");
            System.out.println("Suplente: " + p[0] + " (" + p[1] + ")");
        }
    }
}
