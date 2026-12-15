package view.util;

import controller.MundoAcao;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.WeakHashMap;

/** Apresentacao exclusiva do Soldado. Le os relogios do combate sem alterar a simulacao. */
public final class AnimadorSoldadoRaizes {
    public enum Estado { PARADO, CAMINHANDO, CORRENDO, ALERTA, PREPARANDO,
        GARRA_DIREITA, GARRA_ESQUERDA, RECUPERANDO, FERIDO, RECUANDO, MORRENDO }

    private static final Map<MundoAcao.Inimigo, AnimadorSoldadoRaizes> CACHE = new WeakHashMap<>();
    private static final Color SOMBRA = new Color(0, 0, 0, 65);
    private static final Color CORTE = new Color(215, 234, 161, 140);
    private static final BasicStroke TRACO = new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final int CENTRO = 64, BASE = 98, ALTURA = 76;
    private static final double DURACAO_GOLPE = .30, DURACAO_DANO = .12;
    private Estado estado = Estado.PARADO;
    private MundoAcao.EstadoIA iaAnterior = MundoAcao.EstadoIA.PATRULHA;
    private double tempoAnterior = -1, xAnterior, passada, alerta, velocidade;
    private int quadro;

    public static synchronized AnimadorSoldadoRaizes obter(MundoAcao.Inimigo i) {
        if (!i.tipo.equals("soldado")) throw new IllegalArgumentException("Animador exclusivo do Soldado das Raizes");
        return CACHE.computeIfAbsent(i, ignorado -> new AnimadorSoldadoRaizes());
    }

    /** WeakHashMap nao prolonga a vida dos encontros ao trocar de mapa. */
    private AnimadorSoldadoRaizes() { }

    public void atualizar(MundoAcao.Inimigo i) {
        double dt = tempoAnterior < 0 ? 0 : Math.max(0, i.animacao - tempoAnterior);
        if (tempoAnterior < 0) velocidade = Math.abs(i.corpo.vx);
        else if (dt > 0) {
            velocidade = Math.abs(i.corpo.x - xAnterior) / dt;
            passada += Math.abs(i.corpo.x - xAnterior) / (i.estado == MundoAcao.EstadoIA.PATRULHA ? 42 : 64);
            passada -= Math.floor(passada);
        }
        alerta = Math.max(0, alerta - dt);
        if (iaAnterior == MundoAcao.EstadoIA.PATRULHA &&
                (i.estado == MundoAcao.EstadoIA.PERSEGUICAO || i.estado == MundoAcao.EstadoIA.PREPARACAO)) alerta = .16;
        iaAnterior = i.estado; tempoAnterior = i.animacao; xAnterior = i.corpo.x;

        double preparacao = 1 - Math.max(0, i.tempo) / Math.max(.001, i.preparacaoTotal);
        boolean esquerda = i.padrao % 2 == 0;
        if (!i.vivo()) {
            estado = Estado.MORRENDO; quadro = 26 + Math.min(5, (int)(Math.max(0, i.morte) / .14));
        } else if (i.clarão > .06) {
            estado = Estado.FERIDO; quadro = 4 + Math.min(1, (int)((DURACAO_DANO - i.clarão) / .03));
        } else if (i.recuo > 0 || i.clarão > 0) {
            estado = Estado.RECUANDO; quadro = i.clarão > .03 ? 6 : 7;
        } else if (i.golpeVisual > 0) {
            estado = esquerda ? Estado.GARRA_ESQUERDA : Estado.GARRA_DIREITA;
            quadro = (esquerda ? 22 : 18) + (i.golpeVisual > DURACAO_GOLPE / 2 ? 0 : 1);
        } else if (alerta > 0 && (i.estado != MundoAcao.EstadoIA.PREPARACAO || preparacao < .24)) {
            estado = Estado.ALERTA; quadro = alerta > .08 ? 2 : 3;
        } else if (i.estado == MundoAcao.EstadoIA.PREPARACAO) {
            estado = Estado.PREPARANDO; quadro = (esquerda ? 20 : 16) + (preparacao < .5 ? 0 : 1);
        } else if (i.estado == MundoAcao.EstadoIA.RECUPERACAO && i.tempo <= .86) {
            estado = Estado.RECUPERANDO; quadro = i.tempo > .42 ? 24 : 25;
        } else if (velocidade > 5 && Math.abs(i.corpo.vx) > 5) {
            boolean correr = i.estado == MundoAcao.EstadoIA.PERSEGUICAO;
            estado = correr ? Estado.CORRENDO : Estado.CAMINHANDO;
            quadro = (correr ? 40 : 32) + (int)(passada * 8);
        } else {
            estado = Estado.PARADO; quadro = (int)(i.animacao * 2.5) % 2;
        }
    }

    public Estado getEstado() { return estado; }
    public int getQuadro() { return quadro; }
    public static double topo(MundoAcao.Inimigo i) { return i.corpo.base() - ALTURA; }

