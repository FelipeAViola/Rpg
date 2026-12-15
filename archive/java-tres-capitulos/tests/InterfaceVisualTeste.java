import controller.MundoAcao;
import model.RegiaoEldoria;
import view.*;
import view.util.Viewport;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/** Jornada com mouse e teclado reais. Executar em janela normal, com desktop ativo. */
public final class InterfaceVisualTeste {
    private static TelaPrincipal tela;
    private static Robot robot;
    private static PainelAventura aventura;
    private static Path capturas, saveTemporario;
    private static int verificacoes;
    private static String etapa="inicialização";

    private static <T> T naInterface(Callable<T> acao)throws Exception{
        AtomicReference<T> resultado=new AtomicReference<>();
        AtomicReference<Exception> erro=new AtomicReference<>();
        SwingUtilities.invokeAndWait(()->{
            try{resultado.set(acao.call());}catch(Exception e){erro.set(e);}
        });
        if(erro.get()!=null)throw erro.get();
        return resultado.get();
    }

    private static void esperar(String descricao,BooleanSupplier condicao)throws Exception{
        esperar(descricao,condicao,8000);
    }

    private static void esperar(String descricao,BooleanSupplier condicao,long limiteMs)throws Exception{
        etapa=descricao;
        long limite=System.nanoTime()+limiteMs*1_000_000;
        while(System.nanoTime()<limite){
            if(naInterface(condicao::getAsBoolean)){verificacoes++;return;}
            Thread.sleep(15);
        }
        throw new AssertionError("Tempo excedido em "+descricao+". "+naInterface(InterfaceVisualTeste::diagnostico));
    }

    private static String diagnostico(){
        Component foco=KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        StringBuilder s=new StringBuilder("Janela ").append(tela.getBounds())
                .append(", foco Swing ").append(tela.isFocused())
                .append(", componente ").append(foco==null?"nenhum":foco.getClass().getSimpleName());
        if(aventura!=null&&aventura.isShowing()){
            MundoAcao m=mundo();
            s.append(", mapa ").append(m.getMapa().id()).append(", x ").append(m.getCorpo().x)
                    .append(", ataque ").append(m.getAtaqueTempo()).append(", diálogo ").append(m.getDialogo());
        }
        return s.toString();
    }

    private static <T extends Component> T componente(Container raiz,Class<T> tipo){
        for(Component c:raiz.getComponents()){
            if(tipo.isInstance(c)&&c.isShowing())return tipo.cast(c);
            if(c instanceof Container filho){
                T encontrado=componente(filho,tipo);
                if(encontrado!=null)return encontrado;
            }
        }
        return null;
    }

    private static MundoAcao mundo(){return tela.getJogo().getMundoAcao();}

    private static void entrada(int id,int codigo,Runnable enviar)throws Exception{
        CountDownLatch recebido=new CountDownLatch(1);
        AWTEventListener listener=evento->{
            if(evento instanceof InputEvent input&&input.getID()==id
                    &&SwingUtilities.getWindowAncestor(input.getComponent())==tela){
                if(input instanceof KeyEvent k&&k.getKeyCode()==codigo)recebido.countDown();
                if(input instanceof MouseEvent m&&m.getButton()==codigo)recebido.countDown();
            }
        };
        Toolkit.getDefaultToolkit().addAWTEventListener(listener,AWTEvent.KEY_EVENT_MASK|AWTEvent.MOUSE_EVENT_MASK);
        try{
            enviar.run();
            if(!recebido.await(3,TimeUnit.SECONDS))
                throw new AssertionError("Entrada Robot não recebida pela janela. Evento "+id+", código "+codigo
                        +". "+naInterface(InterfaceVisualTeste::diagnostico));
        }finally{Toolkit.getDefaultToolkit().removeAWTEventListener(listener);}
    }

    private static void tecla(int codigo)throws Exception{
        try{entrada(KeyEvent.KEY_PRESSED,codigo,()->robot.keyPress(codigo));}
        finally{entrada(KeyEvent.KEY_RELEASED,codigo,()->robot.keyRelease(codigo));}
    }

