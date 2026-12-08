package com.inmobiliaria.dominio;

import com.inmobiliaria.util.Texto;

/** Propietario persona juridica (empresa). Requiere acta conjuntiva y acta de asambleas vigentes. */
public class PersonaJuridica extends Persona {

    public static final String TIPO = "JURIDICA";

    private String nombreEmpresa = "";
    private String nombreRepresentanteLegal = "";
    private DocumentoPdf actaConjuntiva = new DocumentoPdf();
    private DocumentoPdf actaAsambleas = new DocumentoPdf();

    public PersonaJuridica() {
    }

    @Override
    public String getTipoPersona() {
        return TIPO;
    }

    @Override
    public String getNombreCompleto() {
        return nombreEmpresa;
    }

    /** Ambas actas deben tener archivo, estar procesadas y no estar vencidas. */
    public boolean verificarActasVigentes() {
        return actaConjuntiva.estaVigente() && actaAsambleas.estaVigente();
    }

    @Override
    public boolean verificarDocumentosCompletos() {
        return super.verificarDocumentosCompletos()
                && !nombreEmpresa.isBlank() && !nombreRepresentanteLegal.isBlank()
                && verificarActasVigentes();
    }

    public String getNombreEmpresa() {
        return nombreEmpresa;
    }

    public void setNombreEmpresa(String nombreEmpresa) {
        this.nombreEmpresa = Texto.limpio(nombreEmpresa);
    }

    public String getNombreRepresentanteLegal() {
        return nombreRepresentanteLegal;
    }

    public void setNombreRepresentanteLegal(String nombreRepresentanteLegal) {
        this.nombreRepresentanteLegal = Texto.limpio(nombreRepresentanteLegal);
    }

    public DocumentoPdf getActaConjuntiva() {
        return actaConjuntiva;
    }

    public void setActaConjuntiva(DocumentoPdf actaConjuntiva) {
        this.actaConjuntiva = (actaConjuntiva != null) ? actaConjuntiva : new DocumentoPdf();
    }

    public DocumentoPdf getActaAsambleas() {
        return actaAsambleas;
    }

    public void setActaAsambleas(DocumentoPdf actaAsambleas) {
        this.actaAsambleas = (actaAsambleas != null) ? actaAsambleas : new DocumentoPdf();
    }
}
