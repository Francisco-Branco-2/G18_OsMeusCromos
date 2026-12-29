package pt.ubi.cromos;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;

/** Lógica independente de JavaFX. Apenas ArrayList e ciclos para gerir os dados. */
public class GestorCromos implements Serializable {
    private static final long serialVersionUID = 1L;
    private ArrayList<Cromo> cromos;
    private ArrayList<Emprestimo> emprestimos;
    private ArrayList<Movimento> movimentos;
    private int proximoCromo, proximoEmprestimo;

    public GestorCromos() {

        cromos=new ArrayList<Cromo>(); 
        emprestimos=new ArrayList<Emprestimo>();
        movimentos=new ArrayList<Movimento>(); 
        proximoCromo=1; proximoEmprestimo=1;
    }

    /** Copia os exemplares, os empréstimos, o histórico e os contadores para permitir repor o catálogo se a gravação falhar. */
    public GestorCromos(GestorCromos g) {
        
        cromos=g.getCromos(); 
        emprestimos=g.getEmprestimos(); 
        movimentos=g.getMovimentos();
        proximoCromo=g.proximoCromo; 
        proximoEmprestimo=g.proximoEmprestimo;
    }

    public ArrayList<Cromo> getCromos() {
        ArrayList<Cromo> copia=new ArrayList<Cromo>();
        for (int i = 0; i < cromos.size(); i++) {
            copia.add(cromos.get(i).clone());
        }
        return copia;
    }

    public ArrayList<Emprestimo> getEmprestimos() {
        ArrayList<Emprestimo> copia=new ArrayList<Emprestimo>();
        for (int i = 0; i < emprestimos.size(); i++) {
            copia.add(emprestimos.get(i).clone());
        }
        return copia;
    }

    public ArrayList<Movimento> getMovimentos() {
        ArrayList<Movimento> copia=new ArrayList<Movimento>();
        for (int i = 0; i < movimentos.size(); i++) {
            copia.add(movimentos.get(i).clone());
        }
        return copia;
    }

    private Cromo procurarInterno(int id) {
        for (int i = 0; i < cromos.size(); i++) {
            Cromo c = cromos.get(i);
            if (c.getId() == id) {
                return c;
            }
        }
        throw new IllegalArgumentException("Cromo não encontrado.");
    }

    public Cromo procurar(int id) { return procurarInterno(id).clone(); }

    private void registar(int id,String tipo,LocalDate data,String texto) {
        movimentos.add(new Movimento(id,tipo,data,texto));
    }

    public Cromo adicionar(Cromo dados) {

        Cromo c=new Cromo(proximoCromo,dados.getNome(),dados.getColecao(),dados.getNumero(),
            dados.getCategoria(),dados.getConservacao(),dados.getLocalizacao(),dados.getOrigem(),
            dados.getPreco(),dados.getDataAquisicao(),dados.getNotas());

        cromos.add(c); 
        proximoCromo++;
        registar(c.getId(),"Aquisição",c.getDataAquisicao(),c.getNome()+" — "+c.getOrigem());
        return c.clone();
    }

    /** Permite corrigir a aquisição até à data do primeiro acontecimento do exemplar e conserva o seu estado atual. */
    public void editar(Cromo dados) {

        Cromo antigo=procurarInterno(dados.getId());
        int indiceAquisicao = -1;

        for (int i = 0; i < movimentos.size(); i++) {

            Movimento movimento = movimentos.get(i);
            if (movimento.getCromoId() != dados.getId()) 
                continue;
            if ("Aquisição".equals(movimento.getTipo())) {
                indiceAquisicao = i;
            } else if (!"Edição".equals(movimento.getTipo()) && dados.getDataAquisicao().isAfter(movimento.getData())) {
                throw new IllegalArgumentException("A aquisição não pode ser posterior ao histórico do exemplar.");
            }
        }
        if (indiceAquisicao >= 0 && !dados.getDataAquisicao().equals(antigo.getDataAquisicao())) {
            Movimento original = movimentos.get(indiceAquisicao);

            movimentos.set(indiceAquisicao, new Movimento(dados.getId(), "Aquisição", 
            dados.getDataAquisicao(), original.getDescricao()));
        }

        Cromo copia=dados.clone();
        copia.setFotografia(antigo.getFotografia()); 
        copia.setEstado(antigo.getEstado());

        for (int i = 0; i < cromos.size(); i++) {
            if (cromos.get(i).getId()==copia.getId()) {
                cromos.set(i,copia);
                break;
            }
        }

        registar(copia.getId(),"Edição",LocalDate.now(),"Dados atualizados: "+copia.getNome());
    }

    /** Associa o conteúdo da fotografia ao exemplar que será gravado no catálogo. */
    public void guardarFotografia(int id, byte[] fotografia) {
        procurarInterno(id).setFotografia(fotografia);
    }

