import controller.*;
import model.*;
import view.util.ArteVegetal;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Integracao sem desktop: encontros, antecipacao, projeteis e desenho articulado. */
public final class VegetaisTeste {
    private static void verificar(boolean v,String mensagem){if(!v)throw new AssertionError(mensagem);}
    private static void ir(MundoAcao m,String id){
        var p=m.getMapa().pontos().stream().filter(a->a.id().equals(id)).findFirst().orElseThrow();
        m.getCorpo().posicionar(p.x()-15,p.y()-54);m.getComandos().interagir=true;m.atualizar(1.0/120);
    }
    public static void main(String[] args)throws Exception{
        GerenciadorJogo j=new GerenciadorJogo();j.iniciarJornada(GerenciadorJogo.Classe.GUERREIRO,"Teste");
        MundoAcao m=j.getMundoAcao();
        m.definirArquivoSave(Files.createTempDirectory("ecos-vegetais-").resolve("save.properties"));
        m.finalizarIntroducao();ir(m,"saida0");
        verificar(m.getInimigos().stream().allMatch(MundoAcao.Inimigo::vegetal),"Floresta usa vegetais");
        var a=m.getInimigos().stream().filter(i->i.tipo.equals("arqueiro")).findFirst().orElseThrow();
        m.getCorpo().posicionar(a.corpo.x-240,446);
        for(var i:m.getInimigos()){i.estado=MundoAcao.EstadoIA.RECUPERACAO;i.tempo=30;}
        a.estado=MundoAcao.EstadoIA.PERSEGUICAO;a.tempo=0;m.atualizar(1.0/120);
        verificar(a.estado==MundoAcao.EstadoIA.PREPARACAO&&m.getProjeteis().isEmpty(),"Preparacao sem disparo instantaneo");
        for(int k=0;k<85;k++)m.atualizar(1.0/120);
        verificar(m.getProjeteis().stream().anyMatch(p->p.hostil&&p.elemento.equals("espinho")),"Espinho real apos preparacao");
        ir(m,"ruinas");verificar(m.getInimigos().stream().anyMatch(i->i.tipo.equals("xama")),"Xama nas ruinas");
        BufferedImage imagem=new BufferedImage(1000,250,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=imagem.createGraphics();g.setColor(new Color(22,30,35));g.fillRect(0,0,1000,250);
        int x=70;
        for(var i:m.getInimigos()){
            i.corpo.posicionar(x,140);i.estado=MundoAcao.EstadoIA.PREPARACAO;i.preparacaoTotal=.65;i.tempo=.15;
            ArteVegetal.desenhar(g,i);x+=180;
        }
        g.dispose();Files.createDirectories(Path.of("out"));ImageIO.write(imagem,"png",Path.of("out/vegetais-previa.png").toFile());
        System.out.println("OK: vegetais, antecipacao, espinhos e renderizacao sem desktop.");
    }
}
