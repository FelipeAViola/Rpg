package view.util;

import java.awt.geom.Point2D;

/** Conversao unica entre janela fisica e tela logica; preserva 16:9 e o mouse. */
public record Viewport(double escala, double x, double y) {
    public static final int LARGURA = 1280, ALTURA = 720;

    public static Viewport ajustar(int largura, int altura) {
        double escala = Math.max(.01, Math.min(largura / 1280.0, altura / 720.0));
        return new Viewport(escala, (largura - LARGURA * escala) / 2,
                (altura - ALTURA * escala) / 2);
    }

    public Point2D converter(double px, double py) {
        return new Point2D.Double((px - x) / escala, (py - y) / escala);
    }
}
