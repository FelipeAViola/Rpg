package view.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/** Leitura do XInput em processo auxiliar. A thread do Swing só consulta a máscara publicada. */
public final class ControleXInput implements AutoCloseable {
    public static final int CIMA=1, BAIXO=2, ESQUERDA=4, DIREITA=8, START=16, BACK=32;
    public static final int LS=0x40, RS=0x80;
    public static final int LB=0x100, RB=0x200, A=0x1000, B=0x2000, X=0x4000, Y=0x8000;
    public static final int LT=0x10000, RT=0x20000;
    public static final int CIMA_MENU=CIMA|0x40000;

    private final AtomicInteger estado = new AtomicInteger(-1);
    private Process processo;
    private boolean fechado;

    public ControleXInput() {
        if (!System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows")) return;
        Runtime.getRuntime().addShutdownHook(new Thread(this::close, "Encerrar XInput"));
        Thread leitor = new Thread(this::ler, "Leitura XInput");
        leitor.setDaemon(true);
        leitor.start();
    }

    public int estado() { return estado.get(); }

    private void ler() {
        try (InputStream script = ControleXInput.class.getResourceAsStream("/controle-xinput.ps1")) {
            if (script == null) return;
            String fonte = new String(script.readAllBytes(), StandardCharsets.UTF_8);
            String codigo = Base64.getEncoder().encodeToString(fonte.getBytes(StandardCharsets.UTF_16LE));
            String powershell = Path.of(System.getenv().getOrDefault("SystemRoot", "C:\\Windows"),
                    "System32", "WindowsPowerShell", "v1.0", "powershell.exe").toString();
            Process auxiliar;
            synchronized (this) {
                if (fechado) return;
                auxiliar = new ProcessBuilder(powershell, "-NoProfile", "-NonInteractive", "-EncodedCommand", codigo)
                        .redirectError(ProcessBuilder.Redirect.DISCARD).start();
                processo = auxiliar;
            }
            try (BufferedReader saida = auxiliar.inputReader(StandardCharsets.US_ASCII)) {
                String linha;
                while ((linha = saida.readLine()) != null) estado.set(Integer.parseInt(linha));
            }
        } catch (IOException | NumberFormatException indisponivel) {
            // Teclado continua disponível quando o Windows ou o controle não respondem.
        } finally {
            estado.set(-1);
            synchronized (this) {
                if (processo != null) processo.destroy();
                processo = null;
            }
        }
    }

    @Override public synchronized void close() {
        fechado = true;
        if (processo != null) processo.destroy();
    }
}
