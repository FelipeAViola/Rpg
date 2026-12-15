package view.util;

import controller.MundoAcao;
import model.CorpoPlataforma;
import java.awt.*;

/** Estado visual independente da fisica. Quadros de ataque seguem o relogio do golpe real. */
public final class AnimadorPersonagem {
    public enum Estado { PARADO, ANDANDO, CORRENDO, SUBINDO, CAINDO, ATERRISSANDO,
        ESQUIVANDO, DEFENDENDO, ATAQUE1, ATAQUE2, ATAQUE3, AEREO, ESPECIAL, FERIDO, MORTO, MEDITANDO }

    private boolean mago;
    private Estado estado = Estado.PARADO;
    private double relogio, aterrissagem, transicao;
    private boolean noChao;
    private int anteriorLinha, anteriorColuna;
    private int linha, coluna;

    /** O gerador pode entregar dimensoes impares. Particiona sem perder pixels nas bordas. */
    public static Rectangle recorteAtlas(int largura,int altura,int linha,int coluna) {
        if(largura<8||altura<4||linha<0||linha>3||coluna<0||coluna>7)
            throw new IllegalArgumentException("Grade de atlas invalida");
        int x=(int)Math.round(coluna*largura/8.0),y=(int)Math.round(linha*altura/4.0);
        int fimX=(int)Math.round((coluna+1)*largura/8.0),fimY=(int)Math.round((linha+1)*altura/4.0);
        return new Rectangle(x,y,fimX-x,fimY-y);
    }

    public void atualizar(MundoAcao mundo, double dt) {
        if (!Double.isFinite(dt) || dt <= 0) return;
        mago = mundo.isMago();
        CorpoPlataforma corpo = mundo.getCorpo();
        if (corpo.noChao && !noChao) aterrissagem = .12;
        noChao = corpo.noChao; aterrissagem = Math.max(0, aterrissagem - dt);
        Estado novo;
        if (!mundo.getHeroi().personagemVivo()) novo = Estado.MORTO;
        else if (mundo.getRecuo() > 0) novo = Estado.FERIDO;
        else if (mundo.getEsquiva() > 0) novo = Estado.ESQUIVANDO;
        else if (mundo.getAtaqueTempo() >= 0) novo = !corpo.noChao ? Estado.AEREO
                : mundo.isAtaqueEspecial() ? Estado.ESPECIAL
                : mundo.getCombo() == 3 ? Estado.ATAQUE3 : mundo.getCombo() == 2 ? Estado.ATAQUE2 : Estado.ATAQUE1;
        else if (mundo.getComandos().defender && (!mago || mundo.getEnergia() >= 15)) novo = Estado.DEFENDENDO;
        else if (mago && mundo.getMeditacaoVisual() > 0) novo = Estado.MEDITANDO;
        else if (!corpo.noChao) novo = corpo.vy < 0 ? Estado.SUBINDO : Estado.CAINDO;
        else if (aterrissagem > 0) novo = Estado.ATERRISSANDO;
        else if (Math.abs(corpo.vx) > 235) novo = Estado.CORRENDO;
        else if (Math.abs(corpo.vx) > 12) novo = Estado.ANDANDO;
        else novo = Estado.PARADO;
        if (novo != estado) {
            anteriorLinha = linha; anteriorColuna = coluna; transicao = .05; relogio = 0; estado = novo;
        }
        relogio += dt; transicao = Math.max(0, transicao - dt);
        linha = switch (estado) {
            case PARADO -> 0;
            case ANDANDO, CORRENDO -> 1;
            case ATAQUE1, ATAQUE2, ATAQUE3, AEREO, ESPECIAL -> 2;
            default -> 3;
        };
        coluna = switch (estado) {
            case PARADO -> (int)(relogio * 5) % 8;
            case ANDANDO, CORRENDO -> (int)(relogio * Math.max(5, Math.abs(corpo.vx) / 22)) % 8;
            case SUBINDO -> 0;
            case CAINDO -> 1;
            case ATERRISSANDO -> 2;
            case ESQUIVANDO -> 3;
            case DEFENDENDO, MEDITANDO -> 4;
            case FERIDO -> 5;
            case MORTO -> relogio < .45 ? 6 : 7;
            default -> mago ? colunaConjuracao(mundo.isAtaqueEspecial(), estado == Estado.AEREO, mundo.getAtaqueTempo()) : colunaAtaque(mundo.getCombo(), mundo.getAtaqueTempo());
        };
    }

