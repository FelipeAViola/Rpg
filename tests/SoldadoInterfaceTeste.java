import controller.*;
import view.*;
import view.util.AudioEcos;
import javax.swing.*;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;
import javax.imageio.IIOImage;
import javax.imageio.ImageWriteParam;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.Arrays;
import java.util.Locale;

/** Abre a tela real na floresta com Mago e Soldado; nao toca no save do jogador. */
public final class SoldadoInterfaceTeste {
    private static TelaPrincipal tela;
    private static MundoAcao mundo;
    private static PainelAventura painel;
    private static Path pasta;
    private static <T> T encontrar(Container raiz,Class<T> tipo) {
        for(Component c:raiz.getComponents()) {
            if(tipo.isInstance(c))return tipo.cast(c);
            if(c instanceof Container) { T t=encontrar((Container)c,tipo);if(t!=null)return t; }
        }
        return null;
    }
    private static void foto(String nome)throws Exception {
        BufferedImage b=new BufferedImage(tela.getContentPane().getWidth(),tela.getContentPane().getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=b.createGraphics();tela.getContentPane().paint(g);g.dispose();
        ImageIO.write(b,"png",Path.of("docs/capturas/"+nome+".png").toFile());
    }
    private static BufferedImage recorteDoJogo() {
        BufferedImage b=new BufferedImage(620,210,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=b.createGraphics();g.translate(-320,-430);tela.getContentPane().paint(g);g.dispose();return b;
    }
    /** GIF feito exclusivamente de quadros reais do painel, sem sobrepor ilustracoes. */
    private static final class Gravacao implements AutoCloseable {
        final ImageWriter writer=ImageIO.getImageWritersByFormatName("gif").next();
        final ImageWriteParam parametros=writer.getDefaultWriteParam();
        final java.io.OutputStream arquivo;
        final ImageOutputStream saida;
        Gravacao()throws Exception {
            arquivo=Files.newOutputStream(Path.of("docs/capturas/soldado-em-jogo.gif"));
            saida=ImageIO.createImageOutputStream(arquivo);
            writer.setOutput(saida);writer.prepareWriteSequence(null);
        }
        void quadro(BufferedImage b)throws Exception {
            var meta=writer.getDefaultImageMetadata(javax.imageio.ImageTypeSpecifier.createFromRenderedImage(b),parametros);
            String formato=meta.getNativeMetadataFormatName();
            var raiz=(IIOMetadataNode)meta.getAsTree(formato);
            var controle=(IIOMetadataNode)raiz.getElementsByTagName("GraphicControlExtension").item(0);
            controle.setAttribute("delayTime","8");controle.setAttribute("disposalMethod","none");
            var aplicacoes=new IIOMetadataNode("ApplicationExtensions");
            var loop=new IIOMetadataNode("ApplicationExtension");loop.setAttribute("applicationID","NETSCAPE");loop.setAttribute("authenticationCode","2.0");
            loop.setUserObject(new byte[]{1,0,0});aplicacoes.appendChild(loop);raiz.appendChild(aplicacoes);
            meta.setFromTree(formato,raiz);writer.writeToSequence(new IIOImage(b,null,meta),parametros);
        }
        public void close()throws Exception {writer.endWriteSequence();saida.close();arquivo.close();writer.dispose();}
    }
    private static void combateAoVivo()throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var i=mundo.getInimigos().get(0);i.corpo.posicionar(750,448);i.estado=MundoAcao.EstadoIA.PERSEGUICAO;i.tempo=0;i.padrao=0;
            i.golpeVisual=0;i.recuo=0;i.clarão=0;
            mundo.getCorpo().posicionar(520,446);
            tela.continuarAventura();mundo.getComandos().defender=true;painel.requestFocusInWindow();
        });
        boolean[] capturas=new boolean[4];
        boolean[] disparos=new boolean[2];long[] primeiroDisparo={0};
        try(Gravacao gif=new Gravacao()) {
            for(int n=0;n<150;n++) {
                final BufferedImage[] frame={null};final boolean[] terminou={false};
                SwingUtilities.invokeAndWait(()->{
                    var i=mundo.getInimigos().get(0);
                    try {
                        if(i.golpeVisual>0&&i.padrao%2==1&&!capturas[0]){foto("soldado-garra-direita");capturas[0]=true;}
                        if(i.golpeVisual>0&&i.padrao%2==0&&!capturas[1]){foto("soldado-garra-esquerda");capturas[1]=true;}
                        if(i.clarão>0&&i.vivo()&&!capturas[2]){foto("soldado-reacao-dano");capturas[2]=true;}
                        if(!i.vivo()&&i.morte>.35&&i.morte<.9&&!capturas[3]){foto("soldado-desintegracao");capturas[3]=true;}
                        if(capturas[0]&&capturas[1]&&!disparos[0]) {
                            mundo.getComandos().ataque=true;disparos[0]=true;primeiroDisparo[0]=System.nanoTime();
                        } else if(disparos[0]&&capturas[2]&&!disparos[1]&&System.nanoTime()-primeiroDisparo[0]>900_000_000L) {
                            mundo.getComandos().ataque=true;disparos[1]=true;
                        }
                        frame[0]=recorteDoJogo();
                        terminou[0]=!i.vivo()&&i.morte>1.05;
                    }catch(Exception e){throw new RuntimeException(e);}
                });
                gif.quadro(frame[0]);if(terminou[0])break;Thread.sleep(80);
            }
        }
        SwingUtilities.invokeAndWait(()->{
            painel.encerrar();
            var i=mundo.getInimigos().get(0);
            if(i.vivo()||!i.premiado||!mundo.getHeroi().personagemVivo())throw new AssertionError("Combate ao vivo nao concluiu morte e recompensa");
            for(boolean capturou:capturas)if(!capturou)throw new AssertionError("Faltou capturar uma etapa do combate real");
        });
        System.out.println("OK: combate ao vivo, duas garras, dano do Mago, recuo, morte e GIF de quadros do jogo.");
    }
    public static void main(String[] args)throws Exception {
        String versao=args.length>0?args[0]:"depois";
        pasta=Files.createTempDirectory("ecos-soldado-interface-");
        Files.createDirectories(Path.of("docs/capturas"));
        try {
            SwingUtilities.invokeAndWait(()->{
                tela=new TelaPrincipal();tela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                tela.getJogo().iniciarJornada(GerenciadorJogo.Classe.MAGO,"Ensaio visual");
                mundo=tela.getJogo().getMundoAcao();mundo.definirArquivoSave(pasta.resolve("teste.properties"));mundo.finalizarIntroducao();
                var porta=mundo.getMapa().pontos().stream().filter(p->p.id().equals("saida0")).findFirst().orElseThrow();
                mundo.getCorpo().posicionar(porta.x()-15,446);mundo.getComandos().interagir=true;mundo.atualizar(1.0/120);
                mundo.getCorpo().posicionar(520,446);
                for(var i:mundo.getInimigos()){i.estado=MundoAcao.EstadoIA.RECUPERACAO;i.tempo=30;}
                tela.continuarAventura();mundo.getComandos().defender=true;
                tela.setVisible(true);tela.toFront();tela.requestFocus();
                painel=encontrar(tela.getContentPane(),PainelAventura.class);
                // Somente esta janela de teste tem entrada isolada durante o roteiro automatico.
                painel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).clear();
            });
            Thread.sleep(600);
            SwingUtilities.invokeAndWait(()->{
                painel.encerrar();
                var soldado=mundo.getInimigos().get(0);soldado.estado=MundoAcao.EstadoIA.PATRULHA;soldado.corpo.vx=0;
                painel.paintImmediately(0,0,painel.getWidth(),painel.getHeight());
                try{foto("soldado-"+versao);}catch(Exception e){throw new RuntimeException(e);}
            });
            // Captura do desktop restrita ao conteudo da nossa janela, sem enviar entradas globais.
            final Rectangle[] area={null};
            SwingUtilities.invokeAndWait(()->{Point p=tela.getContentPane().getLocationOnScreen();area[0]=new Rectangle(p.x,p.y,tela.getContentPane().getWidth(),tela.getContentPane().getHeight());});
            ImageIO.write(new Robot().createScreenCapture(area[0]),"png",Path.of("docs/capturas/soldado-"+versao+"-janela.png").toFile());
            SwingUtilities.invokeAndWait(()->{
                var soldado=mundo.getInimigos().get(0);
                soldado.estado=MundoAcao.EstadoIA.PERSEGUICAO;soldado.tempo=0;
                soldado.corpo.posicionar(750,448);mundo.getCorpo().posicionar(520,446);
                long[] tempos=new long[240];
                BufferedImage b=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();
                long inicioTotal=System.nanoTime();
                for(int n=0;n<300;n++) {
                    long inicio=System.nanoTime();
                    mundo.getComandos().defender=true;
                    mundo.atualizar(1.0/120);mundo.atualizar(1.0/120);tela.getContentPane().paint(g);
                    if(n>=60)tempos[n-60]=System.nanoTime()-inicio;
                }
                g.dispose();Arrays.sort(tempos);
                System.out.printf(Locale.ROOT,"Ensaio floresta %s: mediana %.2f ms, p95 %.2f ms; 300 quadros %.2f s (simulacao+paint offscreen, nao FPS real).%n",versao,tempos[120]/1e6,tempos[228]/1e6,(System.nanoTime()-inicioTotal)/1e9);
                try{foto("soldado-"+versao+"-combate");}catch(Exception e){throw new RuntimeException(e);}
                if(!mundo.getHeroi().personagemVivo())throw new AssertionError("Ensaio matou o Mago");
            });
            if(versao.equals("depois"))combateAoVivo();
            System.out.println("OK: janela real do jogo, Mago na floresta, capturas e ensaio de pintura.");
        } finally {
            if(tela!=null)SwingUtilities.invokeAndWait(()->tela.dispose());
            AudioEcos.encerrar();
            try(var arquivos=Files.list(pasta)){for(Path p:arquivos.toList())Files.deleteIfExists(p);}
            Files.deleteIfExists(pasta);
        }
    }
}
