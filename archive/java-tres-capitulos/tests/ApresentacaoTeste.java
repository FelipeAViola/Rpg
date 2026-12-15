import controller.*;
import model.*;
import view.util.*;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/** Testes de contratos de apresentacao, sincronizacao e controle, sem dispositivo grafico. */
public final class ApresentacaoTeste {
    private static int total;
    private static void verificar(boolean ok,String texto){if(!ok)throw new AssertionError(texto);total++;}
    private static void simular(MundoAcao m,double tempo){for(int i=0;i<(int)(tempo*120);i++)m.atualizar(1.0/120);}
    public static void main(String[] args) {
        Viewport v=Viewport.ajustar(1280,720);
        verificar(v.escala()==1&&v.x()==0&&v.y()==0,"Resolucao logica nativa");
        v=Viewport.ajustar(1920,1080);verificar(v.escala()==1.5&&v.y()==0,"Escala 16:9");
        v=Viewport.ajustar(1024,768);verificar(Math.abs(v.y()-96)<.001,"Letterbox 4:3");
        Point2D p=v.converter(512,384);verificar(Math.abs(p.getX()-640)<.001&&Math.abs(p.getY()-360)<.001,"Mouse usa a mesma transformacao");
        BufferedImage atlas=AssetManager.get("ecos-v2/guerreiro-atlas.png");
        java.awt.Rectangle ultimo=AnimadorPersonagem.recorteAtlas(atlas.getWidth(),atlas.getHeight(),3,7);
        verificar(ultimo.x+ultimo.width==atlas.getWidth()&&ultimo.y+ultimo.height==atlas.getHeight(),"Grade 8x4 cobre o atlas inclusive dimensoes impares");
        verificar(atlas.getColorModel().hasAlpha(),"Atlas preserva transparencia");
        verificar(atlas==AssetManager.get("ecos-v2/guerreiro-atlas.png"),"Cache nao recarrega atlas");
        verificar(AnimadorPersonagem.colunaAtaque(1,.1)==0&&AnimadorPersonagem.colunaAtaque(1,.15)==1&&AnimadorPersonagem.colunaAtaque(1,.26)==2,"Quadros seguem preparacao, execucao e recuperacao");
        verificar(AnimadorPersonagem.colunaAtaque(3,.26)==7,"Terceiro golpe usa seus proprios quadros");
        GerenciadorJogo jogo=new GerenciadorJogo();jogo.iniciarJornada(GerenciadorJogo.Classe.GUERREIRO,"Teste visual");
        MundoAcao m=jogo.getMundoAcao();m.finalizarIntroducao();simular(m,.2);
        AnimadorPersonagem a=new AnimadorPersonagem();a.atualizar(m,.2);
        verificar(a.getEstado()==AnimadorPersonagem.Estado.PARADO,"Estado parado");
        m.getComandos().direita=true;simular(m,.02);
        verificar(m.getCorpo().vx>0&&m.getCorpo().vx<205,"Aceleracao gradual");
        simular(m,.2);verificar(Math.abs(m.getCorpo().vx-205)<.01,"Velocidade maxima consistente");
        a.atualizar(m,.02);verificar(a.getEstado()==AnimadorPersonagem.Estado.ANDANDO,"Estado andando");
        m.getComandos().direita=false;simular(m,.1);verificar(Math.abs(m.getCorpo().vx)<.01,"Desaceleracao sem deriva prolongada");
        m.getCorpo().noChao=false;m.getCorpo().vy=-200;a.atualizar(m,.02);verificar(a.getEstado()==AnimadorPersonagem.Estado.SUBINDO,"Estado subindo");
        m.getCorpo().vy=200;a.atualizar(m,.02);verificar(a.getEstado()==AnimadorPersonagem.Estado.CAINDO,"Estado caindo");
        m.getCorpo().noChao=true;a.atualizar(m,.02);verificar(a.getEstado()==AnimadorPersonagem.Estado.ATERRISSANDO,"Transicao de aterrissagem");
        m.getComandos().defender=true;a.atualizar(m,.02);verificar(a.getEstado()==AnimadorPersonagem.Estado.DEFENDENDO,"Defesa seleciona quadro de escudo");
        m.getComandos().defender=false;m.getCorpo().posicionar(150,446);simular(m,.1);m.getComandos().ataque=true;simular(m,.35);m.getComandos().ataque=true;simular(m,.2);
        verificar(m.getCombo()==2,"Comando antecipado encadeia o segundo golpe");
        BufferedImage imagem=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g=imagem.createGraphics();a.desenhar(g,128,200,1);g.dispose();
        int pixels=0;for(int y=0;y<256;y++)for(int x=0;x<256;x++)if((imagem.getRGB(x,y)>>>24)>0)pixels++;
        verificar(pixels>100,"Sprite e carregado e desenhado com alpha");
        CorpoPlataforma c=new CorpoPlataforma(0,0,30,54);
        try{c.configurarTolerancias(Double.NaN,.1);throw new AssertionError("NaN aceito");}catch(IllegalArgumentException esperado){total++;}
        c.configurarTolerancias(.12,.15);verificar(true,"Tolerancias podem ser configuradas");
        AudioEcos.setVolumeEfeitos(.5f);AudioEcos.setVolumeMusica(.1f);
        verificar(AudioEcos.getVolumeEfeitos()==.5f&&AudioEcos.getVolumeMusica()==.1f,"Volumes independentes");
        try{AudioEcos.setVolumeMusica(2);throw new AssertionError("Volume invalido aceito");}catch(IllegalArgumentException esperado){total++;}
        AudioEcos.encerrar();System.out.println("OK: "+total+" verificacoes de apresentacao e controle.");
    }
}
