package model;

/** Guardiões adicionais com atributos próprios e combate temporal em MundoAcao. */
public final class GuardiaoSelo extends Monstro {
    public GuardiaoSelo(String nome, int vida, int defesa, int ataque, int xp) {
        super(nome, vida, vida, defesa, ataque, "Guardião", xp);
    }

    @Override public void atacar(Personagem alvo) { alvo.receberDano(ataque); }
    @Override public void habilidadeEspecial(Personagem alvo) { alvo.receberDano(ataque + 10); }
}
