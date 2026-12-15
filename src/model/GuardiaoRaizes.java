package model;

/** Novo monstro especializado; mantem o contrato polimorfico usado pelos colegas. */
public final class GuardiaoRaizes extends Monstro {
    public GuardiaoRaizes() { super("Grom, o Guardiao das Raizes",4000,4000,9,23,"Guardiao",140); }
    /** Usado apenas pela instancia isolada do laboratorio; nao faz parte do formato de save. */
    public void restaurarCombate(){vida=vidaTotal;}
    @Override public void atacar(Personagem alvo) { alvo.receberDano(ataque); }
    @Override public void habilidadeEspecial(Personagem alvo) { alvo.receberDano(ataque + 10); }
}
