import controller.GerenciadorJogo;
import controller.MundoAcao;
import view.PainelAventura;
import view.TelaPrincipal;
import view.util.AudioEcos;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.Arrays;
import java.util.Locale;
import java.util.Properties;

/** Captura a tela real de Grom com estados controlados somente neste roteiro.
 * Nao envia entradas globais nem le/escreve o save do jogador.
 * O GIF registra poses do renderizador real; nao e um ensaio de combate livre.
 */
public final class GromChaoVisualTeste {
    private static TelaPrincipal tela;
    private static PainelAventura painel;
    private static MundoAcao mundo;
    private static final String[] ESTADOS={"parado","preparacao","golpe","dano","transicao","morte"};

    private static <T> T encontrar(Container raiz,Class<T> tipo) {
        for(Component c:raiz.getComponents()) {
            if(tipo.isInstance(c))return tipo.cast(c);
            if(c instanceof Container container) {
                T achado=encontrar(container,tipo);if(achado!=null)return achado;
            }
        }
        return null;
    }

    private static BufferedImage quadro() {
        BufferedImage imagem=new BufferedImage(tela.getContentPane().getWidth(),tela.getContentPane().getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=imagem.createGraphics();tela.getContentPane().paint(g);g.dispose();
        return imagem;
    }

    private static void foto(String nome)throws Exception {
        ImageIO.write(quadro(),"png",Path.of("docs/capturas/"+nome+".png").toFile());
    }

    /** Recorte direto da captura do painel: preserva os pixels e a linha do solo. */
    private static BufferedImage quadroGif() {
        BufferedImage imagem=quadro();
        Rectangle area=new Rectangle(688,180,512,480)
                .intersection(new Rectangle(0,0,imagem.getWidth(),imagem.getHeight()));
        return imagem.getSubimage(area.x,area.y,area.width,area.height);
    }

    /** Muda apenas o overlay desta instancia de teste; nao envia a tecla F3 ao desktop. */
    private static void fotoLimpa(String versao)throws Exception {
        var campo=PainelAventura.class.getDeclaredField("depurarGrom");campo.setAccessible(true);
        boolean anterior=campo.getBoolean(painel);
        try {campo.setBoolean(painel,false);foto("grom-chao-"+versao+"-limpo");}
        finally {campo.setBoolean(painel,anterior);}
    }

    private static void pose(int estado,double t) {
        MundoAcao.Inimigo grom=mundo.getInimigos().get(0);
        grom.estado=MundoAcao.EstadoIA.PATRULHA;
        grom.tempo=10;grom.golpeVisual=0;grom.transicaoFase=0;grom.investida=0;
        grom.clarão=0;grom.corpo.vx=0;grom.corpo.vy=0;
        grom.animacao=t;grom.direcao=-1;grom.poderPreparado=0;
        switch(estado) {
            case 1 -> {grom.estado=MundoAcao.EstadoIA.PREPARACAO;grom.tempo=.75;grom.preparacaoTotal=1.1;}
            case 2 -> {grom.estado=MundoAcao.EstadoIA.RECUPERACAO;grom.tempo=1.5;grom.golpeVisual=.25;}
            case 3 -> grom.clarão=.12;
            case 4 -> {grom.transicaoFase=1.2;grom.estado=MundoAcao.EstadoIA.RECUPERACAO;}
            case 5 -> {
                if(grom.vivo())grom.personagem.receberDano(10000);
                grom.estado=MundoAcao.EstadoIA.MORTO;grom.morte=t;
            }
            default -> { }
        }
    }

    private static void gravarEstados(String versao)throws Exception {
        ImageWriter escritor=ImageIO.getImageWritersByFormatName("gif").next();
        try(ImageOutputStream saida=ImageIO.createImageOutputStream(Path.of("docs/capturas/grom-chao-"+versao+"-estados.gif").toFile())) {
            escritor.setOutput(saida);escritor.prepareWriteSequence(null);
            for(int estado=0;estado<ESTADOS.length;estado++) {
                for(int n=0;n<12;n++) {
                    final int e=estado,frame=n;
                    final BufferedImage[] imagem={null};
                    SwingUtilities.invokeAndWait(()->{
                        pose(e,frame/10.0);
                        if(frame==5) {
                            try {foto("grom-chao-"+versao+"-"+ESTADOS[e]);}
                            catch(Exception ex){throw new RuntimeException(ex);}
                        }
                        imagem[0]=quadroGif();
                    });
                    var parametros=escritor.getDefaultWriteParam();
                    var metadata=escritor.getDefaultImageMetadata(javax.imageio.ImageTypeSpecifier.createFromRenderedImage(imagem[0]),parametros);
                    String formato=metadata.getNativeMetadataFormatName();
                    var raiz=(IIOMetadataNode)metadata.getAsTree(formato);
                    var controle=(IIOMetadataNode)raiz.getElementsByTagName("GraphicControlExtension").item(0);
                    controle.setAttribute("delayTime","10");controle.setAttribute("disposalMethod","none");
                    if(estado==0&&n==0) {
                        var aplicacoes=new IIOMetadataNode("ApplicationExtensions");
                        var loop=new IIOMetadataNode("ApplicationExtension");
                        loop.setAttribute("applicationID","NETSCAPE");loop.setAttribute("authenticationCode","2.0");
                        loop.setUserObject(new byte[]{1,0,0});aplicacoes.appendChild(loop);raiz.appendChild(aplicacoes);
                    }
                    metadata.setFromTree(formato,raiz);
                    escritor.writeToSequence(new IIOImage(imagem[0],null,metadata),parametros);
                }
            }
            escritor.endWriteSequence();
        } finally {escritor.dispose();}
    }

    private static void medirPintura(String versao) {
        long[] tempos=new long[180];
        BufferedImage imagem=new BufferedImage(tela.getContentPane().getWidth(),tela.getContentPane().getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=imagem.createGraphics();
        for(int n=0;n<220;n++) {
            pose(n%5,n/60.0);
            long inicio=System.nanoTime();tela.getContentPane().paint(g);
            if(n>=40)tempos[n-40]=System.nanoTime()-inicio;
        }
        g.dispose();Arrays.sort(tempos);
        System.out.printf(Locale.ROOT,"Grom %s: paint offscreen mediana %.2f ms, p95 %.2f ms; 1280x720, 180 amostras apos 40 aquecimentos. Nao mede FPS real.%n",versao,tempos[90]/1e6,tempos[171]/1e6);
    }

    public static void main(String[] args)throws Exception {
        // Entrada antiga preservada, sem sobrescrever as evidencias historicas da etapa 1.
        if(args.length>0&&args[0].equals("antes"))throw new IllegalArgumentException("As capturas anteriores sao historicas. Execute GromEnsaioVisual para a versao atual.");
        GromEnsaioVisual.main(args);
    }
}
