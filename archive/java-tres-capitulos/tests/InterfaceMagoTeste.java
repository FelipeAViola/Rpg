import view.*;
import view.util.*;
import controller.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Roteiro grafico local; envia eventos apenas aos componentes do jogo, sem Robot. */
public final class InterfaceMagoTeste {
    private static TelaPrincipal tela;
    private static Path pasta;
    private static <T> T encontrar(Container raiz,Class<T> tipo) {
        for(Component c:raiz.getComponents()) {
            if(tipo.isInstance(c))return tipo.cast(c);
            if(c instanceof Container) {T achado=encontrar((Container)c,tipo);if(achado!=null)return achado;}
        }
        return null;
    }
    private static void foto(String nome)throws Exception {
        BufferedImage imagem=new BufferedImage(tela.getContentPane().getWidth(),tela.getContentPane().getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=imagem.createGraphics();tela.getContentPane().paint(g);g.dispose();
        ImageIO.write(imagem,"png",Path.of("docs/capturas/"+nome+".png").toFile());
    }
    private static void iniciar(boolean mago) {
        tela.novaAventura(false);tela.validate();
        PainelCriacao criacao=encontrar(tela.getContentPane(),PainelCriacao.class);
        if(!criacao.isShowing()||criacao.getWidth()<960)throw new AssertionError("Selecao sem espaco");
        int indice=0;
        for(Component c:criacao.getComponents())if(c.getClass().getSimpleName().equals("CartaoClasse")) {
            if(indice++==(mago?1:0))c.dispatchEvent(new MouseEvent(c,MouseEvent.MOUSE_CLICKED,System.currentTimeMillis(),0,60,60,1,false));
        }
        encontrar(criacao,JTextField.class).postActionEvent();
        MundoAcao m=tela.getJogo().getMundoAcao();
        if(m.isMago()!=mago)throw new AssertionError("Selecao nao escolheu a classe correta");
        m.definirArquivoSave(pasta.resolve("interface.properties"));m.finalizarIntroducao();
    }
    public static void main(String[] args)throws Exception {
        pasta=Files.createTempDirectory("ecos-interface-v3-");
        try {
            SwingUtilities.invokeAndWait(()->{
                tela=new TelaPrincipal();tela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                tela.setVisible(true);tela.toFront();tela.novaAventura(false);
            });
            Thread.sleep(200);
            SwingUtilities.invokeAndWait(()->{try{foto("selecao-v3");iniciar(true);}catch(Exception e){throw new RuntimeException(e);}});
            Thread.sleep(350);
            SwingUtilities.invokeAndWait(()->{
                PainelAventura p=encontrar(tela.getContentPane(),PainelAventura.class);
                p.getActionMap().get("pressed K").actionPerformed(new ActionEvent(p,0,""));
            });
            Thread.sleep(180);
            SwingUtilities.invokeAndWait(()->{
                try {foto("mago-conjuracao-v3");}catch(Exception e){throw new RuntimeException(e);}
                if(tela.getJogo().getMundoAcao().getAtaqueTempo()<0)throw new AssertionError("Especial nao acionou pela interface");
                iniciar(false);
            });
            Thread.sleep(250);
            SwingUtilities.invokeAndWait(()->{
                try {
                    foto("guerreiro-v3");
                    BufferedImage imagem=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);
                    Graphics2D g=imagem.createGraphics();long[] tempos=new long[40];
                    for(int k=0;k<48;k++){long inicio=System.nanoTime();tela.getContentPane().paint(g);if(k>=8)tempos[k-8]=System.nanoTime()-inicio;}
                    g.dispose();Arrays.sort(tempos);
                    System.out.printf(Locale.ROOT,"Pintura v3 Guerreiro: mediana %.2f ms; p95 %.2f ms (offscreen, nao FPS).%n",tempos[20]/1e6,tempos[38]/1e6);
                    tela.abrirClassico();tela.mostrarCriacao();tela.validate();
                    if(!encontrar(tela.getContentPane(),PainelCriacao.class).isShowing())throw new AssertionError("Criacao classica nao abriu");
                    foto("criacao-classica-v3");
                }catch(Exception e){throw new RuntimeException(e);}
            });
            System.out.println("OK: selecao das duas classes, especial pela interface, capturas e abertura da criacao classica. Sem teste humano de campanha completa.");
        } finally {
            if(tela!=null)SwingUtilities.invokeAndWait(()->tela.dispose());
            try(var arquivos=Files.list(pasta)){for(Path p:arquivos.toList())Files.deleteIfExists(p);}
            Files.deleteIfExists(pasta);
        }
    }
}
