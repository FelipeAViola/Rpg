package view.util;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.Array;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Path;
import java.util.Optional;

/** XInput do Windows via FFM, carregado opcionalmente para preservar o runtime Java 17. */
public final class ControleXbox {
    public static final int CIMA=0x0001, BAIXO=0x0002, ESQUERDA=0x0004, DIREITA=0x0008;
    public static final int MENU=0x0010, LB=0x0100, RB=0x0200, A=0x1000, B=0x2000, X=0x4000, Y=0x8000;
    public static final int DESCONECTADO=-1;
    private static final int ZONA_MORTA=12_000;

    private MethodHandle lerEstado;
    private Object segmento;
    private ByteBuffer estado;
    private int controle=-1;
    private long sondarDepois;

    public ControleXbox() {
        if (Runtime.version().feature()<22 || !System.getProperty("os.name","").startsWith("Windows")) return;
        try {
            Class<?> arena=ffm("Arena"), segmentoTipo=ffm("MemorySegment"), simbolos=ffm("SymbolLookup");
            Class<?> linker=ffm("Linker"), descriptor=ffm("FunctionDescriptor");
            Class<?> layout=ffm("MemoryLayout"), layouts=ffm("ValueLayout");
            Object memoria=arena.getMethod("ofAuto").invoke(null);
            Path biblioteca=Path.of(System.getenv("SystemRoot"),"System32","XInput1_4.dll");
            Object lookup=simbolos.getMethod("libraryLookup",Path.class,arena).invoke(null,biblioteca,memoria);
            Optional<?> simbolo=(Optional<?>)simbolos.getMethod("find",String.class).invoke(lookup,"XInputGetState");
            if (simbolo.isEmpty()) return;
            Object inteiro=layouts.getField("JAVA_INT").get(null);
            Object argumentos=Array.newInstance(layout,2);
            Array.set(argumentos,0,inteiro);
            Array.set(argumentos,1,layouts.getField("ADDRESS").get(null));
            Object assinatura=descriptor.getMethod("of",layout,argumentos.getClass()).invoke(null,inteiro,argumentos);
            Object opcoes=Array.newInstance(ffm("Linker$Option"),0);
            Object abi=linker.getMethod("nativeLinker").invoke(null);
            MethodHandle funcao=(MethodHandle)linker.getMethod("downcallHandle",segmentoTipo,descriptor,opcoes.getClass())
                    .invoke(abi,simbolo.get(),assinatura,opcoes);
            // DWORD dwPacketNumber seguido por XINPUT_GAMEPAD, 16 bytes no total.
            segmento=arena.getMethod("allocate",long.class,long.class).invoke(memoria,16L,4L);
            estado=((ByteBuffer)segmentoTipo.getMethod("asByteBuffer").invoke(segmento)).order(ByteOrder.LITTLE_ENDIAN);
            lerEstado=funcao;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException indisponivel) {
            lerEstado=null;
        }
    }

    public int botoes() {
        if (lerEstado==null) return DESCONECTADO;
        try {
            if (controle>=0 && ler(controle)) return lerBotoes();
            controle=-1;
            long agora=System.nanoTime();
            if (agora<sondarDepois) return DESCONECTADO;
            sondarDepois=agora+500_000_000;
            for (int i=0;i<4;i++) {
                if (ler(i)) { controle=i;return lerBotoes(); }
            }
        } catch (Error erro) {
            throw erro;
        } catch (Throwable indisponivel) {
            lerEstado=null;
        }
        return DESCONECTADO;
    }

    private boolean ler(int indice) throws Throwable { return (int)lerEstado.invoke(indice,segmento)==0; }

    private int lerBotoes() {
        int botoes=Short.toUnsignedInt(estado.getShort(4));
        int x=estado.getShort(8),y=estado.getShort(10);
        if (x < -ZONA_MORTA) botoes|=ESQUERDA;
        if (x > ZONA_MORTA) botoes|=DIREITA;
        if (y < -ZONA_MORTA) botoes|=BAIXO;
        if (y > ZONA_MORTA) botoes|=CIMA;
        return botoes;
    }

    private static Class<?> ffm(String nome) throws ClassNotFoundException {
        return Class.forName("java.lang.foreign."+nome);
    }
}
