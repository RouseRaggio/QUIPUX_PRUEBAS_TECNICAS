package equipo;

public enum Posicion {
    PORTERO("Portero"),
    DEFENSA("Defensa"),
    MEDIOCAMPO("Mediocampo"),
    DELANTERO("Delantero");

    private final String etiqueta;

    Posicion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String etiqueta() {
        return etiqueta;
    }
}
