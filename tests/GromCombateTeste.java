import controller.*;
import model.*;
import view.util.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;

/** Integracao de Grom com fisica, eventos, danos, fases, recursos e save isolado. */
public final class GromCombateTeste {
    static int total;
    static final Pocao CURA=new Pocao("Sonda","Apenas testes",999);
    static void ok(boolean b,String s){if(!b)throw new AssertionError(s);total++;}
    static MundoAcao arena(boolean mago,boolean lab)throws Exception{
        GerenciadorJogo j=new GerenciadorJogo();j.iniciarJornada(mago?GerenciadorJogo.Classe.MAGO:GerenciadorJogo.Classe.GUERREIRO,"Sonda Grom");
        Properties p=j.getMundoAcao().dadosSave();p.setProperty("mapa","4");p.setProperty("x","700");p.setProperty("y","446");p.setProperty("xp","80");
        MundoAcao m=MundoAcao.carregar(j,p);if(lab)m.habilitarLaboratorioGrom();return m;
    }
    static CombateGrom boss(MundoAcao m){return m.getInimigos().get(0).grom;}
    static void passo(MundoAcao m,boolean curar){if(curar&&m.getHeroi().getVida()<m.getHeroi().getVidaTotal())CURA.usar(m.getHeroi());m.atualizar(1.0/120);}
    static void simular(MundoAcao m,double tempo,boolean curar){for(int n=0;n<(int)Math.ceil(tempo*120);n++)passo(m,curar);}
    static int fundo(MundoAcao.Inimigo i){
        BufferedImage b=new BufferedImage(620,560,BufferedImage.TYPE_INT_ARGB);Graphics2D g=b.createGraphics();
        g.translate(310-i.corpo.centroX(),500-i.corpo.base());ArteGrom.desenharSprite(g,i);g.dispose();
        int yMax=-1;for(int y=0;y<560;y++)for(int x=0;x<620;x++)if((b.getRGB(x,y)>>>24)>64)yMax=y;
        return yMax;
    }
    static void ataques()throws Exception{
        MundoAcao m=arena(false,true);CombateGrom b=boss(m);b.pularApresentacao();var i=b.inimigo;
        Set<Long> poses=new HashSet<>();int contatos=0;
        for(CombateGrom.Ataque a:CombateGrom.Ataque.values()){
            b.depurarFase(3);simular(m,2.3,true);m.getCorpo().posicionar(700,446);b.depurarAtaque(a);
            int vida=m.getHeroi().getVida();simular(m,a.preparar*.5,true);
            ok(m.getHeroi().getVida()==vida,"Preparacao inofensiva "+a);
            double maoInicial=b.pose.mao[1].y,troncoInicial=b.pose.troncoY;
            double maoAnterior=b.pose.mao[1].y,maiorPasso=0;
            boolean executou=false,recuperou=false,expos=false,voou=false;double maiorAltura=0;
            for(int n=0;n<(a.preparar+a.executar+a.recuperar+a.expor+.2)*120;n++){
                passo(m,true);
                maiorPasso=Math.max(maiorPasso,Math.abs(b.pose.mao[1].y-maoAnterior));maoAnterior=b.pose.mao[1].y;
                executou|=b.estado()==CombateGrom.Estado.EXECUTANDO;
                recuperou|=b.estado()==CombateGrom.Estado.RECUPERANDO;expos|=b.vulneravel();
                maiorAltura=Math.max(maiorAltura,b.solo()-i.corpo.base());voou|=!i.corpo.noChao;
                if(n%48==0&&b.estado()!=CombateGrom.Estado.MORRENDO){
                    int fim=fundo(i);if(i.corpo.noChao){ok(fim>=497&&fim<=501,"Raiz do rig no apoio fisico "+a+" fundo="+fim);contatos++;}
                    poses.add(Double.doubleToLongBits(b.pose.mao[1].y+100*b.pose.troncoY+b.pose.cabecaAngulo));
                }
                if(a!=CombateGrom.Ataque.SALTO)ok(Math.abs(i.corpo.base()-b.solo())<.001,"Sem flutuacao em "+a);
            }
            ok(executou&&recuperou&&expos,"Tres etapas e contra-ataque "+a);
            if(a==CombateGrom.Ataque.ESMAGAMENTO||a==CombateGrom.Ataque.GARRA||a==CombateGrom.Ataque.RAIZES)ok(maiorPasso<40,"Sem teleporte do braco na recuperacao: "+a+" passo="+maiorPasso);
            if(a==CombateGrom.Ataque.SALTO)ok(voou&&maiorAltura>140&&i.corpo.noChao,"Salto excepcional com aterrissagem");
            if(a==CombateGrom.Ataque.RAIZES||a==CombateGrom.Ataque.PRISAO)ok(m.getHeroi().personagemVivo(),"Raizes nao bloqueiam toda a arena");
        }
        ok(poses.size()>30,"Movimentos corporais distintos ao longo dos ataques");
        b.depurarAtaque(CombateGrom.Ataque.ESMAGAMENTO);simular(m,.85+.31,true);
        ok(m.getProjeteis().stream().anyMatch(p->p.deGrom&&p.elemento.equals("onda-grom")),"Onda nao colide incorretamente com o proprio chao");
        System.out.println("OK: 11 ataques completos; "+contatos+" amostras reais do rig e "+poses.size()+" poses corporais.");
    }
    static void fasesMorteSave()throws Exception{
        Path pasta=Files.createTempDirectory("ecos-grom-integracao-");
        try{
            MundoAcao m=arena(true,false);m.definirArquivoSave(pasta.resolve("partida.properties"));CombateGrom b=boss(m);var i=b.inimigo;
            int vida=m.getHeroi().getVida();m.getComandos().ataque=true;simular(m,1,false);
            ok(m.getHeroi().getVida()==vida&&i.personagem.getVida()==i.personagem.getVidaTotal(),"Introducao protege jogador e chefe");
            b.pularApresentacao();
            for(int fase=1;fase<=3;fase++){
                b.receberGolpe(99999,"arcano",true);
                if(fase<3){ok(i.personagem.getVida()==(int)(i.personagem.getVidaTotal()*(fase==1?.65:.30)),"Burst limitado ao proximo limiar");
                    simular(m,9,true);ok(b.fase()==fase+1,"Transicao real fase "+(fase+1));}
            }
            ok(!i.vivo()&&b.estado()==CombateGrom.Estado.MORRENDO&&!i.premiado,"Morte preserva corpo e adia recompensa");
            m.salvar();
            Properties pendente=persistence.GerenciadorSave.ler(pasta.resolve("partida.properties"));
            MundoAcao retomado=MundoAcao.carregar(new GerenciadorJogo(),pendente);retomado.definirArquivoSave(pasta.resolve("retomado.properties"));
            ok(boss(retomado).estado()==CombateGrom.Estado.MORRENDO&&!boss(retomado).inimigo.premiado,"Save durante cinematica retoma derrota sem repetir luta");
            int moedasRetomadas=retomado.getMoedas();retomado.pularCenaGrom();retomado.pularCenaGrom();
            ok(retomado.getFatos().contains("grom")&&retomado.getMoedas()==moedasRetomadas+90,"Skip apos carga premia uma vez");
            ok(m.getProjeteis().stream().noneMatch(p->p.deGrom)&&b.raizes().isEmpty()&&b.flores().isEmpty(),"Ofensiva removida na morte");
            int moedas=m.getMoedas();simular(m,4,true);ok(!i.premiado,"Destruicao nao termina antes de 5s");
            simular(m,4,true);ok(i.premiado&&m.getMoedas()==moedas+90&&m.getFatos().contains("grom"),"Recompensa apos cinematica");
            b.pularApresentacao();simular(m,3,true);ok(m.getMoedas()==moedas+90,"Recompensa idempotente");
            Properties salvo=persistence.GerenciadorSave.ler(pasta.resolve("partida.properties"));
            MundoAcao carga=MundoAcao.carregar(new GerenciadorJogo(),salvo);
            ok(carga.getFatos().contains("grom")&&carga.getInimigos().isEmpty(),"Save nao recria chefe derrotado");
            ok(b.transicoes()==2,"Duas transicoes, uma por limiar");
        }finally{try(var arquivos=Files.list(pasta)){for(Path p:arquivos.toList())Files.delete(p);}Files.delete(pasta);}
    }
    static void iaEDano()throws Exception{
        MundoAcao m=arena(false,true);CombateGrom b=boss(m);b.pularApresentacao();
        CombateGrom.Ataque ultimo=null;int decisoes=0;Set<CombateGrom.Ataque> vistos=EnumSet.noneOf(CombateGrom.Ataque.class);
        for(int fase=1;fase<=3;fase++){
            b.depurarFase(fase);simular(m,2.3,true);
            for(int n=0;n<7200;n++){
                m.getCorpo().posicionar((n/1200)%2==0?b.inimigo.corpo.x-175:80,446);
                passo(m,true);
                if(b.estado()==CombateGrom.Estado.PREPARANDO&&b.tempo()<.000001){
                    ok(b.ataque()!=ultimo,"IA nao repete ataque consecutivo");ultimo=b.ataque();vistos.add(ultimo);decisoes++;
                }
            }
        }
        ok(decisoes>20&&vistos.size()>=8,"IA varia ataques conforme fase/distancia: "+vistos);
        // Colisao da garra so durante execucao e sem dano duplicado no mesmo golpe.
        b.depurarAtaque(CombateGrom.Ataque.GARRA);m.getCorpo().posicionar(b.inimigo.corpo.centroX()+100-15,446);
        int antes=m.getHeroi().getVida();simular(m,.45,false);ok(m.getHeroi().getVida()==antes,"Garra nao acerta antes do contato");
        simular(m,1.1,false);int perda=antes-m.getHeroi().getVida();
        ok(perda<=Math.ceil(m.getHeroi().getVidaTotal()*.25),"Garra nao aplica dano repetido");
        System.out.println("OK: IA tomou "+decisoes+" decisoes; poderes observados="+vistos);
    }
    static void areasERecursos()throws Exception{
        for(boolean mago:new boolean[]{false,true}){
            MundoAcao m=arena(mago,true);CombateGrom b=boss(m);b.pularApresentacao();b.depurarFase(3);simular(m,2.3,true);
            b.depurarAtaque(CombateGrom.Ataque.RAIZES);simular(m,1.2,true);
            ok(b.raizes().size()==5,"Padrao avancado de cinco raizes");
            ok(b.raizes().stream().noneMatch(CombateGrom.Raiz::ativa),"Solo avisa antes da colisao");
            double[] centros=b.raizes().stream().mapToDouble(r->r.x).sorted().toArray();
            ok(centros[0]>100||centros[4]<1400,"Existe espaco fora do padrao");
            simular(m,.9,true);ok(b.raizes().stream().anyMatch(r->r.crescimento()>0),"Raizes crescem gradualmente");
            b.depurarAtaque(CombateGrom.Ataque.FLORES);simular(m,1.5,true);
            ok(b.flores().size()<=3&&!b.flores().isEmpty(),"Flores limitadas");
            var flor=b.flores().get(0);m.getCorpo().posicionar(flor.x-60,446);
            for(int n=0;n<2;n++){m.getComandos().ataque=true;simular(m,.8,true);}
            ok(!flor.viva(),"Duas acoes reais destroem flor com "+(mago?"Mago":"Guerreiro"));
            b.depurarAtaque(CombateGrom.Ataque.ESMAGAMENTO);simular(m,2.5,true);
            ok(b.vulneravel(),"Janela para testar nucleo");
            int normal=b.receberGolpe(80,"fisico",false,false),core=b.receberGolpe(80,"arcano",false,true);
            ok(core>normal,"Acerto espacial no nucleo acrescenta dano");
            for(int n=0;n<25;n++){b.receberGolpe(10,"fisico",true);passo(m,true);}
            ok(b.estado()==CombateGrom.Estado.ATORDOADO,"Golpes fortes quebram postura na janela");
            simular(m,1.8,true);b.receberGolpe(10,"fisico",true);
            ok(b.estado()!=CombateGrom.Estado.ATORDOADO,"Imunidade impede atordoamento permanente");
        }
        MundoAcao sessenta=arena(false,true),centovinte=arena(false,true);
        for(MundoAcao m:new MundoAcao[]{sessenta,centovinte}){boss(m).pularApresentacao();boss(m).depurarAtaque(CombateGrom.Ataque.INVESTIDA);}
        for(int n=0;n<180;n++)sessenta.atualizar(1.0/60);
        for(int n=0;n<360;n++)centovinte.atualizar(1.0/120);
        ok(Math.abs(boss(sessenta).inimigo.corpo.x-boss(centovinte).inimigo.corpo.x)<1,"Investida independente do FPS");
        ok(boss(sessenta).estado()==boss(centovinte).estado(),"Mesmo estado a 60/120 Hz");
        // Skip e save desligado no laboratorio, mesmo quando o usuario tenta salvar manualmente.
        MundoAcao lab=arena(false,true);var b=boss(lab);b.inimigo.personagem.receberDano(99999);passo(lab,true);b.pularApresentacao();int moedas=lab.getMoedas();
        b.pularApresentacao();ok(lab.getMoedas()==moedas&&b.inimigo.premiado,"Skip idempotente da morte");
        b.reiniciar();ok(b.fase()==1&&b.estado()==CombateGrom.Estado.DESPERTANDO&&b.inimigo.personagem.getVida()==b.inimigo.personagem.getVidaTotal()&&!lab.getFatos().contains("grom"),"Restart do laboratorio limpa estado/progressao temporaria");
        Path pasta=Files.createTempDirectory("ecos-grom-lab-save-");
        try{Path arquivo=pasta.resolve("nao-gravar.properties");lab.definirArquivoSave(arquivo);lab.salvar();ok(!Files.exists(arquivo),"Laboratorio nunca escreve save");}finally{Files.delete(pasta);}
    }
    static void camera()throws Exception{
        MundoAcao m=arena(false,true);CombateGrom b=boss(m);b.pularApresentacao();
        for(double chefeX:new double[]{220,700,1160})for(double jogadorX:new double[]{20,700,1450})
            for(var ataque:new CombateGrom.Ataque[]{CombateGrom.Ataque.ESMAGAMENTO,CombateGrom.Ataque.GARRA,CombateGrom.Ataque.SALTO}){
                b.inimigo.corpo.posicionar(chefeX,340);m.getCorpo().posicionar(jogadorX,446);b.depurarAtaque(ataque);
                for(int n=0;n<(ataque.preparar+ataque.executar)*120;n++){
                    passo(m,true);if(n%20!=0)continue;
                    var e=CameraGrom.calcular(b.inimigo,m.getCorpo(),1500);
                    for(int lado=0;lado<2;lado++){
                        var garra=b.garra(lado);
                        ok((garra.getMinX()-e.camera())*e.zoom()>-1&&(garra.getMaxX()-e.camera())*e.zoom()<961,"Garra enquadrada nos extremos");
                    }
                    double topo=(500+(AnimadorGrom.limites(b.inimigo).getMinY()-500)*e.zoom()-40)*4/3;
                    ok(topo>155,"Topo/maos preservados abaixo do HUD no salto");
                    ok((m.getCorpo().x-e.camera())*e.zoom()>=0&&(m.getCorpo().x+30-e.camera())*e.zoom()<=960,"Jogador enquadrado");
                }
            }
    }
    static void ondas(){
        int[] topo={999,999},base={-1,-1};
        for(int n=0;n<2;n++){
            MundoAcao.Projetil p=new MundoAcao.Projetil(80,80,n==0?280:-280,0,20,true,"onda-grom");p.deGrom=true;
            BufferedImage img=new BufferedImage(160,128,BufferedImage.TYPE_INT_ARGB);Graphics2D g=img.createGraphics();EfeitosMagia.projetil(g,p,0);g.dispose();
            for(int y=0;y<img.getHeight();y++)for(int x=0;x<img.getWidth();x++)if((img.getRGB(x,y)>>>24)>=64){topo[n]=Math.min(topo[n],y);base[n]=Math.max(base[n],y);}
        }
        ok(topo[0]==topo[1]&&base[0]==base[1],"Onda para esquerda espelha horizontalmente sem virar o terreno de cabeca para baixo");
    }
    public static void main(String[] args)throws Exception{
        var original=System.out;try(var silencio=new java.io.PrintStream(java.io.OutputStream.nullOutputStream())){
            System.setOut(silencio);ataques();fasesMorteSave();iaEDano();areasERecursos();camera();ondas();
        }finally{System.setOut(original);}
        System.out.println("OK: "+total+" verificacoes de Grom (rig, 11 ataques, salto, IA, fases, morte, recompensa e save).");
    }
}
