package model;

/** Novo monstro especializado; mantem o contrato polimorfico usado pelos colegas. */
public final class GuardiaoRaizes extends Monstro {
    public GuardiaoRaizes() { super("Grom, o Guardiao das Raizes",480,480,9,23,"Guardiao",140); }
    @Override public void atacar(Personagem alvo) { alvo.receberDano(ataque); }
    @Override public void habilidadeEspecial(Personagem alvo) { alvo.receberDano(ataque + 10); }
}
