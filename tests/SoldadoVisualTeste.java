import controller.*;
import model.*;
import view.util.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;

/** Regressao do Soldado: pixels reais, movimento, sincronismo de dano e recompensas. */
public final class SoldadoVisualTeste {
    private static int total;
    private static void conferir(boolean valor,String mensagem) {
        if(!valor)throw new AssertionError(mensagem);total++;
    }
    private static BufferedImage desenhar(MundoAcao.Inimigo i) {
        BufferedImage b=new BufferedImage(240,150,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=b.createGraphics();g.translate(120-i.corpo.centroX(),130-i.corpo.base());
        ArteEcos.monstro(g,i,0);g.dispose();return b;
    }
    private static long hash(BufferedImage b,int x,int y,int w,int h) {
        long v=17;for(int py=y;py<y+h;py++)for(int px=x;px<x+w;px++)v=v*31+b.getRGB(px,py);return v;
    }
    private static void atlas(String nome,int linhas) {
        var b=AssetManager.get("soldado-raizes/"+nome);
        conferir(b==AssetManager.get("soldado-raizes/"+nome),"Recurso compartilhado pelo cache existente");
        conferir(b.getColorModel().hasAlpha(),"Atlas RGBA");
        Set<Long> desenhos=new HashSet<>();
        for(int l=0;l<linhas;l++)for(int c=0;c<8;c++) {
            int x0=(int)Math.round(c*b.getWidth()/8.0),x1=(int)Math.round((c+1)*b.getWidth()/8.0);
            int y0=(int)Math.round(l*b.getHeight()/(double)linhas),y1=(int)Math.round((l+1)*b.getHeight()/(double)linhas);
            Rectangle r=new Rectangle(x0,y0,x1-x0,y1-y0);
            int solidos=0,transparentes=0;
            for(int y=r.y;y<r.y+r.height;y++)for(int x=r.x;x<r.x+r.width;x++) {
                int a=b.getRGB(x,y)>>>24;if(a==0)transparentes++;if(a>100)solidos++;
            }
            conferir(solidos>500,"Quadro preenchido "+l+","+c);
            conferir(transparentes>r.width*r.height*.25,"Sem fundo retangular no quadro "+l+","+c);
            desenhos.add(hash(b,r.x,r.y,r.width,r.height));
        }
        conferir(desenhos.size()==linhas*8,"Desenhos diferentes em todas as celulas");
    }
    private static void passo(MundoAcao m,MundoAcao.Inimigo i) {
        m.atualizar(1.0/120);AnimadorSoldadoRaizes.obter(i).atualizar(i);
    }
    private static void combate()throws Exception {
        GerenciadorJogo jogo=new GerenciadorJogo();jogo.iniciarJornada(GerenciadorJogo.Classe.MAGO,"Ensaio Soldado");
        MundoAcao m=jogo.getMundoAcao();m.finalizarIntroducao();
        // Carga em memoria evita escrever qualquer save durante o teste.
        Properties dados=m.dadosSave();dados.setProperty("mapa","1");dados.setProperty("x","150");dados.setProperty("y","446");
        m=MundoAcao.carregar(jogo,dados);m.finalizarIntroducao();
        var i=m.getInimigos().stream().filter(a->a.tipo.equals("soldado")).findFirst().orElseThrow();
        for(var outro:m.getInimigos())if(outro!=i){outro.estado=MundoAcao.EstadoIA.RECUPERACAO;outro.tempo=120;}
        conferir(i.personagem instanceof Vegetal&&i.personagem.getVida()==40&&i.personagem.getDefesa()==5&&i.personagem.getAtaque()==8&&i.personagem.getRecompensaXP()==20,"Atributos originais preservados");
        conferir(i.corpo.largura==32&&i.corpo.altura==52,"Corpo fisico original preservado");
        var animador=AnimadorSoldadoRaizes.obter(i);
        conferir(animador==AnimadorSoldadoRaizes.obter(i),"Animador reutilizado por encontro");
        i.corpo.posicionar(1000,448);i.tempo=0;
        Set<Integer> caminhada=new HashSet<>();Set<Long> pernas=new HashSet<>();
        for(int n=0;n<210;n++) {
            passo(m,i);
            if(animador.getEstado()==AnimadorSoldadoRaizes.Estado.CAMINHANDO){caminhada.add(animador.getQuadro());pernas.add(hash(desenhar(i),85,108,70,22));}
        }
        conferir(caminhada.size()==8&&pernas.size()>=8,"Oito poses de caminhada com pernas diferentes");
        m.getCorpo().posicionar(740,446);
        Set<Integer> corrida=new HashSet<>();boolean alerta=false;
        for(int n=0;n<125;n++) {
            passo(m,i);alerta|=animador.getEstado()==AnimadorSoldadoRaizes.Estado.ALERTA;
            if(animador.getEstado()==AnimadorSoldadoRaizes.Estado.CORRENDO)corrida.add(animador.getQuadro());
        }
        conferir(alerta&&corrida.size()==8,"Alerta e oito poses de corrida durante perseguicao real");
        conferir(Math.abs(i.corpo.base()-500)<.01,"Pes do corpo fisico no terreno");
        Properties antes=m.dadosSave();
        BufferedImage parado=desenhar(i);int quadro=animador.getQuadro();
        for(int n=0;n<25;n++)desenhar(i);
        conferir(m.dadosSave().equals(antes)&&animador.getQuadro()==quadro,"Renderizacao nao altera simulacao ou avanca com jogo pausado");
        boolean abaixo=false;for(int y=135;y<150;y++)for(int x=0;x<240;x++)abaixo|=(parado.getRGB(x,y)>>>24)>100;
        conferir(!abaixo,"Sprite nao fica enterrado abaixo da ancora dos pes");

        i.estado=MundoAcao.EstadoIA.PERSEGUICAO;i.tempo=0;i.padrao=0;
        m.getCorpo().posicionar(i.corpo.x-60,446);
        int vida=m.getHeroi().getVida();
        passo(m,i);conferir(i.estado==MundoAcao.EstadoIA.PREPARACAO,"Preparacao existente inicia sem dano");
        for(int n=0;n<30;n++)passo(m,i);
        conferir(m.getHeroi().getVida()==vida,"Antecipacao permanece inofensiva");
        Set<Integer> preparacao=new HashSet<>();
        while(i.estado==MundoAcao.EstadoIA.PREPARACAO){preparacao.add(animador.getQuadro());passo(m,i);}
        conferir(preparacao.contains(16)&&preparacao.contains(17),"Duas poses de preparacao direita");
        conferir(m.getHeroi().getVida()<vida&&animador.getEstado()==AnimadorSoldadoRaizes.Estado.GARRA_DIREITA,"Garra direita coincide com dano real");
        int apos=m.getHeroi().getVida();boolean seguiu=false;
        for(int n=0;n<38;n++){passo(m,i);seguiu|=animador.getQuadro()==19;}
        conferir(seguiu&&m.getHeroi().getVida()==apos,"Seguimento do golpe sem repetir dano");
        boolean esquerda=false;
        for(int n=0;n<180;n++){passo(m,i);esquerda|=animador.getEstado()==AnimadorSoldadoRaizes.Estado.GARRA_ESQUERDA;}
        conferir(esquerda,"Segundo golpe usa animacao da garra esquerda");

        // Magia original do Mago deve provocar dano, recuo e morte pelo combate normal.
        i.estado=MundoAcao.EstadoIA.RECUPERACAO;i.tempo=120;i.golpeVisual=0;
        m.getCorpo().posicionar(i.corpo.x-85,446);
        m.getComandos().ataque=true;
        boolean ferido=false,recuou=false;
        for(int n=0;n<65;n++) {
            passo(m,i);ferido|=animador.getEstado()==AnimadorSoldadoRaizes.Estado.FERIDO;
            recuou|=animador.getEstado()==AnimadorSoldadoRaizes.Estado.RECUANDO;
        }
        conferir(i.personagem.getVida()<40&&ferido&&recuou,"Magia acerta e produz poses distintas de dano e recuo");
        for(int tentativa=0;tentativa<4&&i.vivo();tentativa++) {
            i.estado=MundoAcao.EstadoIA.RECUPERACAO;i.tempo=120;
            m.getComandos().ataque=true;for(int n=0;n<65;n++)passo(m,i);
        }
        conferir(!i.vivo()&&i.premiado,"Morte real e recompensa original");
        int moedas=m.getMoedas(),xp=jogo.getXp();
        Set<Integer> morte=new HashSet<>();
        // Reproduz a sequencia visual do relogio de morte; nao muda vida nem recompensa.
        for(int n=0;n<100;n++){i.morte=n/120.0;desenhar(i);morte.add(animador.getQuadro());}
        conferir(morte.size()==6,"Seis quadros de desintegracao");
        for(int n=0;n<120;n++)passo(m,i);
        conferir(m.getMoedas()==moedas&&jogo.getXp()==xp,"Desintegracao nao repete recompensa");
        i.morte=1;
        BufferedImage fim=desenhar(i);conferir(hash(fim,0,0,240,150)==hash(new BufferedImage(240,150,BufferedImage.TYPE_INT_ARGB),0,0,240,150),"Desaparece somente ao fim da animacao");
    }
    public static void main(String[] args)throws Exception {
        atlas("atlas.png",4);atlas("locomocao.png",2);combate();System.out.println("OK: "+total+" verificacoes de arte, movimento, dano e morte do Soldado.");
    }
}
