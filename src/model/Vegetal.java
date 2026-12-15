package model;

/** Especies vegetais integradas ao contrato original de combate. */
public final class Vegetal extends Monstro {
    public Vegetal(String e) {
        super(nome(e), vida(e), vida(e), e.equals("escudo")?8:5,
                e.equals("escudo")?14:8, "Vegetal corrompido", e.equals("soldado")?20:35);
    }
    private static int vida(String e) { return switch(e) {
        case "escudo" -> 85; case "xama" -> 60; case "flor", "veloz" -> 32; default -> 40;
    }; }
    private static String nome(String e) { return switch(e) {
        case "arqueiro" -> "Arqueiro Espinhoso"; case "escudo" -> "Guardiao de Casca";
        case "veloz" -> "Predador dos Cipos"; case "flor" -> "Flor Sombria";
        case "xama" -> "Xama da Floresta Corrompida"; default -> "Soldado das Raizes";
    }; }
    @Override public void atacar(Personagem alvo) { alvo.receberDano(ataque); }
    @Override public void habilidadeEspecial(Personagem alvo) { alvo.receberDano(ataque+4); }
}
