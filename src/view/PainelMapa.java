package view;

import controller.GerenciadorJogo;
import view.component.HudJogador;
import view.util.AssetManager;
import view.util.Estilo;
import view.util.Sprites;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** Exploracao livre com as mesmas regras de combate por turnos do controlador. */
public class PainelMapa extends JPanel {
    private final TelaPrincipal tela;
    private final GerenciadorJogo jogo;
    private final Set<String> teclas = new HashSet<>();
    private final java.util.List<String> diario = new ArrayList<>();
    private final Rectangle[] obstaculos = {
        new Rectangle(260, 190, 90, 52), new Rectangle(430, 378, 110, 44),
        new Rectangle(710, 170, 70, 55)
    };
    private double x = 150, y = 300;
    private double ex = 670, ey = 300;
    private int sala = -1, efeito, danoInimigo, danoRecebido;
    private long ultimaAcao, ultimoQuadro;
    private String aviso = "Explore o caminho. Aproxime-se do portal e pressione E.";
    private boolean especial;
    private int local, destino = 0, acaoVisual;
    private boolean atlas;
    private final Set<String> descobertas = new HashSet<>();
    private double origemX, origemY, alvoX, alvoY, direcao = 1;
    private long inicioEfeito;
    private String spriteAlvo;
    private int tamanhoAlvo;
    private boolean encerrando;
    private final Timer loop;

    public PainelMapa(TelaPrincipal tela, GerenciadorJogo jogo) {
        this.tela = tela;
        this.jogo = jogo;
        setLayout(null);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        setBackground(new Color(11, 23, 29));
        HudJogador hud = new HudJogador(jogo);
        hud.setBounds(0, 0, 960, 92);
        add(hud);
        String[] movimentos = {"W", "A", "S", "D", "UP", "LEFT", "DOWN", "RIGHT"};
        for (String tecla : movimentos) {
            ligar("pressed " + tecla, () -> teclas.add(tecla));
            ligar("released " + tecla, () -> teclas.remove(tecla));
        }
        ligar("pressed SPACE", () -> agir(0));
        ligar("pressed Q", () -> agir(1));
        ligar("pressed R", () -> agir(2));
        ligar("pressed M", () -> agir(3));
        ligar("pressed F", () -> agir(4));
        ligar("pressed H", () -> agir(5));
        ligar("pressed E", this::interagir);
        ligar("pressed TAB", () -> { atlas = !atlas; teclas.clear(); });
        for (int i = 0; i < MundoVisual.LOCAIS.length; i++) {
            final int indice = i;
            ligar("pressed " + (i + 1), () -> { if (atlas) destino = indice; });
        }
        ligar("pressed ENTER", () -> { if (atlas) viajar(destino); });
        ligar("pressed I", () -> {
            if (jogo.getEstado() == GerenciadorJogo.Estado.EXPLORACAO) tela.mostrarStatus();
            else aviso = "Termine o combate para abrir o inventario. H usa um item.";
        });
        ligar("pressed ESCAPE", () -> {
            teclas.clear();
            int escolha = JOptionPane.showConfirmDialog(this,
                    "Voltar ao menu e encerrar esta jornada?", "Pausado", JOptionPane.YES_NO_OPTION);
            if (escolha == JOptionPane.YES_OPTION) { jogo.reiniciar(); tela.mostrarMenu(); }
        });
        loop = new Timer(16, e -> atualizar());
        addHierarchyListener(e -> {
            if (isShowing()) loop.start();
            else { teclas.clear(); loop.stop(); }
        });
    }

    public void encerrar() { loop.stop(); teclas.clear(); }

