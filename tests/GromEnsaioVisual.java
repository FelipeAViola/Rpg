import controller.*;
import view.*;
import view.util.*;
import javax.swing.*;
import javax.imageio.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;

/** PNGs do painel real em estados controlados; nenhum teclado/mouse ou captura do desktop. */
public final class GromEnsaioVisual {
    static TelaPrincipal tela;static PainelAventura painel;static MundoAcao m;
    static <T>T achar(Container c,Class<T> tipo){for(Component f:c.getComponents()){if(tipo.isInstance(f))return tipo.cast(f);if(f instanceof Container d){T r=achar(d,tipo);if(r!=null)return r;}}return null;}
    static void foto(String nome)throws Exception{
        camera();
        BufferedImage b=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();tela.getContentPane().paint(g);g.dispose();
        ImageIO.write(b,"png",Path.of("docs/capturas/grom-7-"+nome+".png").toFile());
    }
    static void avancar(double s){GromCombateTeste.simular(m,s,true);}
    static void camera()throws Exception{
        var enquadramento=CameraGrom.calcular(GromCombateTeste.boss(m).inimigo,m.getCorpo(),1500);
        var c=PainelAventura.class.getDeclaredField("camera");c.setAccessible(true);c.setDouble(painel,enquadramento.camera());
        var z=PainelAventura.class.getDeclaredField("zoom");z.setAccessible(true);z.setDouble(painel,enquadramento.zoom());
    }
    static void gif(String nome,CombateGrom.Ataque ataque,boolean morte)throws Exception{
        var b=GromCombateTeste.boss(m);b.reiniciar();b.pularApresentacao();b.depurarFase(3);avancar(2.3);
        b.inimigo.corpo.posicionar(1000,340);m.getCorpo().posicionar(780,446);
        if(morte)b.receberGolpe(99999,"arcano",true);else b.depurarAtaque(ataque);
        double segundos=morte?7.3:ataque.preparar+ataque.executar+ataque.recuperar+ataque.expor;
        ImageWriter escritor=ImageIO.getImageWritersByFormatName("gif").next();
        try(var saida=ImageIO.createImageOutputStream(Path.of("docs/capturas/grom-7-"+nome+".gif").toFile())){
            escritor.setOutput(saida);escritor.prepareWriteSequence(null);
            for(int n=0;n<(int)(segundos*10);n++){
                avancar(.1);camera();BufferedImage quadro=new BufferedImage(480,324,BufferedImage.TYPE_INT_RGB);
                Graphics2D g=quadro.createGraphics();g.scale(.6,.6);g.translate(-400,-100);tela.getContentPane().paint(g);g.dispose();
                var parametros=escritor.getDefaultWriteParam();var meta=escritor.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(quadro),parametros);
                String formato=meta.getNativeMetadataFormatName();var raiz=(javax.imageio.metadata.IIOMetadataNode)meta.getAsTree(formato);
                var controle=(javax.imageio.metadata.IIOMetadataNode)raiz.getElementsByTagName("GraphicControlExtension").item(0);
                controle.setAttribute("delayTime","10");controle.setAttribute("disposalMethod","none");
                meta.setFromTree(formato,raiz);escritor.writeToSequence(new IIOImage(quadro,null,meta),parametros);
            }escritor.endWriteSequence();
        }finally{escritor.dispose();}
    }
    static void medir(String nome,CombateGrom.Ataque ataque,int modo)throws Exception{
        var b=GromCombateTeste.boss(m);b.reiniciar();b.pularApresentacao();
        if(modo==1)b.depurarFase(2);
        else {b.depurarFase(3);avancar(2.3);if(modo==2)b.receberGolpe(99999,"arcano",true);else b.depurarAtaque(ataque);}
        long[] amostras=new long[100];BufferedImage imagem=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);Graphics2D g=imagem.createGraphics();
        for(int n=0;n<125;n++){
            avancar(modo==2?.05:1.0/60);camera();long inicio=System.nanoTime();tela.getContentPane().paint(g);
            if(n>=25)amostras[n-25]=System.nanoTime()-inicio;
        }
        g.dispose();Arrays.sort(amostras);
        System.out.printf(Locale.ROOT,"Grom7 %s: paint mediana %.2f ms, p95 %.2f ms; 100 amostras apos 25 aquecimentos, camera alvo. Nao mede FPS apresentado.%n",nome,amostras[50]/1e6,amostras[95]/1e6);
    }
    public static void main(String[] args)throws Exception{
        System.setProperty("ecos.grom.captura","true");AudioEcos.setAtivo(false);Files.createDirectories(Path.of("docs/capturas"));
        try{
            SwingUtilities.invokeAndWait(()->{
                try{
                    tela=new TelaPrincipal();tela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                    tela.getJogo().iniciarJornada(GerenciadorJogo.Classe.GUERREIRO,"Ensaio Grom 7");
                    Properties p=tela.getJogo().getMundoAcao().dadosSave();p.setProperty("mapa","4");p.setProperty("x","780");p.setProperty("y","446");
                    m=MundoAcao.carregar(tela.getJogo(),p);m.habilitarLaboratorioGrom();
                    tela.continuarAventura();tela.setVisible(true);painel=achar(tela.getContentPane(),PainelAventura.class);painel.encerrar();camera();
                    foto("despertar");m.pularCenaGrom();
                    var b=GromCombateTeste.boss(m);b.depurarFase(3);avancar(2.3);foto("repouso");
                    for(var a:CombateGrom.Ataque.values()){
                        b.inimigo.corpo.posicionar(1000,340);m.getCorpo().posicionar(780,446);
                        b.depurarAtaque(a);avancar(a.preparar*.8);foto(a.name().toLowerCase()+"-preparo");
                        avancar(a.preparar*.2+a.executar*.72);foto(a.name().toLowerCase()+"-execucao");
                        avancar(a.executar*.28+a.recuperar+.1);foto(a.name().toLowerCase()+"-nucleo");
                    }
                    b.depurarFase(3);avancar(2.3);b.receberGolpe(99999,"fogo",true);
                    for(int n=0;n<7;n++){avancar(n==0?.4:1);foto("morte-"+n);}
                    medir("investida",CombateGrom.Ataque.INVESTIDA,0);
                    medir("espinhos",CombateGrom.Ataque.ESPINHOS,0);
                    medir("raizes",CombateGrom.Ataque.RAIZES,0);
                    medir("transicao",CombateGrom.Ataque.ESMAGAMENTO,1);
                    medir("destruicao",CombateGrom.Ataque.ESMAGAMENTO,2);
                    gif("esmagamento",CombateGrom.Ataque.ESMAGAMENTO,false);
                    gif("raizes",CombateGrom.Ataque.RAIZES,false);
                    gif("destruicao",CombateGrom.Ataque.ESMAGAMENTO,true);
                }catch(Exception e){throw new RuntimeException(e);}
            });
        }finally{if(tela!=null)SwingUtilities.invokeAndWait(()->{painel.encerrar();tela.dispose();});AudioEcos.encerrar();}
    }
}
