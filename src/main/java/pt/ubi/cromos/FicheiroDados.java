package pt.ubi.cromos;
import java.io.*;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;

/** Persistência pedida no guião: File e ObjectInputStream/ObjectOutputStream. */
public class FicheiroDados {
    private File ficheiro;

    private FileChannel canalSessao;

    /** O bloqueio usa um ficheiro separado, pois cada gravação substitui o ficheiro de dados. */
    public void abrirSessao() throws IOException {
        Path caminho = ficheiro.getCanonicalFile().toPath();
        Files.createDirectories(caminho.getParent());
        canalSessao = FileChannel.open(Path.of(caminho + ".lock"),
            StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            if (canalSessao.tryLock() != null) return;
        } catch (OverlappingFileLockException e) {
            // Já existe uma sessão no mesmo processo.
        } catch (IOException e) {
            fecharSessao();
            throw e;
        }
        fecharSessao();
        throw new IOException("Esta coleção já está aberta. Fecha a primeira sessão e volta a abrir a aplicação.");
    }

    public void fecharSessao() throws IOException {
        if (canalSessao != null) {
            canalSessao.close();
            canalSessao = null;
        }
    }

    public FicheiroDados(File ficheiro) { this.ficheiro=ficheiro; }

    public File getFicheiro() { return ficheiro; }

    /** Abre o catálogo. A presença de uma cópia de segurança sem o ficheiro principal indica que é necessário recuperar os dados. */
    public GestorCromos carregar() throws IOException, ClassNotFoundException {
        if (!ficheiro.exists()) {
            if (new File(ficheiro.getPath()+".bak").exists())
                throw new IOException("Ficheiro principal ausente, mas existe uma cópia .bak. Consulte o README para recuperar.");
            return new GestorCromos();
        }
        try (ObjectInputStream entrada=new ObjectInputStream(new FileInputStream(ficheiro))) {
            Object obj=entrada.readObject();
            if (!(obj instanceof GestorCromos)) throw new IOException("Formato de dados incorreto.");
            return (GestorCromos)obj;
        }
    }

    public void guardar(GestorCromos gestor) throws IOException {
        File pasta=ficheiro.getAbsoluteFile().getParentFile();
        if (!pasta.exists() && !pasta.mkdirs()) throw new IOException("Não foi possível criar a pasta de dados.");
        File temporario=new File(ficheiro.getPath()+".tmp");
        File backup=new File(ficheiro.getPath()+".bak");
        // Só substitui os dados depois de concluir a escrita do objeto.
        try (ObjectOutputStream saida=new ObjectOutputStream(new FileOutputStream(temporario))) {
            saida.writeObject(gestor);
        }
        if (ficheiro.exists()) {
            Path copia = Path.of(backup.getPath()+".tmp");
            Files.copy(ficheiro.toPath(), copia, StandardCopyOption.REPLACE_EXISTING);
            substituir(copia, backup.toPath());
        }
        substituir(temporario.toPath(), ficheiro.toPath());
    }
    
    /** Tenta substituir o destino numa única operação do sistema de ficheiros e recorre ao movimento normal quando necessário. */
    private void substituir(Path origem, Path destino) throws IOException {
        try {
            Files.move(origem, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(origem, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