    public void desenhar(Graphics2D original, MundoAcao.Inimigo i) {
        atualizar(i);
        Graphics2D g = (Graphics2D)original.create();
        g.translate(i.corpo.centroX(), i.corpo.base()); g.scale(i.direcao, 1);
        if (!i.vivo()) g.setComposite(AlphaComposite.SrcOver.derive((float)Math.max(0, Math.min(1, (1 - i.morte) / .18))));
        g.setColor(SOMBRA); g.fillOval(-21, -2, 42, 5);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(Quadros.IMAGENS[quadro], -CENTRO, -BASE, null);
        if (i.golpeVisual > .15 && (estado == Estado.GARRA_DIREITA || estado == Estado.GARRA_ESQUERDA)) {
            // Rastro discreto acompanha a janela ativa existente; nao cria dano adicional.
            double t = 1 - i.golpeVisual / DURACAO_GOLPE;
            g.setColor(CORTE); g.setStroke(TRACO);
            int y = estado == Estado.GARRA_ESQUERDA ? -40 : -51;
            for (int k = 0; k < 3; k++) g.drawArc(18 + k * 3, y + k * 4, 43, 30, -70 + (int)(t * 90), 85);
        }
        if ((i.clarão > 0 || !i.vivo()) && i.morte < .85) {
            double t = i.vivo() ? 1 - i.clarão / DURACAO_DANO : i.morte;
            for (int k = 0; k < 6; k++) {
                double a = k * 2.399;
                g.drawImage(Quadros.FOLHA, (int)(Math.cos(a) * (8 + t * 27)),
                        (int)(-39 + Math.sin(a) * t * 25 + t * t * 16), null);
            }
        }
        g.dispose();
    }

    /** Recorte, alinhamento e reducao feitos uma unica vez; nenhum filtro de imagem por quadro. */
    private static final class Quadros {
        static final BufferedImage[] IMAGENS = carregar();
        static final BufferedImage FOLHA = folha();
        private static BufferedImage[] carregar() {
            BufferedImage[] imagens = new BufferedImage[48];
            System.arraycopy(carregarArquivo("atlas.png", 4), 0, imagens, 0, 32);
            System.arraycopy(carregarArquivo("locomocao.png", 2), 0, imagens, 32, 16);
            return imagens;
        }
        private static BufferedImage[] carregarArquivo(String nome, int linhas) {
            BufferedImage atlas = AssetManager.get("soldado-raizes/" + nome);
            BufferedImage[] imagens = new BufferedImage[linhas * 8];
            Rectangle[] celulas = new Rectangle[imagens.length];
            Rectangle[] solidos = new Rectangle[imagens.length];
            for (int n = 0; n < imagens.length; n++) {
                if (linhas == 4) celulas[n] = AnimadorPersonagem.recorteAtlas(atlas.getWidth(), atlas.getHeight(), n / 8, n % 8);
                else {
                    int x = (int)Math.round((n % 8) * atlas.getWidth() / 8.0);
                    int fim = (int)Math.round((n % 8 + 1) * atlas.getWidth() / 8.0);
                    int y = (int)Math.round((n / 8) * atlas.getHeight() / (double)linhas);
                    int base = (int)Math.round((n / 8 + 1) * atlas.getHeight() / (double)linhas);
                    celulas[n] = new Rectangle(x, y, fim - x, base - y);
                }
                Rectangle r = celulas[n];
                int minX = r.width, minY = r.height, maxX = -1, maxY = -1;
                for (int y = 0; y < r.height; y++) for (int x = 0; x < r.width; x++)
                    if ((atlas.getRGB(r.x + x, r.y + y) >>> 24) > 100) {
                        minX = Math.min(minX, x); minY = Math.min(minY, y); maxX = Math.max(maxX, x); maxY = Math.max(maxY, y);
                    }
                if (maxY < 0) throw new IllegalStateException("Soldado: quadro vazio " + n);
                solidos[n] = new Rectangle(minX, minY, maxX - minX + 1, maxY - minY + 1);
            }
            double escala = ALTURA / (double)solidos[0].height;
            for (int n = 0; n < imagens.length; n++) {
                if (linhas == 4 && n >= 8 && n <= 15) continue; // Ciclos iniciais substituidos pelo atlas de oito passadas.
                Rectangle r = celulas[n], s = solidos[n];
                // O centro da celula e fixo durante cada passada: nao segue o pe que avanca.
                double ancoraX = r.width / 2.0;
                int ancoraY = s.y + s.height - 1;
                BufferedImage normalizado = new BufferedImage(128, 104, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = normalizado.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.translate(CENTRO - ancoraX * escala, BASE - ancoraY * escala);
                g.scale(escala, escala);
                g.drawImage(atlas.getSubimage(r.x, r.y, r.width, r.height), 0, 0, null);
                g.dispose(); imagens[n] = normalizado;
            }
            return imagens;
        }
        private static BufferedImage folha() {
            BufferedImage b = new BufferedImage(7, 5, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = b.createGraphics();g.setColor(new Color(130, 153, 72));
            g.fillOval(0, 0, 7, 4);g.setColor(new Color(185, 167, 93));g.drawLine(1, 3, 5, 1);g.dispose();return b;
        }
    }
}
