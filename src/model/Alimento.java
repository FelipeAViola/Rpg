package model;

import java.util.List;

public final class Alimento extends Item {
    public enum Receita {
        SOPA("Sopa de ervas", 25, 0, Ingrediente.Tipo.ERVAS),
        ENSOPADO("Ensopado de raízes", 45, 0, Ingrediente.Tipo.ERVAS, Ingrediente.Tipo.RAIZES),
        INFUSAO("Infusão prateada", 0, 30, Ingrediente.Tipo.MENTA);

        private final String nome;
        private final int percentualVida, mana;
        private final List<Ingrediente.Tipo> ingredientes;

        Receita(String nome, int percentualVida, int mana, Ingrediente.Tipo... ingredientes) {
            this.nome = nome;
            this.percentualVida = percentualVida;
            this.mana = mana;
            this.ingredientes = List.of(ingredientes);
        }

        public String nome() { return nome; }
        public List<Ingrediente.Tipo> ingredientes() { return ingredientes; }
        public String beneficio() {
            return mana > 0 ? "+" + mana + " de mana (Mago)" : "+" + percentualVida + "% de vida";
        }

        public String resultado() { return mana > 0 ? "+MANA" : "+VIDA"; }

        public boolean podeConsumir(Personagem heroi) {
            return heroi.personagemVivo() && (mana > 0
                    ? heroi instanceof Mago mago && mago.getMana() < mago.getManaTotal()
                    : heroi.getVida() < heroi.getVidaTotal());
        }

        public boolean recuperar(Personagem heroi) {
            if (!podeConsumir(heroi)) return false;
            if (mana > 0) {
                Mago mago = (Mago) heroi;
                mago.restaurarMana(Math.min(mago.getManaTotal(), mago.getMana() + mana));
            } else {
                heroi.recuperarVida((int)Math.round(heroi.getVidaTotal() * percentualVida / 100.0));
            }
            return true;
        }
    }

    private final Receita receita;

    public Alimento(Receita receita) {
        super(receita.nome(), receita.beneficio());
        this.receita = receita;
    }

    public Receita receita() { return receita; }
}
