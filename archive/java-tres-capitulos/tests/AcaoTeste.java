import controller.*;
import model.*;
import persistence.GerenciadorSave;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Testes deterministas, sem janela ou bibliotecas externas. */
public final class AcaoTeste {
    private static int total;
    private static Path pasta;
    private static void conferir(boolean valor,String mensagem){if(!valor)throw new AssertionError(mensagem);total++;}
    private static void passos(MundoAcao m,double segundos){for(int i=0;i<(int)(segundos*120);i++)m.atualizar(1.0/120);}
    private static MundoAcao novo(boolean mago){GerenciadorJogo j=new GerenciadorJogo();j.iniciarJornada(mago?GerenciadorJogo.Classe.MAGO:GerenciadorJogo.Classe.GUERREIRO,"Teste");MundoAcao m=j.getMundoAcao();m.definirArquivoSave(pasta.resolve("teste.properties"));m.finalizarIntroducao();return m;}
    private static void ir(MundoAcao m,String id){RegiaoEldoria.Ponto p=m.getMapa().pontos().stream().filter(a->a.id().equals(id)).findFirst().orElseThrow();m.getCorpo().posicionar(p.x()-15,p.y()-54);m.getComandos().interagir=true;m.atualizar(1.0/120);}
    private static void esperarSaveInvalido(Properties p)throws Exception{try{GerenciadorSave.validar(p);}catch(IOException e){total++;return;}throw new AssertionError("Save invalido foi aceito");}
    private static void fisica(){
        List<CorpoPlataforma.Bloco> terreno=List.of(new CorpoPlataforma.Bloco(0,500,900,100,false),new CorpoPlataforma.Bloco(400,340,30,160,false),new CorpoPlataforma.Bloco(150,390,160,16,true));
        CorpoPlataforma c=new CorpoPlataforma(50,200,30,54);for(int i=0;i<300;i++)c.atualizar(1.0/120,terreno);
        conferir(c.noChao&&Math.abs(c.base()-500)<.01,"Colisao com chao");
        c.pedirPulo();double menor=c.y;for(int i=0;i<70;i++){c.atualizar(1.0/120,terreno);menor=Math.min(menor,c.y);}conferir(446-menor>125,"Pulo alcanca plataformas");
        c.posicionar(50,446);c.atualizar(.02,terreno);c.pedirPulo();c.atualizar(.02,terreno);c.soltarPulo();menor=c.y;for(int i=0;i<90;i++){c.atualizar(1.0/120,terreno);menor=Math.min(menor,c.y);}conferir(446-menor<70,"Altura variavel");
        c.posicionar(170,200);for(int i=0;i<100;i++)c.atualizar(1.0/120,terreno);conferir(Math.abs(c.base()-390)<.01,"Plataforma atravessavel recebe queda");
        c.descer();for(int i=0;i<100;i++)c.atualizar(1.0/120,terreno);conferir(Math.abs(c.base()-500)<.01,"Descer plataforma");
        c.posicionar(350,446);for(int i=0;i<90;i++){c.vx=800;c.atualizar(1.0/120,terreno);}conferir(c.x<=370.001,"Parede impede atravessamento em alta velocidade");
        CorpoPlataforma a=new CorpoPlataforma(0,100,30,54),b=new CorpoPlataforma(0,100,30,54);a.vx=b.vx=100;
        for(int i=0;i<120;i++)a.atualizar(1.0/120,List.of());for(int i=0;i<60;i++)b.atualizar(1.0/60,List.of());
        conferir(Math.abs(a.x-b.x)<.01&&Math.abs(a.y-b.y)<.01,"Movimento independente da renderizacao");
        c.posicionar(50,446);c.atualizar(.02,terreno);c.atualizar(.04,List.of());c.pedirPulo();c.atualizar(.01,List.of());conferir(c.vy<0,"Coyote time");
        c.posicionar(50,425);c.vy=250;c.pedirPulo();for(int i=0;i<15;i++)c.atualizar(1.0/120,terreno);conferir(c.vy<0,"Jump buffering");
    }
    private static void combate()throws Exception{
        MundoAcao m=novo(false);conferir(m.getHeroi() instanceof Guerreiro,"Reutiliza Guerreiro");conferir(m.getBolsa().getAtaqueTotal()==32,"Arma inicial integrada");
        ir(m,"saida0");conferir(m.getMapa().id()==1,"Transicao vila/floresta");
        MundoAcao.Inimigo i=m.getInimigos().get(0);i.estado=MundoAcao.EstadoIA.RECUPERACAO;i.tempo=20;
        m.getCorpo().posicionar(i.corpo.x-55,446);m.getComandos().ataque=true;m.atualizar(1.0/120);
        conferir(i.personagem.getVida()==40,"Antecipacao nao causa dano");
        boolean pausou=false,iluminou=false;
        for(int quadro=0;quadro<40;quadro++){m.atualizar(1.0/120);pausou|=m.getHitstop()>0;iluminou|=i.clarão>0;}
        conferir(pausou&&iluminou,"Impacto produz hitstop e flash temporarios");
        conferir(i.personagem.getVida()==13,"Dano apenas uma vez nos quadros ativos com bonus da arma");
        passos(m,.2);m.getComandos().ataque=true;passos(m,.4);conferir(!i.vivo()&&m.getMoedas()==45,"Morte concede recompensa uma vez");int moedas=m.getMoedas();passos(m,1);conferir(m.getMoedas()==moedas,"Recompensa nao duplica");
        MundoAcao mago=novo(true);ir(mago,"saida0");mago.getComandos().especial=true;passos(mago,.2);
        conferir(((Mago)mago.getHeroi()).getMana()==30,"Especial consome mana original");conferir(!mago.getProjeteis().isEmpty(),"Mago dispara projetil real");
        mago.getComandos().meditar=true;passos(mago,.02);conferir(((Mago)mago.getHeroi()).getMana()==60,"Meditar original recupera mana");
        double x=mago.getCorpo().x;mago.getComandos().esquiva=true;passos(mago,.02);conferir(mago.getCorpo().x>x&&mago.getInvulneravel()>0&&mago.getRecargaEsquiva()>0,"Esquiva move e possui invulnerabilidade e recarga");
        MundoAcao normal=novo(false),dificil=novo(false);ir(normal,"saida0");ir(dificil,"saida0");dificil.setDificil(true);
        for(MundoAcao mundo:List.of(normal,dificil)){MundoAcao.Inimigo primeiro=mundo.getInimigos().get(0);mundo.getCorpo().posicionar(primeiro.corpo.x-55,446);primeiro.estado=MundoAcao.EstadoIA.PERSEGUICAO;primeiro.tempo=0;mundo.atualizar(1.0/120);}
        conferir(normal.getInimigos().get(0).tempo>dificil.getInimigos().get(0).tempo,"Dificuldade muda aviso de ataque, nao apenas vida");
        MundoAcao.Inimigo atacante=normal.getInimigos().get(0);atacante.estado=MundoAcao.EstadoIA.PREPARACAO;atacante.tempo=0;passos(normal,.02);int ferido=normal.getHeroi().getVida();
        atacante.estado=MundoAcao.EstadoIA.PREPARACAO;atacante.tempo=0;passos(normal,.02);conferir(normal.getHeroi().getVida()==ferido,"Invulnerabilidade impede dano consecutivo");
    }
    private static void campanhaESave()throws Exception{
        MundoAcao m=novo(false);ir(m,"lia");m.escolher(1);conferir(m.getFatos().contains("missaoTomas"),"Missao aceita");
        ir(m,"saida0");ir(m,"erva1");ir(m,"erva1");conferir(m.getFatos().contains("erva1"),"Coleta persistente");ir(m,"caverna");
        ir(m,"irmao");m.escolher(1);conferir(m.getFatos().contains("tomas"),"Resgate de Tomas");ir(m,"erva2");ir(m,"bau2");int ataque=m.getBolsa().getAtaqueTotal();ir(m,"bau2");conferir(m.getBolsa().getAtaqueTotal()==ataque,"Bau nao duplica arma");
        ir(m,"reliquia");conferir(!m.getFatos().contains("reliquia"),"Miniboss protege memoria");
        ir(m,"volta2");ir(m,"ruinas");MundoAcao entradaLivre=MundoAcao.carregar(new GerenciadorJogo(),m.dadosSave());entradaLivre.definirArquivoSave(pasta.resolve("entrada.properties"));ir(entradaLivre,"arena");conferir(entradaLivre.getMapa().id()==4,"Arena permite avancar sem memoria ou runas");
        conferir(m.getMapa().pontos().stream().noneMatch(p->p.tipo().equals("runa")),"Runas removidas do caminho");ir(m,"descanso3");m.salvar();
        Properties dados=GerenciadorSave.ler(pasta.resolve("teste.properties"));
        GerenciadorJogo carregado=new GerenciadorJogo();MundoAcao outro=MundoAcao.carregar(carregado,dados);
        conferir(outro.getMapa().id()==3&&outro.getFatos().equals(m.getFatos()),"Save restaura mapa e missoes");
        conferir(outro.getBolsa().getAtaqueTotal()==m.getBolsa().getAtaqueTotal()&&outro.getMoedas()==m.getMoedas(),"Save restaura arma e moedas");
        Properties ruim=new Properties();ruim.putAll(dados);ruim.setProperty("x","NaN");esperarSaveInvalido(ruim);
        ruim.putAll(dados);ruim.setProperty("itens","100000");esperarSaveInvalido(ruim);
        ruim.putAll(dados);ruim.setProperty("classe","INVALIDA");esperarSaveInvalido(ruim);
        ruim.putAll(dados);ruim.setProperty("item.0.valor","-5");esperarSaveInvalido(ruim);
        try{MundoAcao.carregar(carregado,ruim);throw new AssertionError("Carga invalida aceita");}catch(IOException esperado){conferir(carregado.getMundoAcao()==outro,"Save invalido preserva sessao ativa");}
        ruim.putAll(dados);ruim.setProperty("fatos","selo");esperarSaveInvalido(ruim);
        conferir(Files.isRegularFile(pasta.resolve("teste.properties.bak")),"Backup de save existente");
        outro.definirArquivoSave(pasta.resolve("carregado.properties"));outro.getHeroi().receberDano(9999);outro.respawn();conferir(outro.getMapa().id()==3&&outro.getHeroi().getVida()==outro.getHeroi().getVidaTotal(),"Respawn retorna ao checkpoint e restaura vida");
    }
    private static void abater(MundoAcao m,String id){
        MundoAcao.Inimigo alvo=m.getInimigos().stream().filter(i->i.id.equals(id)).findFirst().orElseThrow();
        for(MundoAcao.Inimigo i:m.getInimigos()){i.estado=MundoAcao.EstadoIA.RECUPERACAO;i.tempo=100;}
        int limite=0;
        while(alvo.vivo()&&limite++<50){
            m.getCorpo().posicionar(alvo.corpo.x-45,446);m.getComandos().ataque=true;passos(m,.65);
        }
        conferir(!alvo.vivo(),"Combate real derrota "+id);
    }
    private static void finalizarCapitulo()throws Exception{
        MundoAcao m=novo(false);ir(m,"saida0");ir(m,"caverna");ir(m,"bau2");abater(m,"sentinela");
        ir(m,"reliquia");conferir(m.getFatos().contains("reliquia"),"Memoria liberada apos miniboss");m.escolher(1);
        ir(m,"volta2");ir(m,"ruinas");ir(m,"arena");
        conferir(m.getMapa().id()==4&&!m.getDialogo().isEmpty(),"Entrada cinematografica de Grom");m.escolher(1);
        MundoAcao.Inimigo grom=m.getInimigos().get(0);
        m.getCorpo().posicionar(700,446);grom.estado=MundoAcao.EstadoIA.PREPARACAO;grom.tempo=.02;grom.padrao=2;
        passos(m,.05);conferir(m.getPerigos().size()==3,"Grom invoca raizes telegrafadas na primeira fase");
        grom.personagem.receberDano(280);grom.estado=MundoAcao.EstadoIA.PREPARACAO;grom.tempo=.01;grom.padrao=4;
        passos(m,.02);conferir(m.getPerigos().size()==8,"Segunda fase amplia padrao de raizes");
        grom.estado=MundoAcao.EstadoIA.PREPARACAO;grom.tempo=.01;grom.padrao=5;double antes=grom.corpo.x;
        passos(m,.05);conferir(grom.investida>0&&Math.abs(grom.corpo.x-antes)<50,"Investida continua sem teleporte");
        // Isola o acerto e a recompensa depois de validar os padroes temporais.
        grom.investida=0;abater(m,"grom");conferir(m.getFatos().contains("grom"),"Derrota do chefe altera historia");
        ir(m,"selo");Properties escolhaPendente=m.dadosSave();m.escolher(1);conferir(!m.isVitoria()&&m.getFatos().contains("restaurou"),"Restaurar abre o próximo capítulo");
        m.escolher(1);
        MundoAcao alternativo=MundoAcao.carregar(new GerenciadorJogo(),escolhaPendente);alternativo.definirArquivoSave(pasta.resolve("alternativo.properties"));
        ir(alternativo,"selo");conferir(alternativo.getDialogo().equals("final"),"Save durante escolha permite retomar decisao");alternativo.escolher(2);
        conferir(!alternativo.isVitoria()&&alternativo.getFatos().contains("libertou"),"Libertar preserva a escolha de Grom");
        MundoAcao antigo=MundoAcao.carregar(new GerenciadorJogo(),m.dadosSave());
        conferir(!antigo.isVitoria()&&antigo.getFatos().contains("restaurou"),"Save da antiga conclusão agora pode avançar");

        ir(m,"canais");conferir(m.getMapa().id()==5,"Passagem para os canais");
        ir(m,"descanso5");ir(m,"campanario");m.escolher(1);
        ir(m,"arquivo");conferir(m.getMapa().id()==6,"Arquivo aguarda o segundo selo");
        MundoAcao.Inimigo vespera=m.getInimigos().get(0);
        vespera.estado=MundoAcao.EstadoIA.PREPARACAO;vespera.tempo=0;vespera.padrao=2;
        passos(m,.02);conferir(m.getProjeteis().size()==2,"Véspera usa repique bilateral");
        vespera.personagem.receberDano(vespera.personagem.getVidaTotal()/2+15);
        vespera.estado=MundoAcao.EstadoIA.PREPARACAO;vespera.tempo=0;vespera.padrao=2;
        passos(m,.02);conferir(m.getProjeteis().size()==6,"Véspera duplica ondas na segunda fase");
        abater(m,"vespera");ir(m,"seloSino");m.escolher(1);
        ir(m,"arquivo");conferir(m.getMapa().id()==7,"Segundo selo abre o arquivo");
        ir(m,"descanso7");m.salvar();
        MundoAcao recarga=MundoAcao.carregar(new GerenciadorJogo(),m.dadosSave());
        conferir(recarga.getMapa().id()==7&&recarga.getFatos().contains("seloSino"),"Save guarda o Arquivo e segundo selo");
        MundoAcao.Inimigo arquivista=m.getInimigos().stream().filter(i->i.id.equals("arquivista")).findFirst().orElseThrow();
        arquivista.alvo=1700;arquivista.estado=MundoAcao.EstadoIA.PREPARACAO;arquivista.tempo=0;arquivista.padrao=2;
        passos(m,.02);conferir(m.getPerigos().size()==3&&m.getPerigos().stream().allMatch(p->p.tipo.equals("tinta")&&p.espera>0),"Arquivista marca colunas antes de causar dano");
        abater(m,"arquivista");ir(m,"seloArquivo");Properties desfechoPendente=m.dadosSave();m.escolher(1);
        conferir(m.isVitoria()&&m.getFatos().contains("nomesVivos"),"Desfecho das famílias");
        MundoAcao finalVeu=MundoAcao.carregar(new GerenciadorJogo(),desfechoPendente);
        finalVeu.definirArquivoSave(pasta.resolve("finalVeu.properties"));ir(finalVeu,"seloArquivo");finalVeu.escolher(2);
        conferir(finalVeu.isVitoria()&&finalVeu.getFatos().contains("nomesVeu"),"Desfecho dos espíritos");
        conferir(MundoAcao.carregar(new GerenciadorJogo(),finalVeu.dadosSave()).getMensagem().contains("amanhecer"),"Save final recupera o epílogo");
    }
    private static void conversar(){
        MundoAcao m=novo(true);int moedas=m.getMoedas();
        ir(m,"ferreiro");m.escolher(2);
        conferir(m.getDialogo().equals("conversa")&&m.getMensagem().contains("Grom"),"Dica do ferreiro permanece aberta");
        m.escolher(1);
        ir(m,"mercador");m.escolher(5);
        conferir(m.getDialogo().equals("conversa")&&m.getMensagem().contains("fitas")&&m.getMoedas()==moedas,"Relato da Mira independente da loja");
        m.fecharDialogo();
        conferir(m.getDialogo().isEmpty(),"Fechar conversa volta à exploração");
    }
    public static void main(String[]args)throws Exception{
        pasta=Files.createTempDirectory("ecos-testes-");PrintStream original=System.out;
        try(PrintStream silencio=new PrintStream(OutputStream.nullOutputStream())){System.setOut(silencio);fisica();combate();campanhaESave();finalizarCapitulo();conversar();}
        finally{System.setOut(original);try(var arquivos=Files.list(pasta)){for(Path arquivo:arquivos.toList())Files.deleteIfExists(arquivo);}Files.deleteIfExists(pasta);}
        System.out.println("OK: "+total+" verificacoes de fisica, combate, campanha e save.");
    }
}