    public void emprestar(int id,String pessoa,String contacto,LocalDate inicio,LocalDate prazo) {
        Cromo c=procurarInterno(id);

        if (!Cromo.DISPONIVEL.equals(c.getEstado())) throw new IllegalArgumentException("O cromo não está disponível.");
        validarCronologia(id,inicio);

        Emprestimo e=new Emprestimo(proximoEmprestimo,id,pessoa,contacto,inicio,prazo);
        emprestimos.add(e);
        proximoEmprestimo++;

        c.setEstado(Cromo.EMPRESTADO);
        registar(id,"Empréstimo",inicio,"Entregue a "+pessoa+"; prazo: "+prazo);
    }

    public void devolver(int id,LocalDate data) {
        Cromo c=procurarInterno(id);
        if (!Cromo.EMPRESTADO.equals(c.getEstado())) throw new IllegalArgumentException("Este cromo não está emprestado.");
        validarCronologia(id,data);

        for (int i = 0; i < emprestimos.size(); i++) {
            Emprestimo e = emprestimos.get(i);
            if (e.getCromoId()==id && e.isAtivo()) {
                e.devolver(data);
                c.setEstado(Cromo.DISPONIVEL);
                registar(id,"Devolução",data,"Devolvido por "+e.getPessoa());
                return;
            }
        }

        throw new IllegalArgumentException("Não existe empréstimo ativo.");
    }

    public void desaparecer(int id,LocalDate data,String motivo) {
        Cromo c=procurarInterno(id);
        if (!Cromo.DISPONIVEL.equals(c.getEstado()))
            throw new IllegalArgumentException("Só pode registar desaparecimento de um exemplar disponível. Resolva primeiro o empréstimo.");
        validarCronologia(id,data);
        motivo=Validacao.texto(motivo,"Motivo");
        c.setEstado(Cromo.DESAPARECIDO);
        registar(id,"Desaparecimento",data,motivo);
    }

    public void recuperar(int id,LocalDate data,String local) {
        Cromo c=procurarInterno(id);
        if (!Cromo.DESAPARECIDO.equals(c.getEstado())) throw new IllegalArgumentException("O cromo não está desaparecido.");

        validarCronologia(id,data); 
        local=Validacao.texto(local,"Localização");
        c.setLocalizacao(local); 
        c.setEstado(Cromo.DISPONIVEL);
        registar(id,"Recuperação",data,"Encontrado em "+local);
    }

    /** Verifica a ordem dos acontecimentos. Uma edição dos dados pode ter sido registada depois do acontecimento que se pretende introduzir. */
    private void validarCronologia(int id,LocalDate data) {
        Validacao.dataPassada(data,"Data");
        if (data.isBefore(procurarInterno(id).getDataAquisicao()))
            throw new IllegalArgumentException("Data anterior à aquisição.");

        for (int i = 0; i < movimentos.size(); i++) {
            Movimento m = movimentos.get(i);
            if (m.getCromoId()==id && !"Edição".equals(m.getTipo()) && data.isBefore(m.getData())) {
                throw new IllegalArgumentException("Data anterior ao último movimento deste exemplar.");
            }
        }
    }

    public boolean repetido(Cromo c) {
        if (Cromo.DESAPARECIDO.equals(c.getEstado())) return false;
        int total=0;
        for (int i = 0; i < cromos.size(); i++) {
            Cromo outro = cromos.get(i);
            if (!Cromo.DESAPARECIDO.equals(outro.getEstado()) && outro.getColecao().equalsIgnoreCase(c.getColecao()) 
                && outro.getNumero().equalsIgnoreCase(c.getNumero())) {
            
                total++;
            }
        }
        return total>1;
    }

    public ArrayList<Cromo> pesquisar(String texto,String categoria,String estado,boolean repetidos) {
        String t=texto==null ? "" : texto.trim().toLowerCase(java.util.Locale.ROOT);
        ArrayList<Cromo> resultado=new ArrayList<Cromo>();
        
        for (int i = 0; i < cromos.size(); i++) {
            Cromo c = cromos.get(i);
            String campos=(c.getNome()+" "+c.getColecao()+" "+c.getNumero()+" "+c.getLocalizacao()+" "+c.getCategoria()).toLowerCase(java.util.Locale.ROOT);
            if (campos.contains(t) && (categoria==null || categoria.equals(c.getCategoria()))
                && (estado==null || estado.equals(c.getEstado())) && (!repetidos || repetido(c)))
                resultado.add(c.clone());
        }
        return resultado;
    }

    public ArrayList<String> getCategorias() {
        ArrayList<String> lista=new ArrayList<String>();
        for (int i = 0; i < cromos.size(); i++) {
            String categoria = cromos.get(i).getCategoria();
            if (!lista.contains(categoria)) {
                lista.add(categoria);
            }
        }
        return lista;
    }

    public int contar(String estado) {
        int n = 0;
        for (int i = 0; i < cromos.size(); i++) {
            Cromo c = cromos.get(i);
            if (estado == null || estado.equals(c.getEstado())) { 
                n++;
            }
        }
        return n;
    }
    
    @Override public GestorCromos clone() { 
        return new GestorCromos(this); 
    }
    
}
