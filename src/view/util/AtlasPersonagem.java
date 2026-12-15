package view.util;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/** Atlas compartilhado entre HUD, selecao e animacao. Recortes e ancoras calculados uma vez. */
public final class AtlasPersonagem {
    private static final Map<Boolean, AtlasPersonagem> CACHE = new HashMap<>();
    private final BufferedImage[][] quadros = new BufferedImage[4][8];
    private final int[][] x = new int[4][8], y = new int[4][8];
    private final double escala;
    private final PoseCama poseCama;

    public static synchronized AtlasPersonagem obter(boolean mago) {
        return CACHE.computeIfAbsent(mago, AtlasPersonagem::new);
    }

    private AtlasPersonagem(boolean mago) {
        BufferedImage atlas = AssetManager.get("ecos-v2/" + (mago ? "mago" : "guerreiro") + "-atlas.png");
        for (int l = 0; l < 4; l++) for (int c = 0; c < 8; c++) {
            Rectangle r = AnimadorPersonagem.recorteAtlas(atlas.getWidth(), atlas.getHeight(), l, c);
            BufferedImage q = atlas.getSubimage(r.x, r.y, r.width, r.height);
            quadros[l][c] = q;
            int base = 0;
            for (int py = 0; py < q.getHeight(); py++) for (int px = 0; px < q.getWidth(); px++)
                if ((q.getRGB(px, py) >>> 24) > 80) base = py;
            long soma = 0, n = 0;
            for (int py = Math.max(0, base - 10); py <= base; py++) for (int px = 0; px < q.getWidth(); px++)
                if ((q.getRGB(px, py) >>> 24) > 80) { soma += px; n++; }
            x[l][c] = n == 0 ? q.getWidth() / 2 : (int)(soma / n);
            y[l][c] = base;
        }
        escala = 72.0 / Math.max(1, y[0][0]);
        poseCama = new PoseCama(quadros[0][0], mago, escala, x[0][0], y[0][0]);
    }

    void desenharCama(Graphics2D g,double x,double base,double pose,double tempo) {
        poseCama.desenhar(g,x,base,pose,tempo);
    }

    public void desenhar(Graphics2D original, int linha, int coluna, double centro, double base,
                         int direcao, double tamanho, float opacidade) {
        if (opacidade <= 0) return;
        Graphics2D g = (Graphics2D)original.create();
        g.translate(centro, base);
        g.scale(direcao * escala * tamanho, escala * tamanho);
        g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1, opacidade)));
        g.drawImage(quadros[linha][coluna], -x[linha][coluna], -y[linha][coluna], null);
        g.dispose();
    }

    public void retrato(Graphics2D original, int px, int py, int tamanho) {
        Graphics2D g = (Graphics2D)original.create();
        g.clip(new java.awt.geom.Ellipse2D.Double(px, py, tamanho, tamanho));
        BufferedImage q = quadros[0][0];
        int meio = x[0][0], largura = Math.max(1, (int)(y[0][0] * .52));
        g.drawImage(q, px, py, px + tamanho, py + tamanho,
                meio - largura / 2, 0, meio + largura / 2, largura, null);
        g.dispose();
    }
}
