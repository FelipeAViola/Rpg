package model;

import java.awt.geom.Rectangle2D;
import java.util.List;

/** Fisica lateral independente de Swing, com integracao em passos pequenos. */
public final class CorpoPlataforma {
    public record Bloco(double x, double y, double largura, double altura, boolean atravessavel) {
        public Rectangle2D forma() { return new Rectangle2D.Double(x, y, largura, altura); }
    }
    public double x, y, vx, vy;
    public final double largura, altura;
    public boolean noChao;
    private double coyote, buffer, ignorarPlataforma;
    private double toleranciaBorda = .11, antecipacaoPulo = .14;

    public void configurarTolerancias(double borda, double antecipacao) {
        if (!Double.isFinite(borda) || !Double.isFinite(antecipacao)
                || borda < 0 || borda > .3 || antecipacao < 0 || antecipacao > .3)
            throw new IllegalArgumentException("Tolerancias devem estar entre 0 e 0.3 segundos");
        toleranciaBorda = borda; antecipacaoPulo = antecipacao;
    }

    public CorpoPlataforma(double x, double y, double largura, double altura) {
        this.x = x; this.y = y; this.largura = largura; this.altura = altura;
    }
    public Rectangle2D forma() { return new Rectangle2D.Double(x, y, largura, altura); }
    public double centroX() { return x + largura / 2; }
    public double base() { return y + altura; }
    public void pedirPulo() { buffer = antecipacaoPulo; }
    public void soltarPulo() { if (vy < -200) vy *= .46; }
    public void descer() { ignorarPlataforma = .22; noChao = false; y += 3; }
    public void posicionar(double px, double py) {
        x = px; y = py; vx = 0; vy = 0; noChao = false; coyote = 0; buffer = 0;
    }
    public void atualizar(double dt, List<Bloco> blocos) {
        atualizarInterno(dt, blocos, true);
    }
    public void atualizarVoo(double dt, List<Bloco> blocos) {
        atualizarInterno(dt, blocos, false);
    }
    private void atualizarInterno(double dt, List<Bloco> blocos, boolean gravidade) {
        if (!Double.isFinite(dt) || dt <= 0) return;
        int passos = Math.max(1, (int)Math.ceil(Math.min(dt, .25) / (1.0 / 120)));
        double passo = Math.min(dt, .25) / passos;
        for (int i = 0; i < passos; i++) integrar(passo, blocos, gravidade);
    }
    private void integrar(double dt, List<Bloco> blocos, boolean gravidade) {
        coyote = noChao ? toleranciaBorda : Math.max(0, coyote - dt);
        buffer = Math.max(0, buffer - dt); ignorarPlataforma = Math.max(0, ignorarPlataforma - dt);
        if (buffer > 0 && coyote > 0) { vy = -650; noChao = false; coyote = 0; buffer = 0; }
        vy = Math.min(820, vy + (gravidade ? 1550 * dt : 0));
        x += vx * dt;
        for (Bloco b : blocos) if (!b.atravessavel && forma().intersects(b.forma())) {
            if (vx > 0) x = b.x - largura; else if (vx < 0) x = b.x + b.largura;
            vx = 0;
        }
        double baseAnterior = base();
        y += vy * dt; noChao = false;
        for (Bloco b : blocos) {
            if (!forma().intersects(b.forma())) continue;
            if (b.atravessavel && (ignorarPlataforma > 0 || vy < 0 || baseAnterior > b.y + 1)) continue;
            if (vy >= 0 && baseAnterior <= b.y + 8) { y = b.y - altura; vy = 0; noChao = true; }
            else if (!b.atravessavel && vy < 0) { y = b.y + b.altura; vy = 0; }
        }
    }
}