    public static int colunaAtaque(int combo, double tempo) {
        int inicio = combo == 3 ? 5 : combo == 2 ? 3 : 0;
        int fase = tempo < .12 ? 0 : tempo < .24 ? 1 : 2;
        return Math.min(7, inicio + fase);
    }

    public static int colunaConjuracao(boolean especial, boolean aereo, double tempo) {
        if (aereo) return tempo < .14 ? 6 : 7;
        if (especial) return tempo < .08 ? 3 : tempo < .14 ? 4 : tempo < .30 ? 5 : 3;
        return tempo < .08 ? 0 : tempo < .14 ? 1 : tempo < .30 ? 2 : 0;
    }

    public Estado getEstado() { return estado; }

    public void desenhar(Graphics2D original, double x, double base, int direcao) {

        Graphics2D g = (Graphics2D)original.create();
        g.translate(x, base); g.scale(direcao, 1);
        g.setColor(new Color(0, 0, 0, 75)); g.fillOval(-22, -4, 44, 8);
        if (transicao > 0) quadro(g, anteriorLinha, anteriorColuna, (float)(transicao / .05));
        quadro(g, linha, coluna, (float)(1 - transicao / .05));
        g.dispose();
    }

    public boolean desenharAcaoResidencia(Graphics2D original, MundoAcao mundo) {
        var acao=mundo.getAcaoResidencia();
        double t=mundo.getTempoResidencia();
        double pose=mundo.poseCama();
        if (pose>0) {
            CorpoPlataforma corpo=mundo.getCorpo();
            float mistura=(float)Math.min(1,pose/.18);
            AtlasPersonagem atlas=AtlasPersonagem.obter(mundo.isMago());
            atlas.desenhar(original,0,0,corpo.centroX(),corpo.base(),1,1,1-mistura);
            Graphics2D g=(Graphics2D)original.create();
            g.setComposite(AlphaComposite.SrcOver.derive(mistura));
            if (pose>1) {
                // A borda do colchão sobe no primeiro plano à medida que as pernas entram na cama.
                double borda=500-47*(pose-1);
                g.clip(new java.awt.geom.Rectangle2D.Double(corpo.centroX()-90,360,180,borda-360));
            }
            atlas.desenharCama(g,corpo.centroX(),corpo.base(),pose,t);
            g.dispose();
            return true;
        }
        boolean comendo=acao==MundoAcao.AcaoResidencia.COMER
                || (acao==MundoAcao.AcaoResidencia.PREPARAR_E_COMER && t>.94);
        boolean cozinhando=acao==MundoAcao.AcaoResidencia.COZINHAR
                || acao==MundoAcao.AcaoResidencia.PREPARAR_E_COMER;
        if (!comendo && !cozinhando) return false;
        Graphics2D g=(Graphics2D)original.create();
        g.translate(mundo.getCorpo().centroX(),mundo.getCorpo().base());
        int lado=mundo.getCorpo().centroX()>482?-1:1;
        g.scale(lado,1);
        g.setColor(new Color(0,0,0,75));g.fillOval(-22,-4,44,8);
        g.rotate(Math.sin(t*9)*.065,.0,-15);
        quadro(g,comendo?0:3,comendo?(int)(t*6)%8:4,1);
        if (comendo) {
            int y=-44-(int)(9*Math.sin(t*7));
            g.setColor(new Color(89,52,36));g.fillArc(6,y,17,10,180,180);
            g.setColor(new Color(238,189,115));g.drawOval(6,y+3,17,4);
        }
        g.dispose();
        return true;
    }

    private void quadro(Graphics2D g, int l, int c, float opacidade) {
        AtlasPersonagem.obter(mago).desenhar(g, l, c, 0, 0, 1, 1, opacidade);
    }
}
