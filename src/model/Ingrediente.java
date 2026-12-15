package model;

public final class Ingrediente extends Item {
    public enum Tipo {
        ERVAS("Ervas de Eldoria"),
        RAIZES("Raízes de inverno"),
        MENTA("Menta-prateada");

        private final String nome;

        Tipo(String nome) { this.nome = nome; }
        public String nome() { return nome; }
    }

    private final Tipo tipo;

    public Ingrediente(Tipo tipo) {
        super(tipo.nome(), "Ingrediente da despensa de Lia");
        this.tipo = tipo;
    }

    public Tipo tipo() { return tipo; }
}
