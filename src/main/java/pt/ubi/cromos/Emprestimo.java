package pt.ubi.cromos;
import java.io.Serializable;
import java.time.LocalDate;

/** Regista a cedência de um exemplar, desde a entrega à pessoa até à devolução. */
public class Emprestimo implements Serializable {
    private static final long serialVersionUID = 1L;
    private int id, cromoId;
    private String pessoa, contacto;
    private LocalDate inicio, prazo, devolucao;

    public Emprestimo(int id, int cromoId, String pessoa, String contacto, LocalDate inicio, LocalDate prazo) {
        if (id <= 0 || cromoId <= 0) throw new IllegalArgumentException("Identificador inválido.");

        this.id=id; this.cromoId=cromoId;
        this.pessoa=Validacao.texto(pessoa,"Nome da pessoa");
        this.contacto=contacto == null ? "" : contacto.trim();
        this.inicio=Validacao.dataPassada(inicio,"Empréstimo");

        if (prazo == null || prazo.isBefore(inicio))
            throw new IllegalArgumentException("O prazo não pode ser anterior ao empréstimo.");
        this.prazo=prazo;
    }

    public Emprestimo(Emprestimo e) {
        this(e.id,e.cromoId,e.pessoa,e.contacto,e.inicio,e.prazo); devolucao=e.devolucao;
    }

    public int getId() { return id; }

    public int getCromoId() { return cromoId; }

    public String getPessoa() { return pessoa; }

    public String getContacto() { return contacto; }

    public LocalDate getInicio() { return inicio; }

    public LocalDate getPrazo() { return prazo; }

    public LocalDate getDevolucao() { return devolucao; }

    public boolean isAtivo() { return devolucao == null; }
    
    /** Calcula a situação à data da consulta. O atraso começa no dia seguinte ao prazo. */
    public String getSituacao() {
        if (!isAtivo()) return "Devolvido";
        if (prazo.isBefore(LocalDate.now())) return "Em atraso";
        return "Ativo";
    }

    void devolver(LocalDate data) {
        
        Validacao.dataPassada(data,"Devolução");

        if (!isAtivo() || data.isBefore(inicio)) throw new IllegalArgumentException("Data ou empréstimo inválido.");
        devolucao=data;
    }
    
    @Override public Emprestimo clone() { return new Emprestimo(this); }
    @Override public String toString() { return "Cromo #"+cromoId+" → "+pessoa+" ("+getSituacao()+")"; }
}
