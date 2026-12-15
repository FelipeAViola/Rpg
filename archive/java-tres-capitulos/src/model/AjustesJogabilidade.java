package model;

/** Tempos em segundos e velocidades em unidades lógicas por segundo. */
public final class AjustesJogabilidade {
    private AjustesJogabilidade() { }
    public static final double PASSO = 1.0 / 120;
    public static final double ACELERACAO = 4200, FRENAGEM = 6000, CONTROLE_AEREO = .85;
    public static final double BUFFER_ATAQUE = .10, INTERVALO_COMBO = .75;
    public static final double PREPARACAO_LEVE = .12, FIM_ATIVO_LEVE = .30, TOTAL_LEVE = .42;
    public static final double PREPARACAO_FORTE = .30, FIM_ATIVO_FORTE = .43, TOTAL_FORTE = .83;
    public static final double MULTIPLICADOR_FORTE = 1.75, ALCANCE_LEVE = 84, ALCANCE_FORTE = 112;
    public static final double DASH_DURACAO = .17, DASH_RECARGA = .55, DASH_INVULNERAVEL = .07;
    public static final double DASH_GUERREIRO = 640, DASH_MAGO = 720;
    public static final double ATORDOAMENTO_LEVE = .14, ATORDOAMENTO_FORTE = .23, PROTECAO_ATORDOAMENTO = .65;
    public static final double EMPURRAO_LEVE = 150, EMPURRAO_FORTE = 260, REACAO_HEROI = .13;
    public static final double MARGEM_PARADA = 24, RECARGA_INIMIGO = .68, ATIVO_INIMIGO = .16;
    public static final double SALTO_RECARGA = .6;
}
