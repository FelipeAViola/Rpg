package view;

import controller.GerenciadorJogo;
import exception.TratadorDeErros;
import view.component.DialogoPixel;
import view.util.AssetManager;
import view.util.ControleXInput;
import view.util.Sprites;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/**
 * Janela principal do jogo. Um {@link CardLayout} alterna entre as telas
 * (menu, criação, mapa, batalha, status e fim de jogo).
 */
public class TelaPrincipal extends JFrame {

    public static final int LARGURA = 960;
    public static final int ALTURA = 600;

    private static final String CARD_MENU = "menu";
    private static final String CARD_CRIACAO = "criacao";
    private static final String CARD_MAPA = "mapa";
    private static final String CARD_BATALHA = "batalha";
    private static final String CARD_STATUS = "status";
    private static final String CARD_FIM = "fim";

    private final CardLayout cards = new CardLayout();
    private final JPanel raiz = new JPanel(cards);
    private final GerenciadorJogo jogo = new GerenciadorJogo();

    private final PainelMenu menu;
    private final PainelCriacao criacao;
    private final PainelMapa mapa;
    private final PainelBatalha batalha;
    private final PainelStatus status;
    private final PainelGameOver gameOver;
    private final PainelAventura aventura;
    private final PainelInicioEcos inicioEcos;
    private boolean modoAcao = true;
    private boolean dificil;
    private final ControleXInput controle = new ControleXInput();
    private final javax.swing.Timer leituraControle = new javax.swing.Timer(16, e -> atualizarControle());
    private int controleAnterior = -1;

    public TelaPrincipal() {
        super("Ecos do Veu - A Guerra dos Treze Selos");

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(true);
        setMinimumSize(new Dimension(960, 580));
        try {
            setIconImage(AssetManager.get(Sprites.PLAYER));
        } catch (RuntimeException ignorado) {
            // sem ícone a janela continua funcionando
        }

        raiz.setPreferredSize(new Dimension(1280, 720));
        raiz.setBackground(Color.BLACK);

        menu = new PainelMenu(this, jogo);
        criacao = new PainelCriacao(this, jogo);
        mapa = new PainelMapa(this, jogo);
        batalha = new PainelBatalha(this, jogo);
        status = new PainelStatus(this, jogo);
        gameOver = new PainelGameOver(this, jogo);
        aventura = new PainelAventura(this);
        inicioEcos = new PainelInicioEcos(this);
        raiz.add(aventura, "aventura");
        raiz.add(inicioEcos, "inicioEcos");

        adicionarLegado(menu, CARD_MENU);
        adicionarLegado(criacao, CARD_CRIACAO);
        adicionarLegado(mapa, CARD_MAPA);
        adicionarLegado(batalha, CARD_BATALHA);
        adicionarLegado(status, CARD_STATUS);
        adicionarLegado(gameOver, CARD_FIM);

        setContentPane(raiz);
        pack();
        setLocationRelativeTo(null);
        getRootPane().getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(javax.swing.KeyStroke.getKeyStroke("F11"), "telaCheia");
        getRootPane().getActionMap().put("telaCheia", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                java.awt.GraphicsDevice dispositivo = getGraphicsConfiguration().getDevice();
                if (dispositivo.getFullScreenWindow() == TelaPrincipal.this) {
                    dispositivo.setFullScreenWindow(null);
                } else dispositivo.setFullScreenWindow(TelaPrincipal.this);
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                inicioEcos.requestFocusInWindow();
                leituraControle.start();
            }
            @Override public void windowClosed(WindowEvent e) {
                leituraControle.stop(); controle.close();
                aventura.encerrar(); menu.encerrar(); mapa.encerrar(); batalha.encerrar();
            }
        });

        mostrarInicioEcos();
    }

    // ------------------------------------------------------------------
    // Navegação entre telas
    // ------------------------------------------------------------------

    public void mostrarMenu() {
        if (modoAcao) { mostrarInicioEcos(); return; }
        cards.show(raiz, CARD_MENU);
        menu.aoExibir();
    }

    public void mostrarCriacao() {
        mapa.reiniciarVisual();
        cards.show(raiz, CARD_CRIACAO);
        criacao.aoExibir();
    }

    public void mostrarMapa() {
        if (modoAcao) { jogo.getMundoAcao().setDificil(dificil); continuarAventura(); return; }
        cards.show(raiz, CARD_MAPA);
        mapa.aoExibir();
    }

    public void mostrarBatalha(List<String> mensagens) {
        cards.show(raiz, CARD_BATALHA);
        batalha.aoExibir(mensagens);
    }

    public void mostrarStatus() {
        cards.show(raiz, CARD_STATUS);
        status.aoExibir();
    }

    public void mostrarGameOver(boolean vitoria) {
        cards.show(raiz, CARD_FIM);
        gameOver.aoExibir(vitoria);
    }

    // ------------------------------------------------------------------
    // Alertas amigáveis (sem stacktrace para o jogador)
    // ------------------------------------------------------------------

    /** Mostra a mensagem amigável de uma exceção do pacote exception. */
    public void mostrarErro(Exception e) {
        DialogoPixel.mostrar(this, "ATENCAO", TratadorDeErros.mensagemAmigavel(e));
    }

    /** Mostra um aviso simples dentro do estilo 8-bits do jogo. */
    public void mostrarAviso(String titulo, String mensagem) {
        DialogoPixel.mostrar(this, titulo, mensagem);
    }

    public GerenciadorJogo getJogo() {
        return jogo;
    }

    public void novaAventura(boolean dificuldade) { modoAcao = true; dificil = dificuldade; mostrarCriacao(); }
    public void continuarAventura() { modoAcao = true; cards.show(raiz, "aventura"); aventura.aoExibir(jogo.getMundoAcao()); }
    public void mostrarInicioEcos() { cards.show(raiz, "inicioEcos"); inicioEcos.aoExibir(); }
    public void abrirClassico() { modoAcao = false; mostrarMenu(); }
    public boolean isModoAcao() { return modoAcao; }
    private void atualizarControle() {
        int estado=controle.estado();
        if(!isFocused()||estado<0){
            controleAnterior=-1;
            if(aventura.isShowing())aventura.controle(0,0,0,false);
            return;
        }
        int pressionados=controleAnterior<0?0:estado&~controleAnterior;
        int soltos=controleAnterior<0?0:controleAnterior&~estado;
        controleAnterior=estado;
        if(aventura.isShowing())aventura.controle(estado,pressionados,soltos,true);
        else if(inicioEcos.isShowing())inicioEcos.controle(pressionados);
        else if(modoAcao&&criacao.isShowing())criacao.controle(pressionados);
    }
    private void adicionarLegado(JPanel painel, String nome) {
        // Os paineis antigos posicionam controles em coordenadas fixas.
        // GridBagLayout precisa deste tamanho para nao reduzi-los a 1x1.
        painel.setPreferredSize(new Dimension(LARGURA, ALTURA));
        JPanel moldura = new JPanel(new java.awt.GridBagLayout());
        moldura.setBackground(Color.BLACK); moldura.add(painel); raiz.add(moldura, nome);
    }
}
