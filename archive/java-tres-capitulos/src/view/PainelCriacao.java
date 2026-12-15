package view;

import controller.GerenciadorJogo;
import view.component.BotaoPixel;
import view.util.AssetManager;
import view.util.Estilo;
import view.util.PixelFont;
import view.util.Sprites;
import view.util.AtlasPersonagem;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Criação do herói: nome, classe e início da jornada. */
public class PainelCriacao extends JPanel {

    private final TelaPrincipal tela;
    private final GerenciadorJogo jogo;
    private final JTextField campoNome;
    private final CartaoClasse cartaoGuerreiro;
    private final CartaoClasse cartaoMago;
    private final javax.swing.Timer animacao;
    private double tempoPreview;

    private GerenciadorJogo.Classe selecionada = GerenciadorJogo.Classe.GUERREIRO;

    public PainelCriacao(TelaPrincipal tela, GerenciadorJogo jogo) {
        this.tela = tela;
        this.jogo = jogo;

        setLayout(null);
        setFocusable(true);

        campoNome = new JTextField("Herói");
        campoNome.setBounds(340, 174, 280, 38);
        campoNome.setBackground(Estilo.FUNDO_CAIXA);
        campoNome.setForeground(Estilo.CREME);
        campoNome.setCaretColor(Estilo.OURO);
        campoNome.setFont(new Font("Monospaced", Font.BOLD, 20));
        campoNome.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Estilo.OURO, 3),
                BorderFactory.createEmptyBorder(3, 10, 3, 10)));
        campoNome.addActionListener(e -> iniciar());
        add(campoNome);

        cartaoGuerreiro = new CartaoClasse(GerenciadorJogo.Classe.GUERREIRO,
                () -> selecionar(GerenciadorJogo.Classe.GUERREIRO),
                () -> selecionar(GerenciadorJogo.Classe.MAGO));
        cartaoGuerreiro.setBounds(70, 222, 380, 286);
        add(cartaoGuerreiro);

        cartaoMago = new CartaoClasse(GerenciadorJogo.Classe.MAGO,
                () -> selecionar(GerenciadorJogo.Classe.MAGO),
                () -> selecionar(GerenciadorJogo.Classe.GUERREIRO));
        cartaoMago.setBounds(510, 222, 380, 286);
        add(cartaoMago);

        BotaoPixel iniciar = new BotaoPixel("INICIAR JORNADA", this::iniciar, 240, 48);
        iniciar.setBounds(270, 524, 240, 48);
        add(iniciar);

        BotaoPixel voltar = new BotaoPixel("VOLTAR", this::voltarMenu, 160, 48);
        voltar.setBounds(530, 524, 160, 48);
        add(voltar);

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke("ESCAPE"), "voltar");
        getActionMap().put("voltar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    voltarMenu();
                }
            }
        });

        selecionar(GerenciadorJogo.Classe.GUERREIRO);
        animacao = new javax.swing.Timer(40, e -> {tempoPreview += .04; repaint();});
        animacao.setCoalesce(true);
        addHierarchyListener(e -> {
            if (isShowing()) animacao.start(); else animacao.stop();
        });
    }

    /** Chamado pela TelaPrincipal ao exibir a tela. */
    public void aoExibir() {
        campoNome.requestFocusInWindow();
        campoNome.selectAll();
        repaint();
    }

    private void selecionar(GerenciadorJogo.Classe classe) {
        selecionada = classe;
        cartaoGuerreiro.setSelecionado(classe == GerenciadorJogo.Classe.GUERREIRO);
        cartaoMago.setSelecionado(classe == GerenciadorJogo.Classe.MAGO);
        repaint();
    }

    private void iniciar() {
        jogo.iniciarJornada(selecionada, campoNome.getText());
        tela.mostrarMapa();
    }

    void controle(int pressionados) {
        if ((pressionados & view.util.ControleXInput.ESQUERDA) != 0) selecionar(GerenciadorJogo.Classe.GUERREIRO);
        if ((pressionados & view.util.ControleXInput.DIREITA) != 0) selecionar(GerenciadorJogo.Classe.MAGO);
        if ((pressionados & view.util.ControleXInput.A) != 0) iniciar();
        else if ((pressionados & view.util.ControleXInput.B) != 0) voltarMenu();
    }

    private void voltarMenu() {
        jogo.reiniciar();
        tela.mostrarMenu();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            AssetManager.preparar(g2);
            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new java.awt.GradientPaint(0,0,new Color(12,22,38),w,h,new Color(36,28,48)));
            g2.fillRect(0,0,w,h);
            g2.setColor(new Color(154,173,216,18));
            for(int k=0;k<16;k++)g2.drawOval(w/2-90-k*24,250-k*24,180+k*48,180+k*48);
            Estilo.vinheta(g2, w, h);

            g2.setColor(new Color(0, 0, 0, 90));
            g2.fillRect(0, 0, w, 118);
            g2.setColor(Estilo.OURO_ESCURO);
            g2.fillRect(0, 118, w, 3);

            g2.setColor(new Color(0, 0, 0, 100));
            g2.fillRect((w - 384) / 2 + 7, 21, 384, 96);
            if (tela.isModoAcao()) {
                PixelFont.desenharCentralizado(g2, "ECOS DO VEU", w / 2, 42, 4,
                        Estilo.OURO_CLARO, Estilo.PRETO);
                PixelFont.desenharCentralizado(g2, "A GUERRA DOS TREZE SELOS", w / 2, 84, 1,
                        Estilo.CREME, Estilo.PRETO);
            } else AssetManager.desenhar(g2, Sprites.TITULO,
                    (w - 384) / 2, 14, 384, 96);

            g2.setColor(new Color(0, 0, 0, 100));
            g2.fillRect(345, 179, 280, 38);

            PixelFont.desenharCentralizado(g2,
                    "ESCOLHA SUA CLASSE E UM NOME PARA O HEROI",
                    w / 2, 128, 1, Estilo.CREME, Estilo.PRETO);
            PixelFont.desenharCentralizado(g2, "NOME DO HEROI",
                    w / 2, 156, 1, Estilo.OURO_CLARO, Estilo.PRETO);

            g2.setColor(Estilo.OURO_ESCURO);
            g2.fillRect(40, 540, w - 80, 2);

            PixelFont.desenharCentralizado(g2,
                    "ENTER NO CAMPO DE NOME INICIA A JORNADA",
                    w / 2, 584, 1, Estilo.CREME, Estilo.PRETO);
        } finally {
            g2.dispose();
        }
    }

    /** Cartão clicável com sprite, descrição e atributos de uma classe. */
    private final class CartaoClasse extends JComponent {

        private final GerenciadorJogo.Classe classe;
        private final Runnable aoSelecionar;
        private final Runnable aoAlternar;
        private boolean selecionado;

        CartaoClasse(GerenciadorJogo.Classe classe, Runnable aoSelecionar,
                     Runnable aoAlternar) {
            this.classe = classe;
            this.aoSelecionar = aoSelecionar;
            this.aoAlternar = aoAlternar;
            setOpaque(false);
            setFocusable(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(340, 274));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    requestFocusInWindow();
                    selecionar();
                }
            });
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    selecionar();
                }
            });

            getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("LEFT"), "alternar");
            getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("RIGHT"), "alternar");
            getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "selecionar");
            getActionMap().put("alternar", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    aoAlternar.run();
                    (classe == GerenciadorJogo.Classe.GUERREIRO ? cartaoMago : cartaoGuerreiro).requestFocusInWindow();
                }
            });
            getActionMap().put("selecionar", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    selecionar();
                }
            });
        }

        private void selecionar() {
            aoSelecionar.run();
        }

        void setSelecionado(boolean selecionado) {
            this.selecionado = selecionado;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                AssetManager.preparar(g2);
                int w = getWidth();
                int h = getHeight();
                Color fundo = selecionado ? new Color(28, 40, 34) : new Color(18, 26, 40);
                Estilo.painelZelda(g2, 0, 0, w, h, fundo);

                if (selecionado) {
                    g2.setColor(new Color(240, 198, 75, 22));
                    g2.fillRect(9, 9, w - 18, h - 18);
                    g2.setColor(Estilo.OURO_CLARO);
                    g2.drawRect(2, 2, w - 5, h - 5);
                }

                Estilo.sombraProjetada(g2, w / 2, 140, 92);
                if (tela.isModoAcao()) {
                    boolean mago = classe == GerenciadorJogo.Classe.MAGO;
                    double ciclo = tempoPreview % 6;
                    int linha = selecionado && ciclo > 4 ? 2 : 0;
                    int coluna = linha == 0 ? (int)(tempoPreview*5)%8
                            : mago ? view.util.AnimadorPersonagem.colunaConjuracao(true,false,(ciclo-4)%.62)
                            : view.util.AnimadorPersonagem.colunaAtaque(1,(ciclo-4)%.42);
                    AtlasPersonagem.obter(mago).desenhar(g2,linha,coluna,w/2,145,1,1.72,1);
                } else AssetManager.desenhar(g2, Sprites.daClasse(classe),
                        w / 2 - 64, 16, 128, 128);

                g2.setColor(selecionado ? Estilo.OURO_CLARO : Estilo.CREME);
                g2.setFont(new Font("Serif",Font.BOLD,23));
                g2.drawString(classe.getNome(),(w-g2.getFontMetrics().stringWidth(classe.getNome()))/2,174);

                Estilo.textoQuebrado(g2, classe.getDescricao(), 24, 194, w - 48,
                        Estilo.TEXTO, Estilo.FONTE_PEQUENA, 17);

                String atributos = "VIDA " + classe.getVidaBase()
                        + "   ATQ " + classe.getAtaqueBase()
                        + "   DEF " + classe.getDefesaBase();
                PixelFont.desenharCentralizado(g2, atributos, w / 2, h - 62, 1,
                        Estilo.OURO_CLARO, Estilo.PRETO);
                if (classe.getManaBase() > 0) {
                    PixelFont.desenharCentralizado(g2, "MANA " + classe.getManaBase(),
                            w / 2, h - 43, 1, Estilo.AZUL, Estilo.PRETO);
                } else {
                    PixelFont.desenharCentralizado(g2, "FURIA AO ATACAR",
                            w / 2, h - 43, 1, Estilo.LARANJA, Estilo.PRETO);
                }
                g2.setFont(new Font("SansSerif",Font.PLAIN,12));
                g2.setColor(new Color(187,200,217));
                String habilidades=classe==GerenciadorJogo.Classe.MAGO
                        ? "Arcano · Fogo · Gelo · Meditação" : "Espada · Combo · Defesa · Fúria";
                g2.drawString(habilidades,(w-g2.getFontMetrics().stringWidth(habilidades))/2,h-17);
            } finally {
                g2.dispose();
            }
        }
    }
}