    private static void clique(Point ponto)throws Exception{
        robot.mouseMove(ponto.x,ponto.y);
        try{entrada(MouseEvent.MOUSE_PRESSED,MouseEvent.BUTTON1,()->robot.mousePress(InputEvent.BUTTON1_DOWN_MASK));}
        finally{entrada(MouseEvent.MOUSE_RELEASED,MouseEvent.BUTTON1,()->robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK));}
    }

    private static void cliqueLogico(double x,double y)throws Exception{
        Point ponto=naInterface(()->{
            Viewport v=Viewport.ajustar(tela.getContentPane().getWidth(),tela.getContentPane().getHeight());
            Point origem=tela.getContentPane().getLocationOnScreen();
            return new Point(origem.x+(int)(v.x()+x*v.escala()),origem.y+(int)(v.y()+y*v.escala()));
        });
        clique(ponto);
    }

    private static void gravarFoto(String nome){
        try{
            BufferedImage imagem=new BufferedImage(tela.getContentPane().getWidth(),
                    tela.getContentPane().getHeight(),BufferedImage.TYPE_INT_RGB);
            Graphics2D g=imagem.createGraphics();
            try{tela.getContentPane().paint(g);}finally{g.dispose();}
            ImageIO.write(imagem,"png",capturas.resolve(nome+".png").toFile());
        }catch(Exception e){throw new IllegalStateException(e);}
    }

    private static void foto(String nome)throws Exception{
        naInterface(()->{gravarFoto(nome);return null;});
    }

    /** Captura no EDT no primeiro quadro da condição, antes de a fase curta terminar. */
    private static void fotoQuando(String nome,BooleanSupplier condicao)throws Exception{
        esperar(nome,()->{
            if(!condicao.getAsBoolean())return false;
            gravarFoto(nome);return true;
        });
    }

    private static void andarAte(double x,int tecla)throws Exception{
        robot.keyPress(tecla);
        try{esperar("movimento até "+x,()->mundo().getCorpo().x>=x,18000);}
        finally{robot.keyRelease(tecla);}
        esperar("frenagem",()->Math.abs(mundo().getCorpo().vx)<.01);
    }

    private static void fimDoGolpe()throws Exception{
        esperar("recuperação completa",()->mundo().getAtaqueTempo()<0&&mundo().getHitstop()==0);
    }

    private static void executar()throws Exception{
        if(GraphicsEnvironment.isHeadless())throw new IllegalStateException("Desktop gráfico indisponível.");
        capturas=Files.createDirectories(Path.of("out","validacao-robot",
                java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))));
        saveTemporario=Files.createTempDirectory("ecos-robot-save-");
        robot=new Robot();
        naInterface(()->{
            tela=new TelaPrincipal();
            tela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            Rectangle area=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            tela.setSize(Math.min(1100,area.width),Math.min(680,area.height));
            tela.setLocationRelativeTo(null);
            tela.setVisible(true);tela.toFront();
            return null;
        });
        esperar("menu inicial com foco",()->componente(tela,PainelInicioEcos.class)!=null&&tela.isFocused());
        foto("01-menu");
        ImageIO.write(robot.createScreenCapture(new Rectangle(Toolkit.getDefaultToolkit().getScreenSize())),
                "png",capturas.resolve("01-desktop.png").toFile());
        cliqueLogico(300,330);
        esperar("clique recebido e tela de criação aberta",()->componente(tela,PainelCriacao.class)!=null);
        JTextField campo=naInterface(()->componente(tela,JTextField.class));
        Point centro=naInterface(()->{
            Point p=campo.getLocationOnScreen();return new Point(p.x+campo.getWidth()/2,p.y+campo.getHeight()/2);
        });
        clique(centro);
        esperar("campo de nome focado",campo::isFocusOwner);
        tecla(KeyEvent.VK_ENTER);
        esperar("jornada criada no modo de ação",()->componente(tela,PainelAventura.class)!=null);
        naInterface(()->{
            aventura=componente(tela,PainelAventura.class);
            mundo().definirArquivoSave(saveTemporario.resolve("robot.properties"));
            return null;
        });
        esperar("foco na aventura",aventura::isFocusOwner);
        for(int pagina=0;pagina<3;pagina++)tecla(KeyEvent.VK_ENTER);
        esperar("introdução concluída",()->!mundo().isIntroducao());
        robot.keyPress(KeyEvent.VK_D);
        try{
            fotoQuando("02-movimento",()->mundo().getCorpo().x>260&&mundo().getCorpo().vx>180);
            esperar("movimento até 350",()->mundo().getCorpo().x>=350);
        }finally{robot.keyRelease(KeyEvent.VK_D);}
        esperar("frenagem inicial",()->Math.abs(mundo().getCorpo().vx)<.01);
        for(int golpe=1;golpe<=3;golpe++){
            tecla(KeyEvent.VK_J);
            int esperado=golpe;
            fotoQuando("03-leve-"+golpe,()->mundo().getCombo()==esperado&&mundo().isAtaqueAtivo());
            fimDoGolpe();
        }
        tecla(KeyEvent.VK_F);
        fotoQuando("04-forte-preparacao",()->mundo().isAtaqueForte()
                &&mundo().getAtaqueTempo()>.09&&mundo().getAtaqueTempo()<mundo().getPreparacaoAtaque());
        fotoQuando("05-forte-execucao",()->mundo().isAtaqueForte()&&mundo().isAtaqueAtivo());
        fimDoGolpe();
        double xDash=naInterface(()->mundo().getCorpo().x);
        robot.keyPress(KeyEvent.VK_SHIFT);
        try{fotoQuando("06-dash",()->mundo().getEsquiva()>0&&mundo().getInvulneravel()==0
                &&mundo().getCorpo().x>xDash+10);}
        finally{robot.keyRelease(KeyEvent.VK_SHIFT);}
        esperar("fim do dash",()->mundo().getEsquiva()==0);
        // A placa é alcançada andando, sem alterar posição ou carregar outro save.
        robot.keyPress(KeyEvent.VK_SHIFT);
        try{andarAte(2225,KeyEvent.VK_D);}finally{robot.keyRelease(KeyEvent.VK_SHIFT);}
        esperar("placa da floresta ao alcance",()->{
            RegiaoEldoria.Ponto p=mundo().pontoProximo();return p!=null&&p.id().equals("saida0");
        });
        tecla(KeyEvent.VK_E);
        esperar("transição natural para floresta",()->mundo().getMapa().id()==1);
        esperar("posição de chegada estabilizada",()->mundo().getCorpo().noChao);
        MundoAcao.Inimigo primeiro=naInterface(()->mundo().getInimigos().get(0));
        double origem=naInterface(()->primeiro.corpo.x);
        andarAte(340,KeyEvent.VK_D);
        esperar("inimigo persegue herói",()->primeiro.corpo.x<origem-20
                &&primeiro.estado==MundoAcao.EstadoIA.PERSEGUICAO);
        foto("07-perseguicao");
        fotoQuando("08-inimigo-preparacao",()->primeiro.estado==MundoAcao.EstadoIA.PREPARACAO
                &&Math.abs(primeiro.corpo.vx)<.01);
        System.out.printf(java.util.Locale.ROOT,"IA parou a %.1f unidades do herói.%n",
                naInterface(()->Math.abs(primeiro.corpo.centroX()-mundo().getCorpo().centroX())));
        tecla(KeyEvent.VK_J);
        fotoQuando("09-impacto",()->primeiro.clarão>0);
        fimDoGolpe();
        naInterface(()->{tela.setSize(960,650);return null;});
        esperar("layout após redimensionamento",()->aventura.getWidth()>0&&tela.getWidth()==960);
        tecla(KeyEvent.VK_ESCAPE);
        cliqueLogico(424,288);
        double antes=naInterface(()->mundo().getCorpo().x);
        robot.keyPress(KeyEvent.VK_A);
        try{esperar("mouse retomou jogo após resize",()->mundo().getCorpo().x<antes-15);}
        finally{robot.keyRelease(KeyEvent.VK_A);}
        foto("10-redimensionamento");
        tecla(KeyEvent.VK_F11);
        esperar("tela cheia",()->tela.getGraphicsConfiguration().getDevice().getFullScreenWindow()==tela);
        tecla(KeyEvent.VK_F11);
        esperar("retorno da tela cheia",()->tela.getGraphicsConfiguration().getDevice().getFullScreenWindow()!=tela);
        System.out.println("OK: "+verificacoes+" estados observados por Robot. Capturas em "+capturas.toAbsolutePath());
    }

    public static void main(String[] args)throws Exception{
        Throwable falha=null;
        try{executar();}
        catch(Throwable erro){
            falha=erro;
            System.err.println("Falha na etapa "+etapa);
            if(tela!=null&&capturas!=null)try{foto("falha");}catch(Exception captura){erro.addSuppressed(captura);}
            erro.printStackTrace();
        }finally{
            if(robot!=null){
                for(int tecla:new int[]{KeyEvent.VK_A,KeyEvent.VK_D,KeyEvent.VK_J,KeyEvent.VK_F,
                        KeyEvent.VK_SHIFT,KeyEvent.VK_ENTER,KeyEvent.VK_ESCAPE,KeyEvent.VK_F11})
                    robot.keyRelease(tecla);
                robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
            }
            if(tela!=null)naInterface(()->{tela.dispose();return null;});
            if(saveTemporario!=null){
                try(var arquivos=Files.list(saveTemporario)){
                    for(Path p:arquivos.toList())Files.deleteIfExists(p);
                }
                Files.deleteIfExists(saveTemporario);
            }
        }
        if(falha!=null)System.exit(1);
    }
}
