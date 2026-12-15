import exception.ItemNaoEncontradoException;
import model.Arma;
import model.Inventario;
import model.Item;
import model.Personagem;
import model.Pocao;

/** Testes isolados, sem dependências externas e sem executar Main.java. */
public class ItensInventarioTeste {
    private static int verificacoes;

    private static class PersonagemTeste extends Personagem {
        PersonagemTeste(int vida) {
            super("Herói", vida, 100, 5, 10);
        }

        public void atacar(Personagem inimigo) { }
        public void habilidadeEspecial(Personagem inimigo) { }
    }

    private interface Acao {
        void executar() throws Exception;
    }

    private static void conferir(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new AssertionError(mensagem);
        }
        verificacoes++;
    }

    private static void esperar(Class<? extends Exception> tipo, Acao acao) throws Exception {
        try {
            acao.executar();
        } catch (Exception e) {
            if (!tipo.isInstance(e)) {
                throw e;
            }
            verificacoes++;
            return;
        }
        throw new AssertionError("Esperava " + tipo.getSimpleName());
    }

    public static void main(String[] args) throws Exception {
        Pocao pocao = new Pocao("Poção", "Cura", 30);
        conferir(pocao.getNome().equals("Poção") && pocao.getDescricao().equals("Cura")
                && pocao.getQuantidadeCura() == 30, "Dados da poção");
        esperar(IllegalArgumentException.class, () -> new Pocao("P", "", 0));
        esperar(IllegalArgumentException.class, () -> new Pocao("P", "", -1));
        esperar(IllegalArgumentException.class, () -> new Pocao(" ", "", 10));
        esperar(IllegalArgumentException.class, () -> new Pocao(null, "", 10));
        esperar(IllegalArgumentException.class, () -> new Pocao("P", null, 10));
        esperar(IllegalArgumentException.class, () -> pocao.usar(null));
        esperar(IllegalArgumentException.class, () -> new Inventario(null));

        PersonagemTeste heroi = new PersonagemTeste(50);
        Inventario inventario = new Inventario(heroi);
        esperar(IllegalArgumentException.class, () -> inventario.adicionarItem(null));
        inventario.adicionarItem(pocao);
        conferir(inventario.buscarItem("poção") == pocao, "Busca ignora maiúsculas");
        esperar(IllegalArgumentException.class, () -> inventario.adicionarItem(pocao));
        esperar(UnsupportedOperationException.class, () -> inventario.listarItens().clear());
        java.util.List<Item> copia = inventario.listarItens();
        inventario.usarItem("Poção");
        conferir(heroi.getVida() == 80, "Cura aplicada");
        conferir(inventario.listarItens().isEmpty(), "Poção consumida");
        conferir(copia.size() == 1, "Listagem independente");
        esperar(ItemNaoEncontradoException.class, () -> inventario.usarPocao("Poção"));
        esperar(ItemNaoEncontradoException.class, () -> inventario.buscarItem("Ausente"));
        esperar(ItemNaoEncontradoException.class, () -> inventario.removerItem("Ausente"));
        esperar(ItemNaoEncontradoException.class, () -> inventario.usarItem("Ausente"));
        esperar(IllegalArgumentException.class, () -> inventario.buscarItem(null));
        esperar(IllegalArgumentException.class, () -> inventario.buscarItem(" "));

        inventario.adicionarItem(new Pocao("Grande", "", Integer.MAX_VALUE));
        inventario.usarPocao("Grande");
        conferir(heroi.getVida() == 100, "Limite da vida e proteção contra overflow");
        conferir(inventario.listarItens().isEmpty(), "Consumo após cura parcial");
        inventario.adicionarItem(new Pocao("Cheia", "", 10));
        inventario.usarPocao("Cheia");
        conferir(heroi.getVida() == 100 && inventario.listarItens().size() == 1,
                "Vida cheia não consome poção");
        Item removido = inventario.removerItem("Cheia");
        conferir(removido instanceof Pocao && inventario.listarItens().isEmpty(), "Remoção");

        PersonagemTeste morto = new PersonagemTeste(0);
        Inventario inventarioMorto = new Inventario(morto);
        inventarioMorto.adicionarItem(new Pocao("P", "", 10));
        inventarioMorto.usarPocao("P");
        conferir(morto.getVida() == 0 && inventarioMorto.listarItens().size() == 1,
                "Personagem morto não é curado e não consome poção");

        Arma espada = new Arma("Espada", "Aço", 5);
        conferir(espada.getBonusAtaque() == 5 && espada.getNome().equals("Espada"), "Dados da arma");
        esperar(IllegalArgumentException.class, () -> new Arma("A", "", 0));
        esperar(IllegalArgumentException.class, () -> new Arma("A", "", -1));
        conferir(inventario.getAtaqueTotal() == 10, "Ataque sem arma");
        inventario.adicionarItem(espada);
        inventario.usarItem("Espada");
        conferir(inventario.getArmaEquipada() == espada && inventario.getAtaqueTotal() == 15,
                "Equipamento da arma");
        inventario.equiparArma("Espada");
        conferir(inventario.getAtaqueTotal() == 15 && heroi.getAtaque() == 10,
                "Reequipar não acumula nem altera o ataque base");
        inventario.adicionarItem(new Arma("Machado", "", 8));
        inventario.equiparArma("Machado");
        conferir(inventario.getAtaqueTotal() == 18 && inventario.listarItens().size() == 2,
                "Troca de arma preserva itens");
        inventario.removerItem("Espada");
        conferir(inventario.getAtaqueTotal() == 18, "Remover arma não equipada");
        inventario.removerItem("Machado");
        conferir(inventario.getArmaEquipada() == null && inventario.getAtaqueTotal() == 10,
                "Remover arma equipada desfaz equipamento");
        esperar(ItemNaoEncontradoException.class, () -> inventario.equiparArma("Espada"));
        inventario.adicionarItem(new Pocao("P", "", 1));
        esperar(IllegalArgumentException.class, () -> inventario.equiparArma("P"));
        inventario.adicionarItem(espada);
        esperar(IllegalArgumentException.class, () -> inventario.usarPocao("Espada"));
        inventario.equiparArma("Espada");
        inventario.desequiparArma();
        conferir(inventario.getAtaqueTotal() == 10 && inventario.listarItens().size() == 2,
                "Desequipar preserva arma");

        Inventario repetidos = new Inventario(new PersonagemTeste(10));
        repetidos.adicionarItem(new Pocao("P", "", 10));
        repetidos.adicionarItem(new Pocao("P", "", 10));
        repetidos.usarPocao("P");
        conferir(repetidos.listarItens().size() == 1, "Consome apenas uma unidade com nome repetido");
        repetidos.usarPocao("P");
        conferir(repetidos.listarItens().isEmpty(), "Consome segunda unidade");
        esperar(ItemNaoEncontradoException.class, () -> repetidos.usarPocao("P"));
        System.out.println("OK: " + verificacoes + " verificações passaram.");
    }
}
