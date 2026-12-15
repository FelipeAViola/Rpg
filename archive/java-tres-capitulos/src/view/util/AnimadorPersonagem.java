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
    private int faixaEspecial=-1, quadroEspecial, faixaAnterior=-1, quadroAnterior;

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
                : mundo.isAtaqueEspecial()||mundo.isAtaqueForte() ? Estado.ESPECIAL
                : mundo.getCombo() == 3 ? Estado.ATAQUE3 : mundo.getCombo() == 2 ? Estado.ATAQUE2 : Estado.ATAQUE1;
        else if (mundo.getComandos().defender && (!mago || mundo.getEnergia() >= 15)) novo = Estado.DEFENDENDO;
        else if (mago && mundo.getMeditacaoVisual() > 0) novo = Estado.MEDITANDO;
        else if (!corpo.noChao) novo = corpo.vy < 0 ? Estado.SUBINDO : Estado.CAINDO;
        else if (aterrissagem > 0) novo = Estado.ATERRISSANDO;
        else if (Math.abs(corpo.vx) > 235) novo = Estado.CORRENDO;
        else if (Math.abs(corpo.vx) > 12) novo = Estado.ANDANDO;
        else novo = Estado.PARADO;
        if (novo != estado) {
            anteriorLinha = linha; anteriorColuna = coluna; faixaAnterior=faixaEspecial; quadroAnterior=quadroEspecial;
            transicao = novo==Estado.ATAQUE1||novo==Estado.ATAQUE2||novo==Estado.ATAQUE3||novo==Estado.ESPECIAL||novo==Estado.AEREO?0:.05;
            relogio = 0; estado = novo;
        }
        faixaEspecial=-1;
        if(estado==Estado.ESPECIAL||estado==Estado.AEREO&&(mundo.isAtaqueEspecial()||mundo.isAtaqueForte())){
            faixaEspecial=mundo.isAtaqueForte()?0:mago&&mundo.getElementoAtaque().equals("fogo")?0:1;
        }else if(!mago&&estado==Estado.ATAQUE3)faixaEspecial=0;
        if(faixaEspecial>=0){
            double t=mundo.getAtaqueTempo(), impacto=mundo.getPreparacaoAtaque();
            quadroEspecial=t<impacto*.5?0:t<impacto?1:t<mundo.getFimAtivoAtaque()?2:3;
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
        if (transicao > 0) quadro(g, anteriorLinha, anteriorColuna, faixaAnterior, quadroAnterior, (float)(transicao / .05));
        quadro(g, linha, coluna, faixaEspecial, quadroEspecial, (float)(1 - transicao / .05));
        g.dispose();
    }

    private void quadro(Graphics2D g, int l, int c, int faixa, int quadro, float opacidade) {
        if(faixa<0){
            AtlasPersonagem.obter(mago).desenhar(g, l, c, 0, 0, 1, 1, opacidade);
            return;
        }
        if(opacidade<=0)return;
        var atlas=AssetManager.get(mago?"ecos-v4/mago-conjuracoes.png":"ecos-v4/guerreiro-golpes.png");
        int x=quadro*220,y=faixa*220;
        Composite antigo=g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(opacidade));
        g.drawImage(atlas,-55,-107,55,3,x,y,x+220,y+220,null);
        g.setComposite(antigo);
    }
}
