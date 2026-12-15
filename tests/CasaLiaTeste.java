import controller.GerenciadorJogo;
import controller.MundoAcao;
import model.*;
import persistence.GerenciadorSave;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class CasaLiaTeste {
    private static final double PASSO=1.0/120;

    public static void main(String[] args) throws Exception {
        testar(GerenciadorJogo.Classe.GUERREIRO);
        testar(GerenciadorJogo.Classe.MAGO);
        System.out.println("OK: casa, colisões, cama, três receitas, inventário e save para ambas as classes.");
    }

    private static void testar(GerenciadorJogo.Classe classe) throws Exception {
        Path diretorio=Files.createTempDirectory("casa-lia-teste-");
        Path save=diretorio.resolve("slot.properties");
        try {
            GerenciadorJogo jogo=new GerenciadorJogo();
            jogo.iniciarJornada(classe,"Teste da casa");
            Properties dados=jogo.getMundoAcao().dadosSave();
            dados.setProperty("xp","37");
            dados.setProperty("fatos","missaoTomas");
            MundoAcao mundo=MundoAcao.carregar(jogo,dados);
            mundo.definirArquivoSave(save);
            manterDirecao(mundo,true,62);
            conferir("portaLia".equals(mundo.pontoProximo().id()),"porta externa alcançada a pé");
            interagir(mundo);
            conferir(!mundo.naCasaLia() && mundo.getAcaoResidencia()!=null,"fade antes da troca");
            concluirComRepeticoes(mundo);
            conferir(mundo.naCasaLia() && mundo.getCorpo().base()==500 && mundo.getInimigos().isEmpty(),"entrada aterrada no interior");
            Arma arma=mundo.getBolsa().getArmaEquipada();

            manterDirecao(mundo,false,110);
            conferir(mundo.getCorpo().x==20,"parede da entrada");
            andarAte(mundo,192);
            sentar(mundo);
            cancelarDescanso(mundo);
            conferir(mundo.getAcaoResidencia()==null,"cancelamento do descanso");
            Personagem heroi=mundo.getHeroi();
            heroi.receberDano(56);
            int furia=heroi instanceof Guerreiro guerreiro?guerreiro.getFuria():0;
            if (heroi instanceof Mago mago) mago.restaurarMana(8);
            mundo.getComandos().correr=true;
            manterDirecao(mundo,true,10);
            mundo.getComandos().correr=false;
            sentar(mundo);
            mundo.escolher(1);
            conferir(heroi.getVida()<heroi.getVidaTotal(),"recuperação aguarda a animação");
            concluirComRepeticoes(mundo);
            conferir(heroi.getVida()==heroi.getVidaTotal() && mundo.getEnergia()==100,"descanso muda os atributos");
            if (heroi instanceof Mago mago) conferir(mago.getMana()==mago.getManaTotal(),"mana após descanso");
            if (heroi instanceof Guerreiro guerreiro) conferir(guerreiro.getFuria()==furia,"fúria segue a regra da fogueira");
            conferir(mundo.getBolsa().getArmaEquipada()==arma && jogo.getXp()==37
                    && mundo.getFatos().contains("missaoTomas"),"cama preserva arma, XP e missão");
            conferir("5".equals(GerenciadorSave.ler(save).getProperty("checkpoint")),"checkpoint interno persistido");
            sentar(mundo);
            mundo.escolher(1);
            concluirComRepeticoes(mundo);
            conferir(heroi.getVida()==heroi.getVidaTotal(),"segundo descanso com vida cheia");

            andarAte(mundo,305);
            interagir(mundo);
            conferir(mundo.getDialogo().equals("notasLia"),"caderno interativo");
            mundo.fecharInteracaoResidencia();
            andarAte(mundo,482);
            interagir(mundo);
            mundo.prepararRefeicao(Alimento.Receita.SOPA,false);
            conferir(mundo.getAcaoResidencia()==null && mundo.getMensagem().contains("ingredientes"),"preparo sem estoque");
            mundo.fecharInteracaoResidencia();
            andarAte(mundo,395);
            interagir(mundo);
            interagir(mundo);
            conferir(mundo.getBolsa().quantidade(Ingrediente.Tipo.ERVAS)==2,"despensa concede ingredientes uma única vez");

            andarAte(mundo,482);
            interagir(mundo);
            mundo.prepararRefeicao(Alimento.Receita.SOPA,true);
            conferir(mundo.getAcaoResidencia()==null && mundo.getBolsa().quantidade(Ingrediente.Tipo.ERVAS)==2,"vida cheia não gasta ingredientes");
            mundo.prepararRefeicao(Alimento.Receita.SOPA,false);
            mundo.prepararRefeicao(Alimento.Receita.SOPA,false);
            concluirComRepeticoes(mundo);
            conferir(mundo.getBolsa().quantidade(Ingrediente.Tipo.ERVAS)==1,"uma só unidade de erva consumida");
            int sopa=indice(mundo,Alimento.Receita.SOPA);
            conferir(sopa>=0,"alimento no inventário");
            mundo.usarItem(sopa);
            conferir(mundo.getAcaoResidencia()==null && indice(mundo,Alimento.Receita.SOPA)==sopa,"sopa guardada com vida cheia");
            heroi.receberDano(75);
            int antes=heroi.getVida();
            mundo.usarItem(sopa);
            concluirComRepeticoes(mundo);
            conferir(heroi.getVida()==antes+Math.round(heroi.getVidaTotal()*.25) && indice(mundo,Alimento.Receita.SOPA)<0,"sopa consumida cura 25%");

            interagir(mundo);
            mundo.prepararRefeicao(Alimento.Receita.ENSOPADO,true);
            concluirComRepeticoes(mundo);
            conferir(heroi.getVida()==heroi.getVidaTotal() && mundo.getBolsa().quantidade(Ingrediente.Tipo.RAIZES)==1,
                    "ensopado usa dois ingredientes e respeita limite de vida");
            interagir(mundo);
            if (heroi instanceof Mago mago) {
                mago.restaurarMana(47);
                mundo.prepararRefeicao(Alimento.Receita.INFUSAO,true);
                concluirComRepeticoes(mundo);
                conferir(mago.getMana()==60,"infusão respeita limite de mana");
                interagir(mundo);
            } else {
                mundo.prepararRefeicao(Alimento.Receita.INFUSAO,true);
                conferir(mundo.getAcaoResidencia()==null && mundo.getBolsa().quantidade(Ingrediente.Tipo.MENTA)==2,
                        "infusão sem efeito preserva a menta do Guerreiro");
            }
            mundo.prepararRefeicao(Alimento.Receita.INFUSAO,false);
            concluirComRepeticoes(mundo);
            GerenciadorSave.ler(save);
            manterDirecao(mundo,true,115);
            conferir(mundo.getCorpo().x==534 && mundo.getCorpo().base()==500,"bancada sólida termina a faixa de circulação");

            andarAte(mundo,55);
            interagir(mundo);
            concluirComRepeticoes(mundo);
            conferir(mundo.getMapa().id()==0 && Math.abs(mundo.getCorpo().centroX()-RegiaoEldoria.PORTA_LIA)<32
                && mundo.getCorpo().base()==500,"retorno à mesma porta no piso da vila");
            MundoAcao recarregado=MundoAcao.carregar(jogo,GerenciadorSave.ler(save));
            recarregado.definirArquivoSave(save);
            conferir(recarregado.getMapa().id()==0 && indice(recarregado,Alimento.Receita.INFUSAO)>=0
                    && recarregado.getBolsa().getArmaEquipada().getNome().equals(arma.getNome()),"save mantém exterior, comida e equipamento");
            interagir(recarregado);
            concluirComRepeticoes(recarregado);
            andarAte(recarregado,395);
            interagir(recarregado);
            conferir(recarregado.getBolsa().quantidade(Ingrediente.Tipo.ERVAS)==0,"despensa persiste entre visitas e saves");
            recarregado.getHeroi().receberDano(999);
            recarregado.respawn();
            conferir(recarregado.naCasaLia() && recarregado.getCorpo().centroX()==192,"respawn no checkpoint da cama");
            MundoAcao interior=MundoAcao.carregar(jogo,GerenciadorSave.ler(save));
            conferir(interior.naCasaLia() && interior.getCorpo().base()==500,"reabertura do save no interior");
        } finally {
            Files.deleteIfExists(save.resolveSibling("slot.properties.bak"));
            Files.deleteIfExists(save);
            Files.deleteIfExists(diretorio);
        }
    }

    private static int indice(MundoAcao mundo,Alimento.Receita receita) {
        var itens=mundo.getBolsa().listarItens();
        for (int i=0;i<itens.size();i++) if (itens.get(i) instanceof Alimento a && a.receita()==receita) return i;
        return -1;
    }

    private static void andarAte(MundoAcao mundo,int centro) {
        boolean direita=mundo.getCorpo().centroX()<centro;
        var corpo=mundo.getCorpo();
        int limite=400;
        while (limite-->0 && Math.abs(corpo.centroX()-centro)>6)
            manterDirecao(mundo,direita,1);
        for (int i=0;i<18;i++) mundo.atualizar(PASSO);
        conferir(Math.abs(corpo.centroX()-centro)<18,"locomoção até " + centro);
    }

    private static void manterDirecao(MundoAcao mundo,boolean direita,int quadros) {
        var comandos=mundo.getComandos();
        comandos.direita=direita;comandos.esquerda=!direita;
        for (int i=0;i<quadros;i++) mundo.atualizar(PASSO);
        comandos.direita=comandos.esquerda=false;
    }

    private static void concluirComRepeticoes(MundoAcao mundo) {
        int limite=360;
        while (mundo.getAcaoResidencia()!=null && limite-->0) interagir(mundo);
        conferir(mundo.getAcaoResidencia()==null && mundo.getDialogo().isEmpty(),"ação única mesmo com E repetido");
    }

    private static void sentar(MundoAcao mundo) {
        interagir(mundo);
        int limite=150;
        while (mundo.getAcaoResidencia()!=null && limite-->0) {
            mundo.getComandos().ataque=true;
            mundo.getComandos().esquiva=true;
            mundo.getComandos().direita=true;
            interagir(mundo);
        }
        mundo.getComandos().direita=false;
        conferir(mundo.getDialogo().equals("camaLia") && mundo.poseCama()==1
                && Math.abs(mundo.getCorpo().centroX()-RegiaoEldoria.CAMA_LIA)<.02
                && mundo.getCorpo().base()==500 && mundo.getAtaqueTempo()<0, "menu abre sentado após alinhamento");
    }

    private static void cancelarDescanso(MundoAcao mundo) {
        int vida=mundo.getHeroi().getVida();
        mundo.escolher(2);
        conferir(mundo.getAcaoResidencia()==MundoAcao.AcaoResidencia.LEVANTAR,"cancelamento anima a saída");
        concluirComRepeticoes(mundo);
        conferir(mundo.poseCama()==0 && mundo.getHeroi().getVida()==vida,"cancelamento mantém atributos");
    }

    private static void interagir(MundoAcao mundo) {
        mundo.getComandos().interagir=true;
        mundo.atualizar(PASSO);
    }

    private static void conferir(boolean valor,String descricao) {
        if (!valor) throw new AssertionError(descricao);
    }
}

