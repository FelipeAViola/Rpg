import controller.*;
import model.*;
import java.io.*;
import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.*;

/** Cenários controlados com combate real e geometrias pequenas para regressões físicas. */
public final class JogabilidadeTeste {
    private static int total;
    private static Path pasta;
    private static void verificar(boolean ok,String mensagem){
        if(!ok)throw new AssertionError(mensagem);
        total++;
    }
    private static void simular(MundoAcao m,double tempo){
        for(int i=0;i<(int)Math.round(tempo*120);i++)m.atualizar(1.0/120);
    }
    private static MundoAcao mundo(boolean mago,CorpoPlataforma.Bloco... extras)throws Exception{
        GerenciadorJogo jogo=new GerenciadorJogo();
        jogo.iniciarJornada(mago?GerenciadorJogo.Classe.MAGO:GerenciadorJogo.Classe.GUERREIRO,"Ensaio");
        MundoAcao m=jogo.getMundoAcao();
        m.definirArquivoSave(pasta.resolve("teste.properties"));
        m.finalizarIntroducao();
        m.getCorpo().posicionar(2245,446);m.getComandos().interagir=true;m.atualizar(1.0/120);
        List<CorpoPlataforma.Bloco> blocos=new ArrayList<>();
        blocos.add(new CorpoPlataforma.Bloco(0,500,1400,150,false));
        blocos.addAll(Arrays.asList(extras));
        Field mapa=MundoAcao.class.getDeclaredField("mapa");mapa.setAccessible(true);
        mapa.set(m,new RegiaoEldoria.Mapa(1,"Teste","floresta",1400,blocos,List.of(),List.of()));
        m.getCorpo().posicionar(300,446);
        int pos=950;
        for(MundoAcao.Inimigo i:m.getInimigos()){
            i.corpo.posicionar(pos,500-i.corpo.altura);pos+=90;
            i.estado=MundoAcao.EstadoIA.RECUPERACAO;i.tempo=100;
        }
        simular(m,.1);
        return m;
    }
    private static MundoAcao.Inimigo alvo(MundoAcao m,int indice,double x){
        MundoAcao.Inimigo i=m.getInimigos().get(indice);
        i.corpo.posicionar(x,500-i.corpo.altura);return i;
    }
    private static void combate()throws Exception{
        MundoAcao m=mundo(false);
        var a=alvo(m,0,344);var b=alvo(m,1,354);
        m.getComandos().ataque=true;simular(m,.11);
        verificar(a.personagem.getVida()==40,"Preparação leve sem dano");
        simular(m,.23);
        verificar(a.personagem.getVida()==13&&b.personagem.getVida()==13,"Cada alvo recebe um único acerto na execução");
        simular(m,.8);verificar(m.getCombo()==1&&m.getAtaqueTempo()<0,"Um comando não executa combo automático");

        m=mundo(false);a=alvo(m,0,244);m.getComandos().ataque=true;simular(m,.35);
        verificar(a.personagem.getVida()==40,"Ataque não acerta atrás");
        m=mundo(false);a=alvo(m,0,415);m.getComandos().ataque=true;simular(m,.35);
        verificar(a.personagem.getVida()==40,"Ataque respeita alcance");
        m=mundo(false,new CorpoPlataforma.Bloco(337,350,10,150,false));
        a=alvo(m,0,354);m.getComandos().ataque=true;simular(m,.35);
        verificar(a.personagem.getVida()==40,"Parede bloqueia golpe");
        m=mundo(true,new CorpoPlataforma.Bloco(337,350,10,150,false));
        a=alvo(m,0,354);m.getComandos().ataque=true;simular(m,.4);
        verificar(a.personagem.getVida()==40,"Parede bloqueia projétil antes do alvo");

        m=mundo(false);a=alvo(m,0,350);
        m.getComandos().forte=true;simular(m,.28);
        verificar(a.personagem.getVida()==40&&m.isAtaqueForte(),"Forte anuncia preparação por 300 ms");
        simular(m,.08);verificar(a.personagem.getVida()<13,"Forte causa maior impacto");
        simular(m,.25);verificar(m.getAtaqueTempo()>0&&!m.isAtaqueAtivo(),"Recuperação forte maior que a leve");
        simular(m,.3);verificar(m.getAtaqueTempo()<0,"Forte encerra");
        m=mundo(false);m.getComandos().ataque=true;simular(m,.35);
        m.getComandos().ataque=true;simular(m,.12);
        verificar(m.getCombo()==2,"Buffer aceita novo comando nos últimos 100 ms");
        simular(m,.28);m.getComandos().ataque=true;simular(m,.15);
        verificar(m.getCombo()==3,"Três comandos executam três golpes");
        m=mundo(false);m.getComandos().ataque=true;simular(m,.20);
        m.getComandos().ataque=true;simular(m,.4);
        verificar(m.getCombo()==1&&m.getAtaqueTempo()<0,"Comando cedo expira sem formar fila");
    }
    private static void dashEReacao()throws Exception{
        MundoAcao m=mundo(false,new CorpoPlataforma.Bloco(352,300,24,200,false));
        m.getComandos().esquiva=true;simular(m,.03);
        double recarga=m.getRecargaEsquiva();
        m.getComandos().esquiva=true;simular(m,.03);
        verificar(m.getRecargaEsquiva()<recarga,"Dash não reinicia durante recarga");
        simular(m,.04);
        verificar(m.getEsquiva()>0&&m.getInvulneravel()==0,"Invulnerabilidade termina antes do deslocamento");
        simular(m,.15);
        verificar(m.getCorpo().x<=322.001&&m.getEsquiva()==0,"Dash bloqueado pela parede e termina");
        simular(m,.4);verificar(m.getRecargaEsquiva()==0,"Recarga de dash termina");

        m=mundo(false,new CorpoPlataforma.Bloco(386,300,25,200,false));
        var a=alvo(m,0,350);m.getComandos().ataque=true;simular(m,.14);
        verificar(a.estado==MundoAcao.EstadoIA.ATORDOADO,"Acerto aplica atordoamento");
        simular(m,.20);
        verificar(a.corpo.x+a.corpo.largura<=386.001,"Empurrão respeita parede");
        verificar(a.estado!=MundoAcao.EstadoIA.ATORDOADO&&a.protecaoAtordoamento>0,"Atordoamento termina com proteção contra repetição");
        Field atingir=MundoAcao.class.getDeclaredField("hitstop");atingir.setAccessible(true);atingir.setDouble(m,0);
        var metodo=MundoAcao.class.getDeclaredMethod("atingir",MundoAcao.Inimigo.class,int.class,String.class);
        metodo.setAccessible(true);
        metodo.invoke(m,a,a.personagem.getDefesa()+1,"arcano");
        verificar(a.estado!=MundoAcao.EstadoIA.ATORDOADO,"Acerto durante proteção não renova atordoamento");
        simular(m,.8);
        verificar(a.protecaoAtordoamento==0,"Proteção contra atordoamento expira");
        metodo.invoke(m,a,a.personagem.getDefesa()+1,"arcano");
        verificar(a.estado==MundoAcao.EstadoIA.ATORDOADO,"Novo atordoamento permitido após proteção");
    }
    private static void inimigos()throws Exception{
        MundoAcao m=mundo(false);var i=alvo(m,0,600);
        i.estado=MundoAcao.EstadoIA.PERSEGUICAO;i.tempo=100;
        simular(m,2.8);
        double distancia=Math.abs(i.corpo.centroX()-m.getCorpo().centroX());
        verificar(i.corpo.x<600&&distancia<=84,"Inimigo persegue até alcance");
        double x=i.corpo.x;simular(m,.4);
        verificar(Math.abs(i.corpo.x-x)<1&&i.corpo.vx==0,"Inimigo aguarda sem avançar durante recarga");
        m.getCorpo().x-=10;simular(m,.2);
        verificar(Math.abs(i.corpo.x-x)<1,"Histerese evita tremedeira no limite");
        i.tempo=0;simular(m,.02);
        verificar(i.estado==MundoAcao.EstadoIA.PREPARACAO,"Inimigo prepara ataque");
        int vida=m.getHeroi().getVida();
        m.getCorpo().posicionar(i.corpo.x+45,446);
        simular(m,.68);verificar(i.estado==MundoAcao.EstadoIA.ATAQUE,"Janela de ataque explícita");
        verificar(m.getHeroi().getVida()==vida,"Sair pela retaguarda evita golpe cuja direção foi anunciada");
        simular(m,.2);verificar(i.estado==MundoAcao.EstadoIA.RECUPERACAO,"Ataque entra em recuperação");

        m=mundo(false,new CorpoPlataforma.Bloco(440,425,35,75,false));
        i=alvo(m,0,520);i.estado=MundoAcao.EstadoIA.PERSEGUICAO;i.tempo=100;
        boolean saltou=false;
        for(int k=0;k<420;k++){m.atualizar(1.0/120);saltou|=i.corpo.vy<0;}
        verificar(saltou&&i.corpo.x<440,"IA supera obstáculo baixo por salto físico");
        CorpoPlataforma teste=new CorpoPlataforma(300,446,32,54);teste.noChao=true;
        verificar(!teste.saltoViavel(205,1000,List.of(new CorpoPlataforma.Bloco(0,500,350,100,false)),1400),"IA rejeita salto sem pouso");
    }
    private static void taxas()throws Exception{
        MundoAcao a=mundo(false),b=mundo(false),c=mundo(false);
        for(MundoAcao m:List.of(a,b,c)){
            m.getComandos().direita=true;
            var i=alvo(m,0,1100);i.estado=MundoAcao.EstadoIA.PERSEGUICAO;i.tempo=100;
        }
        for(int i=0;i<60;i++)a.atualizar(1.0/30);
        for(int i=0;i<120;i++)b.atualizar(1.0/60);
        for(int i=0;i<288;i++)c.atualizar(1.0/144);
        verificar(Math.abs(a.getCorpo().x-b.getCorpo().x)<.001&&Math.abs(a.getCorpo().x-c.getCorpo().x)<.001,"Movimento equivalente a 30, 60 e 144 Hz");
        verificar(Math.abs(a.getInimigos().get(0).corpo.x-c.getInimigos().get(0).corpo.x)<.001,"IA equivalente nas taxas externas");
        a.getComandos().ataque=true;a.atualizar(1.0/120);a.getComandos().ataque=true;
        a.limparEntrada();simular(a,.5);
        verificar(a.getCorpo().vx==0&&a.getCombo()==1,"Limpar entrada zera movimento e buffer");
    }
    public static void main(String[] args)throws Exception{
        pasta=Files.createTempDirectory("ecos-jogabilidade-");
        PrintStream original=System.out;
        try(PrintStream silencio=new PrintStream(OutputStream.nullOutputStream())){
            System.setOut(silencio);combate();dashEReacao();inimigos();taxas();
        }finally{
            System.setOut(original);
            try(var arquivos=Files.list(pasta)){for(Path p:arquivos.toList())Files.deleteIfExists(p);}
            Files.deleteIfExists(pasta);
        }
        System.out.println("OK: "+total+" verificações de jogabilidade.");
    }
}
