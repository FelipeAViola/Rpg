$ErrorActionPreference = 'Stop'
Add-Type @'
using System.Runtime.InteropServices;
public static class ControleEcos {
    [StructLayout(LayoutKind.Sequential)]
    public struct Estado {
        public uint pacote;
        public ushort botoes;
        public byte lt, rt;
        public short lx, ly, rx, ry;
    }

    [DllImport("xinput1_4.dll")]
    public static extern uint XInputGetState(uint indice, out Estado estado);

    public static int Ler(uint indice) {
        Estado estado;
        if (XInputGetState(indice, out estado) != 0) return -1;
        int botoes = estado.botoes;
        if (estado.lx < -12000) botoes |= 4;
        if (estado.lx > 12000) botoes |= 8;
        if (estado.ly < -12000) botoes |= 2;
        if (estado.ly > 12000) botoes |= 0x40000;
        if (estado.lt > 45) botoes |= 0x10000;
        if (estado.rt > 45) botoes |= 0x20000;
        return botoes;
    }
}
'@
$ultimo = -2
$porta = -1
while ($true) {
    $atual = -1
    if ($porta -ge 0) { $atual = [ControleEcos]::Ler($porta) }
    if ($atual -lt 0) {
        $porta = -1
        for ($i = 0; $i -lt 4; $i++) {
            $atual = [ControleEcos]::Ler($i)
            if ($atual -ge 0) { $porta = $i; break }
        }
    }
    if ($atual -ne $ultimo) {
        [Console]::WriteLine($atual)
        $ultimo = $atual
    }
    if ($porta -ge 0) { Start-Sleep -Milliseconds 8 }
    else { Start-Sleep -Milliseconds 500 }
}