    private void ligar(String tecla, Runnable acao) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(tecla), tecla);
        getActionMap().put(tecla, new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) acao.run();
            }
        });
    }

    public void aoExibir() {
        teclas.clear();
        if (sala != jogo.getSalaAtual()) {
            sala = jogo.getSalaAtual(); x = 150; y = 300; ex = 670; ey = 300;
            if (sala == 0 && jogo.getXp() == 0 && jogo.getInventario().size() == 2 && diario.isEmpty()) {
                local = 0; descobertas.clear();
                aviso = "Bem-vindo! E conversa e recolhe memorias. TAB abre o atlas de viagem.";
            }
        }
        ultimoQuadro = System.nanoTime();
        requestFocusInWindow();
        repaint();
    }

    public void reiniciarVisual() {
        sala = -1; diario.clear(); descobertas.clear(); teclas.clear();
        local = 0; atlas = false; efeito = 0; inicioEfeito = 0;
        ultimaAcao = 0; encerrando = false;
    }

    private void atualizar() {
        long agora = System.nanoTime();
        double dt = Math.min(0.04, (agora - ultimoQuadro) / 1e9);
        ultimoQuadro = agora;
        if (!isShowing() || !tela.isFocused() || atlas || encerrando || jogo.getEstado() == GerenciadorJogo.Estado.MENU) {
            teclas.clear(); repaint(); return;
        }
        double dx = (tem("D", "RIGHT") ? 1 : 0) - (tem("A", "LEFT") ? 1 : 0);
        double dy = (tem("S", "DOWN") ? 1 : 0) - (tem("W", "UP") ? 1 : 0);
        double modulo = Math.hypot(dx, dy);
        if (modulo > 0) {
            if (dx != 0) direcao = Math.signum(dx);
            dx = dx / modulo * 205 * dt; dy = dy / modulo * 205 * dt;
            if (livre(x + dx, y)) x += dx;
            if (livre(x, y + dy)) y += dy;
        }
        if (jogo.getEstado() == GerenciadorJogo.Estado.BATALHA) {
            double distancia = Math.hypot(x - ex, y - ey);
            if (distancia > 74) {
                double nx = ex + (x - ex) / distancia * 75 * dt;
                double ny = ey + (y - ey) / distancia * 75 * dt;
                if (livre(nx, ey)) ex = nx;
                if (livre(ex, ny)) ey = ny;
            }
        }
        efeito = Math.max(0, 48 - (int)((System.currentTimeMillis() - inicioEfeito) / 16));
        repaint();
    }

    private boolean tem(String a, String b) { return teclas.contains(a) || teclas.contains(b); }
    private boolean livre(double px, double py) {
        if (px < 45 || px > 915 || py < 174 || py > 462) return false;
        Rectangle corpo = new Rectangle((int) px - 14, (int) py - 10, 28, 22);
        for (Rectangle r : obstaculos) if (r.intersects(corpo)) return false;
        return true;
    }

    private void avancar() {
        if (jogo.getEstado() != GerenciadorJogo.Estado.EXPLORACAO) {
            aviso = "Derrote o inimigo ou tente fugir com F para liberar o portal."; return;
        }
        if (Math.hypot(x - 875, y - 315) > 75) {
            aviso = "Caminhe ate o portal luminoso a direita. E para atravessar."; return;
        }
        registrar(jogo.avancar());
        sala = jogo.getSalaAtual(); x = 110; y = 310; ex = 670; ey = 300; efeito = 0;
        aviso = jogo.getEstado() == GerenciadorJogo.Estado.BATALHA
                ? "Aproxime-se do inimigo e ataque! Cada acao concede uma resposta."
                : "Bau recolhido! Consulte o inventario com I ou siga pelo portal.";
    }

    private void viajar(int escolhido) {
        if (jogo.getEstado() == GerenciadorJogo.Estado.BATALHA || efeito > 0) {
            aviso = "Conclua o encontro antes de viajar."; atlas = false; return;
        }
        local = escolhido; atlas = false; teclas.clear();
        x = 150; y = 320; efeito = 0;
        aviso = "Explorando " + MundoVisual.LOCAIS[local] + ". E interage; TAB escolhe outra regiao.";
        repaint();
    }

    private void interagir() {
        if (atlas || encerrando || efeito > 0) return;
        if (local == 2 && Math.hypot(x - 875, y - 315) < 75) { avancar(); return; }
        for (int i = 0; i < MundoVisual.PONTOS.length; i++) {
            Point ponto = MundoVisual.PONTOS[i];
            if (ponto.distance(x, y) < 65) {
                if (i == 0) aviso = MundoVisual.OBJETOS[local][0];
                else if (descobertas.add(local + ":" + i)) {
                    aviso = "Memoria descoberta: " + MundoVisual.OBJETOS[local][i] + ". Registrada no atlas!";
                    diario.add(aviso);
                } else aviso = "Voce ja registrou esta descoberta no atlas.";
                if (descobertas.size() == 12) aviso = "Atlas completo! As doze memorias do reino foram encontradas.";
                return;
            }
        }
        aviso = "Aproxime-se de um habitante ou objeto brilhante. TAB abre os destinos.";
    }

    private void agir(int tipo) {
        if (atlas || encerrando) return;
        long agora = System.currentTimeMillis();
        if (agora - ultimaAcao < 800) return;
        boolean batalha = jogo.getEstado() == GerenciadorJogo.Estado.BATALHA;
        if (!batalha && tipo != 5) { aviso = "Nenhum inimigo nesta sala. Explore e siga pelo portal."; return; }
        if (batalha && tipo <= 2 && Math.hypot(x - ex, y - ey) > (jogo.isMago() ? 240 : 112)) {
            aviso = "Fora de alcance! Aproxime-se para atacar."; return;
        }
        ultimaAcao = agora;
        int vida = jogo.getVida(), vidaInimigo = jogo.getVidaInimigo();
        try {
            GerenciadorJogo.Resultado resultado;
            switch (tipo) {
                case 0: resultado = jogo.atacar(); break;
                case 1: resultado = jogo.usarHabilidade(); break;
                case 2: resultado = jogo.golpeDeSangue(); break;
                case 3: resultado = jogo.meditar(); break;
                case 4: resultado = jogo.fugir(); break;
                default:
                    int indice = jogo.getIndicePrimeiroItemUtil();
                    if (indice < 0) { aviso = "Nenhum item util agora. Confira sua mochila com I."; return; }
                    resultado = jogo.usarItem(indice);
            }
            danoInimigo = Math.max(0, vidaInimigo - jogo.getVidaInimigo());
            danoRecebido = Math.max(0, vida - jogo.getVida());

            if (resultado.isTurnoConsumido()) {
                efeito = 48; inicioEfeito = agora; especial = tipo == 1 || tipo == 2;
                acaoVisual = tipo; origemX = x; origemY = y; alvoX = ex; alvoY = ey;
                spriteAlvo = Sprites.doInimigo(jogo.getTipoInimigo());
                tamanhoAlvo = jogo.isBatalhaDeChefe() ? 110 : jogo.getSalaAtual() >= 3 ? 88 : 68;
            }
            registrar(resultado);
        } catch (Exception e) { aviso = e.getMessage(); }
        repaint();
    }

    private void registrar(GerenciadorJogo.Resultado resultado) {
        diario.addAll(resultado.getMensagens());
        while (diario.size() > 30) diario.remove(0);
        if (!resultado.getMensagens().isEmpty()) aviso = resultado.getMensagens().get(0);
        if (resultado.getEstado() == GerenciadorJogo.Estado.DERROTA || resultado.getEstado() == GerenciadorJogo.Estado.FIM_DA_JORNADA) {
            encerrando = true;
            Timer fim = new Timer(900, e -> { encerrando = false; tela.mostrarGameOver(resultado.getEstado() == GerenciadorJogo.Estado.FIM_DA_JORNADA); });
            fim.setRepeats(false); fim.start();
        }
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D p = (Graphics2D) g.create();
        AssetManager.preparar(p);
        MundoVisual.desenhar(p, local, jogo.getSalaAtual(), System.currentTimeMillis() / 1000.0);
        for (Rectangle r : obstaculos) {
            p.setColor(new Color(24, 35, 42)); p.fillRoundRect(r.x, r.y, r.width, r.height, 18, 18);
            p.setColor(new Color(87, 108, 101)); p.fillRoundRect(r.x + 4, r.y, r.width - 8, 13, 12, 12);
        }
        boolean batalha = jogo.getEstado() == GerenciadorJogo.Estado.BATALHA;
        p.setColor(new Color(7, 16, 24, 225)); p.fillRoundRect(22, 105, 916, 44, 12, 12);
        texto(p, local == 2 ? jogo.getNomeSala(jogo.getSalaAtual()) : MundoVisual.LOCAIS[local], 38, 133, 19, new Color(246, 220, 152));
        texto(p, "MEMORIAS " + descobertas.size() + "/12  |  TAB ATLAS", 647, 132, 13, Color.WHITE);
        desenharDescobertas(p);
        if (local == 2) {
        p.setColor(batalha ? new Color(125, 74, 65) : new Color(86, 217, 185));
        p.setStroke(new BasicStroke(5)); p.drawOval(850, 273, 50, 82);
        p.setColor(new Color(83, 220, 184, batalha ? 18 : 65)); p.fillOval(850, 273, 50, 82);
        texto(p, batalha ? "BLOQUEADO" : "E  SEGUIR", 828, 378, 13, Color.WHITE);
        }
        if (batalha) {
            int tamanho = jogo.isBatalhaDeChefe() ? 110 : jogo.getSalaAtual() >= 3 ? 88 : 68;
            personagem(p, Sprites.doInimigo(jogo.getTipoInimigo()), ex, ey, tamanho);
            Estilo.barra(p, (int) ex - 48, (int) ey - tamanho - 20, 96, 9,
                    jogo.getVidaInimigo() / (double) Math.max(1, jogo.getVidaTotalInimigo()), Estilo.VERMELHO, Estilo.VERMELHO_ESCURO);
            texto(p, jogo.getNomeInimigo() + " " + jogo.getVidaInimigo(), (int) ex - 48, (int) ey - tamanho - 27, 12, Color.WHITE);
            p.setColor(new Color(240, 130, 100, 100)); p.drawOval((int) ex - 42, (int) ey - 18, 84, 36);
            if (jogo.getSalaAtual() >= 3) {
                texto(p, "GUARDIAO: " + jogo.getNomeInimigo(), 320, 168, 17, new Color(255, 169, 123));
                Estilo.barra(p, 320, 175, 320, 10, jogo.getVidaInimigo() / (double)Math.max(1, jogo.getVidaTotalInimigo()), Estilo.VERMELHO, Estilo.VERMELHO_ESCURO);
            }
        }
        double passo = tem("W", "UP") || tem("S", "DOWN") || tem("A", "LEFT") || tem("D", "RIGHT")
                ? Math.sin(System.currentTimeMillis() / 75.0) * 3 : 0;
        double impulso = efeito > 0 && acaoVisual <= 2 && !jogo.isMago() ? Math.sin((48 - efeito) / 48.0 * Math.PI) * 22 : 0;
        double angulo = Math.atan2(alvoY - origemY, alvoX - origemX);
        Graphics2D heroi = (Graphics2D)p.create();
        heroi.translate(x + Math.cos(angulo) * impulso, y + passo + Math.sin(angulo) * impulso);
        heroi.rotate(efeito > 0 && !jogo.isMago() ? Math.sin((48 - efeito) / 48.0 * Math.PI * 2) * .14 : 0, 0, -20);
        if (direcao < 0) heroi.scale(-1, 1);
        personagem(heroi, Sprites.daClasse(jogo.getClasseJogador()), 0, 0, 64);
        heroi.dispose();
        p.setColor(new Color(106, 235, 214, 160)); p.drawOval((int) x - 20, (int) y - 7, 40, 16);
        if (efeito > 0) desenharEfeito(p, batalha);
        p.setColor(new Color(8, 16, 24, 245)); p.fillRect(0, 492, 960, 108);
        p.setColor(new Color(172, 143, 81)); p.fillRect(0, 492, 960, 2);
        texto(p, aviso, 22, 515, 13, new Color(250, 221, 156));
        int inicio = Math.max(0, diario.size() - 2);
        for (int i = inicio; i < diario.size(); i++) texto(p, diario.get(i), 22, 535 + (i - inicio) * 16, 12, new Color(178, 198, 205));
        texto(p, "WASD / SETAS  mover    ESPACO  atacar    Q  habilidade    R  sangue    H  item", 22, 578, 13, Color.WHITE);
        texto(p, "E interagir   TAB atlas / viajar   I mochila   M meditar   F fugir   ESC menu", 22, 595, 12, new Color(134, 177, 182));
        if (atlas) desenharAtlas(p);
        p.dispose();
    }

    private void desenharDescobertas(Graphics2D p) {
        for (int i = 0; i < MundoVisual.PONTOS.length; i++) {
            Point ponto = MundoVisual.PONTOS[i];
            if (i > 0 && descobertas.contains(local + ":" + i)) continue;
            int px = ponto.x, py = ponto.y;
            if (i == 0) {
                personagem(p, Sprites.PLAYER, px, py, 44);
                texto(p, local == 2 ? "MARCO" : "HABITANTE", px - 32, py - 49, 11, Color.WHITE);
            } else {
                int pulso = (int)(Math.sin(System.currentTimeMillis() / 240.0 + i) * 4);
                p.setColor(new Color(127, 224, 224, 30)); p.fillOval(px - 24, py - 32, 48, 48);
                p.setColor(new Color(246, 210, 121));
                p.fillPolygon(new int[]{px, px + 9, px, px - 9}, new int[]{py - 24 + pulso, py - 12 + pulso, py + pulso, py - 12 + pulso}, 4);
                p.setColor(Color.WHITE); p.drawLine(px - 17, py - 25, px - 11, py - 25); p.drawLine(px - 14, py - 28, px - 14, py - 22);
            }
            if (ponto.distance(x, y) < 65) texto(p, "E  " + (i == 0 ? "CONVERSAR" : "INVESTIGAR"), px - 42, py + 27, 11, new Color(250, 225, 165));
        }
    }

    private void desenharAtlas(Graphics2D p) {
        p.setColor(new Color(3, 10, 19, 235)); p.fillRect(0, 92, 960, 508);
        texto(p, "ATLAS DO REINO", 56, 134, 25, new Color(246, 219, 155));
        texto(p, "1-6 escolhe destino    ENTER viaja    TAB fecha", 56, 158, 14, Color.WHITE);
        for (int i = 0; i < MundoVisual.LOCAIS.length; i++) {
            int px = 48 + i % 3 * 303, py = 183 + i / 3 * 94;
            p.setColor(destino == i ? new Color(57, 101, 113) : new Color(29, 47, 62));
            p.fillRoundRect(px, py, 284, 78, 12, 12);
            texto(p, (i + 1) + "  " + MundoVisual.LOCAIS[i], px + 12, py + 29, 16, Color.WHITE);
            texto(p, i == 2 ? "Campanha / guardioes / tesouros" : "Explorar / conversar / descobrir", px + 12, py + 54, 11, new Color(175, 211, 207));
        }
        texto(p, "COLECAO DE MEMORIAS  " + descobertas.size() + " / 12", 56, 404, 16, new Color(246, 219, 155));
        int linha = 0;
        for (int regiao = 0; regiao < 6; regiao++) for (int objeto = 1; objeto <= 2; objeto++) {
            if (descobertas.contains(regiao + ":" + objeto)) {
                texto(p, MundoVisual.OBJETOS[regiao][objeto], 56 + linha / 6 * 440, 431 + linha % 6 * 23, 13, new Color(183, 219, 207)); linha++;
            }
        }
        if (linha == 0) texto(p, "Procure os objetos brilhantes e interaja com E. As memorias ficam neste atlas.", 56, 439, 13, Color.WHITE);
        texto(p, "Objetivo: explorar o reino e encontrar as 12 memorias. A fronteira avanca a campanha.", 56, 583, 12, new Color(198, 187, 159));
    }

    private void desenharEfeito(Graphics2D p, boolean batalha) {
        double t = Math.min(1, (System.currentTimeMillis() - inicioEfeito) / 768.0);
        double angulo = Math.atan2(alvoY - origemY, alvoX - origemX);
        Color cor = acaoVisual == 2 ? new Color(255, 83, 106) : jogo.isMago() ? new Color(119, 179, 255) : new Color(255, 222, 131);
        if (!batalha && spriteAlvo != null && t < .75 && acaoVisual <= 2) {
            Graphics2D fantasma = (Graphics2D)p.create();
            fantasma.setComposite(AlphaComposite.SrcOver.derive((float)(1 - t)));
            personagem(fantasma, spriteAlvo, alvoX, alvoY, tamanhoAlvo); fantasma.dispose();
        }
        if (acaoVisual > 2) {
            p.setColor(new Color(120, 240, 195, (int)((1 - t) * 160)));
            p.setStroke(new BasicStroke(3)); int raio = 20 + (int)(t * 45);
            p.drawOval((int)origemX - raio, (int)origemY - raio - 20, raio * 2, raio * 2);
            return;
        }
        if (jogo.isMago()) {
            // Circulo de conjuracao, runas orbitais, projetil com cauda e explosao.
            Graphics2D runas = (Graphics2D)p.create();
            runas.translate(origemX, origemY - 8); runas.scale(1, .45); runas.rotate(t * 3);
            runas.setColor(new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), (int)((1 - t) * 200)));
            runas.setStroke(new BasicStroke(2)); runas.drawOval(-42, -42, 84, 84);
            runas.drawOval(-33, -33, 66, 66);
            for (int i = 0; i < 8; i++) { runas.rotate(Math.PI / 4); runas.drawRect(29, -4, 8, 8); }
            runas.dispose();
            double viagem = Math.min(1, Math.max(0, (t - .15) / .48));
            double bx = origemX + (alvoX - origemX) * viagem, by = origemY - 34 + (alvoY - origemY) * viagem;
            for (int i = 10; i >= 0; i--) {
                double atraso = Math.max(0, viagem - i * .018);
                int px = (int)(origemX + (alvoX - origemX) * atraso), py = (int)(origemY - 34 + (alvoY - origemY) * atraso);
                int raio = especial ? 17 : 10;
                p.setColor(new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), Math.max(10, 150 - i * 12)));
                p.fillOval(px - raio, py - raio, raio * 2, raio * 2);
            }
            p.setColor(Color.WHITE); p.fillOval((int)bx - 5, (int)by - 5, 10, 10);
        } else {
            // A espada e o corpo acompanham a antecipacao, o corte e a recuperacao.
            Graphics2D espada = (Graphics2D)p.create();
            espada.translate(origemX, origemY - 29);
            espada.rotate(angulo - 1.6 + Math.min(1, t / .7) * 3.2);
            espada.setColor(new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), 85));
            espada.setStroke(new BasicStroke(especial ? 15 : 9)); espada.drawArc(-65, -65, 130, 130, -45, 70);
            espada.setColor(new Color(89, 63, 46)); espada.fillRect(18, -4, 14, 8);
            espada.setColor(new Color(233, 193, 95)); espada.fillRect(30, -12, 5, 24);
            espada.setColor(new Color(225, 244, 252));
            espada.fillPolygon(new int[]{35, 79, 88, 79, 35}, new int[]{-5, -4, 0, 4, 5}, 5);
            espada.setColor(Color.WHITE); espada.drawLine(36, 0, 83, 0); espada.dispose();
        }
        if (t > .4) {
            double impacto = (t - .4) / .6;
            p.setStroke(new BasicStroke(especial ? 4 : 2));
            p.setColor(new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), (int)((1 - impacto) * 220)));
            int raio = 8 + (int)(impacto * (especial ? 100 : 52));
            p.drawOval((int)alvoX - raio, (int)alvoY - 30 - raio, raio * 2, raio * 2);
            for (int i = 0; i < 22; i++) {
                double a = i * 2.399, distancia = impacto * (especial ? 110 : 65);
                int px = (int)(alvoX + Math.cos(a) * distancia), py = (int)(alvoY - 30 + Math.sin(a) * distancia);
                p.fillRect(px, py, i % 3 + 2, i % 3 + 2);
            }
            if (danoInimigo > 0) texto(p, "-" + danoInimigo, (int)alvoX - 8, (int)(alvoY - 75 - impacto * 22), 22, cor);
            if (danoRecebido > 0) {
                texto(p, "-" + danoRecebido, (int)origemX, (int)(origemY - 75 - impacto * 20), 19, new Color(255, 140, 140));
                p.setColor(new Color(255, 70, 70, (int)((1 - impacto) * 90))); p.drawOval((int)origemX - 27, (int)origemY - 58, 54, 60);
            }
        }
    }

    private void personagem(Graphics2D p, String sprite, double px, double py, int lado) {
        Estilo.sombraProjetada(p, (int) px, (int) py, lado / 2);
        AssetManager.desenhar(p, sprite, (int) px - lado / 2, (int) py - lado + 10, lado, lado);
    }
    private void texto(Graphics2D p, String texto, int px, int py, int tamanho, Color cor) {
        p.setFont(new Font("SansSerif", Font.BOLD, tamanho));
        FontMetrics fm = p.getFontMetrics();
        String linha = texto == null ? "" : texto;
        int limite = 935 - px;
        while (fm.stringWidth(linha) > limite && linha.length() > 4) linha = linha.substring(0, linha.length() - 4) + "...";
        p.setColor(new Color(0, 0, 0, 160)); p.drawString(linha, px + 1, py + 2);
        p.setColor(cor); p.drawString(linha, px, py);
    }
}
