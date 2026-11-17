import controller.*;
import model.*;
import view.util.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;

/** Contratos de integracao da primeira entrega 3.0; nao simula um gamepad. */
public final class MagoVisualTeste {
    private static int total;
    private static void conferir(boolean ok,String mensagem) {
        if(!ok)throw new AssertionError(mensagem);total++;
    }
    private static void simular(MundoAcao m,double segundos) {
        for(int k=0;k<(int)Math.round(segundos*120);k++)m.atualizar(1.0/120);
    }
    private static MundoAcao novo(boolean mago,Path pasta) {
        GerenciadorJogo jogo=new GerenciadorJogo();
        jogo.iniciarJornada(mago?GerenciadorJogo.Classe.MAGO:GerenciadorJogo.Classe.GUERREIRO,"Ensaio 3.0");
        MundoAcao m=jogo.getMundoAcao();m.definirArquivoSave(pasta.resolve("ensaio.properties"));
        m.finalizarIntroducao();simular(m,.3);return m;
    }
    public static void main(String[] args)throws Exception {
        Path pasta=Files.createTempDirectory("ecos-mago-v3-");
        try {
            BufferedImage mago=AssetManager.get("ecos-v2/mago-atlas.png");
            conferir(mago.getColorModel().hasAlpha(),"Atlas do Mago tem alpha real");
            conferir(mago!=AssetManager.get("ecos-v2/guerreiro-atlas.png"),"Classes nao compartilham a mesma imagem");
            conferir(AtlasPersonagem.obter(true)==AtlasPersonagem.obter(true),"Recortes do atlas sao cacheados");
            for(boolean classe:new boolean[]{false,true}) {
                BufferedImage quadro=new BufferedImage(240,240,BufferedImage.TYPE_INT_ARGB);
                Graphics2D g=quadro.createGraphics();
                for(int l=0;l<4;l++)for(int c=0;c<8;c++) {
                    g.setComposite(AlphaComposite.Clear);g.fillRect(0,0,240,240);
                    g.setComposite(AlphaComposite.SrcOver);
                    AtlasPersonagem.obter(classe).desenhar(g,l,c,120,190,1,1,1);
                    int pixels=0;
                    for(int y=0;y<240;y++)for(int x=0;x<240;x++)if((quadro.getRGB(x,y)>>>24)>80)pixels++;
                    conferir(pixels>100,"Celula visivel "+classe+":"+l+","+c);
                }
                g.dispose();
            }
            conferir(AnimadorPersonagem.colunaConjuracao(false,false,.13)==1,"Pose de preparacao precede disparo");
            conferir(AnimadorPersonagem.colunaConjuracao(false,false,.14)==2,"Pose estendida coincide com disparo aos .14s");
            conferir(AnimadorPersonagem.colunaConjuracao(true,false,.14)==5,"Especial usa pose propria");
            conferir(AnimadorPersonagem.colunaConjuracao(false,true,.14)==7,"Conjuracao aerea possui pose propria");
            MundoAcao m=novo(true,pasta);AnimadorPersonagem a=new AnimadorPersonagem();
            m.getComandos().ataque=true;simular(m,.125);
            conferir(m.getProjeteis().isEmpty(),"Preparacao nao cria projetil antecipado");
            simular(m,.025);conferir(m.getProjeteis().size()==1,"Um projetil nasce na liberacao");
            conferir(((Mago)m.getHeroi()).getMana()==60,"Arcano preserva ataque basico sem custo");
            simular(m,.5);m.getComandos().especial=true;simular(m,.15);
            conferir(((Mago)m.getHeroi()).getMana()==30&&m.getElementoAtaque().equals("fogo"),"Fogo custa 30 mana");
            simular(m,.6);m.getComandos().gelo=true;simular(m,.15);
            conferir(((Mago)m.getHeroi()).getMana()==0&&m.getElementoAtaque().equals("gelo"),"Gelo custa 30 mana");
            simular(m,.6);m.getComandos().especial=true;simular(m,.02);
            conferir(m.getAtaqueTempo()<0,"Mana insuficiente nao inicia especial");
            m.getComandos().meditar=true;simular(m,.02);a.atualizar(m,.02);
            conferir(((Mago)m.getHeroi()).getMana()==30&&a.getEstado()==AnimadorPersonagem.Estado.MEDITANDO,"Meditacao recupera mana e ativa estado visual");
            m.getComandos().meditar=true;simular(m,.02);
            conferir(((Mago)m.getHeroi()).getMana()==30,"Cooldown impede repetir meditacao");
            m.getComandos().defender=true;a.atualizar(m,.02);
            conferir(a.getEstado()==AnimadorPersonagem.Estado.DEFENDENDO,"Defesa tem prioridade visual");
            m.getComandos().defender=false;simular(m,1.3);
            m.getCorpo().noChao=false;m.getCorpo().vy=-100;m.getComandos().ataque=true;
            simular(m,.02);a.atualizar(m,.02);
            conferir(a.getEstado()==AnimadorPersonagem.Estado.AEREO,"Mago conjura no ar");
            m=novo(true,pasta);
            RegiaoEldoria.Ponto saida=m.getMapa().pontos().stream().filter(p->p.id().equals("saida0")).findFirst().orElseThrow();
            m.getCorpo().posicionar(saida.x()-15,446);m.getComandos().interagir=true;simular(m,.02);
            MundoAcao.Inimigo alvo=m.getInimigos().stream().filter(i->i.tipo.equals("escudo")).findFirst().orElseThrow();
            for(MundoAcao.Inimigo i:m.getInimigos()){i.estado=MundoAcao.EstadoIA.RECUPERACAO;i.tempo=30;}
            alvo.estado=MundoAcao.EstadoIA.PREPARACAO;alvo.tempo=30;
            m.getCorpo().posicionar(alvo.corpo.x-125,446);int vida=alvo.personagem.getVida();
            m.getComandos().gelo=true;simular(m,.32);
            conferir(alvo.personagem.getVida()<vida,"Gelo colide e causa dano real");
            conferir(alvo.lentidao>0,"Gelo aplica lentidao temporaria");
            simular(m,3.5);conferir(alvo.lentidao<=0,"Lentidao termina");
            m.salvar();
            persistence.GerenciadorSave.validar(persistence.GerenciadorSave.ler(pasta.resolve("ensaio.properties")));
            conferir(true,"Save versao 1 continua valido com Mago");
            System.out.println("OK: "+total+" verificacoes do atlas, conjuracao e regressao do Mago.");
        } finally {
            try(var arquivos=Files.list(pasta)){for(Path p:arquivos.toList())Files.deleteIfExists(p);}
            Files.deleteIfExists(pasta);
        }
    }
}
